# ADR 0001: Encrypted shared journal behind our own API, Kotlin Multiplatform client

- **Status:** Proposed
- **Date:** 2026-12-26
- **Deciders:** the user (product owner), Claude
- **Scope:** Couples app v1, iOS and Android

## Context

Two partners keep one record of intimate moments, including refusals and their reasons. This data is among the most sensitive a person has. Either partner can be on either phone platform. The team is one person, so the stack must be small.

## Decision

- **Client:** Kotlin Multiplatform with Compose Multiplatform. One codebase; platform code only for Keychain/Keystore, biometrics, Sign in with Apple, push and libsodium.
- **Backend:** our own API (Kotlin and Ktor, OpenAPI-first, Postgres). It trusts bearer tokens from an external identity provider; sign-in methods, SAML and OIDC are added there later. Push is sent by an outbox handler.
- **Encryption:** each moment and every change to it is an append-only event, encrypted on the phone with the couple key (XChaCha20-Poly1305). The couple key is wrapped to each partner's X25519 key, which is derived from their 12-word phrase.
- **State:** each phone folds the events into a moment's status (Unanswered, Confirmed, Disputed, Removed). The server never sees a status, a reason or a note.
- **Unlink:** each partner keeps read-only access to the events on the server for 30 days, then the server deletes the couple; each phone keeps its own copy. Account deletion removes that member and erases every event they wrote (C113); the rest are deleted when no member is left.
- **Own entries:** each person may delete their own entries, until the server erases the couple 30 days after an unlink (API-094, C114); a phone that has not read the deletion marker by then keeps its copy; deleting an account erases every entry the person wrote (C113). The server deletes the ciphertext and appends a deletion marker, and both phones drop the entry (D13).
- **Key check:** the invite link and QR code carry the inviter's key fingerprint, and both partners can compare a safety number (C87).
- **Metadata:** entries are padded to fixed sizes before encryption, and bound to their couple, id and author (C90).

## Abuse threat model

The app records intimate moments between two people, so one partner may be the threat to the other. The design assumes these cases:

| Threat | Response |
|---|---|
| A partner pressures the other to log, confirm or keep entries | Each person deletes their own entries alone (D13); unlinking needs only one person (LNK-004). |
| A partner picks up the other's phone | App lock on by default (SEC-003); a quick exit (SAF-001); no entries in screenshots or the app switcher (SEC-011). |
| A partner sees a notification over the other's shoulder | Pushes carry no content (SEC-005); discreet notifications replace even the fixed text (SAF-002). |
| A partner uses the record as a monitoring tool | No location, contacts or device data; entries are written by people, not collected (D11). |
| The server, or someone who controls it, swaps in its own key at linking | The key fingerprint check and the safety number (SEC-006, SEC-007). |
| A breach of the server | Only ciphertext and metadata; sizes are padded (SEC-008); unlinked couples are deleted after 30 days (API-094). |
| A person needs help | A support screen with help lines (SAF-003). |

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
