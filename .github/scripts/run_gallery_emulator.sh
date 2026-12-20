#!/usr/bin/env bash
set -Eeuo pipefail

SDK_ROOT="${ANDROID_HOME:-/usr/local/lib/android/sdk}"
SDKMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/sdkmanager"
AVDMANAGER="$SDK_ROOT/cmdline-tools/latest/bin/avdmanager"
EMULATOR="$SDK_ROOT/emulator/emulator"
ADB="$SDK_ROOT/platform-tools/adb"
AVD_NAME="banyatimer-api35"
IMAGE="system-images;android-35;google_apis;x86_64"
LOG="$RUNNER_TEMP/banyatimer-emulator.log"

echo "Installing Android 35 emulator components..."
# Feed license responses from a regular file. A yes|sdkmanager pipeline can
# terminate with SIGPIPE when sdkmanager exits early, which fails under pipefail.
LICENSE_INPUT="$RUNNER_TEMP/android-sdk-licenses.txt"
for _ in $(seq 1 100); do printf '%s\n' y; done > "$LICENSE_INPUT"
if ! "$SDKMANAGER" --licenses < "$LICENSE_INPUT"; then
  echo "Android SDK license acceptance failed."
  exit 1
fi
"$SDKMANAGER" --install "platform-tools" "emulator" "$IMAGE"

echo "Creating disposable AVD..."
# Pin both the AVD metadata directory and Android user home so avdmanager
# and emulator resolve the same device location on hosted runners.
export ANDROID_USER_HOME="$HOME/.android"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
export ANDROID_SDK_HOME="$HOME"
mkdir -p "$ANDROID_AVD_HOME"
printf 'no\n' | "$AVDMANAGER" create avd --name "$AVD_NAME" --package "$IMAGE" --device "pixel_2" --force
if [[ ! -s "$ANDROID_AVD_HOME/$AVD_NAME.ini" ]] || ! "$EMULATOR" -list-avds | grep -Fxq "$AVD_NAME"; then
  echo "AVD creation did not produce a discoverable device in $ANDROID_AVD_HOME."
  find "$ANDROID_USER_HOME" -maxdepth 4 -type f -name "$AVD_NAME.ini" -o -type d -name "$AVD_NAME.avd" || true
  exit 1
fi

echo "Starting emulator with explicit software rendering and no snapshot/multi-display setup..."
export ANDROID_I_WANT_MY_TCG=yes
"$EMULATOR" -avd "$AVD_NAME" \
  -no-window -no-audio -no-boot-anim -no-snapshot -no-metrics \
  -gpu swiftshader_indirect -memory 4096 -cores 2 -accel off \
  >"$LOG" 2>&1 &
EMU_PID=$!
cleanup() {
  "$ADB" -s emulator-5554 emu kill >/dev/null 2>&1 || true
  wait "$EMU_PID" 2>/dev/null || true
}
trap cleanup EXIT

"$ADB" start-server
deadline=$((SECONDS + 1200))
booted=0
while (( SECONDS < deadline )); do
  if ! kill -0 "$EMU_PID" 2>/dev/null; then
    echo "Emulator process exited unexpectedly."
    tail -n 160 "$LOG" || true
    exit 1
  fi
  if "$ADB" -s emulator-5554 get-state >/dev/null 2>&1; then
    value=$("$ADB" -s emulator-5554 shell getprop sys.boot_completed 2>/dev/null | tr -d '\r' || true)
    if [[ "$value" == "1" ]]; then
      booted=1
      break
    fi
  else
    "$ADB" reconnect offline >/dev/null 2>&1 || true
    "$ADB" start-server >/dev/null 2>&1 || true
  fi
  sleep 5
done

if [[ "$booted" != "1" ]]; then
  echo "Emulator did not finish booting within 20 minutes."
  tail -n 200 "$LOG" || true
  exit 1
fi

# The Python capture utility invokes adb by executable name; expose the exact
# platform-tools installation used by this launcher to every child process.
export PATH="$SDK_ROOT/platform-tools:$PATH"

echo "Emulator boot complete; waiting for Android framework services..."
for attempt in $(seq 1 30); do
  if "$ADB" -s emulator-5554 shell service check package 2>/dev/null | grep -q found; then
    break
  fi
  sleep 2
done

"$ADB" -s emulator-5554 shell input keyevent 82 || true
"$ADB" -s emulator-5554 shell settings put global window_animation_scale 0.0
"$ADB" -s emulator-5554 shell settings put global transition_animation_scale 0.0
"$ADB" -s emulator-5554 shell settings put global animator_duration_scale 0.0

python3 .github/scripts/capture_rustore_ru_gallery.py
