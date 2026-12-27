<div align="center">

<img src="images/icon.png" alt="EloraFox icon: a fox in a crescent moon" height="160">

# EloraFox

**Elegance&ensp;Simplicity&ensp;Privacy**

The browser that's easy to use, serious about privacy, and beautiful to look at.

[Download](https://github.com/elorafox/elorafox/releases/latest) · [Website](https://elorafox.app) · [Privacy policy](https://elorafox.app/privacy.html) · [Report a problem](https://github.com/elorafox/elorafox/issues)

</div>

<div align="center">

<img src="images/home.webp" alt="The homescreen in the light theme: a lake at dusk" width="200"> <img src="images/dark.webp" alt="The homescreen in the dark theme: the same lake at night" width="200"> <img src="images/settings.webp" alt="Settings, with the choice between Basic and Advanced" width="200"> <img src="images/appearance.webp" alt="Appearance, with themes and accent colors" width="200">

</div>

## The best of both worlds

Private browsers often ask you to put up with a plain look and long pages of settings. EloraFox doesn't. It has the engine of Firefox and the protection of IronFox, in an interface that is simpler, calmer and lovelier to use.

**If you just want to browse,** it's for you. Open it, type, and go. Ads and trackers are blocked from the first page, and there is nothing to set up. Basic mode shows only what most people need.

**If you care deeply about privacy,** it's for you too. Switch to Advanced for IronFox's fine controls. Choose how strict your protection is, from Balanced to Maximum.

**Either way, it's beautiful.** Nobody has to trade good design for privacy.

## Easy to use

- **Less clutter than Firefox.** Short menus, clear names, and settings sorted into a few simple pages.
- **Search right on the homescreen.** Tap the box and type. The view softens, and only your words are left.
- **Ready from the start.** Ads are blocked and the settings make sense, so you can simply browse.

## Make it yours

It's lovely as it is, and almost everything you see can change.

- **A lake that follows the sun.** Dusk in the light theme, night in the dark one, and pure black for OLED screens.
- **Frosted glass.** Menus blur what is behind them and take on its color. One switch turns that off.
- **Your color, everywhere.** Pick an accent color, or mix your own, and the whole browser wears it, down to the fox.
- **Toolbar.** At the top, or at the bottom near your thumb, with only the buttons you want.
- **Homescreen.** Another background, your own shortcuts, or a page of your choice instead.
- **Tabs.** Add a row of open tabs, like on a computer.
- **Websites.** Darken bright pages, and make the text as big as you like.
- **Extensions.** Install Firefox extensions to add what you miss.
- **Basic or Advanced.** Basic keeps the settings short. Advanced opens up all the rest.

## Private from the start

- **uBlock Origin comes with it** and stops ads, trackers and known phishing sites.
- **No telemetry, no ads, no sponsored links.**
- **Three levels of protection.** Balanced is made not to break websites. Strict and Maximum go further.
- **Handy, on your terms.** Saved passwords, form filling and protected video (for sites like Netflix) work from the start. One switch turns them all off, and each says what it does and why you might not want it.

EloraFox is free and open source, for Android 8.0 or newer.

**[How it differs from Firefox and IronFox](../docs/DIFFERENCES.md)**, with what each choice gives you and what it costs.

## Getting the real EloraFox

Download EloraFox only from:

- [elorafox.app](https://elorafox.app)
- [the releases on this page](https://github.com/elorafox/elorafox/releases)

When it reaches an app store, such as F-Droid or Google Play, it will be added here and on elorafox.app.

Other sites with a similar name or look are not ours. A copy from there may have been changed, and a browser sees everything you do online, so please don't install it. If you find one, [tell us](https://github.com/elorafox/elorafox/issues).

<details>
<summary>How to check a download</summary>

Every release is signed with the same key. Android refuses an update that isn't. To check a file before you install it for the first time, run `apksigner verify --print-certs FILE.apk`, or use an app that shows certificates. The SHA-256 fingerprint has to be:

```
8C:E5:D8:82:14:6D:DB:24:F5:7E:7E:62:F5:42:43:75:5C:7E:BE:C0:F5:BE:B2:17:33:84:CF:04:3C:85:FA:2B
```

</details>

## Building it

EloraFox uses IronFox's build scripts, on Linux. The first build downloads a lot and takes a few hours.

```sh
git clone https://github.com/elorafox/elorafox.git
cd elorafox
./scripts/get_sources.sh
./scripts/prebuild.sh
./scripts/build.sh arm64
```

[CONTRIBUTING.md](../CONTRIBUTING.md) lists what needs to be installed first. It is IronFox's guide, so use this repository's address and [issue tracker](https://github.com/elorafox/elorafox/issues) in place of theirs.

[elorafox/README.md](../elorafox/README.md) explains what EloraFox changes and where to find it. To help translate, see [elorafox/translate](../elorafox/translate).

## Reporting problems

Please [report problems here](https://github.com/elorafox/elorafox/issues), not to IronFox or Mozilla, even if the problem seems to come from them.

## How it's made

EloraFox is a one-person project. I design it and test it on real phones, and I write the code with help from Claude.

## Credits

EloraFox stands on the work of others:

- [IronFox](https://ironfoxoss.org), the hardened browser it is built on ([its README](../README.md))
- [Mozilla Firefox](https://www.firefox.com/)
- [uBlock Origin](https://github.com/gorhill/uBlock) and [Dark Reader](https://darkreader.org/)
- ArchiveTune, whose design inspired EloraFox's look
- [Poppins](https://fonts.google.com/specimen/Poppins) and [Simple Icons](https://simpleicons.org)

## License

The scripts are under the [GNU AGPL, version 3 or later](../COPYING.txt). Patches follow the license of the files they change. See [LICENSES.md](../LICENSES.md) for the details.

You may change and share the code under those licenses. Please give your version its own name, icon and app ID, so that nobody mistakes it for EloraFox.

EloraFox is an independent project, not made or endorsed by Mozilla or IronFox. Firefox is a trademark of the Mozilla Foundation.
