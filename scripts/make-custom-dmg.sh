#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "$0")/.." && pwd)"
APP_DIR="$ROOT_DIR/desktopApp/build/compose/binaries/main-release/app"
APP_BUNDLE="$APP_DIR/RnfMusic.app"
BG_IMAGE="$ROOT_DIR/composeApp/icon/dmg-background.png"
VOL_NAME="RnfMusic"
OUT_DIR="$ROOT_DIR/desktopApp/build/compose/binaries/main-release/dmg"
VERSION="$(sed -n 's/^version-name *= *"\(.*\)"/\1/p' "$ROOT_DIR/gradle/libs.versions.toml")"
OUT_DMG="$OUT_DIR/RnfMusic-${VERSION:-release}.dmg"

# Auto-detect JDK 21 if JAVA_HOME is not set in this shell.
if [ -z "${JAVA_HOME:-}" ] || [ ! -x "${JAVA_HOME}/bin/java" ]; then
  for candidate in \
    "/Users/f1/.gradle/jdks/microsoft-21-aarch64-os_x.2/jdk-21.0.12+8/Contents/Home" \
    "/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
    /Library/Java/JavaVirtualMachines/*/Contents/Home \
    "$HOME/.gradle/jdks"/*/Contents/Home \
    "$HOME/.gradle/jdks"/*/*/Contents/Home; do
    if [ -x "$candidate/bin/java" ]; then
      export JAVA_HOME="$candidate"
      export PATH="$JAVA_HOME/bin:$PATH"
      break
    fi
  done
fi

if [ ! -d "$APP_BUNDLE" ]; then
  echo "Building RnfMusic.app via Gradle (JAVA_HOME=${JAVA_HOME:-unset})..."
  (cd "$ROOT_DIR" && ./gradlew :desktopApp:createReleaseDistributable)
fi

test -d "$APP_BUNDLE" || { echo "Error: $APP_BUNDLE not found." >&2; exit 1; }
test -f "$BG_IMAGE" || { echo "Error: $BG_IMAGE not found." >&2; exit 1; }

mkdir -p "$OUT_DIR"
rm -f "$OUT_DMG"

# Window matches dmg-background.png's 7:4 aspect ratio (700x400 logical pt).
# Use a multi-resolution 1x/2x TIFF so Finder fills the ENTIRE window cleanly on Retina & non-Retina Macs (no white gap).
WIN_W=700
WIN_H=400
ICON_SIZE=108
APP_X=185
APP_Y=185
APPS_X=515
APPS_Y=185

TMP_STAGE="$(mktemp -d)"
TMP_RW="$TMP_STAGE/rw.dmg"
MOUNT_DIR="/Volumes/$VOL_NAME"
trap 'hdiutil detach "$MOUNT_DIR" -force >/dev/null 2>&1 || true; rm -rf "$TMP_STAGE"' EXIT

mkdir -p "$TMP_STAGE/src/.background"
cp -R "$APP_BUNDLE" "$TMP_STAGE/src/"
ln -s /Applications "$TMP_STAGE/src/Applications"

# Build crisp 1x (700x400 @72dpi) + 2x (1400x800 @144dpi) HiDPI TIFF background.
sips -s format png -z "$WIN_H" "$WIN_W" -s dpiWidth 72 -s dpiHeight 72 "$BG_IMAGE" --out "$TMP_STAGE/bg_1x.png" >/dev/null
sips -s format png -z $((WIN_H * 2)) $((WIN_W * 2)) -s dpiWidth 144 -s dpiHeight 144 "$BG_IMAGE" --out "$TMP_STAGE/bg_2x.png" >/dev/null
tiffutil -cathidpicheck "$TMP_STAGE/bg_1x.png" "$TMP_STAGE/bg_2x.png" -out "$TMP_STAGE/src/.background/bg.tiff" >/dev/null

hdiutil detach "$MOUNT_DIR" -force >/dev/null 2>&1 || true
hdiutil create -srcfolder "$TMP_STAGE/src" -volname "$VOL_NAME" -fs HFS+ \
  -fsargs "-c c=64,a=16,e=16" -format UDRW -ov "$TMP_RW" >/dev/null

hdiutil attach "$TMP_RW" -readwrite -noverify -noautoopen -mountpoint "$MOUNT_DIR" >/dev/null
sleep 1

osascript <<EOF
tell application "Finder"
  tell disk "$VOL_NAME"
    open
    set current view of container window to icon view
    set toolbar visible of container window to false
    set statusbar visible of container window to false
    set the bounds of container window to {200, 120, $((200 + WIN_W)), $((120 + WIN_H))}
    set viewOptions to the icon view options of container window
    set arrangement of viewOptions to not arranged
    set icon size of viewOptions to $ICON_SIZE
    set text size of viewOptions to 13
    set background picture of viewOptions to file ".background:bg.tiff"
    set position of item "RnfMusic.app" of container window to {$APP_X, $APP_Y}
    set position of item "Applications" of container window to {$APPS_X, $APPS_Y}
    close
    open
    update without registering applications
    delay 2
  end tell
end tell
EOF

sync
hdiutil detach "$MOUNT_DIR" >/dev/null
hdiutil convert "$TMP_RW" -format UDZO -imagekey zlib-level=9 -o "$OUT_DMG" >/dev/null

echo "Created custom DMG: $OUT_DMG"
ls -lh "$OUT_DMG"
