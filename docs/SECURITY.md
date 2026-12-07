# Security baseline

- API keys are encrypted using AES/GCM with a non-exportable Android Keystore key.
- Never commit API keys, signing credentials, or local.properties.
- All provider endpoints are HTTPS; cleartext traffic is disabled.
- Provider/model pairs are restricted to the explicit FreeModelCatalog.
- Automatic fallback only iterates the allowlist; no paid model IDs are present.
- Chat history is stored locally in Room.
- Free tier status, quotas, and model availability can change; revalidate against provider documentation.
- This is not yet a completed security audit or production release.
