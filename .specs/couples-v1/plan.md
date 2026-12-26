# Plan of PRs (API first; stacked; each reviewed before opening)

| # | PR | Requirements |
|---|---|---|
| 1 | API skeleton: Spring Boot service, resource-server JWT check with a local test issuer, health, CI, Testcontainers | ACC-006, ACC-007 |
| 2 | OpenAPI spec: couples, invites, events, wrapped keys, push tokens, account (separate PR) | all API rows |
| 3 | Flyway migration: profiles, couples, couple_members, invites, events, wrapped_keys, push_tokens, outbox (separate PR) | SEC-002, LNK-003 |
| 4 | Profiles and public keys: `PUT /v1/me` (is_adult, public key), `GET /v1/me` | ACC-003, SEC-001 |
| 5 | Invites and linking: `POST /v1/invites`, `PATCH /v1/invites/{code}` {status: accepted}, wrapped couple key per member | LNK-001–003 |
| 6 | Events: `POST /v1/couples/{id}/events` (ciphertext), `GET` since a cursor; outbox push to APNs/FCM; `PUT /v1/me/push-tokens` | MOM-001–007, DIS-001–004 (stored as events), SEC-002, SEC-005 |
| 7 | Unlink and account deletion: `PATCH /v1/couples/{id}` {status: unlinked}, `DELETE /v1/me`; read-only copies kept | LNK-004, ACC-005 |

Each endpoint PR stacks on the one before, per the repo rules. Event rules (who may confirm, disputes, Unanswered after 1 day, insights) run on the phones, because the server sees only ciphertext.

**Later:** the mobile app (KMP, the 29 screens); the identity provider with sign-in methods and organization SSO; v1.1 wishes; release to the stores (re-read the [search] ledger rows first); billing.

**Repository:** Elmanuel1/together-api (public), pushed straight to `main` with no PRs while it is new (user, 2026-12-26).
