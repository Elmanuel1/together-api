# ADR 0001: Encrypted shared journal behind our own API, Kotlin Multiplatform client

- **Status:** Proposed
- **Date:** 2026-12-26
- **Deciders:** the user (product owner), Claude
- **Scope:** Couples app v1, iOS and Android

## Context

Two partners keep one record of intimate moments, including refusals and their reasons. This data is among the most sensitive a person has. Either partner can be on either phone platform. The team is one person, so the stack must be small.

## Decision

- **Client:** Kotlin Multiplatform with Compose Multiplatform. One codebase; platform code only for Keychain/Keystore, biometrics, Sign in with Apple, push and libsodium.
- **Backend:** our own API (Java/Spring Boot, OpenAPI-first, Postgres). It trusts bearer tokens from an external identity provider; sign-in methods, SAML and OIDC are added there later. Push is sent by an outbox handler.
- **Encryption:** each moment and every change to it is an append-only event, encrypted on the phone with the couple key (XChaCha20-Poly1305). The couple key is wrapped to each partner's X25519 key, which is derived from their 12-word phrase.
- **State:** each phone folds the events into a moment's status (Unanswered, Confirmed, Disputed, Removed). The server never sees a status, a reason or a note.
- **Unlink:** each partner keeps read-only access to the events. Account deletion removes that member; the events are purged when no member is left.

## Consequences

- The server can't read or leak entries; a database breach exposes only metadata (who is linked, how many events, when).
- Insights and the "no answer after 1 day" rule run on the phone.
- A lost phone plus a lost phrase means lost history. This is stated at the recovery-key step.
- Accepted risks: no post-quantum protection (12b); Google Play pages read only through search (9a–9d, 10b); the store might read the app as monitoring (9b); the Kotlin/Native toolchain is downloaded without a checksum check, for iOS builds and tests only (16u).

## Alternatives considered

- **Signal protocol (Double Ratchet):** rejected. It gives forward secrecy, but history couldn't be restored on a new phone from a phrase.
- **Plain server-side data with RLS only:** rejected. A breach or an insider would expose intimate data.
- **Native Swift + Kotlin apps:** rejected. Two codebases for a one-person team.
- **Supabase or Firebase:** rejected by the user (own API).
- **ionspin libsodium binding:** rejected for now. Its README says it's not ready for production.
