#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"

if ! command -v gradle >/dev/null 2>&1; then
  echo "ERROR: Gradle is not installed or not on PATH."
  echo "Open this folder in Android Studio and use Build > Build APK(s),"
  echo "or install Gradle and Android SDK, then run this script again."
  exit 1
fi

gradle --no-daemon assembleDebug
echo
echo "APK created at: app/build/outputs/apk/debug/app-debug.apk"
