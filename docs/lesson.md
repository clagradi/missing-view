# Prediction lesson (development 0.3.0)

The default lesson separates decisions from inspection. This does not change the occupancy-grid solver or the fixed built-in reference specimen.

| State | Visible information | Decision |
| --- | --- | --- |
| Diagnose | Neutral case name and three input silhouettes; no witnesses, counts, verdict or conflict highlight | One / several / no compatible shapes |
| Plan | Diagnosis feedback and the original anchored A/B witnesses, optionally separated; selected projection rays | Select a layer, then commit with Test this plane |
| Compare | The committed section and its agreement/difference for original A/B | Choose another layer or record a distinguishing reference section |
| Reassess | Original A explicitly rejected and original B retained; no remaining required/optional count yet | Does one surviving example prove uniqueness? |
| Explain | Exact remaining required/optional cells and ray inspection | Try another case or enter free exploration |

Moving the probe does not reveal a new section in the lesson. The learner is never asked to know the hidden reference specimen. A/B are immutable examples from the initial observations, including after a measurement. Free exploration uses explicitly recomputed role labels, current maximum and current alternative, instead of silently reassigning A/B.

Selecting a grid cell highlights its projection ray in the object and the occupied cells on that ray. Front projects along Z, right along X, top along Y. Empty cells exclude all ray positions. A marked cell with no permitted voxel explains a contradiction. PICO also offers accessible ray buttons, cycling the cells of each view.

`Lesson.kt` and `preview/lesson.mjs` implement the decision contract; tests cover disallowed premature measurements, agreeing/differing sections, reference rejection and residual ambiguity. `scripts/preview-smoke.js` checks visible/accessibility state, anchored identities, ray inspection, free exploration, cancelled pointer input, mobile layout and GPU buffer stability. Pass it a private evidence directory. `scripts/native-lesson-smoke.py` checks received official PICO emulator UI; `scripts/native-smoke.py` retains the free-exploration/guide checks and accepts the 0.2.0 entry flow.

Native build and browser preview are separate implementations. A browser pass does not establish a native pass. Historical 0.2.0 receipts in [Verification](verification.md) describe their original artifact; they are not results for the development 0.3.0 APK. No learner study or measured educational improvement is claimed.

## Local verification, 26 December 2026

The frozen development APK is 0.3.0, version code 3, SHA-256 `68f5b468348d8e519b945cd8f9cfee4dc0ca9033095325295428cdc4f02b4c3d`. Its existing debug signing certificate matches 0.2.0. It has not replaced the published 0.2.0 release.

The unchanged geometry/decision contract passed 13 Kotlin tests and 8 JavaScript tests. The browser passed 44 workflow/accessibility checks and an actual probe pointer drag; 60 section toggles kept 26 WebGL buffers without accumulation. The complete native lesson passed 19 actions before an exploration-only copy patch. The frozen APK then passed 19 free-exploration actions and a targeted complete lesson with an actual controller-ray Lower-to-Middle drag on official PICO Emulator 6.3.1. Received app logs, hidden-section state before testing, the 9/8 comparison, anchored A/B identities and remaining ambiguity agreed. The installed base APK hash matched the artifact above.

The host drag receipt alone did not establish delivery: an initial attempt produced no app event. A repeat after the documented emulator Back recovery reached the app. Verification deadlines were raised from 1 to 5 seconds after an interaction transport timeout; completed checks were reused only on the same APK. The emulator and preview server were stopped after verification. No physical headset, learner study or application performance benchmark was included.
