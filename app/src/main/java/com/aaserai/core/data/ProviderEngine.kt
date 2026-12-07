package com.aaserai.core.data

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

data class AiReply(val provider: Provider, val model: String, val text: String)

class ProviderEngine(
    private val keyFor: (Provider) -> String?,
    private val client: OkHttpClient = OkHttpClient.Builder().callTimeout(60, TimeUnit.SECONDS).build()
) {
    private val jsonType = "application/json; charset=utf-8".toMediaType()

    fun ask(prompt: String, history: List<ConversationTurn> = emptyList()): AiReply {
        require(prompt.isNotBlank())
        val turns = ConversationContext.withCurrentPrompt(history, prompt)
        val errors = mutableListOf<String>()
        for (model in FreeModelCatalog.models) {
            val apiKey = keyFor(model.provider)?.takeIf { it.isNotBlank() } ?: continue
            try {
                val answer = when (model.provider) {
                    Provider.OPENROUTER -> openAi("https://openrouter.ai/api/v1/chat/completions", model, apiKey, turns)
                    Provider.GROQ -> openAi("https://api.groq.com/openai/v1/chat/completions", model, apiKey, turns)
                    Provider.GEMINI -> gemini(model, apiKey, turns)
                }
                if (answer.isNotBlank()) return AiReply(model.provider, model.id, answer)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                errors += "${model.provider}/${model.id}: ${e.javaClass.simpleName}"
            }
        }
        throw IOException(if (errors.isEmpty()) "أضف مفتاح API لمزود مجاني." else "فشلت المحاولات المجانية: " + errors.joinToString(" | "))
    }

    private fun openAi(url: String, model: FreeModel, key: String, turns: List<ConversationTurn>): String {
        check(FreeModelCatalog.isAllowed(model.provider, model.id))
        val messages = JSONArray()
        turns.forEach { turn ->
            messages.put(JSONObject().put("role", if (turn.role == "assistant") "assistant" else "user").put("content", turn.content))
        }
        val json = JSONObject().put("model", model.id).put("messages", messages)
        val request = Request.Builder().url(url).header("Authorization", "Bearer $key")
            .post(json.toString().toRequestBody(jsonType)).build()
        return execute(request) { it.getJSONArray("choices").getJSONObject(0).getJSONObject("message").getString("content") }
    }

    private fun gemini(model: FreeModel, key: String, turns: List<ConversationTurn>): String {
        check(FreeModelCatalog.isAllowed(model.provider, model.id))
        val url = "https://generativelanguage.googleapis.com/v1beta/models/${model.id}:generateContent"
        val contents = JSONArray()
        turns.forEach { turn ->
            contents.put(JSONObject().put("role", if (turn.role == "assistant") "model" else "user")
                .put("parts", JSONArray().put(JSONObject().put("text", turn.content))))
        }
        val json = JSONObject().put("contents", contents)
        val request = Request.Builder().url(url).header("x-goog-api-key", key)
            .post(json.toString().toRequestBody(jsonType)).build()
        return execute(request) { it.getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text") }
    }

    private fun execute(request: Request, parse: (JSONObject) -> String): String {
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return parse(JSONObject(body))
        }
    }
}
