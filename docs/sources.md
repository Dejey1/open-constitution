# Transcript audit

Open Constitution 0.2.0 includes **201 selectable passages**. All four transcriptions came directly from the U.S. National Archives on **2026-12-30**. [Source metadata](../app/src/main/assets/library/sources.tsv) records each URL and retrieval date. The reader and its tests work offline.

| National Archives transcription | Passages | Coverage in source order |
| --- | ---: | --- |
| [Constitution and signatures](https://www.archives.gov/founding-docs/constitution-transcript) | 101 | Preamble, 84 article passages, 16 closing and signature records |
| [Bill of Rights](https://www.archives.gov/founding-docs/bill-of-rights-transcript) | 10 | Ratified Amendments I–X |
| [Amendments XI–XXVII](https://www.archives.gov/founding-docs/amendments-11-27) | 42 | Each numbered section or unnumbered paragraph of the remaining 17 amendments |
| [Declaration of Independence](https://www.archives.gov/founding-docs/declaration-transcript) | 48 | Dateline, 32 paragraphs and 15 signature groups |

## Reading order and citations

The [library tables](../app/src/main/assets/library) are UTF-8 TSV with one header row. A dash represents an absent optional value. Stable IDs identify bookmark and link targets. The 16 demo IDs and their text fingerprints are unchanged.

* **Constitution.** `preamble` precedes Articles I–VII. Articles I–IV have 10, 4, 3 and 4 sections respectively. Articles V–VII have no numbered sections. One article paragraph forms one passage. A single paragraph needs no extra clause locator in a citation. For example, `art-5-c1` cites Article V, while `art-1-s3-c2` cites Article I, Section 3, Clause 2.
* **Constitution signatures.** The corrections, secretary’s attestation and convention statement follow Article VII. `sign-president` preserves the president’s name and role on two lines. The next 12 state groups contain 38 more signers. The secretary is outside the count of 39.
* **Bill of Rights.** The Archives page prints the 1789 resolution containing 12 proposals and a separate list of the ten ratified amendments. The bundle uses the latter under “The U.S. Bill of Rights.” The shortcut references the same ten IDs as **All amendments**. Amendment XXVII appears once, using the Archives’ later amendments page.
* **Amendments.** `amend-N-sN` denotes a numbered section and `amend-N-pN` an unnumbered paragraph. XVII and XIX use paragraph locators in reading order. A single unnumbered paragraph needs only the amendment number. XXIII § 1 and XXV § 4 each keep two paragraphs within one section, separated by a blank line.
* **Declaration.** `decl-dateline` is separately selectable. The paragraph count starts at the full opening line of the Declaration and ends at `decl-p32`. The signature groups list 56 names from 13 states in source order. Massachusetts and New Hampshire each appear twice. The two groups carry distinct locators and IDs, including `decl-sign-nh-2` for the last group.

## Preserving the source

[passages.tsv](../app/src/main/assets/library/passages.tsv) keeps the original character data in its text column. HTML markup is removed, entities are decoded and indentation at boundaries is discarded. Spelling, case, punctuation and internal spaces, including the nonbreaking space in Article IV, Section 4, are preserved. Explicit line breaks use `\n` in the file. The search index folds whitespace while retaining offsets into the selectable text.

Ratification dates, headings, summaries, topic aliases, jump labels and change notices are separate from the historical words. State labels identify groups and stay out of the names. App-supplied paragraph numbers and group locators are reading aids. The optional citation follows the quotation on a separate line.

Two Archives transcriptions contain inline editorial marks. The bundle keeps the original bracket and footnote characters in XII and the asterisk in XIV § 2. [markers.tsv](../app/src/main/assets/library/markers.tsv) identifies three exact character sequences by passage and offset. The loader validates each one and removes only those sequences for display, search and quotation. Both the raw and selectable readings have independent test fingerprints.

## Changes and return links

[changes.tsv](../app/src/main/assets/library/changes.tsv) records 12 relationships. Each forward link has a return link. The reader shows the historical text throughout. The links are limited to changes identified in the Archives’ annotations.

* Nine links follow the [Constitution transcription](https://www.archives.gov/founding-docs/constitution-transcript). Six cover parts of clauses and underline only the linked words. Three span entire clauses and use a labeled link without underlining. In [Article I, Section 3](https://www.archives.gov/founding-docs/constitution-transcript#1-3), only the selection wording in Clause 1 and vacancy wording in Clause 2 are underlined. They lead to paragraphs 1 and 2 of XVII.
* The [amendment notes](https://www.archives.gov/founding-docs/amendments-11-27) identify the bracketed portion of XII superseded by XX § 3 and a change to XIV § 2 by XXVI § 1. Only XII has an explicit bracketed span. XIV § 2 has a link without a guessed underline.
* The repeal note on XVIII and the text of [XXI § 1](https://www.archives.gov/founding-docs/amendments-11-27#xxi1) support a link from every section of XVIII to XXI § 1. Its return link opens the beginning of XVIII. Android Back restores the exact previous view.

## Verification and repeatable audit

The import used the Archives HTML structure, including headings, paragraph boundaries, explicit line breaks and links. A separate retrieval of the four rendered pages was mapped to the same passage boundaries, removing web link annotations and joining lines split by the web renderer. The two readings were compared in order, including dates and signer groups. The [test resources](../app/src/test/resources) preserve the second reading as UTF-8 SHA-256 fingerprints without trailing newlines, plus the ratification dates and signature group counts. These files stay out of the reader APK.

The JVM suite compares all selectable strings and the two original annotated strings against those references. The Android suite walks the reader and compares actual Compose text against the same independent fingerprints. Both readings come from the National Archives. Independent human editorial review is still needed.

To audit a fresh copy, use Python 3.10+ and curl on a development machine. On Windows use `curl.exe`. Only the downloads require a network connection.

```sh
curl -fL --create-dirs https://www.archives.gov/founding-docs/constitution-transcript -o build/sources/constitution.html
curl -fL --create-dirs https://www.archives.gov/founding-docs/bill-of-rights-transcript -o build/sources/rights.html
curl -fL --create-dirs https://www.archives.gov/founding-docs/amendments-11-27 -o build/sources/amendments.html
curl -fL --create-dirs https://www.archives.gov/founding-docs/declaration-transcript -o build/sources/declaration.html
python tools/check_sources.py build/sources
```

The [verifier](../tools/check_sources.py) uses a [standard-library HTML parser](../tools/transcripts.py) and reads the downloaded pages, bundled data and references. It checks ordering, characters, attribution, dates, signers, marks, change links and the Bill of Rights shortcut. It also derives the expected headings and citation locators from the source structure and passage IDs. It never updates the bundle or the expected results. If a comparison fails, inspect the source and page structure, check any changed reading independently and record any new retrieval date before updating the reference.
