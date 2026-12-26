# Two survivors after a measurement

**Missing View 0.4.0 · 26 December 2026**
[Download the native build](https://github.com/clagradi/missing-view/releases/tag/v0.4.0) · [Run the browser exercise](https://clagradi.github.io/missing-view/) · [Earlier 0.2.0 checks](verification-0.2.md)

## Repeat the experiment

1. Open **Try without hints**, choose **Case 01** and predict **Several shapes**. The first pair has 27 occupied cells in A and 26 in B. Both match the three drawings.
2. Test an outer layer. The two samples agree, nine cells each. Move the probe to the middle. Until you choose **Test this plane**, the app keeps the new section hidden.
3. Compare A's nine cells with B's eight. Choose **Record specimen section**. The specimen has eight cells there, so A is ruled out. B still fits.
4. Predict **One shape**. That is a deliberate mistake. Compare the newly revealed C with the original B. C has only 25 cells. At X = 2, Y = 1, Z = 2 the cell is empty in C and occupied in B. That position lies outside the measured layer.

![Official emulator showing a vacant outlined position in C and a filled cell in B](two-solutions.png)

5. Return to **Middle**. Both have eight cells in the measured section, in the same positions. Switch to **Review rejected A**, then **Show valid C**. The recorded section remains unchanged. Seeing C proves that the measurements still allow multiple answers.

![Official emulator showing the same eight occupied cells in both measured sections](retained-middle.png)

## What was checked

| Check | Result |
| --- | --- |
| Kotlin | 16 tests passed, including original-pair identity, retained measurements and validity of the counterexample. |
| JavaScript | 11 tests passed for geometry and lesson behavior. |
| Browser | 63 checks passed, including the accessibility tree, mobile layout, predictions and the final decision. WebGL buffer count was 26 before and after 60 section toggles. A separate 3D pointer drag reached the upper plane. |
| Native | The official emulator sent a controller drag. The app logged a start and an end at layer 1. Its controls showed the middle layer with the answer still hidden until the test. The sequence above, plus the unique and inconsistent cases, was checked in the installed app. |

The browser and native app have separate renderers. The screenshots here are native emulator captures. These checks cover behavior on a PICO OS 6 Emulator 6.3.1. Physical headset input and teaching efficacy remain unmeasured.

## Binary identity

Package `dev.clagradi.missingview`, version code 4, ARM64, minimum and target Android API 35. Built with PICO Spatial SDK 6.3.4. The released debug APK has a verified v2 signature. Its SHA-256 matched the installed base APK.

```text
0cb90ea01ccd5a33ec37208698ec34c9332d6d115651d4f2e54e9a11536ccab9
```

[Build and install steps](../README.md#run-and-build) · [Lesson contract](lesson.md)

Run the geometry checks from the repository root with the documented prerequisites.

```sh
./gradlew :geometry:test :app:assembleDebug --no-daemon
node --test preview/solver.test.mjs preview/lesson.test.mjs
```

The released file is a debug build. A fresh build on another computer normally uses another signing key. Use the checksum above for the downloaded file.
