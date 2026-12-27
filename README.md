<p align="center">
  <img src=".github/media/banner.png" alt="Graveyard Keeper Controller Fix" width="100%">
</p>

<h3 align="center">Your controller works again. The Keeper can get back to digging.</h3>

<p align="center">
  A tiny fix for controllers that do nothing in the <b>native Linux</b> version of Graveyard Keeper,<br>
  on desktop Linux and on Android through <a href="https://github.com/Droid-Deck/DroidDeck">DroidDeck</a>.
</p>

<p align="center">
  <a href="https://github.com/elpideus/graveyard-keeper-controller-fix/releases/latest"><b>Download</b></a> ·
  <a href="#on-android-droiddeck">Android</a> ·
  <a href="#on-desktop-linux">Desktop Linux</a> ·
  <a href="#how-it-works">How it works</a> ·
  <a href="https://github.com/elpideus/graveyard-keeper-ultrawide-fix">Ultrawide Fix</a>
</p>

<p align="center">
  <a href="LICENSE"><img alt="GPL-3.0-or-later" src="https://img.shields.io/badge/licence-GPL--3.0--or--later-blue?style=for-the-badge"></a>
  <a href="https://github.com/elpideus/graveyard-keeper-controller-fix/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/elpideus/graveyard-keeper-controller-fix?style=for-the-badge"></a>
</p>

---

## The problem

You start the game, grab your controller, and the Keeper just stands there. Steam sees the pad,
the game engine sees the pad, but the game's input library never picks it up.

## On Android (DroidDeck)

No root, no PC, no desktop mode, no launch options.

1. Close the game.
2. Install the APK from the [latest release](https://github.com/elpideus/graveyard-keeper-controller-fix/releases/latest).
3. Open it, tap **Grant access**, pick **DroidDeck** in the side menu, then **Use this folder**.
4. Tap **Install** and go play.

The app tells you when a newer version is out.

## On desktop Linux

Grab the Linux zip, close the game, and run:

```bash
python3 controller_fix.py install "/path/to/Graveyard Keeper"
```

`uninstall` instead of `install` puts everything back.

## Stretched interface on a wide screen too?

That's the sister project: **[Graveyard Keeper Ultrawide Fix](https://github.com/elpideus/graveyard-keeper-ultrawide-fix)**. The two work together, and on
Android the **GKFixes** app from [its releases](https://github.com/elpideus/graveyard-keeper-ultrawide-fix/releases/latest) installs both, so you don't need two apps.

## How it works

Graveyard Keeper reads controllers with a library called Rewired, which can get them from several
places. On Linux the game uses Rewired's "Native" source. This switches it to **SDL2**, an option
Rewired already ships with, by changing a few bytes in `Graveyard Keeper_Data/level2`. No mod loader,
and no game files are shipped.

A game update or "Verify integrity of game files" puts the old setting back, so just install again.
If the setting can't be found exactly once, nothing is changed.

## Upgrading from 1.0.0

1.0.0 switched the game to Unity's input instead, which gave some pads the wrong buttons (for example
an Xbox Wireless Controller over Bluetooth). Install the new version over it: run **Install** again.
On Android, install the new APK first.

## Good to know

- Only for the native Linux version. Windows and Proton don't have this problem.
- Tested with Steam Input off on a desktop Linux PC (Xbox Wireless Controller over Bluetooth)
  and on an Android phone with DroidDeck (Razer Kishi V3 Pro).
  Not tested on Steam Deck or non-Steam copies.
- The access you grant on Android lets the app read and change most of DroidDeck's files.
  It only edits those bytes. It goes online only to ask GitHub whether there's a new release.

## Building

```bash
VERSION=1.1.0 sh android/build.sh
```

Needs a JDK and the Android SDK (platform 36, build-tools 36.0.0). Pushing a `v*` tag builds, signs and
publishes a release. `scripts/setup-signing.sh` sets up the signing key once.

## Licence

[GPL-3.0-or-later](LICENSE).

This is an unofficial fan project, not affiliated with Lazy Bear Games, tinyBuild or DroidDeck.
Graveyard Keeper and its artwork belong to their owners and are not covered by the licence.
