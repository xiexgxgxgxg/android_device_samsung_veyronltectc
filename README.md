# LineageOS 18.1 device tree — Samsung W2017 (SM-W2017 / veyronlte CTC)

> **STATUS: 2026-11-18 历史快照** — 当时只有显示/输入可用；相机、传感器、LPM、
> GNSS/网络定位、SELinux 整改等后续进展见 `patches/` 里对应的 patch 说明
> （`patches/README.md`）。
>
> The eng build boots to the LineageOS setup wizard on the phone: both panels
> light up with the correct orientation, the folder hall switches between
> them, touch works and adb is up over USB. Audio, Wi-Fi, Bluetooth, camera,
> RIL/baseband, fingerprint, GNSS, the T9 keypad mapping, the screen-on
> brightness and an occasional soft reboot are still open.
>
> Everything that had to change outside this device tree is kept as a patch
> under `patches/`; `patches/README.md` is the per-patch record (symptom / root
> cause / evidence / apply command).  This repository deliberately keeps no
> separate issue list or hand-off document.
>
> Boot-critical pieces that came out of that analysis:
>
> * the stock 6.0.1 SDM blobs were dropped — their C++ ABI does not match the
>   Android 11 display HAL built from source here;
> * the kernel's `mdp/caps` file now reports the pipe list the A11 SDM parses
>   (it used to make SDM believe the MDP had zero pipes);
> * the a530 GPU firmware and the Oreo-era Adreno userspace driver (from a
>   Xiaomi Note 2 MIUI 11 image) are in the vendor tree;
> * `ro.surface_flinger.primary_display_orientation=ORIENTATION_180`
>   (both panels are mounted upside down);
> * `dalvik.vm.usejit=false` (ART's JIT cache flush crashes zygote on this
>   kernel).
>
> NOTE: as committed, `system_server` still blocks on
> `android.hardware.gnss@1.0::IGnss/default` because the VINTF manifest
> declares it and nothing provides it; adding
> `android.hardware.gnss@1.0-service` (the AOSP wrapper around the legacy
> `gps.default.so` that the blob set already ships) is the next change.

## ⚠ This device tree patches the LineageOS source tree

This is **not** a self-contained device tree: building it **modifies the
LineageOS/AOSP source projects**, because the files under `patches/` are applied
to the checkouts before the build.

* Mechanism: `patches/apply-patches.sh` (apply once per fresh tree, before
  `source build-rom.sh` / `m`); the patches are the only record of these
  changes, the AOSP checkouts themselves are expected to stay pristine.
* Projects touched by `patches/` (39 patches as of 2026-11-30):
  `hardware/interfaces`, `system/netd`, `system/libhidl`,
  `external/wpa_supplicant_8`, `frameworks/opt/telephony`, `vendor/apn`,
  `frameworks/base`, `frameworks/av`, `frameworks/native`, `system/core`,
  `hardware/libhardware`, `packages/apps/Gallery2`,
  `packages/apps/Settings`, `packages/apps/ThemePicker` and
  `packages/apps/WallpaperPicker2`.
* A fresh `repo sync` **without** running the script will either fail to build
  or produce a non-working image (Wi‑Fi/Bluetooth HAL, RIL, camera, audio,
  ringtones, GNSS and the 3.18 capability/`sdcardfs` workarounds all depend on
  it).
* Read `patches/README.md` for what each patch does and why; review the patch
  set together with this device tree, not with the upstream projects.

## Device

| | |
|---|---|
| Model | SM-W2017 (心系天下 W2017, China Telecom / CTC) |
| SoC | Qualcomm Snapdragon 820 (msm8996), Adreno 530 |
| RAM / storage | 4 GB / 64 GB |
| Stock OS | Android 6.0.1 (builds `W2017KEU1APJ7` … `W2017KEU1ARG1`) |
| Samsung codename | `veyronlte` (`veyronlte_ctc` defconfig) |
| Lineage device name | `veyronltectc` |
| Display | dual 4.2" 1080x1920 AMOLED, switched in-kernel |
| Input | T9 keypad + touch, folder hall sensor |

### Why this device is unusual

