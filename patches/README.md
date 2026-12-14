# Local patches for projects outside the device/vendor/kernel repos

**This device tree modifies the LineageOS/AOSP source tree.**  The checkouts
themselves are treated as read-only: every change that has to go into an AOSP
project lives here as a patch and is applied to the checkout before a build
(see `apply-patches.sh`).  A fresh `repo sync` is therefore *not* buildable for
this device until the script has run, and the patch set is part of this device
tree's source of truth — review it here, not in the upstream projects.

## 2026-12-14 Wi-Fi

The BCM4358 A1 firmware trapped at 0x183090 after repeated switches between
2.4 and 5 GHz on one SSID. The W2017 kernel leaves roaming to Android,
keeps power saving enabled and reports a fatal bus halt through a read-only
sysfs attribute. The Wi-Fi service checks that attribute after disconnects
and failed scans before requesting Android native Wi-Fi recovery. The
device policy grants system_server read access to that attribute.

Apply the two kernel patches in script order on older checkouts. Both
are skipped when present in the dedicated kernel. The Wi-Fi service
patch is only active on veyronltectc.

## 2026-12-13 build and cleanup

Run `TOP=/data/lineage-18.1 bash device/samsung/veyronltectc/patches/apply-patches.sh`
from the Android root before building. The full set includes the W2017
kernel changes, native watch settings, two-display policy, touch keys,
SystemUI, camera buffer and metadata compatibility, and the legacy DRM ABI.
The default product makefiles supply the LineageOS version and ZIP name.

The dedicated W2017 kernel includes the four kernel changes in commit
`15a1d626555b2f849a8256e7805b08a0d7a31637`. The kernel patch is retained
for the previous revision `f7a54a6e`. The script detects an already patched
kernel and skips it. When cleaning up, reverse only changes applied during
that build. Leave committed kernel changes in place.

The local X620 development branches already contain changes in three
projects. The script selects a patch in `shared/` only at an exact matching
HEAD in frameworks/base, hardware/interfaces or hardware/ril. A clean
LineageOS 18.1 checkout uses `full/`. Keep the working tree unchanged during
the build. The W2017 changes can be reversed with `git apply -R` using the
same selected patch after a successful build. Preserve other devices’ edits.

## 2026-12-03: consolidated full patch set (current)

The source checkouts have been restored to their manifest revisions.  The
complete W2017 delta for each touched project is now one patch under `full/`,
generated from the verified device state and including the commits that used
to live only in the source repositories.  `apply-patches.sh` applies this set;
the 0001-0051 files below are kept as historical per-feature documentation and
are no longer applied.

The only working-tree artifact left outside the device/vendor/kernel repos is
`external/chromium-webview/prebuilt/arm64/webview.apk`: the project stores it
through Git LFS (the git blob is a 134-byte pointer), so the smudged APK is not
a source change and is intentionally not in the patch set.

## bionic.patch (not applied)

Leftover from an early debugging session (it disables the
"using destroyed mutex" check in `pthread_mutex_destroy()`).  It is **not**
referenced by `apply-patches.sh` and is not applied to the tree; keep it only
as history, do not wire it in without a good reason.

## 0001-hal-services-run-as-root-on-3.18.patch

`hardware/interfaces/{wifi,bluetooth}`: the WiFi and Bluetooth HAL services
declare `capabilities NET_ADMIN ...`, but this 3.18 kernel has no ambient
capability support, so init cannot hand those capabilities across the exec
(it logs "does not support ambient capabilities" and continues).  The
services then run without CAP_NET_ADMIN and fail on the first privileged
operation:

    E bt_upio : set_bluetooth_power : write(/sys/class/rfkill/rfkill0/state)
                failed: Operation not permitted
    E android.hardware.wifi@1.0-service: Failed to open socket to set up/down
                state (Permission denied)

Run them as root **and drop the `capabilities` line**: on this kernel init's
capability handling ends up clearing the set (`CapEff` was 0 even though the
process was uid 0), which made the failures worse.  With `user root` and no
`capabilities` line the services keep the full set:

    # before                       # after
    CapEff: 0000000000000000        CapEff: 0000003fffffffff

Verified: WiFi reaches ConnectModeState with wlan0 UP (MAC a0:cc:2b:19:65:a1)
and Bluetooth reaches state ON with address FC:42:03:F1:33:08.

