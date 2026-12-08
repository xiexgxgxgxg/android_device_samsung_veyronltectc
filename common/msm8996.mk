#
# Copyright (C) 2016 The CyanogenMod Project
# Copyright (C) 2017-2019 The LineageOS Project
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
# http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#

$(call inherit-product, $(SRC_TARGET_DIR)/product/product_launched_with_m.mk)

# Get non-open-source specific aspects
# vendor blobs are inherited from vendor/samsung/veyronltectc in device.mk

# Overlays
DEVICE_PACKAGE_OVERLAYS += \
    $(LOCAL_PATH)/overlay \
    $(LOCAL_PATH)/overlay-lineage

# Screen density
PRODUCT_AAPT_CONFIG := normal
PRODUCT_AAPT_PREF_CONFIG := xhdpi

# Boot animation
TARGET_SCREEN_HEIGHT := 1920
TARGET_SCREEN_WIDTH := 1080

# Permissions
PRODUCT_COPY_FILES += \
    external/ant-wireless/antradio-library/com.dsi.ant.antradio_library.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/com.dsi.ant.antradio_library.xml \
    frameworks/native/data/etc/android.hardware.audio.low_latency.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.audio.low_latency.xml \
    frameworks/native/data/etc/android.hardware.bluetooth.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.bluetooth.xml \
    frameworks/native/data/etc/android.hardware.bluetooth_le.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.bluetooth_le.xml \
    frameworks/native/data/etc/android.hardware.camera.flash-autofocus.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.camera.flash-autofocus.xml \
    frameworks/native/data/etc/android.hardware.camera.front.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.camera.front.xml \
    frameworks/native/data/etc/android.hardware.camera.full.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.camera.full.xml \
    frameworks/native/data/etc/android.hardware.camera.raw.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.camera.raw.xml \
    frameworks/native/data/etc/android.hardware.fingerprint.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.fingerprint.xml \
    frameworks/native/data/etc/android.hardware.location.gps.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.location.gps.xml \
    frameworks/native/data/etc/android.hardware.opengles.aep.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.opengles.aep.xml \
    frameworks/native/data/etc/android.hardware.sensor.accelerometer.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.accelerometer.xml \
    frameworks/native/data/etc/android.hardware.sensor.compass.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.compass.xml \
    frameworks/native/data/etc/android.hardware.sensor.gyroscope.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.gyroscope.xml \
    frameworks/native/data/etc/android.hardware.sensor.light.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.light.xml \
    frameworks/native/data/etc/android.hardware.sensor.stepcounter.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.stepcounter.xml \
    frameworks/native/data/etc/android.hardware.sensor.stepdetector.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.sensor.stepdetector.xml \
    frameworks/native/data/etc/android.hardware.touchscreen.multitouch.jazzhand.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.touchscreen.multitouch.jazzhand.xml \
    frameworks/native/data/etc/android.hardware.usb.accessory.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.usb.accessory.xml \
    frameworks/native/data/etc/android.hardware.usb.host.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.usb.host.xml \
    frameworks/native/data/etc/android.hardware.vulkan.compute-0.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.vulkan.compute.xml \
    frameworks/native/data/etc/android.hardware.vulkan.level-0.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.vulkan.level.xml \
    frameworks/native/data/etc/android.hardware.vulkan.version-1_1.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.vulkan.version.xml \
    frameworks/native/data/etc/android.hardware.wifi.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.wifi.xml \
    frameworks/native/data/etc/android.hardware.wifi.direct.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.wifi.direct.xml \
    frameworks/native/data/etc/android.hardware.wifi.passpoint.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.wifi.passpoint.xml \
    frameworks/native/data/etc/android.software.freeform_window_management.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.software.freeform_window_management.xml \
    frameworks/native/data/etc/android.software.midi.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.software.midi.xml \
    frameworks/native/data/etc/android.software.sip.voip.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.software.sip.voip.xml \
    frameworks/native/data/etc/android.software.vulkan.deqp.level-2020-03-01.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.software.vulkan.deqp.level.xml \
    frameworks/native/data/etc/handheld_core_hardware.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/handheld_core_hardware.xml

# Additional native libraries
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/public.libraries.txt:$(TARGET_COPY_OUT_VENDOR)/etc/public.libraries.txt

# loggy
PRODUCT_PACKAGES += \
    loggy.sh

