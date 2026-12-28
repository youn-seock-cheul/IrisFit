# Skill: IrisFit Android Security & Quality Review Checklist

When reviewing any generated patch (`git diff`), verify ALL items below:

1. **Secrets & Credentials**:
   - No hardcoded API keys, OAuth client secrets, keystore passwords, or service account JSON in Kotlin/XML/Gradle files.
2. **PII & Token Logging**:
   - Never log `idToken`, `accessToken`, `email`, `uid`, `purchaseToken`, or raw `Authorization` headers via `Log.d/i/w/e`.
3. **Auth & Billing Integrity**:
   - Do not bypass `GetCredentialCancellationException` (user-initiated cancel must not silently re-prompt or succeed).
   - Do not weaken `EntitlementManager` trial/subscription checks or expose admin/debug bypasses in release builds.
4. **Release Boundary**:
   - No references to debug-only or excluded research prototype packages (`verifyReleaseBoundary`).
5. **Minimal Surgical Diff**:
   - Edits must strictly target the diagnosed issue, preserve existing comments/docstrings, and avoid unrelated refactoring.
6. **Test Coverage**:
   - Pure logic / bug fixes should be accompanied by or preserve `:app:testDebugUnitTest` passing status.
