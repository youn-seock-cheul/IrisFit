# Skill: IrisFit Android Architecture & Build Boundaries

## 1. Source Set Boundaries (`app/build.gradle.kts`)
- Production UI & app code lives in:
  - `app/src/production/kotlin/com/example/myapplication/...`
  - `app/src/main/java/com/example/myapplication/ai`
  - `app/src/main/java/com/example/myapplication/data`
  - `app/src/main/java/com/example/myapplication/reminder`
  - `app/src/main/java/com/example/myapplication/ui/theme`
- **NEVER** import or depend on legacy/research prototype classes outside these directories (`:app:verifyReleaseBoundary` will fail).
- Unit tests live in `app/src/test/java/com/example/myapplication/...`.

## 2. Key Components
- **Google Auth**: `app/src/production/kotlin/com/example/myapplication/data/GoogleAuthManager.kt`
  - Uses AndroidX `CredentialManager` (`GetGoogleIdOption` -> fallback `GetSignInWithGoogleOption` + `ClearCredentialStateRequest` on `[16]` reauth).
  - Preserves `GetCredentialCancellationException`.
- **Billing & Trial**: `EntitlementManager.kt`, `BillingManager.kt`, `PaywallScreen.kt`, `SubscriptionState.kt`
  - Free trial policy: 30 days (`TRIAL_DURATION_DAYS = 30`).
- **On-device AI Coach (Lumi)**: `GeminiNanoCoachManager.kt`, `LumiActionRouter.kt`, `AiCoachBottomSheet.kt`
  - Uses `takeLast(4)` sliding history, `[ACTION:...]` tag stripping, Korean humor & safety guardrails.
- **Localization**: `AppLocalization{Ko,En,Ja,Es,Zh,Fr}.kt` — keep keys aligned across all 6 files when adding UI strings.
- **Permission Disclosure Invariants (NEVER REMOVE)**:
  - `WellnessHome.kt` MUST always render the Usage Access permission banner (`home_usage_permission_banner`) and `UsageAccessDisclosureDialog` when `!ScreenTimeManager.hasUsageStatsPermission(context)` (`IrisFitQaRegressionTest#wellnessHomeRetainsUsageAccessBannerAndDisclosureDialog` enforces this).
  - Do not remove Health Connect disclosure dialogs or `SettingsTab.kt` permission rows during UI refactors.

## 3. Verification Commands
- `./gradlew :app:testDebugUnitTest :app:verifyReleaseBoundary :app:compileReleaseKotlin`
