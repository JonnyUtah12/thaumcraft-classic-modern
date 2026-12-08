#!/usr/bin/env python3
"""Measure every formatting code carried by the 309 Thaumonomicon page values.

t_aa83fa15. Reads the player's extracted original lang
(``../reference/assets/thaumcraft/lang/en_US.lang``, Thaumcraft 4.2.3.5),
extracts the 309 ``tc.research_page.*`` values and enumerates every
formatting-code class present -- discovering it by measurement, never
assuming it -- then writes the inventory to
``docs/research-page-formatting-inventory.json``.

Discovery rules (every class is scanned; anything found outside the
classified set fails the run rather than being silently dropped):

  * section codes  -- U+00A7 followed by one character (1.7.10 vanilla
    ``FontRenderer`` formatting; every U+00A7 in a value must be paired).
  * angle tags     -- every ``<...>`` run must be one of the spellings the
    original renderer accepts: ``<BR>``, ``<BR/>``, ``<LINE>``, ``<LINE/>``,
    ``<IMG>``, ``</IMG>`` (TCFontRenderer.java:630-649); every ``<`` and
    ``>`` character must belong to such a run.
  * backslash escapes, ``&`` codes, ``#``/``$`` tokens -- the brief's
    expected classes; measured here and reported even at zero.
  * ``%`` -- reported as a non-code observation; a ``%s``-style format
    specifier fails the run.

The build-time conversion (D-016 option 2, ``ResearchOriginalLang``) carries
these values **verbatim** into the generated research lang, so this
inventory applies to the converted artifact unchanged.

The 1.21.1 equivalence verdicts are verified against the decompiled 1.21.1
sources (NeoForm cache, ``sourcesAndCompiledWithNeoForge``):

  * section codes -- ``ChatFormatting`` carries every code with the same
    char and semantics and ``Style.applyLegacyFormat`` implements the legacy
    flag behaviour (a colour clears k/l/m/n/o; RESET yields ``Style.EMPTY``),
    but 1.21.1 has NO automatic U+00A7 string parser: the section sign occurs
    in the whole decompiled tree only in ``ChatFormatting`` itself plus
    strip-only/debug call sites (``ChunkMap`` debug output,
    ``LegacyQueryHandler``, ``LegacyServerPinger``). The page renderer must
    parse the pairs into ``Style`` (BOOK-3b scope).
  * ``<BR>`` -- a real newline is a hard line break on the wrap path
    (``StringSplitter.splitLines`` treats ``'\\n'`` as a line break), so the
    faithful equivalent is ``\\n`` in the JSON lang value; single-line draw
    calls ignore it, so the renderer must use the split/wrap path (the
    original did the same: TCFontRenderer.java:630-631 replaces ``<BR>``
    with ``'\\n'`` before wrapping).
  * ``<LINE>`` -- no 1.21.1 component or draw primitive for an inline
    horizontal rule; the original blitted a 96x4 slice of
    ``textures/gui/gui_researchbook.png`` (TCFontRenderer.java:573-575).
    Custom drawing required.
  * ``<IMG>`` -- no 1.21.1 component embeds an arbitrary texture; the
    original parsed ``domain:path:x:y:width:height:scale``, bound the
    texture and drew the crop scaled and centred
    (TCFontRenderer.java:576-592, 644-649). Custom drawing required.

Run:
  python3 scripts/measure_page_formatting.py          # regenerate the JSON
  python3 scripts/measure_page_formatting.py --check  # verify the committed copy

Exit codes: 0 ok; 1 measurement/guard failure or --check mismatch;
2 reference tree missing.
"""

import argparse
import collections
import json
import re
import sys
from pathlib import Path

REPO = Path(__file__).resolve().parent.parent
DEFAULT_LANG = REPO.parent / "reference" / "assets" / "thaumcraft" / "lang" / "en_US.lang"
OUT_JSON = REPO / "docs" / "research-page-formatting-inventory.json"

PAGE_PREFIX = "tc.research_page."
EXPECTED_PAGE_KEYS = 309