# ANT+
PRODUCT_PACKAGES += \
    AntHalService \
    android.hardware.gnss@1.0-service \
    android.hardware.gnss@1.0-impl \
    android.hardware.camera.provider@2.4-service \
    libcamparams_shim \
    libcamparams_shim_sys \
    libcammetadata_legacy \
    libcammetadata_legacy_sys \
    libmmcamera_mutex_shim \
    display_qservice_stub \
    libnh_shim \
    com.dsi.ant.antradio_library

# Audio
PRODUCT_PACKAGES += \
    android.hardware.audio@2.0-impl \
    android.hardware.audio@4.0-impl \
    android.hardware.audio.effect@2.0-impl \
    android.hardware.audio.effect@4.0-impl \
    android.hardware.audio.service \
    android.hardware.soundtrigger@2.0-impl:32 \
    android.hardware.soundtrigger@2.1-impl \
    audio.r_submix.default \
    audio.usb.default \
    libaudioroute \
    libaacwrapper \
    libaudio-resampler \
    libqcompostprocbundle \
    libqcomvisualizer \
    libqcomvoiceprocessing \
    libvolumelistener \
    tinymix \
    libaudioprimary_shim \
    libril_compat_shim

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/audio/audio/audio_policy_configuration.xml:$(TARGET_COPY_OUT_VENDOR)/etc/audio/audio_policy_configuration.xml \
    $(LOCAL_PATH)/audio/audio_effects.xml:$(TARGET_COPY_OUT_VENDOR)/etc/audio_effects.xml \
    $(LOCAL_PATH)/audio/audio_tuning_mixer.txt:$(TARGET_COPY_OUT_VENDOR)/etc/audio_tuning_mixer.txt \
    $(LOCAL_PATH)/audio/audio_output_policy.conf:$(TARGET_COPY_OUT_VENDOR)/etc/audio_output_policy.conf \
    $(LOCAL_PATH)/audio/audio_platform_info.xml:$(TARGET_COPY_OUT_VENDOR)/etc/audio_platform_info.xml \
    $(LOCAL_PATH)/audio/audio_policy_configuration.xml:$(TARGET_COPY_OUT_VENDOR)/etc/audio_policy_configuration.xml \
    $(LOCAL_PATH)/audio/mixer_paths_tasha.xml:$(TARGET_COPY_OUT_VENDOR)/etc/mixer_paths_tasha.xml \
    $(LOCAL_PATH)/audio/mixer_paths_tasha.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/mixer_paths.xml \
    $(LOCAL_PATH)/audio/mixer_paths_tasha.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/mixer_paths_tasha.xml

# The 6.0.1 audio HAL loads the ACDB calibration from /etc/*.acdb (the
# libacdbloader default path is "etc/").  Without these files the loader
# stays uninitialised, q6asm_send_cal() gets a NULL block and the DSP runs
# with default tuning (slow stream start, no speaker protection).
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/audio/acdb/Global_cal.acdb:$(TARGET_COPY_OUT_SYSTEM)/etc/Global_cal.acdb \
    $(LOCAL_PATH)/audio/acdb/General_cal.acdb:$(TARGET_COPY_OUT_SYSTEM)/etc/General_cal.acdb \
    $(LOCAL_PATH)/audio/acdb/Speaker_cal.acdb:$(TARGET_COPY_OUT_SYSTEM)/etc/Speaker_cal.acdb \
    $(LOCAL_PATH)/audio/acdb/Handset_cal.acdb:$(TARGET_COPY_OUT_SYSTEM)/etc/Handset_cal.acdb \
    $(LOCAL_PATH)/audio/acdb/Headset_cal.acdb:$(TARGET_COPY_OUT_SYSTEM)/etc/Headset_cal.acdb \
    $(LOCAL_PATH)/audio/acdb/Hdmi_cal.acdb:$(TARGET_COPY_OUT_SYSTEM)/etc/Hdmi_cal.acdb \
    $(LOCAL_PATH)/audio/acdb/Bluetooth_cal.acdb:$(TARGET_COPY_OUT_SYSTEM)/etc/Bluetooth_cal.acdb

