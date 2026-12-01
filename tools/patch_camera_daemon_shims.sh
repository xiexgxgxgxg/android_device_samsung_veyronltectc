#!/bin/bash
# Make mm-qcamera-daemon pull libmmcamera_mutex_shim.so in through DT_NEEDED.
#
# The 6.0.1 mm-camera2 ISP module destroys an ISP session mutex twice while
# mct_pipeline_stop_session() tears a session down.  Android 6's bionic only
# returned EINVAL for that; Android 11's bionic treats it as a FORTIFY
# violation and calls abort(), so the daemon dies on *every* session close:
#
#   Fatal signal 6 (SIGABRT) in tid (CAM_stopisp) (mm-qcamera-daem)
#   #02 pthread_mutex_destroy+126
#   #03 /system/vendor/lib/libmmcamera2_isp_modules.so
#   #04 /system/vendor/lib/libmmcamera2_mct.so
#
# libmmcamera_mutex_shim.so turns only the second destroy of a given mutex
# into a no-op.  The service used to get it through `setenv LD_PRELOAD`, but
# bionic ignores LD_PRELOAD whenever AT_SECURE is set, and it is set for every
# service init exec's (init drops the daemon to the `camera` user, which makes
# the kernel mark the exec secure).  DT_NEEDED is not affected.
#
# The shim must be the *first* DT_NEEDED: symbol lookups walk the global
# lookup group in load order, so a shim appended after libc.so would lose to
# libc's own pthread_mutex_destroy().  patchelf --add-needed prepends; the
# check below makes sure it stays that way.
#
# Usage: patch_camera_daemon_shims.sh <mm-qcamera-daemon>
set -eo pipefail

DAEMON=${1:?usage: $0 <mm-qcamera-daemon>}
SHIM=libmmcamera_mutex_shim.so

if readelf -d "$DAEMON" | grep -q "NEEDED.*$SHIM"; then
    echo "$SHIM already in NEEDED"
else
    patchelf --add-needed "$SHIM" "$DAEMON"
    echo "added $SHIM"
fi

first=$(readelf -d "$DAEMON" | grep NEEDED | head -1)
case "$first" in
    *"$SHIM"*) echo "ok: $SHIM is the first DT_NEEDED" ;;
    *) echo "ERROR: $SHIM is not the first DT_NEEDED: $first" >&2; exit 1 ;;
esac
readelf -d "$DAEMON" | grep NEEDED | head -3
