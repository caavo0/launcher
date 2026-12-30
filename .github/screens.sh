mkdir -p shots
shot() { sleep "${2:-4}"; adb exec-out screencap -p > "shots/$1.png"; }
# Ekrandaki bir yazinin merkezine dokunmak icin koordinat bulur.
at() {
  adb shell uiautomator dump /sdcard/ui.xml >/dev/null
  adb exec-out cat /sdcard/ui.xml | python3 -c 'import sys,re
t=sys.argv[1]
for n in re.findall(r"<node [^>]*>", sys.stdin.read()):
    if f'text="{t}"' in n or f'content-desc="{t}"' in n:
        x1,y1,x2,y2=map(int,re.search(r'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"',n).groups())
        print((x1+x2)//2,(y1+y2)//2); break' "$1"
}
adb install -r app/build/outputs/apk/release/app-release.apk
adb shell cmd package set-home-activity com.caavo0.launcher/.MainActivity
adb shell input keyevent KEYCODE_HOME
shot 1-home 25
a=$(at Clock); b=$(at Contacts)
adb shell input swipe $a $a 900
shot 2-home-menu
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input draganddrop $a $b 2000
shot 3-folder-made
f=$(at "Klasör"); adb shell input tap $f
shot 4-folder-open
adb shell input keyevent KEYCODE_BACK
sleep 2
adb shell input swipe 30 1150 30 1150 1200
sleep 3
t=$(at "Silk Tint"); adb shell input tap $t
shot 5-tint-settings
adb shell input keyevent KEYCODE_BACK
shot 6-tint-home
adb shell input swipe 540 1700 540 500 250
shot 7-tint-drawer
adb logcat -d | grep -E -A15 "FATAL EXCEPTION" > shots/crash.txt || true