Apply:
    (cd hardware/interfaces && git apply ../../device/samsung/veyronltectc/patches/0001-hal-services-run-as-root-on-3.18.patch)

## 0019-gallery2-gps-latlong.patch (2026-11-28)

`packages/apps/Gallery2`: `MediaDetails.extractExifInfo()` took only element 0 of
the EXIF GPS rationals, i.e. the degrees component, dropping minutes/seconds.
Every photo with GPS therefore showed an address hundreds of km away (43.83 N
became 43.0 N, which lands near Liaoyuan instead of Changchun).  Use the
existing `ExifInterface.getLatLongAsDoubles()` helper, which converts
degrees/minutes/seconds and applies the N/S/E/W reference.

Apply:
    (cd packages/apps/Gallery2 && git apply ../../device/samsung/veyronltectc/patches/0019-gallery2-gps-latlong.patch)

## 0002-netd-run-as-root-on-3.18.patch

`system/netd`: same 3.18 ambient-capability problem, but netd is the one that
actually configures the WiFi interface.  Its rc declared

    capabilities CHOWN DAC_OVERRIDE ... NET_ADMIN NET_RAW ...

so init ended up with `CapEff: 0000000000000000` / `CapBnd: 0` even though
netd runs as uid 0.  The visible failure is:

    E WifiNative: Unable to get interface config
    E WifiNative: java.lang.IllegalStateException:
        android.os.ServiceSpecificException: [Permission denied] : socket() failed (code 13)
    E IpClient.wlan0: ERROR Setting IPv4 address to 10.x.x.x/24 failed:
        android.os.ServiceSpecificException: [Permission denied] : socket() failed (code 13)

Association, the 4-way handshake and DHCP all succeed; only the netd netlink
operations fail, so the connection is torn down immediately.  Fix is the same
as 0001: run as root and remove the `capabilities` line.

Apply:
    (cd system/netd && git apply ../../device/samsung/veyronltectc/patches/0002-netd-run-as-root-on-3.18.patch)

## 0003-audio-legacy-hal-metadata.patch

`hardware/interfaces/audio/core/all-versions/default`: after the W2017 stock
`mixer_paths.xml` was restored, the 6.0.1 `audio.primary.msm8996.so` opened
successfully, but `android.hardware.audio.service` immediately crashed:

    Fatal signal 11 (SIGSEGV), fault addr 0xbb80
    #01 ... StreamOut::updateSourceMetadata(...)+222
    #02 ... Device::openOutputStream(...)
    #03 ... PrimaryDevice::openOutputStream(...)

`update_source_metadata` (and `update_sink_metadata`) were added to
`audio_stream_out` / `audio_stream_in` in AUDIO_DEVICE_API_VERSION_3_0
(Android 8.0).  The 6.0.1 HAL's structs end before those fields, so even the
`mStream->update_source_metadata == nullptr` check reads past the struct and
sometimes calls a garbage pointer (0xbb80 = 48000, a sample rate value).

Guard both calls with `mDevice->version() >= AUDIO_DEVICE_API_VERSION_3_0`
before touching the metadata fields.  Old HALs simply skip metadata, which is
the correct behaviour for a pre-8.0 HAL.

Apply:
    (cd hardware/interfaces && git apply ../../device/samsung/veyronltectc/patches/0003-audio-legacy-hal-metadata.patch)

## 0004-fingerprint-32bit-service.patch

`hardware/interfaces/biometrics/fingerprint/2.1/default`: the W2017's real
fingerprint HAL is the stock 32-bit Egis `fingerprint.default.so`; the
64-bit HAL in the vendor tree is a demo that returns
`FINGERPRINT_ERROR_UNABLE_TO_PROCESS` from enumerate.  Build the AOSP 2.1
wrapper 32-bit (`compile_multilib: "32"`) and accept the stock HAL's
fingerprint API 2.0 (512) in addition to 2.1 (513), otherwise `openHal`
logs:

    E/...fingerprint@2.1-service: Wrong fp version. Expected 513, got 512
    E/...fingerprint@2.1-service: Can't open HAL module

The 32-bit deps (`libbauthserver`, `libbauthtzcommon`,
`libegis_fp_normal_sensor_test`, `libsynaFpSensorTestNwd`, `libMcRegistry`,
`libstdc++`) must be installed from the stock AP into `/vendor/lib`.

