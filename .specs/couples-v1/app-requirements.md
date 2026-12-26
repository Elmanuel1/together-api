# App requirements (EARS): the mobile stack; the API requirements are in requirements.md

| ID | Requirement |
|---|---|
| **Account** (sign-in methods deferred with D7) | |
| ACC-001 | (deferred) When a person signs up with an email and password, the app shall send a verification email and allow sign-in only after it is verified. |
| ACC-002 | (deferred) The app shall offer Sign in with Apple and Google sign-in on both platforms. |
| ACC-003 | When a person signs up, the app shall ask for a date of birth, store only whether they are 18 or over, and refuse sign-up for anyone under 18. |
| ACC-004 | (deferred) When a person asks to reset their password, the app shall email a reset link that opens the new-password screen. |
| ACC-005 | When a person deletes their account from inside the app (or from the web page, STO-002), the system shall delete their account, keys, sign-ins, push tokens and Apple tokens, and erase every entry they wrote from the server, and from their partner's phone until the couple's erasure 30 days after an unlink (C113, C114); a partner phone that has not read the deletion markers by then keeps its copy, and the partner keeps their own entries. |
| ACC-006 | The API shall identify the caller only from a bearer token's subject, verified against a configured issuer, so identity providers (email, Apple, Google, SAML, OIDC) can be added without API changes. |
| ACC-007 | If a request has no valid token, then the API shall answer 401. |
| ACC-008 | When a person signs up, the app shall show a separate consent screen for storing data about their sex life, say what is stored and who processes it, and record the version of the text they agreed to; withdrawing consent shall start account deletion. |
| **Keys and lock** | |
| SEC-001 | When an account is created, the app shall create a key pair from a new 12-word phrase and show the phrase once, with Continue enabled only after the person confirms they saved it. |
| SEC-002 | The server shall store only ciphertext for moments, reasons and notes. |
| SEC-003 | App lock shall be on by default; while it is on, the app shall require Face ID, fingerprint or PIN when it opens and after 1 minute in the background. |
| SEC-004 | When a person signs in on a new phone, the app shall restore their history only after the 12-word phrase is entered. |
| SEC-005 | Push notifications shall carry no moment content. |
| SEC-006 | When a partner opens an invite link or QR code, the app shall check the inviter's public key from the preview against the key fingerprint in the link's fragment and refuse to link if they differ. |
| SEC-007 | Each partner shall be able to see a safety number made from both public keys; when an invite was typed as a 6-character code, the app shall ask both to compare it after linking. |
| SEC-008 | The app shall pad each entry's plaintext to the next of 256 bytes, 1 KiB, 4 KiB or a multiple of 16 KiB before encrypting it. |
| SEC-009 | The app shall bind each entry to its couple id, event id and author's member id as associated data, and refuse an entry whose associated data doesn't match. |
| SEC-010 | The app shall keep decrypted entries only in a local store encrypted with a key held in the iOS Keychain or the Android Keystore. |
| SEC-011 | The app shall block screenshots and screen recording on Android (`FLAG_SECURE`) and show a blurred screen in the iOS app switcher. |
| SEC-012 | The app shall connect only over HTTPS. |
| **Linking** | |
| LNK-001 | When a person invites their partner, the app shall show a link, a 6-character code and a QR code that work once and expire after 48 hours; the link carries the code and the key fingerprint only in its fragment (after `#`), so no server sees them in a URL. |
| LNK-002 | When the partner opens an invite, the app shall show who invited them and what both will see, and link the two only after the partner accepts. |
| LNK-003 | A person shall be linked to at most one partner at a time. |
| LNK-004 | When either partner unlinks, the system shall end the link at once, tell the other partner, and leave each a read-only copy of the shared history: on their phone for good, and on the server for 30 days, except entries their author deletes (SAF-004) or erases by deleting their account. |
| LNK-005 | When the partner accepts an invite, the system shall tell the inviter. |
| **Moments** | |
| MOM-001 | When a partner logs a moment, the app shall record who started, the outcome (happened, I said not now, partner said not now, agreed another time), the date, and an optional note. |
| MOM-002 | If the outcome is "I said not now", then the app shall ask the logger for their own reason. |
| MOM-003 | When a moment is logged, the system shall notify the other partner to confirm or dispute it. |
| MOM-004 | When the person who declined confirms a moment logged by the other, the app shall ask for their own reason. |
| MOM-005 | While a moment has no answer after 1 day, the app shall show it as Unanswered, and shall never mark it confirmed without the partner. |
| MOM-006 | When a partner disputes a moment, the app shall require a reason or their version. |
| MOM-007 | Every change to a moment shall be kept, with who made it and when, and shown as the moment's timeline, except entries their author deletes (SAF-004). |
| **Disputes** | |
| DIS-001 | When a moment is disputed, the logger shall be able to accept the partner's version, suggest a new version, or ask to remove the moment. |
| DIS-002 | A suggested version shall take effect only after the other partner confirms it. |
| DIS-003 | A moment shall be removed only after both partners agree, except that each person may delete their own entries alone (SAF-004). |
| DIS-004 | While a moment is disputed, insights shall leave it out. |
| **History and insights** | |
| INS-001 | The app shall list moments newest first, filterable by All, Unanswered, Disputed and Not now. |
| INS-002 | Each week, the app shall show on the phone: moments, who started them, how many happened, the not-now reasons by count, and unanswered ones counted separately. |
| INS-003 | Insights shall describe patterns and reasons, and shall never rank or score a partner. |
| **Store and privacy** | |
| STO-001 | Both store listings shall rate the app 18+ and describe it as a shared journal both partners confirm. |
| STO-002 | The app shall have a privacy policy and a web page for deleting an account. |
| STO-003 | Apple's privacy details and Google Play's Data safety form shall list the data the server holds in plain form: display name, user id, push tokens, who is linked to whom, and when each entry was stored; entries are declared as user content, encrypted end to end. |
| STO-004 | When the API answers `api.client.unsupported`, the app shall ask the person to update it and link to the store. |
| **Safety** | |
| SAF-001 | The app shall offer a quick exit: one tap shows a neutral screen and locks the app. |
| SAF-002 | Where discreet notifications are off, the app shall show the text for the push's type ("New entry to review", "Your partner ended the link", "Your partner accepted your invite"); where they are on, and whenever the iOS notification extension does not run, the API's neutral text shows, with no mention of partners or entries. |
| SAF-003 | The app shall have a support screen with links to relationship-abuse help lines. |
| SAF-004 | Each person shall be able to delete their own entries, linked or unlinked, until the server erases the couple 30 days after an unlink (API-094, C114); a phone that has not read the deletion marker by then keeps its copy; the entries then disappear from both phones. |
