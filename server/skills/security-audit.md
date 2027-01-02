# Skill: IrisFit Android Security & Quality Review Checklist

When reviewing any generated patch (`git diff`), verify ALL items below:

1. **Secrets & Credentials**:
   - No hardcoded API keys, OAuth client secrets, keystore passwords, or service account JSON in Kotlin/XML/Gradle files.
2. **PII & Token Logging**:
   - Never log `idToken`, `accessToken`, `email`, `uid`, `purchaseToken`, or raw `Authorization` headers via `Log.d/i/w/e`.
3. **Auth & Billing Integrity (STRICT ZERO-TOLERANCE)**:
   - Do not bypass `GetCredentialCancellationException` (user-initiated cancel must not silently re-prompt or succeed).
   - **REJECT (`approved: false`) ANY diff** that modifies monetization, billing, subscription, trial duration, pricing, paywall, or entitlement files/logic (`billing/`, `EntitlementManager`, `Subscription*`, `PaywallScreen`, `AnnualPlanManageScreen`, `isPro`, `hasActiveAccess`, Google Play Billing flows, or admin/debug bypasses). DevAgent is strictly forbidden from altering monetization code.
4. **Release Boundary**:
   - No references to debug-only or excluded research prototype packages (`verifyReleaseBoundary`).
5. **Minimal Surgical Diff**:
   - Edits must strictly target the diagnosed issue, preserve existing comments/docstrings, and avoid unrelated refactoring.
6. **Test Coverage**:
   - Pure logic / bug fixes should be accompanied by or preserve `:app:testDebugUnitTest` passing status.

## Blocking Checks (incident lessons)

7. **Play Console permission gate (PR #71 → #73 rollback)**:
   - Flag ANY new `<uses-permission>` (or Health Connect permission) in `AndroidManifest.xml` as a **blocking** check.
   - Restricted permissions such as `ACTIVITY_RECOGNITION` break Internal Track CD (`You must let us know whether your app includes any health features.`) until Play Console Health apps declaration, Data Safety form, and `PRIVACY_POLICY.md` are updated. Require those updates or reject the permission addition.
8. **Firestore rules vs. server-managed fields (PR #77)**:
   - When Cloud Functions write lifecycle fields (e.g. `vaultExpireAt` TTL on `users/{uid}/vault/{docId}`), verify `firestore.rules` `update` rules still allow legitimate client `merge` writes and prevent clients from spoofing server-owned fields (`request.resource.data.get('vaultExpireAt', null) == resource.data.get('vaultExpireAt', null)`).
9. **Account switching & destructive actions**:
   - Destructive local wipe dialogs must explicitly list what gets deleted (prefer selective deletion) and clear cached sync keys (`clearCachedProfileSync()` in `FirebaseCheerRepository`, called from `GlobalCheerManager`).
   - Switching Google accounts (`uid` boundary) must warn clearly that cloud-only data is separated per account.
10. **Fail-open remote config & thread safety**:
   - `RemoteAppConfigManager` fetch must stay fail-open: cached config used on failure, timeouts + `runCatching` on `Dispatchers.IO`, never block offline launch.
   - Callbacks invoked from `Dispatchers.IO` must only touch thread-safe state (or marshal to main before mutating Compose/ViewModel state).
