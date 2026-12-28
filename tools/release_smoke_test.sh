#!/usr/bin/env bash
# Install the RELEASE build on an emulator and open each game. Version 1.2.3 crashed on phones
# because only the debug build had ever been started. Needs an emulator image that allows adb root.
set -euo pipefail

unsigned=${1:?usage: release_smoke_test.sh <unsigned-release.apk>}
package=com.cinematycoonbid.game
code=com.khemanthkota.tollywoodtycoon
work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT

# A throwaway key, used only for this emulator. The real upload key is never needed here.
keytool -genkeypair -keystore "$work/smoke.jks" -storepass smoketest -keypass smoketest -alias smoke \
    -keyalg RSA -keysize 2048 -validity 2 -dname "CN=Release smoke test" >/dev/null 2>&1
build_tools=$(ls -d "$ANDROID_HOME"/build-tools/* | sort -V | tail -1)
"$build_tools/zipalign" -f 4 "$unsigned" "$work/aligned.apk"
"$build_tools/apksigner" sign --ks "$work/smoke.jks" --ks-pass pass:smoketest --out "$work/smoke.apk" "$work/aligned.apk"

adb root >/dev/null
adb wait-for-device
adb uninstall "$package" >/dev/null 2>&1 || true
adb install "$work/smoke.apk"

check_screen() {
    local name=$1
    shift
    adb shell am force-stop "$package"
    adb logcat -b crash -c
    adb shell am start -W "$@"
    sleep 12
    if adb logcat -b crash -d | grep -F "Process: $package" >/dev/null; then
        echo "::error::Release build crashed on: $name"
        adb logcat -b crash -d | head -60
        exit 1
    fi
    if ! adb shell pidof "$package" >/dev/null; then
        echo "::error::Release build is no longer running after: $name"
        exit 1
    fi
    echo "Opened without a crash: $name"
}

check_screen "Game menu" -n "$package/$code.CombinedGameSelectionActivity"
check_screen "Cinema Empire" -n "$package/$code.empire.CombinedEmpireActivity"
for page in index trivia cinema-codewords party-modes how-to-play; do
    check_screen "$page.html" -n "$package/$package.MainActivity" --es game_page "$page.html"
done
check_screen "Cinema Mystery" -n "$package/$package.MainActivity" --es game_page "mystery.html?solo=1"
echo "Release build opened every game without a crash."
