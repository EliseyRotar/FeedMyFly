#!/usr/bin/env bash
# Put Feed My Fly on screen with one command, on macOS or Linux.
#
#   tools/play.sh
#
# It uses a plugged-in phone if there is one, otherwise it sets up a throwaway
# Android emulator (no Android Studio needed, ~1.5 GB instead of ~10 GB) and
# installs the latest published APK into it.
#
# Everything it downloads goes under ~/.feedmyfly, so deleting that folder
# undoes the whole thing.
set -euo pipefail

REPO="EliseyRotar/FeedMyFly"
APK_NAME="app-sideload-release.apk"
HOME_DIR="${FEEDMYFLY_HOME:-$HOME/.feedmyfly}"
SDK="${ANDROID_SDK_ROOT:-$HOME_DIR/android-sdk}"
AVD_NAME="feedmyfly"
API_LEVEL=34

say() { printf '\n\033[1;36m==>\033[0m %s\n' "$*"; }
die() { printf '\n\033[1;31mx\033[0m %s\n' "$*" >&2; exit 1; }

# ---------------------------------------------------------------- prerequisites

command -v curl >/dev/null || die "curl is not installed."
command -v unzip >/dev/null || die "unzip is not installed."

JAVA_OK=0
if command -v java >/dev/null; then
  # The SDK tools need Java 17 or newer. Ask for the property rather than parsing
  # "java -version": JAVA_TOOL_OPTIONS makes the JVM print noise above it.
  version=$(java -XshowSettings:properties -version 2>&1 |
    sed -nE 's/.*java\.specification\.version = ([0-9]+).*/\1/p' | head -1)
  [ "${version:-0}" -ge 17 ] 2>/dev/null && JAVA_OK=1
fi
if [ "$JAVA_OK" -eq 0 ]; then
  die "Java 17 or newer is needed for the Android tools.
  macOS:  brew install --cask temurin
  Debian: sudo apt install openjdk-17-jdk
  Fedora: sudo dnf install java-17-openjdk"
fi

case "$(uname -s)" in
  Darwin) HOST_TAG=mac ;;
  Linux)  HOST_TAG=linux ;;
  *) die "This script covers macOS and Linux. On Windows use tools/play.ps1." ;;
esac

case "$(uname -m)" in
  arm64|aarch64) ABI=arm64-v8a ;;
  *)             ABI=x86_64 ;;
esac

mkdir -p "$HOME_DIR"

# ------------------------------------------------------------- the SDK itself

CMDLINE="$SDK/cmdline-tools/latest/bin"
if [ ! -x "$CMDLINE/sdkmanager" ]; then
  say "Installing the Android command-line tools into $SDK"
  # The "latest" channel of these zips is stable; the version is pinned so a
  # future rename cannot break this script silently.
  case "$HOST_TAG" in
    mac)   TOOLS_URL="https://dl.google.com/android/repository/commandlinetools-mac-11076708_latest.zip" ;;
    linux) TOOLS_URL="https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip" ;;
  esac
  mkdir -p "$SDK/cmdline-tools"
  curl -fL --retry 3 -o "$HOME_DIR/cmdline-tools.zip" "$TOOLS_URL"
  rm -rf "$SDK/cmdline-tools/latest" "$SDK/cmdline-tools/cmdline-tools"
  unzip -q "$HOME_DIR/cmdline-tools.zip" -d "$SDK/cmdline-tools"
  mv "$SDK/cmdline-tools/cmdline-tools" "$SDK/cmdline-tools/latest"
  rm -f "$HOME_DIR/cmdline-tools.zip"
fi

export ANDROID_SDK_ROOT="$SDK"
export ANDROID_HOME="$SDK"
ADB="$SDK/platform-tools/adb"

IMAGE="system-images;android-$API_LEVEL;google_apis_playstore;$ABI"

if [ ! -x "$ADB" ]; then
  say "Installing platform-tools (this is the one-off download)"
  yes | "$CMDLINE/sdkmanager" --licenses >/dev/null 2>&1 || true
  "$CMDLINE/sdkmanager" --install "platform-tools" >/dev/null
