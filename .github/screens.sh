mkdir -p shots
shot() { sleep "${2:-4}"; adb exec-out screencap -p > "shots/$1.png"; }
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity com.caavo0.launcher/.MainActivity
adb shell input keyevent KEYCODE_HOME
shot 1-home 25
adb shell input swipe 540 1700 540 500 250
shot 2-drawer
adb shell input swipe 150 700 150 700 900
shot 3-menu
adb shell input keyevent KEYCODE_BACK
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input swipe 30 1500 30 1500 1200
shot 4-settings
adb shell input keyevent KEYCODE_BACK
sleep 2
# ilk ikonu ikincisinin ustune surukle: klasor
adb shell input draganddrop 160 1430 405 1430 2000
shot 5-folder-made
adb shell input tap 160 1430
shot 6-folder-open
adb logcat -d | grep -E -A15 "FATAL EXCEPTION" > shots/crash.txt || true
