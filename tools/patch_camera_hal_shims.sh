#!/bin/bash
# Add the camera ABI shims to camera.msm8996.so as DT_NEEDED entries.
#
# The Samsung 6.0.1 camera HAL is linked against symbols that Android 11 no
# longer provides (android::CameraParameters::PAF_OFF, android::LegacyMetadata'
# destructor, ...).  The camera provider is configured to LD_PRELOAD the shims,
# but under SELinux enforcing that preload does not take effect for the vendor
# provider, and the HAL then fails to dlopen with "cannot locate symbol".
#
# Making the HAL itself depend on the system copies of the shims (built by
# device/samsung/veyronltectc/camshim as libcamparams_shim_sys.so and
# libcammetadata_legacy_sys.so, installed in /system/lib) resolves the symbols
# without relying on the environment.
#
# Usage: tools/patch_camera_hal_shims.sh <camera.msm8996.so>
set -eo pipefail

HAL=${1:?usage: $0 <camera.msm8996.so>}

for shim in libcamparams_shim_sys.so libcammetadata_legacy_sys.so; do
    if readelf -d "$HAL" | grep -q "NEEDED.*$shim"; then
        echo "$shim already in NEEDED"
        continue
    fi
    patchelf --add-needed "$shim" "$HAL"
    echo "added $shim"
done
readelf -d "$HAL" | grep NEEDED | head -4
