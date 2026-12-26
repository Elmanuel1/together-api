# Test model: couples API

## Models

| Model | Risk | Covers |
|---|---|---|
| auth | security | the bearer-token check on every endpoint |
| profile | security | saving a profile |
| profile-gate | security | the profile requirement on other endpoints |
| profile-read | security | reading one's own profile and couples |
| invite-create | security | creating an invite |
| invite-accept | security, data-loss | previewing and accepting an invite |
| event-write | security, data-loss | posting an encrypted event |
| event-read | security | reading a couple's events |
| event-delete | security, data-loss | an author deleting their own event |
| unlink | data-loss | unlinking a couple |
| account-delete | data-loss | deleting an account and what happens to each couple's events |

## Parameters

| Model | Parameter | Role | Values |
|---|---|---|---|
| auth | token | input | valid, expired-58s, not-yet-valid-59s, ~expired-62s, ~not-yet-valid-62s, ~missing, ~wrong-issuer, ~wrong-audience, ~bad-signature, ~no-sub, ~empty-sub, ~blank-sub, ~alg-none, ~alg-hs256, ~no-exp, ~rs256-on-rs512-key, ~aud-list-without-api, aud-list-with-api, es256, es384, rs512-key-alg, iat-future-58s, ~iat-future-62s, ~rs512-no-alg, ~no-kid, ~malformed-jwt, ~empty-bearer, ~basic-scheme |
| auth | endpoint | data | profile-read, profile-save, account-delete, invite-create, invite-preview, invite-accept, event-post, event-read, event-delete, couple-unlink, push-tokens, push-token-delete |
| profile | adult | input | true, ~false |
| profile | consent | input | given, ~missing, ~empty, ~65, ~bad-char |
| profile | key | input | same, changed, ~short, ~long, ~bad-base64, ~unpadded, ~url-safe, ~nonzero-padding-bits, ~missing |
| profile | membership | input | none, linked, unlinked |
| profile | saved-before | data | none, adult |
| profile | name | input | 1, 50, 50-astral, padded, padded-50, ~padded-51, ~missing, ~empty, ~blank, ~blank-unicode, ~51, ~51-astral, ~nul, ~lone-surrogate |
| profile-gate | profile | input | saved, ~none, ~deleted-account |
| profile-gate | endpoint | input | other, account |
| profile-gate | other-endpoint | data | read-profile, invite-create, invite-preview, invite-accept, event-post, event-read, event-delete, couple-unlink, push-tokens, push-token-delete |
| profile-read | couples | input | none, linked, unlinked, linked-and-unlinked, partner-deleted |
| invite-create | creator | input | unlinked, ~linked |
| invite-create | open-invites | data | none, one |
| invite-create | history | data | never-linked, formerly-linked |
| invite-accept | action | input | preview, accept |
| invite-accept | code | input | open, near-expiry, ~unknown, ~malformed, ~inviter-deleted, ~expired-48h, ~used, ~ended |
| invite-accept | acceptor | input | other-person, ~inviter |
| invite-accept | acceptor-state | input | unlinked, ~linked |
| invite-accept | wrapped-keys | input | 32, 256, ~31, ~257, ~missing, ~bad-base64 |
| invite-accept | public-keys | input | 32, ~31, ~33 |
| invite-accept | acceptor-open-invite | input | none, one |
| invite-accept | key-match | input | match, ~inviter-changed, ~acceptor-changed |
| invite-accept | recent-failures | input | 0, 4, ~5 |
| invite-accept | code-form | input | upper, lower, hyphenated, alias |
| event-write | caller | input | member, ~stranger |
| event-write | event-id | input | new, other-couple, repeat-same, ~repeat-different, ~missing, ~malformed, ~deleted |
| event-write | couple | input | linked, ~unlinked |
| event-write | size | input | 1, 65536, ~0, ~65537, ~bad-base64 |
| event-write | partner-tokens | data | none, ios, android, ios-and-android |
| event-read | caller | input | member, former-member, ~stranger |
| event-read | cursor | input | absent, start, middle, latest, beyond-last, max, leading-zeros, zero-padded-max, ~negative, ~not-a-number, ~overflow, ~empty, ~plus-sign, ~spaced |
| event-read | count-after | input | 0, 100, 101 |
| event-read | limit | input | absent, 1, 100, ~0, ~101, ~not-a-number, ~empty |
| event-delete | caller | input | member, ~stranger |
| event-delete | couple | input | linked, unlinked |
| event-delete | target | input | own-event, already-deleted, ~marker, ~unknown, ~malformed, ~partner-event |
| unlink | caller | input | member, ~stranger |
| unlink | couple | input | linked, ~unlinked |
| unlink | partner-tokens | data | none, ios, android, ios-and-android |
| account-delete | couple | input | none, linked, unlinked |
| account-delete | partner | input | none, has-account, deleted |
| account-delete | other-couples | input | none, partner-deleted, partner-present |
| account-delete | push-tokens | data | none, some |
| account-delete | open-invite | data | none, one |
| account-delete | partner-tokens | data | none, ios, android, ios-and-android |

## Constraints

| Model | Rule |
|---|---|
| account-delete | if couple = none then partner = none |
| account-delete | if couple = linked then partner = has-account |
| account-delete | if couple = unlinked then partner != none |
| account-delete | if couple = linked then open-invite = none |
| profile | if adult = false then key = same |
| profile | if consent != given then key = same |
| profile | if consent != given then name = 1 |
| profile | if adult = false then name = 1 |
| profile | if key in (short, long, bad-base64, unpadded, url-safe, nonzero-padding-bits, missing) then name = 1 |
| profile | if saved-before = none then membership = none |
| profile | if saved-before = none then key = same |
| invite-accept | if action = preview then wrapped-keys = 32 |
| invite-accept | if action = preview then public-keys = 32 |
| invite-accept | if action = preview then key-match = match |
| invite-accept | if action = preview then acceptor-open-invite = none |
| invite-accept | if acceptor-state = linked then acceptor-open-invite = none |
| invite-accept | if acceptor = inviter then acceptor-open-invite = none |
| event-read | if cursor = latest then count-after = 0 |
| event-write | if event-id = repeat-same then size in (1, 65536) |
| event-read | if cursor = beyond-last then count-after = 0 |
| event-read | if cursor = max then count-after = 0 |
| event-read | if cursor = zero-padded-max then count-after = 0 |
| account-delete | if partner in (none, deleted) then partner-tokens = none |
| invite-create | if creator = linked then open-invites = none |
| profile-gate | if endpoint = account then other-endpoint = read-profile |

