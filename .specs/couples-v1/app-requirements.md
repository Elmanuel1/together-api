# App requirements (EARS): the mobile stack; the API requirements are in requirements.md

| ID | Requirement |
|---|---|
| **Account** (sign-in methods deferred with D7) | |
| ACC-001 | (deferred) When a person signs up with an email and password, the app shall send a verification email and allow sign-in only after it is verified. |
| ACC-002 | (deferred) The app shall offer Sign in with Apple and Google sign-in on both platforms. |
| ACC-003 | When a person signs up, the app shall ask for a date of birth, store only whether they are 18 or over, and refuse sign-up for anyone under 18. |
| ACC-004 | (deferred) When a person asks to reset their password, the app shall email a reset link that opens the new-password screen. |
| ACC-005 | When a person deletes their account, the system shall delete their account, keys, sign-ins, push tokens and Apple tokens, and keep their former partner's copy. |
| ACC-006 | The API shall identify the caller only from a bearer token's subject, verified against a configured issuer, so identity providers (email, Apple, Google, SAML, OIDC) can be added without API changes. |
| ACC-007 | If a request has no valid token, then the API shall answer 401. |
| **Keys and lock** | |
| SEC-001 | When an account is created, the app shall create a key pair from a new 12-word phrase and show the phrase once, with Continue enabled only after the person confirms they saved it. |
| SEC-002 | The server shall store only ciphertext for moments, reasons and notes. |
| SEC-003 | Where app lock is on, the app shall require Face ID, fingerprint or PIN when it opens and after 1 minute in the background. |
| SEC-004 | When a person signs in on a new phone, the app shall restore their history only after the 12-word phrase is entered. |
| SEC-005 | Push notifications shall carry no moment content. |
| **Linking** | |
| LNK-001 | When a person invites their partner, the app shall show a link, a 6-character code and a QR code that work once and expire after 48 hours. |
| LNK-002 | When the partner opens an invite, the app shall show who invited them and what both will see, and link the two only after the partner accepts. |
| LNK-003 | A person shall be linked to at most one partner at a time. |
| LNK-004 | When either partner unlinks, the system shall end the link at once, tell the other partner, and leave each a read-only copy of the shared history. |
| **Moments** | |
| MOM-001 | When a partner logs a moment, the app shall record who started, the outcome (happened, I said not now, partner said not now, agreed another time), the date, and an optional note. |
| MOM-002 | If the outcome is "I said not now", then the app shall ask the logger for their own reason. |
| MOM-003 | When a moment is logged, the system shall notify the other partner to confirm or dispute it. |
| MOM-004 | When the person who declined confirms a moment logged by the other, the app shall ask for their own reason. |
| MOM-005 | While a moment has no answer after 1 day, the app shall show it as Unanswered, and shall never mark it confirmed without the partner. |
| MOM-006 | When a partner disputes a moment, the app shall require a reason or their version. |
| MOM-007 | Every change to a moment shall be kept, with who made it and when, and shown as the moment's timeline. |
| **Disputes** | |
| DIS-001 | When a moment is disputed, the logger shall be able to accept the partner's version, suggest a new version, or ask to remove the moment. |
| DIS-002 | A suggested version shall take effect only after the other partner confirms it. |
| DIS-003 | A moment shall be removed only after both partners agree. |
| DIS-004 | While a moment is disputed, insights shall leave it out. |
| **History and insights** | |
| INS-001 | The app shall list moments newest first, filterable by All, Unanswered, Disputed and Not now. |
| INS-002 | Each week, the app shall show on the phone: moments, who started them, how many happened, the not-now reasons by count, and unanswered ones counted separately. |
| INS-003 | Insights shall describe patterns and reasons, and shall never rank or score a partner. |
| **Store and privacy** | |
| STO-001 | Both store listings shall rate the app 18+ and describe it as a shared journal both partners confirm. |
| STO-002 | The app shall have a privacy policy and a web page for deleting an account. |