As of this writing the service registers the HIDL interface and reaches the
HAL, but the Samsung bauth layer still fails:

    E/bauth_FPDLBAuthSensorControl: BAuthDeviceOpen sys call failed rv : 209
    E/bauth_FPBAuthService: Sensor Device Open Fail
    E/bauth_TLC_Communicator: Trustlet Session is not opened

so the kernel bauth/TEE driver/trustlet is the remaining blocker; the
service/version part is ready.

Apply:
    (cd hardware/interfaces && git apply ../../device/samsung/veyronltectc/patches/0004-fingerprint-32bit-service.patch)

## 0005-libhidlbase-drop-getservice-sleep.patch

`system/libhidl`: `getRawServiceInternal()` does

    if (!kEnforceVintfManifest) {
        ALOGE("getService: Potential race detected. ...");
        sleep(1);
    }

before it even asks hwservicemanager, so **every** HIDL `getService()` on a
device that does not enforce its VINTF manifest costs a full second.  This
port cannot enforce it: it runs on stock 6.0.1 vendor blobs and 51 of the 78
registered HAL interfaces are not declared (wifi, supplicant, drm/clearkey,
codec2 / `media.swcodec`, display config/color, cas, health, ...).  Turning
enforcement on would make all of them unreachable.

The sleep is supposed to cover the race where a HAL has not registered yet,
but the retry loop right below already waits for that notification
(`Waiter`), so it only costs time.  Drop the sleep, keep the warning once
(`std::call_once`).

This is the root cause of the "delayed playback" that was reported for the
ringtone preview.  A single preview resolves 5 HALs:

    NuPlayerDriver created -> GenericSource: FileSource   2.02 s (2 HALs)
    Ringtone: Successfully created local player          +0.02 s
    OMXClient: IOmx service obtained                      1.00 s
    codec setup (IOmxStore + codec2)                      +2.4 s
    ------------------------------------------------------------------
    tap -> audible preview                                ~5.4 s

After the patch the same path measures 26 ms from "NuPlayerDriver created"
to "Successfully created local player" and 12 ms to "IOmx obtained", i.e.
the preview starts in well under 150 ms.  It also removes the same penalty
from the display, power and radio HAL lookups (the radio HAL is declared but
never registers, so `getService` used to block 1 s per poll).

Apply:
    (cd system/libhidl && patch -p1 < ../../device/samsung/veyronltectc/patches/0005-libhidlbase-drop-getservice-sleep.patch)

The patch is kept relative to the `system/libhidl` project root
(`a/transport/ServiceManagement.cpp`), because that is the repository that
owns the file.

## 0006-hostapd-run-as-root-on-3.18.patch

`external/wpa_supplicant_8`: the same 3.18 ambient-capability problem as
0001/0002, but for the SoftAP.  `hostapd.android.rc` declared

    capabilities NET_ADMIN NET_RAW
    user wifi

so hostapd ran as uid wifi with the capability set cleared and could not open
its nl80211 socket:

    E/hostapd: nl80211: socket(PF_INET,SOCK_DGRAM) failed: Permission denied
    E/hostapd: Failed to initialize driver 'nl80211'
    E/hostapd: Enabling interface wlan0 failed
    E/HostapdHal: IHostapd.addAccessPoint failed: 1
    E/SoftApManager: Soft AP start failed        -> the hotspot switches off

Run it as root and drop the `capabilities` line; hostapd itself calls
`capset()` and drops to uid wifi afterwards (`src/utils/os_unix.c`), so the
privileges are only held while it opens the sockets.

A second, device-side half of the same bug is fixed in
`common/rootdir/etc/init.qcom.rc`: the stock `hostapd_fst` service used to
claim `android.hardware.wifi.hostapd@1.0::IHostapd/default` before this rc was
parsed, so the AOSP hostapd service was never started at all.

Verified: `cmd wifi start-softap ...` -> `Soft AP started successfully`,
`dumpsys wifi` -> `SUCCESS: 1`, `numSetupSoftApInterfaceFailureDueToHostapd=0`,
`iw dev` -> `wlan0 type AP`.

Apply:
    (cd external/wpa_supplicant_8 && patch -p1 < ../../device/samsung/veyronltectc/patches/0006-hostapd-run-as-root-on-3.18.patch)

## 0007-telephony-probe-radio-hal-without-blocking.patch

