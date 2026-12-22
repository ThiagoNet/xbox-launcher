#!/bin/sh
# Build script for Xbox Launcher - Unix/macOS/Linux/WSL/Git Bash
# Needs Java 17 and Android SDK (platform 34, build-tools 34.0.0)
# Usage: ./build.sh  or  APPS=my-apps.txt ./build.sh

set -e
cd "$(dirname "$0")"

# Find Java 17
[ -n "$JAVA_HOME" ] || for j in /opt/homebrew/opt/openjdk@17 /usr/local/opt/openjdk@17 /usr/lib/jvm/java-17-openjdk-amd64 "$HOME/.jdks/ms-17"*; do
    [ -d "$j" ] && JAVA_HOME=$j && break
done
[ -n "$JAVA_HOME" ] && export PATH="$JAVA_HOME/bin:$PATH"

# Find Android SDK
SDK=${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}
[ -n "$SDK" ] || for d in "$HOME/Library/Android/sdk" "$HOME/Android/Sdk" "$HOME/AppData/Local/Android/Sdk" /opt/homebrew/share/android-commandlinetools; do
    [ -d "$d/platforms/android-34" ] && SDK=$d && break
done
BT=$SDK/build-tools/34.0.0
JAR=$SDK/platforms/android-34/android.jar
[ -f "$JAR" ] && [ -d "$BT" ] || { echo "Android SDK not found. Set ANDROID_HOME, and install platforms;android-34 and build-tools;34.0.0." >&2; exit 1; }

APPS_FILE=${APPS:-apps.txt}

rm -rf out; mkdir -p out/classes out/dex out/gen/com/xbox/launcher

# Generate Apps.java
{
  echo "package com.xbox.launcher;"
  echo "final class Apps { static final String[] LIST = {"
  grep -v '^[[:space:]]*#' "$APPS_FILE" | tr -d ' \t\r' | grep -v '^$' | sed 's/.*/    "&",/'
  echo "}; }"
} > out/gen/com/xbox/launcher/Apps.java

echo "Compiling resources..."
"$BT/aapt2" compile --dir res -o out/res.zip
"$BT/aapt2" link -o out/base.apk -I "$JAR" --manifest AndroidManifest.xml --min-sdk-version 21 --target-sdk-version 34 out/res.zip

echo "Compiling Java..."
# shellcheck disable=SC2046
javac -nowarn -Xlint:-options -encoding UTF-8 -source 1.8 -target 1.8 -bootclasspath "$JAR:$BT/core-lambda-stubs.jar" \
  -d out/classes $(find src out/gen -name "*.java")

echo "Converting to DEX..."
# shellcheck disable=SC2046
"$BT/d8" --min-api 21 --release --lib "$JAR" --output out/dex $(find out/classes -name '*.class')

cp out/base.apk out/unsigned.apk
(cd out/dex && zip -q ../unsigned.apk classes.dex)

echo "Aligning..."
"$BT/zipalign" -f 4 out/unsigned.apk out/aligned.apk

# Sign
KS=${KEYSTORE:-key.jks}
PASS=${KEYSTORE_PASS:-xboxlauncher123}
[ -f "$KS" ] || keytool -genkeypair -keystore "$KS" -storepass "$PASS" -keypass "$PASS" -alias xboxlauncher \
  -keyalg RSA -keysize 2048 -validity 10000 -dname "CN=Xbox Launcher" >/dev/null 2>&1
"$BT/apksigner" sign --ks "$KS" --ks-pass "pass:$PASS" --out out/xbox-launcher.apk out/aligned.apk

echo "Built out/xbox-launcher.apk"
echo "Install with: adb install -r out/xbox-launcher.apk"