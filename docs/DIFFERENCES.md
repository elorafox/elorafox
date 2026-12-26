# How EloraFox differs from Firefox and IronFox

EloraFox is built in three layers. Each one keeps what is below it and adds its own changes:

1. **Firefox for Android**, made by Mozilla: the browser and its engine.
2. **IronFox**: removes Mozilla's telemetry and ads from Firefox and adds strong privacy and security settings.
3. **EloraFox**: a new look, simpler settings, and defaults chosen so that websites keep working.

In one sentence: **Firefox is made for everyone, IronFox puts privacy and security first, and EloraFox brings much of
IronFox's protection to everyday browsing, with more left on by default for convenience.**

This page describes EloraFox as of December 2026, on Firefox 162. "By default" means before you change any setting. All
three browsers let you change many of these.

## At a glance

| | Firefox | IronFox | EloraFox |
| --- | --- | --- | --- |
| Usage data sent to the maker | On, can be turned off | Removed | Removed |
| Sponsored shortcuts and stories | Yes, can be turned off | Removed | Removed |
| Ad blocking | Add-on you can install | uBlock Origin, with many extra filter lists | uBlock Origin, with its own standard lists and a phishing list |
| Tracking protection | Standard | Strict | Strict |
| Secure connections only (HTTPS-Only) | Off | On | On |
| Secure DNS | Your choice | On (Quad9) | On (Quad9) |
| Fast JavaScript (JIT) | On | Off | On at Balanced, off at Strict and Maximum |
| 3D graphics (WebGL) | On | Off | On, off at Maximum |
| Browsing history | Kept | Not kept | Kept |
| History, cache and tabs when you quit | Kept | Deleted | Kept, one setting deletes them |
| Saving passwords, addresses and cards | On | Off | On, one switch turns all of it off |
| Protected video (Widevine) | On | Off | On, asks for each site |
| Installing add-ons | Allowed | Blocked until you allow it | Allowed, can be blocked |
| Language that websites see | Yours | English | Yours, English at Maximum |
| Google Safe Browsing | On | On | Off, uBlock Origin's phishing list instead |
| Settings | One long list | Firefox's list plus IronFox's own | Short Basic list, Advanced for the rest |

## Compared with Firefox

Nearly all of the privacy work in this part is IronFox's. EloraFox keeps it:

- **No telemetry, crash reports, experiments or surveys.** The code for most of it is taken out, not just switched off.
- **No Google Play libraries, and no advertising or tracking libraries** such as Adjust.
- **No sponsored shortcuts, stories, Firefox Suggest or promotions.**
- **Stricter settings from the start:** Strict tracking protection, HTTPS-Only, secure DNS, and fingerprinting
  protection.
- **Sites ask for less.** Location, notifications and autoplay are blocked until you allow them.
- **DuckDuckGo is the search engine,** and nothing is sent to it while you are still typing.

EloraFox adds its own design and settings on top, described below.

## Compared with IronFox

### What is new

**The look**

- A homescreen in front of a lake, at dusk in the light theme and at night in the dark one.
- Frosted glass for the menu, the toolbar, the open tabs and the settings, with a simpler version for phones that can't
  blur.
- Seven accent colors or any color of your own, and a pure black theme for OLED screens.
- One font (Poppins), rounder shapes, and pages that slide in.

**Easier to use**

- **Basic and Advanced.** Basic shows what most people need. Advanced has IronFox's own settings, sorted by topic.
- **Three protection levels** in place of many separate switches: Balanced, Strict and Maximum.
- **Home, Back, Forward and Reload** in the toolbar on phones. Each can be hidden.
- **Search from the middle of the homescreen,** without jumping to the toolbar.
- **Your own start page** for the Home button and new tabs.
- **An optional bar with your open tabs,** next to the address bar.
- **A switch for dark websites,** which uses the add-on Dark Reader.
- **A shorter setup.** uBlock Origin installs by itself, and protections are already set.

**Handy features in one place**

Protected video, passwords, addresses and payment cards are on from the start. Each has its own switch that says what it
does and why you might turn it off, and one switch turns them all off.

### What EloraFox gives up for it

