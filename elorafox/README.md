# EloraFox

EloraFox is built on top of IronFox. This branch (`elorafox`) is IronFox plus:

1. EloraFox's own files, kept in new folders so they never conflict with IronFox.
2. A small number of edits to IronFox's own files, each marked with `ELORAFOX`.

What that means for users, and why: [docs/DIFFERENCES.md](../docs/DIFFERENCES.md).

To list every edit to IronFox's files: `git grep -n ELORAFOX -- ':!elorafox'`

## Where things live

| Path | What it is |
| --- | --- |
| `elorafox/branding/generate.py` | Makes every icon and logo from the two drawings below. Run it after changing one. |
| `elorafox/branding/icon_fox.svg`, `icon_monochrome.txt` | The launcher icon: the fox in the crescent moon, without its sky, and its outline for themed icons. Traced from the owner's picture. |
| `elorafox/branding/about.svg` | The sitting fox of the homepage and the About page. Traced from the owner's picture. |
| `elorafox/fenix-overlay/` | Android app files that replace IronFox's (launcher icons, wordmarks, splash) or add to them (settings screens in `java/app/elorafox/browser/settings`). Copied in after IronFox's overlay during prebuild. |
| `elorafox/theme/apply_theme.py` | EloraFox's colors (dark, light, private, pure black), Poppins and corner sizes. Change the palette at the top; prebuild writes it into the Firefox source. |
| `elorafox/theme/fonts/` | Poppins, under the SIL Open Font License (`OFL.txt`). |
| `elorafox/edits/` | Small edits to the Firefox app code, applied by `apply.py`: `toolbar.py` (buttons and their switches), `homepage.py` (homepage as a tab, custom homepage for Home and new tabs, Settings > Homepage), `settings.py` (main settings screen and its sections), `protection.py` (no protection questions during setup, uBlock Origin preinstalled), `menu.py` (three-dots menu as a panel on the toolbar's side), `modes.py` (Basic and Advanced mode, Appearance and Privacy & Security pages), `home_design.py` (the lake, glass tab tray, suggested sites), `home_search.py` (searching in the homepage's own box), `tab_bar.py` (the bar with open tabs), `fonts.py` (Poppins where Firefox asks for Android's font), `pages.py` (Firefox's own settings pages in EloraFox's design, page slides, the address fix for new tabs), `lighter.py` (what is left out to save memory and space), `stability.py` (a crash of Android 11 and older, and one on devices with a broken key storage), `links.py` (no question about opening a link in EloraFox itself). |
| `elorafox/translate/` | How to translate EloraFox, and the script that adds a language and looks for mistakes. |
| `elorafox/prebuild.sh` | EloraFox prebuild steps (renames IronFox to EloraFox in app text, applies the theme and edits). Called from the `ELORAFOX` hooks in `scripts/prebuild-if.sh`. |
| `elorafox/update.py` | Moves EloraFox to a new IronFox or Firefox version in a separate copy (see below). |
| `elorafox/release_feed.py` | Tells installed copies about a new release (see Identity). |
| `elorafox/quick-build.sh` | A quick build to try changes (about 5 minutes), run inside of a source folder that was already built once. Not for releases: it doesn't shrink the app and skips lint. |
| `elorafox/branding/wordmark.svg` | The name as lettering, for the homepage and the welcome page (`elora_wordmark.xml` in the overlay is the same drawing). Traced from the owner's picture. |
| `configs/mozconfigs/branding/elorafox*.mozconfig` | Name, app name and branding folder for release and nightly builds. |
| `patches/gecko-overlay/ironfox/branding/elorafox*/` | Gecko branding: names in about pages, favicons, about logo. |

## Identity

| | Release | Nightly |
| --- | --- | --- |
| Name | EloraFox | EloraFox Nightly |
| App ID | `app.elorafox.browser` | `app.elorafox.browser.nightly` |

The built-in updater reads `https://elorafox.app/updates.json` once a day and downloads new versions from the releases on
GitHub. After a release is published there, this writes the file and checks that the signed app on GitHub is the same:

```sh
python3 elorafox/release_feed.py ../website EloraFox-VERSION.apk   # then push the website
```

`scripts/updater_test_server.py` plays a release server, also a broken or hostile one. A nightly build can use it with
`IRONFOX_UPDATER_URL=http://ADDRESS:8000/updates.json`. That address belongs to the IronFox Core library, so changing it
needs `./scripts/build.sh arm64 rebuild-ironfox-core`.

## Regenerating the icons

```sh
python3 elorafox/branding/generate.py
```

Needs `inkscape`, ImageMagick with WebP support, and the Poppins font. By default
the font is read from the ArchiveTune checkout next to this one
(`../ArchiveTune/app/src/main/res/font/poppins.ttf`); use `--font` to point elsewhere.

## Updating to a new IronFox or Firefox

Every day, GitHub looks for new versions (`.github/workflows/new-versions.yml`) and opens an issue when there is one.

`elorafox/update.py` does the update in a separate copy, and never uploads it:

```sh
python3 elorafox/update.py check      # what is new
python3 elorafox/update.py prepare --work FOLDER --env FILE   # copy, new version, download, patches
python3 elorafox/update.py build --work FOLDER                # a few hours
python3 elorafox/update.py test --work FOLDER --phone SERIAL  # erases the EloraFox on that phone
```

`--env` is this computer's `env_override.sh`, if it needs one. A small Firefox
version (162.0.1 to 162.0.2) doesn't have to wait for IronFox; a big one does.
The result is the branch `update/<version>` in the copy: after testing, get it with
`git pull --no-rebase FOLDER update/<version>`.

When it stops:

1. Conflicts: fix them in the `ELORAFOX`-marked lines.
2. An `apply_theme.py` error: Firefox added or renamed a color. The message names
   it; add it to the palette.
3. An `elorafox/edits` error shows the Firefox code that changed; update that edit
   in the named file.
4. If IronFox added or resized branding images, rerun the icon generator (it sizes
   each image from IronFox's matching file).
5. A `check_connections.py` error: the app would connect to one of IronFox's servers,
   because captive portal detection, the connectivity service or Safe Browsing is on, or
   an address came back. The message says where. Turn it off or empty the address in
   `configs/phoenix/ironfox.cfg`. Every build checks this too.

More about testing: `docs/MAINTAINING.md`.

## Credits

- Design inspired by ArchiveTune, a music player for Android. EloraFox follows its look and
  feel (frosted glass, page slides, Poppins); the code is EloraFox's own.
- Built on [IronFox](https://ironfoxoss.org) and [Mozilla Firefox](https://www.firefox.com/).
- [Poppins](https://fonts.google.com/specimen/Poppins), under the SIL Open Font License.
- [uBlock Origin](https://github.com/gorhill/uBlock)'s list of filter lists (`elora_ublock_lists.json`), under the GPL 3.0.
- Site icons from [Simple Icons](https://simpleicons.org), CC0.

The app shows these under Settings > About. Anything EloraFox ships that Gradle doesn't
download, such as a font, needs an entry in `AboutLibrariesFragment.kt` (see `edits/pages.py`)
and its license in `fenix-overlay/app/src/main/res/raw/elora_license_*.txt`.

## Links

The app's links to EloraFox's pages are the `IRONFOX_*_URL` constants in
`patches/gecko-overlay/ironfox/ironfox.configure`, and `MOZ_SOURCE_REPO` in
`elorafox-common.mozconfig` (AGPL-3.0: users must be able to get the source).
Changing them needs a full build.