PRODUCT_COPY_FILES += \
    frameworks/av/services/audiopolicy/config/a2dp_audio_policy_configuration.xml:$(TARGET_COPY_OUT_VENDOR)/etc/a2dp_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/audio_policy_volumes.xml:$(TARGET_COPY_OUT_VENDOR)/etc/audio_policy_volumes.xml \
    frameworks/av/services/audiopolicy/config/bluetooth_audio_policy_configuration.xml:$(TARGET_COPY_OUT_VENDOR)/etc/bluetooth_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/default_volume_tables.xml:$(TARGET_COPY_OUT_VENDOR)/etc/default_volume_tables.xml \
    frameworks/av/services/audiopolicy/config/r_submix_audio_policy_configuration.xml:$(TARGET_COPY_OUT_VENDOR)/etc/r_submix_audio_policy_configuration.xml \
    frameworks/av/services/audiopolicy/config/usb_audio_policy_configuration.xml:$(TARGET_COPY_OUT_VENDOR)/etc/usb_audio_policy_configuration.xml

# Bluetooth
PRODUCT_PACKAGES += \
    android.hardware.bluetooth@1.0-impl:64 \
    android.hardware.bluetooth@1.0-service \
    libbt-vendor

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/bluetooth/bt_vendor.conf:$(TARGET_COPY_OUT_SYSTEM)/etc/bluetooth/bt_vendor.conf

# Camera
PRODUCT_PACKAGES += \
    android.frameworks.displayservice@1.0 \
    android.hardware.camera.provider@2.4-impl:32 \
    libshims_cameraclient \
    Snap

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/camera/msm8996_camera.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/msm8996_camera.xml \
    $(LOCAL_PATH)/camera/msm8996_camera_veyron.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/msm8996_camera_veyron.xml \
    $(LOCAL_PATH)/camera/C12QL_s5k2l1sx_chromatix.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/C12QL_s5k2l1sx_chromatix.xml \
    $(LOCAL_PATH)/camera/C12QS_imx260_chromatix.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/C12QS_imx260_chromatix.xml \
    $(LOCAL_PATH)/camera/s5k4e6xx_cc_chromatix.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/s5k4e6xx_cc_chromatix.xml \
    $(LOCAL_PATH)/camera/s5k2p2xx_chromatix.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/s5k2p2xx_chromatix.xml \
    $(LOCAL_PATH)/camera/D12QL_s5k2l1sx_chromatix.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/D12QL_s5k2l1sx_chromatix.xml \
    $(LOCAL_PATH)/camera/s5k4e6xx_chromatix.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/s5k4e6xx_chromatix.xml \
    $(LOCAL_PATH)/camera/D12QS_imx260_chromatix.xml:$(TARGET_COPY_OUT_VENDOR)/etc/firmware/D12QS_imx260_chromatix.xml

# Charger
PRODUCT_PACKAGES += \
    libsuspend

# Connectivity Engine support (CNE)
PRODUCT_PACKAGES += \
    libcnefeatureconfig

# CryptfsHW
PRODUCT_PACKAGES += \
    vendor.qti.hardware.cryptfshw@1.0-service-qti.qsee

# Display
PRODUCT_PACKAGES += \
    android.hardware.graphics.allocator@2.0-impl \
    android.hardware.graphics.allocator@2.0-service \
    android.hardware.graphics.composer@2.1-impl \
    android.hardware.graphics.composer@2.1-service \
    android.hardware.graphics.mapper@2.0-impl \
    android.hardware.memtrack@1.0-impl \
    android.hardware.memtrack@1.0-service \
    copybit.msm8996 \
    gralloc.msm8996 \
    hwcomposer.msm8996 \
    memtrack.msm8996 \
    libdisplayconfig \
    liboverlay \
    libqdMetaData.system \
    libtinyxml

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/display/hdr_tm_config.xml:$(TARGET_COPY_OUT_VENDOR)/etc/hdr_tm_config.xml \
    $(LOCAL_PATH)/display/qdcm_calib_data_ss_dsi_panel_ANA38401_AMS968HH01_QXGA.xml:$(TARGET_COPY_OUT_VENDOR)/etc/qdcm_calib_data_ss_dsi_panel_ANA38401_AMS968HH01_QXGA.xml

# Doze mode
PRODUCT_PACKAGES += \
    SamsungDoze

# DRM
PRODUCT_PACKAGES += \
    android.hardware.drm@1.0-impl:32 \
    android.hardware.drm@1.0-service \
    android.hardware.drm@1.3-service.clearkey

# FastCharge
PRODUCT_PACKAGES += \
    vendor.lineage.fastcharge@1.0-service.samsung

# Fingerprint
PRODUCT_PACKAGES += \
    android.hardware.biometrics.fingerprint@2.1-service.samsung \
    libbauthtzcommon_shim

# FlipFlap
PRODUCT_PACKAGES += \
    FlipFlap

# For config.fs
PRODUCT_PACKAGES += \
    fs_config_files

