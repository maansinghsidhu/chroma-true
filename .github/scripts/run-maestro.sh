#!/usr/bin/env bash
set -euo pipefail

mkdir -p maestro-artifacts/buttons maestro-artifacts/i18n
export PATH="$HOME/.maestro/bin:$PATH"
maestro --version

APP_ID="io.appfactory.chromatruelab"
APK="$(find app/build/outputs/apk/foss/debug -name "*.apk" | head -n 1)"
if [ -z "$APK" ]; then
  echo "No fossDebug APK found!"
  exit 1
fi

dismiss_system_dialogs() {
  for _try in 1 2 3 4; do
    adb shell uiautomator dump /sdcard/sys_uidump.xml >/dev/null 2>&1 || true
    CLOSE_XY="$(adb shell cat /sdcard/sys_uidump.xml 2>/dev/null | python3 -c '
import sys, re, xml.etree.ElementTree as ET
raw = sys.stdin.read()
start = raw.find("<hierarchy")
if start < 0:
    sys.exit(0)
try:
    root = ET.fromstring(raw[start:])
    for node in root.iter("node"):
        rid = node.attrib.get("resource-id", "")
        txt = node.attrib.get("text", "")
        if rid in ("android:id/aerr_close", "android:id/aerr_wait") or txt in ("Close app", "Wait"):
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
            if m:
                x = (int(m.group(1)) + int(m.group(3))) // 2
                y = (int(m.group(2)) + int(m.group(4))) // 2
                print(f"{x} {y}")
                break
except Exception:
    pass
' || true)"
    if [ -z "$CLOSE_XY" ]; then
      break
    fi
    read -r CX CY <<< "$CLOSE_XY"
    echo "Dismissing system ANR dialog at ($CX, $CY)..."
    adb shell input tap "$CX" "$CY" || true
    sleep 1
  done
}

# Suppress emulator launcher ANR modals and dismiss any active system ANR dialog
adb shell settings put global hide_error_dialogs 1 >/dev/null 2>&1 || true
adb shell settings put global anr_show_background 0 >/dev/null 2>&1 || true
adb shell settings put secure show_first_crash_dialog 0 >/dev/null 2>&1 || true
adb shell am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS >/dev/null 2>&1 || true
sleep 2
dismiss_system_dialogs

echo "Installing $APK (expected package: $APP_ID)..."
adb install -r "$APK"
adb shell pm list packages "$APP_ID" | grep -q "$APP_ID"

adb logcat -c
adb shell screenrecord --time-limit 180 /sdcard/maestro-run.mp4 &
REC_PID=$!

MAESTRO_EXIT=0
if [ -d ".maestro" ] && [ -n "$(find .maestro -maxdepth 1 -name '*.yaml' -o -name '*.yml')" ]; then
  maestro test .maestro/ \
    --format junit \
    --output maestro-artifacts/maestro-report.xml \
    --test-output-dir maestro-artifacts/raw-test-output \
    --debug-output maestro-artifacts/debug || MAESTRO_EXIT=$?
  find maestro-artifacts/raw-test-output maestro-artifacts/debug "$HOME/.maestro/tests" -type f -name '[0-9][0-9]_*.png' -exec cp -f {} maestro-artifacts/buttons/ \; 2>/dev/null || true
else
  echo "No .maestro/*.yaml flows found; capturing launch screenshot only."
  adb shell monkey -p "$APP_ID" -c android.intent.category.LAUNCHER 1
  sleep 4
fi

adb exec-out screencap -p > maestro-artifacts/final-screen.png || true
adb shell pkill -2 screenrecord || true
wait "$REC_PID" || true
sleep 2
adb pull /sdcard/maestro-run.mp4 maestro-artifacts/maestro-run.mp4 || true

if adb logcat -d | grep -q "FATAL EXCEPTION"; then
  echo "FATAL EXCEPTION detected during Maestro button flows!"
  adb logcat -d | grep -A 30 "FATAL EXCEPTION" | tee maestro-artifacts/maestro-fatal.log
  MAESTRO_EXIT=1
fi

echo "=== Starting 13-language emulator screenshot sweep ==="
dismiss_system_dialogs
adb shell pm clear "$APP_ID" >/dev/null 2>&1 || true

I18N_FAIL=0
LOCALES=(en es pt-BR fr de it ja ko zh-CN hi id tr ar)

for LOCALE in "${LOCALES[@]}"; do
  echo "Capturing locale: $LOCALE"
  adb logcat -c
  adb shell cmd locale set-app-locales "$APP_ID" --locales "$LOCALE"
  adb shell am force-stop "$APP_ID"
  adb shell am start -n "$APP_ID/.MainActivity"

  SETTINGS_COORDS=""
  for _attempt in $(seq 1 12); do
    sleep 1
    adb shell uiautomator dump /sdcard/uidump.xml >/dev/null 2>&1 || true
    SETTINGS_COORDS="$(adb shell cat /sdcard/uidump.xml 2>/dev/null | python3 -c '
import sys, re, xml.etree.ElementTree as ET
raw = sys.stdin.read()
start = raw.find("<hierarchy")
if start < 0:
    sys.exit(0)
