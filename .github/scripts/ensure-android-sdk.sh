#!/usr/bin/env bash
# Makes sure Android SDK Platform 35 and Build Tools 35.0.0 are available.
# GitHub-hosted runners already ship them; other CI runners get a fresh install in $HOME.
set -euo pipefail

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -n "$sdk" ] && [ -d "$sdk/platforms/android-35" ] && [ -d "$sdk/build-tools/35.0.0" ]; then
  echo "Android SDK found at $sdk"
  exit 0
fi

sdk="$HOME/android-sdk"
tools="$sdk/cmdline-tools/latest"
if [ ! -x "$tools/bin/sdkmanager" ]; then
  echo "Installing Android command-line tools into $sdk"
  mkdir -p "$sdk/cmdline-tools"
  tmp="$(mktemp -d)"
  wget -q -O "$tmp/tools.zip" https://dl.google.com/android/repository/commandlinetools-linux-10406996_latest.zip
  unzip -q "$tmp/tools.zip" -d "$tmp"
  rm -rf "$tools"
  mv "$tmp/cmdline-tools" "$tools"
  rm -rf "$tmp"
fi

yes | "$tools/bin/sdkmanager" --sdk_root="$sdk" --licenses > /dev/null || true
"$tools/bin/sdkmanager" --sdk_root="$sdk" "platform-tools" "platforms;android-35" "build-tools;35.0.0"

if [ -n "${GITHUB_ENV:-}" ]; then
  echo "ANDROID_HOME=$sdk" >> "$GITHUB_ENV"
  echo "ANDROID_SDK_ROOT=$sdk" >> "$GITHUB_ENV"
fi
echo "Android SDK installed at $sdk"
