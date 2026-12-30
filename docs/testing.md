# Collection verification

Tested Open Constitution 0.2.0 on 2026-12-30. See the [build commands](../README.md#build-and-test) and [transcript audit](sources.md). The screenshots in the README are captures of the running app on the larger emulator.

## Automated checks

| Check | Observed result |
| --- | --- |
| Clean debug build | Passed with the checked-in Gradle wrapper, JDK 21.0.11, SDK 36 and Build Tools 35.0.0 in offline mode with cached dependencies |
| JVM tests | 20 passed, including order, IDs, source fingerprints, citation round trips, links, text selection, search and navigation |
| Android lint | `lintDebug` reported no issues |
| Android 16 AOSP, API 36 | 15 instrumentation tests passed at 1344 × 2992 px, 480 dpi, a Pixel 8 Pro-sized layout |
| Android 6.0 AOSP, API 23 | The same 15 tests passed at 640 × 1136 px, 320 dpi, a 320 × 568 dp layout |
| HTML audit | 201 passages, 27 ratification dates, both signer lists, 12 change relationships, three marker sequences and the Bill of Rights shortcut matched |
| Package | Debug ID `io.github.dejey1.openconstitution`, version `0.2.0` (2), minimum API 23, target API 36. Verified all nine bundled library files against the inputs and checked that test references were absent |

Run the complete set with the SDK configured, a populated Gradle cache and only disposable test devices connected. The Android tests use the clipboard and private preferences. The test runner may uninstall the app.

```sh
./gradlew --offline clean assembleDebug testDebugUnitTest lintDebug :app:processReleaseMainManifest connectedDebugAndroidTest --continue
```

* The [JVM suite](../app/src/test/java/io/github/dejey1/openconstitution) checks source order, the exact section and clause counts, the two split Declaration delegations, multi-paragraph sections, navigation boundaries, shared amendment IDs and all change destinations. It exercises altered or invalid references and rejects missing or ambiguous changes.
* The [Android suite](../app/src/androidTest/java/io/github/dejey1/openconstitution/ReaderTest.kt) walks the contents and signature jumps, scrolls to all 201 passages, hashes the selectable Compose text and compares it with the independent [test fingerprints](../app/src/test/resources/reference.tsv). It checks the underlines and ratification date labels, the ten Bill of Rights entries, a shared bookmark, range jumps, the last Declaration signer, chained changes, clipboard text, share intent payloads, long quotations and accessibility semantics.
* For Back navigation, both lists start away from the top. The test follows the Section 2 repeal link in XVIII, recreates the activity and presses Android Back twice. It compares the positions in the window, scroll offsets and query before and after navigation.
* In separate local checks, the verifier rejected seven deliberate edits to the downloaded HTML and six errors in citation or heading metadata. The edits were made in memory and included altered capitalization, punctuation, a ratification date, a signer’s name and a swapped signature group. The unchanged inputs passed.

## Hands-on emulator checks

* On both devices the app was absent before installation, airplane mode was enabled, Wi-Fi was off and Android reported no active default network. First launch opened the bundled collection.
* Installed the 0.1.0 demo, saved Amendment XVIII, Section 1 and stopped the app. Installed the preview over it using the same debug key. The bookmark still opened the correct passage and could be removed. On the small emulator, also saved Amendment I through **Bill of Rights**, force-stopped the app, reopened it and removed the bookmark in **Saved**.
* Checked the Preamble and continuation into Article I, amendment ranges through XXVII, both signature lists, the Declaration jumps, the Senate and Prohibition examples, and light and dark layouts.
* On Android 16 at 320 × 568 dp with 200% system text, checked the compact menu, long headings and dark theme. In Amendment XII, scrolled the long quote with **Include citation**, **Copy** and **Share** still visible. Turning off the citation kept the selected text intact.

## Inspect the package

Run the following with the SDK Build Tools directory on the path. Use `apksigner.bat` on Windows.

```sh
aapt2 dump badging app/build/outputs/apk/debug/app-debug.apk
aapt2 dump permissions app/build/outputs/apk/debug/app-debug.apk
apksigner verify --verbose app/build/outputs/apk/debug/app-debug.apk
```

The debug APK and the debug and release merged manifests requested only `io.github.dejey1.openconstitution.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, an app-specific signature permission from AndroidX. Neither manifest requests `android.permission.INTERNET`. Both disable backup. The [manifest](../app/src/main/AndroidManifest.xml) and [extraction rules](../app/src/main/res/xml/data_extraction_rules.xml) can be checked against `app/build/intermediates/merged_manifest/`. Processing the release manifest does not require a release build or key.

The build packaged AndroidX’s native graphics path library without stripping debug symbols. The Android 6 runner reported an absent optional additional-output directory and still produced the test results. The debug signature verified under v1 and v2. The verifier warned about `META-INF` metadata under v1 JAR signing.

## Still to check

* TalkBack speech and focus order with an actual screen reader. The AOSP images lacked TalkBack. The automated tests cover labels, pane titles, changes, actions and navigation targets.
* Physical-device behavior, including keyboard and share-target differences. The tests check share payloads without sending anything to a recipient.
* Human review of the transcriptions, editorial labels and change scope. See the [version 1.0 roadmap](../README.md#version-10-roadmap) for the remaining reader and release work. This preview has no production signing or distribution configuration.