try:
    root = ET.fromstring(raw[start:])
    for node in root.iter("node"):
        if node.attrib.get("resource-id") == "nav_tab_settings":
            m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", node.attrib.get("bounds", ""))
            if m:
                x = (int(m.group(1)) + int(m.group(3))) // 2
                y = (int(m.group(2)) + int(m.group(4))) // 2
                print(f"{x} {y}")
                break
except Exception:
    pass
' || true)"
    if [ -n "$SETTINGS_COORDS" ]; then
      break
    fi
  done

  sleep 1
  adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_01_home.png"

  if [ -n "$SETTINGS_COORDS" ]; then
    read -r TAP_X TAP_Y <<< "$SETTINGS_COORDS"
    adb shell input tap "$TAP_X" "$TAP_Y"
    sleep 1.5
    adb exec-out screencap -p > "maestro-artifacts/i18n/${LOCALE}_02_settings.png"
  else
    echo "WARNING: Could not locate nav_tab_settings for $LOCALE"
    I18N_FAIL=1
  fi

  if adb logcat -d | grep -q "FATAL EXCEPTION"; then
    echo "FATAL EXCEPTION detected for locale $LOCALE!"
    adb logcat -d | grep -A 30 "FATAL EXCEPTION" | tee "maestro-artifacts/i18n/${LOCALE}_fatal.log"
    I18N_FAIL=1
  fi
done

adb shell cmd locale set-app-locales "$APP_ID" --locales "en" >/dev/null 2>&1 || true

echo "=== Generating contact sheets with Pillow ==="
if ! python3 -c "import PIL" >/dev/null 2>&1; then
  sudo apt-get update -qq && sudo apt-get install -y -qq python3-pil \
    || python3 -m pip install --quiet --break-system-packages pillow
fi

python3 - << 'PYEOF'
import os, glob, math
from PIL import Image, ImageDraw

def make_contact_sheet(pattern, out_path, cols=6, thumb_w=270, thumb_h=600, label_h=28):
    files = sorted(glob.glob(pattern))
    if not files:
        print(f"No files matched {pattern}")
        return
    rows = math.ceil(len(files) / cols)
    pad = 12
    cell_w = thumb_w + pad
    cell_h = thumb_h + label_h + pad
    sheet = Image.new("RGB", (cols * cell_w + pad, rows * cell_h + pad), (24, 24, 28))
    draw = ImageDraw.Draw(sheet)
    for idx, fp in enumerate(files):
        r, c = divmod(idx, cols)
        x = pad + c * cell_w
        y = pad + r * cell_h
        try:
            with Image.open(fp) as im:
                im = im.convert("RGB")
                im.thumbnail((thumb_w, thumb_h), Image.Resampling.LANCZOS)
                sheet.paste(im, (x, y))
        except Exception as exc:
            draw.rectangle([x, y, x + thumb_w, y + thumb_h], outline=(220, 60, 60))
            draw.text((x + 8, y + 8), str(exc)[:30], fill=(220, 60, 60))
        name = os.path.basename(fp)
        draw.text((x + 4, y + thumb_h + 6), name[:34], fill=(235, 235, 240))
    sheet.save(out_path, optimize=True)
    print(f"Saved {out_path} ({len(files)} images)")

make_contact_sheet("maestro-artifacts/buttons/*.png", "maestro-artifacts/buttons_contact_sheet.png", cols=6)
make_contact_sheet("maestro-artifacts/i18n/*.png", "maestro-artifacts/i18n_contact_sheet.png", cols=6)
PYEOF

# Verify signed PlayRelease APK cold-launches cleanly on KVM google_apis emulator with 0 crashes
PLAY_REL_APK=$(find app/build/outputs/apk/play/release -name "*.apk" ! -name "*unsigned*" | head -n 1 || true)
if [ -n "$PLAY_REL_APK" ]; then
  PLAY_PKG="com.chromatrue"
  echo "=== Verifying signed PlayRelease cold-launch on KVM emulator: $PLAY_REL_APK ($PLAY_PKG) ==="
  adb install -r "$PLAY_REL_APK"
  adb logcat -c
  adb shell am start -W -n "${PLAY_PKG}/io.appfactory.chromatruelab.MainActivity"
  sleep 6
  adb exec-out screencap -p > maestro-artifacts/play-release-launch.png || true
  adb shell uiautomator dump /sdcard/play_ui.xml >/dev/null 2>&1 || true
  if ! adb shell cat /sdcard/play_ui.xml 2>/dev/null | grep -q "$PLAY_PKG"; then
    echo "::error::PlayRelease UI did not render active window for $PLAY_PKG!"
    adb logcat -d | tail -n 120
    exit 1
  fi
  PLAY_CRASH=$(adb logcat -d | grep -E "FATAL EXCEPTION|Process: $PLAY_PKG|ANR in $PLAY_PKG" || true)
  if echo "$PLAY_CRASH" | grep -q "$PLAY_PKG"; then
    echo "::error::PlayRelease cold-launch CRASHED for $PLAY_PKG!"
    adb logcat -d | grep -A 30 -E "FATAL EXCEPTION|ANR in $PLAY_PKG" | head -n 80
    exit 1
  fi
  echo "PASS: PlayRelease cold-launch & 0-crash assertion verified for $PLAY_PKG."
  adb uninstall "$PLAY_PKG" >/dev/null 2>&1 || true
fi

if [ "$I18N_FAIL" -ne 0 ]; then
  exit 1
fi
exit "$MAESTRO_EXIT"