# Gatekeeper
PRODUCT_PACKAGES += \
    android.hardware.gatekeeper@1.0-impl:64 \
    android.hardware.gatekeeper@1.0-service

# Healthd
PRODUCT_PACKAGES += \
    android.hardware.health@2.1-impl \
    android.hardware.health@2.1-impl.recovery \
    android.hardware.health@2.1-service

# HIDL
# This device has no vendor partition and the 6.0.1 blobs only implement the
# older HAL versions (audio@4.0, mapper@2.0), so the Android 11 compatibility
# matrix cannot be satisfied. VINTF is not consulted at runtime without
# Treble, so skip the build-time check.
PRODUCT_ENFORCE_VINTF_MANIFEST := false

PRODUCT_PACKAGES += \
    android.hidl.base@1.0 \
    android.hidl.base@1.0.vendor \
    android.hidl.manager@1.0 \
    android.hidl.manager@1.0.vendor \
    libhidltransport \
    libhidltransport.vendor \
    libhwbinder \
    libhwbinder.vendor

# IPC router config
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/sec_config:$(TARGET_COPY_OUT_VENDOR)/etc/sec_config

# IRQ
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/msm_irqbalance.conf:$(TARGET_COPY_OUT_VENDOR)/etc/msm_irqbalance.conf

# Keylayout
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/keylayout/qpnp_pon.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/qpnp_pon.kl \
    $(LOCAL_PATH)/keylayout/veyronlte_3x4-keypad.kl:$(TARGET_COPY_OUT_VENDOR)/usr/keylayout/veyronlte_3x4-keypad.kl \
    $(LOCAL_PATH)/keylayout/gpio-keys.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/gpio-keys.kl \
    $(LOCAL_PATH)/keylayout/sec_touchkey.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/sec_touchkey.kl \
    $(LOCAL_PATH)/keylayout/synaptics_dsx.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/synaptics_dsx.kl \
    $(LOCAL_PATH)/keylayout/Vendor_04e8_Product_7021.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/Vendor_04e8_Product_7021.kl \
    $(LOCAL_PATH)/keylayout/Vendor_04e8_Product_a000.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/Vendor_04e8_Product_a000.kl \
    $(LOCAL_PATH)/keylayout/Vendor_04e8_Product_a005.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/Vendor_04e8_Product_a005.kl \
    $(LOCAL_PATH)/keylayout/Vendor_04e8_Product_a006.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/Vendor_04e8_Product_a006.kl \
    $(LOCAL_PATH)/keylayout/Vendor_04e8_Product_a009.kl:$(TARGET_COPY_OUT_SYSTEM)/usr/keylayout/Vendor_04e8_Product_a009.kl \
    $(LOCAL_PATH)/idc/sec_e-pen.idc:$(TARGET_COPY_OUT_VENDOR)/usr/idc/sec_e-pen.idc

# Keymaster
PRODUCT_PACKAGES += \
    android.hardware.keymaster@3.0-impl.msm8996:64 \
    android.hardware.keymaster@3.0-service.msm8996

# Lights
PRODUCT_PACKAGES += \
    android.hardware.light@2.0-service.msm8996 \
    lights.msm8996

# LiveDisplay
PRODUCT_PACKAGES += \
    vendor.lineage.livedisplay@2.0-service.msm8996

# Media
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/media_codecs.xml:$(TARGET_COPY_OUT_VENDOR)/etc/media_codecs.xml \
    $(LOCAL_PATH)/configs/media_codecs_performance.xml:$(TARGET_COPY_OUT_VENDOR)/etc/media_codecs_performance.xml \
    $(LOCAL_PATH)/configs/media_profiles_V1_0.xml:$(TARGET_COPY_OUT_VENDOR)/etc/media_profiles_V1_0.xml

PRODUCT_COPY_FILES += \
    frameworks/av/media/libstagefright/data/media_codecs_google_audio.xml:$(TARGET_COPY_OUT_VENDOR)/etc/media_codecs_google_audio.xml \
    frameworks/av/media/libstagefright/data/media_codecs_google_telephony.xml:$(TARGET_COPY_OUT_VENDOR)/etc/media_codecs_google_telephony.xml \
    frameworks/av/media/libstagefright/data/media_codecs_google_video.xml:$(TARGET_COPY_OUT_VENDOR)/etc/media_codecs_google_video.xml

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/seccomp/mediacodec.policy:$(TARGET_COPY_OUT_VENDOR)/etc/seccomp_policy/mediacodec.policy \
    $(LOCAL_PATH)/seccomp/mediaextractor.policy:$(TARGET_COPY_OUT_VENDOR)/etc/seccomp_policy/mediaextractor.policy

