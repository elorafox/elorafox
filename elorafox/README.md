# EloraFox

EloraFox is built on top of IronFox. This branch (`elorafox`) is IronFox plus:

1. EloraFox's own files, kept in new folders so they never conflict with IronFox.
2. A small number of edits to IronFox's own files, each marked with `ELORAFOX`.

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
| `elorafox/edits/` | Small edits to the Firefox app code, applied by `apply.py`: `toolbar.py` (buttons and their switches), `homepage.py` (homepage as a tab, custom homepage for Home and new tabs, Settings > Homepage), `settings.py` (main settings screen and its sections), `protection.py` (no protection questions during setup, uBlock Origin preinstalled), `menu.py` (three-dots menu as a panel on the toolbar's side), `modes.py` (Basic and Advanced mode, Appearance and Privacy & Security pages). |
| `elorafox/translate/` | How to translate EloraFox, and the script that adds a language and looks for mistakes. |
| `elorafox/prebuild.sh` | EloraFox prebuild steps (renames IronFox to EloraFox in app text, applies the theme and edits). Called from the `ELORAFOX` hooks in `scripts/prebuild-if.sh`. |
| `elorafox/quick-build.sh` | A quick build to try changes (about 5 minutes), run inside of a source folder that was already built once. Not for releases: it doesn't shrink the app and skips lint. |
| `elorafox/branding/wordmark.svg` | The name as lettering, for the homepage and the welcome page (`elora_wordmark.xml` in the overlay is the same drawing). Traced from the owner's picture. |
| `configs/mozconfigs/branding/elorafox*.mozconfig` | Name, app name and branding folder for release and nightly builds. |
| `patches/gecko-overlay/ironfox/branding/elorafox*/` | Gecko branding: names in about pages, favicons, about logo. |

## Identity

| | Release | Nightly |
| --- | --- | --- |
| Name | EloraFox | EloraFox Nightly |
| App ID | `app.elorafox.browser` | `app.elorafox.browser.nightly` |

The built-in updater is off (`core.mozconfig`) until EloraFox has its own release
server; otherwise installs would be offered IronFox updates.

## Regenerating the icons

```sh
python3 elorafox/branding/generate.py
```

Needs `inkscape`, ImageMagick with WebP support, and the Poppins font. By default
the font is read from the ArchiveTune checkout next to this one
(`../ArchiveTune/app/src/main/res/font/poppins.ttf`); use `--font` to point elsewhere.

## Updating to a new IronFox release

1. `git fetch origin --tags`
2. `git merge <new IronFox tag>` on this branch.
3. Fix any conflicts in the `ELORAFOX`-marked lines.
4. If IronFox added or resized branding images, rerun the icon generator (it sizes
   each image from IronFox's matching file).
5. If prebuild stops with an `apply_theme.py` error, Firefox added or renamed a
   color: the message names it; add it to the palette. An `elorafox/edits` error
   shows the Firefox code that changed; update that edit in the named file.
6. Build and test as described in `docs/MAINTAINING.md`.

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

## Still to do

- `IRONFOX_*_URL` constants in `patches/gecko-overlay/ironfox/ironfox.configure`
  (bug tracker, FAQ, releases) still point at IronFox's sites.
- `MOZ_SOURCE_REPO` in `elorafox-common.mozconfig` needs the public EloraFox
  repository (AGPL-3.0: users must be able to get the source).