`frameworks/opt/telephony`: RILJ probes the radio HAL from 1.5 down to 1.0 with
`IRadio.getService(name, retry=true)`.  A missing HIDL interface with
retry=true never returns, so on this device - whose vendor RIL provides only
1.0/1.1 through AOSP's libril - `com.android.phone` blocked forever in the 1.2
probe.  The whole telephony stack was dead: no baseband version, no SIM state,
no RIL requests reaching the modem (`logcat` showed `Waited one second for
android.hardware.radio@1.2::IRadio/slot1` on repeat).

The patch flips the six probes to `retry=false` so the chain falls through to
the version that is actually registered.  After it, RILJ connects to 1.1 and
`gsm.version.baseband` reports the vendor RIL's answer (`W2017KEU1ARG1`).

Apply from `frameworks/opt/telephony`:

    git apply -p1 <device>/patches/0007-telephony-probe-radio-hal-without-blocking.patch


## 0034-frameworks-base-premium-watch.patch

`frameworks/base`: the stock Samsung framework is what actually drives the
outer-panel watch.  On lid close it broadcasts
`com.sec.android.intent.action.START_WATCH`, locks the device and wakes the
panel; the watch activity later broadcasts `PAUSE_WATCH`, which makes the
framework call `goToSleep(..., GO_TO_SLEEP_FLAG_NO_DOZE)`.  On lid open the
stock framework sends a sticky `com.samsung.flipfolder.OPEN` (extra
`flipOpen=true`), and volume-down while the folder is closed and the panel is
off peeks at the clock instead of changing the volume.

The patch adds exactly those four pieces to
`services/core/java/com/android/server/policy/PhoneWindowManager.java`:

* `isFolderTypeDevice()` — `com.sec.feature.folder_type` +
  `com.sec.feature.dual_lcd` (the two permission XMLs are copied by the device
  tree, `device.mk`);
* `isPremiumWatchAllowed()` — the stock protection conditions:
  `premium_watch_switch_onoff`, `sub_lcd_auto_lock`, camera not running (the
  vendor camera HAL sets `service.camera.running=1`), not off-hook, setup
  complete, and a lock screen configured (`LockPatternUtils`);
* `handlePremiumWatchLidClosed()` / `notifyPremiumWatchLidOpen()` — called from
  `notifyLidSwitchChanged()`; closing the lid also removes the sticky
  `flipfolder.OPEN` broadcast, otherwise the freshly started watch would see
  the stale "lid open" intent and finish immediately;
* the volume-down peek in `interceptKeyBeforeQueueing()`;
* a `PAUSE_WATCH` receiver registered in `init()` that calls
  `goToSleep(SystemClock.uptimeMillis(), GO_TO_SLEEP_REASON_LID_SWITCH,
  GO_TO_SLEEP_FLAG_NO_DOZE)` while the lid is not open.

`config_lidControlsSleep=false` and `config_lidControlsScreenLock=true` in
`common/overlay` keep the framework from sleeping before the watch has drawn.

Apply:
    (cd frameworks/base && git apply ../../device/samsung/veyronltectc/patches/0034-frameworks-base-premium-watch.patch)

## 0035-packages-apps-settings-premium-watch.patch

`packages/apps/Settings`: adds 设置 → 显示 → 高级动画手表
(`display_settings.xml`) which starts `org.lineageos.coverclock.SETTINGS`
(the `CoverClockSettings` activity), plus the English and zh-CN strings.

Apply:
    (cd packages/apps/Settings && git apply ../../../device/samsung/veyronltectc/patches/0035-packages-apps-settings-premium-watch.patch)

## 0036-frameworks-base-systemui-notification-bg-clip.patch (2026-11-30)

`frameworks/base` (SystemUI): the notification shade turned into a solid sheet of
white (dark mode: black) whenever the notification list occupied the panel and
was scrollable.  The cards' rounded corners, the gap between sections (the
wallpaper) and the `通知` / `静音` section headers all disappeared; scrolling the
list to the bottom, or right-swiping a row, made it look correct again.

