# Transcript audit

Both pages came directly from the U.S. National Archives on **2026-12-30**. This demo covers 16 passages. An ID identifies the same passage across app versions. Keep existing IDs when extending the library so saved passages continue to open.

| Source and location | Passage IDs | Included text |
| --- | --- | --- |
| [Constitution, Article I, Section 3](https://www.archives.gov/founding-docs/constitution-transcript#1-3) | `art-1-s3-c1` through `art-1-s3-c7` | All seven clauses |
| [Amendment XVII](https://www.archives.gov/founding-docs/amendments-11-27#xvii) | `amend-17-p1` through `amend-17-p3` | Three unnumbered paragraphs |
| [Amendment XVIII](https://www.archives.gov/founding-docs/amendments-11-27#xviii) | `amend-18-s1` through `amend-18-s3` | Sections 1–3 |
| [Amendment XXI](https://www.archives.gov/founding-docs/amendments-11-27#xxi) | `amend-21-s1` through `amend-21-s3` | Sections 1–3 |

## What the reader displays

The text column of [passages.tsv](../app/src/main/assets/library/passages.tsv) contains the character data of each source paragraph. HTML elements are removed and character references decoded. Spelling, case, punctuation and internal spaces are preserved. Paragraph breaks are represented by separate records. Section headings, the Archives’ editorial notes, and passage and ratification dates are outside the text. The labels for Amendment XVII identify paragraphs by reading order. They do not introduce section numbers.

The other [library tables](../app/src/main/assets/library) contain sources, document headings and citation bases, topics, and change links. They are UTF-8, tab-separated, with one header row. A dash in the ratification or marked-text field means that field does not apply. The reader resolves each linked ID when loading the library. It rejects duplicate IDs, missing targets and ambiguous marked text.

* The [Article I, Section 3 transcription](https://www.archives.gov/founding-docs/constitution-transcript#1-3) links exactly two spans to Amendment XVII. Clause 1 covers legislative selection and Clause 2 covers filling vacancies. The links open paragraphs 1 and 2 respectively, and the paragraphs link back to the individual clauses. The remainder of the section is unmarked.
* The Archives’ note on XVIII and the [repeal text in XXI, Section 1](https://www.archives.gov/founding-docs/amendments-11-27#xxi1) support a document-wide link from every section of XVIII. The return link opens the start of XVIII. Android Back instead returns to the exact previous view.
* Topic aliases and short summaries are editorial search aids. Only the selected substring of the historical paragraph and an optional citation enter the clipboard or share intent.

## Independent checks

For the initial import, the paragraph text was extracted from the downloaded HTML by heading and paragraph structure. A separate retrieval of both pages as rendered text was compared by passage, removing web link annotations and joining a display line break within Clause 2. All 16 strings matched. The [test reference](../app/src/test/resources/reference.tsv) records SHA-256 fingerprints of that second reading, one per UTF-8 passage without a trailing newline. It is independent of the production assets and excluded from the reader APK.

JVM tests compare every passage and ID in order. Android tests scroll through the documents and compare the actual selectable text exposed by Compose against the same reference. Neither test generates its expected values from the app. A separate human editorial review remains open.

To compare against a fresh download, use Python 3.10+ and curl on a development machine. The two download commands are the only network step here. On Windows, use `curl.exe` in PowerShell.

```sh
curl -fL --create-dirs https://www.archives.gov/founding-docs/constitution-transcript -o build/sources/constitution.html
curl -fL --create-dirs https://www.archives.gov/founding-docs/amendments-11-27 -o build/sources/amendments.html
python tools/check_sources.py build/sources
```

The verifier reads local HTML, checks the two original Archives link spans, three ratification dates, the repeal note, and all 16 passages against both the bundle and the reference. It writes nothing. If a check fails, review the page structure and characters before editing a passage. Preserve the old reference until the new reading has been checked independently, then record the new source and retrieval date.
