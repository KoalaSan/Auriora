# Auriora Android source

Auriora is a clock and alarm application with a local alarm engine, wake-up missions, world clock, stopwatch, countdowns, alarm diagnostics, backup and widgets. This directory contains the Android project kept in its inherited layout for reproducibility. The visible application and install identity are Auriora (`es.koalasan.auriora`), distinct from Kalarm. The Kotlin namespace remains `com.riyadm.wakenudge` to preserve the inherited architecture and generated database identities. For the project overview in Spanish, see the [repository README](../../README.md).

Build from this directory using `bash gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` with JDK 17, the pinned Gradle wrapper, and Android SDK Platform 37.0. Debug uses a `.debug` application ID. These commands do not publish or sign a release. The root GitHub Actions workflow runs the same checks and provides a debug artifact only when they succeed. Release procedures are documented in [Auriora's release guide](../../docs/RELEASE.md).

Auriora operates locally. Its optional GitHub update check and explicit update download do not send alarm data; the separately initiated report form previews its content and only opens GitHub when the user asks. No old storefront artwork or generated APK is included in the repository's current source tree. No store publication has been approved.

## What it can't stop

Power off isn't blocked. A phone without power, a flat battery, Safe mode, force stop, or system restrictions can prevent Android from delivering an alarm. The engine can try to repair alarms on restart, but it does not control the operating system. Keep the emergency exit available and test an alarm on your own phone after installing, updating or granting permissions. Use a separate backup alarm for a time-critical appointment before relying on a new release.

## Attribution

This source derives from [KoalaSan/Kalarm](https://github.com/KoalaSan/Kalarm) and [riyadmondol2006/WakeNudge](https://github.com/riyadmondol2006/WakeNudge), under Apache-2.0. The original LICENSE, NOTICE, copyright statements, architecture history and citations are retained. The independent app adds its own identity and interface, update and report flows. See [source provenance](../../docs/BASE.md) and [LICENSE](LICENSE).