# Net
PRODUCT_PACKAGES += \
    android.system.net.netd@1.0 \
    libandroid_net \
    netutils-wrapper-1.0

# OMX
# Software AVC encoder with the W2017 green-row fix (see
# frameworks/av/media/codec2/components/avc/C2SoftAvcEnc.cpp).  The codec2
# libraries live in the media.swcodec APEX, so ship a copy in /vendor and
# bind-mount it over the APEX file in init.samsung.rc.
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/prebuilt/lib64/libcodec2_soft_avcenc.so:$(TARGET_COPY_OUT_VENDOR)/lib64/libcodec2_soft_avcenc.so

PRODUCT_PACKAGES += \
    libc2dcolorconvert \
    libextmedia_jni \
    libOmxAacEnc \
    libOmxAmrEnc \
    libOmxCore \
    libOmxEvrcEnc \
    libOmxG711Enc \
    libOmxQcelp13Enc \
    libOmxVdec \
    libOmxVenc \
    libstagefrighthw

# Power
PRODUCT_PACKAGES += \
    android.hardware.power-service-qti \
    vendor.qti.hardware.perf@1.0

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/powerhint.xml:$(TARGET_COPY_OUT_VENDOR)/etc/powerhint.xml

# Qualcomm
PRODUCT_PACKAGES += \
    libqti_vndfwk_detect

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/configs/privapp-permissions-qti.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/permissions/privapp-permissions-qti.xml \
    $(LOCAL_PATH)/configs/qti_whitelist.xml:$(TARGET_COPY_OUT_SYSTEM_EXT)/etc/sysconfig/qti_whitelist.xml

PRODUCT_DEFAULT_PROPERTY_OVERRIDES += \
    ro.vendor.qti.va_aosp.support=1

# QMI
PRODUCT_PACKAGES += \
    libjson

# RCS
PRODUCT_PACKAGES += \
    rcs_service_aidl \
    rcs_service_aidl.xml \
    rcs_service_api \
    rcs_service_api.xml

# Device init scripts
PRODUCT_PACKAGES += \
    fstab.qcom \
    fstab.qcom.first_stage \
    init.class_main.sh \
    init.qcom.early_boot.sh \
    init.qcom.post_boot.sh \
    init.qcom.power.rc \
    init.qcom.rc \
    init.qcom.sensors.sh \
    init.qcom.sh \
    init.qcom.usb.rc \
    init.qcom.usb.sh \
    init.usb.configfs.rc \
    init.samsung.rc \
    init.target.rc \
    ueventd.qcom.rc \
    wifi_sec.rc \
    wifiloader \
    w2017-keypad-backlight \
    camera_stack_reset.sh

# Recovery
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/recovery/root/init.recovery.qcom.rc:root/init.recovery.qcom.rc

# RenderScript
PRODUCT_PACKAGES += \
    android.hardware.renderscript@1.0-impl

# Seccomp policy
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/seccomp/mediacodec.policy:$(TARGET_COPY_OUT_VENDOR)/etc/seccomp_policy/mediacodec.policy \
    $(LOCAL_PATH)/seccomp/mediaextractor.policy:$(TARGET_COPY_OUT_VENDOR)/etc/seccomp_policy/mediaextractor.policy

# Sensors
PRODUCT_PACKAGES += \
    android.hardware.sensors@1.0-impl \
    android.hardware.sensors@1.0-service

# Soong namespaces
PRODUCT_SOONG_NAMESPACES += \
    $(LOCAL_PATH) \
    hardware/samsung

# Telephony
PRODUCT_PACKAGES += \
    ims-ext-common \
    ims_ext_common.xml \
    qti-telephony-hidl-wrapper \
    qti_telephony_hidl_wrapper.xml \
    qti-telephony-utils \
    qti_telephony_utils.xml \
    telephony-ext

PRODUCT_BOOT_JARS += \
    telephony-ext

# Tethering
PRODUCT_PACKAGES += \
    TetheringConfigOverlay

# Thermal
PRODUCT_PACKAGES += \
    android.hardware.thermal@1.0-impl \
    android.hardware.thermal@1.0-service \
    thermal.msm8996

# TextClassifier
PRODUCT_PACKAGES += \
    textclassifier.bundle1

# Touch
PRODUCT_PACKAGES += \
    vendor.lineage.touch@1.0-service.msm8996

