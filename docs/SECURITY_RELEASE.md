# Nexa Security & Hardened Release Signing Guide

## Offline & Privacy Guarantees
- **Zero `INTERNET` permission:** Verified automatically in CI by the Manifest Security Gate.
- **Zero Cloud/USB Backups:** `android:allowBackup="false"` plus `backup_rules.xml` and `data_extraction_rules.xml` excluding all domains (`root`, `file`, `database`, `sharedpref`, `external`).
- **Screenshot & Recents Protection:** `FLAG_SECURE` enabled by default in `MainActivity`, toggleable in **Settings → Security & Privacy**.
- **Biometric / Device PIN Lock:** Uses `androidx.biometric.BiometricPrompt` with `BIOMETRIC_STRONG or DEVICE_CREDENTIAL` (API 30+) and `setDeviceCredentialAllowed(true)` fallback (API 26–29).
- **Hardware-Backed Note Encryption at Rest:** `PersonalNoteEntity.body`, `DailyNoteEntity.content`, and `TaskDayNoteEntity.content` are encrypted with `AES/GCM/NoPadding` using a 256-bit key (`nexa_local_notes_aes256_v1`) stored in `AndroidKeyStore`.
- **Encrypted Portable Backups:** Optional `AES-256-GCM` backup envelopes using `PBKDF2WithHmacSHA256` (120,000 iterations).

## Configuring Signed Release Builds in GitHub Actions
Add the following repository secrets in **GitHub → Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: Base64-encoded `.jks` / `.keystore` file
- `KEYSTORE_PASSWORD`: Keystore password
- `KEY_ALIAS`: Signing key alias
- `KEY_PASSWORD`: Signing key password

When all four secrets are present, `.github/workflows/build-apk.yml` builds a minified, resource-shrunk release APK (`Nexa-Android-Release-APK`) and deletes the temporary keystore from `$RUNNER_TEMP`. Otherwise, it builds `Nexa-Android-Debug-APK`.
