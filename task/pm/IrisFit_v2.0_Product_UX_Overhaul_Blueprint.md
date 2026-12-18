# IrisFit v2.0 Product & UX Overhaul Master Blueprint

**Date:** 2026-12-15  
**Owner:** Senior PM (Android)  
**Scope:** Resolves all 6 user-raised UX, Clinical Eye-Care, Health Sync, Pro Insights, Collection, and Lumi Companion issues.

## Key Engineering & UX Deliverables
1. **Sleep Sync & Calibration (`#1`)**:
   - System Health Connect support (`AndroidManifest.xml` `<queries>` for `com.google.android.healthconnect.controller` and `com.sec.android.app.shealth`, `HealthConnectClient.getSdkStatus(context)` fallback).
   - 48h query window + 36h fallback wake window in `HealthConnectManager.kt` so post-midnight checks (e.g., 01:07 AM) do not drop previous morning's sleep.
   - Accept single-type Health Connect permission (`READ_SLEEP || READ_STEPS`) in `hasAllPermissions()`.
   - Wire `effectiveHealthSignals` into `GuidedSessionViewModel.eyeBatteryStats` instead of empty `HealthBatterySignals()`, add 1-tap `manualSleepMinutes` calibration + Home sync/connect card.
2. **4-Pillar Eye Care & 3 Unified Entry Points (`#2`)**:
   - Upgrade `EyeGymGameScreen` with live phase coaching for 20-20-20 alternating near/far gaze + 2s conscious complete blink reset.
   - Remove blocking `COUNTDOWN` & trapped back loop in `SmoothPursuitGameScreen` + `MainActivity`; expose `pursuit_start` and `gym_stop` cleanly.
   - Upgrade `GymTab` with Situation Quick-Start cards, 4-Pillar Eye Science breakdown, direct start buttons, and `EyeExamScreen` access.
   - Upgrade `AiCoachBottomSheet` / `ChatBubbleItem` with dual action chips (`Focus & Blink 20s`, `3D Gaze Stretch 20s`).
3. **Collection & Pro Lounge (`#3`, `#4`) + Settings Cleanup (`#5`)**:
   - Replace Pro placeholder dummy values with real 24h fatigue breakdown, 7-day habit rhythm chart, and **Iris Aura & 10 Dynamic App Launcher Icon Sanctuary** (`DynamicIconManager`).
   - Remove redundant sales banner cards from `SettingsTab.kt`, keeping a single clean membership status row.
4. **Lumi Character & Living Dock (`#6`)**:
   - Fix `growthProgress = 0f` invisible-dot bug in `IrisBuddyFloatingView.kt`, stop random screen-roaming, add rich contextual coach pill, and upgrade `LumiAvatarCanvas.kt` with twin starlight sprout antenna, crystal halo, and luminous iris eyes.
