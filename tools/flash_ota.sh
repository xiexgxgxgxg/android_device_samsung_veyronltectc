#!/bin/bash
# Push a large OTA zip to the device in 20M chunks (TWRP adb drops big copies),
# verify chunk-by-chunk, reassemble, verify again, then install from TWRP.
#
# usage: flash_ota.sh <package.zip> [--install]
set -u

ZIP="${1:?usage: flash_ota.sh <package.zip> [--install]}"
DO_INSTALL="${2:-}"
D=/data/local/tmp/w2017ota
CH=/tmp/w2017chunks

[ -f "$ZIP" ] || { echo "no such file: $ZIP"; exit 1; }

echo "== verifying device is in TWRP"
adb get-state >/dev/null 2>&1 || { echo "no device"; exit 1; }
TWRP=$(adb shell 'getprop ro.twrp.version' 2>/dev/null | tr -d '\r')
[ -n "$TWRP" ] || { echo "device does not look like TWRP (ro.twrp.version empty)"; exit 1; }
echo "TWRP $TWRP"

LOCAL_MD5=$(md5sum "$ZIP" | awk '{print $1}')
LOCAL_SIZE=$(stat -c %s "$ZIP")
echo "local: $ZIP"
echo "       md5=$LOCAL_MD5 size=$LOCAL_SIZE"

rm -rf "$CH"; mkdir -p "$CH"
split -b 20M -d -a 3 "$ZIP" "$CH/c_"
N=$(ls "$CH" | wc -l)
echo "== pushing $N chunks"
adb shell "rm -rf $D; mkdir -p $D" >/dev/null || exit 1

i=0
for f in "$CH"/c_*; do
    i=$((i + 1))
    n=$(basename "$f")
    want=$(md5sum "$f" | awk '{print $1}')
    ok=0
    for try in 1 2 3 4 5 6; do
        if ! adb get-state 2>/dev/null | grep -q recovery; then
            adb reconnect offline >/dev/null 2>&1
            sleep 2
        fi
        adb push "$f" "$D/$n" >/dev/null 2>&1
        got=$(adb shell "md5sum $D/$n 2>/dev/null" | awk '{print $1}' | tr -d '\r')
        if [ -z "$got" ]; then adb reconnect offline >/dev/null 2>&1; sleep 2; fi
        if [ "$got" = "$want" ]; then ok=1; break; fi
        echo "   chunk $n retry $try (got '$got')"
    done
    [ "$ok" = 1 ] || { echo "FAILED chunk $n"; exit 1; }
    printf "\r   %d/%d chunks verified" "$i" "$N"
done
echo

echo "== reassembling"
adb shell "cd $D && cat c_* > pkg.zip && rm -f c_* && md5sum pkg.zip && ls -l pkg.zip"
GOT=$(adb shell "md5sum $D/pkg.zip" | awk '{print $1}' | tr -d '\r')
if [ "$GOT" != "$LOCAL_MD5" ]; then
    echo "MISMATCH: remote md5 $GOT != $LOCAL_MD5"
    exit 1
fi
echo "md5 OK: $GOT"

if [ "$DO_INSTALL" = "--install" ]; then
    echo "== installing"
    adb shell "twrp install $D/pkg.zip"
    echo "== install returned $?"
else
    echo "== staged at $D/pkg.zip (not installed; pass --install)"
fi
