#
# Copyright (C) 2020-2021 The LineageOS Project
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
#

# Get non-open-source specific aspects
$(call inherit-product, vendor/samsung/veyronltectc/veyronltectc-vendor.mk)

# Only the W2017 Settings build has the corresponding fragment.
ifeq ($(TARGET_PRODUCT),lineage_veyronltectc)
DEVICE_PACKAGE_OVERLAYS += $(LOCAL_PATH)/watch-settings/overlay
endif

# Local overlays
DEVICE_PACKAGE_OVERLAYS += \
    $(LOCAL_PATH)/overlay

# Device init scripts
PRODUCT_PACKAGES += \
    init.veyronltectc.rc \
    init.rilchip.rc \
    init.rilcommon.rc \
    init.vendor.rilchip.rc \
    init.vendor.rilcommon.rc \
    fix_sale_code.sh

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/rootdir/etc/init.w2017.drm.rc:$(TARGET_COPY_OUT_VENDOR)/etc/init/init.w2017.drm.rc

# IPA
PRODUCT_PACKAGES += \
    ipacm \
    IPACM_cfg.xml

# Permissions
PRODUCT_COPY_FILES += \
    frameworks/native/data/etc/android.hardware.telephony.cdma.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.telephony.cdma.xml \
    frameworks/native/data/etc/android.hardware.telephony.gsm.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.telephony.gsm.xml \
    frameworks/native/data/etc/android.hardware.telephony.ims.xml:$(TARGET_COPY_OUT_VENDOR)/etc/permissions/android.hardware.telephony.ims.xml

# Samsung folder feature flags, used by PhoneWindowManager to enable the
# outer-panel premium watch and by other folder-aware apps.
PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/common/configs/com.sec.feature.folder_type.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/com.sec.feature.folder_type.xml \
    $(LOCAL_PATH)/common/configs/com.sec.feature.dual_lcd.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/com.sec.feature.dual_lcd.xml


# Cover clock shown on the outer panel when the folder lid is closed
PRODUCT_PACKAGES += \
    CoverClock

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/common/configs/privapp-permissions-coverclock.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/privapp-permissions-coverclock.xml

# IMS: Android 11 ImsService with an in-tree SIP/IMS stack (packages/apps/PhhIms),
# plus the minimal CSC that makes sec-ril load the IMS modem configuration.
PRODUCT_PACKAGES += \
    PhhIms

PRODUCT_COPY_FILES += \
    $(LOCAL_PATH)/common/configs/privapp-permissions-phhims.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/privapp-permissions-phhims.xml \
    $(LOCAL_PATH)/common/csc/others.xml:$(TARGET_COPY_OUT_SYSTEM)/csc/others.xml \
    $(LOCAL_PATH)/common/csc/customer.xml:$(TARGET_COPY_OUT_SYSTEM)/csc/customer.xml

# RIL
PRODUCT_PACKAGES += \
    android.hardware.radio@1.4 \
    android.hardware.radio.config@1.1 \
    android.hardware.radio.deprecated@1.0 \
    android.hardware.secure_element@1.0 \
    librmnetctl \
    libxml2 \
    libprotobuf-cpp-full

# Inherit from the inlined msm8996 common makefile
$(call inherit-product, $(LOCAL_PATH)/common/msm8996.mk)
