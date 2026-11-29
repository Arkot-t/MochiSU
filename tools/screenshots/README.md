# Real screenshots of the app's composables (not enabled)

`ScreenshotTest.kt.txt` renders the real `HeroStatusCard` on the JVM with Roborazzi (Robolectric, no emulator). It is **not
part of the build**: the Robolectric native runtime (`org.robolectric:nativeruntime-dist-compat`) could not be downloaded
from Maven Central on the machine where it was tried (HTTP 429, rate limited).

To try it: add the Roborazzi plugin (`io.github.takahirom.roborazzi`), `org.robolectric:robolectric`, `roborazzi`,
`roborazzi-compose`, `androidx.compose.ui:ui-test-junit4` and `ui-test-manifest` to `manager/app/build.gradle.kts`, set
`testOptions.unitTests.isIncludeAndroidResources = true`, move the file to `app/src/test/java/.../ui/ScreenshotTest.kt` and run
`./gradlew :app:recordRoborazziMochiDebug`.
