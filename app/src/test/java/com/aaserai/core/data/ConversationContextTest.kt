package com.aaserai.core.data

import org.junit.Assert.*
import org.junit.Test

class ConversationContextTest {
    @Test fun addsCurrentPromptAfterPriorTurns() {
        val result = ConversationContext.withCurrentPrompt(
            listOf(ConversationTurn("user", "مرحبا"), ConversationTurn("assistant", "أهلاً")),
            "كيف حالك؟"
        )
        assertEquals(listOf("user", "assistant", "user"), result.map { it.role })
        assertEquals("كيف حالك؟", result.last().content)
    }

    @Test fun limitsHistoryToTwentyTurns() {
        val history = (1..25).map { ConversationTurn(if (it % 2 == 0) "assistant" else "user", "turn-$it") }
        val result = ConversationContext.withCurrentPrompt(history, "current")
        assertEquals(21, result.size)
        assertEquals("turn-6", result.first().content)
        assertEquals("current", result.last().content)
    }

    @Test fun removesUnsupportedAndBlankTurns() {
        val result = ConversationContext.withCurrentPrompt(
            listOf(ConversationTurn("system", "ignore"), ConversationTurn("user", " "), ConversationTurn("assistant", "valid")),
            "next"
        )
        assertEquals(listOf("valid", "next"), result.map { it.content })
    }
}
