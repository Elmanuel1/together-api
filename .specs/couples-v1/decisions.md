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
- **API security (OWASP API Top 10, 2023).** Every id from the client is checked against the caller's membership (object-level authorization); ids are random UUIDs; strict limits on code guessing; a size limit on every field; request types carry only fields a client may write (https://github.com/OWASP/API-Security/tree/master/editions/2023/en). We follow it: a non-member gets `404`, as if the couple did not exist.
- **Transactional outbox.** The push row is written in the same transaction as the change; workers claim due rows with `FOR UPDATE SKIP LOCKED`; retries back off with jitter, then stop (https://microservices.io/patterns/data/transactional-outbox.html, via search). We follow it, with one row per recipient token so a retry resends only to the token that failed. No Debezium.
- **Ordering an append-only log.** A database sequence is assigned before commit, so a reader can skip a row that commits late; the usual fix with few writers is a counter row updated under a lock (https://espadrine.github.io/blog/posts/two-postgresql-sequence-misconceptions.html). We follow it per couple (C16).
- **Content-free push.** Signal's server sends APNs alerts with a fixed text and FCM data-only messages, never user content, and drops tokens on `Unregistered`/`BadDeviceToken`/`UNREGISTERED` (https://github.com/signalapp/Signal-Server/blob/main/service/src/main/java/org/whispersystems/textsecuregcm/push/APNSender.java). We follow it with Pushy and FCM HTTP v1.
- **Short codes.** NIST SP 800-63B: a look-up secret needs at least 20 bits, and failed attempts per account are capped at no more than 100 (https://github.com/usnistgov/800-63-3/blob/nist-pages/sp800-63b/sec5_authenticators.md). Ours carries 30 bits with a cap of 5 failures an hour. **Departure:** we store a peppered HMAC rather than a salted hash, so a code can still be looked up. **Departure:** OWASP advises the same answer for unknown and expired codes; we tell them apart (`404`, `410`) so the app can say "ask your partner for a new code"; the rate limit bounds what that reveals.
- **Idempotent writes from phones.** The IETF Idempotency-Key draft and Stripe make a retried POST safe (https://github.com/ietf-wg-httpapi/idempotency). We follow it with a client-made event id: the same id and body returns the stored event, a different body gets `422`.
- **Errors.** RFC 9457 problem details (`application/problem+json`). We follow it.
- **Token check.** Ktor's JWT plugin (java-jwt with Auth0's jwks-rsa) checks the signature against the provider's published keys, `exp`/`nbf`, `iss` and `aud` (https://ktor.io/docs/server-jwt.html). We configure it (60 s leeway, required `sub`, fetch timeouts, no rate limit) and write no token-checking code.
- **Production readiness.** Liveness and readiness probes, with the database out of liveness; graceful shutdown; structured (ECS) logs through Elastic's logback encoder. Logs never carry ciphertext, keys, tokens or codes.
- **Privacy by design.** Mozilla's *Privacy Not Included scored Stardust 2/10 for claiming end-to-end encryption it did not have, and sending data to trackers (https://www.mozillafoundation.org/en/nothing-personal/stardust-privacy-review/). We make only true encryption claims and ship no trackers; deletion is immediate.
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
| C8 | Push | Each change writes one outbox row per recipient token in its transaction. Workers send with Pushy (APNs, token auth, which signs and renews the provider token itself) and FCM HTTP v1 (C34). The payload is a fixed alert or a data-only `type`. | Signal's pattern; per-token rows let a retry skip tokens that already got it. |
| C9 | API stack | Kotlin on the JVM (Java 21) with Ktor, OpenAPI-first, Postgres with Flyway and jOOQ, Kotest with Testcontainers. From PR 2b a Kotlin Multiplatform `shared` module holds the API's request and response models, used by the server and the iOS and Android apps. | The apps are Kotlin Multiplatform (user, 2026-12-26), so one language and one set of API models end to end. |
| C10 | Age | Sign-up asks for a date of birth and stores only `is_adult`. Both stores rate the app 18+ (Apple's "Dating and Relationships" descriptor gives 18+; due 2027-01-12). | Sexual-health theme; both partners must be adults. |
| C11 | Invites | A 6-character code, a link and a QR code. Single use, expires in 48 hours, stored hashed. | Matches comparable apps. |
| C12 | Rollout | Internal TestFlight and a Play closed test (both partners on real phones), then store review, then public. | The stores require closed testing before public release. |
| C13 | Hosting | Built and tested locally (Testcontainers) first; the host is chosen at release, when it costs money. | Nothing to pay until there are testers. |
| C15 | Invite codes | 6 characters from Crockford base32 (30 bits), read without regard to case, spaces or hyphens, with `I`/`L` as `1` and `O` as `0`; unique among open invites; stored as an HMAC with a server pepper. 5 `404`/`410` answers in a sliding 60 minutes per caller give `429`; the count lives in the database. | NIST 800-63B floor and cap; runtime state in the database. |
| C16 | Event order | Each couple has a sequence counter, incremented under the couple row's lock in the insert transaction. The cursor is that sequence number. | Commit order equals sequence order, so a reader polling during writes never skips an event; posts and unlinks on one couple serialize. |
| C17 | Key change | A linked person can't change their public key (`409`); restoring from the 12-word phrase gives the same key. | A new key would lock them out of the couple key wrapped to the old one. |
| C18 | Profile | Display name (1–50 characters, plaintext) is stored so an invite preview can say who invited you. | LNK-002 needs the inviter's name before linking; there is no shared key yet to encrypt it. |
| C19 | Push delivery | Outbox rows hold attempt count and next attempt time; workers claim rows with `FOR UPDATE SKIP LOCKED`; at most 5 attempts with backoff; then an `ERROR` line. Delivery is at least once, so a restart can send "New entry to review" twice. | Survives restarts and replicas; a duplicate content-free push is harmless. |
| C20 | Push tokens | A token belongs to the latest person who registers it. | A phone handed to someone else must stop getting the first person's pushes. |
| C21 | Clock skew | 60-second leeway on `exp`, `nbf` and `iat` (setting; java-jwt's default is 0). | Phones' clocks drift; the common resource-server default. |
| C22 | Apple token revocation | Owned by the identity provider and the app, deferred with D7. | The API never sees Apple tokens. |
| C23 | Check order | `401` → `400` → `403` → `429` → `404` → `410` → `409`. | Authentication and body parsing run before the handler; a stranger always gets `404`, so a `409` never reveals a couple exists. |
| C24 | Keys at accept | The acceptance names the two public keys it wrapped to; a mismatch with the saved keys gives `409`. A person's key is locked while they belong to any couple. | Stops a key change between preview and accept from locking someone out for good. |
| C25 | Members outlive accounts | A membership row keeps its member id after its person deletes their account; events point at the member id. The partner sees them as deleted. | Events the partner keeps (D9) still say who wrote them. |
| C26 | Audience | Tokens must carry the API's audience, `TOGETHER_AUTH_AUDIENCE`, default `together-api`. | The later identity provider also serves other clients. |
| C27 | Idempotent events | The phone makes each event's id; a repeat with the same body returns the stored event, a different body gets `422`. | Phones retry on flaky networks. |
| C28 | Sequence start | A couple's events are numbered from 1; cursor 0 or absent reads from the start. | One rule for the first page. |
| C29 | Push backoff | Base 30 s, doubling, capped at 1 hour, ±20 % jitter, never before `Retry-After` (up to the cap); base and cap are per-environment settings. | Numbers a test can check; rule 13 (business values are settings). |
| C30 | Other push rejections | Any `4xx` not named as a dead token stops that push, keeps the token and logs `ERROR`. FCM `INVALID_ARGUMENT` is one of them. | It also means a malformed message: deleting tokens on it would wipe every Android token after one payload bug. |
| C31 | Invite preview | Anyone with a profile may preview an open invite, linked or not, their own or not; only acceptance checks those rules. | A preview changes nothing; the app can still explain why accepting won't work. |
| C32 | Request size | Bodies over 128 KB get `413`. | A 64 KB event is about 88 KB in base64; OWASP API4. |
| C33 | Rate-limit concurrency | A preview or acceptance locks the caller's profile row while it counts failures. | Parallel guesses can't exceed 5 a window. |
| C34 | FCM client | FCM HTTP v1 called with our own HTTP client and `google-auth-library` credentials, not the Firebase Admin SDK. | The Admin SDK retries `503` up to 4 times itself by default, which would break the stored attempt count and schedule (API-052). |
| C35 | Replays first | A replayed event (same id, same body) gets `200` from any current or former member before the unlinked check. | A phone whose first response was lost must learn the event was stored. |
| C36 | Token cap | At most 10 push tokens per person (setting); the oldest is dropped. | Bounds the outbox per event (OWASP API4). |
| C37 | Lock order | Acceptance locks both profile rows (lower id first); a profile save locks its own row. | Serializes key changes with acceptance (C24) without deadlocks. |
| C38 | Lock order, wider | Creating an invite also locks the caller's profile row and checks "linked" under it. | With C37, nobody ends up linked while holding an open invite. |
| C39 | Re-linking | Former partners who link again get a new couple; the old one stays unlinked with its events. | Each couple's history stays as it was; no member-pair unique constraint. |
| C40 | Push leases | A worker claims a push with a lease column (60 s, setting), not a lock held during the HTTP call. | A worker killed mid-send loses no push: it is sent at least once, at most twice (C19). |
| C41 | Invite codes in paths | The code stays in the path (`/v1/invites/{code}`); request and error logs mask it. | Keeps REST resource URLs; API-061 still holds. |
| C42 | Unknown key ids | jwks-rsa's rate limit off: every token with an unknown key id fetches the key set. | Rotations are never refused; the extra fetches are the issuer's to absorb until we run our own issuer (D7). |
| C43 | Backoff formula | delay = min(cap, max(min(base·2^(k−2), cap) × U(0.8, 1.2), Retry-After)); send timeout 10 s, shorter than the 60 s lease. | One formula a test can bound; no delay above the cap; a slow call can't outlive its lease. |
| C44 | Probes | `/livez` and `/readyz` sit outside `/v1` and need no token. | Orchestrators call them without credentials. |
| C45 | Key-set fetch timeout | 5 s to connect and 5 s to read (settings); jwks-rsa sets none by default. | A stalled identity provider answers `503` quickly instead of holding requests (C42 lets anyone pick an unknown key id). |
| C46 | Attempt counts outlive accounts | Invite attempt counts are keyed by the token's `sub` and kept through account deletion until they age out. | Otherwise delete-and-recreate resets the 5-guess limit (C15). |
| C47 | Skew test values | Boundary tokens are minted in whole seconds 58–59 s inside the 60 s skew and 62 s beyond it. | A JWT holds whole seconds and the check is sub-second, so exactly 60 s is not deterministic. |
| C48 | Trimming | Display names are trimmed of Unicode whitespace (Kotlin `String.trim()`, which also removes no-break spaces). | A name of only no-break spaces is blank, as a user would expect. |
| C49 | Framework errors | Database down → `503` `api.unavailable`; wrong content type, method or path → `415`/`405`/`404` with a `code`, all problem+json. | Every error a phone sees has a `code` it can act on. |
| C50 | Credential retry | An immediate retry records the attempt and releases the claim; the next attempt is a fresh claim. | Keeps each claim inside its lease (C40). |
| C51 | Keys during outages | Keep jwks-rsa's own key list and switch off its extra 10-hour cache: a fetched key id is accepted for as long as the API runs, and the list is replaced whenever a token names an unknown key id. | Sign-in keeps working through a provider outage; a key the provider withdraws stops working at the next refresh, or at a restart in an emergency. |
| C52 | Token moves and queued pushes | A push row names the person it was queued for; the sender drops it if the token's holder changed. | Needs no lock on the old holder's row, which an event post doesn't take. |
| C53 | Claim ids | Each claim gets a new id; only the current claim may record a result. | A paused worker past its lease can't overwrite a newer claim. |
| C54 | Strict base64 | RFC 4648 §4 only: standard alphabet, padding, zero padding bits, no whitespace. | One encoding phones and server agree on; libsodium's `sodium_base64_VARIANT_ORIGINAL` produces it. |
| C55 | Code uniqueness | A unique index on the code HMAC for open invites; an expired-but-open row met on a collision is ended in the same transaction; a creator that loses the race draws again. | The database settles races between different creators. |
| C56 | Attempts at claim | Taking a claim counts the attempt. | A send that crashes the worker every time still reaches the 5-attempt stop. |
| C57 | APNs `410` edge cases | Equal times (in milliseconds) and a missing invalidation time delete the token. | Apple says the token is gone; keeping it only queues more failures. |
| C58 | Event creation answer | `201` with the event in the body and no `Location`: events are read only by cursor, so there is no single-event URL. | Avoids an endpoint nobody calls. |
| C59 | Strict bodies | Unknown fields get `400`; `PATCH` takes only `application/merge-patch+json`. | Request types carry only fields a client may write (OWASP API3). |
| C60 | Invites on deletion | Deleting an account deletes all the person's invites, not only open ones. | An invite row ties a code's HMAC to a person; once the person is gone, any code of theirs is unknown (`404`). |
| C61 | Order within `400` | `api.request.invalid` first, then field codes in a fixed order per endpoint, checked in code, not by Bean Validation's unordered set. | Deterministic answers and tests. |
| C62 | Token algorithms | The algorithm follows the published key the token names (RSA or EC), as java-jwt does; a token whose algorithm doesn't match its key (`none`, HS256 against an RSA key) gets `401`. | The library's rule; no algorithm confusion. |
| C63 | Cleanup | A job every 5 minutes deletes attempt rows older than 60 minutes and finished push rows. | Deleted people's `sub` doesn't linger; tables stay bounded. |
| C64 | Strict cursors | Digits only; an empty `cursor=` gets `400`. | A cursor is copied from a response, so anything else is a client bug. |
| C65 | Database wait | HikariCP `connectionTimeout` 5 s (setting) instead of 30 s. | A database outage answers `503` quickly, like the key set (C45). |
| C66 | `401` answer | Ktor's own `401`: no body, `WWW-Authenticate: Bearer`. No custom challenge. | Token checking stays in the library (user, 2026-12-26); C49's codes cover the API's own errors. |
| C67 | Strict JSON types | No coercion: `null` or a wrong JSON type is `api.request.invalid` on every field. | Jackson's lenient defaults would accept `"true"` as `true` and `5` as `"5"`. |
| C68 | Event id form | Canonical 8-4-4-4-12 hex, either case, compared as a UUID. | `UUID.fromString` and Jackson's reader accept other forms that phones never send. |
| C69 | Replays from the partner | Same id and ciphertext from either member is a replay (`200`, original author). | The partner already holds the ciphertext, so the repost adds nothing; refusing it would break a retry after a device restore. |
| C70 | Fetches queue during a stall | Accept jwks-rsa's one-fetch-at-a-time lock: with the provider stalled, tokens with unknown key ids wait in turn, up to k × 10 s for the k-th; tokens with fetched key ids skip the lock. | Bounding it would mean our own key source (user: no custom auth); fetched keys keep sign-in working, and the wait runs on Ktor's IO pool. |
| C71 | Database socket timeout | pgjdbc `socketTimeout` 10 s and `connectTimeout` 5 s (settings) instead of none and 10 s. | A database that stops answering on an open connection gets `503` in bounded time, as C65 does for the pool. |
| C72 | Tokens must expire | A token without `exp` gets `401` (`withClaimPresence`, library setting). | A provider-signed token that never expires can't be revoked by time. |
| C73 | Start during a database outage | Exit non-zero and let the orchestrator restart (HikariCP's fail-fast default). | Simplest; readiness and migrations need no deferred start-up path. |
| C74 | Header limit | 32 KB of headers (setting) instead of Netty's 8 KB, for SSO-issued tokens; beyond it Netty's own `400`. | Large provider tokens fit; a coded answer there would need code ahead of the server's parser. |
| C75 | Event rate limit | 60 stored events per caller in a sliding 60 s window (setting), counted in the database; replays exempt; `429` `api.event.rateLimited`. | Bounds storage and partner notifications from a runaway client or a stolen token. |
| C76 | Sign-out | The app deletes its push token on sign-out (API-074). | A phone that is signed out stops getting the previous person's notifications. |
| C77 | Push token length | 1,024 characters from `A-Z a-z 0-9 : _ -` at most, so a token never needs encoding in the delete path (APNs tokens are 64 hex characters, FCM tokens a few hundred). | The token sits in the delete path, which must fit Netty's 4 KB request line. |
| C78 | Malformed key set | Keep the library's answer: no `keys`, or a `keys` that isn't a list → `401` (checked by test (m)). | Only a misconfigured `TOGETHER_AUTH_JWK_SET_URI` produces it; handling it would mean code around the library (C66). |
| C79 | Invite retention | Used, ended or expired invites are deleted 7 days after they close. | Bounds the table against a looping client without another rate limit; a week covers telling `410` from `404` for any real partner. |
| C80 | APNs environment | One API environment serves one APNs environment (`TOGETHER_APNS_SERVER`); developer builds use the development API. | Apple answers `BadDeviceToken` for a wrong-environment token, the same as a dead one; keeping environments apart avoids silent deletions without per-token environment tracking. |
| C81 | Request parser | kotlinx.serialization (the KMP shared models, C9), with a strict step on the server: a jackson-core streaming pass with `STRICT_DUPLICATE_DETECTION` refuses a repeated key (kotlinx's tree has already dropped it), then the kotlinx JSON tree refuses a scalar of the wrong JSON type (a quoted number or boolean), each `400` `api.request.invalid`, then it is decoded. Jackson stays out of the shared module. | The shared module can't use Jackson, and no parser's defaults meet C67. |
| C82 | Shared models | Generated by openapi-generator's `kotlin` generator (`multiplatform` library, models only) into the `shared` module at build time; base64 values and times are `String`s; the server's strict parsing (C81) decodes into them. | One definition of every body, from the spec, for the server and both apps; nothing generated is committed. |
| C83 | Acceptance body | Four flat fields, `inviterPublicKey`, `inviterWrappedKey`, `acceptorPublicKey`, `acceptorWrappedKey`, with `status: accepted`. | Flat fields leave no case of a missing or `null` sub-object to define; each missing field gets `api.invite.wrappedKeys` (API-026). |
| C84 | Push-token registration | `PUT /v1/me/push-tokens` with `{token, platform}`; the delete names the token in the path. | API-053 reads a missing token from the body; the delete has no body. |
| C14 | iOS builds | GitHub Actions macOS runners for CI and TestFlight uploads. | This environment is Linux. |
