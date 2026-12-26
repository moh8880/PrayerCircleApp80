set -x
P=com.mohamed.prayercircle
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb root; sleep 4; adb wait-for-device
adb shell settings put global auto_time 0
adb shell settings put global auto_time_zone 0
adb shell cmd alarm set-timezone Africa/Cairo || adb shell setprop persist.sys.timezone Africa/Cairo
adb shell wm size; adb shell wm density
adb shell pm grant $P android.permission.POST_NOTIFICATIONS
adb logcat -c
mkdir -p shots
go(){ # time tab name
 adb shell am force-stop $P
 adb shell date $1; adb shell am broadcast -a android.intent.action.TIME_SET >/dev/null
 adb shell am start -W -n $P/.MainActivity --ei tab $2; sleep 5
 adb exec-out screencap -p > shots/$3.png; }
go 122616052026.00 0 home_sunset
go 122605302026.00 0 home_dawn
go 122612302026.00 0 home_day
go 122618002026.00 0 home_isha
go 122616052026.00 1 widgets
adb shell input tap 540 440; sleep 2; adb exec-out screencap -p > shots/widgets_open.png
go 122616052026.00 2 clocks
adb shell input swipe 540 1900 540 500 500; sleep 2; adb exec-out screencap -p > shots/clocks2.png
go 122616052026.00 3 wall
adb shell input swipe 540 1900 540 500 500; sleep 2; adb exec-out screencap -p > shots/wall2.png
adb shell input swipe 540 1900 540 500 500; sleep 2; adb exec-out screencap -p > shots/wall3.png
go 122616052026.00 0 x
adb shell input tap 100 230; sleep 2; adb shell input tap 180 1150; sleep 3; adb shell input keyevent 4; sleep 2; adb exec-out screencap -p > shots/alarm_dialog.png
adb shell input keyevent 4; sleep 1; adb shell input tap 960 230; sleep 2; adb exec-out screencap -p > shots/city.png
adb shell input keyevent 4
adb shell am start -n $P/.AlarmActivity; sleep 4; adb exec-out screencap -p > shots/alarm.png
adb shell wm size 1080x1800; adb shell wm density 420; go 122618002026.00 0 home_small; go 122611302026.00 0 home_small_noon
adb logcat -d -s AndroidRuntime:E > shots/crash.txt
true
