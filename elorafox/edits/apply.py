#!/usr/bin/env python3
"""ELORAFOX: apply EloraFox's edits to the Firefox app code.

Usage: apply.py <gecko>/mobile/android

Each module in MODULES holds EDITS: {file: [(old text, new text), ...]}.
Every old text must appear exactly once. If one is gone, nothing at all is
written and the script stops with an error. Running it twice is harmless.
"""
import sys
from pathlib import Path

sys.dont_write_bytecode = True
import fonts  # noqa: E402
import home_design  # noqa: E402
import home_search  # noqa: E402
import homepage  # noqa: E402
import lighter  # noqa: E402
import links  # noqa: E402
import menu  # noqa: E402
import modes  # noqa: E402
import pages  # noqa: E402
import protection  # noqa: E402
import settings  # noqa: E402
import stability  # noqa: E402
import tab_bar  # noqa: E402
import toolbar  # noqa: E402

MODULES = (toolbar, homepage, settings, protection, menu, modes, home_design, home_search, tab_bar, fonts,
           pages, lighter, stability, links)


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    android = Path(sys.argv[1])
    texts = {}
    for module in MODULES:
        for name, edits in module.EDITS.items():
            path = android / name
            text = texts.get(path) or path.read_text(encoding="utf-8")
            for old, new in edits:
                # What a removal leaves was there before it too, so there the old text must be gone
                if (old not in text and new in text) if new in old else text.count(new) == 1:
                    continue  # already applied
                if text.count(old) != 1:
                    sys.exit(f"ERROR: elorafox/edits/{module.__name__}.py: expected 1 match in "
                             f"{name}, found {text.count(old)}, for:\n{old}")
                text = text.replace(old, new)
            texts[path] = text
    for path, text in texts.items():
        if text != path.read_text(encoding="utf-8"):
            path.write_text(text, encoding="utf-8")
            print(f"Changed {path.name}")


if __name__ == "__main__":
    main()