# Trust HAL
PRODUCT_PACKAGES += \
    vendor.lineage.trust@1.0-service

# USB
PRODUCT_PACKAGES += \
    android.hardware.usb@1.0-service.basic

# Vibrator
PRODUCT_PACKAGES += \
    android.hardware.vibrator@1.0-impl \
    android.hardware.vibrator@1.0-service

# VNDK
PRODUCT_PACKAGES += \
    vndk-sp

PRODUCT_COPY_FILES += \
    prebuilts/vndk/v29/arm64/arch-arm64-armv8-a/shared/vndk-sp/libcutils.so:$(TARGET_COPY_OUT_SYSTEM_EXT)/lib64/libcutils-v29.so \
    prebuilts/vndk/v28/arm64/arch-arm-armv8-a/shared/vndk-core/libprotobuf-cpp-lite.so:$(TARGET_COPY_OUT_VENDOR)/lib/libprotobuf-cpp-lite-v28.so \
    prebuilts/vndk/v28/arm64/arch-arm64-armv8-a/shared/vndk-core/libprotobuf-cpp-full.so:$(TARGET_COPY_OUT_VENDOR)/lib64/libprotobuf-cpp-full-v28.so

# WiFi
PRODUCT_PACKAGES += \
    macloader \
    hostapd \
    wificond \
    wifilogd \
    wlutil \
    libwpa_client \
    TetheringConfigOverlay \
    wpa_supplicant \
    wpa_supplicant.conf \
    android.hardware.wifi@1.0 \
    android.hardware.wifi@1.0-impl \
    android.hardware.wifi@1.0-service

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/wifi/p2p_supplicant_overlay.conf:$(TARGET_COPY_OUT_VENDOR)/etc/wifi/p2p_supplicant_overlay.conf \
    $(LOCAL_PATH)/wifi/wpa_supplicant_overlay.conf:$(TARGET_COPY_OUT_VENDOR)/etc/wifi/wpa_supplicant_overlay.conf \
    $(LOCAL_PATH)/wifi/WCNSS_qcom_cfg.ini:$(TARGET_COPY_OUT_VENDOR)/etc/wifi/WCNSS_qcom_cfg.ini

# ADB
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += \
    persist.sys.usb.config=adb \
    ro.adb.secure=0 \
    ro.secure=0


# system_ext apps such as Settings are not preopted into the system image.
# Use speed for on-device dexopt so their first cold start is native code,
# not the interpreter (see the JIT single-view workaround in art/).
PRODUCT_DEX_PREOPT_DEFAULT_COMPILER_FILTER := speed

# Off-mode charging (LPM).
# Samsung's 6.0.1 lpm + its private libs/assets; the AOSP charger binary is a
# different, much simpler UI.  liblpmcompat supplies the android_memset16/32
# symbols that the 6.0.1 libpixelflinger still needs (see lpmcompat/).
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/prebuilt/lpm/bin/lpm:$(TARGET_COPY_OUT_SYSTEM)/bin/lpm \
    $(LOCAL_PATH)/prebuilt/lpm/lib64/libmaet.so:$(TARGET_COPY_OUT_SYSTEM)/lib64/libmaet.so \
    $(LOCAL_PATH)/prebuilt/lpm/lib64/libsxqk_skia.so:$(TARGET_COPY_OUT_SYSTEM)/lib64/libsxqk_skia.so \
    $(LOCAL_PATH)/prebuilt/lpm/lib64/libsxqk.so:$(TARGET_COPY_OUT_SYSTEM)/lib64/libsxqk.so \
    $(LOCAL_PATH)/prebuilt/lpm/lib64/libpixelflinger.so:$(TARGET_COPY_OUT_SYSTEM)/lib64/libpixelflinger.so \
    $(LOCAL_PATH)/prebuilt/lpm/media/afc_logo.spi:$(TARGET_COPY_OUT_SYSTEM)/media/afc_logo.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/affordance_glow.spi:$(TARGET_COPY_OUT_SYSTEM)/media/affordance_glow.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/affordance_glow_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/affordance_glow_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/battery_cover.spi:$(TARGET_COPY_OUT_SYSTEM)/media/battery_cover.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/battery_error.spi:$(TARGET_COPY_OUT_SYSTEM)/media/battery_error.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/battery_low.spi:$(TARGET_COPY_OUT_SYSTEM)/media/battery_low.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/battery_temperature_error.spi:$(TARGET_COPY_OUT_SYSTEM)/media/battery_temperature_error.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/battery_temperature_limit.spi:$(TARGET_COPY_OUT_SYSTEM)/media/battery_temperature_limit.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/dock_error.spi:$(TARGET_COPY_OUT_SYSTEM)/media/dock_error.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/incompatible_charger.spi:$(TARGET_COPY_OUT_SYSTEM)/media/incompatible_charger.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/lcd_density.txt:$(TARGET_COPY_OUT_SYSTEM)/media/lcd_density.txt \
    $(LOCAL_PATH)/prebuilt/lpm/media/percentage.spi:$(TARGET_COPY_OUT_SYSTEM)/media/percentage.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_A1.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_A1.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_A1_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_A1_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_A2.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_A2.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_A2_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_A2_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_B1.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_B1.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_B1_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_B1_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_B2.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_B2.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_B2_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_B2_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C1.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C1.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C1_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C1_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C2.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C2.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C2_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C2_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C3.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C3.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C3_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C3_afc.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C4.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C4.spi \
    $(LOCAL_PATH)/prebuilt/lpm/media/wireless_C4_afc.spi:$(TARGET_COPY_OUT_SYSTEM)/media/wireless_C4_afc.spi

