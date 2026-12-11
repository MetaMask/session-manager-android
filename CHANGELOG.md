# Changelog

## Unreleased

### Changed

- Confirm `sessionTime` has no client-side max clamp. Default remains `86400`; caller-provided values including 1 year+ are forwarded on create. Older `SessionManager` used `min(sessionTime, 30 * 86400)`.
- Upgrade the Android build stack: Gradle 8.11.1, Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Java 17, `compileSdk`/`targetSdk` 35.
- Align `kotlinx-coroutines` to 1.9.0 and upgrade Retrofit 2.11.0, OkHttp 4.12.0, AndroidX Core KTX 1.15.0, AppCompat 1.7.0, Gson 2.11.0, and Web3j crypto 4.12.2 (replacing full `web3j:core` / old `-android` artifact).
- Force-resolve Web3j transitive deps to patched `bcprov-jdk18on` 1.87 and Jackson 2.18.11; exclude unused native JNR / jc-kzg-4844 transitves (Socket Security).
- Replace deprecated `androidx.security:security-crypto` (EncryptedSharedPreferences) with Android Keystore AES-GCM (`KeystoreEncryptedPrefs`).
- JitPack builds with JDK 17. Published coordinates are `com.github.MetaMask:session-manager-android`.
- Add Gradle version catalog, ktlint, Android Lint config, CI, Dependabot, CodeQL, and CODEOWNERS.

### Security / storage migration

Existing EncryptedSharedPreferences files cannot be decrypted after this change. If a prefs file still contains the security-crypto keyset marker (`__androidx_security_crypto_encrypted_prefs_key_keyset__`), new writes go to `{prefsName}_v2` so the old file is not overwritten. Users with a cached session or tokens from an older SDK version must sign in again; server-backed StorageManager sessions remain valid once a session ID is supplied again.

### Removed

- Unused Android application plugin and `include ':app'` (no `app/` module).
- AGP 7.4 UTP test-runner workaround in `gradle.properties`.
