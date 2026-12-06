# v2.3.1 route and surface audit (before changes)

Reviewed the dirty Android tree (247018a), shared `Theme`/`Type`/`DesignTokens`, the four v2.3.1 specifications and the two local December 6 Samsung samples. Phone sample 10-11-25 includes Apps, account forms/IME and weekly Profile; 10-12-54 shows debug/preview, premium Apps and Visual setup. Sampled footage is not frame timing.

| Source → target | Baseline route / replacement | Baseline motion and issues |
|---|---|---|
| Home ↔ Apps ↔ Profile | Screen plus independent indicator animation on one transition | Opaque layers, but absolute indicator travel vs very short content displacement; pressed ripple clipped to a full-width tab cell |
| Profile → Sign In → Create Account; reverse, guest, success | Root booleans replace entire composition | None; real auth contrasts fixed in baseline, retain cancel/clear and IME |
| Home → Apps/Permissions/Privacy/Today Insights; Profile → Settings/Privacy/Week Insights/Membership | `Screen` and history trail | Customer slide; adapt compact Home and account cards |
| Apps → Add Apps/App detail; Insights → App detail | Customer route | Slide; picker actions commit atomically; detail title/identity duplicated |
| Settings → Permissions/Goals/Privacy/Visual/Help/About → Developer | Customer route | Existing slide; Developer rendered only as active route, so outgoing could disappear |
| Home/Apps → Visual details → Membership (free) or Visual (active preview) | Modal sheet, then `Screen` | Modal native motion, child slide; verify both entry points |
| Developer index → customer simulation/Protection/Backend/Account endpoint/Failure/Diagnostics; Protection → Pause preview | `QaScreen` state changes body/title or returns another composable | None; no back trail from Pause preview |
| Simulation → Preview Home/Onboarding; Exit / system back | Root preview flag | None; return lost Developer subpage |
| Preview Profile → mock Sign In/Create Account | `Screen` + replace with same form type | Existing child slide, register-to-sign-in not tagged backward |
| Replay onboarding steps 1–4 → Home | Inline `step`; then `Screen` | Step content replaced; Back/Skip/Finish preserved |
| Preview Membership: plans → checkout → welcome → setup; pending/cancel/fail → manage; manage → plans/checkout/setup | Inline `Journey` | None; setup from Apps/Settings does use child slide; master mixed into app section |
| Privacy confirmations / QA confirmations, picker/presets, period/visual reveals, raw logs, Snackbar | Dialogs/dropdowns/local state | Audit platform transitions, semantics and immediate concealment |
| Android settings/consent/sharing/file picker/launcher, QA target, real overlay | OS-owned or separate activity/window | No artificial JEDA delay; secure flag and deadlines untouched |
