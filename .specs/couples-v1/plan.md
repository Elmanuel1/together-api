# Plan of PRs (API first; stacked; each reviewed before opening)

| # | PR | Requirements |
|---|---|---|
| 1 | API skeleton: Kotlin and Ktor service, the JWT plugin configured against a local test issuer, health probes, CI | API-001, API-002, API-009, API-065; API-062 (readiness with the database, graceful shutdown, ECS logs) is tested in PR 3, once Postgres exists |
| 2 | OpenAPI contract: couples, invites, events, wrapped keys, push tokens, account (spec PR) | the endpoints, bodies, statuses and error codes of all API rows |
| 2b | The Kotlin Multiplatform `shared` module: the request and response types generated from the contract, for the server and the apps (stacked on 2) | API-083 |
| 3 | Flyway migration (Testcontainers arrives here): profiles, couples, couple_members, invites, events, wrapped_keys, push_tokens, outbox (separate PR) | SEC-002, LNK-003 |
| 4 | Profiles and public keys: `PUT /v1/me` (is_adult, public key), `GET /v1/me` | ACC-003, SEC-001 |
| 5 | Invites and linking: `POST /v1/invites`, `GET /v1/invites/{code}` (preview), `PATCH /v1/invites/{code}` {status: accepted}, wrapped couple key per member | LNK-001–003 |
| 6 | Events: `POST /v1/couples/{id}/events` (ciphertext), `GET` since a cursor; outbox push to APNs/FCM; `PUT /v1/me/push-tokens`, `DELETE /v1/me/push-tokens/{token}` | MOM-001–007, DIS-001–004 (stored as events), SEC-002, SEC-005 |
| 7 | Unlink and account deletion: `PATCH /v1/couples/{id}` {status: unlinked}, `DELETE /v1/me`; read-only copies kept | LNK-004, ACC-005 |

Each endpoint PR stacks on the one before, per the repo rules. Event rules (who may confirm, disputes, Unanswered after 1 day, insights) run on the phones, because the server sees only ciphertext.

**Later:** the mobile app (KMP, the 29 screens); the identity provider with sign-in methods and organization SSO; v1.1 wishes; release to the stores (re-read the [search] ledger rows first); billing.

**Repository:** Elmanuel1/together-api (public). PR 1 was pushed straight to `main`; from PR 2 on, every change is a pull request (user, 2026-12-26).
