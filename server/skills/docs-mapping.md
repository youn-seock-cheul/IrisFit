# Skill: IrisFit Docs Synchronization Mapping

When code changes are approved and verified, update ONLY the matching doc(s) if behavior, policy, or architecture changed:

- `Core / Theme / Navigation / Design System` -> `docs/design/01_core_and_design_system.md`
- `Home / Battery / Dashboard` -> `docs/design/02_home_tab.md`
- `Eye Gym / Vision / Exam / Camera` -> `docs/design/03_gym_and_vision.md`
- `Cheer / Friends / Deep Links` -> `docs/design/04_cheer_tab.md`
- `Billing / Trial / Paywall / EntitlementManager` -> `docs/design/05_pro_and_billing.md`
- `Settings / GoogleAuthManager / Admin` -> `docs/design/06_settings_and_admin.md`
- `Lumi AI / GeminiNanoCoachManager / AiCoachBottomSheet` -> `docs/design/07_ai_coach_lumi.md`
- `Widgets / Reminders / Tiles` -> `docs/design/08_widgets_and_system.md`
- `Ops Server / Workflows / Sub-Agents` -> `docs/ops_ai_pipeline_architecture.md`

Other repo docs (verify existence before editing; do not invent paths):
- `PRIVACY_POLICY.md`, `Release_QA_Checklist.md`, `Product_Requirements_Status.md`
- `docs/OVERLAY_CAMERA_SCOPE.ko.md`, `docs/PLAY_CONSOLE_DECLARATIONS_DRAFT.md`, `docs/PHASE_1_PLAY_DEPLOY_AND_TELEMETRY.md`

Keep doc updates concise (1-5 bullet lines under the relevant section) and never invent unverified behavior.

## Checklist
- **Unmerged / rolled-back features**: Mark accurately. Example: walking detection + red-tinted dust Lumi (PR #71) was reverted by PR #73 pending the Play Console Health apps declaration; do not document it as shipped.
- **User-facing copy**: Summaries in docs must stay aligned with the 6-language localization (`AppLocalization{Ko,En,Ja,Zh,Es,Fr}.kt`) — describe the user-visible wording, not internal jargon.
- **Retention policy**: When documenting cloud backup/Lumi Friends vault, note `vaultExpireAt` (+365-day TTL after entitlement ends; cleared on resubscribe; server-written, see `functions/index.js` and `firestore.rules`).
- **Permissions**: If a doc mentions an Android permission, confirm it exists in `app/src/main/AndroidManifest.xml` at that commit.
