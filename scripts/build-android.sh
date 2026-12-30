#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR/android"

if [ ! -f "./gradlew" ]; then
  echo "[build-android] Gradle wrapper not generated yet. Open android/ in Android Studio once JDK 17 + Android SDK are installed."
  exit 1
fi

./gradlew :app:testDebugUnitTest :app:assembleDebug
echo "[build-android] APK built at android/app/build/outputs/apk/debug/app-debug.apk"
