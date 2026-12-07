package com.aaserai.core.data

data class ConversationTurn(val role: String, val content: String)

object ConversationContext {
    const val MAX_HISTORY_TURNS = 20

    fun withCurrentPrompt(history: List<ConversationTurn>, prompt: String): List<ConversationTurn> {
        val recent = history.asSequence()
            .filter { (it.role == "user" || it.role == "assistant") && it.content.isNotBlank() }
            .toList()
            .takeLast(MAX_HISTORY_TURNS)
        return recent + ConversationTurn("user", prompt)
    }
}
