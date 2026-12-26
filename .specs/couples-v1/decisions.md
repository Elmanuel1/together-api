# Couples app v1: decisions

App name for now: **Together** (placeholder). One repo, so this is a Lightweight change: no PRD.

## Goal

Two partners keep one shared, honest record of intimacy moments: who started, what happened, and each person's own reason when it was "not now". Patterns show where things get stuck, so the couple can fix the cause. No blame and no scores.

## Industry practice

- **Two-party end-to-end encryption.** Signal and WhatsApp: each device keeps a private key, and the server only relays and stores ciphertext (https://signal.org/docs/specifications/x3dh/).
  - **Our departure:** one symmetric couple key, wrapped to each partner's public key, with no ratchet.
  - **Why:** history must come back on a new phone from the recovery key, which Signal deliberately does not allow. With only two members, a ratchet adds work without protecting anything we need.
- **Recovery phrase.** BIP-39, where 12 words carry 128 bits of entropy (https://github.com/bitcoin/bips/blob/master/bip-0039.mediawiki). We follow it as written.
- **Partner linking.** Paired uses a pairing link plus a 6-character code; Cupla uses a 6-digit code or link; Between lets either partner disconnect alone, with notice. We follow this: a link, a 6-character code and a QR code, and either partner can unlink alone.
- **Account deletion.** Messaging apps delete the leaver's account, keys and server data; the copies the other person already holds stay theirs. Apple requires a real deletion plus revoking Sign in with Apple tokens. We follow it.
- **Push for encrypted apps.** The notification carries no content, only "New entry to review". Apple's APNs payload limit is 4 KB.

## Decisions (user)

| # | Decision | Resolved to |
|---|---|---|
| D1 | Blame | No-blame design: log initiations and outcomes; the person who declined gives their own reason; nobody gets a score. |
| D2 | Confirmation | Either partner logs a moment, and the other confirms or disputes it. |
| D3 | No answer | After 1 day an unanswered moment stays **Unanswered**. It is never auto-confirmed, it is counted separately in insights, and it is still visible. The call agreed a 1-day auto-confirm; the user then chose "Stays Unanswered" (2026-12-26). |
| D4 | Disputes | Resolved by accepting the other's version, suggesting a new version (the partner confirms it), or removing the moment (both agree). A disputed moment stays out of insights until it is resolved. |
| D5 | Platforms | iOS and Android, built with Kotlin Multiplatform and Compose Multiplatform. |
| D6 | Recording | No camera, microphone or any recording. |
| D7 | Sign-in | Deferred ("don't worry about authentication for now", 2026-12-26). The API reads the caller from a bearer token issued by an external identity provider, so email, Apple, Google and organization SSO (SAML, OIDC) are added at the provider without API changes. Until then, development uses a local test issuer. |
| D12 | Backend | Our own HTTP API, not Supabase ("I'm not using Supabase this time", 2026-12-26). This round builds the APIs; the mobile app follows. |
| D8 | Money | Free at launch. Billing is a later stack. |
| D9 | Unlink | Each partner keeps a read-only copy of the shared history. |
| D10 | Accounts | Apple Developer, Google Play, hosting and GitHub are under the user's personal accounts. |
| D11 | Partner monitoring | Avoid it by design: nothing is collected from the partner's device; both consent at linking; every entry is visible to both and can be disputed; the store copy says "a shared journal you both confirm", never "track your partner"; the listing is checked against Google's Stalkerware policy and Apple 2.5.14 before submitting. |

## Decided by Claude (veto any in one pass)

| # | Decision | Resolved to | Why |
|---|---|---|---|
| C1 | V1 scope | Everything except Private wishes, which ships in v1.1 | The user didn't answer the scope question. Wishes is a separate matching feature that the core loop doesn't need. |
| C2 | Account deletion | Messaging-app pattern: delete the account, keys, sign-in, push tokens and Apple tokens. The partner's kept copy stays. | Matches D9 and the messaging-app pattern. Alternative offered: blank out the leaver's reasons as "removed by Sam". |
| C3 | Data model | The server stores ciphertext only. A moment and every change to it are append-only **events**; each phone folds the events into the current state. | Gives the audit trail D4 needs, with no plaintext status on the server. |
| C4 | Keys | Each user has an X25519 key pair derived from their 12-word phrase. A random couple key encrypts entries with XChaCha20-Poly1305 and is wrapped to each member with a sealed box. | Restoring on a new phone needs only the phrase. |
| C5 | Crypto library | libsodium through a small `expect/actual` interface: libsodium C via cinterop on iOS, Lazysodium on Android. The ionspin multiplatform binding is not used. | ionspin's README says not to use it in production until it has been reviewed. |
| C6 | Key storage | The private key lives in the iOS Keychain (`WhenPasscodeSetThisDeviceOnly`, Face ID gated) and in the Android Keystore (an AES key that wraps it, biometric gated). Neither is backed up. | The Secure Enclave holds only P-256 keys, so the X25519 key can't live there. |
| C7 | Insights | Computed on the phone from decrypted events. "Your week is ready" is a local notification. | The server can't read entries. |
| C8 | Push | The API writes an outbox event with each change; a handler sends APNs (token auth) and FCM HTTP v1 messages with no content, and deletes a token on APNs 410/BadDeviceToken or FCM 404 UNREGISTERED. | Same pattern as tosspaper (rule 34). |
| C9 | API stack | Java 21 / Spring Boot, OpenAPI-first, Postgres with Flyway and jOOQ, Spock tests with Testcontainers: the tosspaper house stack and rules; Java 21 because that is the JDK this build environment has. | Already known and reviewed by the user's skills. |
| C10 | Age | Sign-up asks for a date of birth and stores only `is_adult`. Both stores rate the app 18+ (Apple's "Dating and Relationships" descriptor gives 18+; due 2027-01-12). | Sexual-health theme; both partners must be adults. |
| C11 | Invites | A 6-character code, a link and a QR code. Single use, expires in 48 hours, stored hashed. | Matches comparable apps. |
| C12 | Rollout | Internal TestFlight and a Play closed test (both partners on real phones), then store review, then public. | The stores require closed testing before public release. |
| C13 | Hosting | Built and tested locally (Testcontainers) first; the host is chosen at release, when it costs money. | Nothing to pay until there are testers. |
| C14 | iOS builds | GitHub Actions macOS runners for CI and TestFlight uploads. | This environment is Linux. |