## Conditions

| ID | Model | Kind | When | Expect |
|---|---|---|---|---|
| API-001 | auth | outcome | token in (missing, expired-62s, not-yet-valid-62s, wrong-issuer, wrong-audience, bad-signature, no-sub, empty-sub, blank-sub, alg-none, alg-hs256, no-exp, rs256-on-rs512-key, aud-list-without-api, iat-future-62s, rs512-no-alg, no-kid, malformed-jwt, empty-bearer, basic-scheme) | `401` with `WWW-Authenticate: Bearer` and an empty body, nothing changed |
| API-002 | auth | outcome | token in (valid, expired-58s, not-yet-valid-59s, es256, es384, rs512-key-alg, aud-list-with-api, iat-future-58s) | the request runs as the token's `sub` |
| API-003 | profile | outcome | adult = true and consent = given and key = same and name in (1, 50, 50-astral, padded, padded-50) | `201` with `Location: /v1/me` when saved-before = none, else `204`; profile stored with the consent version and time |
| API-003 | profile | outcome | adult = true and consent = given and key = changed and membership = none and name in (1, 50, 50-astral, padded, padded-50) | `204`, profile stored with the new key and the consent version |
| API-084 | profile | outcome | consent in (missing, empty, 65, bad-char) | `400` `api.request.invalid`, saved profile unchanged |
| API-003 | profile | check | adult = true and key = same and name in (50, 50-astral, padded, padded-50) | |
| API-003 | profile | check | adult = true and key = changed and membership = none and name in (50, 50-astral, padded, padded-50) | |
| API-004 | profile | outcome | adult = false | `422` `api.profile.notAdult`, saved profile unchanged |
| API-007 | profile | outcome | key in (short, long, bad-base64, unpadded, url-safe, missing, nonzero-padding-bits) | `400` `api.profile.publicKey`, saved profile unchanged |
| API-044 | profile | outcome | name in (padded-51, missing, empty, blank, blank-unicode, 51, 51-astral, nul, lone-surrogate) | `400` `api.profile.displayName`, saved profile unchanged |
| API-008 | profile | outcome | adult = true and key = changed and membership in (linked, unlinked) and name in (1, 50, 50-astral, padded, padded-50) | `409` `api.profile.keyLocked`, profile unchanged |
| API-005 | profile-gate | outcome | profile = saved | not refused with `403` |
| API-045 | profile-gate | outcome | profile in (none, deleted-account) and endpoint = account | `204`, nothing changed |
| API-006 | profile-read | outcome | couples = none | display name, public key, an empty list of couples |
| API-006 | profile-read | outcome | couples in (linked, unlinked, linked-and-unlinked) | display name, public key, and each couple with its id, status, both member ids, the partner's name and key, and the caller's wrapped key |
| API-006 | profile-read | outcome | couples = partner-deleted | display name, public key, and the couple with its id, status unlinked, both member ids, the partner's name and key null, and the caller's wrapped key |
| API-006 | profile-read | check | couples in (unlinked, linked-and-unlinked) | |
| API-005 | profile-gate | outcome | profile = none and endpoint != account | `403` `api.profile.required` |
| API-043 | profile-gate | outcome | profile = deleted-account and endpoint != account | `403` `api.profile.required` |
| API-010 | invite-create | outcome | creator = unlinked | `201`, 6-character Crockford base32 code, expires in 48 h, HMAC stored, other open invites ended |
| API-011 | invite-create | outcome | creator = linked | `409` `api.invite.alreadyLinked`, nothing created |
| API-018 | invite-accept | outcome | action = preview and code in (open, near-expiry) and recent-failures != 5 | inviter's display name and public key |
| API-012 | invite-accept | outcome | action = accept and code in (open, near-expiry) and acceptor = other-person and acceptor-state = unlinked and wrapped-keys in (32, 256) and public-keys = 32 and key-match = match and recent-failures != 5 | `201` with `Location: /v1/couples/{coupleId}`, one couple with both members and both wrapped keys, invite used, both people's other open invites ended, one link-started push queued per inviter token |
| API-013 | invite-accept | outcome | code in (unknown, malformed, inviter-deleted) | `404` `api.invite.notFound`, nothing changed, failure counted |
| API-014 | invite-accept | outcome | code in (expired-48h, used, ended) | `410` `api.invite.gone`, nothing changed, failure counted |
| API-015 | invite-accept | outcome | action = accept and acceptor = inviter | `409` `api.invite.ownInvite`, nothing changed, failure not counted |
| API-016 | invite-accept | outcome | action = accept and acceptor-state = linked | `409` `api.invite.alreadyLinked`, nothing changed, failure not counted |
| API-012 | invite-accept | check | action = accept and code in (open, near-expiry) and acceptor = other-person and acceptor-state = unlinked and wrapped-keys = 256 and public-keys = 32 and key-match = match and recent-failures != 5 | |
| API-012 | invite-accept | check | action = accept and code in (open, near-expiry) and acceptor = other-person and acceptor-state = unlinked and wrapped-keys in (32, 256) and public-keys = 32 and key-match = match and recent-failures != 5 and acceptor-open-invite = one | |
| API-018 | invite-accept | check | action = preview and code in (open, near-expiry) and recent-failures != 5 and acceptor-state = linked | |
| API-026 | invite-accept | outcome | wrapped-keys in (31, 257, missing, bad-base64) | `400` `api.invite.wrappedKeys`, nothing changed, failure not counted |
| API-026 | invite-accept | outcome | public-keys in (31, 33) | `400` `api.invite.wrappedKeys`, nothing changed, failure not counted |
| API-034 | invite-accept | outcome | key-match in (inviter-changed, acceptor-changed) | `409` `api.invite.keyChanged`, nothing changed, failure not counted |
| API-019 | invite-accept | outcome | recent-failures = 5 | `429` `api.invite.tooManyAttempts`, nothing changed, not counted |
| API-019 | invite-accept | check | recent-failures = 4 and wrapped-keys in (32, 256) and public-keys = 32 | |
| API-035 | invite-accept | check | code-form in (lower, hyphenated, alias) and code in (open, near-expiry, expired-48h, used, ended) and recent-failures != 5 and wrapped-keys in (32, 256) and public-keys = 32 | |
| API-020 | event-write | outcome | caller = member and couple = linked and event-id in (new, other-couple) and size in (1, 65536) | `201`, event stored with author member id, time and next sequence number; one push queued per partner token |
| API-032 | event-write | outcome | caller = member and event-id = repeat-same | `200` with the stored event, nothing new stored or queued, also when the couple is unlinked |
| API-033 | event-write | outcome | event-id = repeat-different | `422` `api.event.idConflict`, nothing stored |
| API-021 | event-write | outcome | caller = stranger | `404` `api.couple.notFound`, nothing stored |
| API-022 | event-write | outcome | couple = unlinked and event-id != repeat-same | `409` `api.couple.readOnly`, nothing stored |
| API-023 | event-write | outcome | size in (0, 65537) | `400` `api.event.size`, nothing stored |
| API-027 | event-write | outcome | size = bad-base64 | `400` `api.event.encoding`, nothing stored |
| API-046 | event-write | outcome | event-id in (missing, malformed) | `400` `api.event.id`, nothing stored |
| API-088 | event-write | outcome | event-id = deleted | `410` `api.event.deleted`, nothing stored |
| API-020 | event-write | check | caller = member and couple = linked and event-id = other-couple and size in (1, 65536) | |
| API-024 | event-read | outcome | caller in (member, former-member) and cursor in (absent, start, middle, latest, beyond-last, max, leading-zeros, zero-padded-max) and count-after in (0, 100) and limit in (absent, 100) | all later events in sequence order, `hasMore` false, next cursor the last returned sequence (or the given cursor when none, 0 when the cursor is absent) |
| API-024 | event-read | outcome | caller in (member, former-member) and cursor in (absent, start, middle, leading-zeros) and count-after = 101 and limit in (absent, 100) | the next 100 events in sequence order, `hasMore` true, next cursor the 100th's sequence |
| API-024 | event-read | check | caller in (member, former-member) and cursor in (absent, start, middle) and count-after = 100 | |
| API-024 | event-read | check | caller in (member, former-member) and cursor = max | |
| API-024 | event-read | check | caller in (member, former-member) and cursor in (leading-zeros, zero-padded-max) | |
| API-024 | event-read | outcome | caller in (member, former-member) and cursor in (absent, start, middle, leading-zeros) and count-after in (100, 101) and limit = 1 | the next event only, `hasMore` true, next cursor its sequence |
| API-024 | event-read | outcome | caller in (member, former-member) and cursor in (absent, start, middle, latest, beyond-last, max, leading-zeros, zero-padded-max) and count-after = 0 and limit = 1 | no events, `hasMore` false, the given cursor |
| API-021 | event-read | outcome | caller = stranger | `404` `api.couple.notFound` |
| API-085 | event-read | outcome | limit in (0, 101, not-a-number, empty) | `400` `api.limit.invalid` |
| API-086 | event-delete | outcome | caller = member and target = own-event | `204`, the event's row and ciphertext deleted, a deletion marker appended with the next sequence number, the caller's member id, null ciphertext and `deletedEventId`; no push queued |
| API-086 | event-delete | outcome | caller = member and target = already-deleted | `204`, nothing appended |
| API-086 | event-delete | check | caller = member and couple = unlinked and target = own-event | |
| API-087 | event-delete | outcome | target in (marker, unknown, malformed, partner-event) | `404` `api.event.notFound`, nothing changed |
| API-021 | event-delete | outcome | caller = stranger | `404` `api.couple.notFound`, nothing changed |
| API-028 | event-read | outcome | cursor in (negative, not-a-number, overflow, empty, plus-sign, spaced) | `400` `api.cursor.invalid` |
| API-030 | unlink | outcome | caller = member and couple = linked | `204`, couple unlinked, both keep read access, one link-ended push queued per partner token (none when the partner has none) |
| API-021 | unlink | outcome | caller = stranger | `404` `api.couple.notFound`, nothing changed |
| API-031 | unlink | outcome | couple = unlinked | `409` `api.couple.readOnly`, nothing changed |
| API-040 | account-delete | outcome | couple = none and other-couples = none | `204`, profile, key, tokens with their queued pushes and all their invites deleted, attempt counts kept; another couple whose partner already deleted their account is deleted with its events and wrapped keys; another couple whose partner still has an account is kept, with the caller's identity and wrapped key removed, every event the caller wrote that is not a marker or already deleted erased, one deletion marker appended per erased event, earlier markers kept |
| API-040 | account-delete | outcome | couple = none and other-couples != none | `204`, profile, key, tokens with their queued pushes (including one unsent push from the partner's earlier event when `push-tokens = some`) and all their invites deleted, attempt counts kept; another couple whose partner already deleted their account is deleted with its events and wrapped keys; another couple whose partner still has an account is kept, with the caller's identity and wrapped key removed, every event the caller wrote that is not a marker or already deleted erased, one deletion marker appended per erased event, earlier markers kept |
| API-042 | account-delete | outcome | couple in (linked, unlinked) and partner = has-account | `204`, caller's data deleted, every event the caller wrote that is not a marker or already deleted erased with one deletion marker each, earlier markers kept (C113), couple unlinked (if it was linked, one link-ended push queued per partner token), the partner's own events kept, partner's profile read shows the caller as deleted; another couple whose partner already deleted their account is deleted with its events and wrapped keys; another couple whose partner still has an account is kept, with the caller's identity and wrapped key removed, every event the caller wrote that is not a marker or already deleted erased, one deletion marker appended per erased event, earlier markers kept |
| API-041 | account-delete | outcome | couple = unlinked and partner = deleted | `204`, caller's data deleted, couple and all its events deleted; another couple whose partner already deleted their account is deleted with its events and wrapped keys; another couple whose partner still has an account is kept, with the caller's identity and wrapped key removed, every event the caller wrote that is not a marker or already deleted erased, one deletion marker appended per erased event, earlier markers kept |
| API-040 | account-delete | check | couple != none | |
| API-041 | account-delete | check | other-couples = partner-deleted | |
| API-042 | account-delete | check | other-couples = partner-present | |

## Own cases

| ID | Case |
|---|---|
| API-009 | (a) A token signed with a new key id is accepted after the key set is fetched again. (b) With the key-set host unreachable, a token with an uncached key id gets `503` `api.auth.unavailable` and nothing changes. (c) With the key set fetched and the host then unreachable, a token with a fetched key id is still accepted, with no refetch. (d) Two rotations a few seconds apart: a token signed with the second new key id is accepted. Eleven tokens with unknown key ids in one minute: the first ten each fetch the key set, and the 11th gets `503` `api.auth.unavailable` without a fetch (jwks-rsa's default rate limit, C42). (e) A key-set host that accepts the connection and never answers: `503` `api.auth.unavailable` within the 5 s read timeout. (f) The key set fetches fine but lacks the token's key id: `401`, nothing changed. (g) The key-set host answers `500`: `503`. (h) The key set is malformed JSON: `503`. (i) The connect and read timeouts default to 5 s and the clock leeway to 60 s, each read from its setting (a connection that never completes can't be staged reliably; (e) shows the read timeout reaches the fetch). (j) The provider withdraws the first key and signs with a new one: a token with the withdrawn key id is still accepted while its cache entry lives, and gets `401` once its 15-minute cache entry expires (C51). (l) A key set holding one key: a token with no `kid` is accepted. (m) A key set whose entry lacks `kty`: `503` `api.auth.unavailable`; a key set `{"keys":[]}`, `{}` or `{"keys":{}}`: `401`. (n) With the key-set host stalled, a token with an already fetched key id is answered at once while tokens with unknown key ids wait on the fetch; at most 10 fetches start in a minute (C70), and every other unknown-key-id token gets `503` at once. (q) The cache holds 5 keys for 15 minutes (C51): a sixth key id evicts the least recently used one, and a cached key id is not fetched again until 15 minutes pass. (o) A token with no `kid` against a two-key set: `401` after a fresh fetch with the host up; `503` with the host down. (p) A one-key set and tokens with no `kid`: after the provider replaces its key with a new single key, a no-`kid` token signed with the new key gets `401` (no refetch). (k) During an outage, a token with an uncached key id gets `503` and a token with a cached key id is still accepted right after. |
| API-060 | Two failures at once, each answered by the first in the order: stranger posting to an unlinked couple → `404`; linked caller with an unknown code → `404`; bad wrapped keys on an expired invite → `400`; 5 recent failures and bad wrapped keys → `400`; caller without a profile and 5 recent failures → `403`; 5 recent failures with an unknown code, an expired code, their own invite, or while linked → `429`, not counted; a stranger replaying another couple's event id with different content → `404`; a member replaying with different content after an unlink → `422`; no token and a 131,073-byte body → `401`; their own invite while linked → `ownInvite`; linked with stale keys → `alreadyLinked`; their own invite with stale keys → `ownInvite`; not adult with a 51-code-point name → `400`; not adult with a changed key while linked → `422`; a stranger unlinking an unlinked couple → `404`; a caller linked in another couple, or the inviter, accepting an expired code or one used by someone else → `410`; a caller without a profile posting a malformed event or bad wrapped keys → `400`; a 131,073-byte body that is not JSON → `413`; a token expired by 2 minutes naming an uncached key id while the key set is down → `503`; no token on an unknown path → `401`; a caller without a profile sending `text/plain` → `415`; a bad token while the database is down → `401`; a 131,073-byte `text/plain` body → `415`; a caller without a profile while the database is down → `503`; with the key set down, a token expired by 2 minutes with an already fetched key id → `401`; `DELETE /v1/invites` with no token → `401`, and with a valid token → `405` `api.request.method`; an expired or used code whose inviter deleted their account → `404`; a profile save without `isAdult` and with a blank name → `api.request.invalid`; a bad key and a blank name → `api.profile.publicKey`; a malformed event id with bad base64 → `api.event.id`; an 87,388-character string of `!` (over the limit and not base64) → `api.event.size`; a member posting an event with ciphertext `""` to an unlinked couple → `400`. |
| API-019 | (a) The 60-minute window slides: 5 failures with the oldest 59 min 59 s ago gives `429`; once it is 60 minutes old the next call is allowed. (b) On a real database, at 4 failures, 5 parallel previews of unknown codes give exactly one `404` and four `429`. |
| API-017 | On a real database, in parallel: (a) X accepts A's and B's open invites at once: one `201`, one `409` `api.invite.alreadyLinked`, exactly one couple, the other invite still open, and the new members' other open invites ended; (b) one invite accepted by two people at once, giving one `201` and one `410`; (c) an acceptance while the inviter deletes their account, giving either `201` followed by the deletion leaving the new couple unlinked, the inviter's identity and wrapped key removed and one link-ended push per acceptor token, or `404` `api.invite.notFound` with nothing created (counted as a failure); never a linked couple with a deleted member; (d) an acceptance while the inviter or the acceptor saves a new key, giving either `201` with wrapped keys for the saved keys or `409` `api.invite.keyChanged` with the new key saved; (e) a person creates an invite while accepting someone else's, after which they are never linked while holding an open invite; (f) one person creates two invites at once, leaving exactly one open; (g) an inviter creates a new invite while their open invite is accepted, giving either linked with `409` on the create or not linked with `410` on the accept, never linked with an open invite; (h) two people create invites in parallel with a forced identical code, leaving exactly one open invite with that code; (j) A accepts B's open invite while B accepts A's: one `201`, the other `410` `api.invite.gone`, no deadlock error, exactly one couple, no open invite left for either; (k) X accepts A's open invite while A accepts Y's open invite: one `201`, the other `409` `api.invite.alreadyLinked` (X–A first) or `410` `api.invite.gone` (A–Y first, which ended A's invite), no deadlock error, A in exactly one linked couple, no open invite left for A; (i) an acceptance while the acceptor deletes their account, giving either a couple then unlinked by the delete with the acceptor's identity removed, or `403` and nothing created. |
| API-012 | Two former partners whose couple is unlinked accept a new invite: `201`, a new linked couple, the old couple still unlinked with its events, and reading the profile lists both. Afterwards each person is in at most one linked couple. |
| API-010 | A forced code collision with an open invite makes the API draw another code; a collision with only an expired, used or ended invite is allowed. |
| API-063 | An expired invite and an open invite share a code: a preview answers with the open invite, and an acceptance gives `201`, marks the open invite used and leaves the expired row unchanged. |
| API-025 | Only an author's delete (API-086) and deleting a couple remove an event row; no code path updates one (a test fails if the events repository gains an update method). |
| API-029 | On a real database, two threads post events while a third unlinks (and, in a second run, while the partner deletes their account): no request gets a `5xx` or a deadlock error, every stored event commits before the unlink, no push row remains for the deleted person's tokens, sequence numbers start at 1 and the only gaps are the numbers of the deleted person's erased events, each with its marker, and a reader polling during the writes never skips one. |
| API-031 | On a real database, both members unlink at once: one `204`, one `409` `api.couple.readOnly`, and one link-ended push per partner token. In a second run one member unlinks while the other deletes their account: the delete gets `204`, the unlink `204` or `409`, and no push is queued for the deleted account's tokens. |
| API-041 | On a real database, both members of an unlinked couple, and in a second run both members of a linked couple, delete their accounts at once: afterwards the couple, its events and its queued pushes are gone. |
| API-043 | Delete an account, then with the same token save a new profile with a different public key (`201` with `Location: /v1/me`, stored) and read the old couple's events: `404` `api.couple.notFound`. |
| API-040 | 5 failed code guesses, then delete the account and save a new profile with the same token: the next preview gets `429`. |
| API-050 | On a real database, a caller holding 9 installations who registers two new installation ids in parallel ends with exactly 10, the oldest deleted with its queued pushes. One caller registering the same installation id twice in parallel gets one `201`, one `204` and one row; two callers registering one installation id in parallel both succeed with two rows, one each. Registering while the same person deletes their account answers `201` (the deletion then removes the row) or `403` `api.profile.required` with nothing stored, never a `5xx`, and leaves the deleted account no tokens and no queued pushes. Registering an 11th installation deletes the oldest and its queued pushes; registering i1 to i10, re-registering i1, then registering i11 drops i2 and keeps i1; re-registering an installation id with a new token answers `204` and replaces the token; the same token registered under another installation id deletes the first row and its unclaimed pushes; an installation id another person also registers leaves the first person's row and queued pushes untouched; a second installation on the other platform adds a row. |
| API-053 | An installation id that is not a canonical UUID (`abc`, 32 hex digits without hyphens, a braced UUID) gets `400` `api.pushToken.invalid`; an upper-case UUID is accepted. |
| API-053 | A push token containing a non-ASCII character (`é`), a space, a control character, `/`, `?`, `#`, `%` or `+` gets `400` `api.pushToken.invalid`; one using every allowed character (`A-Z a-z 0-9 : _ -`) is stored and can be deleted. |
| API-053 | A push token with platform `web`, no platform, no token, an empty token, a token containing U+0000, a token with an unpaired surrogate, and a 1,025-character token each get `400` `api.pushToken.invalid` and nothing is stored; a 1,024-character token is stored. |
| API-056 | For a new event, a link-ended and a link-started push: the APNs request has `apns-push-type: alert` and a body with only the alert text "You have a new notification", `mutable-content: 1` and `type` (the same text for all three); the FCM request is data-only with only `type` (`new_event`, `link_ended` or `link_started`) and `android.priority` `high`; neither has an id, name, sequence number or ciphertext. |
| API-051 | Push sender: APNs `400 BadDeviceToken`, APNs `410` with an invalidation time after the registration, FCM `404 UNREGISTERED`, an APNs `410` whose invalidation time equals the registration in milliseconds, and an APNs `410` with no invalidation time each delete the token and its queued pushes and do not retry; an APNs `410` with an invalidation time before a re-registration keeps the token, ends the push without retry, counts only the attempt its claim took (no extra attempt, no retry scheduled), ends the push and logs one `INFO` line. |
| API-058 | Push sender, per provider: APNs `400 DeviceTokenNotForTopic`, APNs `413`, FCM `400 INVALID_ARGUMENT` and FCM `403 SENDER_ID_MISMATCH` and APNs `403 InvalidProviderToken` each stop the push without retry, keep the token, and log one `ERROR` line. |
| API-052 | Push sender, per provider: `429` (with `Retry-After` for FCM), `500`, `502`, `503`, a refused connection, a reset connection and a provider that stalls past the send timeout retry with backoff and stop after 5 attempts, with base 30 s and cap 60 s configured, the stored delay before attempt 2 is 24–36 s and before attempts 3 to 5 is 48–60 s; an APNs `429` retries on the plain backoff (24–36 s before attempt 2); an FCM `Retry-After` of 45 s before attempt 2 gives exactly 45 s, one of 300 s gives exactly 60 s, one of 5 s gives 24–36 s, an HTTP-date 45 s ahead gives 45 s, and an unparseable one is ignored (24–36 s); with base 30 s and cap 1 hour, the delays before attempts 3, 4 and 5 are 48–72 s, 96–144 s and 192–288 s; with an iOS and an Android token, APNs `200` and FCM `503` retries only the FCM push; a worker restarted between attempts resumes at the stored count. |
| API-054 | APNs `403 ExpiredProviderToken` and FCM `401` retry at once with a fresh credential, counting an attempt; when the 5th attempt fails this way, one `ERROR` line is logged and the push stops; each retry is a fresh claim, so repeated `ExpiredProviderToken` answers never hold one claim past its lease. |
| API-055 | After the 5th failed attempt the worker logs one `ERROR` line with the push id and the provider's last answer, and stops. |
| API-057 | On a real database, two workers poll while one push is due: it is sent once and its attempt count rises by one. A worker killed after claiming a push and before recording the result: once the lease runs out the push is due again and is sent; each claim counted one attempt. A push whose send kills the worker on every claim stops after 5 claims with one `ERROR` line. When worker A's lease runs out and worker B claims the push, A's late result does nothing and only B's attempt is counted. A push claimed and then deleted by a token move, an account deletion, or another push's dead-token answer: recording its result does nothing, adds no retry and logs no `ERROR`. A send timeout not shorter than the lease stops the API at startup. |
| API-045 | A caller who already deleted their account deletes again: `204`, nothing changes. |
| API-047 | A 131,072-byte body is read; a 131,073-byte body gets `413` `api.request.tooLarge` and nothing changes, also when sent chunked with no `Content-Length`; a 65,536-byte event posted through HTTP gets `201`. |
| API-065 | `/livez` and `/readyz` with no `Authorization` header answer `200`. |
| API-035 | A code sent in the body with a space (`ABC DEF`) finds the invite, in a preview and an acceptance. |
| API-026 | The model's bad-key values apply to the inviter's key; with only the acceptor's wrapped key (31, 257 bytes) or only the acceptor's public key (31, 33 bytes) bad: `400` `api.invite.wrappedKeys`, nothing changed, failure not counted. |
| API-026 | An acceptance with public keys missing, not base64, unpadded, URL-safe or with non-zero padding bits gets `400` `api.invite.wrappedKeys`, nothing changed, failure not counted. |
| API-027 | An event whose ciphertext is unpadded, URL-safe, has non-zero padding bits (`QR==`) or contains a line break gets `400` `api.event.encoding` and nothing is stored. |
| API-066 | With Postgres stopped, a `/v1` request gets `503` `api.unavailable` in about 5 s (under 6 s: the pool waits its whole connection timeout, measured 5,011 ms) and nothing changes; with the Postgres container paused while connections are pooled, a `/v1` request gets `503`, and `/readyz` reports down, in under 16 s (5 s + 10 s plus margin). |
| API-072 | Postgres stopped while a push is due and the cleanup has rows to delete: each failed poll logs one `WARN` line; once Postgres is back, the push is sent and the cleanup runs, with no API restart. |
| API-067 | A profile save sent as `text/plain` and an unlink sent as `application/json` get `415` `api.request.mediaType`; `DELETE /v1/invites` gets `405` `api.request.method`; `GET /v1/nothing` gets `404` `api.request.notFound`; each is problem+json. |
| API-062 | With Postgres stopped, `/readyz` reports down and `/livez` up; a request in flight when shutdown starts completes, and one still running 20 s after shutdown starts is cut off; a log line parses as ECS JSON. |
| API-032 | On a real database, two identical posts in parallel give one `201` and one `200`, one stored event and one set of pushes; with different bodies, one `201` and one `422`. |
| API-068 | On a real database, B's partner posts while C registers B's token: no push for that event is sent to C. |
| API-034 | An acceptance naming the inviter's and the acceptor's saved keys swapped gets `409` `api.invite.keyChanged` and nothing changes. |
| API-040 | After an account deletion, none of the person's invites remain, whatever their state. |
| API-054 | Against Pushy's `MockApnsServer`, the retry after `403 ExpiredProviderToken` carries a different provider token. An FCM `401` whose OAuth refresh fails retries with backoff and counts an attempt; one whose refresh stalls ends the attempt within the refresh timeout, before the lease runs out; a send timeout plus refresh timeout not shorter than the lease stops the API at startup. |
| API-071 | An attempt row 61 minutes old and push rows that were sent or stopped by API-051, API-055, API-058 or API-068 are gone after the cleanup runs; an attempt row 59 minutes old, a push due for retry and a push under an active lease remain. |
| API-064 | `{"isAdult":true} x`, `{"isAdult":true}{"isAdult":false}` and `{"code":"ABCDEF","code":"ABCDEG"}` each get `400` `api.request.invalid` (the parser is kotlinx.serialization, C81: its default `Json` refuses trailing text but keeps the last of a repeated key and decodes quoted scalars, so the server refuses a repeated key in a jackson-core streaming pass and a wrongly typed scalar in the kotlinx tree). |
| API-064 | `isAdult: "true"`, `displayName: 5`, `publicKey: 5`, `publicKey: null`, `eventId: 123` and `ciphertext: []` each get `400` `api.request.invalid` and nothing is stored. |
| API-046 | An upper-case event id is accepted and its replay in lower case gets `200` (or `422` with other content); a 24-character base64 id, 32 hex digits without hyphens, `1-1-1-1-1` and a braced id each get `400` `api.event.id`. |
| API-067 | A profile save sent as `application/json; charset=utf-8` and an unlink sent as `application/merge-patch+json; charset=UTF-8` are accepted. |
| API-003 | On a real database, two parallel first saves with the same token give one `201`, one `204` and one profile row. |
| API-032 | B reposts A's event with the same id and ciphertext: `200` with the stored event, author still A, nothing new stored or queued. |
| API-020 | The author holds an iOS token and posts: push rows are queued only for the partner's tokens, none for the author's. |
| API-030 | The caller holds an iOS token and unlinks: the link-ended push is queued only for the partner's tokens, none for the caller's. |
| API-073 | The API started with Postgres stopped exits non-zero within the connection timeout; started again once Postgres is up, it migrates and serves. |
| API-010 | Create an invite, restart the API (and in a second run use a second instance with the same settings): the preview and the acceptance still find it; started without `TOGETHER_INVITE_PEPPER`, or with it blank, the API exits non-zero. |
| API-019 | The attempt window and invite expiry are judged by the database clock: with an instance clock set 10 minutes ahead, a 59-minute-old attempt still counts and a 47 h 55 min old invite is still open. |
| API-051 | Fixtures follow FCM's documented error body: a `404` with `FcmError` `errorCode` `UNREGISTERED` deletes the token; a `404` with another `errorCode` is handled by API-058. |
| API-068 | On a real database, the partner deletes a token (second run: registers an 11th, dropping the oldest) while a post and an unlink queue pushes: every request gets `201`/`204`, never a `5xx`, and no push row is left for, or sent to, the removed token. |
| API-074 | Deleting an installation id that is not a UUID (`abc`), or a UUID nobody holds, gets `204` and changes nothing. |
| API-074 | Deleting a held installation gives `204` and drops its queued pushes; deleting another person's installation id gives `204` and leaves it in place. |
| API-075 | With the limit set to 3, a caller's 3rd post gives `201` and the 4th `429` `api.event.rateLimited` with `Retry-After` equal to the seconds until the 1st leaves the window, nothing stored; a replay of the 1st at the limit gets `200`; the partner's post in the same minute gives `201`; after a restart (and from a second instance) the 4th still gets `429`; a stranger posting at the limit gets `404`. |
| API-076 | A profile save with a body and no `Content-Type` gets `415` `api.request.mediaType`; one with `Content-Type: application/json` and an empty body gets `400` `api.request.invalid`. |
| API-041 | A deletes their account, saves a new profile with the same token, then B deletes theirs: the old couple and its events are gone. |
| API-078 | A token of 30 KB (just under the header limit) is accepted; a header over 32 KB, or a request line over 4 KB, gets Netty's `400` with no `code`; a push-token registration with a 1,024-character token is stored. |
| API-060 | A stranger reading with `cursor=abc` gets `400` `api.cursor.invalid`; a non-UUID couple id with a bad cursor, or with an event post whose ciphertext is `""`, gets `400`. |
| API-075 | On a real database, with the limit 3 and 2 already stored, 5 parallel posts of new ids give exactly one `201` and four `429`. |
| API-075 | With the limit set to 3: when the 1st event is 59 s old by database time the 4th post gets `429`; once it is 60 s old the 4th post gets `201`. |
| API-075 | With 30.4 s left before the oldest stored event (database time) leaves the window, `Retry-After` is `31`. With the instance clock 10 minutes off, the 61st post within 60 s still gets `429` with the right `Retry-After`. At the limit: a replay with different ciphertext gets `429` (not `422`); a post to an unlinked couple gets `429` (not `409`); an empty ciphertext `""` gets `400` `api.event.size`. |
| API-077 | A push queued by a post is handed to the provider within the 2 s poll interval plus the send time. |
| API-010 | The code generator is `SecureRandom` (unit check), and over 32,000 generated codes each symbol's frequency at each position is within 5% of 1/32. |
| API-045 | On a real database, one caller (linked, with an unlinked couple whose partner already deleted their account) sends two account deletions in parallel: both get `204`, no deadlock or `5xx`, one link-ended push per partner token, and the dead couple is gone with its events. |
| API-072 | A mock provider holds a claimed push's response; Postgres is stopped, then the provider answers: one `WARN`, the worker stays alive, and once Postgres is back the push is due again after its lease and re-sent (attempt counted, duplicate accepted, C19) along with newly queued pushes, with no API restart. |
| API-029 | After event n is stored, a replay (`200`), a different-content replay (`422`) and a post at the rate limit (`429`) store nothing and use no number: once the window passes, the next new event gets n+1, and a read from cursor 0 shows 1..n+1 with no gap. |
| API-071 | After the cleanup: an invite ended 8 days ago is gone (its code gets `404`) and one ended 6 days ago stays (`410`); one used 8 days ago is gone and one used 6 days ago stays (`410`); one created 9 days 1 h ago that expired unused is gone and one created 8 days 23 h ago stays (`410`). |
| API-026 | Wrapped keys unpadded, URL-safe or with non-zero padding bits (`QR==`-style) each get `400` `api.invite.wrappedKeys`, nothing changed, failure not counted. |
| API-057 | With one worker's instance clock 10 minutes behind and another's 10 minutes ahead, the stored lease end and next-attempt time follow database time (lease about `now()` + 60 s, retry delay within C43's bounds), and the second worker does not claim a push whose lease is still active. |
| API-054 | On a first send with no cached OAuth token: an OAuth endpoint that refuses the connection gives a failed attempt with API-052 backoff; one that stalls ends the attempt within the refresh timeout, before the lease runs out; neither sends a request to FCM. |
| API-079 | Started without `TOGETHER_APNS_SERVER`, or with another value, the API exits non-zero; with `development`, pushes go to the development host; a token answered `400 BadDeviceToken` for an environment mismatch is deleted (API-051) with one `INFO` line. |
| API-002 | A token signed ES512 with a P-521 key in the published set (no `alg`) is accepted. |
| API-057 | A push on its 5th counted attempt whose worker dies (lease expires, no result) is not claimed a 6th time: the next poll stops it with one `ERROR` line naming the row id and "no answer (lease expired)". |
| API-080 | Started without each push setting in turn (or with it blank), the API exits non-zero. |
| API-019 | After 5 failed guesses, the API is restarted (second run: a second instance with the same settings answers): the next preview gets `429`. |
| API-051 | Each token deletion (APNs `BadDeviceToken`, APNs `410` not older than the registration, FCM `UNREGISTERED`) logs one `INFO` line naming the provider's answer and not the token. |
| API-081 | Accept an invite, drop the `201`, accept again with the same token: `201` with the same `Location`, still exactly one couple, attempt count unchanged, no second push to the inviter; a retry carrying different wrapped keys (valid sizes, matching public keys) gets `201` and the stored wrapped keys are unchanged; after the couple is unlinked, the same retry gets `410` `api.invite.gone`. |
| API-082 | Without the issuer or the key-set address (missing or blank), or with a zero or negative key-set timeout, or a negative leeway, the settings are refused at start-up; blank optional settings take their defaults (audience `together-api`). |
| API-083 | Each generated type, written to JSON, gives the field names and values the contract describes, and reading that JSON back gives the same value; every field is required by its type except a problem's `type`, `title`, `status`, `detail` and `instance`, and a problem with only its `code` is read. |
| API-058 | FCM `404` and `400` with a JSON body but no `error.details[]` stop the push per API-058, keep the token and log one `ERROR` line; an FCM `502` with an HTML body retries per API-052 with the stored delay inside C43's bounds. |
| API-081 | A caller who linked through an invite and then made 5 failed previews retries the acceptance: `201` (not `429`), nothing changed. |
| API-069 | A post's `201` body, its `200` replay and the event as read all carry the same event id, sequence number, author's member id, time and ciphertext. |
| API-070 | On a real database, an invite creation while the creator deletes their account gives either an invite that the deletion then deletes (no invite row remains for the person), or `403` with nothing created; never an open invite for a deleted account. |
| API-061 | A test runs posts, invites, a preview, an acceptance, a `404`, a `410` and a `429` preview, a bad-base64 event, a bad-base64 profile key, malformed JSON carrying a key and an acceptance with bad wrapped keys, a `401` and a `503` (key set down) preview and acceptance, a push-token registration and delete each answered `401`, a valid profile save, a profile read, an event read, a push-token registration and a token moving to another person, a `422` `api.event.idConflict`, and the push sender through a success, `BadDeviceToken`, a `410`, a retry, a 5th-attempt `ERROR` and an API-058 `ERROR`, with logging and request logging captured, and finds no ciphertext, key, bearer token, device token or invite code in any line. |
| API-064 | Malformed JSON, a profile save without `isAdult`, a profile save with an extra field, a profile save without `consentVersion`, a preview without `code`, an acceptance without `inviteCode`, an acceptance with a `status` field, and an unlink with `status` `linked` each get `400` `api.request.invalid`; a couple id that is not a UUID gets `404` `api.couple.notFound`. |
| API-084 | Save a profile with consent version `v1`, then with `v2`: the stored version is `v2` with the second save's database time; `consentVersion` of 64 characters from `A-Z a-z 0-9 . _ -` is stored. |
| API-012 | An acceptance queues one link-started push per inviter token in the same transaction as the couple, none for the acceptor's tokens; when the transaction fails, no push row remains. |
| API-024 | With 20 events of 65,536-byte ciphertext, a read with no `limit` returns 12 events (the 12th takes the page past 1 MiB), `hasMore` true and the 12th's sequence as the cursor; the next read continues from there. |
| API-086 | Delete event n, then read from cursor 0: the event is gone, number n is a gap that is never reused (API-029), and the marker takes the next number and carries its id; the partner reading from before the event sees the marker; deleting in an unlinked couple works the same; the marker counts toward API-075 at its own time, so with the limit 3, posting 3, deleting 1 and posting again in the same minute gets `429`; with the limit 1, a post at 0 s, its deletion at 59 s and a post at 61 s gets `429` until the marker is 60 s old. |
| API-086 | On a real database, the author deletes an event while the partner posts: both succeed, the only gap is the deleted event's number, and exactly one marker exists; two parallel deletes of one event give two `204` and one marker. |
| API-087 | The partner deleting the author's event, either deleting a marker, and an event id of `abc` each get `404` `api.event.notFound` and nothing changes. |
| API-088 | After A deletes event E, a post of E's id with its old ciphertext gets `410` `api.event.deleted`, also once the couple is unlinked (410 comes before the read-only `409`). |
| API-089 | Every `429` (`api.invite.tooManyAttempts`, `api.event.rateLimited`, `api.rate.limited`) and every `503` (`api.unavailable`, `api.auth.unavailable`) carries `Retry-After` in whole seconds, at least 1; the `503`s carry the configured 5 s. |
| API-090 | With the limit set to 3, a caller's 4th `/v1` request in a minute gets `429` `api.rate.limited` with `Retry-After` and changes nothing; another caller is served; `/livez` and `/readyz` are never limited; a `401` request is not counted. |
| API-091 | With the iOS minimum `1.3`: `ios/1.2.9` gets `400` `api.client.unsupported`; `ios/1.3`, `ios/2` and `android/1.0` are served; `ios`, `ios/1.x`, `ios/1.2.3.4` and `web/1.0` get `400` `api.client.unsupported`; a request without the header is served. |
| API-092 | With the iOS deprecation version `2.0`, deprecation date and sunset date set: `ios/1.9` answers carry `Deprecation: @<seconds>` and `Sunset: <HTTP-date>`, errors included; `ios/2.0` answers carry neither; a sunset before the deprecation date stops the API at start-up. |
| API-093 | A `200`, a `201`, a `400`, a `404` and a `503` answer to `/v1` requests each carry `Cache-Control: no-store`. |
| API-094 | After the cleanup: a couple unlinked 31 days ago by database time is gone with its events, wrapped keys and queued pushes, and its former members get `404` `api.couple.notFound`; one unlinked 29 days ago stays; with the instance clock 10 days ahead, the 29-day couple still stays. |
| API-095 | On a real database: take a backup, then delete an event, delete an account and let the cleanup erase an unlinked couple; restore the database backup (the erasure log in its bucket is not restored) and start the API: before it answers, the event, the account and the couple are gone again, and the partner reading from cursor 0 sees the marker; an erasure log entry 8 days old is deleted by the cleanup. |
| API-095 | Delete an account, save a new profile with the same token, restart the API: the new profile stays. With the bucket failing writes, an event delete answers `503` `api.unavailable` with `Retry-After` and the event stays; with the log write succeeding and the database down, the delete answers `503`, and the next start deletes the event and appends its marker, so the author's retry gets `204` and the partner sees the marker; with the log write succeeding, the database down, no restart and no retry, the first cleanup run after the database returns deletes the event and appends its marker, and an 8-day-old entry is replayed before the cleanup deletes it; with the bucket unreadable, the API exits non-zero at start and serves nothing. |
