package com.aaserai.core.data

enum class Provider { OPENROUTER, GROQ, GEMINI }
data class FreeModel(val provider: Provider, val id: String, val label: String)

object FreeModelCatalog {
    // Starter allowlist only; verify live availability and free quotas with each provider.
    val models = listOf(
        FreeModel(Provider.OPENROUTER, "meta-llama/llama-3.3-70b-instruct:free", "Llama 3.3 70B"),
        FreeModel(Provider.OPENROUTER, "google/gemma-3-27b-it:free", "Gemma 3 27B"),
        FreeModel(Provider.GROQ, "llama-3.3-70b-versatile", "Llama 3.3 70B"),
        FreeModel(Provider.GROQ, "llama-3.1-8b-instant", "Llama 3.1 8B"),
        FreeModel(Provider.GEMINI, "gemini-2.0-flash", "Gemini 2.0 Flash")
    )
    fun isAllowed(provider: Provider, id: String) = models.any { it.provider == provider && it.id == id }
    fun forProvider(provider: Provider) = models.filter { it.provider == provider }
}
