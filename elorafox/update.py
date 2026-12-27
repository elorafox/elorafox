#!/usr/bin/env python3
"""Move EloraFox to a new IronFox or Firefox version, in a separate copy.

  update.py check                 what is new (only reads)
  update.py notify                the same, and open an issue on GitHub if there is something new (the daily check does this)
  update.py prepare               make the copy, merge the new IronFox and/or set the new Firefox version, download,
                                  apply every patch and edit
  update.py build                 build the app in the copy (hours)
  update.py test --phone SERIAL   install that app on a test phone and try it. This erases the EloraFox that is there

Apart from that issue it never uploads anything, and it never changes the branch you work on: the result is the branch `update/<version>` in the
copy. Every step stops at the first problem and says what it was.

The copy goes in the folder given by --work or ELORAFOX_UPDATE_DIR. It needs about 80 GB.
"""

import argparse
import datetime
import json
import os
import pathlib
import re
import shutil
import subprocess
import sys
import time
import urllib.request

REPO = pathlib.Path(__file__).resolve().parent.parent
BRANCH = "elorafox"
IRONFOX = "https://github.com/ironfox-oss/IronFox"
# IronFox's release tags are kept apart: ours have the same kind of name (v162.0.2)
IRONFOX_TAGS = "refs/ironfox-tags"
GITHUB = "elorafox/elorafox"
MAINTAINER = "gaining"
MOZILLA_VERSIONS = "https://product-details.mozilla.org/1.0/mobile_versions.json"
MOZILLA_TAGS = "https://hg-edge.mozilla.org/releases/mozilla-release/json-tags"
APP_ID = "app.elorafox.browser.nightly"
NEEDED_GB = 80


class Stop(Exception):
    """A problem that a person has to look at."""


def run(*cmd, cwd=REPO, check=True):
    done = subprocess.run([str(c) for c in cmd], cwd=cwd, capture_output=True, text=True)
    if check and done.returncode:
        raise Stop(f"`{' '.join(map(str, cmd))}` failed:\n{(done.stderr or done.stdout).strip()}")
    return done.stdout.strip()


def fetch_json(url):
    with urllib.request.urlopen(url, timeout=60) as answer:
        return json.load(answer)


def numbers(version):
    return tuple(int(n) for n in version.lstrip("v").split("."))


def release_tags():
    run("git", "fetch", "--no-tags", IRONFOX, f"+refs/tags/v*:{IRONFOX_TAGS}/v*")
    tags = run("git", "for-each-ref", "--format=%(refname:lstrip=2)", IRONFOX_TAGS).split()
    return sorted((t for t in tags if re.fullmatch(r"v\d+(\.\d+)+", t)), key=numbers)


def pinned(text, name):
    found = re.search(rf"^(?:readonly )?{name}='([^']*)'", text, re.M)
    if not found:
        raise Stop(f"{name} is missing from scripts/versions.sh: IronFox changed that file")
    return found[1]


def plan():
    """What EloraFox is on, and what it could move to."""
    tags = release_tags()
    merged = [t for t in tags if subprocess.run(["git", "merge-base", "--is-ancestor", f"{IRONFOX_TAGS}/{t}", BRANCH], cwd=REPO).returncode == 0]
    if not merged:
        raise Stop(f"No IronFox release found in the branch {BRANCH}")
    ours = pinned(run("git", "show", f"{BRANCH}:scripts/versions.sh"), "IRONFOX_GECKO_VERSION")
    ironfox_new = tags[-1] if numbers(tags[-1]) > numbers(merged[-1]) else None
    base = ours
    if ironfox_new:
        base = pinned(run("git", "show", f"{IRONFOX_TAGS}/{ironfox_new}:scripts/versions.sh"), "IRONFOX_GECKO_VERSION")
        if numbers(base) < numbers(ours):
            base = ours
    firefox = fetch_json(MOZILLA_VERSIONS)["version"]
    newer = numbers(firefox) > numbers(base)
    # Between small versions, IronFox's patches still fit. A big one is IronFox's work: wait for it.
    small = newer and numbers(firefox)[0] == numbers(base)[0]
    return {
        "ours": ours,
        "ironfox_now": merged[-1],
        "ironfox_new": ironfox_new,
        "firefox": firefox,
        "firefox_new": firefox if small else None,
        "waiting": newer and not small,
        "target": firefox if small else base,
    }


