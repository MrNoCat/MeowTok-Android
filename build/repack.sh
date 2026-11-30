#!/usr/bin/env bash
# MeowTok Android APK Repacker & Rebrander (by @m3owmeres)
# Produces a 100% standalone, non-root MeowTok.apk with exact iOS MeowTok cat icon & app name!
# Usage: bash build/repack.sh /path/to/TikTok.apk [path/to/MeowTokCore.apk]
set -euo pipefail

TIKTOK_APK="${1:?Usage: bash build/repack.sh /path/to/TikTok.apk [MeowTokCore.apk]}"
MODULE_APK="${2:-app/build/outputs/apk/release/app-release.apk}"
ICON_PNG="build/appicon.png"
OUT_DIR="dist"
mkdir -p "$OUT_DIR"

if [ ! -f "$MODULE_APK" ]; then
  echo "Core APK not found at $MODULE_APK — building with Gradle..."
  gradle assembleRelease --no-daemon
fi

# 1. Rebrand TikTok.apk -> "MeowTok" name + exact iOS MeowTok sleeping-cat icon via REAndroid APKEditor
BASE_FOR_PATCH="$TIKTOK_APK"
if [ -f "$ICON_PNG" ] && [ -f "build/rebrand_apk.py" ]; then
  APKEDITOR_JAR="/tmp/APKEditor.jar"
  if [ ! -f "$APKEDITOR_JAR" ]; then
    echo "Downloading REAndroid APKEditor..."
    AE_URL=$(curl -fsSL https://api.github.com/repos/REAndroid/APKEditor/releases/latest \
      | python3 -c "import sys,json; assets=json.load(sys.stdin)['assets']; print(next(a['browser_download_url'] for a in assets if a['name'].endswith('.jar')))")
    curl -fL --retry 3 -o "$APKEDITOR_JAR" "$AE_URL"
  fi

  DEC_DIR="/tmp/meowtok_dec_$$"
  rm -rf "$DEC_DIR"
  REBRANDED_APK="/tmp/TikTok-rebranded.apk"
  rm -f "$REBRANDED_APK"
  echo "Decoding resources (skipping DEX) with APKEditor..."
  java -Xmx4g -jar "$APKEDITOR_JAR" d -t json -dex -f -i "$TIKTOK_APK" -o "$DEC_DIR"

  echo "Applying MeowTok name & exact iOS cat icon..."
  python3 build/rebrand_apk.py "$DEC_DIR" "$ICON_PNG"

  echo "Rebuilding rebranded APK..."
  java -Xmx4g -jar "$APKEDITOR_JAR" b -f -i "$DEC_DIR" -o "$REBRANDED_APK"
  rm -rf "$DEC_DIR"
  BASE_FOR_PATCH="$REBRANDED_APK"
fi

# 2. Embed MeowTok core directly into the rebranded TikTok APK via JingMatrix LSPatch (no manager/modules needed)
LSPATCH_JAR="/tmp/lspatch-cli.jar"
if [ ! -f "$LSPATCH_JAR" ]; then
  echo "Downloading latest JingMatrix LSPatch CLI (release.jar)..."
  LSPATCH_URL=$(curl -fsSL https://api.github.com/repos/JingMatrix/LSPatch/releases/latest \
    | python3 -c "import sys,json; assets=json.load(sys.stdin)['assets']; print(next((a['browser_download_url'] for a in assets if a['name'].endswith('-release.jar')), next(a['browser_download_url'] for a in assets if a['name'].endswith('.jar'))))")
  curl -fL --retry 3 -o "$LSPATCH_JAR" "$LSPATCH_URL"
fi

echo "Embedding MeowTok into rebranded TikTok APK (standalone non-root app)..."
PATCH_TMP="$(mktemp -d)"
java -Xmx4g -jar "$LSPATCH_JAR" "$BASE_FOR_PATCH" \
  --embed "$MODULE_APK" \
  -l 2 \
  -o "$PATCH_TMP" \
  -f

PATCHED=$(ls -t "$PATCH_TMP"/*.apk | head -n 1)
VER=$(grep -oE 'versionName = "[^"]+"' app/build.gradle.kts | cut -d'"' -f2)
FINAL="$OUT_DIR/MeowTok-${VER:-1.0.0}.apk"
mv -f "$PATCHED" "$FINAL"
rm -rf "$PATCH_TMP" /tmp/TikTok-rebranded.apk

# 3. Verify final APK label & icon with aapt2 if available
AAPT2=$(find "${ANDROID_HOME:-/usr/local/lib/android/sdk}/build-tools" -name aapt2 2>/dev/null | sort -V | tail -n 1 || true)
if [ -n "$AAPT2" ]; then
  echo "=== Final APK badging ==="
  "$AAPT2" dump badging "$FINAL" | grep -E "^(package:|application-label|application-icon|application:)" | head -n 20 || true
fi

echo "Done! Standalone ready app: $FINAL"
