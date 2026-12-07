package com.aaserai.core.data

enum class Provider { OPENROUTER, GROQ, GEMINI }
data class FreeModel(val provider: Provider, val id: String, val label: String)

object FreeModelCatalog {
    // Only IDs with an explicitly documented $0/free option are eligible for automatic fallback.
    // Provider pricing and account-level billing configuration can change.
    val models = listOf(
        FreeModel(Provider.OPENROUTER, "openrouter/free", "OpenRouter Free Router"),
        FreeModel(Provider.OPENROUTER, "recursive/flint-v1.1:free", "Flint 1.1 Free"),
        FreeModel(Provider.GEMINI, "gemini-3.8-flash", "Gemini 3.8 Flash (Free Tier)")
    )

    fun isAllowed(provider: Provider, id: String) =
        models.any { it.provider == provider && it.id == id }

    fun forProvider(provider: Provider) = models.filter { it.provider == provider }
}
