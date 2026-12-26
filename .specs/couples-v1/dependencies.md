# Dependency ledger (docs read 2026-12-26)

[search] = only search-result text was read, because the host was blocked in this session. Each [search] row is re-read before store submission (plan task R1).

| # | Dependency | Behaviour we rely on | Evidence | Status |
|---|---|---|---|---|
| 1a | Compose Multiplatform iOS | iOS UI is Stable | https://kotlinlang.org/docs/multiplatform/supported-platforms.html: "iOS \| Stable" | ✅ VERIFIED |
| 1b | Compose Multiplatform 1.13 | Minimum iOS 14 | https://kotlinlang.org/docs/multiplatform/compose-compatibility-and-versioning.html: "iOS \| iOS 14" | ✅ VERIFIED |
| 2a | Kotlin/Xcode | Kotlin 2.3.x needs Xcode 26.0 | https://kotlinlang.org/docs/multiplatform/multiplatform-compatibility-guide.html (table) | ✅ VERIFIED |
| 2b | Swift interop | Goes through Objective-C; Swift async export is experimental, so platform code uses callbacks | https://kotlinlang.org/docs/native-objc-interop.html: "highly experimental" | ✅ VERIFIED |
| 8a | App Store 4.8 | Google sign-in needs an equivalent privacy login; Sign in with Apple meets it | https://developer.apple.com/app-store/review/guidelines/ | ✅ VERIFIED |
| 8b | App Store 5.1.1(v) | In-app account deletion; deactivating isn't enough; revoke Apple tokens | https://developer.apple.com/support/offering-account-deletion-in-your-app/ | ✅ VERIFIED |
| 8c | App Store 1.1.4 | Overtly sexual material banned; no explicit content anywhere in the app | guidelines 1.1.4 | ✅ VERIFIED |
| 8d | App Store 2.5.14 | Logging user activity needs explicit consent and a clear indication | guidelines 2.5.14 | ✅ VERIFIED → D11 |
| 8e | App Store age | "Dating and Relationships" gives 18+; due 2027-01-12 | https://developer.apple.com/news/?id=yxkh08us | ✅ VERIFIED → C10 |
| 9a | Google Play deletion | In-app deletion plus a web link in Data safety | https://support.google.com/googleplay/android-developer/answer/13327111 [search] | 🟡 ACCEPTED-RISK: re-read at R1; reopen if the page asks more |
| 9b | Google Play Stalkerware | Monitoring another adult is banned even with consent; our app collects nothing from a device | https://support.google.com/googleplay/android-developer/answer/12955211 [search] | 🟡 ACCEPTED-RISK (user chose D11); trigger: a Play rejection that cites the policy |
| 9c | Google Play sexual content | Sexual content is prohibited; the app holds none (outcome labels only) | https://support.google.com/googleplay/android-developer/answer/9878810 [search] | 🟡 ACCEPTED-RISK; re-read at R1 |
| 9d | Play Data safety | End-to-end encrypted data that no intermediary can read need not be declared as collected | https://support.google.com/googleplay/android-developer/answer/10787469 [search] | 🟡 ACCEPTED-RISK; re-read at R1 |
| 10a | APNs | 4 KB payload; never cache tokens; no retry on 410, retry 429 after a delay | https://developer.apple.com/documentation/usernotifications/sending-notification-requests-to-apns | ✅ VERIFIED |
| 10b | FCM | 4096-byte payload; tokens expire after 270 days inactive; delete on 404 | https://firebase.google.com/docs/cloud-messaging/manage-tokens [search] | 🟡 ACCEPTED-RISK; re-read when the push PR starts |
| 11a | Keychain | Face ID-gated items; `ThisDeviceOnly` isn't backed up; `NSFaceIDUsageDescription` required | https://developer.apple.com/documentation/localauthentication/accessing-keychain-items-with-face-id-or-touch-id | ✅ VERIFIED |
| 11b | Secure Enclave | P-256 only | https://developer.apple.com/documentation/security/protecting-keys-with-the-secure-enclave | ✅ VERIFIED → C6 |
| 11c | Android Keystore | Non-exportable; biometric keys invalidated on new enrolment, so we re-wrap from the recovery phrase | https://developer.android.com/privacy-and-security/keystore | ✅ VERIFIED |
| 12a | libsodium | XChaCha20-Poly1305 has a 24-byte nonce, so random nonces are safe | https://github.com/jedisct1/libsodium-doc (aead.md) | ✅ VERIFIED |
| 12b | libsodium | crypto_box and sealed boxes aren't post-quantum | https://github.com/jedisct1/libsodium-doc (authenticated_encryption.md) | 🟡 ACCEPTED-RISK (Claude, listed for veto); trigger: libsodium crypto_kem reaches the Lazysodium and cinterop builds |
| 12c | ionspin binding | "Experimental", not for production | https://github.com/ionspin/kotlin-multiplatform-libsodium | ✅ VERIFIED → C5 |
| 13a | BIP-39 | 12 words = 128-bit entropy plus a 4-bit checksum | https://github.com/bitcoin/bips/blob/master/bip-0039.mediawiki | ✅ VERIFIED |
| 15a | Messaging-app deletion pattern | The recipient keeps their copy | not read: whatsapp.com and signal.org are blocked here | 🟡 ACCEPTED-RISK; it only frames C2, which stands on D9 |

Accepted risks: 7 rows, mostly pages blocked in this session. All re-reads are one plan task (R1) before submission.

## Rows added with D12 (own API), to be read before PR 1

| # | Dependency | Behaviour we rely on | Evidence | Status |
|---|---|---|---|---|
| 16a | Spring Security OAuth2 resource server | Validates a JWT's signature, issuer and expiry from a configured issuer's JWKS and answers 401 otherwise | not yet read: https://docs.spring.io/spring-security/reference/servlet/oauth2/resource-server/jwt.html | ❌ ASSUMED, read before PR 1 |
| 16b | Postgres via Testcontainers | Integration tests run against a real Postgres | not yet read: https://java.testcontainers.org/modules/databases/postgres/ | ❌ ASSUMED, read before PR 1 |
| 16c | APNs token auth (HTTP/2, .p8 key) from Java | The handler can send with a JWT signed by the .p8 key | not yet read | ❌ ASSUMED, read before PR 6 |
