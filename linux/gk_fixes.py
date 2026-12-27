#!/usr/bin/env python3
"""Graveyard Keeper (native Linux): controller and ultrawide fixes.

    python3 gk_fixes.py install [controller|ultrawide] [game folder]
    python3 gk_fixes.py uninstall [controller|ultrawide] [game folder]

Without "controller" or "ultrawide", both are done.
"""
import sys

import controller_fix
import ultrawide_fix

FIXES = {"controller": controller_fix, "ultrawide": ultrawide_fix}


def main():
    args = sys.argv[1:]
    if not args or args[0] not in ("install", "uninstall"):
        sys.exit("Usage: python3 gk_fixes.py install|uninstall [controller|ultrawide] [game folder]")
    action, rest = args[0], args[1:]
    names = [rest.pop(0)] if rest and rest[0] in FIXES else list(FIXES)
    failed = False
    for name in names:
        print("%s fix: " % name.capitalize(), end="", flush=True)
        sys.argv = [name, action] + rest
        try:
            FIXES[name].main()
        except SystemExit as error:
            failed = True
            print(error)
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
