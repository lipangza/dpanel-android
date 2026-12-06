#!/usr/bin/env bash
# Build dPanel Android from source with the Android SDK command-line tools.
set -euo pipefail

BASE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
VERSION="${1:-1.4}"

SDK="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$SDK" ]; then
  for candidate in \
    "$HOME/AppData/Local/Android/Sdk" \
    "/c/Users/28759/WorkBuddy/2026-11-04-11-26-01/android-sdk" \
    "/opt/android-sdk"; do
    if [ -d "$candidate" ]; then SDK="$candidate"; break; fi
  done
fi
[ -n "$SDK" ] || { echo "Set ANDROID_HOME to your Android SDK root." >&2; exit 1; }

BT="$SDK/build-tools/34.0.0"
AJAR="$SDK/platforms/android-34/android.jar"
[ -f "$AJAR" ] || { echo "Missing $AJAR (install Platform 34)." >&2; exit 1; }

AAPT2="$BT/aapt2"
[ -x "$BT/aapt2.exe" ] && AAPT2="$BT/aapt2.exe"
ZIPALIGN="$BT/zipalign"
[ -x "$BT/zipalign.exe" ] && ZIPALIGN="$BT/zipalign.exe"

# Java tools under MSYS/Git Bash need Windows-style paths.
wpath() {
  if command -v cygpath >/dev/null 2>&1; then cygpath -m "$1"; else printf '%s' "$1"; fi
}

mkdir -p "$BASE/build/gen" "$BASE/build/classes" "$BASE/build/dex" "$BASE/output"
rm -rf "$BASE/build/classes"/* "$BASE/build/dex"/*

echo "[1/6] Compiling resources"
"$AAPT2" compile --dir "$BASE/app/src/main/res" -o "$BASE/build/res.flata"
"$AAPT2" link -o "$BASE/build/resources.apk" -I "$AJAR" \
  --manifest "$BASE/app/src/main/AndroidManifest.xml" \
  -R "$BASE/build/res.flata" --auto-add-overlay --java "$BASE/build/gen" \
  --min-sdk-version 26 --target-sdk-version 34 \
  --version-code 1 --version-name "$VERSION"

echo "[2/6] Compiling Java"
javac -parameters -source 8 -target 8 -Xlint:-options \
  -bootclasspath "$AJAR" -cp "$AJAR" -d "$BASE/build/classes" \
  "$BASE/build/gen/com/workbuddy/droiddocker/R.java" \
  "$BASE/app/src/main/java/com/workbuddy/droiddocker/MainActivity.java"

echo "[3/6] Dexing"
find "$BASE/build/classes" -name '*.class' | while read -r f; do wpath "$f"; done > "$BASE/build/d8args.txt"
java -cp "$(wpath "$BT/lib/d8.jar")" com.android.tools.r8.D8 \
  "@$(wpath "$BASE/build/d8args.txt")" \
  --lib "$(wpath "$AJAR")" --min-api 26 --output "$(wpath "$BASE/build/dex")"

echo "[4/6] Packaging"
cp "$BASE/build/resources.apk" "$BASE/build/unsigned.apk"
jar uf "$BASE/build/unsigned.apk" -C "$BASE/build/dex" classes.dex
"$ZIPALIGN" -f -v 4 "$BASE/build/unsigned.apk" "$BASE/build/aligned.apk" >/dev/null

echo "[5/6] Signing"
KS="$BASE/build/droiddocker.jks"
if [ ! -f "$KS" ]; then
  keytool -genkeypair -v -keystore "$KS" -alias droiddocker \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass android -keypass android \
    -dname "CN=DroidDocker, OU=WorkBuddy, O=WorkBuddy, L=Unknown, ST=Unknown, C=CN" >/dev/null 2>&1
fi
APK="$BASE/output/dPanel-Android-v${VERSION}.apk"
java -jar "$(wpath "$BT/lib/apksigner.jar")" sign \
  --ks "$(wpath "$KS")" --ks-pass pass:android --key-pass pass:android \
  --out "$(wpath "$APK")" "$(wpath "$BASE/build/aligned.apk")"

echo "[6/6] Verifying"
java -jar "$(wpath "$BT/lib/apksigner.jar")" verify "$(wpath "$APK")"
echo "Built: $APK"
