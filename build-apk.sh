#!/usr/bin/env bash
set -euo pipefail

# One-click CLI APK builder for GAME BOOSTER (NO Android Studio required)
# Requirements: JDK 17/21 and Android SDK command-line tools (ANDROID_HOME set)

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

MODE="${1:-debug}" # debug | release

if ! command -v java >/dev/null 2>&1; then
  echo "ERROR: Java (JDK 17 or 21) not found on PATH."
  echo "Install OpenJDK 17 (e.g. sudo apt install openjdk-17-jdk or brew install openjdk@17)."
  exit 1
fi

if [ -z "${ANDROID_HOME:-}" ] && [ -z "${ANDROID_SDK_ROOT:-}" ]; then
  echo "ERROR: ANDROID_HOME is not set."
  echo "Install Android Command-Line Tools (no Android Studio needed) and set ANDROID_HOME."
  echo "See BUILD_INSTRUCTIONS.md for exact 2-minute setup steps."
  exit 1
fi

chmod +x ./gradlew

if [ "$MODE" = "release" ]; then
  echo "Building optimized release APK..."
  ./gradlew assembleRelease --no-daemon
  OUT_APK="app/build/outputs/apk/release/app-release-unsigned.apk"
  echo ""
  echo "Built unsigned release APK: $OUT_APK"
  if [ -n "${KEYSTORE_PATH:-}" ] && [ -n "${KEYSTORE_PASS:-}" ] && [ -n "${KEY_ALIAS:-}" ]; then
    SDK_DIR="${ANDROID_HOME:-$ANDROID_SDK_ROOT}"
    BUILD_TOOLS="$(ls -1 "$SDK_DIR/build-tools" | sort -V | tail -n 1)"
    ZIPALIGN="$SDK_DIR/build-tools/$BUILD_TOOLS/zipalign"
    APKSIGNER="$SDK_DIR/build-tools/$BUILD_TOOLS/apksigner"
    ALIGNED="app/build/outputs/apk/release/app-release-aligned.apk"
    FINAL_APK="GAME_BOOSTER.apk"
    "$ZIPALIGN" -f -p 4 "$OUT_APK" "$ALIGNED"
    "$APKSIGNER" sign \
      --ks "$KEYSTORE_PATH" \
      --ks-key-alias "$KEY_ALIAS" \
      --ks-pass "pass:$KEYSTORE_PASS" \
      --key-pass "pass:${KEY_PASS:-$KEYSTORE_PASS}" \
      --out "$FINAL_APK" \
      "$ALIGNED"
    "$APKSIGNER" verify "$FINAL_APK"
    echo "Signed & verified installable APK: $SCRIPT_DIR/$FINAL_APK"
  else
    echo "Tip: Set KEYSTORE_PATH, KEYSTORE_PASS, and KEY_ALIAS to auto-sign, or run: ./build-apk.sh debug"
  fi
else
  echo "Building directly installable debug-signed APK..."
  ./gradlew assembleDebug --no-daemon
  cp "app/build/outputs/apk/debug/app-debug.apk" "GAME_BOOSTER.apk"
  echo ""
  echo "SUCCESS! Ready-to-install APK created at: $SCRIPT_DIR/GAME_BOOSTER.apk"
fi
