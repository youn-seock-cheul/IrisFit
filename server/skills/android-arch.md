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
- **On-device AI Coach (Lumi)**: `GeminiNanoCoachManager.kt`, `LumiActionRouter.kt`, `AiCoachBottomSheet.kt`, `IrisBuddyFloatingView.kt`, `IrisBuddyOverlayService.kt`
  - **CRITICAL SPELLING**: In code and localization files, Korean `"루미"` is ALWAYS spelled **`Lumi`** (with `L`, NEVER `Rumi`), even if a user writes `"Rumi"` in feedback!
  - Uses `takeLast(4)` sliding history, `[ACTION:...]` tag stripping, Korean humor & safety guardrails.
- **Localization**: `AppLocalization{Ko,En,Ja,Es,Zh,Fr}.kt` (NOT `strings.xml`!) — all UI strings live in these 6 Kotlin files. Keep keys aligned across all 6 files. When a user reports a typo (e.g. `IA` vs `AI`, `lumi_dock_badge`), grep for the suffix/key (`IA"`, `lumi_dock_badge`, `Lumi IA`) across `AppLocalization*.kt`.
- **Permission Disclosure Invariants (NEVER REMOVE)**:
  - `WellnessHome.kt` MUST always render the Usage Access permission banner (`home_usage_permission_banner`) and `UsageAccessDisclosureDialog` when `!ScreenTimeManager.hasUsageStatsPermission(context)` (`IrisFitQaRegressionTest#wellnessHomeRetainsUsageAccessBannerAndDisclosureDialog` enforces this).
  - Do not remove Health Connect disclosure dialogs or `SettingsTab.kt` permission rows during UI refactors.

## 3. Verification Commands
- `./gradlew :app:testDebugUnitTest :app:verifyReleaseBoundary :app:compileReleaseKotlin`