PRODUCT_PACKAGES += liblpmcompat

# Location / GNSS configuration (stock 6.0.1 /vendor/etc).  The legacy loc_eng
# HAL reads these from /vendor/etc; without them XTRA/SUPL/izat settings fall
# back to defaults and A-GPS assistance is not configured.
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/prebuilt/etc/loc/gps.conf:$(TARGET_COPY_OUT_VENDOR)/etc/gps.conf \
    $(LOCAL_PATH)/prebuilt/etc/loc/flp.conf:$(TARGET_COPY_OUT_VENDOR)/etc/flp.conf \
    $(LOCAL_PATH)/prebuilt/etc/loc/izat.conf:$(TARGET_COPY_OUT_VENDOR)/etc/izat.conf \
    $(LOCAL_PATH)/prebuilt/etc/loc/sap.conf:$(TARGET_COPY_OUT_VENDOR)/etc/sap.conf \
    $(LOCAL_PATH)/prebuilt/etc/loc/sapa_feature.xml:$(TARGET_COPY_OUT_VENDOR)/etc/sapa_feature.xml \
    $(LOCAL_PATH)/prebuilt/etc/loc/plb_net_adaptation_config.xml:$(TARGET_COPY_OUT_VENDOR)/etc/plb_net_adaptation_config.xml

# Offline network location provider (NLP) from the stock ROM.  Without it the
# AOSP build has no network provider at all, so indoor/cell-based location does
# not work (GNSS needs a sky view).  The APK is a 6.0.1 priv-app: it needs the
# INSTALL_LOCATION_PROVIDER whitelist entry, and its runtime permissions have to
# be granted at first boot through default-permissions (its Baidu SDK refuses to
# locate without READ_PHONE_STATE + storage + fine/coarse location).
PRODUCT_PACKAGES += OfflineNetworkLocation_Baidu

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/prebuilt/etc/permissions/privapp-permissions-baidu-nlp.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/privapp-permissions-baidu-nlp.xml \
    $(LOCAL_PATH)/prebuilt/etc/default-permissions/baidu-nlp.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/default-permissions/baidu-nlp.xml

