# Open Constitution

Open Constitution is a free, open-source Android reader for the U.S. Constitution. Find a passage offline, see how later amendments changed it, and share the original words with a precise citation.

**Demo 0.1.0** includes 16 passages covering all of Article I, Section 3 and Amendments XVII, XVIII and XXI. The complete collection is planned for version 1.0. F-Droid is the intended distribution channel.

<p>
  <img src="docs/screens/read.png" width="30%" alt="Read screen with the four offline entries">
  <img src="docs/screens/prohibition.png" width="30%" alt="Amendment XVIII with its ratification date and link to the repeal">
  <img src="docs/screens/senate-dark.png" width="30%" alt="Dark theme with only the changed Senate selection wording underlined">
</p>

## Try the demo

Install the [debug build](#build-and-test), turn on airplane mode, turn off Wi-Fi and open the app for the first time. All four entries are already in **Read**.

1. In **Search**, enter **Prohibition**. The two **Topic match** results come from the topic index. Open **Amendment XVIII**.
2. Tap **Repealed by Amendment XXI**. Section 1 opens with a link back to XVIII. The date above the passage is the ratification date.
3. Hold a word and drag the handles to select text within one passage. Choose **Copy with citation** or **Share with citation**. Look under the three-dot menu for more actions, including plain text. **Quote** previews the selection or the whole passage. Clear **Include citation** for just the original words.
4. After copying, press Android Back twice. Return first to the same reading position in XVIII, then to the previous query, results and scroll position.
5. In **Read**, open **Article I, Section 3**. Only the affected words are underlined. Use the change links above Clauses 1 and 2 to reach the corresponding paragraphs of Amendment XVII. Each paragraph links back to its clause.
6. Tap the bookmark next to a passage. Close and reopen the app, then open **Saved**. Tap the filled bookmark to remove it.

Try `“intoxicating liquors”` for verbatim text only, `Art. I, § 3, cl. 2` for a clause or `Amendment XXI, Section 1` for a section. Search ignores case. The half-circle control switches between system, light and dark themes. **About** lists the sources and how the app was made.

## Build and test

The app uses Kotlin and Jetpack Compose. Its application ID is `io.github.dejey1.openconstitution`. It supports Android 6.0 (API 23) and newer.

* Use JDK 17 or 21. The demo was built with JDK 21 and targets JVM 17.
* Install Android SDK Platform 36, Build Tools 35.0.0 and Platform Tools. Set `ANDROID_HOME` or set `sdk.dir` in an untracked `local.properties`. Put the SDK’s `platform-tools` directory on your path for `adb`.
* The checked-in wrapper pins Gradle 8.14.9 with a distribution checksum. The build pins Android Gradle Plugin 8.13.2, Kotlin and the Compose compiler plugin 2.3.21, and Compose BOM 2026.03.00. See the [root](build.gradle.kts) and [app](app/build.gradle.kts) build files.

From the repository root, run the following commands. On Windows use `.\gradlew.bat` in place of `./gradlew`.

```sh
./gradlew clean assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The first build downloads tooling and dependencies. The build never fetches the historical text. With a populated Gradle cache, add `--offline`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

For the Android tests, use a disposable emulator with a clean app profile. They interact with the clipboard and bookmarks. The Android test runner can remove the installed demo, so reinstall the APK afterwards to try it by hand.

```sh
./gradlew connectedDebugAndroidTest
```

See the [test notes](docs/testing.md) and [source audit](docs/sources.md) for coverage and remaining checks.

## Version 1.0 roadmap

**Next milestone** — Complete and verify the Preamble, all seven articles, signatures, 27 ratified amendments, the Bill of Rights shortcut and the Declaration of Independence. Index each ratified amendment once and distinguish the ten ratified Bill of Rights amendments from the original twelve proposals.

| Area | Planned experience |
| --- | --- |
| Read | Jump to the Preamble, all seven articles and their sections, signatures, any of the 27 ratified amendments, or the Declaration of Independence. The Bill of Rights shortcut opens Amendments I–X. |
| Explore changes | Follow sourced links between passages and later amendments in both directions. Preserve the historical text. |
| Search | Find exact phrases, topics and citations offline. Distinguish a topic match from a literal quotation and Article IV from Amendment IV. |
| Quote | Copy or share selected words with an optional citation and source link. |
| Saved | Keep bookmarks, reading position and display preferences on the device. Give readers a way to clear them. |
| Accessibility | Support large type, adjustable spacing, light and dark themes, TalkBack and text labels for every change notice. |

Later ideas include personal notes, an amendment timeline, additional founding documents and zoomable scans.

## Text and sources

The [National Archives](https://www.archives.gov/founding-docs) is the source for the planned collection.

- [Constitution and signatures](https://www.archives.gov/founding-docs/constitution-transcript)
- [Bill of Rights](https://www.archives.gov/founding-docs/bill-of-rights-transcript)
- [Amendments XI–XXVII](https://www.archives.gov/founding-docs/amendments-11-27)
- [Declaration of Independence](https://www.archives.gov/founding-docs/declaration-transcript)

The two demo transcriptions were retrieved on **2026-12-30**. The [bundled library](app/src/main/assets/library) uses stable passage IDs. Editorial labels, ratification dates, links, summaries and topic aliases live outside the quoted text. The [source audit](docs/sources.md) explains how to compare every passage with the National Archives.

## Android and privacy

The reader has no internet permission, network client, accounts, ads, telemetry, proprietary SDKs or runtime AI. Fonts come from Android. Bookmarks and appearance are private device preferences excluded from backup and device transfer. Android can restore in-session navigation and search state. Full reading history across cold starts is outside this demo.

Copy uses the system clipboard and Share opens Android’s chooser. What happens to shared text depends on the receiving app. The merged manifest requests only AndroidX’s app-specific, signature-protected receiver permission.

Before a public beta, review signing and reproducible builds against the [F-Droid inclusion policy](https://f-droid.org/en/docs/Inclusion_Policy/) and [submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

## Development transparency

OpenAI’s ChatGPT assisted with planning and design. Codex assisted with repository setup, designed and implemented the Android reader, extracted the Archives text, wrote automated tests and ran build, lint, source and emulator checks. The checks are documented in [test notes](docs/testing.md). Independent human editorial review is still needed.

## License

The project code uses the [Apache License 2.0](LICENSE). Source texts, fonts and artwork retain their own rights and attribution information.
