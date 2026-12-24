#!/usr/bin/env python3
# This Source Code Form is subject to the terms of the Mozilla Public
# License, v. 2.0. If a copy of the MPL was not distributed with this
# file, You can obtain one at http://mozilla.org/MPL/2.0/.
"""EloraFox's translations. See README.md in this folder.

translate.py new LANGUAGE   make the files for a language, or add the texts it lacks (fr, pt-rBR, zh-rCN)
translate.py check          look for mistakes in every language, and for text written straight into the code
"""
import re
import sys
import xml.etree.ElementTree as ET
from collections import Counter
from pathlib import Path

ELORAFOX = Path(__file__).resolve().parent.parent
RES = ELORAFOX / "fenix-overlay/app/src/main/res"
LANGUAGE = re.compile(r"[a-z]{2,3}(-r[A-Z]{2})?|b\+[A-Za-z0-9+]+")
PLACEHOLDER = re.compile(r"%(?:\d+\$)?[sd]")
BARE_QUOTE = re.compile(r"(?<!\\)'")
TODO = "TODO"
# Text shown to people, given as a literal: Text("Hello"), title = "Hello", contentDescription = "Hello"
LITERALS = (
    re.compile(r'\bText\(\s*"(?!@)[^"$]*[A-Za-z]{2}'),
    re.compile(r'\b(?:text|title|summary|contentDescription|hint|message)\s*=\s*"(?!@)[^"$]*[A-Za-z]{2}'),
    re.compile(r'\b(?:setTitle|setMessage|setText|setSummary|makeText)\(\s*"(?!@)[^"$]*[A-Za-z]{2}'),
)
BRAND = '"EloraFox"'


def english():
    """{file name: [(comment, name, raw text), ...]} of everything to translate."""
    files = {}
    for path in sorted((RES / "values").glob("elorafox_*.xml")):
        texts, comment = [], None
        parser = ET.XMLParser(target=ET.TreeBuilder(insert_comments=True))
        for node in ET.parse(path, parser).getroot():
            if node.tag is ET.Comment:
                comment = " ".join(node.text.split())
            elif node.tag == "string":
                if node.get("translatable") != "false":
                    texts.append((comment, node.get("name"), raw(node)))
                comment = None
        if texts:
            files[path.name] = texts
    return files


def raw(node):
    return "".join([node.text or ""] + [ET.tostring(child, encoding="unicode") for child in node])


def escape(text):
    return text.replace("&", "&amp;").replace("<", "&lt;")


def languages():
    return sorted(path for path in RES.glob("values-*") if any(path.glob("elorafox_*.xml")))


def new(language):
    if not LANGUAGE.fullmatch(language):
        sys.exit(f"{language} is no Android language code. Use one like fr, pt-rBR or zh-rCN.")
    folder = RES / f"values-{language}"
    folder.mkdir(exist_ok=True)
    for name, texts in english().items():
        path = folder / name
        done = {node.get("name") for node in ET.parse(path).getroot().iter("string")} if path.exists() else set()
        old = path.read_text(encoding="utf-8") if path.exists() else (
            '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n</resources>\n')
        lines = []
        for comment, key, text in texts:
            # Those still waiting are comments, so the app shows English for them
            if key in done or f'name="{key}"' in old:
                continue
            if comment:
                lines.append(f"    <!-- {comment} -->\n")
            lines.append(f'    <!-- {TODO} <string name="{key}">{escape(text)}</string> -->\n')
        if lines:
            path.write_text(old.replace("</resources>", "".join(lines) + "</resources>"), encoding="utf-8")
        print(f"{path.relative_to(ELORAFOX.parent)}: {len([line for line in lines if TODO in line])} texts added")


def check():
    problems = []
    source = {name: {key: text for _, key, text in texts} for name, texts in english().items()}
    total = sum(map(len, source.values()))
    for folder in languages():
        count = 0
        for path in sorted(folder.glob("elorafox_*.xml")):
            where = path.relative_to(RES)
            try:
                nodes = list(ET.parse(path).getroot().iter("string"))
            except ET.ParseError as error:
                problems.append(f"{where}: not valid XML, {error}")
                continue
            for name, times in Counter(node.get("name") for node in nodes).items():
                if times > 1:
                    problems.append(f"{where}: {name} is there {times} times")
            for node in nodes:
                name, text = node.get("name"), raw(node)
                original = source.get(path.name, {}).get(name)
                if original is None:
                    problems.append(f"{where}: {name} is not a text of EloraFox, or is in another file")
                    continue
                count += 1
                if not text.strip():
                    problems.append(f"{where}: {name} is empty")
                if Counter(PLACEHOLDER.findall(text)) != Counter(PLACEHOLDER.findall(original)):
                    problems.append(f"{where}: {name} must keep {PLACEHOLDER.findall(original) or 'no placeholder'}")
                if BARE_QUOTE.search(text) and not (text.startswith('"') and text.endswith('"')):
                    problems.append(f"{where}: {name} has a ' without a \\ before it")
        print(f"{folder.name.removeprefix('values-')}: {count} of {total} texts translated")
    # Tools, whose text is not in the app, and lighter.py, which only takes code out of the app
    tools = (Path(__file__).resolve(), ELORAFOX / "update.py", ELORAFOX / "edits/lighter.py")
    code = [path for path in ELORAFOX.rglob("*") if path.suffix in (".kt", ".py") and path not in tools]
    for path in sorted(code):
        for number, line in enumerate(path.read_text(encoding="utf-8").splitlines(), 1):
            if BRAND not in line and any(literal.search(line) for literal in LITERALS):
                problems.append(f"{path.relative_to(ELORAFOX)}:{number}: text in the code: {line.strip()}")
    for problem in problems:
        print("PROBLEM", problem)
    print(f"{total} English texts, {len(languages())} languages, {len(problems)} problems")
    return 1 if problems else 0


if __name__ == "__main__":
    if sys.argv[1:] == ["check"]:
        sys.exit(check())
    if len(sys.argv) == 3 and sys.argv[1] == "new":
        new(sys.argv[2])
    else:
        sys.exit(__doc__)
