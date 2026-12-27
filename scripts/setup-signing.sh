#!/bin/sh
# Run once. Creates the release signing key and stores it in the "release" environment of the
# GitHub repository. You type the password; it is not saved anywhere by this script.
# Keep ~/.local/share/gk-controller-fix-signing/release.jks and its password: without them,
# users cannot update the app over the old one.
set -e
REPO=elpideus/graveyard-keeper-controller-fix
DIR="$HOME/.local/share/gk-controller-fix-signing"; KEY="$DIR/release.jks"
mkdir -p "$DIR"; chmod 700 "$DIR"
printf 'Signing password (at least 6 characters): '; stty -echo; read -r PASS; stty echo; echo
export PASS
[ -f "$KEY" ] || keytool -genkeypair -keystore "$KEY" -storetype PKCS12 -storepass:env PASS \
    -alias gkfix -keyalg RSA -keysize 3072 -validity 10000 -dname "CN=GK Controller Fix"
keytool -list -keystore "$KEY" -storepass:env PASS -alias gkfix >/dev/null
base64 -w0 "$KEY" | gh secret set ANDROID_KEYSTORE_BASE64 --repo "$REPO" --env release
printf '%s' "$PASS" | gh secret set ANDROID_KEYSTORE_PASSWORD --repo "$REPO" --env release
echo "Done. Back up $KEY and the password."
