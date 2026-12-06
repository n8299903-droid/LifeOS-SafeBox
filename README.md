# LifeOS + SafeBox

Premium offline-first Android app combining personal productivity and an encrypted private vault.

## Features
- Tasks, goals, calendar entries and daily overview
- PIN-protected SafeBox with locally encrypted secrets
- Password generator
- Dark violet Material 3 interface
- GitHub Actions debug APK build

## Build
GitHub Actions builds a debug APK on every push and manual workflow dispatch. The APK is published as a workflow artifact.

## Security
Vault records are encrypted locally with an AES-GCM key held by Android Keystore. The vault PIN is verified using PBKDF2-HMAC-SHA256 and is not stored in plaintext. This is an initial implementation; review the security model before storing high-value credentials.