# The 1.7.10 section-code space and its 1.21.1 ChatFormatting counterpart.
SECTION_MEANING = {
    "0": ("black", "BLACK"), "1": ("dark blue", "DARK_BLUE"),
    "2": ("dark green", "DARK_GREEN"), "3": ("dark aqua", "DARK_AQUA"),
    "4": ("dark red", "DARK_RED"), "5": ("dark purple", "DARK_PURPLE"),
    "6": ("gold", "GOLD"), "7": ("gray", "GRAY"),
    "8": ("dark gray", "DARK_GRAY"), "9": ("blue", "BLUE"),
    "a": ("green", "GREEN"), "b": ("aqua", "AQUA"),
    "c": ("red", "RED"), "d": ("light purple", "LIGHT_PURPLE"),
    "e": ("yellow", "YELLOW"), "f": ("white", "WHITE"),
    "k": ("obfuscated", "OBFUSCATED"), "l": ("bold", "BOLD"),
    "m": ("strikethrough", "STRIKETHROUGH"), "n": ("underline", "UNDERLINE"),
    "o": ("italic", "ITALIC"), "r": ("reset", "RESET"),
}
SECTION_COLOR_CODES = set("0123456789abcdef")
SECTION_FORMAT_CODES = {"k", "l", "m", "n", "o"}

# Tag spellings the original renderer accepts (TCFontRenderer.java:630-649).
# Only the first four occur in the file; BR/ and LINE/ are listed because
# the renderer accepts them and a future edit could introduce them.
TAG_MEANING = {
    "<BR>": ("line break; the renderer replaces it with a newline before "
             "wrapping (TCFontRenderer.java:630-631)", "newline"),
    "<BR/>": ("line break, self-closing spelling; accepted by the renderer "
              "but not used by any page value", "newline"),
    "<LINE>": ("horizontal rule; the renderer substitutes a '\\n@n@\\n' "
               "placeholder and blits a 96x4 slice of "
               "textures/gui/gui_researchbook.png at (24,184) "
               "(TCFontRenderer.java:573-575, 632-637)", "horizontal rule"),
    "<LINE/>": ("horizontal rule, self-closing spelling; accepted by the "
                "renderer but not used by any page value", "horizontal rule"),
    "<IMG>": ("inline image; payload is domain:path:x:y:width:height:scale, "
              "bound and drawn as a scaled, centred crop "
              "(TCFontRenderer.java:576-592, 644-649)", "inline image"),
    "</IMG>": ("closing tag of the inline-image payload", "inline image"),
}
TAGS_ACCEPTED = set(TAG_MEANING)

# Prior measurements recorded by BD-59 (docs/BEHAVIORAL_DEVIATIONS.md),
# cross-checked here so a silent drift in the reference file is loud.
BD59_CROSSCHECKS = {
    "<BR>": {"occurrences": 541, "pages": 256},
    "section-total": {"occurrences": 370, "pages": 86},
    "#l": {"occurrences": 0},
    "$#": {"occurrences": 0},
}

EQ_SECTION = {
    "exists": "yes (as data; no automatic parser)",
    "note": ("1.21.1 ChatFormatting carries every 1.7.10 section code with "
             "the same char and semantics, and Style.applyLegacyFormat "
             "implements the legacy flag behaviour (a colour clears "
             "k/l/m/n/o; RESET yields Style.EMPTY). 1.21.1 has NO automatic "
             "section-sign string parser -- the decompiled sources carry "
             "U+00A7 only in ChatFormatting itself plus strip-only/debug "
             "call sites (ChunkMap debug output, LegacyQueryHandler, "
             "LegacyServerPinger) -- so the page renderer must parse the "
             "pairs into Style (BOOK-3b scope). Not a platform wall."),
}
EQ_BR = {
    "exists": "yes",
    "note": ("A real newline is a hard line break on the wrap path: "
             "StringSplitter.splitLines treats '\\n' as a line break "
             "(1.21.1 StringSplitter.java:195-215, 265) and JSON lang "
             "spells it \\n. Caveat: single-line draw calls ignore '\\n'; "
             "the renderer must use the split/wrap path -- the original did "
             "the same, replacing <BR> with '\\n' before wrapping "
             "(TCFontRenderer.java:630-631)."),
}
EQ_LINE = {
    "exists": "no",
    "note": ("1.21.1 has no component or draw primitive for an inline "
             "horizontal rule. The original substituted a '\\n@n@\\n' "
             "placeholder and blitted a 96x4 slice of "
             "textures/gui/gui_researchbook.png at (24,184) "
             "(TCFontRenderer.java:573-575, 632-637). Custom drawing "
             "required (BOOK-3b)."),
}
EQ_IMG = {
    "exists": "no",
    "note": ("No 1.21.1 component embeds an arbitrary texture. The original "
             "parsed domain:path:x:y:width:height:scale, bound the texture "
             "and drew the crop scaled and centred "
             "(TCFontRenderer.java:576-592, 644-649); all 29 payloads in the "
             "file are thaumcraft:textures/misc/research*.png. Custom "
             "drawing required (BOOK-3b)."),
}
EQ_ABSENT = {
    "exists": "n/a (absent)",
    "note": ("Measured zero occurrences across the 309 page values; nothing "
             "to render, so no equivalence question arises."),
}