Root cause: every `ExpandableNotificationRow` background is a
`NotificationBackgroundView` that draws its custom `Drawable` in `onDraw()`.
On this HWUI (A11 + Adreno 530) a `Drawable.draw()` is **not** confined by the
canvas clip set right before it, so the opaque notification background
(`notification_material_background_color`, #FFFFFFFF) was painted over the whole
shade window instead of the row: everything below the QS card became white.
The stack's own section background (`#E8EAED`) and the section headers were
painted underneath it and therefore invisible.

Evidence (all measured on the device):
* hiding all `ExpandableNotificationRow`s, or only their
  `backgroundNormal`/`backgroundDimmed` children, removes the white completely
  and reveals the `#E8EAED` section background;
* replacing the row background drawable with a solid green one paints the whole
  window green, including `x=0` and `y=1900` (outside the row bounds
  12..1068 x 47..314);
* at the draw site `getLocationOnScreen()` = (12, 674), the canvas matrix is the
  identity and `setBounds(0, 0, 1056, 314)` is correct; a
  `canvas.drawRect(0, 0, 200, 200)` in the same `onDraw()` lands at the row's
  top-left corner — so the canvas transform is right and it is the Drawable's
  own draw that escapes;
* `clipRect(..., Region.Op.REPLACE)` crashes SystemUI, always clipping does not
  help, but wrapping the draw in `canvas.saveLayer(0, 0, getWidth(),
  getHeight())` confines it.

Fix: render the row background inside a layer bounded by the view.  The
`mExpandAnimationRunning` branch is kept unconfined on purpose — while launching
an activity from a notification the background is supposed to expand to the
activity window.

Verified: `cmd statusbar expand-notifications`, real pull-down gesture,
scrolling the list, the lock screen shade, launching an app from a notification
and re-opening the shade, and after a reboot; no SystemUI crash.  Frame time is
unchanged within noise (53 ms -> 57 ms 50th percentile on this device, which is
GPU bound already).

Apply:
    (cd frameworks/base && git apply ../../device/samsung/veyronltectc/patches/0036-frameworks-base-systemui-notification-bg-clip.patch)

## 0037-frameworks-base-surfaceview-bounded-clear.patch (2026-11-30)

`frameworks/base`: `SurfaceView.clearSurfaceViewPort()` punched the hole for the
surface with `Canvas.drawColor(0, PorterDuff.Mode.CLEAR)` when the surface had
no corner radius.  On this HWUI that call is **not limited by the canvas clip**:
it clears the content of the whole window instead of just the surface view's
rectangle.  In a translucent window (ThemePicker, `windowBackground` =
`@android:color/transparent`) the cleared region has nothing behind it and shows
up as a black page (Settings -> Display -> Styles and wallpapers).

Fix: always draw the hole with an explicit round rect (`mTmpRect` from the
canvas clip, intersected with the clip bounds) using a `BlendMode.CLEAR` paint.
The radius is clamped to at least 1px: a zero-radius round rect is optimized
back to a plain rect/clear, which on this HWUI is exactly the broken
`drawColor(CLEAR)` path again.  A sub-pixel radius keeps the clear bounded.

Evidence (measured on the device, patches 0037+0038+0039):
* with only the framework patch applied to an unmodified ThemePicker the black
  page disappears (the remaining white was the placeholder drawable, see 0038 /
  0039); a log in `clearSurfaceViewPort()` showed `clip = Rect(0, 0 - 358, 637)`
  and `mCornerRadius = 0`;
* the first version of this patch used radius 0 and did not help — the
  round-rect degenerates to the old clear path;
* a `PixelCopy` of the ThemePicker window showed `alpha = 0` in the black area
  (the window buffer was cleared, it was not painted black), while the toolbar
  and the bottom navigation had `alpha = 255`.

Apply:
    (cd frameworks/base && git apply ../../device/samsung/veyronltectc/patches/0037-frameworks-base-surfaceview-bounded-clear.patch)

## 0038-packages-apps-themepicker-preview-background-clip.patch (2026-11-30)

`packages/apps/ThemePicker`: two problems keep the wallpaper preview cards from
painting their background correctly on this HWUI.

1. The card's placeholder `ImageView` (`@color/primary_color` / for the clock
   card `@color/clockface_preview_background`) has its drawable rasterized
   outside of the view bounds, so it paints the whole page (white for the
   wallpaper cards, black for the clock card).  Use the new
   `com.android.wallpaper.widget.PreviewImageView` (patch 0039) which draws
   through a view-bounded `Canvas.saveLayer`, the same workaround as the
   notification background in 0036.
2. The preview `SurfaceView` must stay on the bounded hole-punch path; give it
   the card corner radius (clamped to a safe 1px minimum) in
   `WallpaperPreviewer.updatePreviewCardRadius()` via
   `SurfaceViewUtils.applyPreviewCornerRadius()`.

