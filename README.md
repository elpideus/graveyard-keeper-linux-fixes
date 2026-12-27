<p align="center">
  <img src=".github/media/banner.png" alt="Graveyard Keeper Linux Native Fixes: Controller & Ultrawide" width="100%">
</p>

<h3 align="center">Your controller works, your screen is filled. The Keeper can get back to digging.</h3>

<p align="center">
  Controller and ultrawide fixes for the <b>native Linux</b> version of Graveyard Keeper,<br>
  on desktop Linux and on Android through <a href="https://github.com/Droid-Deck/DroidDeck">DroidDeck</a>.
</p>

<p align="center">
  <a href="https://github.com/elpideus/graveyard-keeper-linux-fixes/releases/latest"><b>Download</b></a> ·
  <a href="https://www.nexusmods.com/graveyardkeeper/mods/238">NexusMods</a> ·
  <a href="#on-android-droiddeck">Android</a> ·
  <a href="#on-desktop-linux">Desktop Linux</a> ·
  <a href="#how-it-works">How it works</a>
</p>

<p align="center">
  <a href="LICENSE"><img alt="GPL-3.0-or-later" src="https://img.shields.io/badge/licence-GPL--3.0--or--later-blue?style=for-the-badge"></a>
  <a href="https://github.com/elpideus/graveyard-keeper-linux-fixes/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/elpideus/graveyard-keeper-linux-fixes?style=for-the-badge&label=release"></a>
</p>

---

## What it fixes

**Controller.** You grab your pad and the Keeper just stands there, or the buttons do the wrong
things. The fix switches the game to read controllers through SDL2.

**Ultrawide and phone screens.** The interface is stretched, the day dial looks like an egg and your
screen's resolution is nowhere in the options. The fix:

- adds your screen's own resolution, and smaller ones of the same shape, to the game's options;
- makes resolutions above 2560x1440 work;
- stretches the haze and wind effects to both edges, and makes the title screen art cover the screen.

Install both, or only the one you need.

## On Android (DroidDeck)

No root, no PC, no desktop mode, no launch options.

1. Close the game.
2. Install the APK from the [latest release](https://github.com/elpideus/graveyard-keeper-linux-fixes/releases/latest).
3. Open it, tap **Grant access**, pick **DroidDeck** in the side menu, then **Use this folder**.
4. Tap **Install both** (or just one).
5. For the ultrawide fix, start the game and pick your screen's resolution in its options.

The app tells you when a newer version is out.

## On desktop Linux

Grab the Linux zip, close the game, and run:

```bash
python3 gk_fixes.py install "/path/to/Graveyard Keeper"
```

`uninstall` puts everything back. Add `controller` or `ultrawide` after `install` or `uninstall`
to handle just one.

## Coming from an older version

Run install again. On Android, **GK Linux Fixes** updates the old **GK Controller Fix** app in place.
If you have the separate **GK Ultrawide Fix** or **GK Fixes** app, you can remove it.

## How it works

- **Controller:** the input library (Rewired) is switched to **SDL2**, an option it already ships
  with, by changing a few bytes in `Graveyard Keeper_Data/level2`.
- **Ultrawide:** a small difference file is applied to your own `Assembly-CSharp.dll`, and one tiny
  library, `GkWide.dll`, is added. The original DLL is kept as `Assembly-CSharp.dll.ultrawide-backup`.
  It works on exactly one build of the game and changes nothing on any other.

No mod loader, and no game files are shipped. A game update or "Verify integrity of game files"
undoes both fixes, so install again.

## Good to know

- Only for the native Linux version.
- Tested on a desktop Linux PC (3440x1440, Xbox Wireless Controller over Bluetooth, Steam Input off) and
  on an Android phone with DroidDeck (Razer Kishi V3 Pro). Not tested on Steam Deck or non-Steam copies.
- The access you grant on Android lets the app read and change most of DroidDeck's files. It only
  touches the game's data folder. It goes online only to ask GitHub whether there's a new release.

## Building

```bash
VERSION=2.0.0 sh android/build.sh
```

Needs a JDK and the Android SDK (platform 36, build-tools 36.0.0). Pushing a `v*` tag builds, signs and
publishes a release. `scripts/setup-signing.sh` sets up the signing key once. After a game update,
`tools/build_patch.sh` rebuilds `patch/`.

## Licence

[GPL-3.0-or-later](LICENSE).

This is an unofficial fan project, not affiliated with Lazy Bear Games, tinyBuild or DroidDeck.
Graveyard Keeper and its artwork belong to their owners and are not covered by the licence.
