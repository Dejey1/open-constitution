"""Audit the bundled demo against two downloaded National Archives pages.

Pass a directory containing constitution.html and amendments.html. This offline
checker never changes either the library or the independent test fingerprints.
"""

import csv
import hashlib
from html.parser import HTMLParser
from pathlib import Path
import sys

ROOT = Path(__file__).resolve().parents[1]
LIBRARY = ROOT / "app/src/main/assets/library"
REFERENCE = ROOT / "app/src/test/resources/reference.tsv"


class Transcription(HTMLParser):
    """Keep the exact characters of each paragraph under its HTML heading ID."""

    def __init__(self, path):
        super().__init__()
        self.paragraphs = {}
        self.links = []
        self.heading = None
        self.in_heading = False
        self.text = None
        self.link_start = None
        self.feed(path.read_text(encoding="utf-8"))
        self.close()

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag in ("h2", "h3"):
            self.heading = None
            self.in_heading = True
        if self.in_heading and "id" in attrs:
            self.heading = attrs["id"]
        if self.heading and tag == "p":
            self.text = ""
        if self.heading == "1-3" and tag == "a" and self.text is not None:
            self.link_start = len(self.text), attrs.get("href")

    def handle_data(self, data):
        if self.text is not None:
            self.text += data

    def handle_endtag(self, tag):
        if tag in ("h2", "h3"):
            self.in_heading = False
        if tag == "a" and self.link_start is not None:
            start, href = self.link_start
            self.links.append((href, self.text[start:]))
            self.link_start = None
        if tag == "p" and self.text is not None:
            self.paragraphs.setdefault(self.heading, []).append(self.text)
            self.text = None


def table(name):
    with (LIBRARY / (name + ".tsv")).open(encoding="utf-8", newline="") as stream:
        return list(csv.DictReader(stream, delimiter="\t"))


def check(actual, expected, context):
    if actual != expected:
        raise SystemExit(f"Mismatch in {context}. Review the source before changing any data.")


def audit(directory):
    original = Transcription(directory / "constitution.html")
    amendments = Transcription(directory / "amendments.html").paragraphs
    passages = {}
    clauses = original.paragraphs["1-3"]
    check(len(clauses), 7, "Article I, Section 3")
    for number, text in enumerate(clauses, 1):
        passages[f"art-1-s3-c{number}"] = text

    docs = {doc["id"]: doc for doc in table("documents")}
    for roman, number in (("xvii", 17), ("xviii", 18), ("xxi", 21)):
        identifier = f"amend-{number}"
        note = amendments[roman][0]
        check(note.split("Ratified ")[1].split(".")[0], docs[identifier]["ratified"], identifier)
        if number == 17:
            # The first two <p>s are the dates and the Archives' editorial note.
            check(len(amendments[roman]), 5, identifier)
            for index, text in enumerate(amendments[roman][2:], 1):
                passages[f"{identifier}-p{index}"] = text
        else:
            for index in range(1, 4):
                text, = amendments[roman + str(index)]
                passages[f"{identifier}-s{index}"] = text

    check("Repealed by amendment 21." in amendments["xviii"][0], True, "repeal note")
    marked = [row for row in table("changes") if row["marked"] != "-"]
    check(original.links, [
        ("/founding-docs/amendments-11-27#toc-amendment-xvii", row["marked"])
        for row in marked
    ], "Archives change anchors")
    bundled = table("passages")
    reference = dict(line.split("\t") for line in REFERENCE.read_text("ascii").splitlines())
    check([row["id"] for row in bundled], list(passages), "passage IDs and order")
    check(list(reference), list(passages), "reference IDs and order")
    for row in bundled:
        key = row["id"]
        check(row["text"], passages[key], key)
        check(hashlib.sha256(passages[key].encode()).hexdigest(), reference[key], key)
    print(f"Matched {len(passages)} passages, 3 ratification dates, 2 change spans and the repeal note.")


if __name__ == "__main__":
    if len(sys.argv) != 2:
        raise SystemExit("Usage: python tools/check_sources.py <directory-with-downloaded-html>")
    audit(Path(sys.argv[1]))