Changed: `res/layout/{theme,grid,clock}_preview_card.xml`,
`src/com/android/customization/picker/WallpaperPreviewer.java`.

Apply:
    (cd packages/apps/ThemePicker && git apply ../../device/samsung/veyronltectc/patches/0038-packages-apps-themepicker-preview-background-clip.patch)

## 0039-packages-apps-wallpaperpicker2-preview-background-clip.patch (2026-11-30)

`packages/apps/WallpaperPicker2` (built into ThemePicker as a static library):

* new `src/com/android/wallpaper/widget/PreviewImageView.java`: an `ImageView`
  whose `draw()` runs inside `canvas.saveLayer(0, 0, width, height, null)` so
  the placeholder drawable cannot escape the view (see 0036 / 0038);
* `res/layout/wallpaper_preview_card.xml` uses that view;
* new `SurfaceViewUtils.applyPreviewCornerRadius()` clamps the preview surface
  corner radius to a 1px minimum (radius 0 falls back to the leaky
  `drawColor(CLEAR)` path, see 0037);
* `WallpaperSurfaceCallback` and `CategoryFragment` apply it to the wallpaper
  surface views (wallpaper tab, individual wallpaper preview, full previews).

Verified together with 0037/0038 on the device: all four tabs (styles /
wallpapers / grid / clock), the full-screen preview, the individual wallpaper
preview page, screen off/on and repeated tab switching keep a `#f5f5f5`
background; no `com.android.wallpaper` crash.

Apply:
    (cd packages/apps/WallpaperPicker2 && git apply ../../device/samsung/veyronltectc/patches/0039-packages-apps-wallpaperpicker2-preview-background-clip.patch)

## 0043-hardware-ril-rild-load-compat-shim.patch (2026-12-03)

