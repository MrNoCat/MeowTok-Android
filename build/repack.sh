#!/usr/bin/env bash
# MeowTok Android APK Repacker (by @m3owmeres)
# Usage: bash build/repack.sh /path/to/TikTok.apk [path/to/MeowTokModule.apk]
set -euo pipefail

TIKTOK_APK="${1:?Usage: bash build/repack.sh /path/to/TikTok.apk [MeowTokModule.apk]}"
MODULE_APK="${2:-app/build/outputs/apk/release/app-release.apk}"
OUT_DIR="dist"
mkdir -p "$OUT_DIR"

if [ ! -f "$MODULE_APK" ]; then
  echo "Module APK not found at $MODULE_APK — building with Gradle..."
  gradle assembleRelease
fi

LSPATCH_JAR="/tmp/lspatch-cli.jar"
if [ ! -f "$LSPATCH_JAR" ]; then
  echo "Downloading latest JingMatrix LSPatch CLI (release.jar)..."
  LSPATCH_URL=$(curl -fsSL https://api.github.com/repos/JingMatrix/LSPatch/releases/latest \
    | python3 -c "import sys,json; assets=json.load(sys.stdin)['assets']; print(next((a['browser_download_url'] for a in assets if a['name'].endswith('-release.jar')), next(a['browser_download_url'] for a in assets if a['name'].endswith('.jar'))))")
  curl -fL --retry 3 -o "$LSPATCH_JAR" "$LSPATCH_URL"
fi

echo "Embedding MeowTok module into TikTok APK via LSPatch (non-root standalone mode)..."
PATCH_TMP="$(mktemp -d)"
java -Xmx4g -jar "$LSPATCH_JAR" "$TIKTOK_APK" \
  -m "$MODULE_APK" \
  -l 2 \
  -o "$PATCH_TMP" \
  -f

PATCHED=$(ls -t "$PATCH_TMP"/*.apk | head -n 1)
VER=$(grep -oE 'versionName = "[^"]+"' app/build.gradle.kts | cut -d'"' -f2)
FINAL="$OUT_DIR/MeowTok-${VER:-1.0.0}.apk"
mv -f "$PATCHED" "$FINAL"
rm -rf "$PATCH_TMP"
echo "Done! Standalone patched APK: $FINAL"