def cmd_check(_args):
    p = plan()
    print(f"EloraFox: Firefox {p['ours']}, IronFox {p['ironfox_now']}")
    print(f"Newest IronFox: {p['ironfox_new'] or 'the one we have'}")
    print(f"Newest Firefox for Android: {p['firefox']}")
    if p["waiting"]:
        print("That Firefox is a big new version: wait until IronFox has it.")
    if p["ironfox_new"] or p["firefox_new"]:
        print(f"Next: `update.py prepare` makes a copy for {p['target']}.")
    elif not p["waiting"]:
        print("Nothing to do.")


def news(p):
    """Title and text of the issue for what is new, or None."""
    now = f"EloraFox is on Firefox {p['ours']} (IronFox {p['ironfox_now']})."
    notes = f"What changed in Firefox: https://www.firefox.com/en-US/firefox/android/{p['firefox']}/releasenotes/\n" \
            "Security fixes: https://www.mozilla.org/en-US/security/advisories/"
    if p["ironfox_new"] or p["firefox_new"]:
        parts = [f"Firefox {p['target']}"] if p["target"] != p["ours"] else []
        if p["ironfox_new"]:
            parts.append(f"IronFox {p['ironfox_new']}")
            notes += f"\nWhat changed in IronFox: {IRONFOX}/blob/{p['ironfox_new']}/CHANGELOG.md"
        return "Update to " + " and ".join(parts), f"{now}\n\nNext: `elorafox/update.py prepare`\n\n{notes}"
    if p["waiting"]:
        return (f"Firefox {p['firefox']} is out, waiting for IronFox",
                f"{now}\n\nThis is a big new version, so IronFox's changes have to be ready for it first. "
                f"There will be another issue when they are.\n\n{notes}")
    return None


def cmd_notify(args):
    cmd_check(args)
    new = news(plan())
    if args.try_out:
        new = ("Test of the daily check", "The daily check for new versions can open issues. This one can be closed.")
    if not new:
        return
    title, text = new
    known = json.loads(run("gh", "issue", "list", "-R", GITHUB, "--state", "all", "--label", "new version",
                           "--limit", "500", "--json", "title"))
    if any(issue["title"] == title for issue in known):
        print(f"There is already an issue: {title}")
        return
    print(run("gh", "issue", "create", "-R", GITHUB, "--title", title, "--body", text,
              "--label", "new version", "--assignee", MAINTAINER))


def work_dir(args):
    if not args.work:
        raise Stop("Say where the copy goes: --work FOLDER, or set ELORAFOX_UPDATE_DIR")
    return pathlib.Path(args.work).expanduser().resolve()


def logged(name, command, cwd):
    """Run a long command with its output in a file; stop with the errors if it fails."""
    log = cwd / f"update-{name}.log"
    print(f"{datetime.datetime.now():%H:%M} {name}... (output: {log})", flush=True)
    with open(log, "wb") as out:
        # The scripts ask with one letter and no Enter; `y` is the answer for every question in a new copy
        code = subprocess.run(["bash", "-c", f"yes | tr -d '\\n' | {command}; exit ${{PIPESTATUS[2]}}"],
                              cwd=cwd, stdout=out, stderr=subprocess.STDOUT).returncode
    text = log.read_text(errors="replace").replace("\r", "\n")
    if code:
        errors = sorted(set(re.findall(r"^(?:e: .*|.*\berror: .*|.*ERROR.*|.*FAILED.*|.*Hunk #\d+ FAILED.*)$", text, re.M)))
        raise Stop(f"{name} failed (code {code}). Errors:\n" + "\n".join(e[:300] for e in errors[-20:]) +
                   "\n\nLast lines:\n" + "\n".join(text.splitlines()[-12:]))
    return text


