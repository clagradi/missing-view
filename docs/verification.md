# Verification of Missing View 0.2.0

The following checks were recorded locally on 25 December 2026. They describe the native Kotlin application and the separate browser preview independently. Preparing this document did not rerun builds or tests.

## Native build identity

| Item | Recorded value |
| --- | --- |
| Application package | `dev.clagradi.missingview` |
| Version | 0.2.0, version code 2 |
| Architecture | `arm64-v8a` |
| Minimum and target Android API | 35 |
| PICO Spatial SDK | 6.3.4 |
| Tested runtime | Official PICO OS 6 Emulator 6.3.1 |
| Build | Debug APK, APK Signature Scheme v2 verified |
| Native build result | `:app:assembleDebug` succeeded |

SHA-256 of the APK used for the final native workflow and controller-ray drag checks:

```text
84cfa42aa7fbbf29613fa812618d83a003b97a7da32b603019cdeef5dfa0e44b
```

[Download version 0.2.0](https://github.com/clagradi/missing-view/releases/download/v0.2.0/Missing-View-0.2.0.apk). A rebuilt debug APK can have a different signature or hash. Compare an artifact with the hash above before attributing these runtime results to that exact file.

## Recorded results

| Area | Result and coverage |
| --- | --- |
| Kotlin geometry | 10 tests passed, with zero failures and errors. |
| Independent enumeration | All 256 two-by-two-by-two occupancy grids compared with enumerated solution sets. All 256 grids also checked under three section configurations, adding 768 constrained cases. |
| Native workflow | 18 actions passed, covering all three exercises, section comparison, accumulated observations, selective erasure, separation, rotation, reset, and guide start/stop. |
| Native spatial input | An actual upward controller-ray drag changed Lower to Middle. The received app event, displayed state and linked 3D plane agreed. |
| Native visual review | Whole objects, outer and middle sections, centre-only recording, three recorded sections, the determined staircase, and the inconsistent example were inspected. |
| Native raw recording | The official emulator recorder captured 94.93 seconds of the running Kotlin application, including the controller-ray drag. Seven settled frames were inspected. |
| JavaScript geometry | 6 tests passed, including Kotlin fixture parity, exhaustive small-grid checks and cumulative section measurements. |
| Browser workflow | 27 checks passed with no page errors, including the examples, observation recording/erasure, view controls and mobile overflow. |
| Browser spatial input | A separate raycast-targeted pointer drag moved the browser preview's probe from Lower to Upper. |

The [native middle-section screenshot](middle.png) shows the comparison before recording that observation. Source tests and verification scripts are included in the repository. Raw local runtime receipts, development logs, temporary captures and host-specific paths are excluded from publication.

## Reproduce the geometry and browser checks

Use JDK 17 and a configured Android SDK 35 installation:

```sh
./gradlew :geometry:test :app:assembleDebug --no-daemon
node --test preview/solver.test.mjs
```

The [Kotlin tests](../geometry/src/test/kotlin/dev/clagradi/missingview/geometry/ProjectionSolverTest.kt) cover the solver and finite-domain comparisons. The [JavaScript tests](../preview/solver.test.mjs) check the corresponding browser geometry contract and exported fixtures.

Serve the preview locally:

```sh
python3 -m http.server 4318 --bind 127.0.0.1 --directory preview
```

The [browser workflow check](../scripts/preview-smoke.js) and [probe interaction check](../scripts/preview-probe-smoke.js) each export an async function accepting a Playwright page connected to that preview. They verify the received application state. Running a pointer-injection call alone does not establish that the scene handled the interaction.

## Reproduce the native checks

Configure the official PICO CLI and launch one dedicated PICO OS 6 Emulator. The included script rejects physical-device serials.

```sh
pico-cli app install app/build/outputs/apk/debug/app-debug.apk -r -d emulator-5554
pico-cli app launch dev.clagradi.missingview --activity .LaunchActivity -d emulator-5554
MISSING_VIEW_APK=app/build/outputs/apk/debug/app-debug.apk \
MISSING_VIEW_NATIVE_EVIDENCE=captures/native-checks \
python3 scripts/native-smoke.py
```

Wait until the lab renders. Close the emulator's floating system launcher before testing physical ray input. Accessibility actions can reach a panel behind that launcher while controller input remains obstructed.

The [native workflow script](../scripts/native-smoke.py) checks resulting UI state after every action and associates the run with an APK hash. For the calibrated default-view probe interaction, use a square emulator viewport, the default camera and the visible lab:

```sh
pico-cli interact act --package dev.clagradi.missingview --text "Hidden centre" --action click -d emulator-5554
pico-cli emulator input drag scripts/input/probe-lower-middle.json --source controller --hand right
pico-cli interact query --package dev.clagradi.missingview -d emulator-5554
```

Verify **Middle plane**, nine versus eight cells, the linked plane and the `MissingViewProbe` drag-end event. The emulator's host injection receipt alone is insufficient to establish the guest outcome. Changing the camera or viewport may require recalibrating the [input coordinates](../scripts/input/probe-lower-middle.json).

## Interpretation and limits

The lower section preserves the displayed 27-cell and 26-cell pair while still making nine cells required. The middle section distinguishes that pair. Recording only the centre of the fixed 26-cell reference leaves eight required and eighteen optional cells, so the interface continues to show uncertainty. Recording all three exact depths determines the reference. Erasing the middle preserves the two outer observations.

The native recording uses an actual controller-ray probe drag. Other panel controls were activated through the official accessibility interaction API. Its wider framing came from moving the emulator camera backwards before recording and restoring it afterwards. Capture dimensions and encoded frame rate describe the recording. No application performance benchmark is claimed.

Physical PICO hardware and controller compatibility remain untested. Individual ray taps on the three spatial depth stops were not verified. The accessible depth controls were covered by the workflow checks. The browser preview has its own implementation and interaction test. A browser result cannot establish native runtime behavior.

No learner study, educational outcome, physical scanning accuracy, real-world reconstruction benchmark or runtime AI evaluation was performed. OpenAI Codex assisted development and verification. The running application uses deterministic geometry. Public hosting, public video delivery, developer-account status and competition submission require their own confirmations and are outside the local results documented here.
