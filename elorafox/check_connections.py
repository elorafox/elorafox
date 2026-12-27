#!/usr/bin/env python3
"""Stop when EloraFox would connect to IronFox's servers.

  check_connections.py sources          our settings, and IronFox's patches and files (before a build)
  check_connections.py settings FILE    the finished settings file, Phoenix and IronFox together (during a build)
  check_connections.py app FILE.apk     the settings inside a finished app

What has to be true:
- captive portal detection and the connectivity service are off everywhere, and their addresses are empty
- no other setting or file has an address of IronFox's servers. The Safe Browsing one may stay while Safe Browsing is off

If a new IronFox version makes this stop, look at what it changed. Only add something to the lists below when it can't make
the app connect.
"""

import io
import pathlib
import re
import sys
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent.parent
SERVICES = ("network.captive-portal-service.enabled", "network.connectivity-service.enabled")
EMPTY = (
    "captivedetect.canonicalURL",
    "network.connectivity-service.DNS_HTTPS.domain",
    "network.connectivity-service.DNSv4.domain",
    "network.connectivity-service.DNSv6.domain",
    "network.connectivity-service.IPv4.url",
    "network.connectivity-service.IPv6.url",
)
SAFE_BROWSING = "browser.ironfox.fenix.safeBrowsingEnabled"
SAFE_BROWSING_HOST = "safebrowsing.ironfoxoss.org"
SAFE_BROWSING_APP = "patches/fenix-overlay/app/src/main/java/org/ironfoxoss/ironfox/utils/IronFoxSettings.kt"

# A server name, but not an email address or the ID of an add-on (cursor@ironfoxoss.org)
SERVER = re.compile(r"(?<![\w.@-])(?:[a-z0-9-]+\.)*ironfoxoss\.org(?![\w-])", re.I)
# Websites where add-ons are limited: names to compare with, the app doesn't connect to them
NAMES_ONLY = ("extensions.quarantinedDomains.list",)
# Files that have an address without connecting to it
KNOWN_FILES = {
    "patches/gecko-certificate-pinning.patch": "which certificates to accept, if a page there is opened",
    "patches/fenix-overlay/app/src/main/res/values/ironfox_updater_strings.xml": "text, edits/pages.py puts elorafox.app there",
    "patches/gecko-overlay/ironfox/android/core/src/main/assets/extensions/cursor/manifest.json": "the add-on's homepage link",
}

STRING = r'"(?:[^"\\\n]|\\.)*"' + r"|'(?:[^'\\\n]|\\.)*'"
COMMENT_OR_STRING = re.compile(rf"({STRING})|//[^\n]*|/\*.*?\*/", re.S)
CALL = re.compile(rf"\b(\w+)\s*\(\s*({STRING})\s*(?:,\s*({STRING}|[^,()\"']+?)\s*)?\)")


def check_settings(text, where, finished=True):
    """`finished` is False for our own part of the settings, without Phoenix."""
    problems = []

    def problem(position, what):
        problems.append(f"{where}, line {text.count(chr(10), 0, position) + 1}: {what}")

    # Blank out the comments, with the same length so that the line numbers stay right
    code = COMMENT_OR_STRING.sub(lambda m: m[0] if m[1] else re.sub(r"[^\n]", " ", m[0]), text)
    calls = [(m.start(), m.end(), m[1], m[2][1:-1], m[3]) for m in CALL.finditer(code)]

    def last(name):
        values = [value for _, _, _, n, value in calls if n == name]
        return values[-1] if values else None

    for name in SERVICES:
        good = [(start, end) for start, end, how, n, value in calls
                if n == name and value == "false" and how in ("defaultPref", "lockPref", "pref")]
        if not good:
            problems.append(f"{where}: {name} is not set to false")
        for found in re.finditer(rf"[\"']{re.escape(name)}[\"']", code):
            if not any(start <= found.start() < end for start, end in good):
                problem(found.start(), f"{name} is something else than off: {code[found.start():].splitlines()[0][:100]}")

    for name in EMPTY:
        if last(name) not in ('""', "''"):
            problems.append(f"{where}: {name} has to end up empty, it is {last(name) or 'not set'}")

    safe_browsing = [value for _, _, _, name, value in calls if name == SAFE_BROWSING]
    safe_browsing_off = bool(safe_browsing) and set(safe_browsing) == {"false"}
    for found in SERVER.finditer(code):
        name = next((n for start, end, _, n, _ in calls if start <= found.start() < end), "")
        if name in NAMES_ONLY:
            continue
        if name.startswith("browser.safebrowsing.") and found[0].lower() == SAFE_BROWSING_HOST:
            if not safe_browsing_off:
                problem(found.start(), f"{found[0]} is only allowed while Safe Browsing is off, and {SAFE_BROWSING} is not false")
            continue
        problem(found.start(), f"address of an IronFox server: {found[0]} in {name or 'the code'}")
    if finished and not calls:
        problems.append(f"{where}: no settings found, is this the right file?")
    return problems


def check_sources(root):
    settings = root / "configs/phoenix/ironfox.cfg"
    problems = check_settings(settings.read_text(), settings.relative_to(root), finished=False)

    app = (root / SAFE_BROWSING_APP).read_text()
    if not re.search(r"R\.string\.pref_key_safe_browsing_enabled\),\s*default = false\b", app):
        problems.append(f"{SAFE_BROWSING_APP}: Safe Browsing is not off by default any more")

    for path in sorted([*(root / "patches").rglob("*"), *(root / "configs").rglob("*")]):
        name = str(path.relative_to(root))
        if not path.is_file() or path == settings or name in KNOWN_FILES:
            continue
        try:
            text = path.read_text()
        except UnicodeDecodeError:
            continue  # a picture or a font
        for number, line in enumerate(text.splitlines(), 1):
            if path.suffix == ".patch" and not line.startswith("+"):
                continue
            for found in SERVER.finditer(line):
                problems.append(f"{name}, line {number}: address of an IronFox server: {found[0]}")
    return problems


def check_app(path):
    with zipfile.ZipFile(path) as app, zipfile.ZipFile(io.BytesIO(app.read("assets/omni.ja"))) as omni:
        text = omni.read("defaults/autoconfig/ironfox.cfg").decode()
    return check_settings(text, f"{pathlib.Path(path).name}, ironfox.cfg")


def main():
    match sys.argv[1:]:
        case ["sources"]:
            problems = check_sources(ROOT)
        case ["settings", path]:
            problems = check_settings(pathlib.Path(path).read_text(), path)
        case ["app", path]:
            problems = check_app(path)
        case _:
            sys.exit(__doc__)
    if problems:
        for problem in problems:
            print(f"ERROR: {problem}", file=sys.stderr)
        sys.exit("ERROR: EloraFox could connect to IronFox's servers. See elorafox/check_connections.py")
    print(f"No connections to IronFox's servers ({sys.argv[1]})")


if __name__ == "__main__":
    main()
