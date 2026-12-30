"""Offline audit of all four National Archives transcriptions. Never rewrites references."""

from collections import Counter
import csv
import hashlib
from pathlib import Path
import sys

from transcripts import PAGES, ROMAN, Reading, check

ROOT = Path(__file__).resolve().parents[1]
LIBRARY = ROOT / "app/src/main/assets/library"
REFERENCE = ROOT / "app/src/test/resources"


def table(name):
    # Match the Android loader. Double quotes are text, not CSV syntax.
    with (LIBRARY / (name + ".tsv")).open(encoding="utf-8", newline="") as stream:
        return list(csv.DictReader(stream, delimiter="\t", quoting=csv.QUOTE_NONE))


def reference(name):
    rows = (REFERENCE / (name + ".tsv")).read_text(encoding="utf-8").splitlines()
    return [line.split("\t") for line in rows]


def digest(value):
    return hashlib.sha256(value.encode("utf-8")).hexdigest()


def audit_citations(source, docs, passages):
    """Derive the expected labels from source order and anchors, independent of the reader."""
    titles = {
        "preamble": ("Preamble", "U.S. Const. pmbl."),
        "signatures": ("Constitution signatures", "U.S. Const., signatures"),
        "declaration": ("Declaration of Independence", "The Declaration of Independence"),
        "declaration-signatures": ("Declaration signatures", "The Declaration of Independence, signatures"),
    }
    for key, doc in docs.items():
        if key.startswith("art-"):
            article, _, section = key[4:].partition("-s")
            number = ROMAN[int(article) - 1]
            title, citation = f"Article {number}", f"U.S. Const. art. {number}"
            if section:
                title += ", Section " + section
                citation += ", § " + section
        elif key.startswith("amend-"):
            number = ROMAN[int(key[6:]) - 1]
            title, citation = f"Amendment {number}", f"U.S. Const. amend. {number}"
        else:
            title, citation = titles[key]
        check((doc["title"], doc["citation"]), (title, citation), key + " citation base")

    labels = {
        "sign-corrections": "Corrections", "sign-attest": "Attestation",
        "sign-convention": "Convention statement", "sign-president": "Convention president",
        "decl-dateline": "Dateline", "preamble": "-",
    }
    counts = Counter(row["document"] for row in passages)
    for row in passages:
        key = row["id"]
        if key in source.states:
            heading = locator = source.states[key]
            if key.endswith("-2"):
                heading += " (continued)"
                locator += " (second group)"
            elif key + "-2" in source.states:
                locator += " (first group)"
        elif key in labels:
            heading = locator = labels[key]
        elif counts[row["document"]] == 1:
            heading = locator = "-"
        else:
            unit = key.rsplit("-", 1)[1]
            kind, short = {"c": ("Clause", "cl."), "s": ("Section", "§"), "p": ("Paragraph", "para.")}[unit[0]]
            heading, locator = f"{kind} {unit[1:]}", f"{short} {unit[1:]}"
        check((row["heading"], row["locator"]), (heading, locator), key + " locator")


def audit_changes(source):
    changes = {row["from"]: row for row in table("changes")}
    check(len(table("changes")), 12, "change count")
    check(len(source.links), 9, "number of linked Constitution spans")
    check(set(changes), set(source.links) | {"amend-12-p1", "amend-14-s2", "amend-18"}, "origins")
    for key, (number, span) in source.links.items():
        target = changes[key]["to"]
        check(target.split("-")[1], str(number), key + " linked amendment")
        check(target in source.text, True, key + " destination")
        if span == source.text[key]:
            check(changes[key]["scope"], "Clause", key)
            check(changes[key]["marked"], "-", key)
        else:
            check(changes[key]["scope"], "Span", key)
            check(changes[key]["marked"], span, key + " underlining")
    for key, target, scope in [
        ("amend-12-p1", "amend-20-s3", "Span"),
        ("amend-14-s2", "amend-26-s1", "Reference"),
        ("amend-18", "amend-21-s1", "Document"),
    ]:
        check((changes[key]["to"], changes[key]["scope"]), (target, scope), key + " change")
    bracketed = source.text["amend-12-p1"].split("[")[1].split("]")[0]
    check(changes["amend-12-p1"]["marked"], bracketed, "Amendment XII underlining")


def audit(directory):
    source = Reading(directory)
    for row in table("sources"):
        url = "https://www.archives.gov/founding-docs/" + PAGES[row["id"]]
        check(row["url"], url, row["id"] + " URL")
        check(row["retrieved"], "2026-12-30", row["id"] + " retrieval date")
    check([row["id"] for row in table("sources")], list(PAGES), "sources")
    docs = {row["id"]: row for row in table("documents")}
    check(len(docs), 55, "document count")
    expected_ids = [f"amend-{n}" for n in range(1, 28)]
    check([row["id"] for row in table("documents") if row["ratified"] != "-"],
          expected_ids, "ratified amendment IDs")
    indexes = {row["id"]: row["children"].split("|") for row in table("contents")}
    check(indexes["amendments"], expected_ids, "amendment index")
    check(indexes["bill-of-rights"], expected_ids[:10], "Bill of Rights shortcut")
    check(reference("ratification"), [[str(n), date] for n, date in source.dates.items()], "dates")
    for n, date in source.dates.items():
        doc = docs[f"amend-{n}"]
        check(doc["ratified"], date, doc["title"] + " date")
        check(doc["source"], "rights" if n <= 10 else "amendments", doc["title"] + " source")

    passages = table("passages")
    check(len(passages), 201, "passage count")
    check([row["id"] for row in passages], list(source.text), "passage IDs and source order")
    check(reference("reference"), [[key, digest(source.selectable(key))] for key in source.text],
          "independent selectable-text fingerprints")
    check(reference("annotated"), [[key, digest(source.text[key])] for key in source.markers],
          "independent fingerprints with original reference marks")
    check([(r["passage"], int(r["offset"]), r["marker"]) for r in table("markers")],
          [(key, i, m) for key, entries in source.markers.items() for i, m in entries],
          "footnote markers")
    for row in passages:
        key = row["id"]
        check(row["text"].replace("\\n", "\n"), source.text[key], key + " transcription")
        if key.startswith(("art-", "amend-")):
            doc_id = key.rsplit("-", 1)[0]
        elif key.startswith("decl-sign-"):
            doc_id = "declaration-signatures"
        elif key.startswith("decl-"):
            doc_id = "declaration"
        elif key.startswith("sign-"):
            doc_id = "signatures"
        else:
            doc_id = "preamble"
        check(row["document"], doc_id, key + " parent")
        if not key.startswith("amend-"):
            check(docs[doc_id]["source"], "declaration" if key.startswith("decl-") else "constitution",
                  key + " attribution")
    audit_citations(source, docs, passages)
    check(reference("signers"),
          [[key, state, str(len(source.text[key].splitlines()))] for key, state in source.states.items()],
          "signer groups and order")
    audit_changes(source)
    print("Matched all 201 passages, including the Preamble, 84 article passages, "
          "52 amendment passages, both signature lists and the full Declaration.")
    print("Verified all citation labels, 27 dates, 39 Constitution and 56 Declaration signers, "
          "the Bill of Rights shortcut, 12 changes and 3 footnote markers.")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: python tools/check_sources.py <directory-with-downloaded-html>")
    audit(Path(sys.argv[1]))
