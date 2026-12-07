# AASER AI Free Intelligence Core

Native Android AI assistant foundation built with Kotlin and Jetpack Compose.

Phase 1 scope:
- Unified provider engine for OpenRouter, Groq, and Gemini.
- Explicit free-model allowlist; automatic fallback is restricted to allowlisted model IDs only.
- API keys encrypted at rest with Android Keystore AES/GCM.
- Local conversation memory using Room.
- GitHub Actions CI for unit tests and debug APK artifact publishing.

No API keys, signing credentials, or paid-model fallback are included. Free-tier quotas and model availability are controlled by providers and can change; unlimited access is not guaranteed.

The project is an initial implementation and must pass CI before its APK is considered verified.
