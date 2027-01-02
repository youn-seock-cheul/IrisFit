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
- **Permission Disclosure Invariants (NEVER REMOVE)**:
  - `WellnessHome.kt` MUST always render the Usage Access permission banner (`home_usage_permission_banner`) and `UsageAccessDisclosureDialog` when `!ScreenTimeManager.hasUsageStatsPermission(context)` (`IrisFitQaRegressionTest#wellnessHomeRetainsUsageAccessBannerAndDisclosureDialog` enforces this).
  - Do not remove Health Connect disclosure dialogs or `SettingsTab.kt` permission rows during UI refactors.

## 3. Hard Invariants (learned from real incidents)

### 6-language localization invariant
- `AppLocalization{Ko,En,Ja,Zh,Es,Fr}.kt` (under `app/src/production/kotlin/com/example/myapplication/session/`, NOT `strings.xml`!) hold all UI strings.
- Any user-facing string change MUST update **all 6 files** in the same patch: matching keys, zero duplicate keys, identical `%s`/`%d` format placeholders, and zero unintended Hangul (`[가-힣]`) in non-Ko files.
- When a user reports a typo, grep the key/suffix (e.g. `IA"`, `lumi_dock_badge`) across all `AppLocalization*.kt`.

### Plain-language UX copy
- End users are non-technical (little to no IT knowledge). Never expose dev jargon: `uid`, `클라우드`, `로컬 설정`, `캐시`, `Firestore`, `토큰`, `동기화`, `TTS`.
- Prefer short, scannable summaries over paragraphs — e.g. `[필수확인]` 3-line bullet warnings, concise labels. Say what happened and what the user should do next, in their words.

### Visual & design consistency
- Avoid heavy "box-in-box" text walls; prefer airy layouts, minimal outer borders, subtle `Canvas` visual cues/icons, and collapsible secondary settings (chips/sheets) instead of stacked cards.
- Lumi avatar: use the pastel `R.drawable.lumi_origin_profile_3d`. Do NOT reintroduce the legacy dark-neon `lumi_origin_00` asset (onboarding hero uses `onboarding_lumi_3d`).
- Character selection borders/checkmarks must use `spec.accentColor` (not plain black).
- Where bottom pills overlap scrollable cards, add an inline "scroll more" affordance.

### Error code mapping
- Never collapse distinct repository failure codes into a generic catch-all such as `"Firestore 연결 오류"`.
- Map each code to its own localized message: `profile_missing`, `profile_error`, `handle_not_found`, `invalid_message`, `profile_changed` (see `cheer_err_*` keys in `AppLocalization*.kt`).

### Kotlin `init` / property declaration order (Incident PR #84)
- Kotlin runs `init` blocks and property initializers in **declaration order**. An early `init` that calls a helper reading a delegate declared below (e.g. `currentLang` reading `languageVersion`) throws NPE / uninitialized error at runtime.
- Keep startup `init` logic consolidated **after** all properties it touches (`GuidedSessionViewModel` pattern), and do not break `ViewModelInitOrderTest`.

## 4. Verification Commands
- `./gradlew :app:testDebugUnitTest :app:verifyReleaseBoundary :app:compileReleaseKotlin`

## 5. Good / Bad Case Notes
- **Good (PR #83)**: Replaced every remaining legacy dark-neon Lumi avatar with `lumi_origin_profile_3d` across screens for one pastel identity.
- **Good (PR #81 / #80 / #79)**: Replaced boxed text walls with airy layouts, `Canvas` trajectory visuals and collapsible setting chips; added inline scroll affordance on the eye-training tab.
- **Good (PR #76)**: Account-switch warning rewritten as a 3-line `[Required]` bullet list in all 6 languages instead of a dense paragraph.
- **Bad (PR #84 / #71)**: PR #84 merged a ViewModel whose early `init` read a later-declared delegate (`currentLang` → `languageVersion`); PR #71 added a walking feature + restricted permission that had to be rolled back in PR #73 (see `security-audit.md`).
