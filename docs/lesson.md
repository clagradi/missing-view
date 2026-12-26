# Prediction lesson (0.4.0)

The default lesson separates decisions from inspection. This does not change the occupancy-grid solver or the fixed built-in reference specimen.

| State | Visible information | Decision |
| --- | --- | --- |
| Diagnose | Neutral case name and three input silhouettes; no witnesses, counts, verdict or conflict highlight | One / several / no compatible shapes |
| Plan | Diagnosis feedback and the original anchored A/B witnesses, optionally separated; selected projection rays | Select a layer, then commit with Test this plane |
| Compare | The committed section and its agreement/difference for original A/B | Choose another layer or record a distinguishing reference section |
| Reassess | Original A explicitly rejected and original B retained; no remaining required/optional count yet | Does one surviving example prove uniqueness? |
| Explain | Original B and a distinct valid C, a highlighted difference outside measured sections, and exact remaining required/optional cells | Compare the retained section or review rejected A without leaving Practice |

Moving the probe does not reveal a new section in the lesson. The learner is never asked to know the hidden reference specimen. A/B are immutable examples from the initial observations, including after a measurement. Free exploration uses explicitly recomputed role labels, current maximum and current alternative, instead of silently reassigning A/B.

Selecting a grid cell highlights its projection ray in the object and the occupied cells on that ray. Front projects along Z, right along X, top along Y. Empty cells exclude all ray positions. A marked cell with no permitted voxel explains a contradiction. PICO also offers accessible ray buttons, cycling the cells of each view.

`Lesson.kt` and `preview/lesson.mjs` implement the decision contract; tests cover disallowed premature measurements, agreeing/differing sections, reference rejection and residual ambiguity. `scripts/preview-smoke.js` checks visible/accessibility state, anchored identities, ray inspection, free exploration, cancelled pointer input, mobile layout and GPU buffer stability. Pass it a private evidence directory. `scripts/native-lesson-smoke.py` checks received official PICO emulator UI; `scripts/native-smoke.py` retains the free-exploration/guide checks and accepts the 0.2.0 entry flow.

Native build and browser preview are separate implementations. A browser pass does not establish a native pass. The [verification record for 0.2.0](verification-0.2.md) describes the earlier APK. No learner study or measured educational improvement is claimed.


## Constructive counterexample after the final answer

The final answer is committed before C is generated or exposed. A wrong `One shape` answer therefore receives a physical counterexample in Practice: the left stage shows C and the right stage keeps original B. C is selected from the current solver witnesses, must differ from B, and must reproduce every input view and retained exact section. Neither original A nor B is mutated or silently relabelled.

The first B/C comparison opens an unmeasured layer containing their difference. An occupied cell is highlighted in B and its empty position is outlined in C. The retained section stays marked in teal; the current comparison is gold. Selecting the measured Middle section shows the same eight occupied cells in both shapes without adding an observation. `Review rejected A` restores original A on the left at the measured section; `Show valid C` returns to the constructive disproof. There is no need to change learning mode.

The factory returns no C before the final decision, for unique/inconsistent observations, or when the retained evidence rejects original B. Kotlin and JS tests check this gate, immutable identities, a real difference outside measured layers, and conformance to all projections and sections. Unique and impossible Explore cases do not describe a nonexistent current alternative.

## Historical 0.3.0 verification, 26 December 2026

The frozen development APK is 0.3.0, version code 3, SHA-256 `68f5b468348d8e519b945cd8f9cfee4dc0ca9033095325295428cdc4f02b4c3d`. Its existing debug signing certificate matches 0.2.0. It has not replaced the published 0.2.0 release.

The unchanged geometry/decision contract passed 13 Kotlin tests and 8 JavaScript tests. The browser passed 44 workflow/accessibility checks and an actual probe pointer drag; 60 section toggles kept 26 WebGL buffers without accumulation. The complete native lesson passed 19 actions before an exploration-only copy patch. The frozen APK then passed 19 free-exploration actions and a targeted complete lesson with an actual controller-ray Lower-to-Middle drag on official PICO Emulator 6.3.1. Received app logs, hidden-section state before testing, the 9/8 comparison, anchored A/B identities and remaining ambiguity agreed. The installed base APK hash matched the artifact above.

The host drag receipt alone did not establish delivery: an initial attempt produced no app event. A repeat after the documented emulator Back recovery reached the app. Verification deadlines were raised from 1 to 5 seconds after an interaction transport timeout; completed checks were reused only on the same APK. The emulator and preview server were stopped after verification. No physical headset, learner study or application performance benchmark was included.

## 0.4.0 verification

The 0.4.0 build passed 16 Kotlin tests, 11 JavaScript tests and 63 browser workflow/accessibility checks. The browser comparison includes the deliberately wrong final answer, automatic C/B proof, retained Middle 8/8, review of original A, and no C before the final decision. Buffer count stayed at 26 across 60 section toggles; an actual browser probe drag passed. The debug build succeeded.

The frozen 0.4.0 debug APK is version code 4, SHA-256 `0cb90ea01ccd5a33ec37208698ec34c9332d6d115651d4f2e54e9a11536ccab9`. The installed base APK matched that hash on official PICO Emulator 6.3.1. The native workflow verified the received controller drag to Middle, the hidden section before testing, the 9/8 test, original A rejected/B retained, no premature C, the wrong final answer followed by valid C25/B26, measured Middle 8/8, review of original A, and return to C. Targeted native checks also verified truthful Unique/Impossible labels. The [native screenshots](verification.md) show the counterexample and its retained measurement on the emulator. No physical headset or learner study was used.
