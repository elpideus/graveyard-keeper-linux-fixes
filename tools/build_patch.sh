#!/bin/sh
# Rebuilds patch/ from an unmodified copy of the game. Needs the dotnet runtime, a C# compiler
# (CSC=/path/to/csc.dll) and Mono.Cecil.dll (CECIL=/path), e.g. from BepInEx's core folder.
#   tools/build_patch.sh "/path/to/Graveyard Keeper_Data/Managed"
set -e
M="$1"; H=$(dirname "$(readlink -f "$0")"); O="$H/out"; mkdir -p "$O"
NET=$(dirname "$(find "$(dirname "$(readlink -f "$(command -v dotnet)")")/shared" -name System.Private.CoreLib.dll | head -1)")
V=$(basename "$NET")
printf '{"runtimeOptions":{"tfm":"net%s","framework":{"name":"Microsoft.NETCore.App","version":"%s"}}}' "${V%.*}" "$V" > "$O/patch.runtimeconfig.json"
: > "$O/game.rsp"; for f in "$M"/UnityEngine*.dll "$M/mscorlib.dll" "$M/netstandard.dll"; do echo "-r:\"$f\"" >> "$O/game.rsp"; done
dotnet "$CSC" -nologo -nostdlib -noconfig -deterministic -target:library -out:"$H/../patch/GkWide.dll" @"$O/game.rsp" "$H/GkWide.cs"
: > "$O/net.rsp"; for f in "$NET"/System*.dll "$NET/netstandard.dll" "$NET/mscorlib.dll"; do echo "-r:\"$f\"" >> "$O/net.rsp"; done
cp "$CECIL" "$O/"; cp "$H/../patch/GkWide.dll" "$O/"
dotnet "$CSC" -nologo -nostdlib -noconfig -out:"$O/patch.dll" @"$O/net.rsp" -r:"$O/Mono.Cecil.dll" "$H/patch.cs"
dotnet "$O/patch.dll" "$M/Assembly-CSharp.dll" "$O/Assembly-CSharp.dll" "$M"
python3 "$H/makepatch.py" "$M/Assembly-CSharp.dll" "$O/Assembly-CSharp.dll" "$H/../patch/Assembly-CSharp.gkw"
