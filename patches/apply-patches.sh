#!/bin/bash
# Apply the consolidated W2017 source patches (2026-12-03) to a fresh Lineage tree.
#
# The AOSP/Lineage checkouts are expected to be pristine.  Each project has one
# patch under full/ containing the complete W2017 delta (including the commits
# that used to live only in the source repositories).  The historical 0001-0051
# per-feature patches are kept for reference, but are no longer applied.
set -e

TOP=${TOP:-/data/lineage-18.1}
P=$TOP/device/samsung/veyronltectc/patches

apply() {
    local repo=$1 patch=$2
    cd "$TOP/$repo"
    # These checkouts already contain parts of the upstream-to-W2017
    # delta. Only use the shorter patch on the exact tested revision.
    case "$repo:$(git rev-parse HEAD)" in
        hardware/interfaces:1fe4f41c9090a35a61ae0f1f0d70129a3cb9b4a0) patch="$P/shared/hardware_interfaces.patch" ;;
        hardware/ril:e5722e1c5c51fb6f2e732e01c019e753c5f6dae6) patch="$P/shared/hardware_ril.patch" ;;
        frameworks/base:136e5d92ec8bbbcb8cec492f0dba54c69e9fad4b) patch="$P/shared/frameworks_base.patch" ;;
    esac
    if git apply --reverse --check "$patch" >/dev/null 2>&1; then
        echo "already applied: $(basename "$patch")"
    else
        git apply "$patch"
        echo "applied: $(basename "$patch") ($repo)"
    fi
}

apply kernel/samsung/msm8996              "$P/full/kernel_samsung_msm8996.patch"
apply kernel/samsung/msm8996              "$P/full/kernel_samsung_msm8996_wifi.patch"
apply kernel/samsung/msm8996              "$P/full/kernel_samsung_msm8996_glink.patch"
apply frameworks/opt/net/wifi             "$P/full/frameworks_opt_net_wifi.patch"
apply hardware/interfaces                  "$P/full/hardware_interfaces.patch"
apply system/netd                          "$P/full/system_netd.patch"
apply system/libhidl                       "$P/full/system_libhidl.patch"
apply external/wpa_supplicant_8            "$P/full/external_wpa_supplicant_8.patch"
apply frameworks/opt/telephony             "$P/full/frameworks_opt_telephony.patch"
apply vendor/apn                           "$P/full/vendor_apn.patch"
apply frameworks/base                      "$P/full/frameworks_base.patch"
apply packages/apps/Gallery2               "$P/full/packages_apps_Gallery2.patch"
apply frameworks/av                        "$P/full/frameworks_av.patch"
apply system/core                          "$P/full/system_core.patch"
apply frameworks/native                    "$P/full/frameworks_native.patch"
apply hardware/libhardware                 "$P/full/hardware_libhardware.patch"
apply packages/apps/Settings               "$P/full/packages_apps_Settings.patch"
apply packages/apps/ThemePicker            "$P/full/packages_apps_ThemePicker.patch"
apply packages/apps/WallpaperPicker2       "$P/full/packages_apps_WallpaperPicker2.patch"
apply system/sepolicy                      "$P/full/system_sepolicy.patch"
apply packages/modules/NetworkStack        "$P/full/packages_modules_NetworkStack.patch"
apply hardware/ril                         "$P/full/hardware_ril.patch"
apply hardware/qcom/media                  "$P/full/hardware_qcom_media.patch"
apply packages/apps/Snap                   "$P/full/packages_apps_Snap.patch"
apply system/bt                            "$P/full/system_bt.patch"
apply art                                  "$P/full/art.patch"
apply hardware/qcom-caf/msm8996/display    "$P/full/hardware_qcom-caf_msm8996_display.patch"
apply hardware/qcom-caf/msm8996/media      "$P/full/hardware_qcom-caf_msm8996_media.patch"

echo "all full patches applied"