`hardware/ril`, `rild`: the stock Samsung 6.0.1 `libsec-ril.so` this device
ships needs the compatibility shim from `rildshim/` loaded *before*
`libril.so`.  The shim interposes `RIL_onRequestComplete()` to repack the
vendor's 536-byte `RIL_CardStatus_v6` into AOSP's 408-byte structure (and to
trim the vendor's longer registration/operator arrays); if it loses the symbol
lookup to `libril`, every `RIL_REQUEST_GET_SIM_STATUS` comes back as
`INVALID_RESPONSE` and the framework reports an absent SIM.

init cannot do this with `LD_PRELOAD`: the service runs in its own SELinux
domain, the kernel sets `AT_SECURE` on the domain transition (init carries
`neverallow` on `process noatsecure`) and bionic ignores `LD_PRELOAD` for
`AT_SECURE` processes.

The patch adds `libril_compat_shim` to rild's `LOCAL_SHARED_LIBRARIES` ahead of
`libril` and anchors one of its symbols in `rild.c` so the `DT_NEEDED` entry
survives `--as-needed`.  DT_NEEDED order is link order, which is what puts the
shim's `RIL_onRequestComplete()` ahead of libril's in the global lookup scope.
The shim must also be a `DT_NEEDED` of `libsec-ril.so` itself, otherwise it is
loaded into rild's local group only and is not visible to a library rild
`dlopen()`s later.

Verified on the device: `gsm.sim.state=LOADED,ABSENT`,
`gsm.operator.numeric=46011`, `RILSHIM: card status repacked: state=1 apps=1`.

Apply:
    (cd hardware/ril && git apply ../../device/samsung/veyronltectc/patches/0043-hardware-ril-rild-load-compat-shim.patch)

## 0044-sepolicy-user-build-neverallow-fixes.patch (2026-12-03)

`system/sepolicy`: make the policy buildable and correct for a `user`
(`ro.debuggable=0`) product with these Samsung 6.0.1 vendor daemons:

* exclude `vendor_init` from the `sys_rawio` neverallow (its rc writes sysfs);
* scope the `netd`/`dnsresolver` `find` neverallows to `coredomain` so the
  stock Qualcomm `netmgrd` can talk to netd;
* the remaining neverallow/whitelist adjustments this device needs.

The `storaged`/`system_suspend` hunks live in 0040, so this patch excludes
those four files to stay applicable after it.

Apply:
    (cd system/sepolicy && git apply ../../device/samsung/veyronltectc/patches/0044-sepolicy-user-build-neverallow-fixes.patch)

## 0045-sepolicy-init-execute-system-file-helpers.patch (2026-12-03)

`system/sepolicy`, `public/init.te`: allow `init` to execute the stock
Samsung RIL helper daemons (`ddexe`, `smdexe`, `connfwexe`) that live in
`/system/bin` as `system_file` and are started with `seclabel u:r:init:s0`.
Without it init cannot exec them and the RIL never registers with the modem.

Apply:
    (cd system/sepolicy && git apply ../../device/samsung/veyronltectc/patches/0045-sepolicy-init-execute-system-file-helpers.patch)

## 0046-hardware-qcom-media-vdec-debug-instrumentation.patch (2026-12-03)

`hardware/qcom/media`: `VIDCDBG` `ALOGE()` tracing in `use_output_buffer()`
(port, bytes, native-handle fd/size, prepared plane fds) and
`allocate_input_buffer()`.  This was used to chase the AVC decoder buffer
hand-off on the 3.18 kernel and is kept only so the tree matches the shipped
image; drop this patch for a release build, it logs once per buffer.

Apply:
    (cd hardware/qcom/media && git apply ../../device/samsung/veyronltectc/patches/0046-hardware-qcom-media-vdec-debug-instrumentation.patch)

## 0047-packages-apps-snap-camera-error-retry.patch (2026-12-03)

`packages/apps/Snap`: the wrapped 6.0.1 camera HAL sometimes fails the stream
link of the first session after a previous one was torn down
(`mct_module_link` isp/pproc fails, `QCamera3HWI` reports an unknown error),
which used to close the app.  Restart the camera activity once (rate limited
to one retry per 10 s, never for the thermal-shutdown error) instead of
giving up, and retry `Camera.open()` a few times in `PhotoModule`.

Apply:
    (cd packages/apps/Snap && git apply ../../device/samsung/veyronltectc/patches/0047-packages-apps-snap-camera-error-retry.patch)

## 0048-system-bt-hci-command-timeout-and-retry.patch (2026-12-03)

`system/bt`: the stock Samsung controller firmware runs vendor command
`0xfd5b` while handling the first connection / link key and, while it is busy,
does not answer `HCI_Delete_Stored_Link_Key` within the 2 s pending-command
timeout; the stack then aborts ("hci_timeout_abort restarting the Bluetooth
process").  Raise the timeout to 5 s and re-send the pending command once when
the controller was still in low-power mode (Samsung bluesleep wake race)
instead of restarting Bluetooth.

Apply:
    (cd system/bt && git apply ../../device/samsung/veyronltectc/patches/0048-system-bt-hci-command-timeout-and-retry.patch)

## 0049-art-jit-single-view-rwx-code-cache.patch (2026-12-03)

`art`: this 3.18 kernel has neither `memfd` sealing nor the dual-view
(`PROT_READ` alias + `PROT_EXEC` alias) executable memory that the AOSP 11 JIT
expects, so `jit_code_cache.cc` failed to allocate its code cache and the
runtime fell back to interpreter-only.  Use a single `PROT_READ|PROT_WRITE|
PROT_EXEC` view on this kernel and keep the dual-view path everywhere else.

Apply:
    (cd art && git apply ../device/samsung/veyronltectc/patches/0049-art-jit-single-view-rwx-code-cache.patch)

## 0050-hardware-qcom-display-gralloc-ubwc-camera.patch (2026-12-03)

`hardware/qcom-caf/msm8996/display`: the wrapped 6.0.1 camera HAL asks for
UBWC (tiled/compressed) buffers through the old `gralloc` flags; teach
`gr_allocator` to keep the UBWC flag set for those gralloc1 allocations so the
camera HAL and the display/GPU stack agree on the buffer layout.

Apply:
    (cd hardware/qcom-caf/msm8996/display && git apply ../../../device/samsung/veyronltectc/patches/0050-hardware-qcom-display-gralloc-ubwc-camera.patch)

## 0051-hardware-qcom-media-venc-ubwc-nv12.patch (2026-12-03)

`hardware/qcom-caf/msm8996/media`: the Venus encoder received the camera
HAL's UBWC buffers but treated them as plain NV12, producing corrupted video.
Mark them as `NV12_UBWC`, which is what `gr_allocator` actually handed out
(see 0050).

Apply:
    (cd hardware/qcom-caf/msm8996/media && git apply ../../../device/samsung/veyronltectc/patches/0051-hardware-qcom-media-venc-ubwc-nv12.patch)