* **Two panels, one DSI.** The stock kernel selects the active panel with
  `samsung,mdss_dsi_lcd_sel_gpio = <&tlmm 1 0>` plus a 500 ms flip delay, driven
  by the folder hall IC (`folder_hall`, PM8994 GPIO 7). Display switching happens
  entirely in `drivers/video/msm/mdss/` — Android's display stack never sees it.
* **Physical keypad.** A stock keylayout/keychars dump is required for the keypad
  to work.
* **China-only firmware.** No Treble, no vendor partition, blobs are 6.0.1-era.

## Provenance and layout

* Structure: `ivanmeler/android_device_samsung_heroqlte` (`lineage-18.1`)
* The shared msm8996 configs are **inlined under `common/`** — this tree needs no
  external `device/samsung/msm8996-common` repo.
* Kernel: dedicated fork of the Samsung W2017 source
  (`android_kernel_samsung_veyronltectc`, `lineage-18.1`,
  `veyronlte_ctc_defconfig`, Linux 3.18.140). It must stay dedicated: the stock
  W2017 kernel is the only one that carries the dual-panel switch logic
  (`drivers/video/msm/mdss/`, `samsung,mdss_dsi_lcd_sel_gpio`,
  `folder_hall`), and no upstream msm8996 kernel has it.
* Vendor: `android_vendor_samsung_veyronltectc` (standalone, no common vendor repo).
* `hardware/samsung` is required: the common config sets
  `BOARD_CUSTOM_BOOTIMG_MK := hardware/samsung/mkbootimg.mk`, and the product
  pulls `macloader` and the Samsung RIL helpers from it.

## What works

* `lunch lineage_veyronltectc-eng && m` completes: `system.img` (1.7 GiB),
  `boot.img` (with the 3.18.140 kernel and the four veyron DTBs), `dt.img`,
  `recovery.img`.
* `m bacon` produces `lineage-18.1-*-UNOFFICIAL-veyronltectc.zip`, signed with
  the device keys in `vendor/lineage-priv/keys` (see "Signing keys" below).
* The tree matches the hardware that was read back from the phone in TWRP:
  partition sizes, 1080x1920 panels, keypad/touch input, BCM4358 Wi-Fi.
* The ROM boots and runs with SELinux **enforcing**: telephony (LTE data +
  IMS), Wi-Fi, Bluetooth, sensors, GNSS, fingerprint, audio, the folder/case
  clock and the premium watch faces all work.  See "SELinux" below.

## TODO

- [x] Vendor blobs: extracted from `W2017KEU1ARG1` (870 files) into
      `android_vendor_samsung_veyronltectc`
- [x] Kernel: build `veyronlte_ctc_defconfig` out-of-tree for LineageOS
- [x] Kernel: Android 11 userspace options (USB configfs, binder
      hwbinder/vndbinder, quota, memcg, F2FS, overlayfs)
- [x] Verify partition layout / fstab against the real partition table
- [ ] Keypad: `keylayout` / `keychars` from stock
- [ ] Dual panel: verify Android behaves when the panel switches under it
- [ ] RIL: Samsung SecRIL 6.0.1 → radio@1.4 / secbridge (hardest part)
- [ ] Camera: 6.0.1 HAL1 blobs on Pie
- [ ] Audio, sensors, fingerprint, GPS
- [x] SELinux policy (enforcing, no denials on boot)
- [ ] Wi-Fi firmware: `bcmdhd_*.bin` and `nvram_net.txt` are not in the blob set
      yet
- [x] `BUILD_FINGERPRINT` set from the stock ARG1 build.prop

## Debugging a boot loop

Two independent channels survive a reset, so a ROM that never reaches the
launcher can still be diagnosed:

* **Kernel log:** `CONFIG_VEYRON_SDLOG` appends the dmesg tail to a ring in a
  raw area at the end of the microSD card every 300 ms, from early boot.  The
  ring holds about 500 records (~150 s) and a superblock carries the position
  across power cycles, so several failed boots survive -- and a TWRP boot only
  overwrites the first slot, never the whole ring.  Insert a card before
  flashing.  To read it, power off, take the card out and run
  `/data/twrp/w2_audit/sdlog_decode.py /dev/sdX` on a PC; no phone boot, TWRP
  or download mode is involved.
* **Userspace log:** `persist.logd.logpersistd=logcatd` keeps logcat in
  `/data/misc/logd/`. From TWRP, mount `/data` and
  `adb pull /data/misc/logd/`.

