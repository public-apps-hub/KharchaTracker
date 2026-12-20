#!/usr/bin/env bash
# Builds KharchaTracker.apk with the Android SDK build tools (no Gradle needed).
#
#   ANDROID_SDK_ROOT=~/sdk JAVA_HOME=~/jdk17 KS_PASS='your-keystore-password' ./build.sh
#
# The first run creates keys/kharchatracker.jks when KS_PASS is set. Keep that
# file and its password safe: Android only accepts updates to an installed app
# when they are signed with the same key.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"
APP="$ROOT/app/src/main"
SDK="${ANDROID_SDK_ROOT:-$HOME/sdk}"
BT="${BUILD_TOOLS:-$SDK/build-tools/34.0.0}"
PLATFORM="${ANDROID_JAR:-$SDK/platforms/android-34/android.jar}"
JAVA_HOME="${JAVA_HOME:-/usr/lib/jvm/java-17-openjdk-amd64}"
JAVAC="$JAVA_HOME/bin/javac"
OUT="$ROOT/build"
MIN_SDK=24
TARGET_SDK=34
VERSION_NAME="1.0"
VERSION_CODE="1"
NAME="KharchaTracker"

KS="${KEYSTORE:-$ROOT/keys/kharchatracker.jks}"
ALIAS="${KEY_ALIAS:-kharchatracker}"
KS_PASS="${KS_PASS:-}"

if [ ! -f "$PLATFORM" ]; then
  echo "Android platform not found at $PLATFORM" >&2
  echo "Install it with: sdkmanager \"platforms;android-$TARGET_SDK\" \"build-tools;34.0.0\"" >&2
  exit 1
fi

rm -rf "$OUT"
mkdir -p "$OUT/gen" "$OUT/obj" "$OUT/dex" "$OUT/apk"

echo "==> 1/6 compiling resources"
"$BT/aapt2" compile --dir "$APP/res" -o "$OUT/res.zip"

echo "==> 2/6 linking resources"
"$BT/aapt2" link \
  -o "$OUT/apk/base.apk" \
  -I "$PLATFORM" \
  --manifest "$APP/AndroidManifest.xml" \
  --java "$OUT/gen" \
  --min-sdk-version "$MIN_SDK" \
  --target-sdk-version "$TARGET_SDK" \
  --version-code "$VERSION_CODE" \
  --version-name "$VERSION_NAME" \
  -R "$OUT/res.zip" \
  --auto-add-overlay

echo "==> 3/6 compiling java"
find "$APP/java" -name '*.java' > "$OUT/sources.txt"
find "$OUT/gen" -name 'R.java' >> "$OUT/sources.txt"
"$JAVAC" -source 8 -target 8 -encoding UTF-8 -nowarn \
  -bootclasspath "$PLATFORM" \
  -d "$OUT/obj" \
  @"$OUT/sources.txt"

echo "==> 4/6 dexing"
find "$OUT/obj" -name '*.class' > "$OUT/classes.txt"
"$BT/d8" --release --min-api "$MIN_SDK" --lib "$PLATFORM" \
  --output "$OUT/dex" @"$OUT/classes.txt"

echo "==> 5/6 packaging"
( cd "$OUT/dex" && zip -q -X "$OUT/apk/base.apk" classes.dex )
"$BT/zipalign" -f 4 "$OUT/apk/base.apk" "$OUT/apk/aligned.apk"

echo "==> 6/6 signing"
if [ ! -f "$KS" ]; then
  if [ -z "$KS_PASS" ]; then
    echo "No keystore at $KS and KS_PASS is empty." >&2
    echo "Set KS_PASS to create one, or point KEYSTORE at an existing keystore." >&2
    exit 1
  fi
  mkdir -p "$(dirname "$KS")"
  "$JAVA_HOME/bin/keytool" -genkeypair -keystore "$KS" -alias "$ALIAS" \
    -keyalg RSA -keysize 2048 -validity 10000 \
    -storepass "$KS_PASS" -keypass "$KS_PASS" \
    -dname "CN=$NAME, OU=Mobile, O=Raj Prajapati, L=Uttar Pradesh, C=IN" >/dev/null
  echo "Created new keystore at $KS"
fi
"$BT/apksigner" sign --ks "$KS" --ks-key-alias "$ALIAS" \
  --ks-pass "pass:$KS_PASS" --key-pass "pass:$KS_PASS" \
  --out "$OUT/$NAME-v$VERSION_NAME.apk" "$OUT/apk/aligned.apk"
"$BT/apksigner" verify --print-certs "$OUT/$NAME-v$VERSION_NAME.apk" | head -5
echo
echo "APK: $OUT/$NAME-v$VERSION_NAME.apk"