fi

# --------------------------------------------------------------- get the APK

say "Fetching the latest Feed My Fly release"
APK="$HOME_DIR/$APK_NAME"
curl -fL --retry 3 --progress-bar \
  -o "$APK" \
  "https://github.com/$REPO/releases/latest/download/$APK_NAME" \
  || die "No published release to download yet.

  Someone with push access creates one with a single tag:

      git tag v2.1.0 && git push origin v2.1.0

  GitHub Actions then builds the APK and attaches it, together with the
  update.json this app reads to keep itself current. It takes a few minutes.
  Watch it at https://github.com/$REPO/actions

  Then run this script again."

# A download that lands on an error page would be a few hundred bytes.
SIZE=$(wc -c < "$APK")
[ "$SIZE" -gt 1000000 ] || die "The downloaded file is only $SIZE bytes, so it is not the APK."
say "Got $(( SIZE / 1024 / 1024 )) MB"

# ------------------------------------------------- a phone, or else an emulator

"$ADB" start-server >/dev/null 2>&1 || true
DEVICE=$("$ADB" devices | awk '$2 == "device" {print $1; exit}')

if [ -n "${DEVICE:-}" ]; then
  say "Using the device already connected ($DEVICE)"
else
  say "No phone plugged in, so bringing up the emulator"

  if [ ! -x "$SDK/emulator/emulator" ]; then
    say "Installing the emulator and an Android $API_LEVEL image (~1.5 GB, once)"
    yes | "$CMDLINE/sdkmanager" --licenses >/dev/null 2>&1 || true
    "$CMDLINE/sdkmanager" --install "emulator" "platforms;android-$API_LEVEL" "$IMAGE"
  fi

  existing_avds=$("$CMDLINE/avdmanager" list avd 2>/dev/null || true)
  if ! grep -q "Name: $AVD_NAME" <<<"$existing_avds"; then
    say "Creating the '$AVD_NAME' virtual phone"
    echo no | "$CMDLINE/avdmanager" create avd \
      --name "$AVD_NAME" --package "$IMAGE" --device "pixel_6" --force
  fi

  say "Starting the emulator (first boot takes a minute or two)"
  "$SDK/emulator/emulator" -avd "$AVD_NAME" -no-snapshot-save -no-boot-anim \
    >"$HOME_DIR/emulator.log" 2>&1 &

  say "Waiting for Android to finish booting"
  "$ADB" wait-for-device
  for _ in $(seq 1 180); do
    [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] && break
    sleep 2
  done
  [ "$("$ADB" shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = "1" ] \
    || die "The emulator did not finish booting. See $HOME_DIR/emulator.log"
fi

# ------------------------------------------------------------ install and run

say "Installing Feed My Fly"
install_log=$("$ADB" install -r "$APK" 2>&1 || true)
printf '%s\n' "$install_log" | tee "$HOME_DIR/install.log"
if ! grep -q Success <<<"$install_log"; then
  if grep -q INSTALL_FAILED_UPDATE_INCOMPATIBLE <<<"$install_log"; then
    # A copy built from a different key is already there, so it has to go first.
    # The fly inside it goes with it; there is no way to keep it across keys.
    say "An older copy was signed with a different key. Removing it and retrying."
    "$ADB" uninstall com.feedmyfly >/dev/null 2>&1 || true
    install_log=$("$ADB" install "$APK" 2>&1 || true)
    grep -q Success <<<"$install_log" || die "Install failed:\n$install_log"
  else
    die "Install failed:\n$install_log"
  fi
fi

say "Letting the app install its own updates from now on"
"$ADB" shell appops set com.feedmyfly REQUEST_INSTALL_PACKAGES allow >/dev/null 2>&1 || true

say "Starting it"
"$ADB" shell am start -n com.feedmyfly/.MainActivity >/dev/null

cat <<EOF

  Feed My Fly is running.

  From here on it updates itself: every time you open it, it looks at
  https://github.com/$REPO/releases/latest and offers you anything newer.

  Run this script again only if you ever uninstall it.
EOF
