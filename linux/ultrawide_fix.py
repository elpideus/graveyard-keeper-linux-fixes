#!/usr/bin/env python3
"""Graveyard Keeper (native Linux) ultrawide fix.

Patches your own copy of Assembly-CSharp.dll, keeps a backup, contains no game files.

    python3 ultrawide_fix.py install [game folder]
    python3 ultrawide_fix.py uninstall [game folder]
"""
import hashlib
import os
import re
import shutil
import struct
import sys
import zlib

MANAGED = os.path.join("Graveyard Keeper_Data", "Managed")
DLL, BACKUP, HELPER, PATCH = "Assembly-CSharp.dll", "Assembly-CSharp.dll.ultrawide-backup", "GkWide.dll", "Assembly-CSharp.gkw"
HERE = os.path.dirname(os.path.abspath(__file__))


def payload(name):
    for folder in (HERE, os.path.join(HERE, "..", "patch")):
        if os.path.isfile(os.path.join(folder, name)):
            return os.path.join(folder, name)
    sys.exit("Missing %s next to this script." % name)


def read(path):
    with open(path, "rb") as handle:
        return handle.read()


def write(path, data):
    with open(path + ".tmp", "wb") as handle:
        handle.write(data)
    if os.path.exists(path):
        shutil.copymode(path, path + ".tmp")
    os.replace(path + ".tmp", path)


def apply(patch, old):
    """patch: 'GKW1', sha256 old, sha256 new, new size, zlib(count, (shift, length)*count, differences)."""
    size = struct.unpack_from("<i", patch, 68)[0]
    body = zlib.decompress(patch[72:])
    count = struct.unpack_from("<i", body)[0]
    new = bytearray(body[4 + count * 8:])
    if len(new) != size:
        sys.exit("Damaged patch file.")
    at = 0
    for i in range(count):
        shift, length = struct.unpack_from("<ii", body, 4 + i * 8)
        for t in range(max(at, -shift), min(at + length, len(old) - shift)):
            new[t] = (new[t] + old[t + shift]) & 255
        at += length
    if hashlib.sha256(new).digest() != patch[36:68]:
        sys.exit("Patching produced the wrong result; nothing was changed.")
    return bytes(new)


def candidates(given):
    if given:
        yield given
        return
    home = os.path.expanduser("~")
    yield os.getcwd()
    yield HERE
    yield os.path.dirname(HERE)
    for lib in (".local/share/Steam", ".steam/steam",
                ".var/app/com.valvesoftware.Steam/.local/share/Steam"):
        yield os.path.join(home, lib, "steamapps/common/Graveyard Keeper")
    yield os.path.join(home, "GOG Games/Graveyard Keeper/game")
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
        if os.path.isfile(os.path.join(folder, MANAGED, DLL)):
            if not os.path.isfile(os.path.join(folder, "UnityPlayer.so")):
                sys.exit("This is not the native Linux version of the game: " + folder)
            return folder
    sys.exit("Game folder not found. Run: python3 ultrawide_fix.py install \"/path/to/Graveyard Keeper\"")


def main():
    args = sys.argv[1:]
    if not args or args[0] not in ("install", "uninstall"):
        sys.exit("Usage: python3 ultrawide_fix.py install|uninstall [game folder]")
    managed = os.path.join(find_game(args[1] if len(args) > 1 else None), MANAGED)
    dll, backup, helper = (os.path.join(managed, n) for n in (DLL, BACKUP, HELPER))
    patch = read(payload(PATCH))
    original, patched = patch[4:36], patch[36:68]
    current = hashlib.sha256(read(dll)).digest()
    if args[0] == "install":
        if current == patched:
            print("Nothing to do: the fix is already installed.")
            return
        if current != original:
            sys.exit("This version of the game is not supported (or another mod changed it). Nothing was changed.")
        data = apply(patch, read(dll))
        write(backup, read(dll))
        shutil.copy(payload(HELPER), helper)
        write(dll, data)
        print("Installed. Now pick your screen's resolution in the game's options.")
    else:
        if current != original:
            if current != patched or not os.path.isfile(backup) or hashlib.sha256(read(backup)).digest() != original:
                sys.exit("Cannot restore safely. Use your launcher's \"Verify integrity of game files\".")
            write(dll, read(backup))
        if os.path.exists(helper):
            os.remove(helper)
        print("Removed. The game is as it was.")


if __name__ == "__main__":
    main()
