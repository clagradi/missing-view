# Missing View

A native PICO spatial reasoning lab about choosing the next observation when several objects fit the same drawings.

[Download the 0.2.0 APK](https://github.com/clagradi/missing-view/releases/download/v0.2.0/Missing-View-0.2.0.apk) · [Try the browser preview](https://clagradi.github.io/missing-view/) · [Verification](docs/verification.md)

![Two native spatial hypotheses and the middle section that distinguishes them](docs/middle.png)

A learner can draw a plausible solid from three views while overlooking another solid that fits them equally well. Missing View makes that uncertainty visible through two checkable examples, then asks the learner to choose a section that would distinguish them. It is intended for short spatial-reasoning exercises in design, engineering and geometry teaching.

## Try the experiment

The development version **0.3.0** starts in **Try without hints**. The published 0.2.0 APK and its walkthrough remain available at the links above; they have not been replaced by this local iteration.

1. Read a neutrally named case and classify its three silhouettes: one shape, several shapes, or no shape. Objects, counts and verdicts are hidden until the answer.
2. In the ambiguous case, inspect the original anchored A/B examples. Select a plane with the probe or depth controls; its cut stays hidden until **Test this plane**. An agreeing test keeps the pair, while a differing test enables recording a reference section.
3. Record that section, then decide whether rejecting A proves B unique. The original A/B keep their identities. Feedback distinguishes rejection of one example from uniqueness among all possible shapes.
4. Tap a projection cell to follow its ray and highlighted voxels. Native **Front/Right/Top ray** buttons provide the same inspection without requiring a spatial cell tap.

**Explore freely** retains the original open-ended experiment, accumulated observations and native **Play guide**. Its labels name the current maximum/alternative, explicitly regenerated after measurements. To follow the published 0.2.0 walkthrough, first enter **Explore freely**:

1. Compare a 27-cell solid cube with a 26-cell object whose centre is empty. Their three exterior silhouettes agree.
2. Open the lower section. Both show nine occupied cells. This observation preserves the displayed pair, while making those nine cells required.
3. Drag the teal section probe to the middle, or use the depth buttons. The sections now contain nine versus eight cells. Decide what this observation would tell you before recording it.
4. Record the built-in reference specimen's middle section. The solid cube is excluded, and the remaining uncertainty stays visible.
5. Record the other two depths. The three exact sections together determine the 26-cell specimen. Erasing one observation preserves the others.

Two further exercises show a staircase whose six cells are determined and a drawing with one unsupported mark. **Play guide** runs an interruptible 48-second demonstration inside the live application. Cells can be spread apart, rotated and reset for inspection.

The native application uses Kotlin, PICO Spatial SDK 6.3.4, procedural geometry and SpatialUI. The section probe has a collider and a spatial drag binding. Its position and section outlines share one depth state. The browser preview uses Three.js and provides its own pointer and keyboard controls.

## What the reasoning establishes

A marked cell in an orthographic projection requires at least one occupied cell along its ray. An empty projection cell excludes that ray. A recorded section specifies exact occupancy at one grid layer. The solver combines these constraints, identifies required and optional cells, and checks its displayed witnesses against every observation. An unsupported occupied mark identifies a contradiction.

The input is a small, axis-aligned occupancy grid. Measurements come from one fixed built-in reference specimen. The prototype does not scan physical objects or import photographs, CAD files, hidden-line drawings or dimensioned mechanical drawings. Connectivity and manufacturability are outside its constraints. The geometry is classical, and the teaching contribution is the workflow of comparing witnesses, choosing evidence and retaining measurements.

## Run and build

The native project requires JDK 17, Android SDK platform and build tools 35, and a configured Android SDK location. Initial dependency resolution requires access to Gradle, Google, Maven Central and PICO's public Maven repository. The wrapper pins Gradle 8.10.2 and its official SHA-256.

```sh
./gradlew :geometry:test :app:assembleDebug --no-daemon
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Version 0.2.0 targets ARM64 and Android API 35. Native execution has been verified on the official PICO OS 6 Emulator 6.3.1. Physical headset and controller compatibility remain untested.

With the official PICO CLI configured and a dedicated emulator running:

```sh
pico-cli app install app/build/outputs/apk/debug/app-debug.apk -r -d emulator-5554
pico-cli app launch dev.clagradi.missingview --activity .LaunchActivity -d emulator-5554
```

To run the separate browser preview locally:

```sh
node --test preview/solver.test.mjs preview/lesson.test.mjs
python3 -m http.server 4318 --bind 127.0.0.1 --directory preview
```

Open `http://127.0.0.1:4318`. Three.js and its controls are bundled locally. After changing the Kotlin geometry, regenerate the parity fixtures before checking the preview:

```sh
./gradlew :geometry:run --quiet --no-daemon > preview/fixtures.json
```

## Verification and development

The recorded local checks on 25 December 2026 passed 10 Kotlin geometry tests, 18 native workflow actions, a received native controller-ray probe drag, 6 JavaScript geometry tests and 27 browser workflow checks. Independent enumeration covers all 256 two-by-two-by-two grids, plus three section configurations over those grids. [Verification details](docs/verification.md) identify the APK hash, reproducible commands and limits of these results.

OpenAI Codex assisted research, product design, implementation and verification. The application reasons through deterministic local geometry and has no runtime AI service, model, API key or inference charge. Its visual assets are procedural. The app contains no music.

Related work includes [Spatial Vis](https://egrove.education/uses/multiview-drawing-worksheets), [Visual Reasoning Tutor](https://pandeymauli.github.io/research/documents/pandey_hcii_latebreaking_2014.pdf) and [VIEWFORGE](https://github.com/Chethan-ULTIMAX/VIEWFORGE). Missing View applies established ideas to an inspectable spatial lesson with retained section observations. Its learning benefit has yet to be evaluated with learners. The prediction workflow and test contract are documented in [Lesson design](docs/lesson.md).

## License

Original source and documentation are [MIT licensed](LICENSE). Dependencies retain their own licenses. See [third-party notices](THIRD_PARTY.md) and the bundled [Three.js license](preview/vendor/THREE-LICENSE).
