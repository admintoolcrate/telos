#!/usr/bin/env python3
"""Checks every quotation in Quotes.kt against the Perseus Digital Library text it cites:
word for word, and at the cited Bekker page (Aristotle) or Stephanus section (Plato).
The family rule (docs/family-look.md); the same check also runs offline in QuotesTest.

    python3 tools/verify_quotes.py
"""
import re
import sys
import urllib.request
from pathlib import Path

BASE = "https://raw.githubusercontent.com/PerseusDL/canonical-greekLit/master/data/"
SOURCES = {
    "aristotle-nicomachean-ethics-rackham": ("tlg0086/tlg010/tlg0086.tlg010.perseus-eng2.xml", "page"),
    "plato-apology-fowler": ("tlg0059/tlg002/tlg0059.tlg002.perseus-eng2.xml", "section"),
}
QUOTES = Path(__file__).resolve().parent.parent / "domain/src/main/kotlin/cc/toolcrate/telos/domain/quotes/Quotes.kt"


def flatten(xml, unit):
    s = re.sub(r"<note\b.*?</note>", " ", xml, flags=re.S)

    def marker(m):
        tag = m.group(0)
        u = re.search(r'unit="([^"]+)"', tag)
        n = re.search(r'\bn="([^"]+)"', tag)
        return f" ⟦{n.group(1)}⟧ " if u and n and u.group(1) == unit else " "

    s = re.sub(r"<milestone\b[^>]*>", marker, s)
    s = re.sub(r"<[^>]+>", " ", s)
    s = re.sub(r"\s+", " ", s)
    return s.translate(str.maketrans({"’": "'", "‘": "'", "“": '"', "”": '"'}))


def main():
    src = QUOTES.read_text(encoding="utf-8")
    quotes = re.findall(r'text = "((?:[^"\\]|\\.)*)",.*?ref = "([^"]+)",.*?source = "([^"]+)"', src, flags=re.S)
    if not quotes:
        sys.exit("No quotations found in Quotes.kt")
    cache, failed = {}, 0
    for text, ref, source in quotes:
        path, unit = SOURCES[source]
        if source not in cache:
            with urllib.request.urlopen(BASE + path) as r:
                cache[source] = flatten(r.read().decode("utf-8"), unit)
        body = cache[source]
        at = body.find(text)
        if at < 0:
            print(f"NOT FOUND in {source}: {text!r}")
            failed += 1
            continue
        found = re.findall("⟦([^⟧]+)⟧", body[:at])
        if not found or found[-1] != ref:
            print(f"WRONG PLACE: {text!r} cited at {ref}, found at {found[-1] if found else '?'}")
            failed += 1
        else:
            print(f"ok  {ref:>6}  {text[:60]}")
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