def set_firefox(copy, version):
    tag = f"FIREFOX-ANDROID_{version.replace('.', '_')}_RELEASE"
    nodes = [t["node"] for t in fetch_json(MOZILLA_TAGS)["tags"] if t["tag"] == tag]
    if len(nodes) != 1:
        raise Stop(f"Mozilla has no source tag {tag} (yet)")
    path = copy / "scripts/versions.sh"
    text = path.read_text()
    old = pinned(text, "IRONFOX_GECKO_VERSION")
    old_node = pinned(text, "IRONFOX_GECKO_COMMIT")
    text = text.replace(f"IRONFOX_GECKO_VERSION='{old}'", f"IRONFOX_GECKO_VERSION='{version}'")
    text = text.replace(f"# Version: {old} (RELEASE)", f"# Version: {version} (RELEASE)")
    text = text.replace(old_node, nodes[0])
    text = re.sub(r"(IRONFOX_VERSION_DATE=)'[^']*'", rf"\1'{datetime.date.today():%Y.%m.%d}'", text)
    path.write_text(text)
    log = copy / "CHANGELOG.md"
    log.write_text(log.read_text().replace(old, version))
    logged("checksum", "./scripts/get_sources.sh firefox checksum-update", copy)
    if pinned(path.read_text(), "IRONFOX_GECKO_SHA512SUM") == pinned(run("git", "show", "HEAD:scripts/versions.sh", cwd=copy),
                                                                     "IRONFOX_GECKO_SHA512SUM"):
        raise Stop("The checksum of Firefox's source did not change: the download went wrong")


def check_parts(copy):
    """Firefox names the versions of its parts; ours have to be the same."""
    text = (copy / "scripts/versions.sh").read_text()
    gecko = copy / "external/gecko"
    if (gecko / "mobile/android/version.txt").read_text().strip() != pinned(text, "IRONFOX_GECKO_VERSION"):
        raise Stop("The downloaded source is not the version we asked for")
    services = next((gecko / "mobile/android/android-components/plugins").rglob("ApplicationServices.kt")).read_text()
    glean = (gecko / "gradle/libs.versions.toml").read_text()
    for name, source, pattern in (("IRONFOX_AS_VERSION", services, r'VERSION = "([^"]+)"'),
                                  ("IRONFOX_GLEAN_VERSION", glean, r'^glean = "([^"]+)"')):
        wanted = re.search(pattern, source, re.M)
        if not wanted or wanted[1] != pinned(text, name):
            raise Stop(f"Firefox wants {wanted[1] if wanted else 'an unknown version'} for {name}, "
                       f"versions.sh has {pinned(text, name)}: update that part too")


def check_connections(copy, *what):
    """Stops if the new version would connect to IronFox's servers."""
    print(run(sys.executable, copy / "elorafox/check_connections.py", *what, cwd=copy))


def cmd_prepare(args):
    p = plan()
    if not (p["ironfox_new"] or p["firefox_new"]):
        print("Nothing to do.")
        return
    copy = work_dir(args)
    if copy.exists():
        raise Stop(f"{copy} is already there. Look at it, and remove or rename it first")
    if run("git", "status", "--porcelain"):
        raise Stop("There are changes that are not committed: commit them first, the copy only gets commits")
    copy.parent.mkdir(parents=True, exist_ok=True)
    free = shutil.disk_usage(copy.parent).free / 1e9
    if free < NEEDED_GB:
        raise Stop(f"Only {free:.0f} GB free, {NEEDED_GB} GB needed")

    run("git", "clone", "--branch", BRANCH, REPO, copy)
    run("git", "checkout", "-b", f"update/{p['target']}", cwd=copy)
    for key in ("user.name", "user.email"):
        value = run("git", "config", key, check=False)
        if value:
            run("git", "config", key, value, cwd=copy)
    if args.env:
        shutil.copy(args.env, copy / "env_override.sh")

    if p["ironfox_new"]:
        ref = f"{IRONFOX_TAGS}/{p['ironfox_new']}"
        run("git", "fetch", "--no-tags", REPO, f"{ref}:{ref}", cwd=copy)
        merge = subprocess.run(["git", "merge", "-m", f"Merge IronFox {p['ironfox_new']}", ref], cwd=copy, capture_output=True, text=True)
        if merge.returncode:
            files = run("git", "diff", "--name-only", "--diff-filter=U", cwd=copy, check=False)
            raise Stop(f"IronFox {p['ironfox_new']} and EloraFox changed the same lines. Fix these in {copy}:\n{files or merge.stderr}")
    check_connections(copy, "sources")
    if p["target"] != p["ours"]:
        path = copy / "scripts/versions.sh"
        text = path.read_text()
        path.write_text(text.replace(f"ELORAFOX_FIX_RELEASE='{pinned(text, 'ELORAFOX_FIX_RELEASE')}'", "ELORAFOX_FIX_RELEASE=''"))
        if run("git", "status", "--porcelain", "--untracked-files=no", cwd=copy):
            run("git", "commit", "-am", "New Firefox version: no fix number", cwd=copy)
    if p["firefox_new"]:
        set_firefox(copy, p["firefox_new"])
        run("git", "commit", "-am", f"Move to Firefox {p['firefox_new']}", cwd=copy)

    logged("download", "./scripts/get_sources.sh", copy)
    check_parts(copy)
    logged("prebuild", "./scripts/prebuild.sh", copy)
    print(f"Ready. The new version is on the branch update/{p['target']} in {copy}. Next: `update.py build`")


