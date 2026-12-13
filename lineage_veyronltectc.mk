#
# Copyright (C) 2020-2021 The LineageOS Project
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

# Verify dex during installs and leave profile-guided compilation to the idle job.
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += pm.dexopt.install=verify

# Inherit from those products. Most specific first.
$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)

# Inherit from veyronltectc device
$(call inherit-product, device/samsung/veyronltectc/device.mk)

# Inherit some common Lineage stuff.
$(call inherit-product, vendor/lineage/config/common_full_phone.mk)

# Device identifier. This must come after all inclusions
PRODUCT_DEVICE := veyronltectc
PRODUCT_NAME := lineage_veyronltectc
PRODUCT_BRAND := samsung
PRODUCT_MODEL := SM-W2017
PRODUCT_MANUFACTURER := samsung

PRODUCT_GMS_CLIENTID_BASE := android-samsung

# Keep the public build identity internally consistent with the Android 11
# framework, build number, and signing tags shipped by this product instead of
# overriding BUILD_FINGERPRINT with the stock Android 6.0.1 identity.
PRODUCT_BUILD_PROP_OVERRIDES += \
    PRODUCT_NAME=veyronltectc