The recovery partition still holds TWRP, so a bad `boot.img` is restored from
TWRP without the Odin reader image.

## Local manifest

```xml
<?xml version="1.0" encoding="UTF-8"?>
<manifest>
    <project name="xiexgxgxgxg/android_device_samsung_veyronltectc"
        path="device/samsung/veyronltectc"
        revision="lineage-18.1" />
    <project name="xiexgxgxgxg/android_vendor_samsung_veyronltectc"
        path="vendor/samsung/veyronltectc"
        revision="lineage-18.1" />
    <project name="xiexgxgxgxg/android_kernel_samsung_veyronltectc"
        path="kernel/samsung/msm8996"
        revision="lineage-18.1" />
    <project name="xiexgxgxgxg/android_hardware_samsung"
        path="hardware/samsung"
        revision="lineage-18.1" />
</manifest>
```

## Build

```bash
source build/envsetup.sh
lunch lineage_veyronltectc-eng
mka bacon
```

The kernel is built with the prebuilt GCC 4.9 toolchain from
`kernel/samsung/msm8996` and the 3.18 tree needs `HOSTCFLAGS=-fcommon`,
`CONFIG_NO_ERROR_ON_MISMATCH=y` and lld for the host tools; all three are set in
`common/BoardConfigCommon.mk`.

Artifacts (eng):

```
out/target/product/veyronltectc/system.img
out/target/product/veyronltectc/boot.img
out/target/product/veyronltectc/dt.img
out/target/product/veyronltectc/lineage-18.1-*-UNOFFICIAL-veyronltectc.zip
```

## 高级动画手表 (Samsung PremiumWatch port)

`CoverClock/` is a source port of the stock Samsung **PremiumWatch** app for the
outer 1080x1920 panel, rebuilt as part of the LineageOS image.  It is not a
re-drawing: the six faces use the original QMG/PIO artwork converted losslessly
to PNG (`CoverClock/res/drawable-*`), the original `clock01/02/07/08/09/10`
layouts (decoded from the stock APK, dp values kept verbatim), the original
`anim_*` resources and a port of `AnalogClock`, `FanShapeTextView` and
`RotateTextView`.  Style option -> layout:

| `premium_watch_style_option` | 样式 | layout |
|---|---|---|
| 0 | 双时钟 Dual | `clock08_layout` |
| 1 | 珍珠金 Pearl Gold | `clock09_layout` |
| 2 | 钛黑 Titan Black | `clock10_layout` |
| 3 | 锯齿 Sawtooth | `clock07_layout` |
| 4 | 暗月 Dark Moon | `clock01_layout` |
| 5 | 皓月 Light Moon | `clock02_layout` |

Framework orchestration lives in
`patches/0034-frameworks-base-premium-watch.patch` (PhoneWindowManager:
START_WATCH on lid close, PAUSE_WATCH -> goToSleep, sticky
`com.samsung.flipfolder.OPEN` on lid open, volume-down peek, and the in-call
lid audio route: on lid changes and CALL_STATE_OFFHOOK it requests the same
speakerphone state as the in-call button) and the Settings entry in
`patches/0035-packages-apps-settings-premium-watch.patch`.
`common/configs/com.sec.feature.{folder_type,dual_lcd}.xml` declare the folder
features the framework checks.

