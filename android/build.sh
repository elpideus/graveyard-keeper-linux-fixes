#!/bin/sh
# Builds build/GKLinuxFixes.apk, signed with the local debug key.
# VERSION=1.2.3 sets the version. CI replaces the signature with the release key.
set -e
cd "$(dirname "$0")"
VERSION="${VERSION:-0.0.0}"
CODE=$(echo "$VERSION" | awk -F. '{print $1*10000+$2*100+$3}')
[ "$CODE" -gt 0 ] || CODE=1
SDK="${ANDROID_HOME:-$HOME/Android/Sdk}"; T="$SDK/build-tools/36.0.0"; J="$SDK/platforms/android-36/android.jar"
rm -rf build; mkdir -p build/classes
javac -nowarn --release 11 -classpath "$J" -d build/classes src/com/elpideus/gkcontrollerfix/*.java
"$T/d8" --lib "$J" --min-api 26 --output build $(find build/classes -name '*.class')
RES=""
if [ -d res ]; then "$T/aapt2" compile --dir res -o build/res.zip; RES=build/res.zip; fi
"$T/aapt2" link -I "$J" --manifest AndroidManifest.xml --replace-version -A ../patch \
    --version-code "$CODE" --version-name "$VERSION" -o build/unsigned.apk $RES
(cd build && zip -q unsigned.apk classes.dex)
"$T/zipalign" -f 4 build/unsigned.apk build/aligned.apk
KEY="$HOME/.android/debug.keystore"
mkdir -p "$HOME/.android"
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storepass android -keypass android \
    -alias androiddebugkey -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Android Debug"
"$T/apksigner" sign --ks "$KEY" --ks-pass pass:android --out build/GKLinuxFixes.apk build/aligned.apk
"$T/apksigner" verify build/GKLinuxFixes.apk