def cmd_build(args):
    copy = work_dir(args)
    started = time.time()
    logged("build", "./scripts/build.sh arm64", copy)
    apks = [a for a in (copy / "outputs/apk").rglob("*arm64*.apk") if a.stat().st_mtime > started]
    if len(apks) != 1:
        raise Stop(f"Expected one new app file, found {len(apks)}")
    check_connections(copy, "app", apks[0])
    print(f"Built in {(time.time() - started) / 60:.0f} minutes: {apks[0]}")


def cmd_test(args):
    copy = work_dir(args)
    apks = sorted((copy / "outputs/apk").rglob("*arm64*.apk"), key=lambda a: a.stat().st_mtime)
    if not apks:
        raise Stop("No app file: build first")
    versions = (copy / "scripts/versions.sh").read_text()
    version = pinned(versions, "IRONFOX_GECKO_VERSION") + pinned(versions, "ELORAFOX_FIX_RELEASE")

    def adb(*cmd, check=True):
        return run("adb", "-s", args.phone, *cmd, check=check)

    def screen():
        adb("shell", "uiautomator", "dump", "/sdcard/u.xml", check=False)
        return adb("shell", "cat", "/sdcard/u.xml", check=False)

    def in_front():
        return any(APP_ID in line for line in adb("shell", "dumpsys", "window").splitlines() if "mFocusedApp" in line)

    def tap(text):
        if not in_front():
            raise Stop("EloraFox is not in front any more")
        found = re.search(rf'text="{re.escape(text)}"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', screen())
        if found:
            x1, y1, x2, y2 = map(int, found.groups())
            adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2))
            time.sleep(3)
        return bool(found)

    if "isKeyguardShowing=true" in adb("shell", "dumpsys", "window"):
        raise Stop("The phone is locked: unlock it first")
    adb("logcat", "-b", "crash", "-c", check=False)
    if APP_ID in adb("shell", "pm", "list", "packages").replace("package:", "").split():
        adb("uninstall", APP_ID)
    adb("install", "--user", "0", apks[-1])
    results = [("the app has the new version", f"versionName={version}." in adb("shell", "dumpsys", "package", APP_ID))]
    adb("shell", "monkey", "-p", APP_ID, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(15)
    results.append(("it opens", in_front()))
    for _ in range(3):
        if not tap("Continue"):
            break
    tap("Not now")
    results.append(("the homepage shows", "Search or enter address" in screen()))
    for address in ("https://example.com/", "https://www.wikipedia.org/"):
        adb("shell", "am", "start", "-a", "android.intent.action.VIEW", "-d", address, "-p", APP_ID)
        time.sleep(12)
        name = address.split("/")[2].removeprefix("www.")
        results.append((f"{name} opens with its address", bool(re.search(rf'content-desc="[^"]*{re.escape(name)}', screen()))))
    results.append(("no crashes", APP_ID not in adb("logcat", "-d", "-b", "crash", check=False)))
    for name, good in results:
        print(("PASS  " if good else "FAIL  ") + name)
    if not all(good for _, good in results):
        raise Stop("The new version is not ready")
    print("The quick check passed. Try the rest by hand before you merge it.")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("step", choices=("check", "notify", "prepare", "build", "test"))
    parser.add_argument("--work", default=os.environ.get("ELORAFOX_UPDATE_DIR"), help="folder for the copy")
    parser.add_argument("--env", default=os.environ.get("ELORAFOX_BUILD_ENV"), help="this computer's env_override.sh")
    parser.add_argument("--phone", help="the test phone, as `adb devices` names it")
    parser.add_argument("--try-out", action="store_true", help="with notify: open a test issue")
    args = parser.parse_args()
    if args.step == "test" and not args.phone:
        parser.error("test needs --phone")
    try:
        {"check": cmd_check, "notify": cmd_notify, "prepare": cmd_prepare, "build": cmd_build, "test": cmd_test}[args.step](args)
    except Stop as problem:
        sys.exit(f"STOPPED: {problem}")


if __name__ == "__main__":
    main()
