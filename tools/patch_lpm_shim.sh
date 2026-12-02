#!/bin/bash
# Add liblpmcompat.so to Samsung's stock 6.0.1 LPM as a DT_NEEDED entry.
#
# LPM links the 6.0.1 libpixelflinger, which still calls android_memset16/32().
# bionic dropped those in Android 9, so liblpmcompat.so (common/lpmcompat)
# supplies them again.  It used to be injected with `setenv LD_PRELOAD` in
# init.qcom.power.rc, but that never reaches the process: the charger service
# runs in its own SELinux domain, the kernel sets AT_SECURE on the domain
# transition (init has neverallow on `process noatsecure`), and bionic ignores
# LD_PRELOAD for AT_SECURE processes.  Under enforcing the charging screen then
# failed with:
#
#     CANNOT LINK EXECUTABLE "/system/bin/lpm":
#         cannot locate symbol "android_memset16"
#
# The entry has to be first in NEEDED so the compat symbols are in the link map
# before libpixelflinger is relocated (lpm is linked with -z now).
#
# Usage: tools/patch_lpm_shim.sh <lpm>
set -eo pipefail

LPM=${1:?usage: $0 <lpm>}

if readelf -d "$LPM" | grep -q "NEEDED.*liblpmcompat.so"; then
    echo "liblpmcompat.so already in NEEDED"
else
    patchelf --add-needed liblpmcompat.so "$LPM"
    echo "added liblpmcompat.so"
fi
readelf -d "$LPM" | grep NEEDED | head -3