IronFox protects you more by default. These are the trade-offs EloraFox makes:

| EloraFox's default | What you gain | What it costs |
| --- | --- | --- |
| Fast JavaScript is on | Faster websites | JIT has often been a target for attacks on browsers |
| WebGL is on | Maps, games and 3D pages work | Sites can learn more about your phone's graphics chip |
| History and tabs are kept | You can find pages again | They stay on your phone for anyone who can open it |
| Passwords, addresses and cards can be saved | Less typing | They are kept on your phone, encrypted |
| Protected video is on | Streaming sites can work | It uses Widevine, Google's closed software, which could help a site recognize your phone |
| Add-ons can be installed | Your choice of extras | A bad add-on can read what you do |
| Websites see your language and theme | Pages in your language, in light or dark | Two more details that can help tell you apart |
| Fewer ad-block lists | Works on phones with little memory | Some ads and trackers may get through |
| Safe Browsing is off | No Google list or key needed | Only uBlock Origin's lists warn about dangerous sites |
| A spare process is kept ready | Links in new tabs work on slow phones | A bit more memory |
| Tabs of the same website share a process | Android closes fewer tabs in the background | Those tabs are less separate from each other. Different websites are still kept apart, as in IronFox |
| No emoji font in the app | A smaller app that needs less memory | On older phones, the newest emoji can show as boxes in tab titles. Websites are not affected |

If you want the most protection and don't mind websites breaking now and then, IronFox is a very good choice.

### The protection levels

| | IronFox | Balanced (default) | Strict | Maximum |
| --- | --- | --- | --- | --- |
| Fast JavaScript (JIT) | Off | On | Off, except for extensions | Off, except for extensions |
| WebGL | Off | On | On | Off |
| WebAssembly | On | On | On | Off |
| Pages requested in English | Yes | No | No | Yes |
| Sites see the UTC time zone | No | No | No | Yes |
| Other sites learn which page you came from | Yes | Yes | No | No |

Ad blocking, tracking protection and fingerprinting protection are the same at every level.

**Maximum doesn't change everything.** To come close to IronFox's defaults, also:

1. Turn off **All handy features** and turn on **Forget everything on close**. EloraFox offers both when you pick
   Maximum, and they are always under Privacy & Security.
2. In Advanced, block add-on installs under **Browser security**, and turn off history under **Data & services**.
3. In Advanced, turn on more lists under **Ad-block filters**.

### What is missing

- **Google Safe Browsing.** Its switch is hidden, because EloraFox has no key for Google's service.
- **IronFox's updates.** EloraFox uses IronFox's updater, but looks for its own new versions: once a day instead of every
  hour, on elorafox.app. IronFox downloads updates by itself, EloraFox asks first. The switch is in Settings, Updates.
  Versions up to 162.0.2.1 have no updater, so the one after it has to be installed by hand.

### Fixes

EloraFox also fixes a few problems it found in Firefox and IronFox:

- Links in new tabs could do nothing on slow phones.
- The address bar could show `about:blank` in place of the real address.
- A newly saved address was written to the phone's log, where it doesn't belong.
- Turning password, address or card saving on or off could reach the browser engine too late.

## What stays the same

- The engine is Mozilla's, with IronFox's changes. Websites see a Firefox browser.
- Firefox add-ons work, and so does a Mozilla account, if you choose to sign in.
- Security fixes come from Mozilla. Small Firefox updates can be taken directly. Big ones wait until IronFox has adapted
  its changes, so they can arrive a little later than in Firefox.

## Where to find the changes

- [elorafox/README.md](../elorafox/README.md) lists EloraFox's files and what each one does.
- `git grep -n ELORAFOX -- ':!elorafox'` shows every edit to IronFox's own files.
- `git log v162.0.1..elorafox` shows EloraFox's changes one by one.
- [IronFox's features](https://ironfoxoss.org/docs/features/) and
  [limitations](https://ironfoxoss.org/docs/limitations/) describe the layer below.

EloraFox is an independent project, not made or endorsed by Mozilla or IronFox. Please
[report problems](https://github.com/elorafox/elorafox/issues) to EloraFox, not to them.
