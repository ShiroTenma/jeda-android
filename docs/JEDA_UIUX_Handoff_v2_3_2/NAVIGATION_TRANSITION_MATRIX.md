# Navigation transition coverage

Pass means observed route behavior for the listed emulator sample, not a universal frame-time pass. Compose transition specs honor Android animator scale; duration targets are configured values, not MP4 timestamps. Platform windows follow system settings and safety effects run immediately. Default expectations for reduced motion are explicit per row. Timing failure on rapid tabs is retained as an open acceptance issue.

| Source | Target | Mechanism | Forward | Backward | Configured ms | Reduced motion | Native observation | Status |
|---|---|---|---|---|---|---|---|---|
| Home, Apps, Profile | Each other (six directed pairs) | Tabs | Index-based slide and indicator | Index-based slide and indicator | 280 | No JEDA tween at animator scale 0 | Rapid taps settled on Home; visible stalls/indicator lag under emulator load; not a timing pass | Fail |
| Real Profile | Real Sign In | Root mode | Forward 44dp | Reverse 44dp | 260 | No JEDA tween at animator scale 0 | real-auth frames 2–4 and 25–26; system Back and toolbar used | Pass |
| Real Sign In | Real Create Account | Root mode | Forward 44dp | Reverse 44dp | 260 | No JEDA tween at animator scale 0 | real-auth frames 10–12 and 16–18; toolbar/system Back; scale zero recording | Pass |
| Create Account | Profile after successful request | Root mode | Not applicable | Reverse 44dp | 260 | No JEDA tween at animator scale 0 | No isolated authorized backend session | Blocked |
| Preview Profile / preview Sign In | Preview Sign In / Create Account | Screen | Forward 44dp | Reverse 44dp | 260 | No JEDA tween at animator scale 0 | Source audited; mock submission not exercised | Not run |
| Home / Profile | Permissions, Privacy or Insights | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Profile → Insights exercised, Home alternatives source only | Pass for sampled entry |
| Apps | Add apps / App details | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Active/completed picker, system Back, details | Pass |
| Insights | App details / Privacy | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Source only | Not run |
| Profile | Settings | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Routes verified | Pass |
| Settings | Permissions, Goals, Privacy, Help, About, Visual info | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | All entries reached, Android back checked | Pass |
| About | Developer Settings | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Observed and reversed | Pass |
| Developer Settings | Customer simulation | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | simulation-entry-exit frames 2–4; Android back to Developer index | Pass |
| Developer Settings | Protection testing | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Reached and Android back from testing | Pass |
| Developer Settings | Backend / Failure / Diagnostics | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Source only | Not run |
| Backend / Protection testing | Account endpoint / UI Pause preview | QA state | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Source only | Not run |
| Customer simulation | Preview Home | Root mode | Forward 24dp | Reverse 24dp | 240 | No JEDA tween at animator scale 0 | simulation-entry-exit frames 8–9 and 19–21; toolbar/system exit, same page restored | Pass |
| Customer simulation | Preview onboarding | Root mode | Forward 24dp | Reverse 24dp | 240 | No JEDA tween at animator scale 0 | Replay reached; reverse root motion checked from Home | Pass |
| Onboarding step | Next / prior; completion to Home | Step / Screen | Forward 44dp or 56dp on finish | Reverse 44dp | 260 / 300 | No JEDA tween at animator scale 0 | All four steps, one step reversed via Android, finish to preview Home | Pass |
| Preview Profile / Visual sheet | Preview Membership or Plans | Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Profile checked; free sheet route not repeated | Pass for sampled entry |
| Plans / Checkout / Welcome | Checkout / Welcome / Setup; return to Home | Journey / Screen | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | Full successful checkout to Home; decline/cancel/pending visual transitions not repeated | Pass for sampled journey |
| Manage membership | Visual Guard setup | Journey | Forward 56dp | Reverse 56dp | 300 | No JEDA tween at animator scale 0 | membership-setup frames 2–5 and 11–13 with Android Back | Pass |
| Premium Apps / Home / Settings | Visual Guard setup | Sheet / Screen | Vertical hide then forward 56dp; direct from Settings | Reverse 56dp | Material sheet + 300 | No JEDA tween at animator scale 0 | Apps and Android Back verified; Home/Settings not rerun | Pass for Apps |
| Home / Apps | Visual Guard sheet | Modal | Material vertical | Material vertical | Material default | No JEDA tween at animator scale 0 | Active Apps shot; gesture/Back timing not measured | Pass for Apps entry |
| Privacy / QA | Confirmations and drop-downs | Popup / dialog | Native popup or 240ms scale + fade | Platform dismiss | 240 / native | No JEDA tween at animator scale 0 | QA confirm and Cancel, anchored selectors | Pass for QA sample |
| Charts, switches, snackbar, diagnostics | Local state | Micro-interaction | 480 chart, 180 switch, 200 expansion; Material selection/Snackbar | Conceal private data immediately | Mixed | No JEDA tween at animator scale 0 | Filtered totals and privacy behavior observed; timings not exhaustively measured | Pass for privacy sample |
| Any safety route | Actual overlay, stop, revoke, timer end | Safety / OS | Immediate | Immediate | 0 | Immediate by design | Untouched implementation; not executed this revision | Not run |
| Android settings or system consent | Returning to customer/QA | External activity | OS | OS | OS | OS-owned | Operating-system UI unchanged; no actual capture | Not run |
