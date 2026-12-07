# AASER AI Free Intelligence Core

Native Android AI assistant foundation built with Kotlin and Jetpack Compose.

## Phase 1

- Unified provider engine for OpenRouter, Groq, and Gemini.
- Automatic fallback uses a strict model-ID allowlist.
- OpenRouter fallback currently includes `openrouter/free` and `recursive/flint-v1.1:free`.
- Gemini fallback currently includes `gemini-3.8-flash`, which is listed with free input/output on Google's Free tier.
- Groq integration is retained, but Groq models are excluded from automatic fallback until a currently supported model has verifiable $0 pricing.
- API keys encrypted at rest with Android Keystore AES/GCM.
- Local conversation memory using Room.
- GitHub Actions runs unit tests and publishes a debug APK artifact.

## Zero-cost safeguards and limitations

The app never sends requests to model IDs outside the allowlist. OpenRouter's `:free` variants and `openrouter/free` are documented as no-cost routes. Gemini's free pricing applies only while the Google AI Studio project remains on the Free tier; do not enable billing for that project if you require a strict $0 ceiling. Provider quotas, availability, and model IDs can change. Unlimited access is not guaranteed.

No API keys, signing credentials, or paid-model fallback are included. A debug APK is for testing, not a signed production release.
