#!/usr/bin/env python3
"""Checks every quotation in Quotes.kt against the Perseus Digital Library text it cites, under
the family rules (docs/family-look.md → Quotations): the translator's words at the cited Bekker
page (Aristotle) or Stephanus section (Plato), each reading as a whole sentence. The only edits
allowed are a leading connective left off with the next word capitalised, a sentence ended early
on a full stop, and " … " for words left out in the middle of one sentence.
The same check runs offline in QuotesTest.

    python3 tools/verify_quotes.py
"""
import re
import sys
import urllib.request
from pathlib import Path

BASE = "https://raw.githubusercontent.com/PerseusDL/canonical-greekLit/master/data/"
SOURCES = {
    "aristotle-nicomachean-ethics-rackham": ("tlg0086/tlg010/tlg0086.tlg010.perseus-eng2.xml", "page"),
}
ROOT = Path(__file__).resolve().parent.parent
QUOTES = ROOT / "domain/src/main/kotlin/cc/toolcrate/telos/domain/quotes/Quotes.kt"
# Quotations on the website: <blockquote>“…”</blockquote> followed by a <figcaption> naming the work.
SITE_WORKS = {"Nicomachean Ethics": "aristotle-nicomachean-ethics-rackham"}

CONNECTIVE = re.compile(
    r"(?:^|[.?!⟧]) *(?:Moreover|For|And|But|Hence|Thus|Therefore|Similarly|So|Again|Now|Accordingly|Indeed|Then|Also),? *$"
)
BOUNDARY = re.compile(r"(?:^|[.?!⟧]) *$")


def normal(s):
    return s.translate(str.maketrans({"’": "'", "‘": "'", "“": '"', "”": '"'}))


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
    return normal(s)


def whole_sentence_problem(text):
    if not text[:1].isupper():
        return "must start with a capital"
    if text[-1:] not in (".", "?"):
        return "must end with a full stop"
    if text.startswith("…") or text.rstrip(".?").endswith("…"):
        return "no leading or trailing ellipsis"
    if any(c in text for c in '"“”'):
        return "the screen adds the inverted commas"
    return None


def locate(body, quote):
    """Where the quotation starts in the source under the whole-sentence rules, or -1."""
    q = normal(quote)
    end = q[-1]
    if end not in ".?":
        return -1
    parts = q[:-1].split(" … ")
    first = parts[0]
    for form in dict.fromkeys([first, first[:1].lower() + first[1:]]):
        start = 0
        while True:
            at = body.find(form, start)
            if at < 0:
                break
            start = at + 1
            before = body[max(0, at - 40):at]
            rule = BOUNDARY if form[:1].isupper() else CONNECTIVE
            if not rule.search(before):
                continue
            pos, ok = at + len(form), True
            for part in parts[1:]:
                nxt = body.find(part, pos)
                if nxt < 0 or any(c in ".?!" for c in body[pos:nxt]):
                    ok = False
                    break
                pos = nxt + len(part)
            if not ok or pos >= len(body):
                continue
            stop = body[pos]
            if (stop == "?") if end == "?" else (stop in ".;:,—"):
                return at
    return -1


def main():
    src = QUOTES.read_text(encoding="utf-8")
    quotes = re.findall(r'text = "((?:[^"\\]|\\.)*)",.*?ref = "([^"]+)",.*?source = "([^"]+)"', src, flags=re.S)
    if not quotes:
        sys.exit("No quotations found in Quotes.kt")
    for page in sorted((ROOT / "docs").glob("*.html")):
        html = page.read_text(encoding="utf-8")
        for text, caption in re.findall(r"<blockquote>“(.*?)”</blockquote>\s*<figcaption>(.*?)</figcaption>", html, flags=re.S):
            caption = re.sub(r"<[^>]+>", "", caption)
            work = next((w for w in SITE_WORKS if w in caption), None)
            ref = re.search(r"\b(\d{2,4}[a-e])\b", caption)
            if not work or not ref:
                print(f"UNKNOWN SOURCE on {page.name}: {caption!r}")
                quotes.append((text, "?", "?"))
                continue
            quotes.append((text, ref.group(1), SITE_WORKS[work]))
    cache, failed = {}, 0
    for text, ref, source in quotes:
        problem = whole_sentence_problem(text)
        if problem:
            print(f"NOT A WHOLE SENTENCE ({problem}): {text!r}")
            failed += 1
            continue
        if source not in SOURCES:
            print(f"NO SOURCE for {text!r}")
            failed += 1
            continue
        path, unit = SOURCES[source]
        if source not in cache:
            with urllib.request.urlopen(BASE + path) as r:
                cache[source] = flatten(r.read().decode("utf-8"), unit)
        body = cache[source]
        at = locate(body, text)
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
