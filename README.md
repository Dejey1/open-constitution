# Open Constitution

Open Constitution is a free, open-source Android project for reading the U.S. Constitution offline. The goal is to help readers find a passage, see how later amendments changed it, and share the original words with a precise citation.

**Status** — Project setup. The first Android build is still in development. F-Droid is the intended distribution channel.

## First working demo

Start in airplane mode, even on the first launch.

1. Search for **Prohibition** and open the Eighteenth Amendment.
2. Tap **Repealed by Amendment XXI** to jump to Section 1 of the Twenty-First Amendment. Show the ratification date separately from the original text.
3. Copy a passage with its citation. Keep editorial labels out of the quotation.
4. Press Back twice. The reader should return to the original passage and then to the same search results, with the query and scroll position intact.

The second example pairs Article I, Section 3 with the Seventeenth Amendment. Highlight only the affected language so readers can distinguish a partial change from a full repeal.

## Version 1.0 roadmap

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

Preserve spelling, capitalization and punctuation. Give each passage a stable identifier and record its source and retrieval date. Keep headings, dates, topic aliases and change notes separate from the quoted text. Check the reader's output against reviewed source transcripts. Index each ratified amendment once, taking care to distinguish the original twelve proposals from the ten amendments in the Bill of Rights.

## Android and privacy

The planned stack is Kotlin and Jetpack Compose. The reference library will ship with the app. Reading and search must work without an account, network access or an AI service. Exclude the Android internet permission, advertising, analytics, proprietary SDKs and cloud backup of reading data.

Use a documented command-line build with pinned dependencies. Before a public beta, review signing and reproducible builds against the [F-Droid inclusion policy](https://f-droid.org/en/docs/Inclusion_Policy/) and [submission guide](https://f-droid.org/en/docs/Submitting_to_F-Droid_Quick_Start_Guide/).

## Development transparency

OpenAI’s ChatGPT and Codex assisted with planning and repository setup. As implementation progresses, this disclosure will describe their role in coding and testing. Historical passages will come directly from the cited transcriptions.

## License

The project code uses the [Apache License 2.0](LICENSE). Source texts, fonts and artwork retain their own rights and attribution information.
