"""Extract a separate reading from downloaded National Archives HTML using only the stdlib."""

from dataclasses import dataclass, field
from html.parser import HTMLParser
from pathlib import Path
import re

ROMAN = "I II III IV V VI VII VIII IX X XI XII XIII XIV XV XVI XVII XVIII XIX XX XXI XXII XXIII XXIV XXV XXVI XXVII".split()
STATES = {
    "Connecticut": "ct", "Delaware": "de", "Georgia": "ga", "Maryland": "md",
    "Massachusetts": "ma", "New Hampshire": "nh", "New Jersey": "nj", "New York": "ny",
    "North Carolina": "nc", "Pennsylvania": "pa", "Rhode Island": "ri",
    "South Carolina": "sc", "Virginia": "va",
}
PAGES = {
    "constitution": "constitution-transcript",
    "rights": "bill-of-rights-transcript",
    "amendments": "amendments-11-27",
    "declaration": "declaration-transcript",
}


def check(actual, expected, context):
    if actual != expected:
        raise ValueError(f"Mismatch in {context}. Review the source before changing any data.")


@dataclass
class Block:
    kind: str
    anchor: str = ""
    text: str = ""
    links: list[tuple[str, str]] = field(default_factory=list)


class Transcription(HTMLParser):
    """Read paragraph boundaries, explicit line breaks and the Archives' links."""

    def __init__(self, path: Path):
        super().__init__()
        self.blocks = []
        self.current = None
        self.link = None
        self.feed(path.read_text(encoding="utf-8"))
        self.close()

    def handle_starttag(self, tag, attrs):
        attrs = dict(attrs)
        if tag in ("p", "h2", "h3"):
            self.current = Block(tag, attrs.get("id", ""))
        if self.current is None:
            return
        if tag == "br":
            self.current.text += "\n"
        if tag == "a":
            if self.current.kind.startswith("h") and "id" in attrs:
                self.current.anchor = attrs["id"]
            if attrs.get("href"):
                self.link = len(self.current.text), attrs["href"]

    def handle_data(self, data):
        if self.current is not None:
            self.current.text += data

    def handle_endtag(self, tag):
        if self.current is None:
            return
        if tag == "a" and self.link:
            start, href = self.link
            self.current.links.append((href, self.current.text[start:].strip()))
            self.link = None
        if tag == self.current.kind:
            block = self.current
            # Discard only edge whitespace and HTML indentation after explicit <br>s.
            block.text = re.sub(r"\n[ \r\n\t]*", "\n", block.text.strip())
            if block.text:
                self.blocks.append(block)
            self.current = self.link = None

    def position(self, value):
        return next(i for i, block in enumerate(self.blocks) if block.text == value)


