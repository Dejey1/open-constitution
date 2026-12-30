# Open Constitution

Open Constitution is a free, open-source Android reader for the U.S. Constitution and the Declaration of Independence. Find a passage offline, follow links to later amendments and share the original words with a precise citation.

**Collection preview 0.2.0** bundles 201 passages from four National Archives transcriptions. The Preamble, seven articles, Constitution signatures, all 27 ratified amendments and the Declaration with its signatures are available at first launch. F-Droid is the intended distribution channel.

<p>
  <img src="docs/screens/read.png" width="30%" alt="Read screen with all four offline destinations">
  <img src="docs/screens/bill-of-rights.png" width="30%" alt="Bill of Rights shortcut with an explanation of the ten ratified amendments">
  <img src="docs/screens/declaration-dark.png" width="30%" alt="Opening of the Declaration in dark mode with jumps to grievances, conclusion and signatures">
</p>

## Explore the collection

Install the [debug build](#build-and-test), turn on airplane mode, turn off Wi-Fi and open **Read**.

* **Constitution** opens the Preamble, Articles I–VII and Constitution signatures. Choose sections within Articles I–IV, or use **Continue reading** at the end of a passage list. **Signers** jumps past the closing material to the first of 39 signers.
* **Bill of Rights** opens Amendments I–X. Congress proposed twelve articles in 1789. The shortcut uses the ten ratified in 1791 and shares their text, search records and bookmarks with **All amendments**.
* **All amendments** lists I–XXVII in order. Use the range buttons to jump ahead. Ratification dates appear above the text.
* **Declaration of Independence** includes the dateline and all 32 paragraphs. Jump to **Grievances**, **Conclusion** or **Signatures** to browse all 56 signers in source order.

## Find, quote and save

1. In **Search**, enter **Prohibition**. The two **Topic match** results come from the topic index. Open **Amendment XVIII**.
2. Tap **Repealed by Amendment XXI**. Section 1 opens with a link back to XVIII. The date above the passage is the ratification date.
3. Hold a word and drag the handles to select text within one passage. Choose **Copy with citation** or **Share with citation**. Look under the three-dot menu for more actions, including plain text. **Quote** previews the selection or the whole passage. Clear **Include citation** for just the original words.
4. After copying, press Android Back twice. Return first to the same reading position in XVIII, then to the previous query, results and scroll position.
5. In **Read**, choose **Constitution → Article I → Article I, Section 3**. Only the affected words are underlined. Use the change links above Clauses 1 and 2 to reach the corresponding paragraphs of Amendment XVII. Each paragraph links back to its clause.
6. Tap the bookmark next to a passage. Close and reopen the app, then open **Saved**. Tap the filled bookmark to remove it.

Search ignores case. Try `“intoxicating liquors”` for verbatim text only, `Art. I, § 3, cl. 2` for a clause or `Matthew Thornton` for a signer. Compare `Article IV` with `Amendment IV`. A search for `Bill of Rights` opens the shortcut from the results.

**Appearance** switches between system, light and dark themes. **About** lists the sources and how the app was made. Look under **More options** on narrow screens at large text sizes.

<details>
<summary>Change links and the Constitution signatures</summary>

<p>
  <img src="docs/screens/prohibition.png" width="30%" alt="Amendment XVIII with its ratification date and link to the repeal">
  <img src="docs/screens/senate-dark.png" width="30%" alt="Dark theme with the Senate selection wording underlined">
  <img src="docs/screens/signatures.png" width="30%" alt="Convention president and the first state delegations">
</p>
</details>

## Build and test

The app uses Kotlin and Jetpack Compose. Its application ID is `io.github.dejey1.openconstitution`. It supports Android 6.0 (API 23) and newer.

* Use JDK 17 or 21. The preview was built with JDK 21 and targets JVM 17.
* Install Android SDK Platform 36, Build Tools 35.0.0 and Platform Tools. Set `ANDROID_HOME` or set `sdk.dir` in an untracked `local.properties`. Put the SDK’s `platform-tools` directory on your path for `adb`.
* The checked-in wrapper pins Gradle 8.14.9 with a distribution checksum. The build pins Android Gradle Plugin 8.13.2, Kotlin and the Compose compiler plugin 2.3.21, and Compose BOM 2026.03.00. See the [root](build.gradle.kts) and [app](app/build.gradle.kts) build files.

From the repository root, run the following commands. On Windows use `.\gradlew.bat` in place of `./gradlew`.

```sh
./gradlew clean assembleDebug testDebugUnitTest lintDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The first build downloads tooling and dependencies. The build never fetches the historical text. With a populated Gradle cache, add `--offline`. The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.

For the Android tests, use a disposable emulator with a clean app profile. They interact with the clipboard and bookmarks. The Android test runner can remove the installed app, so reinstall the APK afterwards to try it by hand.

```sh
./gradlew connectedDebugAndroidTest
```

See the [test notes](docs/testing.md) and [source audit](docs/sources.md) for coverage and remaining checks.

## Version 1.0 roadmap

**Collection milestone** — All four transcriptions are bundled and checked against separate reference data. Before beta, priorities include human editorial review, TalkBack and physical-device testing, and the remaining reading and privacy controls below.

| Area | Version 1.0 goals |
| --- | --- |
| Read | Jump to the Preamble, all seven articles and their sections, signatures, any of the 27 ratified amendments, or the Declaration of Independence. The Bill of Rights shortcut opens Amendments I–X. |
| Explore changes | Follow sourced links between passages and later amendments in both directions. Preserve the historical text. |
| Search | Find exact phrases, topics and citations offline. Distinguish a topic match from a literal quotation and Article IV from Amendment IV. |
| Quote | Copy or share selected words with an optional citation and source link. |
| Saved | Keep bookmarks, reading position and display preferences on the device. Give readers a way to clear them. |
| Accessibility | Support large type, adjustable spacing, light and dark themes, TalkBack and text labels for every change notice. |

Later ideas include personal notes, an amendment timeline, additional founding documents and zoomable scans.

## Text and sources

The [National Archives](https://www.archives.gov/founding-docs) is the source for the collection.

- [Constitution and signatures](https://www.archives.gov/founding-docs/constitution-transcript)
- [Bill of Rights](https://www.archives.gov/founding-docs/bill-of-rights-transcript)
- [Amendments XI–XXVII](https://www.archives.gov/founding-docs/amendments-11-27)
- [Declaration of Independence](https://www.archives.gov/founding-docs/declaration-transcript)

All four transcriptions were retrieved on **2026-12-30**. The [bundled library](app/src/main/assets/library) keeps stable passage IDs, including all 16 from the demo. Editorial labels, ratification dates, footnote markers, links, summaries and topic aliases stay out of quotes. The [source audit](docs/sources.md) explains how to compare every passage with the National Archives.

## Android and privacy

The reader has no internet permission, network client, accounts, ads, telemetry, proprietary SDKs or runtime AI. Fonts come from Android. Bookmarks and appearance are private device preferences excluded from backup and device transfer. Android can restore in-session navigation and search state. Saving the reading position across cold starts remains on the roadmap.

Copy uses the system clipboard and Share opens Android’s chooser. What happens to shared text depends on the receiving app. The merged manifest requests only AndroidX’s app-specific, signature-protected receiver permission.

Before a public beta, review signing and reproducible builds against the [F-Droid inclusion policy](https://f-droid.org/en/docs/Inclusion_Policy/) and [submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

## Development transparency

OpenAI’s ChatGPT assisted with planning and design. Codex assisted with repository setup, designed and implemented the Android reader, extracted the Archives text, wrote automated tests and ran build, lint, source and emulator checks. The checks are documented in [test notes](docs/testing.md). Independent human editorial review is still needed.

## License

The project code uses the [Apache License 2.0](LICENSE). Source texts, fonts and artwork retain their own rights and attribution information.
