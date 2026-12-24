<div align="center">

<img src="images/icon.png" alt="EloraFox icon: a fox in a crescent moon" height="160">

# EloraFox

**Elegance&ensp;Simplicity&ensp;Privacy**

A private web browser for Android, based on Firefox and IronFox.

[Website](https://elorafox.app) · [Privacy policy](https://elorafox.app/privacy.html) · [Report a problem](https://github.com/elorafox/elorafox/issues)

</div>

> [!NOTE]
> EloraFox is still being tested and has no public release yet.

## What it is

- **A calm look.** Frosted glass menus, a lake homescreen you type right onto, and light, dark and pure black themes with your own accent color.
- **Private from the start.** uBlock Origin is built in. There is no telemetry, and there are no ads.
- **Protection you choose.** Balanced is made not to break websites. Strict and Maximum go further.
- **Basic or Advanced.** Basic shows what most people need. Advanced opens IronFox's fine controls.

EloraFox is for Android 8.0 or newer.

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

## Credits

EloraFox stands on the work of others:

- [IronFox](https://ironfoxoss.org), the hardened browser it is built on ([its README](../README.md))
- [Mozilla Firefox](https://www.firefox.com/)
- [uBlock Origin](https://github.com/gorhill/uBlock) and [Dark Reader](https://darkreader.org/)
- ArchiveTune, whose design inspired EloraFox's look
- [Poppins](https://fonts.google.com/specimen/Poppins) and [Simple Icons](https://simpleicons.org)

## License

The scripts are under the [GNU AGPL, version 3 or later](../COPYING.txt). Patches follow the license of the files they change. See [LICENSES.md](../LICENSES.md) for the details.

EloraFox is an independent project, not made or endorsed by Mozilla or IronFox. Firefox is a trademark of the Mozilla Foundation.
