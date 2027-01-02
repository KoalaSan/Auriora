#!/usr/bin/env bash
# Fail closed on zero-tests reports. Run the exact instrumented class on the emulator.
set -euo pipefail
mkdir -p update-panel-ui-evidence
( cd base/upstream; bash gradlew --no-daemon :app:assembleDebug :app:assembleDebugAndroidTest )
find_apk() {
  local dir="$1"; local files
  mapfile -t files < <(find "$dir" -type f -name '*.apk')
  test "${#files[@]}" -eq 1
  printf '%s\n' "${files[0]}"
}
app="$(find_apk base/upstream/app/build/outputs/apk/debug)"
test_apk="$(find_apk base/upstream/app/build/outputs/apk/androidTest/debug)"
adb install -r -t "$app"
adb install -r -t "$test_apk"
# The disposable emulator may deliver a boot/time/package broadcast before Hilt's testing
# component has been created. Isolate that production alarm receiver for these UI-only tests;
# do not modify the real app manifest or alarm code. Restore it when this test run ends.
receivers=(
  "es.koalasan.auriora.debug/com.riyadm.wakenudge.engine.SystemEventsReceiver"
  "es.koalasan.auriora.debug/com.riyadm.wakenudge.engine.habits.HabitSystemEventsReceiver"
)
adb root
adb wait-for-device
test "$(adb shell id -u | tr -d '\r')" = 0
for receiver in "${receivers[@]}"; do adb shell pm disable --user 0 "$receiver"; done
restore_receivers() {
  for receiver in "${receivers[@]}"; do adb shell pm default-state --user 0 "$receiver" >/dev/null 2>&1 || true; done
}
trap restore_receivers EXIT
adb shell am force-stop es.koalasan.auriora.debug
adb shell pm list instrumentation | tr -d '\r' | tee update-panel-ui-evidence/instrumentation.txt
runner="$(grep -F '(target=es.koalasan.auriora.debug)' update-panel-ui-evidence/instrumentation.txt | grep -F 'com.riyadm.wakenudge.HiltTestRunner' | cut -d' ' -f1 | sed 's/^instrumentation://')"
test -n "$runner"
adb shell am instrument -w -r -e class com.riyadm.wakenudge.ui.AurioraUpdatePanelUiTest "$runner" | tr -d '\r' | tee update-panel-ui-evidence/result.txt
# Android can return exit status zero after reporting an instrumentation failure. Require actual test suites and count.
grep -F 'OK (5 tests)' update-panel-ui-evidence/result.txt
test "$(grep -c '^INSTRUMENTATION_STATUS_CODE: 0$' update-panel-ui-evidence/result.txt)" -eq 5
