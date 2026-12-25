# Third-party components

The Gradle 8.10.2 wrapper scripts and wrapper JAR are obtained from the official [Gradle repository](https://github.com/gradle/gradle/tree/v8.10.2). Their copyright and Apache 2.0 notices apply.

Three.js 0.188.0 and OrbitControls are obtained from the official `three` npm package and distributed under the MIT license included at `preview/vendor/THREE-LICENSE`. No application data is sent to npm or a CDN when the preview runs.

The project configuration and native lifecycle integration follow the Apache 2.0 [PICO SpatialUI sample](https://github.com/Pico-Developer/PICO-Spatial-SDK-Sample-SpatialUI). The application logic and procedural scene were written for Missing View. PICO SDK binaries are resolved at build time from [PICO's configured Maven repository](https://developer.picoxr.com/document/spatial-sdk/project-structure-and-dependency-configuration/). SDK source archives used for API inspection remain outside this project and are not redistributed.
