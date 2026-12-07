package com.aaserai.core.data

import org.junit.Assert.*
import org.junit.Test

class FreeModelCatalogTest {
    @Test fun onlyExplicitModelPairsAreAllowed() {
        FreeModelCatalog.models.forEach { assertTrue(FreeModelCatalog.isAllowed(it.provider, it.id)) }
        assertFalse(FreeModelCatalog.isAllowed(Provider.OPENROUTER, "openai/gpt-4o"))
        assertFalse(FreeModelCatalog.isAllowed(Provider.OPENROUTER, "meta-llama/llama-3.3-70b-instruct"))
        assertFalse(FreeModelCatalog.isAllowed(Provider.GROQ, "unknown-model"))
    }
    @Test fun providerFilterIsScoped() {
        assertTrue(FreeModelCatalog.forProvider(Provider.GEMINI).all { it.provider == Provider.GEMINI })
    }
    @Test fun catalogHasModels() { assertTrue(FreeModelCatalog.models.isNotEmpty()) }
}
