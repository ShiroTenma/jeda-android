# Performance — JEDA v2.3.3

Date: December 6, 2026. Physical Galaxy A06 performance: **BLOCKED**. Only the local Android 15 AVD (`JEDA_v21_QA`, x86_64, 720×1560, 294 dpi, host renderer configuration, reported 60 Hz / 16.67 ms nominal refresh interval) was available over ADB. Both APKs were debug and package data was kept. AVD power saver was off at closeout; no comparative physical thermal data. Baseline and candidate APK identities are in `baseline.json` and `verified-build.json`.

## Method and result

In the already-launched real guest UI, reset `dumpsys gfxinfo com.jeda.android`, issue fixed ADB input, then read `dumpsys gfxinfo com.jeda.android framestats`. No screen recording, mirroring or hierarchy dumps during timing. Repeat each tab workload three times. Ordinary: Apps → Profile → Home ×4, 480 ms pause after each tap. Rapid: Apps → Profile → Apps → Home → Home ×4, 60 ms requested pause plus shell/input overhead. Tabs used the same hit coordinates. Mode: three cycles of Simulation → Home → Simulation, 820 ms pause between actions, after one warm cycle. Mode is one sample each; workload equivalent but launcher controls changed positions and layout. No controlled host load or physical thermal matching; the first baseline runs preceded the build, others followed. Cold launches are excluded. Values are Android framework frame stats, not video FPS. Preserve all runs rather than selecting a favorable one.

| Run | Frames | Jank | p50 | p90 | p95 | p99 |
| --- | --- | --- | --- | --- | --- | --- |
| v232-tabs-ordinary-1 | 376 | 7 (1.86%) | 18ms | 32ms | 40ms | 150ms |
| v232-tabs-rapid-1 | 171 | 6 (3.51%) | 25ms | 46ms | 73ms | 150ms |
| v232-tabs-ordinary-2 | 395 | 73 (18.48%) | 34ms | 65ms | 117ms | 200ms |
| v232-tabs-ordinary-3 | 365 | 56 (15.34%) | 32ms | 65ms | 81ms | 250ms |
| v232-tabs-rapid-2 | 197 | 65 (32.99%) | 34ms | 113ms | 150ms | 300ms |
| v232-tabs-rapid-3 | 200 | 80 (40.00%) | 36ms | 150ms | 250ms | 700ms |
| v232-preview-mode-1 | 139 | 20 (14.39%) | 27ms | 61ms | 89ms | 133ms |
| v233-tabs-ordinary-1 | 207 | 19 (9.18%) | 26ms | 65ms | 93ms | 450ms |
| v233-tabs-rapid-1 | 111 | 39 (35.14%) | 34ms | 133ms | 150ms | 200ms |
| v233-tabs-ordinary-2 | 216 | 32 (14.81%) | 28ms | 61ms | 81ms | 117ms |
| v233-tabs-rapid-2 | 111 | 45 (40.54%) | 44ms | 101ms | 150ms | 250ms |
| v233-tabs-ordinary-3 | 227 | 19 (8.37%) | 25ms | 40ms | 48ms | 69ms |
| v233-tabs-rapid-3 | 142 | 20 (14.08%) | 27ms | 57ms | 61ms | 69ms |
| v233-preview-mode-1 | 129 | 26 (20.16%) | 32ms | 85ms | 117ms | 250ms |

The candidate rendered fewer frames for the fixed tab commands, which is consistent with doing less concurrent animation work, not proof of smoother motion. Ordinary tab median run had fewer janky frames; rapid results varied substantially and the candidate preview sample was worse on jank/tails. No across-the-board performance improvement established. Charts were visually checked for replay on the candidate; matched baseline chart workload frame stats were not captured. No CPU/GPU attribution or Galaxy A06 conclusion is inferred. Timing acceptance remains open.

## Motion vs timing

`native/tabs-all-pairs.mp4` shows sampled directional offsets and settled tabs, with no sampled full-screen blank or retained second page. `native/tabs-rapid.mp4` is a final-destination stress sample, not a rendered-every-frame assertion. `mode-guest.mp4` frames 2–7 and 15–18, `mode-active-nested.mp4` frames 2–7 and 58–60, and `mode-expired-home.mp4` contain mode-change samples; the neutral edge is intentional and retains no outgoing content. `chart-revisit.mp4` frames 3, 14, 28 and 43 show pre-populated plots on revisits. Clip encoding is sparse and may have duplicate timing stamps. Do not analyze as a GPU trace.

Animator, window and transition settings were read, set to 0 on the emulator, then restored to 1 in `finally`. Representative mode, tab and actual auth routes settled correctly; `mode-zero.mp4` and `auth-zero.mp4` are visual probes. Dedicated zero-scale chart/sheet/dialog runs remain not run. Galaxy A06: use the same debug-to-debug scenario workload with recording/mirroring off, note refresh and thermal status, and do three warmed repeats per workflow. For ordinary tabs, a separately signed release-like benchmark can be compared build-type for build-type without exposing QA bindings.
