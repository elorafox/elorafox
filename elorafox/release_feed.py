#!/usr/bin/env python3
"""ELORAFOX: writes updates.json, which tells installed copies of EloraFox what the newest version is.

Usage: release_feed.py FOLDER_OF_THE_WEBSITE SIGNED_APK [SIGNED_APK ...]

Run it after the release is on GitHub, with the same signed files (one for each kind of phone). It checks the
signature, and downloads each file from GitHub to compare it with yours, so nobody is offered something that isn't
there or isn't the same. Then push the website: that is the moment people are told about the new version.
"""
import hashlib
import json
import os
import re
import subprocess
import sys
import urllib.request
from pathlib import Path

PACKAGE = "app.elorafox.browser"
RELEASES = "https://github.com/elorafox/elorafox/releases"
# What the app accepts, as in EloraReleases.kt of the updater
LINK = re.compile(re.escape(RELEASES) + r"/download/v[0-9]+(\.[0-9]+)*/EloraFox-[0-9A-Za-z][0-9A-Za-z._-]*\.apk")
SIGNER = "8ce5d882146ddb24f57e7e62f54243755c7ebec0f5beb2173384cf043c85fa2b"
# The last three bits of the version code, as in Variant.kt of the updater
VARIANTS = {0b000: "armeabi-v7a", 0b010: "arm64-v8a", 0b110: "x86_64", 0b111: "universal"}


def tool(name):
    sdk = Path(os.environ.get("ANDROID_HOME", Path.home() / "Android/Sdk")) / "build-tools"
    found = sorted(sdk.glob(f"*/{name}"), key=lambda p: [int(n) for n in re.findall(r"\d+", p.parent.name)])
    return str(found[-1]) if found else sys.exit(f"ERROR: {name} not found in {sdk}")


def run(*command):
    return subprocess.run(command, check=True, capture_output=True, text=True).stdout


def sha512(stream):
    digest = hashlib.sha512()
    while block := stream.read(1 << 20):
        digest.update(block)
    return digest.hexdigest()


def describe(apk):
    """Returns the version, the variant and its entry, or stops if something about the file isn't right."""
    first_line = run(tool("aapt2"), "dump", "badging", apk).splitlines()[0]
    package, code, version = re.match(r"package: name='(.+?)' versionCode='(\d+)' versionName='(.+?)'", first_line).groups()
    if package != PACKAGE:
        sys.exit(f"ERROR: {apk} is {package}, not {PACKAGE}")
    signers = re.findall(r"certificate SHA-256 digest: (\w+)", run(tool("apksigner"), "verify", "--print-certs", apk))
    if set(signers) != {SIGNER}:
        sys.exit(f"ERROR: {apk} is not signed with EloraFox's key")
    variant = VARIANTS.get(int(code) & 0b111) or sys.exit(f"ERROR: version code {code} is of no known kind of phone")
    with open(apk, "rb") as file:
        checksum = sha512(file)
    url = f"{RELEASES}/download/v{version}/{Path(apk).name}"
    if not LINK.fullmatch(url):
        sys.exit(f"ERROR: the app would refuse {url}")
    print(f"{variant}: {version} ({code}), comparing with {url}")
    with urllib.request.urlopen(url) as response:
        if sha512(response) != checksum:
            sys.exit(f"ERROR: the file on GitHub is not the same as {apk}")
    return version, variant, {"version-code": int(code), "sha512sum": checksum, "url": url}


def main():
    if len(sys.argv) < 3 or not Path(sys.argv[1], "CNAME").is_file():
        sys.exit(__doc__)
    apks = [describe(apk) for apk in sys.argv[2:]]
    versions = {version for version, _, _ in apks}
    if len(versions) != 1 or len({variant for _, variant, _ in apks}) != len(apks):
        sys.exit("ERROR: give one file for each kind of phone, all of the same version")
    version = versions.pop()
    feed = {PACKAGE: {"version": version, "release-notes": f"{RELEASES}/tag/v{version}"}}
    feed[PACKAGE].update({variant: entry for _, variant, entry in apks})
    target = Path(sys.argv[1], "updates.json")
    target.write_text(json.dumps(feed, indent=2) + "\n")
    print(f"Wrote {target}. Push the website to tell people about {version}.")


if __name__ == "__main__":
    main()
