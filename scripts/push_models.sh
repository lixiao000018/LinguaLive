#!/bin/bash
# Push downloaded models to Android device via ADB
# Works around Android 11+ scoped storage restrictions

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_DIR="$(dirname "$SCRIPT_DIR")"
MODELS_DIR="$PROJECT_DIR/models"
PKG="com.lingualive"
TMP_DIR="/data/local/tmp/lingualive_models"
ADB_SERIAL="${ADB_SERIAL:-N4VR470132}"
ADB=(adb -s "$ADB_SERIAL")

command -v adb >/dev/null 2>&1 || { echo "ERROR: adb not found."; exit 1; }

echo "Checking device connection ($ADB_SERIAL)..."
adb devices | grep -q "^$ADB_SERIAL[[:space:]]*device$" || { echo "ERROR: Motorola device $ADB_SERIAL is not connected."; exit 1; }

echo "Cleaning staging area..."
"${ADB[@]}" shell "rm -rf $TMP_DIR" 2>/dev/null || true
"${ADB[@]}" shell "mkdir -p $TMP_DIR"

echo ""
echo "Pushing models to staging area..."
echo "(This may take a few minutes)"
echo ""

for dir in nllb sensevoice whisper piper paddleocr; do
    if [ -d "$MODELS_DIR/$dir" ] && [ "$(ls -A "$MODELS_DIR/$dir" 2>/dev/null)" ]; then
        echo "  Pushing $dir..."
        "${ADB[@]}" push "$MODELS_DIR/$dir" "$TMP_DIR/" 2>&1 | tail -1
    else
        echo "  Skipping $dir (empty or missing)"
    fi
done

echo ""
echo "Moving models to app storage..."
echo "(App must be installed first: ./gradlew installDebug)"
echo ""

# Try run-as for debug builds (accesses /data/data/PKG/files/)
APP_DIR="/data/data/$PKG/files/models"
if "${ADB[@]}" shell "run-as $PKG mkdir -p $APP_DIR" 2>/dev/null; then
    for dir in nllb sensevoice whisper piper paddleocr; do
        if "${ADB[@]}" shell "test -d $TMP_DIR/$dir" 2>/dev/null; then
            echo "  Copying $dir to app storage..."
            "${ADB[@]}" shell "run-as $PKG cp -r $TMP_DIR/$dir $APP_DIR/"
        fi
    done
    echo ""
    echo "Done! Models installed to app internal storage."
    echo "Verify: adb shell run-as $PKG ls $APP_DIR/"
else
    echo "  run-as failed (app not installed or not debuggable)."
    echo ""
    echo "  Alternative: models are staged at $TMP_DIR on device."
    echo "  Install the app first, then re-run this script."
    echo ""
    echo "  Or grant MANAGE_EXTERNAL_STORAGE and use:"
    echo "    adb shell mkdir -p /sdcard/Android/data/$PKG/files/models"
    echo "    adb shell cp -r $TMP_DIR/* /sdcard/Android/data/$PKG/files/models/"
fi

echo ""
echo "Cleaning staging area..."
"${ADB[@]}" shell "rm -rf $TMP_DIR"
echo "Done!"
