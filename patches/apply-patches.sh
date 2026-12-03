#!/bin/bash
# Apply the device-specific AOSP patches (0001-0051) to a fresh Lineage tree.
# Idempotent: a patch that is already applied is skipped.
set -e

TOP=${TOP:-/data/lineage-18.1}
P=$TOP/device/samsung/veyronltectc/patches

apply() {
    local repo=$1 patch=$2
    cd "$TOP/$repo"
    if git apply --reverse --check "$patch" >/dev/null 2>&1; then
        echo "already applied: $(basename "$patch")"
    else
        git apply "$patch"
        echo "applied: $(basename "$patch") ($repo)"
    fi
}

apply hardware/interfaces          "$P/0001-hal-services-run-as-root-on-3.18.patch"
apply system/netd                  "$P/0002-netd-run-as-root-on-3.18.patch"
apply hardware/interfaces          "$P/0003-audio-legacy-hal-metadata.patch"
apply hardware/interfaces          "$P/0004-fingerprint-32bit-service.patch"
apply system/libhidl               "$P/0005-libhidlbase-drop-getservice-sleep.patch"
apply external/wpa_supplicant_8    "$P/0006-hostapd-run-as-root-on-3.18.patch"
apply frameworks/opt/telephony     "$P/0007-telephony-probe-radio-hal-without-blocking.patch"
apply vendor/apn                  "$P/0008-apn-ctc-ims-on-modem-profile.patch"
apply hardware/interfaces          "$P/0009-audio-in-capture-position-abi.patch"
apply hardware/interfaces          "$P/0010-fingerprint-use-64bit-samsung-service.patch"
apply frameworks/base              "$P/0011-keyguard-null-fingerprint-message.patch"
apply frameworks/base              "$P/0012-autobrightness-responsive.patch"
apply frameworks/base              "$P/0013-global-actions-keep-power-menu-on.patch"
apply frameworks/base              "$P/0014-generic-kl-map-key-recent-to-app-switch.patch"
apply hardware/interfaces          "$P/0015-camera-provider-preload-metadata-shim.patch"
apply frameworks/av                "$P/0016-cameraserver-preload-metadata-shim.patch"
apply hardware/interfaces          "$P/0017-camera-provider-wait-for-daemon.patch"
apply hardware/interfaces          "$P/0018-gnss-service-inet.patch"
apply packages/apps/Gallery2       "$P/0019-gallery2-gps-latlong.patch"
apply hardware/interfaces          "$P/0020-camera-device-blob-recycle.patch"
apply frameworks/base              "$P/0021-frameworks-base-hangup-key-power.patch"
apply frameworks/base              "$P/0022-frameworks-base-brightness-jump-on-screen-on.patch"
apply frameworks/base              "$P/0023-frameworks-base-no-autobrightness-without-light-sensor.patch"
apply frameworks/base              "$P/0024-frameworks-base-lights-cache-ilight.patch"
apply frameworks/base              "$P/0025-frameworks-base-batterystats-no-power-stats-hal.patch"
apply frameworks/av                "$P/0026-frameworks-av-cameraserver-preload-shims.patch"
apply frameworks/av                "$P/0027-frameworks-av-codec2-avc-green-padding.patch"
apply system/core                  "$P/0028-system-core-sdcard-3.18-options.patch"
apply system/core                  "$P/0029-system-core-logd-ambient-caps.patch"
apply frameworks/native            "$P/0030-frameworks-native-gralloc-mapper-no-block.patch"
apply frameworks/native            "$P/0031-frameworks-native-gralloc-2.0-mapper.patch"
apply frameworks/base              "$P/0032-frameworks-base-drop-ogg-ringtones.patch"
apply hardware/libhardware         "$P/0033-hardware-libhardware-dlopen-not-sphal.patch"
apply frameworks/base              "$P/0034-frameworks-base-premium-watch.patch"
apply packages/apps/Settings       "$P/0035-packages-apps-settings-premium-watch.patch"
apply frameworks/base              "$P/0036-frameworks-base-systemui-notification-bg-clip.patch"
apply frameworks/base              "$P/0037-frameworks-base-surfaceview-bounded-clear.patch"
apply packages/apps/ThemePicker    "$P/0038-packages-apps-themepicker-preview-background-clip.patch"
apply packages/apps/WallpaperPicker2 \
                                   "$P/0039-packages-apps-wallpaperpicker2-preview-background-clip.patch"
apply system/sepolicy              "$P/0040-sepolicy-w2017-plat.patch"
apply packages/modules/NetworkStack \
                                   "$P/0041-packages-modules-networkstack-tcp-socket-tracker-align.patch"
apply hardware/interfaces          "$P/0042-camera-provider-retry-camera-info.patch"
apply hardware/ril                 "$P/0043-hardware-ril-rild-load-compat-shim.patch"
apply system/sepolicy              "$P/0044-sepolicy-user-build-neverallow-fixes.patch"
apply system/sepolicy              "$P/0045-sepolicy-init-execute-system-file-helpers.patch"
apply hardware/qcom/media          "$P/0046-hardware-qcom-media-vdec-debug-instrumentation.patch"
apply packages/apps/Snap           "$P/0047-packages-apps-snap-camera-error-retry.patch"
apply system/bt                    "$P/0048-system-bt-hci-command-timeout-and-retry.patch"
apply art                          "$P/0049-art-jit-single-view-rwx-code-cache.patch"
apply hardware/qcom-caf/msm8996/display \
                                   "$P/0050-hardware-qcom-display-gralloc-ubwc-camera.patch"
apply hardware/qcom-caf/msm8996/media \
                                   "$P/0051-hardware-qcom-media-venc-ubwc-nv12.patch"

echo "all patches applied"