class Reading:
    def __init__(self, directory):
        self.text = {}
        self.dates = {}
        self.states = {}
        self.links = {}
        self.markers = {}
        pages = {key: Transcription(directory / f"{key}.html") for key in PAGES}
        self.constitution(pages["constitution"])
        self.bill_of_rights(pages["rights"])
        self.amendments(pages["amendments"])
        self.declaration(pages["declaration"])

    def add(self, key, value):
        if not value or key in self.text:
            raise ValueError(f"Missing or duplicate passage {key}")
        self.text[key] = value

    def signers(self, blocks, prefix, end, count):
        """Respect the printed order, including two split delegations in the Declaration."""
        key = None
        names = []
        for block in blocks:
            if block.text.startswith(end):
                break
            state = STATES.get(block.text)
            if state:
                key = prefix + state
                if key in self.states:
                    key += "-2"
                if key in self.states:
                    raise ValueError(f"Unexpected repeat of {block.text}")
                self.states[key] = block.text
            else:
                if not key or block.kind != "p":
                    raise ValueError("Unexpected signer layout")
                names.extend(block.text.splitlines())
                if key in self.text:
                    self.text[key] += "\n" + block.text
                else:
                    self.add(key, block.text)
        else:
            raise ValueError("Missing end of signatures")
        check(len(names), count, prefix + "signature count")

    def constitution(self, page):
        start = page.position("Article. I.")
        self.add("preamble", page.blocks[start - 1].text)
        end = page.position("Article. VII.")
        for block in page.blocks[start:end + 2]:
            if block.kind in ("h2", "h3"):
                article, _, section = block.anchor.partition("-")
                number = int(article)
                if section:
                    check(block.text, f"Section. {section}.", "section heading")
                else:
                    check(block.text, f"Article. {ROMAN[number - 1]}.", "article heading")
                key = "art-" + article + ("-s" + section if section else "")
                clause = 0
            else:
                clause += 1
                identifier = f"{key}-c{clause}"
                self.add(identifier, block.text)
                for href, span in block.links:
                    if href.startswith("/founding-docs/amendments-11-27#toc-amendment-"):
                        target = ROMAN.index(href.rsplit("-", 1)[1].upper()) + 1
                        self.links[identifier] = target, span
        # Closing material after Article VII, including the secretary's attestation.
        for i, label in enumerate(("corrections", "attest", "convention", "president"), end + 2):
            self.add("sign-" + label, page.blocks[i].text)
        self.signers(page.blocks[end + 6:], "sign-", "For biographies", 38)

    def bill_of_rights(self, page):
        # The earlier 1789 resolution includes twelve proposals and different punctuation.
        start = page.position("The U.S. Bill of Rights")
        date = re.search(r"were ratified (\w+ \d+, \d{4})", page.blocks[start + 1].text)[1]
        for n in range(1, 11):
            heading, body = page.blocks[start + 2*n:start + 2*n + 2]
            check(heading.text, "Amendment " + ROMAN[n - 1], "Bill of Rights heading")
            self.dates[n] = date
            self.add(f"amend-{n}-p1", body.text)

    def amendments(self, page):
        start = page.position("AMENDMENT XI")
        end = page.position("Back to Constitution Main Page")
        for block in page.blocks[start:end]:
            text = block.text
            if block.kind != "p":
                if text.startswith("AMENDMENT "):
                    n = ROMAN.index(text.split()[1]) + 1
                    check(block.anchor, ROMAN[n - 1].lower(), "amendment anchor")
                    section = None
                    paragraph = 0
                else:
                    section = int(re.fullmatch(r"Section (\d+)\.", text)[1])
                    check(block.anchor, ROMAN[n - 1].lower() + str(section), "section anchor")
            elif text.startswith(("Passed by Congress", "Originally proposed")):
                line = re.search(r"Ratified (\w+ \d+, \d{4})\.(.*)$", text)
                if not line:
                    raise ValueError(f"Missing ratification date for amendment {n}")
                self.dates[n] = line[1]
                expected = " Repealed by amendment 21." if n == 18 else ""
                check(line[2], expected, f"note following amendment {n} ratification")
            elif text.startswith(("Note:", "*")):
                continue
            elif section:
                key = f"amend-{n}-s{section}"
                if key in self.text:
                    # XXIII § 1 and XXV § 4 each contain two source paragraphs.
                    self.text[key] += "\n\n" + text
                else:
                    self.add(key, text)
            else:
                paragraph += 1
                self.add(f"amend-{n}-p{paragraph}", text)
        for key, tokens in (("amend-12-p1", ("[", "]*")), ("amend-14-s2", ("*",))):
            self.markers[key] = [(self.text[key].index(t), t) for t in tokens]
        for note in ("*Superseded by section 3 of the 20th amendment.",
                     "*Changed by section 1 of the 26th amendment."):
            page.position(note)

    def declaration(self, page):
        start = page.position("In Congress, July 4, 1776")
        end = page.position("Georgia")
        self.add("decl-dateline", page.blocks[start].text)
        for n, block in enumerate(page.blocks[start + 1:end], 1):
            check(block.kind, "p", "Declaration paragraph")
            self.add(f"decl-p{n}", block.text)
        self.signers(page.blocks[end:], "decl-sign-", "Back to Main Declaration Page", 56)

    def selectable(self, key):
        text = self.text[key]
        for offset, marker in reversed(self.markers.get(key, [])):
            text = text[:offset] + text[offset + len(marker):]
        return text
