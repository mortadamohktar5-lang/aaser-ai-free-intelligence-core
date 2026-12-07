package com.aaserai.core.data

import org.junit.Assert.*
import org.junit.Test

class FreeModelCatalogTest {
    @Test fun everyCatalogEntryIsExplicitlyAllowlisted() {
        FreeModelCatalog.models.forEach { model ->
            assertTrue(FreeModelCatalog.isAllowed(model.provider, model.id))
        }
    }

    @Test fun paidOrUnverifiedModelsAreRejected() {
        assertFalse(FreeModelCatalog.isAllowed(Provider.OPENROUTER, "openai/gpt-4o"))
        assertFalse(FreeModelCatalog.isAllowed(Provider.OPENROUTER, "meta-llama/llama-3.3-70b-instruct"))
        assertFalse(FreeModelCatalog.isAllowed(Provider.GROQ, "llama-3.3-70b-versatile"))
        assertFalse(FreeModelCatalog.isAllowed(Provider.GROQ, "llama-3.1-8b-instant"))
        assertFalse(FreeModelCatalog.isAllowed(Provider.GEMINI, "gemini-4-argon"))
    }

    @Test fun groqHasNoAutomaticFallbackUntilFreePricingIsVerified() {
        assertTrue(FreeModelCatalog.forProvider(Provider.GROQ).isEmpty())
    }

    @Test fun providerFilterIsScoped() {
        assertTrue(FreeModelCatalog.forProvider(Provider.GEMINI).all { it.provider == Provider.GEMINI })
    }

    @Test fun catalogContainsVerifiedFreeRoutes() {
        assertTrue(FreeModelCatalog.isAllowed(Provider.OPENROUTER, "openrouter/free"))
        assertTrue(FreeModelCatalog.isAllowed(Provider.OPENROUTER, "recursive/flint-v1.1:free"))
        assertTrue(FreeModelCatalog.isAllowed(Provider.GEMINI, "gemini-3.8-flash"))
    }
}