# Ringtones from the stock ROM, shipped as uncompressed WAV to avoid the
# ~2 s MediaPlayer/ogg prepare latency on ringtone preview.  The AOSP ogg
# copies are dropped by patch 0032 so the picker lists each sound once.
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ANDROMEDA.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/ANDROMEDA.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Andromeda.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Andromeda.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Aquila.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Aquila.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/ArgoNavis.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/ArgoNavis.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Atria.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Atria.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/BOOTES.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/BOOTES.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Backroad.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Backroad.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/BeatPlucker.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/BeatPlucker.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/BentleyDubs.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/BentleyDubs.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Big_Easy.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Big_Easy.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/BirdLoop.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/BirdLoop.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Bollywood.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Bollywood.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/BussaMove.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/BussaMove.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/CANISMAJOR.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/CANISMAJOR.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/CASSIOPEIA.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/CASSIOPEIA.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Cairo.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Cairo.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Calypso_Steel.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Calypso_Steel.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/CanisMajor.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/CanisMajor.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/CaribbeanIce.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/CaribbeanIce.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Carina.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Carina.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Centaurus.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Centaurus.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Champagne_Edition.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Champagne_Edition.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Club_Cubano.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Club_Cubano.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/CrayonRock.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/CrayonRock.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/CrazyDream.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/CrazyDream.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/CurveBall.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/CurveBall.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Cygnus.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Cygnus.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/DancinFool.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/DancinFool.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Ding.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Ding.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/DonMessWivIt.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/DonMessWivIt.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Draco.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Draco.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/DreamTheme.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/DreamTheme.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Eastern_Sky.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Eastern_Sky.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Enter_the_Nexus.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Enter_the_Nexus.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/Eridani.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Eridani.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/EtherShake.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/EtherShake.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/FreeFlight.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/FreeFlight.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/FriendlyGhost.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/FriendlyGhost.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Funk_Yall.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Funk_Yall.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/GameOverGuitar.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/GameOverGuitar.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Gimme_Mo_Town.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Gimme_Mo_Town.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Girtab.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Girtab.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Glacial_Groove.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Glacial_Groove.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Growl.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Growl.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/HalfwayHome.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/HalfwayHome.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Hydra.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Hydra.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/InsertCoin.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/InsertCoin.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Kuma.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Kuma.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/LoopyLounge.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/LoopyLounge.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/LoveFlute.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/LoveFlute.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/Lyra.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Lyra.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Machina.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Machina.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/MidEvilJaunt.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/MidEvilJaunt.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/MildlyAlarming.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/MildlyAlarming.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Nairobi.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Nairobi.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Nassau.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Nassau.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/NewPlayer.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/NewPlayer.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/No_Limits.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/No_Limits.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Noises1.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Noises1.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Noises2.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Noises2.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Noises3.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Noises3.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/OrganDub.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/OrganDub.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Orion.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Orion.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/PERSEUS.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/PERSEUS.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Paradise_Island.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Paradise_Island.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Pegasus.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Pegasus.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Perseus.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Perseus.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Playa.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Playa.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Pyxis.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Pyxis.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Rasalas.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Rasalas.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Revelation.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Revelation.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Rigel.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Rigel.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/Ring_Classic_02.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Ring_Classic_02.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/Ring_Digital_02.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Ring_Digital_02.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/Ring_Synth_02.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Ring_Synth_02.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/Ring_Synth_04.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Ring_Synth_04.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Road_Trip.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Road_Trip.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/RomancingTheTone.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/RomancingTheTone.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Safari.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Safari.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Savannah.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Savannah.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Scarabaeus.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Scarabaeus.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Sceptrum.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Sceptrum.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Seville.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Seville.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Shes_All_That.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Shes_All_That.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/SilkyWay.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/SilkyWay.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/SitarVsSitar.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/SitarVsSitar.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Solarium.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Solarium.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/SpringyJalopy.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/SpringyJalopy.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Steppin_Out.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Steppin_Out.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Terminated.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Terminated.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/Testudo.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Testudo.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Themos.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Themos.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Third_Eye.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Third_Eye.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/Thunderfoot.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Thunderfoot.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/TwirlAway.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/TwirlAway.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/URSAMINOR.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/URSAMINOR.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/UrsaMinor.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/UrsaMinor.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/VeryAlarmed.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/VeryAlarmed.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/Vespa.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Vespa.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/newwavelabs/World.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/World.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/ogg/Zeta.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Zeta.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/hydra.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/hydra.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Atria.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Atria.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Atria_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Atria_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Callisto.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Callisto.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Callisto_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Callisto_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Dione.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Dione.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Dione_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Dione_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Ganymede.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Ganymede.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Ganymede_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Ganymede_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Luna.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Luna.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Luna_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Luna_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Oberon.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Oberon.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Oberon_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Oberon_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Phobos.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Phobos.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Phobos_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Phobos_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Pyxis.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Pyxis.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Pyxis_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Pyxis_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Sedna.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Sedna.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Sedna_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Sedna_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Titania.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Titania.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Titania_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Titania_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Triton.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Triton.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Triton_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Triton_48k.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Umbriel.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Umbriel.wav \
    $(LOCAL_PATH)/prebuilt/media/audio/ringtones/material/ogg/Umbriel_48k.wav:$(TARGET_COPY_OUT_PRODUCT)/media/audio/ringtones/Umbriel_48k.wav

# The Play Store GMS in /data declares signature|privileged permissions that the
# system server validates at boot; keep the matching whitelist in the system
# image so a fresh ROM install still boots.
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/permissions/privapp-permissions-gms.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/privapp-permissions-gms.xml