In-call audio: Telecom owns the audio mode and the speakerphone route.
`PhhIms` must not set `AudioManager.mode` (doing so makes it the
AudioService mode owner and Telecom's in-call speaker button is ignored);
it follows `ACTION_SPEAKERPHONE_STATE_CHANGED` and switches the capture
mic (bottom/back) so the 6.0.1 HAL re-applies its voip output path instead
of staying pinned to the old device.  See
`PhhIms/app/src/main/java/me/phh/sip/SipCallAudioRouting.kt`.

The IMS downlink is decoded to 16 kHz PCM in `PhhIms`.  Its playout must
pace itself with `AudioTrack.WRITE_BLOCKING`: an extra sleep/catch-up loop
drained the small track buffer and produced thousands of AudioTrack
underruns per call (`dumpsys media.audio_flinger`), audible as constant
crackle.  The track now uses a 160 ms buffer, a 16-frame (320 ms) jitter
queue and a 6-frame startup rebuffer; the concealment path stays for real
network gaps.  Speaker playback also uses the W2017 protected-speaker ACDB
(`SND_DEVICE_OUT_SPEAKER` -> `acdb_id=124`) instead of the generic 15.

AMR-WB: CTC's IMS answers AMR-NB when the offer contains both AMR-NB and
AMR-WB, but answers AMR-WB when AMR-WB is the only speech codec.  For
carriers whose policy allows AMR-WB and where the platform codec exists,
`SipOutgoingInviteSdp` offers wideband only.  The REGISTER
`P-Associated-URI` is resolved against the home realm: the provincial
`jl.ims...` URI listed first is rejected by the P-CSCF as "Invalid User"
(403), while the home `ims.mnc...` URI is accepted.

Settings keys are the stock ones, so a stock data partition keeps working:
`premium_watch_switch_onoff`, `premium_watch_style_option`,
`sub_lcd_auto_lock`, `premium_watch_sound`,
`premium_watch_display_signature`, `premiumwatch_signature_str`,
`premium_watch_dualclock_cityname`, `premium_watch_dualclock_timezoneid`
(default `Samsung premium` / `LonDon` / `Europe/London`).

Behaviour (identical to stock): lid close wakes the panel, locks the device and
shows the face over the keyguard; 5 s later the face fades out
(`anim_exit`, 2000 ms) and 500 ms later `PAUSE_WATCH` is sent and the activity
finishes, at which point the framework calls `goToSleep(...,
GO_TO_SLEEP_FLAG_NO_DOZE)`.  Lid open finishes immediately; a horizontal swipe
of more than 200 px finishes; power/enter finish; back is swallowed; volume
keys change the media volume.


## SELinux

The build runs enforcing (`androidboot.selinux=enforcing`).  Everything that
the boot, the telephony stack and the hardware need was found by booting an
enforcing image and watching the AVC denials; the rules live in
`common/sepolicy` (vendor policy), `common/sepolicy_product` (product apps)
and `common/sepolicy_plat` (rules that need a QCOM-private type), plus the
small platform patch `patches/0040-sepolicy-w2017-plat.patch`.

Two port-specific details:

* This 3.18 kernel has no ambient capabilities, so the vendor RIL, the Wi-Fi
  and Bluetooth HALs, netd and hostapd still run as root (see patches
  0001/0002/0006).  Their SELinux domains therefore need the file and
  capability rules a normal HAL gets from its uid.
* The stock Samsung helper binaries (`smdexe`, `ddexe`, `connfwexe`,
  `sensorhubservice`, `wifiloader`, `display_qservice_stub`) carry no
  `exec_type` label, and init refuses to start such a service under
  enforcing.  They are started with an explicit `seclabel u:r:init:s0`, which
  is exactly where they ran in permissive builds.

The kernel logs AVC denials twice: into Samsung's `sec_avc_log` ring
(`/proc/avc_msg`) and, with the `audit: print AVC denials...` commit in the
kernel tree, into the normal kernel log (`logcat -b kernel | grep SECAVC`).

## Signing keys

`vendor/lineage-priv/keys` (not tracked by any repo, never committed) holds
the device key set: `platform`, `shared`, `media`, `networkstack`, `verity`,
`releasekey` and the legacy name `testkey` that `keys.conf` still expects.
`keys.mk` points `PRODUCT_DEFAULT_DEV_CERTIFICATE` at `releasekey`, so:

* system apps are signed with those keys,
* the OTA zip is signed with `releasekey`,
* `/system/etc/security/otacerts.zip` contains `releasekey.x509.pem`,
* `ro.build.tags` is `dev-keys` (not `test-keys`).

The build stays `userdebug` (`ro.debuggable=1`, `ro.adb.secure=0`), which is
what a port under development wants.  Keep the key set: a later build signed
with a different key cannot update this one.

To regenerate the key set (this changes the ROM identity):

    cd vendor/lineage-priv/keys
    for k in releasekey platform shared media networkstack verity testkey; do
        ../../../development/tools/make_key $k \
            '/C=CN/ST=Beijing/L=Beijing/O=LineageOS W2017/OU=Android/CN=W2017'
    done
