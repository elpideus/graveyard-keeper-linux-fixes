#!/usr/bin/env python3
"""Graveyard Keeper (native Linux) controller fix.

Turns on the input library's (Rewired) own "Always use Unity input" setting in your
copy of the game. Changes one byte, keeps a backup, contains no game files.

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
# [always use Unity input], 7 per-platform input sources, then XInput / native mouse /
# enhanced devices all on.
BEFORE = struct.pack("<3i", 0, 1, 1)
AFTER = struct.pack("<10i", 0, 0, 0, 0, 0, 0, 0, 1, 1, 1)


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
    """Returns [(file, offset of the flag, current value)]."""
    hits = []
    for name in sorted(os.listdir(data_dir)):
        if not (name.startswith("level") or name.endswith(".assets")) or name.endswith(SUFFIX):
            continue
        with open(os.path.join(data_dir, name), "rb") as handle:
            blob = handle.read()
        for flag in (0, 1):
            pattern = BEFORE + struct.pack("<i", flag) + AFTER
            start = blob.find(pattern)
            while start >= 0:
                hits.append((os.path.join(data_dir, name), start + len(BEFORE), flag))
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
    path, offset, flag = hits[0]
    wanted = 0 if uninstall else 1
    if flag == wanted:
        print("Nothing to do: the fix is %s." % ("not installed" if uninstall else "already installed"))
        return
    if not uninstall:
        shutil.copy2(path, path + SUFFIX)
    with open(path, "r+b") as handle:
        handle.seek(offset)
        handle.write(struct.pack("<i", wanted))
    print("%s: %s" % ("Removed" if uninstall else "Installed", path))


if __name__ == "__main__":
    main()
