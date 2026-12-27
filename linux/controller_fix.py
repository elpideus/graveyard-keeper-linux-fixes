#!/usr/bin/env python3
"""Graveyard Keeper (native Linux) controller fix.

Switches the game's input library (Rewired) to read controllers through SDL2, one of
its own settings. Changes a few bytes, keeps a backup, contains no game files.

    python3 controller_fix.py install [game folder]
    python3 controller_fix.py uninstall [game folder]
"""
import os
import re
import shutil
import struct
import sys

DATA = "Graveyard Keeper_Data"
SUFFIX = ".padfix-backup"
# Rewired InputManager as serialized: empty name, "don't destroy on load", update loop,
# [always use Unity input, Windows source, macOS source, Linux source], 4 more sources,
# then XInput / native mouse / enhanced devices all on.
BEFORE = struct.pack("<3i", 0, 1, 1)
AFTER = struct.pack("<7i", 0, 0, 0, 0, 1, 1, 1)
ORIGINAL = (0, 0, 0, 0)   # Linux source "Native"
OLD_FIX = (1, 0, 0, 0)    # version 1.0.0: Unity input
FIXED = (0, 0, 0, 10)     # Linux source "SDL2"


def candidates(given):
    if given:
        yield given
        return
    home = os.path.expanduser("~")
    here = os.path.dirname(os.path.abspath(__file__))
    yield os.getcwd()
    yield here
    yield os.path.dirname(here)
    for lib in (".local/share/Steam", ".steam/steam",
                ".var/app/com.valvesoftware.Steam/.local/share/Steam"):
        yield os.path.join(home, lib, "steamapps/common/Graveyard Keeper")
    yield os.path.join(home, "GOG Games/Graveyard Keeper/game")
    # extra Steam libraries (SD card, second drive)
    for lib in (".local/share/Steam", ".steam/steam"):
        try:
            with open(os.path.join(home, lib, "steamapps/libraryfolders.vdf"), encoding="utf-8") as handle:
                paths = re.findall(r'"path"\s+"([^"]+)"', handle.read())
        except OSError:
            continue
        for path in paths:
            yield os.path.join(path, "steamapps/common/Graveyard Keeper")


def find_game(given):
    for folder in candidates(given):
        if os.path.isdir(os.path.join(folder, DATA)):
            if not os.path.isfile(os.path.join(folder, "UnityPlayer.so")):
                sys.exit("This is not the native Linux version of the game: " + folder)
            return folder
    sys.exit("Game folder not found. Run: python3 controller_fix.py install \"/path/to/Graveyard Keeper\"")


def find_setting(data_dir):
    """Returns [(file, offset of the settings, current values)]."""
    hits = []
    for name in sorted(os.listdir(data_dir)):
        if not (name.startswith("level") or name.endswith(".assets")) or name.endswith(SUFFIX):
            continue
        with open(os.path.join(data_dir, name), "rb") as handle:
            blob = handle.read()
        for state in (ORIGINAL, OLD_FIX, FIXED):
            pattern = BEFORE + struct.pack("<4i", *state) + AFTER
            start = blob.find(pattern)
            while start >= 0:
                hits.append((os.path.join(data_dir, name), start + len(BEFORE), state))
                start = blob.find(pattern, start + 1)
    return hits


def main():
    args = sys.argv[1:]
    if not args or args[0] not in ("install", "uninstall"):
        sys.exit("Usage: python3 controller_fix.py install|uninstall [game folder]")
    uninstall = args[0] == "uninstall"
    game = find_game(args[1] if len(args) > 1 else None)
    hits = find_setting(os.path.join(game, DATA))
    if len(hits) != 1:
        sys.exit("Expected the setting once, found it %d times. The game may have been "
                 "updated; nothing was changed." % len(hits))
    path, offset, state = hits[0]
    wanted = ORIGINAL if uninstall else FIXED
    if state == wanted:
        print("Nothing to do: the fix is %s." % ("not installed" if uninstall else "already installed"))
        return
    if state == ORIGINAL:
        shutil.copy2(path, path + SUFFIX)
    with open(path, "r+b") as handle:
        handle.seek(offset)
        handle.write(struct.pack("<4i", *wanted))
    print("%s: %s" % ("Removed" if uninstall else "Installed", path))


if __name__ == "__main__":
    main()