def fail(msg):
    print(f"FAIL: {msg}", file=sys.stderr)
    sys.exit(1)


def display_path(p):
    try:
        return str(p.relative_to(REPO))
    except ValueError:
        return str(p)


def read_page_values(lang_path):
    """Return the ordered (key, value) page pairs from the lang file."""
    raw = lang_path.read_bytes().decode("utf-8")
    pairs = []
    seen = set()
    for line in raw.split("\n"):
        if line.endswith("\r"):
            line = line[:-1]
        if not line.startswith(PAGE_PREFIX):
            continue
        key, _, value = line.partition("=")
        if key in seen:
            fail(f"duplicate page key {key}")
        seen.add(key)
        pairs.append((key, value))
    if len(pairs) != EXPECTED_PAGE_KEYS:
        fail(f"expected {EXPECTED_PAGE_KEYS} {PAGE_PREFIX}* keys, found {len(pairs)}")
    return pairs


def scan(pairs):
    """Discover every code class. Returns (codes, extras, guard_notes)."""
    joined = "\n".join(v for _, v in pairs)

    # -- section codes: every U+00A7 must be paired with a following char.
    n_section_chars = joined.count("\u00a7")
    sec_matches = re.findall("\u00a7.", joined)
    if n_section_chars != len(sec_matches):
        fail("unpaired section sign at end of a page value")
    sec_counts = collections.Counter(sec_matches)

    # -- angle tags: every <...> run must be an accepted spelling; every
    #    < and > character must belong to such a run.
    runs = re.findall("<[^>\n]*>", joined)
    run_counts = collections.Counter(runs)
    unknown = [r for r in run_counts if r not in TAGS_ACCEPTED]
    if unknown:
        fail(f"unclassified angle-tag run(s): {unknown!r}")
    consumed = sum(len(r) for r in runs)
    leftover_lt = joined.count("<") - sum(r.count("<") for r in runs)
    leftover_gt = joined.count(">") - sum(r.count(">") for r in runs)
    if leftover_lt or leftover_gt:
        fail(f"angle bracket outside any tag run: < {leftover_lt}, > {leftover_gt}")
    assert consumed >= 0

    # -- the brief's expected classes, measured even at zero.
    backslash = re.findall("\\\\.", joined)
    amp = re.findall("&[0-9a-zA-Z]", joined)
    hash_tok = re.findall("#[A-Za-z]", joined)
    dollar_tok = re.findall(r"\$[A-Za-z#]", joined)
    for name, found in (("backslash escape", backslash), ("& code", amp),
                        ("# token", hash_tok), ("$ token", dollar_tok)):
        if found:
            fail(f"unclassified {name} occurrence(s): {sorted(set(found))!r}")

    # -- percent: report as prose, but a format specifier fails the run.
    pct_spec = re.findall(r"%[sdf]", joined)
    if pct_spec:
        fail(f"percent format specifier(s): {pct_spec!r}")
    pct_count = joined.count("%")

    codes = []

    def page_stats(pred, extend_start_to=None, extend_end_to=None):
        occ = 0
        pages = 0
        example = None
        for key, value in pairs:
            hits = [m.start() for m in re.finditer(re.escape(pred), value)]
            if hits:
                pages += 1
                occ += len(hits)
                if example is None:
                    s = max(0, hits[0] - 40)
                    e = min(len(value), hits[0] + len(pred) + 40)
                    # For paired tags, quote the whole pair rather than a window
                    # that cuts the payload in half.
                    if extend_start_to is not None:
                        j = value.rfind(extend_start_to, 0, hits[0])
                        if j >= 0:
                            s = max(0, j - 20)
                    if extend_end_to is not None:
                        j = value.find(extend_end_to, hits[0])
                        if j >= 0:
                            e = min(len(value), j + len(extend_end_to) + 20)
                    example = (key, value[s:e])
        assert example is not None, f"{pred!r} counted but no example captured"
        return occ, pages, example

    for spelling in sorted(sec_counts):
        char = spelling[1]
        # 1.7.10's FontRenderer accepts either case (§B == §b); the literal
        # spelling stays as found, the meaning lookup is case-normalised.
        lc = char.lower()
        if lc not in SECTION_MEANING:
            fail(f"unexpected section-code character {char!r} "
                 f"(spelling {spelling!r}) outside the 1.7.10 code space")
        meaning, constant = SECTION_MEANING[lc]
        if lc in SECTION_COLOR_CODES:
            cls = "section-colour"
        elif lc in SECTION_FORMAT_CODES:
            cls = "section-format"
        else:  # 'r'
            cls = "section-reset"
        occ, pages, example = page_stats(spelling)
        assert occ == sec_counts[spelling]
        codes.append({
            "spelling": spelling,
            "class": cls,
            "meaning1710": f"1.7.10 {meaning} ({constant})",
            "occurrences": occ,
            "pages": pages,
            "exampleKey": example[0],
            "exampleExcerpt": example[1],
            "equivalent1211": dict(EQ_SECTION),
        })

    TAG_DISPLAY_ORDER = ["<BR>", "<BR/>", "<IMG>", "</IMG>", "<LINE>", "<LINE/>"]
    for spelling in sorted(run_counts, key=TAG_DISPLAY_ORDER.index):
        meaning, role = TAG_MEANING[spelling]
        extend = {}
        if spelling == "<IMG>":
            extend = {"extend_end_to": "</IMG>"}
        elif spelling == "</IMG>":
            extend = {"extend_start_to": "<IMG>"}
        occ, pages, example = page_stats(spelling, **extend)
        assert occ == run_counts[spelling]
        eq = EQ_BR if spelling in ("<BR>", "<BR/>") else \
            EQ_LINE if spelling in ("<LINE>", "<LINE/>") else EQ_IMG
        codes.append({
            "spelling": spelling,
            "class": "tag",
            "meaning1710": meaning,
            "occurrences": occ,
            "pages": pages,
            "exampleKey": example[0],
            "exampleExcerpt": example[1],
            "equivalent1211": dict(eq),
        })

    # Codes that occur zero times are NOT part of the inventory; they are
    # reported in the absent section with their measurement.
    absent = {}
    for char, (meaning, _constant) in sorted(SECTION_MEANING.items()):
        if f"\u00a7{char}" not in sec_counts:
            absent[f"\u00a7{char}"] = {
                "occurrences": 0,
                "note": f"1.7.10 {meaning}; not used by any page value.",
            }
    for spelling in sorted(TAGS_ACCEPTED - set(run_counts)):
        absent[spelling] = {
            "occurrences": 0,
            "note": TAG_MEANING[spelling][0],
        }
    for spelling, note in (
        ("#l", "link code named by the card brief; measured 0 (BD-59 agrees)."),
        ("$#", "colour prefix named by the card brief; measured 0 (BD-59 agrees)."),
        ("$-prefixed codes", "scanned for '$' followed by a letter or '#': "
         "0 occurrences."),
        ("&0-&f/&k/&l/&m/&n/&o/&r", "scanned for '&' followed by an "
         "alphanumeric: 0 occurrences. The file's only '&' is the literal "
         "ampersand in tc.research_name.PLANTS ('Plants & Trees'), outside "
         "the 309 page values."),
        ("backslash escapes (\\n etc.)", "the whole reference file contains "
         "zero backslash characters, so no Properties-style escape occurs "
         "in any page value and the converter's unescape never fires."),
    ):
        absent[spelling] = {"occurrences": 0, "note": note}

    extras = {
        "percentChars": pct_count,
        "percentNote": ("literal percent signs in prose ('% chance that ...', "
                        "'% more', '%.'); no %s/%d/%f-style format specifier "
                        "occurs."),
        "angleBracketAccounting": {
            "lt": joined.count("<"), "gt": joined.count(">"),
            "allInsideClassifiedTags": True,
        },
    }
    return codes, absent, extras


