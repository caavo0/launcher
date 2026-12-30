mkdir -p shots
shot() { sleep "${2:-4}"; adb exec-out screencap -p > "shots/$1.png"; }
# Koordinatlar pixel_6 (1080x2400) icindir.
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity com.caavo0.launcher/.MainActivity
adb shell input keyevent KEYCODE_HOME
shot 1-home 25
adb shell input swipe 417 1060 417 1060 900
shot 2-home-menu
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input draganddrop 417 1060 666 1060 2000
shot 3-folder-made
adb shell input tap 417 1060
shot 4-folder-open
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input swipe 30 1150 30 1150 1200
sleep 3
adb shell input tap 672 1368
shot 5-tint-settings
adb shell input keyevent KEYCODE_BACK
shot 6-tint-home
adb shell input swipe 540 1700 540 500 250
shot 7-tint-drawer
adb logcat -d | grep -E -A15 "FATAL EXCEPTION" > shots/crash.txt || true
# gizleme: menuden Gizle, sonra ayarlardan gizli liste
adb shell input keyevent KEYCODE_HOME
sleep 3
adb shell input swipe 915 1060 915 1060 900
shot 8-menu-hide
adb shell input tap 500 1374
sleep 2
shot 9-after-hide
adb shell input swipe 30 1150 30 1150 1200
sleep 3
adb shell input tap 900 1146
shot 10-hidden
adb logcat -d | grep -E -A15 "FATAL EXCEPTION" > shots/crash.txt || true
