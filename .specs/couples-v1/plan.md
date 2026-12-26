# Plan of PRs (API first; stacked; each reviewed before opening)

| # | PR | Requirements |
|---|---|---|
| 1 | API skeleton: Kotlin and Ktor service, the JWT plugin configured against a local test issuer, health probes, CI | API-001, API-002, API-009, API-065; API-062 (readiness with the database, graceful shutdown, ECS logs) is tested in PR 3, once Postgres exists |
| 2 | OpenAPI contract: couples, invites, events, wrapped keys, push tokens, account (spec PR) | the endpoints, bodies, statuses and error codes of all API rows |
| 2b | The Kotlin Multiplatform `shared` module: the request and response types generated from the contract, for the server and the apps (stacked on 2) | API-083 |
| 3 | Flyway migration (Testcontainers arrives here): profiles, couples, couple_members, invites, events, wrapped_keys, push_tokens, outbox (separate PR) | SEC-002, LNK-003 |
| 4 | Profiles and public keys: `PUT /v1/me` (is_adult, consent version, public key; `201` then `204`), `GET /v1/me`; with it, observability: CallId, CallLogging, Micrometer Prometheus on a separate management port with HikariCP metrics, readiness down at shutdown with a 20 s grace (C103, C107); the per-caller limit, `Retry-After`, `Cache-Control: no-store` and the `Together-Client` check (C93, C94, C96, C99); response contract tests (C111) | ACC-003, ACC-008, SEC-001, API-062, API-084, API-089–093 |
| 5 | Invites and linking: `POST /v1/invites`, `POST /v1/invite-previews`, `POST /v1/couples` (code and wrapped keys in the body), the inviter's push through the outbox | LNK-001–003, LNK-005 |
| 6 | Events: `POST /v1/couples/{id}/events` (ciphertext), `GET` since a cursor with `limit` and the 1 MiB page cap, `DELETE /v1/couples/{id}/events/{eventId}` (deletion marker); outbox push to APNs/FCM with outbox metrics (C107); `PUT` and `DELETE /v1/me/push-tokens/{installationId}` | MOM-001–007, DIS-001–004 (stored as events), SAF-004, SEC-002, SEC-005 |
| 7 | Unlink and account deletion: `PATCH /v1/couples/{id}` {status: unlinked}, `DELETE /v1/me`; read-only copies kept for 30 days, then deleted (API-094) | LNK-004, ACC-005 |
| 8 | Key-set cache: restore jwks-rsa's default rate limit and cache 5 keys for 15 minutes (C42, C51, C70); a small code PR of its own, after PR 1 | API-009, API-060 |
| 9 | CI and supply chain, after the stack: actions pinned to SHAs, `timeout-minutes`, `concurrency`, `persist-credentials: false`, wrapper `distributionSha256Sum` validated, macOS runner pinned, Renovate with lockfile regeneration, Kover floor, Jib on distroless `java21` `nonroot`, CycloneDX SBOM, Trivy, provenance (C109, C110, C111) | STO-002 |

Each endpoint PR stacks on the one before, per the repo rules. Every migration works with the previous release's code (C105); the HikariCP pool size is a setting (C106). Event rules (who may confirm, disputes, Unanswered after 1 day, insights) run on the phones, because the server sees only ciphertext.

**Before testers (owner: the user):** a DPIA that names the server's times and link records as special-category metadata (GDPR Art. 9, 35); the processor list (host, object storage, identity provider, APNs, FCM) and the record of processing (Art. 30); the consent text and its version (C88); a point-in-time restore on the managed database and one restore drill that checks the erasure log, kept in its own bucket, is reapplied, and that events stored after a restore get numbers above every number phones had already read (a restore can roll the couple's sequence back), with a requirement for it before testers if they don't (C104, C115); two SLOs with burn-rate alerts (C108).

**Before store submission:** Apple's privacy details and Play's Data safety form (C91, STO-003); account deletion inside the app (ACC-005, Apple 5.1.1(v)); the app's safety and hardening rows (SAF-001–004, SEC-003, SEC-006–012); an https type URL for each error code once the product has a domain (C101).

**Later:** the mobile app (KMP, the 29 screens); couple-key rotation; platform age signals (Apple's Declared Age Range, Google Play's Age Signals) to back `isAdult`; `typ: at+jwt` once the identity provider is chosen (C112); the identity provider with sign-in methods and organization SSO; v1.1 wishes; release to the stores (re-read the [search] ledger rows first); billing.

**Repository:** Elmanuel1/together-api (public). PR 1 was pushed straight to `main`; from PR 2 on, every change is a pull request (user, 2026-12-26).