def adjacent_key_scan(lang_path):
    """The graph's 310th page textKey (VAMPBAT page 0) sits outside the
    tc.research_page namespace; measure it too so the scope note is factual."""
    raw = lang_path.read_bytes().decode("utf-8")
    for line in raw.split("\n"):
        if line.startswith("focus.upgrade.vampirebats.text="):
            value = line.partition("=")[2]
            has_code = bool(re.search("\u00a7|<[^>\n]*>|\\\\|&[0-9a-zA-Z]", value))
            return {
                "key": "focus.upgrade.vampirebats.text",
                "why": ("the shipped graph carries 310 page textKeys: the 309 "
                        "tc.research_page.* plus this one (VAMPBAT page 0, "
                        "BD-59). It is outside the tc.research_page namespace "
                        "and outside this card's 309-page scope; measured here "
                        "for completeness."),
                "carriesFormattingCodes": has_code,
            }
    return {"key": "focus.upgrade.vampirebats.text",
            "why": "not present in the reference lang",
            "carriesFormattingCodes": None}


def build_inventory(lang_path):
    pairs = read_page_values(lang_path)
    codes, absent, extras = scan(pairs)

    sec_occ = sum(c["occurrences"] for c in codes if c["class"].startswith("section"))
    sec_pages = sum(1 for _, v in pairs if "\u00a7" in v)
    tag_occ = sum(c["occurrences"] for c in codes if c["class"] == "tag")
    pages_with_code = sum(1 for _, v in pairs
                          if re.search("\u00a7|<BR>|<LINE>|<IMG>", v))
    code_free = [k for k, v in pairs
                 if not re.search("\u00a7|<BR>|<LINE>|<IMG>", v)]

    # BD-59 cross-checks.
    cross = {}
    for spelling, exp in BD59_CROSSCHECKS.items():
        if spelling == "section-total":
            got = {"occurrences": sec_occ, "pages": sec_pages}
        elif spelling == "#l":
            got = {"occurrences": 0}
        elif spelling == "$#":
            got = {"occurrences": 0}
        else:
            row = next((c for c in codes if c["spelling"] == spelling), None)
            got = {"occurrences": row["occurrences"] if row else 0,
                   "pages": row["pages"] if row else 0}
        cross[spelling] = {"bd59": exp, "measured": got,
                           "match": all(got.get(k) == v for k, v in exp.items())}

    inventory = {
        "what": ("Measured inventory of every 1.7.10 formatting code carried "
                 "by the 309 Thaumonomicon page values (the tc.research_page.* "
                 "values of the player's extracted original lang). The "
                 "build-time conversion (D-016 option 2, ResearchOriginalLang) "
                 "carries these values verbatim, so the inventory applies to "
                 "the converted artifact unchanged."),
        "source": ("../reference/assets/thaumcraft/lang/en_US.lang "
                   "(Thaumcraft 4.2.3.5, player-extracted; kept outside the "
                   "repository, see docs/licensing-and-attribution.md)"),
        "generatedBy": "scripts/measure_page_formatting.py",
        "regenerate": "python3 scripts/measure_page_formatting.py",
        "verify": "python3 scripts/measure_page_formatting.py --check",
        "scope": {
            "pageKeys": len(pairs),
            "expectedPageKeys": EXPECTED_PAGE_KEYS,
            "totalCharsInValues": sum(len(v) for _, v in pairs),
            "note": ("Page values only. The shipped graph carries 310 page "
                     "textKeys; the 310th is recorded under adjacentKeys."),
            "examplePolicy": ("exampleExcerpt is a verbatim window of the "
                              "page value around the code's first occurrence "
                              "(paired image tags are quoted whole); "
                              "exampleKey names the page so the full value "
                              "can be read from the source lang."),
        },
        "totals": {
            "sectionCodeOccurrences": sec_occ,
            "sectionCodeDistinctPages": sec_pages,
            "tagOccurrences": tag_occ,
            "allCodeOccurrences": sec_occ + tag_occ,
            "pagesWithAtLeastOneCode": pages_with_code,
            "pagesWithoutAnyCode": len(code_free),
        },
        "codes": codes,
        "absentFromBrief": absent,
        "nonCodeObservations": extras,
        "coverage": {
            "pagesWithAtLeastOneCode": pages_with_code,
            "codeFreePageKeys": code_free,
        },
        "adjacentKeys": [adjacent_key_scan(lang_path)],
        "crossChecksVsBD59": cross,
        "equivalenceSources": [
            "1.21.1 decompiled sources (NeoForm cache, "
            "sourcesAndCompiledWithNeoForge): net/minecraft/ChatFormatting.java, "
            "net/minecraft/network/chat/Style.java (applyLegacyFormat), "
            "net/minecraft/client/StringSplitter.java (newline handling), and "
            "the whole-tree U+00A7 scan (no automatic section-sign parser).",
            "1.7.10 original renderer: decompiled "
            "thaumcraft/client/lib/TCFontRenderer.java:563-655 "
            "(<BR>/<BR/>/<LINE>/<LINE/>/<IMG> handling) and vanilla "
            "FontRenderer section-code parsing.",
            "docs/BEHAVIORAL_DEVIATIONS.md BD-59 (prior partial measurement, "
            "cross-checked above).",
        ],
    }
    return inventory


