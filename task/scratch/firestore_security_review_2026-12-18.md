# Firestore Cheer Security Review — 2026-12-18

## Scope and status

This is a static source review of the current Cheer integration draft. It is not a Rules Emulator result, production deployment review, or security approval.

- Android anonymous Auth, Firestore/FID repository, FCM receiver service, Functions handlers, and default-deny rules are present in source.
- Data paths are `users/{uid}`, `handles/{sha256(normalizedHandle)}`, `user_devices/{uid}`, `cheer_messages/{messageId}`, `cheer_reactions/{messageId}`, and server-only `cheer_rate_limits/{uid}`.
- The older rules file allowed public reads and writes. The current candidate rules have not been deployed or emulator-validated; Firestore API lookup previously returned HTTP 403 because the API was disabled.
- The Android `applicationId` is `com.irisfit.app`, while the current `google-services.json` client entry is `com.eyeoverlay.app`. Firebase app startup has not been verified.

## Access model

### users/{uid}

The profile has an exact field allowlist. Only the matching authenticated UID can get, create, or update it. Listing and deletion are denied. Profile and handle writes must be submitted together and must agree through `getAfter()`.

### handles/{handleKey}

Authenticated clients may get a known key; list is denied. Rules verify the owner UID, handle fields, and corresponding post-transaction user profile. Firestore Rules cannot compute SHA-256, so they do not prove that `handleKey` is the hash of `normalizedHandle`.

The client calculates the canonical key. The message Function now independently recomputes the sender and recipient keys and checks the handle mappings before sending. This prevents a message from using a noncanonical key, but the Rules still allow an authenticated user to register a self-owned noncanonical mapping. A callable registration path or equivalent trusted validation is needed if registration-level enforcement is required.

### user_devices/{uid}

Only the matching UID may read or write its own FID document. Listing is denied. Functions read the FID for delivery; FIDs are not logged.

### cheer_messages/{messageId}

The sender creates only a bounded pending message addressed to a registered handle. Only sender and recipient can read it. The recipient may update only acknowledgment time and the allowed `expired`/`overflow` disposition. Delivery fields and other message data are server-owned.

Before sending, the Function validates the document, recomputes canonical handle keys, checks sender and recipient profiles/mappings, applies UID rate limits, and records `sending` then `sent|failed`. Admin SDK writes bypass Rules, so this validation is required.

### cheer_reactions/{messageId}

Rules permit one thanks reaction by the recipient of the referenced message, atomically with acknowledging that message. Client update and delete are denied. The Function now rechecks that the original message exists, is acknowledged, and has matching sender/recipient UIDs before notifying the original sender. It creates no additional cheer inbox item.

### cheer_rate_limits/{uid}

Client read and write are denied. The Function stores a ten-second cooldown and a 24-hour duplicate-recipient window per anonymous UID.

## Static attack review

1. Unauthenticated access to protected collections: denied by the default-deny rules.
2. User A reading User B's profile or FID: denied by UID ownership checks.
3. Client listing handles: denied.
4. User writing a profile or mapping under another UID: denied by owner checks.
5. Message using an unregistered or noncanonical recipient mapping: rejected by mapping checks and server-side SHA-256 recomputation.
6. Sender changing message delivery fields or reading another user's message: denied.
7. Recipient changing immutable message fields or reacting to another user's message: denied by rules and rechecked by the Function.
8. Unknown fields, malformed tags, oversized text, non-pending client status, or invalid acknowledgment transitions: denied by field allowlists and value checks.
9. Client reading or writing server rate-limit documents: denied.
10. Unrelated collections and subcollections: denied by the fallback rule.

## Residual risks and validation status

- Exact-handle gets are enumerable by guessing likely SHA-256 keys and issuing repeated authenticated gets. App Check enforcement or a rate-limited callable lookup should be considered before broad release.
- Rules cannot validate the SHA-256 mapping key during profile registration. The Function rejects invalid canonical mappings at send time, but a trusted registration endpoint would close this gap earlier.
- Per-UID cooldowns can be bypassed by creating a new anonymous identity after clearing app data. Anonymous UID limits reduce accidental spam but do not provide abuse-proof identity.
- The two-slot/ten-item queue, FIFO ordering, and seven-day expiry are applied by the app after loading up to 12 unacknowledged Firestore messages. Expired and overflow items are acknowledged by the recipient; this is not a server queue or Firestore TTL.
- FCM `sent` means the send request was accepted; it does not prove the Android notification appeared.
- Firestore Rules, Functions transactions, and Android integration have not been built, emulator-tested, device-tested, or deployed. Firestore API activation and a matching `com.irisfit.app` Firebase Android config are still required. Anonymous Auth provider activation is also unconfirmed.

These prototype Security Rules are designed to protect private profile and FID records, restrict messages to their sender and recipient, validate writes, and deny unrelated paths. Review and verify them in the Firestore Emulator or Rules Playground before broad release.
