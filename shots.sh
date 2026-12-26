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
shot(){ sleep 2; adb exec-out screencap -p > shots/$1.png; }
adb shell appops set $P USE_FULL_SCREEN_INTENT allow
go 122616052026.00 1 widgets
adb shell input tap 540 295; shot widgets_open
adb shell input tap 540 295; sleep 1; adb shell input swipe 540 1900 540 500 700; adb shell input swipe 540 1900 540 700 700; shot clocks
go 122616052026.00 2 x
adb shell input tap 600 1460; sleep 1; adb shell input swipe 540 1900 540 900 700; shot clocks2
go 122616052026.00 2 x
adb shell input tap 600 1910; sleep 1; adb shell input swipe 540 1900 540 900 700; shot wall
go 122616052026.00 0 x
adb shell input tap 95 148; shot alarm_dialog
adb shell input tap 218 1134; shot alarm
adb shell am force-stop $P
go 122616052026.00 0 x
adb shell input tap 960 148; shot city
adb shell wm size 1080x1800; adb shell wm density 420; go 122618002026.00 0 home_small; go 122611302026.00 0 home_small_noon
adb logcat -d -s AndroidRuntime:E > shots/crash.txt
true
