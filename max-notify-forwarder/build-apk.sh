#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

echo "=== MAX Notify Forwarder APK build ==="

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java not found. Install JDK 17+ or Android Studio first."
  exit 1
fi
java -version

SDK_DIR="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-$HOME/Android/Sdk}}"
if [ ! -d "$SDK_DIR" ]; then
  echo "ERROR: Android SDK not found. Set ANDROID_SDK_ROOT or install Android SDK."
  exit 1
fi
printf 'sdk.dir=%s\n' "$SDK_DIR" > local.properties

GRADLE_VERSION="8.9"
TOOLS_DIR=".tools"
GRADLE_HOME="$TOOLS_DIR/gradle-$GRADLE_VERSION"
GRADLE_BIN="$GRADLE_HOME/bin/gradle"
mkdir -p "$TOOLS_DIR"
if [ ! -x "$GRADLE_BIN" ]; then
  ZIP_PATH="$TOOLS_DIR/gradle-$GRADLE_VERSION-bin.zip"
  URL="https://services.gradle.org/distributions/gradle-$GRADLE_VERSION-bin.zip"
  echo "Downloading Gradle from $URL"
  curl -L "$URL" -o "$ZIP_PATH"
  unzip -o "$ZIP_PATH" -d "$TOOLS_DIR" >/dev/null
fi

"$GRADLE_BIN" --no-daemon :app:assembleDebug
APK_PATH="app/build/outputs/apk/debug/app-debug.apk"
if [ -f "$APK_PATH" ]; then
  echo "APK built successfully: $APK_PATH"
else
  echo "Build finished but APK not found at expected path: $APK_PATH"
fi
