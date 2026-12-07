package com.aaserai.core.data

enum class Provider { OPENROUTER, GROQ, GEMINI }
data class FreeModel(val provider: Provider, val id: String, val label: String)

object FreeModelCatalog {
    // Explicit free-tier starter list. Provider quotas and model access can change.
    val models = listOf(
        FreeModel(Provider.OPENROUTER, "openrouter/free", "OpenRouter Free Router"),
        FreeModel(Provider.OPENROUTER, "recursive/flint-v1.1:free", "Flint 1.1 Free"),
        FreeModel(Provider.OPENROUTER, "meta-llama/llama-3.3-70b-instruct:free", "Llama 3.3 70B Free"),
        FreeModel(Provider.OPENROUTER, "google/gemma-3-27b-it:free", "Gemma 3 27B Free"),
        FreeModel(Provider.GROQ, "llama-3.3-70b-versatile", "Llama 3.3 70B"),
        FreeModel(Provider.GROQ, "llama-3.1-8b-instant", "Llama 3.1 8B Instant"),
        FreeModel(Provider.GEMINI, "gemini-3.8-flash", "Gemini 3.8 Flash")
    )
    fun isAllowed(provider: Provider, id: String) = models.any { it.provider == provider && it.id == id }
    fun forProvider(provider: Provider) = models.filter { it.provider == provider }
}