def render(inventory):
    return json.dumps(inventory, ensure_ascii=False, indent=2) + "\n"


def main():
    ap = argparse.ArgumentParser(
        description="Measure the 1.7.10 formatting-code inventory across "
                    "the 309 Thaumonomicon page values (t_aa83fa15).")
    ap.add_argument("--lang", type=Path, default=DEFAULT_LANG,
                    help=f"original lang file (default {DEFAULT_LANG})")
    ap.add_argument("--out", type=Path, default=OUT_JSON,
                    help=f"output JSON (default {OUT_JSON})")
    ap.add_argument("--check", action="store_true",
                    help="regenerate in memory and verify the committed copy "
                         "byte-for-byte; do not write")
    args = ap.parse_args()

    if not args.lang.exists():
        print(f"reference tree missing: {args.lang}", file=sys.stderr)
        print("this measurement needs the player's extracted original assets "
              "(see docs/licensing-and-attribution.md)", file=sys.stderr)
        sys.exit(2)

    inventory = build_inventory(args.lang)
    text = render(inventory)

    # Cross-checks must match; a mismatch means the reference file drifted.
    for spelling, row in inventory["crossChecksVsBD59"].items():
        if not row["match"]:
            fail(f"BD-59 cross-check mismatch for {spelling}: {row}")

    if args.check:
        if not args.out.exists():
            fail(f"committed inventory missing: {args.out}")
        committed = args.out.read_text(encoding="utf-8")
        if committed != text:
            fail(f"{args.out} is stale -- re-run "
                 f"python3 {Path(__file__).relative_to(REPO)}")
        print(f"OK: {display_path(args.out)} matches a fresh measurement "
              f"({inventory['scope']['pageKeys']} page keys, "
              f"{len(inventory['codes'])} codes, "
              f"{inventory['totals']['allCodeOccurrences']} occurrences)")
        return

    args.out.write_text(text, encoding="utf-8")
    print(f"wrote {display_path(args.out)}: "
          f"{inventory['scope']['pageKeys']} page keys, "
          f"{len(inventory['codes'])} codes, "
          f"{inventory['totals']['allCodeOccurrences']} occurrences "
          f"(section {inventory['totals']['sectionCodeOccurrences']}, "
          f"tag {inventory['totals']['tagOccurrences']}); "
          f"{inventory['totals']['pagesWithAtLeastOneCode']} pages carry a code")


if __name__ == "__main__":
    main()