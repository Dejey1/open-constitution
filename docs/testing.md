# Demo verification

Tested on 2026-12-30. See the [build commands](../README.md#build-and-test) and [source audit](sources.md). The review screenshots in the README are captures of the running app on the larger emulator.

## Automated checks

| Check | Observed result |
| --- | --- |
| Clean debug build | Passed with JDK 21.0.11, Android SDK 36, Build Tools 35.0.0 and the checked-in wrapper, including a clean `--offline` run with cached dependencies |
| JVM tests | 11 passed. Checks include all 16 source fingerprints, order and IDs, anchors, invalid references, topic and literal separation, citation lookup, quotes and navigation history |
| Android lint | `lintDebug` passed with no issues |
| Android 15 AOSP, API 35 | 9 instrumentation tests passed at 1344 × 2992 px, 480 dpi, a Pixel 8 Pro-sized layout |
| Android 6.0 AOSP, API 23 | The same 9 tests passed at 640 × 1136 px, 320 dpi, a small 320 × 568 dp layout |
| Independent HTML audit | All 16 passages, three dates, two change spans and the XVIII repeal note matched |
| Android package | Debug identity `io.github.dejey1.openconstitution`, version `0.1.0`, minimum API 23 and target API 36. The debug signature verified |

The [Android suite](../app/src/androidTest/java/io/github/dejey1/openconstitution/ReaderTest.kt) reads the selectable text and underline ranges exposed by Compose on the device. It checks topic, phrase and citation results, clipboard output, plain-text and cited share intents, bookmark removal and retention, accessibility semantics, backup flags and permissions. The [JVM tests](../app/src/test/java/io/github/dejey1/openconstitution) exercise the same bundled data without Android.

For the Back test, both lists start scrolled away from the top. The test follows the Section 2 repeal link, recreates the activity, then presses Android Back twice. It compares the link and result positions in the window, both scroll offsets and the query with their values before navigation.

The build packaged AndroidX’s native graphics path library without stripping debug symbols. The Android 6 test runner reported no optional additional-output directory and still produced the test results. The signature verifier reported warnings about `META-INF` metadata under v1 JAR signing. Both v1 and v2 verification passed for the local debug APK.

## Hands-on emulator checks

* On each device the app was absent before installation, airplane mode was enabled, Wi-Fi was off and Android reported no active default network. The first launch opened the bundled collection.
* Typing **Prohibition** returned two topic matches. XVIII linked to XXI, Section 1. Ratification dates appeared outside the body. Back returned to XVIII and then Search. Repeated with edge swipes on Android 15.
* With a longer results list for `the`, scrolled to XVIII, opened it, scrolled to Section 2, followed the repeal link and used Back twice. Comparisons of before and after screenshots differed only in the system clock.
* Dragged selection handles and copied with a citation. The share sheet showed just the selected word with the correct citation, or just the selected word in plain-text mode. Dismissed without sending to another app.
* Saved a section, force-stopped the app, opened it again, found the passage in Saved and removed it. Followed the Senate selection link and its return link. Checked the two marked spans against the source.
* Checked light and dark appearance, including opposite system themes. On Android 15 at 320 × 568 dp with 200% system text, checked search with the keyboard, the passage, the change link and scrolling to both quote actions. Inspected Android’s accessibility tree for the changed wording and action labels.

## Recheck the installed package

Use the SDK’s Build Tools directory for `aapt2` and `apksigner`.

```sh
aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
apksigner verify app/build/outputs/apk/debug/app-debug.apk
```

The debug APK and both the debug and release merged manifests requested only `io.github.dejey1.openconstitution.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, a signature permission declared by AndroidX. The app requests no `android.permission.INTERNET`. Check the [manifest](../app/src/main/AndroidManifest.xml) and [backup exclusions](../app/src/main/res/xml/data_extraction_rules.xml) alongside the merged manifests under `app/build/intermediates/merged_manifest/`. To inspect the release manifest without creating a release, run `./gradlew :app:processReleaseMainManifest`.

## Still to check

* TalkBack speech and focus order with an actual screen reader. The AOSP images lacked TalkBack. The automated tests cover labels, pane titles, changes, actions and navigation targets.
* Physical-device behavior, including keyboard and share-target differences. The emulator checks do not establish performance on a particular phone.
* Human review of transcription and editorial scope, full-collection verification and the release work in the [roadmap](../README.md#version-10-roadmap). This demo has no production signing or distribution configuration.
