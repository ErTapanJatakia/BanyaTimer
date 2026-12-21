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
# Install the small tools separately, then retry the large system-image archive.
# Hosted-runner SDK downloads occasionally return a truncated ZIP; a clean
# retry avoids treating that transient repository/CDN response as a code failure.
"$SDKMANAGER" --install "platform-tools" "emulator"
installed=0
for attempt in 1 2 3 4; do
  echo "Installing $IMAGE (attempt $attempt/4)..."
  if "$SDKMANAGER" --install "$IMAGE"; then
    installed=1
    break
  fi
  echo "System-image installation failed on attempt $attempt."
  if (( attempt < 4 )); then
    # Remove only SDK manager's incomplete download staging data before retry.
    rm -rf "$SDK_ROOT/.temp/"*
    sleep $((attempt * 10))
  fi
done
if [[ "$installed" != "1" ]]; then
  echo "Unable to install $IMAGE after four attempts."
  exit 1
fi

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

echo "Starting emulator with 3 GiB guest RAM, reduced framebuffer capture, KVM CPU acceleration, software GPU rendering and no snapshot/multi-display setup..."
if [[ ! -r /dev/kvm || ! -w /dev/kvm ]]; then
  echo 'KVM acceleration unavailable; refusing software-emulated capture.'
  exit 21
fi
"$EMULATOR" -avd "$AVD_NAME" \
  -no-window -no-audio -no-boot-anim -no-snapshot -no-metrics \
  -gpu swiftshader_indirect -memory 3072 -cores 2 -accel on \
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
# sys.boot_completed can become 1 before all system_server services are
# registered. Earlier runs hit transient Broken pipe / missing settings
# service errors immediately after boot. Wait for the exact services and
# verify each shell operation before launching the capture utility.
framework_ready=0
for attempt in $(seq 1 90); do
  package_ok=0
  input_ok=0
  settings_ok=0
  "$ADB" -s emulator-5554 shell service check package 2>/dev/null | grep -q found && package_ok=1 || true
  "$ADB" -s emulator-5554 shell service check input 2>/dev/null | grep -q found && input_ok=1 || true
  "$ADB" -s emulator-5554 shell service check settings 2>/dev/null | grep -q found && settings_ok=1 || true
  if [[ "$package_ok" == "1" && "$input_ok" == "1" && "$settings_ok" == "1" ]] &&
     "$ADB" -s emulator-5554 shell settings get global window_animation_scale >/dev/null 2>&1; then
    framework_ready=1
    break
  fi
  "$ADB" reconnect offline >/dev/null 2>&1 || true
  "$ADB" start-server >/dev/null 2>&1 || true
  sleep 2
done
if [[ "$framework_ready" != "1" ]]; then
  echo "Android framework services did not become ready (package/input/settings)."
  "$ADB" -s emulator-5554 shell service list 2>&1 | tail -n 80 || true
  tail -n 120 "$LOG" || true
  exit 20
fi

for key in window_animation_scale transition_animation_scale animator_duration_scale; do
  "$ADB" -s emulator-5554 shell settings put global "$key" 0.0
done
"$ADB" -s emulator-5554 shell input keyevent 82

python3 .github/scripts/capture_rustore_ru_gallery.py --pilot
