# v2.3.3 regression results — December 6, 2026

PASS is scoped to the named scenario and environment. Native media names are relative to `native/`; Android XML names are under `android-tests/`. No prior revision manual pass carried over.

| ID | Expected scenario | Environment | Verdict | Observed | Evidence |
| --- | --- | --- | --- | --- | --- |
| RC-01a | Dark cold-launch to guest Home | Emulator | PASS | Verified installed cold start and reached Home; splash frames not extracted. | after-home.png |
| RC-01b | Galaxy A06 launcher mask and splash appearance | Galaxy A06 | BLOCKED | No attached handset; prior clip is v2.3.2. | PERFORMANCE_REPORT.md |
| RC-02a | All six directed tab destinations and immediate selection | Emulator | PASS | Every distinct pair reached correct heading and selected accessibility item. | tabs-all-pairs.mp4 |
| RC-02b | Press footprint and no intermediate lag on physical device | Galaxy A06 | BLOCKED | Pill footprint defined separately from the 58dp interaction cell. No physical press/frame sample. | CustomerMotion.kt |
| RC-03 | Rapid reversals and repeated same-tab taps | Emulator | PASS | Quick Apps/Profile/Apps/Home/Home rounds ended with Home selected; frame rate varies. | tabs-rapid.mp4; raw gfxinfo |
| RC-04a | Guest start | Emulator | PASS | Guest preview launch and bidirectional mode clip. | mode-guest.mp4 |
| RC-04b | Registered active Shield+ start | Emulator | PASS | Fresh registered/heavy/active Profile displayed Preview customer; route recorded. | profile-registered-heavy.png; mode-active-nested.mp4 |
| RC-04c | Expired membership preset | Emulator | PASS | Expired launch followed by preview plan flow. | mode-expired-home.mp4 |
| RC-05a | Toolbar exit from Home and nested Visual setup | Emulator | PASS | Returned to same simulation workspace, not the developer index. | mode-guest.mp4; mode-active-nested.mp4 |
| RC-05b | System Back root exit; nested Back first goes up | Emulator | PASS | Root Back restored simulation; app-detail system Back returned to Insights. | mode-expired-home.mp4; chart-revisit.mp4 |
| RC-06a | Starting registered, sign-out and resume | Emulator | PASS | Fresh registered, current guest after sign-out, guest resumed while preset remained registered. | simulation-resumed-guest.png |
| RC-06b | Preset change | Emulator | PASS | Changing activity/membership presets selected a new scenario; no real writes. | shield-plans.png; native-results.json |
| RC-06c | Mock form submit and Reset preview button | Emulator | NOT RUN | Mock identity policy exercised; mock form submission and explicit reset button not executed. | PreviewScenarioTest.xml |
| RC-07a | Visual master on with zero app scope | Emulator | PASS | Explicit choose-apps message, projection inactive. | visual-no-scope-on.png |
| RC-07b | Scope retained across off/on | Emulator | PASS | Photo feed switch stayed checked when master off; on restored configured message. | visual-enabled-selection-kept.png |
| RC-07c | Scroll with empty scope; real binding/backend failure | Emulator | NOT RUN | State helper validated; actual monitoring not armed. | InteractionPolishTest.xml |
| RC-08a | Empty detail vs history disabled Home | Emulator | PASS | Compact empty app plot and disabled-history setup were distinct. | empty-app-detail.png; history-disabled-home.png |
| RC-08b | Every empty/disabled variant on all four charts | Emulator | NOT RUN | Representative cases only. | SCREEN_INVENTORY.md |
| RC-09a | Heavy daily/weekly and per-app totals | Emulator and JVM | PASS | Native 17 daily / 113 weekly; deterministic test 9+8 / 57+56, matching bucket/detail totals. | preview-active-heavy-home.png; profile-registered-heavy.png; PreviewScenarioTest.xml |
| RC-09b | Typical preview values | Emulator | PASS | Guest fixture Home displayed 8; mixed fixture hidden weekly total 32 uses same Mindful fixture. | mode-guest.mp4; insights-hidden-32.png |
| RC-10 | Mixed history hide/reveal/conceal | Emulator and JVM | PASS | Weekly 32 → 36 → 32; concealed hierarchy had no Visual count. Chart state re-keyed before drawing; all downstream aggregation privacy JVM tests ran. | insights-revealed-36.png; insights-reconcealed-32.png; ActivityDataTest.xml |
| RC-11a | Unchanged app-detail and Insights revisit | Emulator | PASS | Populated bars on early sampled frames, no repeated zero-entrance seen. | chart-revisit.mp4 |
| RC-11b | Change period/dataset animates | JVM | PASS | Presentation decision tests distinguish same snapshot and period/revision change. Native period-animation timing not run. | ChartPresentationTest.xml |
| RC-12a | Preview exit and provider separation | Emulator | PASS | Four scoped stores unchanged; no active projection. New preview provider cannot inherit previous chart visits. | native-results.json; ChartPresentationTest.xml |
| RC-12b | Real account switch and destructive-history confirmation | Emulator | NOT RUN | In-memory visit invalidation audited; actual sign-in and deletion not executed. | SupportPages.kt; MainActivity.kt |
| RC-13 | Picker search, multiple selection, confirmation, completion | Emulator preview | PASS | Search excluded browser for journal query, committed two preview choices, then completed picker. | picker-active.png; picker-complete.png |
| RC-14a | Preview remove and Undo | Emulator preview | PASS | Photo journal removed and restored via Undo. | picker-undo.png |
| RC-14b | Real installed app restart persistence | Emulator | NOT RUN | Demo state is intentionally in memory; real install choices not modified. | AppSelectionTest.xml |
| RC-15a | Free/premium Apps and independent switch scope | Emulator | PASS | Ordinary guest Apps and Shield+ fixture Apps; per-app Visual preference separate from master. | tabs-all-pairs.mp4; mode-active-nested.mp4 |
| RC-15b | New long-name full screen sweep | Emulator | NOT RUN | Historical sample remains v2.3.2; no current long-name stress sweep. | SCREEN_INVENTORY.md |
| RC-16a | Real auth Profile/Sign In/Create Account forward/back | Emulator | PASS | Zero-scale route round trip; Sign In invalid email at 320dp/200% with IME. | auth-zero.mp4; auth-320dp-200-ime-error.png |
| RC-16b | Mock auth navigation, auth normal-scale repeat, every validation case | Emulator | NOT RUN | Contracts and form styles unchanged; see prior-version results separately. | AuthPresentationTest.xml |
| RC-17 | Actual auth register/login/logout/restore and offline retry | Real endpoint | BLOCKED | No verified authorized test endpoint or fresh test account for these mobile checks. Backend HTTP test-client cases are separate. | backend-tests.xml |
| RC-18 | Replay onboarding all four steps and reverse | Emulator | PASS | All four steps reached, Android Back returned from app choice to guard choice; Finish returned to preview Home. | onboarding-step1.png; onboarding-step4.png |
| RC-19 | Expired → plans → checkout → welcome → setup → Home | Emulator preview | PASS | Monthly selection, mock success, setup, returned to Shield+ Home. | shield-plans.png; shield-welcome.png; shield-post-checkout-setup.png |
| RC-20a | Lifecycle policies | JVM | PASS | Prior preview membership tests rerun against current source. | PreviewMembershipTest.xml |
| RC-20b | Cancel, decline, pending, expiry, restoration UI branches | Emulator | NOT RUN | Expired preset and happy purchase observed; other native lifecycle paths not repeated. | SCREEN_INVENTORY.md |
| RC-21a | Home and Apps sheet to setup | Emulator | PASS | Both paths reached Master preference, then exited; Apps path recorded. | mode-active-nested.mp4 |
| RC-21b | Welcome to setup | Emulator | PASS | Mock checkout setup completed. | shield-post-checkout-setup.png |
| RC-21c | Membership and Settings setup | Emulator | PASS | Membership → Setup → Android Back; Settings → Setup → toolbar Back restored each origin. | setup-from-membership.png; setup-from-settings.png |
| RC-22a | Profile → Settings → About → Developer Settings → Customer simulation | Emulator | PASS | Reached nested simulation and returned to original route after exit. | after-simulation-start.png |
| RC-22b | Other Settings and unsampled QA tools | Emulator | NOT RUN | Route audit complete; native interaction sweep incomplete. | SCREEN_INVENTORY.md |
| RC-23a | Undo feedback returned to active Apps | Emulator | PASS | Actual demo restore with Undo verified. | picker-undo.png |
| RC-23b | Goals save/error/retry and other feedback scopes | Emulator | NOT RUN | No fault injection or real settings mutation. | MainActivity.kt |
| RC-24a | 320/360/390/412dp and representative scale | Emulator | PASS | Measured 320.0/360.0/390.5/411.4dp at 200/100/130/100%; Home CTA ≥48dp; 320dp auth submit/IME. | native-results.json |
| RC-24b | All-screen font, overflow, inset and keyboard sweep | Emulator | NOT RUN | Samples do not establish all-screen coverage. | SCREEN_INVENTORY.md |
| RC-25a | Zero-scale root mode/auth/tab | Emulator | PASS | Scale readback 0; representative routes settled; restored all three to 1. | mode-zero.mp4; auth-zero.mp4; native-results.json |
| RC-25b | TalkBack, zero-scale chart/sheet/dialog | Emulator | NOT RUN | Hierarchy labels checked, not TalkBack focus/speech. | PERFORMANCE_REPORT.md |
| RC-26 | Actual direct overlays and response injection, both guards | Emulator / phone | NOT RUN | No arming, overlay policy unchanged; previous academic results preserved. | ACADEMIC_QA_SETUP.md |
| RC-27a | Controlled FDS/RRS inputs | Backend local runner | PASS | 17 cases total: 3 controlled FDS, 2 controlled RRS, 12 downstream boundary cases. Classifier fixture not supplied. | engine-cases.json |
| RC-27b | Controlled Android/backend HTTP integration | Device and QA server | NOT RUN | Runner is in-process, not device transport or live collection. | ACADEMIC_QA_SETUP.md |
| RC-28 | Live Scroll Guard | Device and QA server | BLOCKED | Approved launchable target, binding and real backend session were not established. | ACADEMIC_QA_SETUP.md |
| RC-29 | Authorized live Visual Guard | Device and QA server | BLOCKED | Verified QA account, approved target and Android sharing consent were not established. | ACADEMIC_QA_SETUP.md |
| RC-30a | Stale responses and monitoring policy regressions | Android JVM / backend | PASS | Existing focused observation, pause, policy and backend tests rerun. | android-tests/; backend-tests.xml |
| RC-30b | Real permission revoke, server failure/recovery and delayed overlay | Device and QA server | NOT RUN | No live testing in this revision. Private chart concealment tested under RC-10. | ACADEMIC_QA_SETUP.md |
| RC-31 | Release isolation | APK/manifest | PASS | Debug markers present only in debug APK; cleartext disabled; no capture service or permission in release. | verified-build.json |
| RC-32a | Matched AVD tab and mode workload | Emulator | PASS | Raw data collected. Fewer rendered tab frames but rapid/mode jank still varies; smoothness not certified. | PERFORMANCE_REPORT.md |
| RC-32b | Galaxy A06 and matched chart workload | Physical / emulator | BLOCKED | Phone absent; no matched chart frame-stat workload available. | PERFORMANCE_REPORT.md |
| RC-22c | Developer protection-testing score selectors and visible IME | Emulator | PASS | FDS and RRS both produced decimal input type 0x2002 with Run reachable. Confirmations were canceled, not armed. | qa-fds-ime.png; qa-rrs-ime.png |
