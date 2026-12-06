# v2.3.3 navigation transition matrix

Source inventory carried forward from v2.3.2 with separate tab pairs, preview scenarios and Visual Guard origins. Durations are source configuration, not MP4 timestamps. Route PASS is bounded to the noted native sample. Performance and TalkBack acceptance are separate.

| Source | Target | Mechanism | Forward | Backward | Configured ms | Reduced motion | New native observation | Status |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| Preview Profile / preview Sign In | Preview Sign In / Create Account | Screen | Forward 44dp | Reverse 44dp | 260 | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Home / Profile | Permissions, Privacy or Insights | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Apps | Add apps / App details | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Preview picker and chart-revisit clips, system Back. | PASS |
| Insights | App details / Privacy | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Profile | Settings | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Reached Settings in real and preview routes. | PASS |
| Settings | Permissions, Goals, Privacy, Help, About, Visual info | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| About | Developer Settings | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Paths used in native regression; no physical result. | PASS |
| Developer Settings | Customer simulation | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Paths used in native regression; no physical result. | PASS |
| Developer Settings | Protection testing | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Paths used in native regression; no physical result. | PASS |
| Developer Settings | Backend / Failure / Diagnostics | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Backend / Protection testing | Account endpoint / UI Pause preview | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Preview Profile / Visual sheet | Preview Membership or Plans | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Plans / Checkout / Welcome | Checkout / Welcome / Setup; return to Home | Journey / Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Mock success to setup and Home; other outcomes not run. | PASS |
| Home / Apps | Visual Guard sheet | Modal | Material vertical | Material vertical | Material default | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Privacy / QA | Confirmations and drop-downs | Popup / dialog | Native popup or 240ms scale + fade | Platform dismiss | 240 / native | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Charts, switches, snackbar, diagnostics | Local state | Micro-interaction | 480 chart, 180 switch, 200 expansion; Material selection/Snackbar | Conceal private data immediately | Mixed | No JEDA tween at animator scale 0 | Route configured; native proof not carried forward. | NOT RUN |
| Any safety route | Actual overlay, stop, revoke, timer end | Safety / OS | Immediate | Immediate | 0 | Immediate by design | Route configured; native proof not carried forward. | NOT RUN |
| Android settings or system consent | Returning to customer/QA | External activity | OS | OS | OS | OS-owned | Route configured; native proof not carried forward. | NOT RUN |
| Home | Apps | Shared tab cursor | Index-direction ±28dp per tab | Select original tab | 280 | No JEDA tween at scale 0 | tabs-all-pairs.mp4; selected semantics verified. Physical intermediate timing not certified. | PASS |
| Apps | Home | Shared tab cursor | Index-direction ±28dp per tab | Select original tab | 280 | No JEDA tween at scale 0 | tabs-all-pairs.mp4; selected semantics verified. Physical intermediate timing not certified. | PASS |
| Home | Profile | Shared tab cursor | Index-direction ±28dp per tab | Select original tab | 280 | No JEDA tween at scale 0 | tabs-all-pairs.mp4; selected semantics verified. Physical intermediate timing not certified. | PASS |
| Profile | Home | Shared tab cursor | Index-direction ±28dp per tab | Select original tab | 280 | No JEDA tween at scale 0 | tabs-all-pairs.mp4; selected semantics verified. Physical intermediate timing not certified. | PASS |
| Profile | Apps | Shared tab cursor | Index-direction ±28dp per tab | Select original tab | 280 | No JEDA tween at scale 0 | tabs-all-pairs.mp4; selected semantics verified. Physical intermediate timing not certified. | PASS |
| Apps | Profile | Shared tab cursor | Index-direction ±28dp per tab | Select original tab | 280 | No JEDA tween at scale 0 | tabs-all-pairs.mp4; selected semantics verified. Physical intermediate timing not certified. | PASS |
| Simulation (guest) | Preview Home | Provider mode | 76dp on neutral surface | Reverse slide to same workspace | 240 | No JEDA tween at scale 0 | mode-guest.mp4; no outgoing provider content retained. | PASS |
| Simulation (registered, active) | Preview Home | Provider mode | 76dp on neutral surface | Reverse slide to same workspace | 240 | No JEDA tween at scale 0 | mode-active-nested.mp4; no outgoing provider content retained. | PASS |
| Simulation (expired) | Preview Home | Provider mode | 76dp on neutral surface | Reverse slide to same workspace | 240 | No JEDA tween at scale 0 | mode-expired-home.mp4; no outgoing provider content retained. | PASS |
| Simulation replay | Onboarding step one | Provider mode | 76dp on neutral surface | Reverse slide to same workspace | 240 | No JEDA tween at scale 0 | onboarding-step1.png; no outgoing provider content retained. | PASS |
| Preview Home / toolbar | Original Simulation screen | Provider mode | Reverse slide | Forward enter on next explicit action | 240 | No JEDA tween at scale 0 | mode-guest.mp4; restored original real subpage. | PASS |
| Preview Home / Android Back | Original Simulation screen | Provider mode | Reverse slide | Forward enter on next explicit action | 240 | No JEDA tween at scale 0 | mode-expired-home.mp4; restored original real subpage. | PASS |
| Preview Visual setup / Exit preview | Original Simulation screen | Provider mode | Reverse slide | Forward enter on next explicit action | 240 | No JEDA tween at scale 0 | mode-active-nested.mp4; restored original real subpage. | PASS |
| Home sheet | Visual Guard setup | Screen or Journey | 56dp directional, sheet hides first where used | Reverse to origin as applicable | 300 | No JEDA tween at scale 0 | visual-no-scope-on.png; Exit preview verified. | PASS |
| Apps sheet | Visual Guard setup | Screen or Journey | 56dp directional, sheet hides first where used | Reverse to origin as applicable | 300 | No JEDA tween at scale 0 | mode-active-nested.mp4; Exit preview verified. | PASS |
| Membership | Visual Guard setup | Screen or Journey | 56dp directional, sheet hides first where used | Reverse to origin as applicable | 300 | No JEDA tween at scale 0 | setup-from-membership.png; Android Back. | PASS |
| Settings | Visual Guard setup | Screen or Journey | 56dp directional, sheet hides first where used | Reverse to origin as applicable | 300 | No JEDA tween at scale 0 | setup-from-settings.png; Toolbar Back. | PASS |
| Shield+ welcome | Visual Guard setup | Screen or Journey | 56dp directional, sheet hides first where used | Reverse to origin as applicable | 300 | No JEDA tween at scale 0 | shield-post-checkout-setup.png; Done → Home. | PASS |
| Onboarding step 1/2/3/4 | Next or previous step / Home | Step route | 44dp slide; finish to Home | Android Back 3 → 2 sampled | 260/300 | No JEDA tween at scale 0 | All four steps reached; skip and zero-scale not separately run. | PASS |
| Insights | App details → Insights | Screen/chart | Shared motion | Back/Cancel | 300 | No JEDA tween at scale 0 | chart-revisit.mp4; no sampled initial zero fill on revisits. | PASS |
| Developer testing | Score confirmation | Dialog | Shared motion | Back/Cancel | 240 | No JEDA tween at scale 0 | Both editors open confirm and Cancel, zero-scale not run. | PASS |
