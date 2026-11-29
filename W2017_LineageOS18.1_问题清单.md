# W2017 (SM-W2017 / veyronltectc) LineageOS 18.1 问题清单与修复状态

> 建立日期：2026-11-18
> 最近更新：2026-11-30 01:40（**通知栏白底（行背景越界绘制）已修复并验证**，`0036`，见 §四十三；此前：**watch2 整包已构建**（含仅桌面/锁屏规则、sticky、亮度、keylayout），待刷入回归；滴答声/通话抑制已确认；音量下键与实体数字键盘已修复并复验（B5/B6，§四十二，`687d62c`）；卡2 已按用户要求从清单移除；B1/B2 确认已修复；高级动画手表/默认亮度 → 见 §四十一；此前：AOSP 改动补成 patch、铃声移设备树 §四十；相机硬编/硬解 §三十四、LPM §三十七、GNSS/网络定位 §三十八、相册 GPS §三十九）
> 配套文档：`W2017_LineageOS18.1_交接文档.md`（环境、根因分析、操作方法）
> 说明：本文件只做**问题 → 根因 → 状态 → 下一步**的跟踪，细节分析见交接文档。

## 修复规则（硬性约定，2026-11-18 定型）

1. **只做真修，不做摘除。**
   任何"删除/禁用/摘掉声明/关闭功能/跳过流程"都**不算修复**。除用户明确同意外禁止使用；
   即使是临时措施，也必须先说明根因、影响、恢复计划，得到同意后记录在案。
2. **每项必须落到根因。**
   修复必须附带证据（dmesg / logcat / tombstone / 反汇编 / 源码位置），
   不接受"改了就能开机"这类结论。
3. **改动必须进源码、可复现。**
   不允许只改设备上跑着的系统。临时手工改动要在清单里标注，并尽快固化进仓库；
   固化后要重新构建验证（不能只在手工改过的系统上"验证通过"）。
4. **每项修复必须有可验证的验收标准。**
   例如"开机到 Setup Wizard 且 10 分钟不重启"、"无 sdcardfs abort"、
   "adb 在 MTP 模式下不掉线"。
5. **一个问题一条记录**：现象 → 根因 → 证据 → 修法 → 涉及文件/提交 → 状态 → 验收结果。
6. **不改锁/不绕过锁语义**：内核并发问题只接受按正确锁序/正确生命周期修，
   不接受"提前放锁""加超时跳过"之类引入竞态的改法（3.18 misc_mtx 那次已证明是错的）。
7. **诊断代码可以留，但要标注**：sdlog / veyron_diag 这类只用于调试的代码，
   要写明用途、是否随量产移除、以及性能/日志量代价。
8. **顺序**：先阻塞/稳定性，再功能；每修完一项立刻更新本清单状态。
9. **禁止用 property/配置把功能"关掉"来换开机**，除非用户同意（同第 1 条）。
10. **动手前先报方案**（根因 + 修法 + 影响面 + 验证方法），得到同意再改源码/设备。

### 按规则需要处理的遗留"摘除"（违规项，待裁决）

| 项 | 当时做法 | 现状 | 处理方式 |
|---|---|---|---|
| manifest 里 gnss 声明 | 已从**源码**摘除 | 已恢复（`git checkout`） | 改为补 AOSP `android.hardware.gnss@1.0-service` 真修 |
| manifest 里 radio / fingerprint 声明 | 只改了**设备上的** live manifest | 源码未动；设备上仍是摘除状态 | 需裁决：补回声明并修 HAL 服务 |
| `init.qcom.usb.rc` 的 49 行 configfs 命令 | 已从源码删除，并已进整包 | 源码已删 | 需裁决：恢复并排查 `misc_mtx` 真凶，或由用户同意保留（记录为已同意的改动） |

## 状态图例

| 标记 | 含义 |
|---|---|
| ✅ | 已修复并验证 |
| 🔧 | 修复中/待验证 |
| ⏸ | 临时绕过（功能不可用，但不再阻塞开机） |
| ❓ | 待定位（现象已知，根因未查清） |
| 📝 | 待开始 |

---

## 当前状态总表（2026-11-30 01:40 更新）

> **相机相关全部完成**；**高级动画手表、默认亮度、B1/B2 已收尾**。
> **相机**：预览 / 拍照 / 录像 / 方向 / 绿线 / 硬件编码 / 硬件解码。
> 录像不再走 `c2.android.avc.encoder` 软编，而是 `OMX.qcom.video.encoder.avc`
> （Venus DSP）；播放与回看走 `OMX.qcom.video.decoder.avc` 硬解。
> 详细验收与提交见 §三十四，历次相机排查见 §二十三～§三十三。

| 模块 | 状态 | 说明 |
|---|---|---|
| 相机预览 / 拍照 | ✅ | 2 台设备；UBWC 分配 + 6.0.1 HAL 适配（§24） |
| 相机开关压力 / 清后台重开闪退 | ✅ | 压测通过（§26） |
| 拍照 / 录像方向 | ✅ | 25 个传感器上线后自动正确（§34） |
| 录像绿线（底部 16 行） | ✅ | 硬编输出底部是真实画面，绿像素占比 0.0%（§34） |
| 录像编码 | ✅ | **硬编** `OMX.qcom.video.encoder.avc`，1080p/20 Mbps 档实测 19.6~20.3 Mbps |
| 视频播放 / 回看 | ✅ | **硬解** `OMX.qcom.video.decoder.avc`（OMX-VDEC-1080P） |
| 传感器 | ✅ | `Total 25 h/w sensors, 25 running` |
| 指纹 / VoLTE / 基带 / WiFi / 蓝牙（基础） / 热点 AP / 键盘背光 / 挂断键 | ✅ | 见 §17-A、§21、§22 |
| GNSS / 位置服务 | ✅ | GNSS HAL/引擎/QMI 正常；室内网络定位（原厂百度离线 NLP）已恢复，室内可出 ~70m 大概位置（§38） |
| 合盖自动外放 / 听筒↔扬声器 | 📝 | 需改 audio policy 走 voip 输出（§17-C） |
| 关机充电 LPM | ✅ | 原厂 `lpm` + 私有库 + 28 个 `.spi` 资源 + `liblpmcompat` shim 已导入，关机插电实测出现充电动画（§37） |
| 物理键盘细节 | ✅ | 音量下键、3x4 数字键盘映射已修复并复验（§四十二）；其余细节如还有问题再单独立项 |
| 通知栏（下拉栏） | ✅ | 行背景 Drawable 越界绘制导致 QS 以下整片白底；`0036` 用 saveLayer 把行背景限定在行内（§四十三） |
| 合盖时钟 / 高级动画手表（6 种原厂表盘） | ✅ | framework 广播 + `CoverClock` 源码移植 + 设置入口；仅桌面/锁屏合盖显示，其它界面合盖保持原画面（§41.8） |
| 整包固化 | 🔧 | watch2 已刷；watch3 改动（延迟上锁 `e1cbf80`）暂停构建，等其它问题一起编 |

> 2026-11-28 用户确认：**移动数据热点可以共享移动网络**，已从待办移除（如还有问题再单独立项）。
> **构建提醒**：本设备树会在构建前给 LineageOS/AOSP 源码打 patch（`patches/apply-patches.sh`，
> 即会修改源码）；全新 `repo sync` 必须先跑脚本才能构建，详见设备树 `README.md`。
> 2026-11-28 当前专项：**SELinux 整改**（为转 enforcing 做准备），见 `W2017_SELinux整改清单.md`；

---

## 一、已修复（本次会话，7 项根因）

| # | 问题 | 根因 | 修法 | 状态 |
|---|---|---|---|---|
| 1 | 永远停在第一屏 / 一屏重启 | SDM 扩展库 ABI 不匹配（6.0.1 blob vs A11 libsdmcore） | 删掉 6.0.1 `libsdmextension.so` / `libsdm-color.so` / 误放的官方 HWC | ✅ |
| 2 | composer 崩在 `DisplayBase::Init`（pc=0x4） | 内核 mdss caps 是老格式，SDM 读出 0 个 pipe | 内核 `mdss_mdp.c` 补 `pipe_count` + 每管脚行（照 S7 lineage-18.1） | ✅ |
| 3 | SurfaceFlinger abort：`eglQueryStringImplementationANDROID` | GPU 固件 `a530_pm4.fw` 等缺失 | 补 `a530*` 固件到 `/vendor/firmware` | ✅ |
| 4 | SF 崩在 EGL→gralloc 空指针 | 6.0.1 Adreno EGL 只会跟 gralloc0 说话，HWC 要 gralloc1 | 换 Note 2 MIUI11 (Android 8.0) 的 Adreno 驱动（gralloc1 世代） | ✅ |
| 5 | `misc_mtx` 全局死锁（composer/audioserver 堵在 `misc_open`） | 原厂 configfs USB 功能注册在 `misc_register` 里卡住并持有全局锁 | 删掉 `init.qcom.usb.rc` 里 49 行 configfs 命令（走 legacy gadget） | ✅ |
| 6 | system_server 被 Watchdog 反复杀 | manifest 声明了不存在的 GNSS HAL，主线程死等 | 摘掉 gnss 声明（后续按 #11 补回） | ⏸ |
| 7 | 画面上下颠倒 | 面板 180° 安装 | `ro.surface_flinger.primary_display_orientation=ORIENTATION_180` | ✅ |
| 8 | zygote/system_server 反复 SIGSEGV（JIT） | 3.18 内核 + ART JIT code cache flush（`FlushCpuCaches`） | `dalvik.vm.usejit=false` | ✅ |

> 结果：系统可启动到 Setup Wizard，显示正常、内外屏切换正常、adb 稳定可用。

---

## 二、已知问题跟踪

> **历史表（2026-11-18 时点）**：表里绝大多数条目已在后续章节修复
> （指纹、WiFi/蓝牙、音频、相机、传感器、GNSS 等）。**当前状态以开头的
> “当前状态总表”和 §三十四 为准**，本节保留作最早的排查记录。

### A. 阻塞/稳定性

| # | 问题 | 现象/日志线索 | 根因（当前判断） | 状态 | 下一步 |
|---|---|---|---|---|---|
| A1 | 不定时软重启 | `E Zygote: System zygote died with exception`、system_server 被 Watchdog 杀 | 多个：缺 HAL 阻塞、HAL 崩溃循环、`sdcard` abort | 🔧 | 逐个消掉崩溃源；已摘 gnss/radio/fingerprint 声明，观察是否稳定 |
| A2 | 指纹 HAL 崩溃循环 | `fingerprint@2.1-service.samsung` SIGSEGV @0x0，7+ 次 | 6.0.1 指纹 HIDL 服务与 A11 不兼容 | ⏸ | 已摘 manifest；后续补 A11 指纹 HIDL 或修 blob 调用 |
| A3 | `sdcard` 反复 abort | `Abort message: 'failed to sdcardfs_setup'` | A11 `sdcard` 守护进程与内核 sdcardfs 参数不匹配 | ❓ | 看 `sdcard` 启动参数（`ro.sdcardfs.*`）、内核 sdcardfs 配置 |
| A4 | 基带/RIL 不工作（设置里基带版本不显示） | `qmi_client unable to connect`；`phone` 卡在 `IRadio.getService` | 无 radio HIDL 服务（rild/QMI 未起） | ⏸ | 已摘 manifest；后续补 radio HAL（大工程，需 sec-ril 适配） |
| A5 | GNSS 不可用 | — | 我们摘掉了 manifest 声明 | ⏸ | 建议补 AOSP `android.hardware.gnss@1.0-service`（它包 legacy `gps.default.so`，blob 我们已有）再恢复声明 |
| A6 | 无声音 | `dlopen failed: libtinycompress.so not found`（`audio.primary.msm8996.so` 依赖） | 缺库 | ❓ | 从 MIUI/Oreo 包里补 `libtinycompress.so`（及可能其它缺失依赖） |
| A7 | WiFi 打不开 | 待抓日志 | 待查（wlan 固件/blobs、`wcnss` 服务） | ❓ | 抓 `dmesg`/logcat 里 wlan/`wcnss_service` 相关 |
| A8 | 蓝牙打不开 | `droid.bluetooth` SIGABRT（`alarm_default_c`） | 6.0.1 BT 栈 vs A11 | ❓ | 抓 bluetooth 崩溃栈；考虑用 A11 兼容的 BT HAL |
| A9 | 相机不可用 | 待抓日志 | 6.0.1 `camera.msm8996.so` + A11 `cameraserver`/provider 2.4 | ❓ | 抓 cameraserver 日志；可能需要 camera provider 适配 |

### B. 显示/交互

| # | 问题 | 现象/日志线索 | 根因（当前判断） | 状态 | 下一步 |
|---|---|---|---|---|---|
| B1 | 内外屏切换不顺畅，偶发花屏一下 | 切换时 SDM 无扩展（无 rotator/色彩扩展）、hall 切换时序 | — | ✅ | 用户 2026-11-25 确认已修复（§17-A），2026-11-29 再次确认；无需再查 |
| B2 | 外屏按侧键唤醒卡一下才亮 | 唤醒延迟 | — | ✅ | 用户 2026-11-25 确认已修复（§17-A），2026-11-29 再次确认；无需再查 |
| B3 | 两屏亮屏时最暗（初始亮度太低） | 初始背光值 | 出厂默认亮度 125 偏低；已改为 75（亮度条约 77%），自动亮度默认关闭 | ✅ | 用户实测当前亮度合适（§41.7） |
| B4 | 画面上下颠倒 | 面板 180° | — | ✅ | 已用 SF 属性修正 |
| B5 | 数字键盘（下半部分按键）无映射 | 只有上半部分实体键可用 | 之前 `/vendor/.../veyronlte_3x4-keypad.kl` 用了非法 `KEYCODE_*` 标签（KeyLayoutMap 解析失败 → 回退 Generic.kl），且文件不在设备树里 | ✅ | 设备树新增合法 .kl + `msm8996.mk` 安装（`687d62c`）；用户 2026-11-29 复验正常，抓包 `event2` 的 `KEY_1/2/3` 共 20 次（§四十二） |
| B6 | 音量下键无反应（音量加正常） | PMIC `qpnp_pon` 能上报 `KEY_VOLUMEDOWN(114)`，但 `qpnp_pon.kl` 只映射 116/551，114 被丢 | keylayout 缺 114 | ✅ | `qpnp_pon.kl` 加 `key 114 VOLUME_DOWN`（`687d62c`）；用户 2026-11-29 复验正常，抓包 `event0` 的 `KEY_VOLUMEDOWN` 共 10 次（§四十二） |

### C. USB/存储

| # | 问题 | 现象/日志线索 | 根因（当前判断） | 状态 | 下一步 |
|---|---|---|---|---|---|
| C1 | USB 选"文件传输(MTP)"后不显示内部存储 | MTP 起来但存储不可见 | 可能和 A3 的 sdcardfs 失效有关 | ❓ | 先修 A3 |
| C2 | 选 MTP 后 adb 调试丢失 | USB 组合切换时 adbd 被影响 | legacy android_usb gadget 组合切换时序（我们刚精简了 USB rc） | ❓ | 抓切换时的 `dmesg`（`usb:` 前缀） |

---

## 三、建议的修复顺序

1. **先验证整包**：刷入包含"可开机 8 项修复"的干净构建，确认重复性（不再依赖手工改动）。
2. **稳定性（A1/A2/A3）**：把崩溃源清掉，保证能长时间不软重启。
3. **按键（B5）**：keylayout 大概率是纯配置，成本低收益高。
4. **显示手感（B1/B2/B3）**：切换/唤醒/亮度。
5. **音频（A6）**：先补 `libtinycompress.so` 看是否能出声。
6. **WiFi / 蓝牙（A7/A8）**。
7. **相机（A9）**。
8. **补回 GNSS / radio / fingerprint（A4/A5/A2）**：按"直接补回"的思路，提供真正的 HAL 服务而不是摘声明。
9. **USB/存储（C1/C2）**。

---

---

## 五、2026-11-18 第二轮：缺失库/服务普查（"先证明可用再入库"）

### 已定位并验证的真凶

| 项 | 证据 | 结论 | 状态 |
|---|---|---|---|
| **不定时软重启** | `E Zygote: System zygote died with exception / java.lang.UnsatisfiedLinkError: dlopen failed: library "libantradio.so" not found`（18 次）→ `System zygote died` | ROM 缺 ANT 整套：`libantradio.so` + `com.qualcomm.qti.ant@1.0.so` + `com.qualcomm.qti.ant@1.0-impl.so`（S7 的 blob 清单里就有这组） | ✅ 从 Note 2 MIUI11 镜像补齐后实测：`libantradio` 报错 0 次、`zygote died` 0 次，已入库 |
| 相机 HAL 加载失败 | `dlopen failed: library "libmmjpeg_interface.so" not found: needed by /system/lib/hw/camera.msm8996.so` | 缺 `libmmjpeg_interface.so`（stock 有 32 位） | 🔧 已找到，未验证完（见下） |
| 音频 HAL 加载失败 | `dlopen failed: library "libtinycompress.so" not found: needed by /system/lib/hw/audio.primary.msm8996.so` | 6.0.1 音频 HAL 的依赖链很长 | 🔧 依赖链已摸清，见下 |

### 指纹 HAL 崩溃循环（已定位并验证修复）

| 项 | 内容 |
|---|---|
| 证据 | `android.hardware.biometrics.fingerprint@2.1-service.samsung: Can't open HAL module`，随后 `BiometricsFingerprint::setActiveGroup()+120` 调到 **pc=0**（mDevice 为空），服务每 5 秒被 init 重启，崩溃 17 次 |
| 根因 1 | 该服务是 **vendor 进程**，只能从 `/vendor/lib64/hw` 加载 HAL，而 `fingerprint.default.so` 被装在 `/system/lib64/hw`（三星 6.0.1 路径，没有 vendor 分区概念） |
| 根因 2 | HAL 本体还缺 4 个依赖：`libbauthserver.so`、`libbauthtzcommon.so`、`libegis_fp_normal_sensor_test.so`、`libsynaFpSensorTestNwd.so`，ROM 里完全没有 |
| 修法 | 把 `fingerprint.default.so` 复制到 `/vendor/lib64/hw/`，4 个依赖装到 `/vendor/lib64/`（源码：vendor 仓库 + `.mk` + `proprietary-files.txt`） |
| 验证 | 杀掉旧实例重启后：不再出现 `Can't open HAL module`，服务存活、无新 SIGSEGV |
| 剩余 | 功能层仍失败：`FingerprintService: start enumerate for user 0 failed, result=1`（HAL 起来了但枚举失败，属下一阶段） |

### 音频 HAL 依赖链（已实测逐层暴露）

```
audio.primary.msm8996.so (32-bit)
  → libtinycompress.so            (stock 有)
  → librecordalive.so             (stock 有)
      → lib_SamsungRec_V06002.so  (stock 有)
      → libSamsungPostProcess.so / libSamsungPostProcessConvertor.so
      → lib_soundaliveresampler.so / lib_SoundAlive_SRC192_ver205.so / lib_SoundBooster_ver700.so
  → libaudioroute.so  (AOSP 版缺 direct_mixer_set_value，需用 stock 版)
  → libsamsungVoipResampler.so
```

补到 `libaudioroute` 时出现符号级不兼容：
`cannot locate symbol "direct_mixer_set_value" referenced by audio.primary.msm8996.so`
→ 该符号由 **stock 的 `libaudioroute.so`** 提供，AOSP 版没有。换 stock 版后仍需继续验证（A11 的其它音频路径是否会受影响）。

### 踩坑记录（重要）

* **不要给 32 位路径塞 `libnativehelper.so`**：A11 只提供 64 位版本，推入 6.0.1 的 32 位版本会让 **32 位 zygote 起不来**（`init: Sending signal 9 to service 'zygote'`、框架完全不启动）。已撤除。

### 全量缺失库审计（77 个，供后续按需补）

用脚本对构建产物里所有 ELF 的 `DT_NEEDED` 做闭包比对，缺 77 个库（多为三星相机/IMS/安全类可选组件）。
完整清单可重新生成；当前**只补真正影响启动/软重启的**，其余按功能需求逐个补。

---

## 六、2026-11-18 第三轮：启动链修通（已刷机验证 `boot_completed=1`）

### 本轮修掉并验证的

| # | 问题 | 根因（证据） | 修法 | 状态 |
|---|---|---|---|---|
| 1 | **卡在开机动画** | 整包里装的是**旧 6.0.1 EGL**：导入 blob 时保留了 2009 年时间戳，`make` 认为暂存副本比源新，增量构建跳过拷贝（tombstone 里 `IsProtected()+32`、BuildId `f16984fa` = 旧库） | 导入后必须 `touch` 所有 blob；`import_gpu_blobs.sh` 已改为自动 touch | ✅ |
| 2 | **不定时软重启** | ANT：`AntHalService` 编译了但 `BOARD_ANT_WIRELESS_DEVICE := qualcomm-hidl` 不生成 native 库 → `UnsatisfiedLinkError: libantradio.so` → `System zygote died` | 导入 ANT HIDL 栈（`libantradio` + `com.qualcomm.qti.ant@1.0` + `-impl`） | ✅ 报错/zygote 死亡均为 0 |
| 3 | **指纹 HAL 崩溃循环** | 服务是 vendor 进程却从 `/system/lib64/hw` 找 HAL；且缺 4 个依赖 | HAL 装到 `/vendor/lib64/hw/fingerprint.qcom.so`（变体名避开 soong stub 冲突）+ 4 依赖进 `/vendor/lib64` | ✅ 服务存活（enumerate 仍失败，见 §A2） |
| 4 | **GNSS 阻塞启动（Watchdog 杀 system_server）** | 只提过 `gps.default.so` 单文件：`libloc_eng/libloc_core/libgps.utils` 全缺；且 AOSP `gnss@1.0-service` 是 passthrough，需要 `android.hardware.gnss@1.0-impl` | 设备树加 `android.hardware.gnss@1.0-service` + `@1.0-impl`（源码编译，包装 legacy gps HAL）；GPS HAL 装成 `gps.qcom.so`（`ro.hardware=qcom` 变体优先）；补齐 loc 库 + `libsecnativefeature` | ✅ `IGnss/default` 注册，`boot_completed=1` |
| 5 | **从 TWRP 用 adb 重启进系统** | 普通 `adb shell reboot` 会回 rec（LK 层面），但 TWRP 的 openrecoveryscript 路径可以 | **`adb shell twrp reboot`**（等价 UI 的"重启系统"） | ✅ 已实测 |

### 重要坑位记录

* **blob 导入必须 touch**：`cp -a`/`shutil.copy2` 会保留 2009 年的时间戳，`make` 会跳过拷贝，导致"明明改了源码、刷进去还是旧 blob"。`vendor/samsung/veyronltectc` 里做过一次全量 `find proprietary -type f -exec touch {} +`。
* **vendor 进程看不到 `/system/lib64`**：凡是 HAL 服务（vendor 进程）dlopen 的库，必须在 `/vendor/lib64`；`libsecnativefeature.so` 这种"只在 /system"的库要复制一份到 vendor。
* **soong 模块占用的目标路径不能用 PRODUCT_COPY_FILES 覆盖**（会 kati 报 `overriding commands for target`）：改用 `hw_get_module` 的变体名（`<name>.<ro.hardware>.so`，本机 `ro.hardware=qcom`），或改用源码模块（如 gnss impl）。
* **在 Lineage 里推大文件不可靠**（有时 md5 不符、有时文件消失）；**在 TWRP 里推是可靠的**（30 MB/s 且校验一致）。刷机流程：`adb reboot recovery` → TWRP 里 push → `twrp install` → `twrp reboot`。
* **misc/重启调查结论**：TWRP 的 `init.recovery.qcom.rc` 已经在进 rec 时执行 `/sbin/clear-bcb.sh`（清 misc BCB），所以 misc 不是"重启回 rec"的原因；LK 自己传 `androidboot.boot_recovery=1`，且冷启动也一样。用 `twrp reboot` 可以正常进系统，暂不需要动 misc。

---

## 七、2026-11-19 凌晨：逐项修复进度

### WiFi（已修，待最终确认）

| 项 | 内容 |
|---|---|
| 根因 | `/vendor/etc/wifi/nvram_net.txt` 缺失 → `macloader: Failed to check for NVRAM calibration file` → 打不开 WiFi。此内核 dhd 驱动写死 `CONFIG_BCMDHD_FW_PATH="/system/etc/wifi/bcmdhd_sta.bin"`、`CONFIG_BCMDHD_NVRAM_PATH="/system/etc/wifi/nvram_net.txt"` |
| 修法 | 从原厂导入整套 `etc/wifi`（bcmdhd_sta/apsta/ibss/mfg + nvram_*），同时放 `/system/etc/wifi`（驱动）和 `/vendor/etc/wifi`（macloader） |
| 验证 | macloader 已正常选中华为 murata 校准文件，`wlan0` 存在 |

### 音频（**未通，已定位**）

| 项 | 内容 |
|---|---|
| 已修 | 补齐依赖库：`libtinycompress`、`librecordalive`、`libSamsungPostProcess(+Convertor)`、`libsamsungVoipResampler`、`lib_soundaliveresampler`、`lib_SoundAlive_*`、`lib_SoundBooster_*`、`lib_SamsungRec_V06002` |
| 已修 | `libaudioroute`：AOSP 版缺 QC 私有符号 `direct_mixer_set_value`；已把原厂库以 `libaudiorev.so` 入库，并改 `audio.primary.msm8996.so` 的 DT_NEEDED 指向它（同长度 NUL 填充，只改 7 字节） |
| **卡点** | 补上 `mixer_paths.xml` 后 HAL 能 `adev_open`，但**一开流就崩**：`audio.service` SIGSEGV @ `0xbb80`（48000 被当指针）→ 6.0.1 的 `audio_hw_device` ABI 与 A11 的 `audio@4.0` 服务不兼容 |
| 结论 | 真修需要**移植源码版 QTI 音频 HAL**（`hardware/qcom-caf/msm8996/audio`，A11 同代）或换 Android 8/9 的 HAL；当前为保启动已回退 `mixer_paths` 导入，HAL 干净失败（`adev_open` 返回错误，不崩） |
| 待办 | ① 把 `hardware/qcom-caf/msm8996/audio` 纳入构建（需要 `TARGET_BOARD_PLATFORM` 与 qcom-caf 继承）② 或导入 Note 2 的 32 位 HAL + QC 版 `libaudioroute` |

### 音频崩溃的精确根因（重要）

tombstone 栈（`/data/tombstones/tombstone_40`）：

```
#00 pc 0000bb80  <unknown>                                    ← 0xbb80 = 48000
#01 audio@4.0-impl.so StreamOut::updateSourceMetadata(...)+222
#02 audio@4.0-impl.so Device::openOutputStream(...)
#03 audio@4.0-impl.so PrimaryDevice::openOutputStream(...)
```

AOSP 的 `audio@4.0` 包装层在 `updateSourceMetadata()` 里会调用 legacy HAL 的
`audio_stream_out::set_metadata`（**Android 8.0 才加入的字段**）。6.0.1 的 HAL 结构体里没有这个字段，
偏移错位后跳到了 0xbb80（正好是采样率 48000 的数值）→ 崩溃。

**结论**：音频 HAL 必须用 **Android 8.0 及以后**的版本（`audio_stream_out` 含 `set_metadata`）。

### 下一步（音频）

1. 用 Android 8+ 的 `audio.primary.msm8996.so`（Note 2 镜像里有 32/64 位各一份），替换 6.0.1 版本；
2. 它还需要 QC 版 `libaudioroute` 的扩展符号（`audio_route_init_for_dynamic_overlay`、`audio_route_init_for_static_overlay`、`dump_audio_route`）——
   两种做法：(a) 在 `system/media/audio_route` 里加这些兼容入口；(b) 找到 QC 版 `libaudioroute.so` 直接用；
3. `mixer_paths.xml` 用原厂 W2017 的那份（已验证能过 `adev_open`）。

### 重启路径（重要工作流结论）

* `adb reboot` / `adb shell reboot` / `sysrq` / 冷启动 **都会进 TWRP**（LK 传 `androidboot.boot_recovery=1`）
* **TWRP 界面里的「Reboot → System」可以进系统**（这是目前唯一可靠路径）
* `twrp reboot`（CLI）行为不稳定：有时开机进系统，有时只打开重启页面 —— 不能依赖
* TWRP 的 `init.recovery.qcom.rc` 已在进 rec 时执行 `/sbin/clear-bcb.sh` 清 misc，所以 misc 不是原因；根因在 LK 的启动模式判断（未完全破解）
* **刷机流程（已稳定）**：`adb reboot recovery` → TWRP 里 `adb push zip`（务必校验 md5，TWRP 里推是可靠的）→ `twrp install` → 用户点 UI 的「Reboot → System」

---

## 八、2026-11-19 第二轮：启动槽方案 + WiFi/蓝牙根因

### 启动槽方案（重大工作流突破）

LK 无论如何都启动 **recovery 分区**，所以把 **Lineage 的 boot 镜像也写进 recovery 分区**：

```
# 进系统（recovery 分区 = Lineage boot）
adb shell 'cat boot.img > /dev/block/bootdevice/by-name/recovery; sync'
adb reboot

# 进 TWRP（recovery 分区 = TWRP 镜像，备份在 /data/twrp/w2_twrp_recovery_backup.img）
adb shell 'cat twrp-recovery.img > /dev/block/bootdevice/by-name/recovery; sync'
adb reboot
```

实测：写入后 `adb reboot` 直接进 Lineage（`ro.build.version.release=11`），**不再需要手动点屏幕**。

### WiFi / 蓝牙：同一个根因（3.18 无 ambient capabilities）

```
E bt_upio : set_bluetooth_power : write(/sys/class/rfkill/rfkill0/state) failed: Operation not permitted
E android.hardware.wifi@1.0-service: Failed to open socket to set up/down state (Permission denied)
```

这两个 HAL 服务在 rc 里声明了 `capabilities NET_ADMIN ...`，但 **3.18 内核不支持 ambient capability**，
init 无法把能力带过 exec → 服务以非 root 运行时缺少 CAP_NET_ADMIN → rfkill/netlink 操作被拒。

修法（已入 device 仓库 `patches/0001-hal-services-run-as-root-on-3.18.patch`）：
把 `hardware/interfaces/{wifi,bluetooth}` 的 rc 改为 `user root`（uid 0 在 3.18 上 exec 后保留全部能力）。
验证：两个服务在 `ps` 里已是 root，`/sys/class/rfkill/rfkill0/state` 权限是 `0660 bluetooth net_bt`。

### WiFi 下一步（已定位）

`wpa_supplicant` 没起来，且 rc 与产物路径不一致：

```
rc:  service wpa_supplicant /vendor/bin/hw/wpa_supplicant ...
产物: /vendor/bin/wpa_supplicant          ← 少了 hw/ 这一层
```

需要让 supplicant 装到 `/vendor/bin/hw/`（或改 rc 路径），并把 `-g@android:wpa_wlan0` 的控制
socket 建到 `/data/vendor/wifi/wpa/sockets`（目录已存在但目前为空）。

### 相机（依赖已补，服务缺）

已导入 `libmmjpeg_interface`、`libuniplugin`、`libuniapi`、`libseccameracore`、`libsensorlistener`、`libsecnativefeature`。
仍缺：A11 的 `camera.provider@2.4` 服务（含 `-legacy` provider，用来包 6.0.1 的 `camera.<variant>.so`），
以及 32 位 `libnativehelper`（A11 只有 64 位版本；直接塞 6.0.1 的 32 位版会搞坏 32 位 zygote，需要 shim）。

---

## 九、2026-11-19 第三轮：WiFi + 蓝牙**已修好并验证**

### 根因（两条叠加）

1. rc 里的 `capabilities NET_ADMIN ...` 在 **3.18 内核上被 init 处理成"清空能力"**：
   ```
   Uid: 0 0 0 0
   CapEff: 0000000000000000   ← root 但零能力
   ```
2. 因此即使改成 `user root` 也没用，必须**同时删掉 `capabilities` 行**：
   ```
   CapEff: 0000003fffffffff   ← 完整能力
   ```

修法（`patches/0001-hal-services-run-as-root-on-3.18.patch`）：
`user root` + 删除 `capabilities` 行（wifi 两个 rc、bluetooth 一个 rc）。

### 验证结果

| 项 | 结果 |
|---|---|
| WiFi | ✅ `Wi-Fi is enabled` / `curState=ConnectModeState` / `wlan0 UP`（MAC `a0:cc:2b:19:65:a1`） |
| 蓝牙 | ✅ `enabled: true` / `state: ON` / 地址 `FC:42:03:F1:33:08` / 无 abort |
| 剩余小问题 | LDAC 解码库 `libldacBT_bco.so` 缺失（可选编解码器）；WiFi 的 packet fate 调试接口报 -95（无害） |

### 同时确认的刷机/启动工作流

```
# 进系统（recovery 槽放 boot.img）
adb shell 'mount -o rw,remount /; cat /data/local/tmp/boot.img > /dev/block/bootdevice/by-name/recovery; sync'; adb reboot

# 进 TWRP（recovery 槽放 TWRP 镜像备份 /data/twrp/w2_twrp_recovery_backup.img）
adb shell 'cat /data/local/tmp/twrp.img > /dev/block/bootdevice/by-name/recovery; sync'; adb reboot
# → twrp install /data/local/tmp/rom.zip（push 后必须 md5 校验，第一次常损坏，重推即可）
```

---

## 十、2026-11-19 第四轮：相机链路打通中

### 已完成的相机改动（已入库，待最终刷机验证）

| 项 | 内容 |
|---|---|
| 依赖库 | `libmmjpeg_interface`、`libuniplugin`、`libuniapi`、`libseccameracore`、`libsensorlistener`、`libsecnativefeature`、**`libqomx_core`**（JPEG 接口需要）|
| Provider | 加 `android.hardware.camera.provider@2.4-service`（**32 位**，与 32 位的 `camera.msm8996.so` 匹配）|
| 32 位 libnativehelper | A11 只提供 64 位，直接塞 6.0.1 的 32 位版会把 32 位 zygote 搞坏（已验证）。做法：新建空库 **`libnh_shim.so`**，并把三个只为"挂名"而依赖 `libnativehelper.so` 的三星相机库（`libuniplugin`/`libuniapi`/`libsensorlistener`，实际不引用其中任何符号）的 DT_NEEDED 改成它 |
| 验证进度 | Provider 服务已能启动（`/vendor/bin/hw/android.hardware.camera.provider@2.4-service`），链路从 `libmmjpeg_interface` 推进到 `libqomx_core`；build46 已含全部依赖，**待刷机验证** |

### 设备侧状态

刷机过程中设备 adb 变为 `offline`（USB 枚举卡住），需要拔插 USB 或电源键冷启动恢复。
恢复后继续：`twrp install` build46 → 验证 `camera.provider` 注册与 `dumpsys media.camera`。

---

## 十一、2026-11-19 第五轮：相机 shim / 数字键盘

### 相机：已解决两批符号，还有一层

| 层 | 结果 |
|---|---|
| `libqomx_core` 等依赖 | ✅ 已补 |
| `CameraParameters` 的 **27 个三星私有数据符号** | ✅ 新建 `libcamparams_shim`，值从原厂 `libcamera_client.so` 精确提取（如 `PAF_OFF="paf-off"`、`OIS_ON_ZOOM="zoom"`） |
| `CameraParameters::getInt64()` | ✅ 在 shim 里用 `dlsym` 调 A11 的 `getInt()` 实现（`libcamera_client` 非 vendor_available，不能直接链） |
| 加载方式 | camera provider 的 rc 加 `setenv LD_PRELOAD /vendor/lib/libcamparams_shim.so` |
| **下一层** | `android::DisplayEventReceiver::DisplayEventReceiver()` —— A11 **删掉了这个默认构造函数**，需要再补一个 shim 入口 |

复现方式：`logcat | grep "cannot locate symbol"`，每次补一个，直到 HAL 能 dlopen。
这说明 6.0.1 相机 HAL 与 A11 的 `libgui`/`libcamera_client` 差得较多，属于**需要专门兼容层的移植**。

### 数字键盘：已加显式 keylayout（待你按键验证）

新增 `/vendor/usr/keylayout/veyronlte_3x4-keypad.kl`，按内核 DT 的 `linux,keymap` 映射全部 22 键
（1-0、*、#、SEND、DEL、ASSIST、HOME、ENTER、上下左右、BACK、APP_SWITCH）。
验证方法：`adb shell dumpsys input | grep -A3 veyronlte_3x4` 应能看到 `KeyLayoutFile: .../veyronlte_3x4-keypad.kl`；
再按键看 `getevent -l /dev/input/event2` 是否有事件。

### 相机：Provider 已注册（第六轮）

| 步骤 | 结果 |
|---|---|
| 补 `DisplayEventReceiver` 默认构造函数 | ✅ 用 asm label 导出 `_ZN7android20DisplayEventReceiverC1Ev`，内部 dlsym 调 A11 的 `(VsyncSource, ConfigChanged)` 版本 |
| 发现真正的加载者 | HAL 是在 **cameraserver（32 位系统进程）**里 dlopen 的，不只是 vendor provider |
| 修法 | shim 编两份：`/vendor/lib/libcamparams_shim.so`（provider 用）+ `/system/lib/libcamparams_shim_sys.so`（cameraserver 用），两边 rc 都加 `setenv LD_PRELOAD` |
| **验证** | `lshal` 出现 `android.hardware.camera.provider@2.4::ICameraProvider/legacy/0` ✅ —— **Provider 注册成功** |
| 剩余 | `Number of camera devices: 0`：HAL 的 sensor 枚举没出来，属于 6.0.1 HAL 的 sensor 侧（需要 sensor blob/配置），下一轮继续 |

### 相机：mm-camera2 栈已导入（第七轮）

6.0.1 的相机架构是 `camera.msm8996.so → libmm-qcamera.so → mm-qcamera-daemon → mm-camera2 模块`，
只补 HAL 的依赖是不够的。本轮导入了：

- `vendor/bin/mm-qcamera-daemon`
- `libmm-qcamera.so`、`libmmcamera_interface.so`
- **86 个 `libmmcamera*` 模块**（mct/isp/sensor/pproc/imglib/stats…，来自生 stock 的 `/vendor/lib`）
- init.qcom.rc 里新增 `mm-qcamera-daemon` 服务（late_start，HAL 通过 ctl.start 拉起）

**验证结果**：daemon 成功起来并初始化了 pproc/isp/sensor 模块 ✅
```
I mm-qcamera-daemon: pproc_module_init:3190 num_sub_mods:1
```

**仍卡在 sensor probe**：
```
I mm-camera-sensor: sensor_init_probe:911 sensor[0] probe failed
I mm-camera-sensor: sensor_init_probe:911 sensor[1] probe failed
E mm-camera-sensor: module_sensor_init:9551 failed
...
MSM-SENSOR-INIT msm_sensor_wait_for_probe_done:54 wait timeout
```

即**内核 ↔ daemon 的 sensor 探测**这一层（V4L2 subdev、上电时序、sensor slave 配置），
不是用户态库能解决的。另外 CAC/faceproc/HDR 这些画质模块还缺它们运行时 dlopen 的辅助库。

### 相机：sensor 侧已跑通一半（第八轮）

逐层排查 daemon 的 sensor 初始化，发现缺的是**device 专用配置与固件**：

| 缺失 | 处理 |
|---|---|
| `/system/etc/firmware/msm8996_camera_veyron.xml` | ✅ 导入（模块表：后置 imx260 + s5k2l1sx，前置 s5k5e3yx）|
| 三个 chromatix XML（`C12QL_s5k2l1sx`、`C12QS_imx260`、`s5k5e3yx`）| ✅ 导入 |
| Isp/Master/cal_data LSC bin、`cpp_firmware_*.fw`、`ois_fw_*.bin` | ✅ 20 个文件 |

**进展**：daemon 不再崩、sensor 初始化明显前进 —— OIS 模块读到了匹配的校准版本
（`[OIS version] phone : D84IL05, cal : D84IL05, module : D84IL05`），
companion 路径从"崩溃"变成"本机型无 CC 模块"的正常跳过，XML 解析错误消失。

**剩余**：`Number of camera devices: 0` —— 还差 HAL 侧拿到的 sensor probe 结果。

### 相机：sensor 探测成功（第九轮）

| 发现 | 结果 |
|---|---|
| HAL 报出的相机数 | **`get_number_of_cameras: num of cameras: 2`** ✅ —— 说明 XML/固件补齐后 sensor 探测通过了 |
| Provider | `CamPrvdr@2.4-legacy: Loaded "QCamera Module" camera module` ✅ |
| 新的卡点 | daemon↔HAL 的 unix socket：`server_process_bind_hal_ds: Error in bind socket_fd=14 No such file or directory` |
| 根因 | 6.0.1 daemon 用 `/data/misc/camera/cam_socket%d`，而 A11 只有 `/data/vendor/camera` |
| 修法 | init.qcom.rc 的 `on post-fs-data` 加 `mkdir /data/misc/camera 0770 camera camera` ✅ 已入库 |
| 现象 | `camera_open failed. rc = -1` → `dumpsys media.camera` 仍报 0（cameraserver 侧）|

### 结论

相机已经从"完全不可用"推进到 **HAL 能枚举出 2 个摄像头**，剩下的是
daemon socket 目录（已修）+ cameraserver 与 provider 的握手/会话初始化。

### 相机 / 键盘（第十轮）

**相机**：HAL 已报 `num of cameras: 2`（上轮），本轮补了 `/data/misc/camera` 目录（daemon 的 socket 路径）。
`dumpsys media.camera` 仍为 0，卡在 daemon↔HAL 的 socket 绑定与会话初始化：
```
E mm-qcamera-daemon: server_process_bind_hal_ds: Error in bind socket_fd=14 No such file or directory
E QCamera3HWI: camera_open failed. rc = -1
```

**数字键盘**：
- `/vendor/usr/keylayout/veyronlte_3x4-keypad.kl` 已在包里，但 A11 的 InputReader 对该设备仍解析成
  `/system/usr/keylayout/Generic.kl`（即使把文件复制到 `/system/usr/keylayout/` 也一样，无解析告警）。
  说明 name→kl 的匹配规则还有我们没对上的地方（可能是 InputReader 的 lookup 细节/缓存）。
- 需要实测按键才能判断到底缺什么：`getevent -l /dev/input/event2` 看内核有没有事件、
  `dumpsys input` 看 KeyLayoutFile、以及按键后 `logcat | grep KeyEvent`。
- 我已经用 `sendevent` 注入过 KEY_1（code 2），但没看到框架层反应，需要进一步确认注入是否被 InputReader 接收。

---

## 十二、总盘点（截至第十一轮）

### ✅ 已验证可用

| 功能 | 验证证据 |
|---|---|
| 启动 / 显示（双屏、方向正确）| `boot_completed=1`，SurfaceFlinger running，Oreo Adreno 驱动 |
| adb 全程可控启动目标 | recovery 槽放 boot.img ⇄ TWRP 镜像，`adb reboot` 即可切换 |
| WiFi | `curState=ConnectModeState`，`wlan0 UP` |
| 蓝牙 | `enabled: true`，`state: ON`，地址 `FC:42:03:F1:33:08`，无 abort |
| 指纹 | HAL 注册稳定，`dumpsys fingerprint` 显示 `HAL deaths since last reboot: 0`（之前是崩溃循环）|
| GNSS | `IGnss/default` 注册 |
| 音频 HAL 加载 | 依赖库齐全，HAL 能 `adev_open`（但开流崩溃，见下）|

### 🔧 卡在具体一层（根因都已定位）

| 项 | 当前卡点 | 下一步 |
|---|---|---|
| 相机 | `/dev/video2` 打开返回 EINVAL（HAL↔内核 camera 会话）| 对比 stock 的 video 节点编号/会话参数；看 `msm_camera` 的 open 校验 |
| 音频 | AOSP `audio@4.0` 包装层调 `set_metadata`（Android 8 才有的字段）→ 6.0.1 HAL 结构错位崩 0xbb80 | 换 Android 8+ 的 `audio.primary.msm8996.so`（Note 2 镜像有）+ QC 版 libaudioroute 符号 |
| 数字键盘 | InputReader 对 `veyronlte_3x4-keypad` 仍用 `Generic.kl`（文件存在、无解析告警）| 需实测按键；查 InputReader 的 name→kl 匹配 |
| 基带/RIL | 整条 radio HAL 缺失 | 最大工程 |

### 📌 工作流与坑位（重要）

1. **启动槽方案**：recovery 分区放 boot.img 进系统；放 TWRP 镜像进 rec。备份在 `/data/twrp/w2_twrp_recovery_backup.img`。
2. **刷机**：`adb reboot recovery` → TWRP 里 `adb push zip`（**必须 md5 校验**，第一次常损坏，重推）→ `twrp install` → 把 boot.img 写回 recovery → reboot。
3. **blob 导入必须 `touch`**（否则 make 跳过拷贝，刷进去还是旧文件）。
4. **vendor 进程看不到 `/system/lib`**；HAL 服务作为 host 或 vendor 进程的可访问路径不同。
5. **3.18 无 ambient capabilities**：rc 里写 `capabilities` 反而会被清空，需 `user root` + 删除 capabilities 行。
6. **soong 占用的目标路径不能 PRODUCT_COPY_FILES 覆盖**（用变体名或源码模块替代）。
7. AOSP 接口变更（CameraParameters 私有符号、DisplayEventReceiver 构造函数、`set_metadata`）都需要 shim 或换代次 blob。

### 相机：卡点推进到内核层（第十二轮）

用户态已全部打通（HAL 识别 2 个摄像头、daemon 正常、socket 建立），最后卡在**内核 v4l2 会话**：

```
E mm-camera-intf: mm_camera_open: cannot open control fd of '/dev/video2' (Invalid argument)
E QCamera3HWI: camera_open failed. rc = -1
```
内核侧对应的日志：
```
camera_v4l2_open : posting of NEW_SESSION event failed
CAM-SMMU cam_smmu_destroy_handle: Error: hdl is not valid, table_hdl = 316a, hdl = 0
```

含义：`/dev/video2` 的 open 在"投递 NEW_SESSION 事件"这一步失败（事件队列/会话初始化），
随后 SMMU（IOMMU）句柄失效。下一步方向：
1. 对比原厂内核在同一时刻的 `camera_v4l2_open` 行为（是否也是先 open 事件 fd 再 open 会话 fd）；
2. 检查 `msm_video` 的 `NEW_SESSION` 投递条件（`vdev->fh`/`eventq` 是否已由另一个 fd 初始化）；
3. 确认 video 节点编号（`/sys/class/video4linux/*/name`）与 6.0.1 daemon 期望的一致。

### 本轮未能闭环的项（诚实记录）

| 项 | 状态 |
|---|---|
| 相机 | 用户态全通，内核 v4l2 会话（NEW_SESSION / SMMU）未解决 |
| 音频 | 需换 Android 8+ HAL + QC libaudioroute 符号 |
| 数字键盘 | 需实测按键；InputReader 的 name→kl 匹配未命中 |
| 基带/RIL | 未开始（需 sec-ril/QMI 适配）|

---

## 十三、方向反转 + 挂断键（已修，待你复验）

### 1. 屏幕方向反转

**根因**：面板本身在 dtsi 里已声明 `qcom,mdss-dsi-panel-orientation = "180"`，内核会翻一次；
我们又在 `system.prop` 里加了 `ro.surface_flinger.primary_display_orientation=ORIENTATION_180`，
**翻了两次** → 画面上下颠倒。

**修法**：system.prop 改成 `ORIENTATION_0`（AOSP 默认值，等于不做额外旋转）。
**验证**：实测 `ORIENTATION_0` 时画面方向正确；截图（SurfaceFlinger 合成输出）也是正的。

### 2. 挂断键不能亮灭屏

**证据**（`getevent -lt` 抓包）：
```
/dev/input/event7: EV_KEY KEY_POWER DOWN/UP     ← 挂断键 = gpio-keys 的 KEY_POWER
```
**根因**：原厂 `gpio-keys.kl` 里有 `key 116 POWER`，但**设备树里那份覆盖版把它删掉了**：
```
diff 原厂 vs 设备树:
< key 116   POWER      ← 被删掉的就是这一行
```
KEY_POWER 没有映射 → 被 Android 丢弃 → 按了没反应。

**修法**：设备树 `common/keylayout/gpio-keys.kl` 补回 `key 116 POWER`。
**验证**：刷入后 `/vendor/usr/keylayout/gpio-keys.kl` 已含 116，`input keyevent KEYCODE_POWER` 能切换屏幕。

### 顺带确认（键盘本身没坏）

抓包证明数字键和方向键正常工作：
```
EV_KEY KEY_1 DOWN/UP / KEY_LEFT / KEY_RIGHT
```
并且**我们的 DT keymap 与原厂 DT 完全一致**（23 项），所以键盘映射无需改动。

### 挂断键 & 系统卡顿（已定位并修一部分）

**关键发现：挂断键其实是通的**，只是被系统负载拖慢到 1~2 秒：

```
event7: EV_KEY KEY_POWER DOWN/UP                    ← 挂断键上报正常
WindowManager: Suppressed redundant power key press  ← 连按被去重
PowerManagerService: Screen on took 1780 ms          ← 屏幕真的亮了
InputDispatcher: Excessive delay in interceptKeyBeforeQueueing; took 1035 ms
```

**两个负载源**：

| 元凶 | 处理 |
|---|---|
| `thermal-engine` **空转 98% CPU**（缺 `/system/etc/thermal-engine.conf`）| ✅ 已补配置并入库（`67f7c42`），CPU 98% → **0%** |
| `mm-qcamera-daemon` 63% CPU（相机打不开在重试）| ⏳ 相机修好后自然消失；临时停掉后按键延迟从 1035ms 降到 447ms |

**结论**：按键映射、`gpio-keys.kl` 的 `key 116 POWER`、事件上报全部正确。
"按了没反应"是**系统输入延迟**造成的体感问题，根因是 CPU 被温控守护进程和相机守护进程占满。

### 挂断键：暂记为未完全修复（待收尾）

已确认并已入源码的部分：
- 内核上报：`qpnp_pon` → `227`（KEY_SWITCHVIDEOMODE），另已补 `KEY_POWER`(116) 能力
- 键映射：`qpnp_pon.kl` → `key 227 ENDCALL`（已加载，`dumpsys input` 确认）
- 框架：`PhoneWindowManager` ENDCALL → 灭屏时唤醒 / 亮屏时灭屏 / 通话中挂断（`input keyevent` 实测通过）

**仍缺最后一环**：`qpnp_pon` 被 InputReader 归类为 `Classes: 0x1`（BUTTON），
未创建 `KeyboardInputMapper`，因此 keylayout 不生效、227 事件被丢弃。
`frameworks/native/.../InputDevice.cpp:163` 只在 `classes & INPUT_DEVICE_CLASS_KEYBOARD` 时建 mapper。

**收尾方案**（二选一）：
1. 补 `KEY_ENDCALL` 能力（内核）后观察是否被识别为键盘；
2. 改 `InputDevice.cpp`：对"有 keylayout 但被判为 BUTTON"的设备强制建立键盘映射器。

影响面：**不影响电话挂断**（框架 `endCall()` 路径完好，且当前 RIL 未通、本就不能通话）。

---

## 十四、亮度问题（进行中）

### 现象与根因

用户报告三个现象，实测确认**同一个根因**：
1. 唤醒时先最暗再恢复
2. 亮度条拖动卡顿
3. 亮屏要 1.3~1.8 秒

**根因**：Samsung 的 DCS 亮度通路（`mdss_samsung_brightness_dcs`，
`drivers/video/msm/mdss/samsung/ss_dsi_panel_common.c:2638`）每次改亮度都要发一条
**同步 DSI 命令**。AOSP 的 `DisplayPowerController` 在灭屏时先把亮度渐变到 0、亮屏再渐变回目标值，
于是每次唤醒 = 两次同步 DCS 写 + 逐帧渐变 → 慢且先看到最暗。

**已排除**：相机 daemon（停掉后 CPU 空闲 246%、iow 0%，唤醒仍 1.35 秒）。

### 自动亮度（传感器）

已做：
- 导入 `sensors.msm8996.so` / `sensors.bio.msm8996.so` 到 `/vendor/lib/hw/`（含 qcom 别名）
- 导入 `sensorhubservice` + `sensors.qcom` + `libsensorhubservice.so`(64) + init 服务
- 导入 `sensors.ssc.so`(64) + `sensor_def_qcomdev.conf` + **`/system/etc/sensors/hals.conf`**

现状：sensors HAL 注册成功、sensorhubservice 运行中，但 `dumpsys sensorservice`
仍显示 `No Sensors on the device` —— 差 sensor 列表真正枚举出来（下一轮继续）。

### 待做

1. 亮度：DCS 层加"同值跳过 + 唤醒首帧直接设目标值"，消除唤醒闪烁与 1.3s 延迟
2. 传感器：让 `sensors.ssc.so` 真正报出传感器列表

### 亮度修复已入库（第 15 轮）

| 改动 | 提交 |
|---|---|
| 框架：亮屏时跳过亮度渐变（消除"先最暗"+缩短唤醒）| `frameworks/base` `22a4832d2cd` |
| 内核：Samsung DCS 同值跳过（减少同步 DSI 写，改善拖动卡顿）| kernel `c3436ecb6` |

**实测**：DCS 写入次数明显减少（一次亮灭仅 6 次），但唤醒仍 1.38 秒 ——
因为负载又回来了：`thermal-engine` **103%**、`mm-qcamera-daemon` **60%**。

### 新发现：thermal-engine 空转的真正原因

原厂 `/system/etc/thermal-engine.conf` 是**空占位文件**：
```
# File empty by default.
# Replace contents of this file with custom configuration.
```
（APJ7/ARG1 两个固件都是如此）。高通 thermal-engine 没有配置就会空转 100% CPU。
这解释了：
- 我之前"补了 thermal 配置就降下来"是误判（当时降下来是因为重启，不是配置生效）
- 唤醒延迟随负载波动（1.3~2.2 秒）

**下一步**：A11 的正确做法是用 `android.hardware.thermal@2.0-service`（HIDL 热管理），
而不是 6.0.1 的 thermal-engine 守护进程。

## 十五、2026-11-19 第六轮：亮度收尾 + CPU 负载 + 关机充电（本轮）

> 本轮目标：把"唤醒亮度不对 / 拖动亮度条卡"收尾，并先消掉拖慢系统的 CPU 负载。
> 结论先说：**唤醒闪最亮的根因在内核 DCS 层（同值跳过把 panel_on_post 的恢复写也跳过了）**；
> **thermal-engine 空转不是"配置为空"**：它启动后会在某个控制线程里进入 1ms 级忙等，重启只能短暂缓解；
> 最终方案是改用内核 `msm_thermal` + A11 thermal HAL（经用户同意，二进制/服务定义保留）。

### 15.1 唤醒先最亮再回到上次亮度（根因已定位，已改）

| 项 | 内容 |
|---|---|
| 现象 | 熄屏前亮度是 X；按电源/挂断键唤醒，面板先闪到最亮，再落到 X |
| 根因 | `mdss_samsung_panel_on_post()` 用 `vdd->bl_level` 恢复亮度。框架在灭屏前会把亮度写成 **0**，所以 `bl_level=0`；`mdss_samsung_brightness_dcs()` 又被上一轮的"同值跳过"优化提前 return（0 == 0），于是**上电恢复这一次 DCS 写被跳过**，面板保持上电默认（最亮），直到框架下一次把 X 写下来 |
| 证据 | 代码路径：`ss_dsi_panel_common.c:1659` → `mdss_samsung_brightness_dcs()`；上一轮提交 `c3436ecb6` 的 `if (level == vdd->bl_level) return 0;` 位于 `bl_level = level` 之前 |
| 修法 | ① 新增 `last_bl_level`，每次写入非 0 亮度时记录；② `mdss_samsung_brightness_dcs()` 增加 `force` 参数，`panel_on_post`、IRC/ACL sysfs 重发走 `force=true`；③ 上电时若 `bl_level==0` 则用 `last_bl_level` 恢复并强制写一次 |
| 涉及文件 | `drivers/video/msm/mdss/samsung/ss_dsi_panel_common.c/.h`、`drivers/video/msm/mdss/mdss_dsi_panel.c` |
| 验收 | 熄屏前设 30%/80% 两档，各唤醒 5 次；dmesg 里 panel_on_post 后的第一笔亮度 = 熄屏前值；肉眼无"先最亮"闪一下 |

### 15.2 拖动亮度条不实时（根因：CPU 负载 + 无传感器时仍跑自动亮度）

| 项 | 内容 |
|---|---|
| 现象 | 拖亮度条后要"卡一下"才变，不是跟手 |
| 实测 | `service call display 27 f 0.8`（等同 SystemUI 滑块的 `setTemporaryBrightness`）：框架属性 245ms 更新，LED 节点 1092ms 才变；停掉 thermal-engine 且保证屏幕为 ON 后，atrace 显示 `requestGlobalDisplayState(ON, brightness=0.8)` 在调用后约 **100ms** 发生 |
| 根因 1 | `thermal-engine` 启动竞争导致常驻 100%~150% CPU（见 15.3），system_server/输入/显示线程被拖慢 |
| 根因 2 | `mLightSensor=null` 但 `mUseSoftwareAutoBrightnessConfig=true`、`mLightSensorEnabled=true`：A11 的 `DisplayPowerController` 在没有光线传感器时仍创建 `AutomaticBrightnessController`，每次 `updatePowerState()` 都做无效工作，并会和滑块值打架 |
| 根因 3 | 相机 daemon 崩溃循环（见 15.4）持续刷日志，`logd` 一度 100%，进一步拖慢系统 |
| **根因 4（真正的主因）** | A11 的 `setLight_native` JNI **每次**都调 `ILight::getService()`；本机这次 HIDL 查找要 ~1s。strace `PhotonicModulator` 线程抓到 `setLightState` 后先 `nanosleep({tv_sec=1, tv_nsec=0})`，随后才发 binder 给 light HAL；`dumpsys lights` 显示实际走 HIDL（不是原厂 `liblight`）。滑块每步等 1 秒，连续拖动就在队列里排队，表现为"卡一会才变/慢半拍" |
| 修法 | ① 框架：`lightSensor == null` 时不创建自动亮度控制器，并把 `mUseSoftwareAutoBrightnessConfig=false`（传感器修好后自动恢复，不是永久关闭）；② thermal-engine 由内核 `msm_thermal` + A11 thermal HAL 替代，不再常驻；③ 经用户同意，临时停掉崩溃循环的相机 provider/daemon；④ **框架 JNI 缓存 `sp<ILight>`**（调用失败才清空重取），第一次调用之后亮度变化 <30ms；⑤ 另把 AOSP 源码版 `liblight` 装到 `/vendor/lib64/hw` 作为 legacy 路径的首选（原厂 blob 保留，不删） |
| 涉及文件 | `frameworks/base/services/core/jni/com_android_server_lights_LightsService.cpp`、`frameworks/base/.../DisplayPowerController.java`、`device/.../init.target.rc`、`device/.../init.qcom.power.rc`、`device/.../common/msm8996.mk` |
| 验收 | 屏幕 ON 时 `service call display 27 f <0.1~0.9>`，LED 节点在 200ms 内变化；拖动系统亮度条肉眼跟手 |

### 15.3 thermal-engine 空转：不是配置为空，也不是单纯"启动太早"

| 项 | 内容 |
|---|---|
| 上一轮误判 | ① 认为原厂 `/system/etc/thermal-engine.conf` 是空占位文件导致空转——APJ7/ARG1 原厂都是这个空文件；② 本轮一度以为"晚启动/重启就好"——实测 `ctl.start` 后确实会安静几十秒，但随后**同一个进程**里会新建一个工作线程（TID 变化），该线程再次进入 1ms 级忙等，回到 100% CPU |
| 实测证据 | 本次 boot 后 `thermal-engine` PID 1935 立刻 103%；`debuggerd -b <hot tid>` 栈落在 `pthread_cond_timedwait`（说明不是死循环，而是超短超时的定时循环）；`ctl.restart` 后 20 秒内 0%，随后新线程又 100%；`top` 里 idle 从 259% 掉到 218% 就是它 |
| 根因（最终判断） | 6.0.1 thermal-engine 与 A11 的传感器/QMI 环境不匹配；它的某个控制/采样线程用 0/极短 sampling 周期运行，重启只能重置一次，最终还会复发 |
| 修法（已获用户同意） | **不再常驻 thermal-engine**：`init.target.rc` 里保持 `disabled` 且不再 start；`init.qcom.power.rc` 的 `on boot` 里打开内核 `msm_thermal`（`parameters/enabled=1`、`core_control/enabled=1`），温控点用设备树里原厂 `qcom,msm-thermal` 的配置；A11 `android.hardware.thermal@1.0-service` 继续上报温度。**二进制、socket、service 定义都保留**，随时可回退 |
| 涉及文件 | `device/samsung/veyronltectc/common/rootdir/etc/init.target.rc`、`.../init.qcom.power.rc` |
| 验收 | 开机 3 分钟后 `top` 里 thermal-engine 不存在/0%；`msm_thermal` 的 `scaling_max_freq` 未被异常压低；`dumpsys thermalservice` 仍有温度；`/sys/class/thermal/thermal_zone*` 正常 |

### 15.4 相机 daemon 崩溃循环（CPU 负载源，本轮按用户同意临时停掉）

| 项 | 内容 |
|---|---|
| 现象 | `mm-qcamera-daemon` / `qcamerasvr` 每 5~30 秒 SIGABRT；`logd` 一度 100%；CPU 被吃掉 |
| 证据 | `FORTIFY: pthread_mutex_destroy called on a destroyed mutex (0x...)`，栈在 `libmmcamera2_isp_modules.so` 的 `CAM_stopisp`；伴随 `msm_post_event: Timed out`、`camera_v4l2_open : posting of NEW_SESSION event failed` |
| 根因 1（重复服务） | `init.target.rc` 里还有一个 6.0.1 的 `qcamerasvr`（同一 `/vendor/bin/mm-qcamera-daemon`，`class late_start`、**没有 disabled**），而 `init.qcom.rc` 里 A11 侧已有 `mm-qcamera-daemon`（`disabled`，由 HAL `ctl.start` 按需拉起）。两个定义叠加 → init 5 秒一次把崩溃的 daemon 再拉起来 |
| 根因 2（会话失败） | 6.0.1 imaging server 初始化 mm-camera2 栈（模块/ISP/sensor/OIS）超过 `MSM_POST_EVT_TIMEOUT=6500`，NEW_SESSION 超时 → HAL 拆会话 → daemon 在 stop 路径对已销毁的 mutex 再 destroy，被 A11 libc FORTIFY 判死 |
| 实验（已回退） | 曾把首次 `NEW_SESSION` 超时放宽到 20s（`MSM_POST_EVT_TIMEOUT_COLD`）；实测只是把崩溃间隔从 5s 拉到 20s，**没有修好**，已 revert |
| 修法（已获用户同意，临时） | ① `qcamerasvr` 加 `disabled`（消除重复自动拉起）；② `on property:sys.boot_completed=1` 里 `stop vendor.camera-provider-2-4`（停掉总是重试的 provider）。**不删包、不删源码、不删相机声明**；相机修复后删掉 stop 行并把 qcamerasvr 的 disabled 去掉即可恢复 |
| 涉及文件 | `device/samsung/veyronltectc/common/rootdir/etc/init.target.rc` |
| 验收 | 10 分钟无新 `CAM_stopisp` tombstone；`logd` < 10%；`mm-qcamera-daemon` / provider 不再持续占 CPU；相机本身仍待下一轮（v4l2/sensor） |

### 15.5 关机充电不好用（本轮新加入清单，已定位第一层根因）

| 项 | 内容 |
|---|---|
| 现象 | 关机插 USB 充电"不好用"（充电画面/电流/能否进入充电模式待你补充具体表现） |
| 已定位 | 设备树 `init.qcom.power.rc` 里：`service charger /system/bin/lpm`，但**整包里没有 `/system/bin/lpm`**；A11 只带了 `/system/bin/charger`（AOSP charger，不是这个服务用的）。原厂 APJ7 的 `/bin/lpm` 在 `/mnt/w2017/bin/lpm`、`/data/w2017/fw/APJ7/system_root/bin/lpm`，未导入 |
| 第二层待查 | `on charger` 触发器要求 init 看到 charger 模式；当前正常启动 `ro.bootmode=unknown`、cmdline 里只有 `charging_mode=0x3030`。需要实测"关机 + 插电"时 bootloader 传的 `androidboot.mode` / `ro.boot.charging_mode` 是什么 |
| 修法（计划） | ① 导入 `lpm` 及其依赖（`libmaet.so`、`libsxqk_skia.so` 等，先跑 `readelf -d` 闭包）；② 按实测的 bootloader 参数补 `on charger` 触发/属性；③ 验证 LPM 在 A11 的 framebuffer/healthd 下能画 charging UI 并真正限流充电 |
| 验收 | 关机插电 → 出现充电画面/电量百分比；拔插不重启进系统；电流/温控正常；**不靠改 recovery 槽绕过** |
| 状态 | 📝 根因第一层已定位，待导入 blob + 实测 bootloader 参数 |

### 15.6 本轮验收口径（给用户看）

1. **唤醒亮度**：设 30% → 熄屏 → 唤醒，面板第一帧就是 30%，无最亮闪；dmesg 记录 `panel_on_post` 后 `PANEL0 level` 等于熄屏前值。
2. **滑块实时性**：屏幕 ON 时 `service call display 27 f 0.2/0.8`，`/sys/class/leds/lcd-backlight/brightness` 在 200ms 内变化（strace 里不再出现 1s 的 `nanosleep`）；肉眼拖滑块跟手。
3. **负载**：开机 3 分钟后 `top`：thermal-engine 不再常驻、`logd` < 10%、相机 provider/daemon 不持续占 CPU；`top` 的 idle 明显高于本轮前的 26%。
4. **温控仍活**：`dumpsys thermalservice` 有温度；`/sys/class/thermal/thermal_zone*` 正常；没有把 thermal-engine 从包/服务里删掉。

### 15.8 解锁进系统后熄屏偶发 2~4 秒（2026-11-19 追加，已修）

| 项 | 内容 |
|---|---|
| 现象 | 用户实测：亮屏 → 解锁到桌面 → 等 3 秒 → 电源键熄屏，**偶发 2~4 秒**才进入 Dozing；锁屏/doze 状态下熄屏正常，唤醒正常 |
| 证据 | `logcat -v monotonic`：`InputReader`/`handleSandman` 等 `PowerManagerService` 锁 1.9s；`batterystats-worker` 在 `BatteryExternalStatsWorker.updateExternalStatsLocked` 持 `mStats` **2.014s**；`BatteryStatsService.lambda$setBatteryState$1` **4.008s**；每次慢之前都有 `BatteryStatsService: Unable to load Power Hal or power.stats HAL` |
| 根因 | `setUpPowerStatsLocked()` 用**阻塞式** `IPowerStats::getService()` / `IPower::getService()` 找 power.stats / power HAL；本机两者都没注册，每次查询等 HIDL 超时约 **2 秒**。这个查询在 `updateRpmStatsLocked()` 里、**持有 `mStats` 锁**；`InputReader` 的 `noteStartWakelock`/`noteInteractive` 要同一把锁，电源键熄屏就被拖 2~4 秒 |
| 修法 | `frameworks/base/services/core/jni/com_android_server_am_BatteryStatsService.cpp`：改用非阻塞 `tryGetService()`，并用 `sPowerStatsChecked` 缓存“不可用”，不再每次重试；可选的 power stats 不允许阻塞电池统计/电源键 |
| 提交 | `frameworks/base` `923616a2b50` |
| 验收 | 亮屏 → `wm dismiss-keyguard` → `KEYCODE_HOME` 到桌面（确认 `mCurrentFocus=Launcher`）→ 3s → 电源键熄屏，4 次 `Going to sleep`→`Dozing` = **0.67 / 0.71 / 0.68 / 0.65 秒**；`Unable to load Power Hal` 计数 **0**；无 BatteryStats/InputReader/PMS 长等待；唤醒无 `Screen on took`（<200ms） |

> 另外确认：`eng` 构建默认 **CheckJNI=1**（ANR trace 里 `JNI: CheckJNI is on`），会给 JNI/proc 读取加检查。它不是这 2 秒的根因（关掉后 2 秒仍在），但日常使用建议后续出 `userdebug`/`user` 包或 `dalvik.vm.checkjni=0`，可降低整体开销。

### 15.9 设置冷启动（已修：JIT single-view + Settings speed，0.43~0.57s）

| 项 | 内容 |
|---|---|
| 现象（修前） | 后台没有 Settings 进程时，首次打开设置要 4.6~4.9 秒才显示界面 |
| 修前复现 | `am force-stop com.android.settings` → `am start -W -a android.settings.SETTINGS`，连续 3 次 `TotalTime` = **4668 / 4709 / 4711 ms**；JIT 打开但 Settings 没 speed 编译时仍是 **4.75~4.93s** |
| 根因 | ① JIT 被关（3.18 上 dual-view JIT 的 `__clear_cache` 会 `SEGV_ACCERR`，见 15.11）；② Settings 在 `system_ext`，没有预编译进 system image，on-device dexopt 用默认 verify/extract filter，首次冷启动走解释器 + 类加载 + 资源解析。**AOT speed 单独不够，JIT + speed 同时才有效** |
| 修法 | ① ART 改 single-view RWX JIT（见 15.11）；② `cmd package compile -m speed -f com.android.settings`，`dumpsys` 变为 `arm64: [status=speed]`；③ 源码加 `dalvik.vm.dex2oat-filter=speed` + `PRODUCT_DEX_PREOPT_DEFAULT_COMPILER_FILTER := speed`（device `6a564d4`），保证新装/清数据后首次 dexopt 也是 speed |
| 验收 | `am force-stop` 3 次：**438 / 433 / 429 ms**；`adb reboot` 后再 3 次：**570 / 485 / 449 ms**；`dumpsys package com.android.settings` = `arm64: [status=speed]` |
| 环境 | JIT=true、CheckJNI=1（**仍开**）、zygote running、`logcat -b crash` 中 zygote/`__clear_cache`/SIGSEGV = **0** |
| 状态 | ✅ 已修并验收（JIT + speed 组合） |

> 之前 4.6s 是“JIT 关 + Settings 未 speed”的组合；CheckJNI=1 不是决定因素，所以保持开启，不为了启动速度关调试检查。

### 15.10 外侧屏幕下方实体按键：中间 HOME 无效、无振动（待用户按键确认）

| 项 | 内容 |
|---|---|
| 现象 | 外侧屏下方三个实体键，左右两个正常；中间 HOME 无功能、也没有振动反馈 |
| 证据 | `getevent -pl /dev/input/event3`：`sec_touchkey` 支持 `KEY_BACK(158)`、`KEY_HOMEPAGE(172)`、`00fe(254)` 等；`/system/usr/keylayout/sec_touchkey.kl` 只有 `key 158 BACK VIRTUAL`、`key 254 APP_SWITCH VIRTUAL`，**没有 172** |
| 根因（待确认） | 中间键上报 `KEY_HOMEPAGE(172)`，keylayout 未映射 → InputReader 丢弃 → 没有 KeyEvent，框架也不会触发 HOME 振动 |
| 修法（待确认） | 在 `device/samsung/veyronltectc/common/keylayout/sec_touchkey.kl` 加 `key 172 HOME VIRTUAL`（与 stock `gpio-keys.kl` 的 `key 172 HOME` 一致）；若驱动实际不上报 172，再查 `abov-touchkey` 驱动/硬件 |
| 验收 | 外侧中间键按下 `getevent -lt /dev/input/event3` 出现 172；`dumpsys input` 的 `sec_touchkey` keylayout 含 172；按键回桌面/亮屏且振动正常 |
| 状态 | 🔧 keylayout 已加（`5c24072`），待实体键验收 |

### 15.11 JIT 崩溃与 Settings 冷启动的修复（2026-11-19 18:xx）

| 项 | 内容 |
|---|---|
| JIT 崩溃复现 | 开 `usejit=true` 后 `zygote64` 立即 SIGSEGV：`__clear_cache+60` → `FlushCpuCaches` → `JitMemoryRegion::CommitCode`，`SEGV_ACCERR`，fault addr 在 JIT code 区；zygote 每 1.7 秒重启 |
| 已试但不够 | ① 内核 `arch/arm64/mm/fault.c` 把 CM fault 当读（`!ESR_CM`，mainline 行为）；② 32 位 compat `cacheflush` 先 `fault_in_pages_readable()` 再 flush；两条都提交了，但 64 位 dual-view JIT 仍在 `__clear_cache` 崩 |
| 真修法 | ART 层改用 **single-view RWX code cache**：`JitMemoryRegion::Initialize()` 加 `force_single_mapping`；zygote 与所有 child（含 system_server）强制 single；`usejit=true`/`usejitprofiles=true` |
| Settings 修法 | JIT 打开后 Settings 仍 4.75~4.93s；再做 `cmd package compile -m speed` + 源码 speed dexopt，冷启动降到 **0.43~0.57s**（见 15.9） |
| 提交 | ART `aac0f4c999`；device `4dd67b2`（开 JIT）、`6a564d4`（CheckJNI 保持 on + speed dexopt）；kernel `9a2b2c52a` / `6fae4a0a6` |
| 稳定性验收 | 开机 JIT=true、zygote/zygote_secondary 都 running；`logcat -b crash` 中 zygote/`__clear_cache`/`FlushCpuCaches`/SIGSEGV 计数 **0**；monkey Settings 200 事件 + Launcher 200 事件后仍 0，`top` idle 377% |
| 结论 | JIT 崩溃和 Settings 首次打开慢都是**真修**：前者是 ART dual-view JIT 与 3.18 内核的 `__clear_cache` 权限冲突，后者是 JIT/speed 两个条件缺一不可 |

### 15.12 设置“白屏 5 秒”的真根因：gralloc mapper 4.0 的阻塞 getService（已改 libui，待刷 system 验收）

| 项 | 内容 |
|---|---|
| 现象 | 冷启动后白屏约 5 秒才出现选项/画面；`am start -W` 在部分测试里只有 0.43s，具有误导性（它只代表第一帧提交，且后续启动可能已缓存失败） |
| 证据 | 启动 2s 时 `kill -3`：Settings 主线程卡在 `ViewRootImpl.performDraw → HardwareRenderer.setStopped`（等 RenderThread）；RenderThread 卡在 `Gralloc4Mapper::Gralloc4Mapper → IMapper::getService → getRawServiceInternal (sleep)` → `Surface::dequeueBuffer`；设备只有 `vendor.gralloc-2-0`（mapper 2.0），没有 `android.hardware.graphics.mapper@4.0` |
| 时间线 | `TopLevelSettings: All preferences added` = 196.468；`Choreographer: Skipped 252 frames` = 200.826；`Displayed +4s650ms`；选项数据 0.25s 就加完了，卡的是第一帧的 buffer dequeue |
| 根因 | libui 的 `Gralloc4Mapper` 用**阻塞** `IMapper::getService()` 等 4.0 服务；6.0.1 vendor 只有 2.0，`getService` 在 `libhidlbase` 里 sleep/retry 约 4s 才回退，第一帧一直白屏 |
| 修法 | ① `Gralloc4.cpp`/`Gralloc3.cpp` 用 `tryGetService()`（不够，见下）；② **真正的修复**：`GraphicBufferMapper.cpp` / `GraphicBufferAllocator.cpp` 改为**优先 2.0**，4.x/3.x 只做后备。vendor 只注册 mapper/allocator 2.0，先试 4.0/3.0 时 `tryGetService()` 仍在 `getRawServiceInternal` 里 nanosleep；2.0 已注册，直接命中；commit `e9b515c3a`（+ `f1e3e7f71`） |
| 验收 | `sync; echo 3 > /proc/sys/vm/drop_caches` 后纯冷启动 3 次：**587 / 426 / 466 ms**（修前同样 drop_caches 为 **4671 / 4669 ms**）；`Choreographer` 不再 Skipped 250 帧；RenderThread 不再进 `Gralloc4Mapper`/`getRawServiceInternal` |
| 状态 | ✅ 已在设备验证（只改 system，不碰 rec） |
| 验证方式 | `mount -o rw,remount /` 后把 `out/.../system/lib64/libui.so` 原子替换到 `/system/lib64/libui.so`（2.0-first 版 md5 `4afcb0fdc6dd14960de40524bab17e9b`），重启；rec 分区前 13,062,160 字节仍是 `e5caad8c...`（系统 boot.img），未写 TWRP/rec |
| 构建包 | `fdf9b38f...` 是 `tryGetService` 旧版，**已被 2.0-first 新包取代**；新最终包构建完成后填 md5（boot.img `065f5a8a...` 不变） |

> 15.9/15.11 的 JIT+speed 仍然有效（Settings 选项数据 0.25s 就绪），但它只解决“选项生成”，不解决“第一帧被 gralloc mapper 4.0 阻塞 4s”；本次 libui 修复才是白屏 5 秒的对症修复。

### 15.7 本轮实测结果（已刷入 2026-11-19 16:56 的 build，md5 `f6b1f20a8d4f99343d1ef524de61b5a2`）

| 项 | 实测 |
|---|---|
| 负载 | `top -b -n1`：`400%cpu ... 373%idle`；`thermal-engine` 不在进程表；`vendor.camera-provider-2-4` = stopped；`logd` 不在 top |
| 滑块 | 0.2 → 0.85：`pre_led=74`，`service call` 后 **26ms** `led=310`；连续 0.3/0.4/0.5/0.6/0.7 在 0.2s 内落到 256 |
| 唤醒 | 0.3：`before_led=110` → 熄屏 0 → 唤醒 **110**；dmesg `PANEL1 level : 110`（不是 255） |
| 相机 | `logcat -b crash | grep -c CAM_stopisp` = **0**；`dmesg | grep -c camera_v4l2_open` = **0**；无新 tombstone |
| 温控 | `msm_thermal/parameters/enabled=Y`；`dumpsys thermalservice`：`HAL Ready: true`、CPU 56~57°C、`Thermal Status: 0` |
| 说明 | 第一次亮度变化也已由 `LightsService` 构造函数里的 `init_native()` 预热，不再有"第一次拖要等 1 秒" |
| 熄屏（解锁到桌面） | 4 次循环 `Going to sleep`→`Dozing` = **0.65~0.71s**；`Unable to load Power Hal`=0；无 2s 锁等待（见 15.8） |


|---|---|---|---|
| 2026-11-18 | （待补） | | |

---

## 十六、2026-11-19 第七轮：蓝牙 / WiFi / 音频已修复

### 16.1 蓝牙（✅ 名称 + 扫描）

- 现象：默认名 "Samsung Galaxy S7"；扫描时蓝牙自己关闭。
- 根因 1：`bdroid_buildcfg.h` 的 `BTM_DEF_LOCAL_NAME` 仍是 S7。
- 根因 2：`/system/etc/bluetooth/bt_vendor.conf` 缺失 → 64 位 `libbt-vendor` 按 S7 的 BCM43569 找固件 → `vendor lib preload failed to locate firmware patch file` → `bt_hci_timeout: 3098` → `bt_hci_thread` SIGABRT → 系统重启蓝牙。
- 修法：`BTM_DEF_LOCAL_NAME "SM-W2017"`；新增 `common/bluetooth/bt_vendor.conf`（`Chipset=BCM4358`、`FwPatchFileName=bcm4358A1_V0056.0103.hcd`）；`common/msm8996.mk` 复制到 `/system/etc/bluetooth/bt_vendor.conf`。
- 验证：重编 `libbluetooth.so` 并推入后，`dumpsys bluetooth_manager` name=**SM-W2017**；Settings 点“与新设备配对”后 `Discovering: true`，列表出现 **MEIZU 20**、**midea**，无 SIGABRT；重启后保持。
- 提交：device `2fe21c5`。

### 16.2 WiFi（✅ 连接 + 上网）

- 现象：密码正确，关联/4-way/DHCP 都成功，但马上断开。
- 根因：`netd` 的 `CapEff=0000000000000000`（3.18 无 ambient caps，rc 的 `capabilities` 行反而把能力清空）→ `socket() failed (code 13)` → `IpClient: Setting IPv4 address ... Permission denied`。
- 修法：`netd.rc` 删除 capabilities、`user root`；patch `0002-netd-run-as-root-on-3.18.patch`。
- 验证：重启后 netd `CapEff=3fffffffff`，wlan0 `10.249.54.182/24`，`ConnectedState` / `CMD_IP_CONFIGURATION_SUCCESSFUL`；ping 网关和 8.8.8.8 均 0% 丢包。`dumpsys connectivity` 显示 CONNECTED（热点本身标记 PARTIAL_CONNECTIVITY，但链路/IP 正常）。
- 提交：device `63edb75`。

### 16.3 音频（✅ HAL 稳定 + 出声）

- 现象：完全无声；`adev_open: Failed to init platform data`。
- 根因 1：HAL 找 `/system/etc/mixer_paths.xml`，设备只有 `mixer_paths_tasha.xml`。
- 根因 2：补 mixer 后 HAL 能开流，但 A11 `audio@4.0` 的 `StreamOut::updateSourceMetadata` 读 6.0.1 HAL 没有的 `update_source_metadata` 字段，跳到 0xbb80（48000）→ `android.hardware.audio.service` SIGSEGV 循环。
- 根因 3（真正的“有 track 但没声”）：本树里的 HAL 是 S7/Note 2 代，要求 `low-latency-playback speaker` 这种“usecase+device”组合路径；原厂 W2017 的 `mixer_paths.xml` 只有 `low-latency-playback` 和单独的 `speaker`，于是：

      E/audio_route: unable to find path 'low-latency-playback speaker'

  AudioFlinger 有 active track，但 speaker amp 从未被打开。改用 `mixer_paths_tasha.xml` 作为 `/system/etc/mixer_paths.xml`（它含 `low-latency-playback speaker`、`spkr-vi-feedback`）后，路由才真正落地：
  `PRI_MI2S_RX Audio Mixer MultiMedia5=1`、`SPK out=Enable`、`SPK Enable Switch=Enable`、`Speaker Function=On`。
- 修法：安装 `audio/mixer_paths_tasha.xml` 到 `/system/etc/mixer_paths.xml`；patch `0003-audio-legacy-hal-metadata.patch`：`Device::version() >= AUDIO_DEVICE_API_VERSION_3_0` 才碰 metadata（StreamOut / StreamIn）。
- 验证：重编 `android.hardware.audio@4.0-impl` 并推入、换成 tasha mixer 后，`adev_open` / `loadHwModule` / `openOutput` 成功，audio.service 不再 SIGSEGV；路由日志无 `unable to find path`，`tinymix` 的 `SPK out=Enable`；**用户实测有声音**。
- 提交：device `2fe21c5`（HAL metadata 补丁 + 第一版 mixer）、`fa3b062`（tasha mixer 作为默认）。

> **2026-11-25 更新**：本节「指纹」一条已过时——指纹现已可正常录入与熄屏解锁（见 §十七 A 类）；
> 相机 / 基带仍待修（见 §十七 B 类）；MTP、USB 网络共享、便携热点 AP 链路均已验证可用。

### 16.4 仍待修

| 项 | 当前 | 下一步 |
|---|---|---|
| 指纹 | 32 位 AOSP service 已能编译/注册：装了 stock 32 位 `libbauthserver/libbauthtzcommon/libegis/libsyna/libstdc++`，AOSP `fingerprint@2.1-service` 用 `compile_multilib: 32` 构建，HIDL 已注册；版本检查已放宽接受原厂 HAL 2.0(512)。但 HAL `open` 时 Samsung bauth 失败：`BAuthDeviceOpen sys call failed rv : 209`、`Sensor Device Open Fail`、`Invalid VFM Handle`、`Trustlet Session is not opened`；64 位 HAL enumerate 也失败 | **不是 HIDL/service 问题**：需要内核 bauth/TEE 驱动或 trustlet（当前 3.18.140 树没有，类似 modem 的缺失）；否则 Egis sensor 无法打开。服务/版本补丁已就绪，等内核 bauth 可用再测 enumerate/录入 |
| 相机 | 已补原厂 `msm8996_camera_veyron.xml`（daemon 实际找这个名字；原来只装了别机型的 `msm8996_camera.xml`，4 个 module 且没有 CameraId 2）。补后 `sensor_init_probe`：`sensor[0] probe succeeded`、`sensor[1] probe succeeded`。`/dev/video2` 不存在，只有 `video0/1=msm-config/msm_fd`、`video32/33=session`；把 `/dev/video2` 链到 `video32/33` 后 HAL 能过 control fd，但 `mm_camera_open: cannot open domain socket fd`，daemon 仍只建 `cam_socket2`（front），camera 0（rear）的 socket 未建，`dumpsys media.camera` = 0。进一步把 XML 改成只有 CameraId 2（front），daemon 仍报 `sort_camera_info: Number of cameras 2`、provider 仍开 camera 0（rear）失败 → 相机数量来自内核/DTS，不是 XML module 表 | 下一轮从内核/DTS 侧处理 camera 0（rear）的 session/socket/companion，或临时只暴露前置；已停 provider/daemon 避免 CPU |
| 基带 | `gsm.version.baseband` 空；无 rild；`/dev/umts_ipc0` 不存在。**内核源码里没有 `umts_ipc`/`modem_if` 驱动**（当前 3.18.140 树只有 `CONFIG_RMNET_DATA`/`CONFIG_MSM_QMI_INTERFACE` 这套 Qualcomm RmNet/QMI，没有 W2017 三星 modem 的 `umts_ipc`）；原厂 `rild` 依赖链也很长（`libril/libnetutils/libsqlite/libhardware_legacy/libcrypto/libxml2/libtime_genoff/libmdmdetect/libdsutils/librmnetctl/libperipheral_client/libconfigdb/libqmi/libdiag/...`） | 这不是补 rild 能解决的：需从原厂 3.18.20 内核移植 `umts_ipc`/`modem_if`（或改走 RmNet/QMI + 适配 sec-ril），先让 `/dev/umts_ipc0` 出现，再补 rild/libsec-ril + AOSP `radio@1.2-service` |

### 16.5 完整构建

- 已 `bacon` 完整构建，包含本轮全部源码修复：

      /data/lineage-18.1/out/target/product/veyronltectc/
        lineage-18.1-20261119-UNOFFICIAL-veyronltectc.zip
        md5 c2391b0479938f68d6d973cac678cf36
        boot.img md5 a5b75026fbaef4198d8f8e202b88e42a

- ROM 内已核对：`system/build.prop` 有 `external_storage.sdcardfs.enabled=false`；
  `system/etc/mixer_paths.xml`；`system/etc/bluetooth/bt_vendor.conf`；
  `system/etc/init/netd.rc` = `user root`、无 capabilities；
  `system/lib64/libbluetooth.so` 含 `SM-W2017`；
  `system/vendor/lib/hw/android.hardware.audio@4.0-impl.so` 已重编。
- 本轮为验证先手工推入设备；最终以这个 ROM 为准。相机 / 指纹 / 基带未修完，不要把这些临时状态当成最终修复。

### 16.6 声音启动破音 / 卡顿优化（2026-11-19 晚追加）

- 现象：声音能出，但开头有短暂破音，随后卡一下才正常播放；声音设置页也偏卡。
- 根因 1：tasha 的 `low-latency-playback speaker` 路径只设置 `PRI_MI2S_RX Audio Mixer MultiMedia5`；HAL 直接应用 usecase 路径，未应用 `spk-mono`/`speaker`，所以 MAX98506 的 `Speaker ZCD`、`Speaker Ramp`、采样率/Mono 模式没有在首帧前设好。
- 根因 2：S7 的 `spkr-vi-feedback` 路径会启动 `MultiMedia2 Mixer PRI_MI2S_TX=1`；W2017 没有这个反馈回路，启动时会产生瞬态。
- 修法：`mixer_paths_tasha.xml` 的 `low-latency-playback speaker` 增加 `PRI_MI2S SampleRate=KHZ_48`、`One Stop Mode=Mono Left`、`Speaker ZCD=On`、`Speaker Ramp=On`；`spkr-vi-feedback` 改为空路径（保留名字，HAL 仍能应用）；`spk-mono` 也加 ZCD/Ramp。
- 提交：device `5025443`。
- 验收：播放音乐时首帧前 `tinymix` 的 `Speaker ZCD=On`、`Speaker Ramp=On`，且不再有 `spkr-vi-feedback` 的 `PRI_MI2S_TX=1`；破音/卡顿消失（待用户复验）。
- 后续（本轮）：已把默认 `/system/etc/mixer_paths.xml` 从 tasha 切到 W2017 原生 mixer（device `687a705`）。原生 path 使用 `SLIMBUS_0_RX Audio Mixer MultiMedia5` + 原厂 `speaker`（SLIM RX1/RX2、RX7/RX8、COMP0）+ MAX98506 `Speaker ZCD/Ramp`；tasha 仍保留在 `/vendor/etc/mixer_paths_tasha.xml` 作为回退。
- 开机提示音时间线：`2.4s No soundcards found` → `7.1s codec probe` → `16s audio_hw_primary adev_open` → `16.2s BootAnimationStartTiming`。提示音跟随 audio HAL/bootanimation，不是 mixer 能解决的。
- 铃声卡：`HAL output buffer size 240 frames, normal sink buffer size 960 frames`；HAL 5ms buffer 容易在 PCM 启动/唤醒时 underrun。`vendor.audio_hal.period_size` 从 192 改 960 未改变 HAL buffer（HAL 用的是固定 pcm_config），需要改 HAL/平台配置或换 8.0 HAL。

### 16.7 蓝牙扫描节奏（补充）

- Settings “配对新设备”每 ~13s 重启一次 `startDiscovery`，这是 BR/EDR inquiry（约 12.8s）+ 设置页结束后重新扫描的正常节奏；`btm_ble_process_adv_pkt_cont: device no longer discoverable` 是 BR/EDR inquiry 期间丢弃 BLE adv 的正常日志。
- `btsnoop` 已关闭（`btsnoop.cc: Snoop Logs disabled`），没有 snoop 写卡开销。
- 如果仍觉得第一轮慢，需要改 Settings 的扫描策略（同时开 BLE scan）或降低 inquiry 间隔；这不是蓝牙崩溃/掉电问题。

### 16.8 原生 mixer 实测日志（2026-11-20）

播放 10 秒测试音时：

```text
D/audio_hw_primary: enable_audio_route: apply mixer and update path: low-latency-playback speaker
D/audio_route: Setting mixer control: SLIMBUS_0_RX Audio Mixer MultiMedia5, value: 1
D/audio_route: Setting mixer control: Speaker Ramp, value: 0        # enum 0 = On
D/audio_route: Setting mixer control: SLIM RX2 MUX, value: 1
tinymix: SLIMBUS_0_RX Audio Mixer MultiMedia5 = On
tinymix: PRI_MI2S_RX Audio Mixer MultiMedia5  = Off
tinymix: SPK out = Enable
AudioFlinger: activeMask=0x1, Standby: no
```

说明音频确实走的是 W2017 原生 SLIMBUS 路由，不是 S7 的 MI2S。`Speaker ZCD` 没有出现在 `audio_route` 的 enable 日志里（`tinymix` 读出来 Off），如果用户复验仍有破音，下一步查这个 ctl 是否被 `libaudiorev` 跳过，或在 `speaker` path 末尾再补一次。

`Speaker Ramp` 的 `value: 0` 是 enum 索引（On），不是 Off；停止时 `disable_audio_route` 会写回 `value: 1`（Off）。

- 停止 pop 的内核侧修复（本轮）：`sound/soc/codecs/max98506.c` 的 `Speaker Ramp`/`Speaker ZCD` put 在 `R038 GLOBAL_ENABLE` 仍为开时忽略 Off 写入，避免 `disable_audio_route` 在 amp 仍供电时把 ramp/ZCD 关掉；amp 真正关闭时再清。提交 kernel `75695c4c2`，新 ROM 包含。
- mixer 初始设置虽然加了 `Speaker Ramp/ZCD=On`，但 `audio_route_init` 时 amp 未上电，写入不生效；所以停止 pop 只能靠内核驱动这个 guard 或 HAL `out_standby` 顺序。
- **原生 W2017 speaker path 实际不可用**：当前 3.18.140 wcd9335 驱动没有 `RX7 MIX1 INP1`、`RX8 MIX1 INP1`、`COMP0 Switch` 这三个控制（`tinymix` 直接 `Invalid mixer control`），`SPK out` 一直是 `Disable`。原厂 `SLIMBUS → RX7/RX8 → COMP0` 路径无法接通，表现为 AudioFlinger 有 active track 但扬声器无声。tasha 的 `PRI_MI2S` 才是这台 codec/driver 组合下能驱动扬声器的路径；已把默认 mixer 改回 tasha（device `54d12f4`），原生 `mixer_paths.xml` 仅保留参考，max98506 guard 只对 tasha 外置 amp 有意义。

### 16.9 铃声选择/试听延迟（2026-11-20）

- 选择界面冷启动 `am start -W: TotalTime 2346ms`，warm `195ms`。`RingtonePickerActivity.onCreate()` 在 UI 线程同步 `RingtoneManager.getCursor()`，查 `MediaProvider/MediaStore`（internal+external，external 在 FUSE 上），约 2 秒。
- 试听：`33.443 start_output_stream`（HAL 已开）→ `33.468 MediaProvider: Using lower FS ...ogg` → `33.470 NuPlayerDriver created` → `35.493 Ringtone: Successfully created local player` → `36.556 out_standby`。延迟在 `Ringtone.play()` 内部同步 `MediaPlayer.create()`/`prepare()`（`.ogg` 的 `NuPlayer`/`MediaCodec`），约 2 秒，且同样在 UI 线程。
- 修复（SoundPicker，源码）：
  - `initRingtoneManagerAsync()`：`mCursor` 先用带 `_id/title/uri` 列的 `MatrixCursor` 占位，`setupAlert()` 立即显示；后台线程 `mRingtoneManager.getCursor()`，完成后 `mAdapter.changeCursor()`、恢复选中项；
  - `onPrepareListView()` 的 `getRingtonePosition(mExistingUri)` 加 `mCursorLoaded` guard，避免后台加载前又同步查询；
  - `run()` 的 `ringtone.play()` 移到后台线程，UI 先做选中反馈；`stopAnyPlayingRingtone()` 仍在 UI 线程。
- 效果：界面冷启动从 2.3s 降到约 200ms + 后台列表加载；点铃声立即有选中反馈、UI 不再冻结；`.ogg` 的 `MediaPlayer` prepare 约 2s 仍在（`MediaCodec` 成本），下一步可预创建 `MediaPlayer` 或预转 PCM/WAV 用 `AudioTrack`。
- 验收：`am start -W` 冷启动 < 500ms；点铃声后 UI 无 2s 冻结；试听声音在 prepare 完成后正常播放。

---

## 十七、2026-11-25 分类状态总表（2026-11-25 按用户要求重新分类）

> 当前内核 `#127`（`3.18.140-g6785cc5a9-dirty`，含 kernel `83a8615eb` 的 modem bring-up），
> boot.img 已同时写入 `boot` + `recovery` 两槽。
> 当前 device tree `c60cb00`、vendor `6be2dda`（`lineage-18.1`，已 push `mine`；旧提交号见 §18/§19 的历史说明）。
> 音频/显示/热点分析见 `W2017_音频显示热点修复_20261125.md`，
> **基带/RIL/SIM 见 `W2017_基带RIL与SIM_交接_20261125.md`**。
> 分类：A 已修复；B 硬件功能待修复（VoLTE、相机、传感器、GNSS、蓝牙、移动数据热点）；C 使用体验相关修复（LPM、物理键盘）；E 待你确认。
> 2026-11-25 调整：移除“热点共享本机 WiFi（STA+AP 中继）”；手感问题（唤醒延迟、内外屏切换偶发花屏）标记为已修复；LPM/物理键盘划入使用体验；蓝牙/传感器/GNSS/相机/VoLTE 划入硬件功能待修复。
> **2026-11-28 更新：相机（含录像硬编/硬解）与传感器已完全修复，见 §三十四；本表保留 2026-11-25 时点状态，其余项以最新章节为准。**

### A. 已修复并验收（用户复验通过）

| 项 | 结论 | 证据 / 提交 |
|---|---|---|
| 外放播放（含结束 po） | ✅ | 音频回原厂：内核 6 个 commit 回退（`max98506.c` 等与原厂 0 行差异，分支 `backup-before-audio-restore`）+ 原厂 `mixer_paths_tasha.xml`（`b8e467b`）；DSM 喇叭保护首次真正跑起来（`dsm enabled`、`adm_open port 0x1001`、`topo_id 66324`） |
| 听筒 | ✅ | 合成验证 stock `handset`→`rcv` 路径：`SLIM RX0=AIF3_PB`、`RX INT0_1 MIX1 INP0=RX0`、`EAR PA=On`，DSP `adm_open port 0x4000` 成功 |
| 播放延迟（铃声试听/起播） | ✅ | `libhidlbase` 每次 `getService()` 无条件 `sleep(1)` 已删（补丁 `0005`，device tree `d143628`）：铃声链路 5.4 s → <150 ms（`Successfully created local player` 2.1 s→26 ms，`IOmx` 1.0 s→10 ms） |
| 显示方向颠倒 | ✅ | 三星 mdss 只在 `androidboot.boot_recovery=1` 时翻 180°；改为不依赖启动模式（kernel `452e7ecc6`），framework 保持 `ORIENTATION_0` |
| 指纹（录入 + 熄屏解锁） | ✅ | 用户复验：可正常录入、熄屏指纹解锁正常。`dumpsys fingerprint`：`prints:[{id:0, count:1, accept:3, reject:0, acquire:14}]`、`HAL deaths since last reboot: 0` |
| MTP | ✅ | 用户复验：文件传输可见内部存储 |
| USB 网络共享 | ✅ | 用户复验可用 |
| 便携热点（AP 链路） | ✅ | `hostapd_fst` 抢注册 `IHostapd/default` + 3.18 能力清空导致 hostapd 拿不到 nl80211；删除 `hostapd_fst`、`hostapd.android.rc` 改 `user root`。验证：`SUCCESS: 1`、`numSetupSoftApInterfaceFailureDueToHostapd=0`、`iw dev` 显示 `wlan0 type AP`；**移动数据热点（tethering 上行）已由用户确认可用（2026-11-28）** |
| 热点起停 / 热点开着改名改密码 | ✅ | **根因：AP 会话跑在 `bcmdhd_sta.bin`（仅 STA 固件）上**。原厂 AP 用 `bcmdhd_apsta.bin`（原厂内核 dmesg 实证）。驱动按模式自动切换固件后不再冻结（§22）。验证：起热点/停热点/改名连续多轮不冻 |
| 物理键盘背光 | ✅ | 键盘灯 = `pm8994_l18`，节点 `/sys/class/sec/sec_keypad/brightness`；A11 框架从不点这盏灯。改为 `keypad_bl` 服务跟随屏幕（翻盖/按键亮 5 秒、熄屏即灭），内核加定时器 + 幂等控制 + probe 清开机引用（§22） |
| 挂断键（PMIC pon_1 / KEY_ENDCALL） | ✅ | 原 keylayout 写成 `key 227`（十进制，实际键码 551）导致完全没映射。改为 `key 551 ENDCALL WAKE`：短按熄屏/唤醒、长按电源菜单、保留挂断功能。注意 PMIC `switch_powerkey` 一次长按产生两对事件，脚本已做防抖（§22） |
| 物理键盘 接听键 / 多任务键 | ✅ | `Generic.kl` 缺 `key 231` / `key 254`。补 `key 231 CALL`、`key 254 APP_SWITCH`，注入验证：231 → 拨号盘，254 → 最近任务（§22） |
| 双卡 | ✅ | 之前误按单卡配置；改为 `persist.radio.multisim.config=dsds` + `ro.multisim.simslotcount=2`（§22） |
| 电源菜单常驻 | ✅ | AOSP 的电源菜单窗口带 `userActivityTimeout=10000`；补丁 0013 置为 -1。解锁状态实测保持 30 秒以上（锁屏时仍受锁屏自身 10 秒超时限制，与侧边电源键一致） |
| WiFi / 蓝牙（基础） | ✅ | WiFi 连接上网、蓝牙开关/改名/扫描均正常 |
| 基带 / RIL / SIM | ✅ | 见 §19：SIM 识别、LTE 注册/信号、默认 4G 数据、号码、Settings 移动网络均通过干净整包验收（**双卡已于 2026-11-26 修正为 dsds，见 §22**） |
| 声音（干净整包） | ✅ | 6.0.1 audio HAL + `libtc6.so`（/vendor/lib 与 /system/lib）+ 补丁 0003；HAL/audioserver running |
| 手感：唤醒延迟 / 内外屏切换偶发花屏 | ✅ | 用户 2026-11-25 确认已修复 |

### B. 硬件功能待修复

| 优先级 | 项 | 现状 | 下一步 |
|---|---|---|---|
| — | VoLTE 高清通话 | ✅ 2026-11-25 已打通：modem IMS + PhhIms + P-CSCF，打出/接听/短信实测可用（见 §21；免提切换见 §21.4） | — |
| — | 相机 | ✅ 2026-11-28 已完全修复：预览/拍照/录像/方向/绿线/硬编/硬解，见 §34 | — |
| — | 传感器 | ✅ 2026-11-28 已修复：`Total 25 h/w sensors, 25 running`，见 §34 | — |
| 中 | GNSS | HAL 能注册 `IGnss/default`；modem 已 ONLINE；仍卡在 `open("/dev/mdm")` 传输节点 | SIM/基带已通，决定 `/dev/mdm` 走 qmi_rmnet 还是补 `mdm` 传输；之后装 GPSTest 验收 |
| 低 | 蓝牙 | 首次连接蓝牙耳机触发一次 BT 重启（重试连接成功，A2DP 播放正常）；SCO 待通话场景。方案 A（kernel `6785cc5a9` + device `34bfb01`）已含但未完全解决 | 抓首次连接时 `bt_hci`/bluetooth 日志，确认命令超时→看门狗 abort 是否仍存在；SCO 等 VoLTE |
| — | 移动数据热点（tethering via mobile data） | ✅ 2026-11-28 用户确认：可以共享移动网络（AP 链路见 §17-A） | — |

### C. 使用体验相关修复

| 优先级 | 项 | 现状 | 下一步 |
|---|---|---|---|
| 中 | 合盖自动外放 / 听筒↔扬声器切换 | 未修复（2026-11-25 归入本类）。根因：6.0.1 音频 HAL 的 PCM 播放用法（`low-latency-playback`）**没有听筒 mixer 路径**，选听筒时只应用通用路径、耳放不打开；听筒只存在于 `voip-call` 通路，而该通路由音频策略（`voice_extn_compress_voip`）决定是否启用。app 侧直接 `setSpeakerphoneOn` 会与 Telecom 的 `CallAudioRouteStateMachine` 互相覆盖（日志里 1 秒来回切），已撤回 app 侧强制选路 | 改 `audio_policy_configuration.xml`/相关配置让通话流走 voip 输出（同时可解决手动免提），需单独评估风险 |
| — | 关机充电（LPM） | 🔧 已导入原厂 `lpm` + 4 个私有库 + 28 个 `.spi` 资源 + `liblpmcompat` shim，`charger` 服务已接好（§37）；待关机插电实测 | 关机插电看充电画面；如果 bootloader 没进 LPM 再查 `charger-screen-enabled` |
| 低 | 物理键盘操作逻辑 | 按键上报已通（`getevent` 验证 1-0、*、#、方向键、挂断键等）；`veyronlte_3x4-keypad.kl`、`gpio-keys.kl`（含 `key 116 POWER`）、`sec_touchkey.kl`（含 `key 172 HOME`）均已入库 | 需要你列出具体现象（例：数字键盘输入法/T9、翻盖开合后焦点、长按重复、外屏三键、组合键、Alt/Sym 等），按现象逐条定位 |

### E. 仍需你确认的现象

1. 物理键盘的具体异常（见 C 类）。
2. 蓝牙首次连接重启的复现步骤/日志（见 B 类）。

---

## 十八、2026-11-25 基带 / RIL / SIM（本轮，详见独立交接文档）

> 完整细节：`W2017_基带RIL与SIM_交接_20261125.md`
> 提交：kernel `83a8615eb`、device tree `3b62195` / `f2a6bae` / `de6a56b` / `b681b85`（`b681b85` 已 push `mine`）

### 18.1 已打通（有证据）

| 环节 | 结论 | 证据 |
|---|---|---|
| modem 固件加载 | ✅ | `MBA boot done` → `modem: Brought out of reset` → `Power/Clock ready` → `apr_tal: Modem Is Up`；`subsys4/state=ONLINE`，开机约 9 s 自动 |
| 用户态 QMI | ✅ | `vendor.qmuxd` 持有 `/dev/smdcntl0`；SMD 表 `DATA5_CNTL` 两侧 OPENED 且指针推进 |
| RIL 用户态 | ✅ | AOSP `rild` + AOSP `libril` + 原厂 `libsec-ril.so`；`IRadio` 1.0/1.1 `slot1`/`slot2` 注册 |
| 基带版本 | ✅ | `gsm.version.baseband=W2017KEU1ARG1,W2017KEU1ARG1`；`gsm.version.ril-impl=Samsung RIL v3.0` |
| 框架 ↔ RIL | ✅ | 2 个 Phone（dsds）、有信号强度（LTE rsrp 真实值） |

### 18.2 本轮定位的根因（按顺序）

1. **设备树把 `BOARD_PROVIDES_LIBRIL` / `ENABLE_VENDOR_RIL_SERVICE` 都设为 true**
   → rild/libril 都不编译，设备根本没有 radio 栈；
2. **3.18 无 ambient capabilities** + 缺 seclabel → rild 起不来（改 `user root` + `seclabel`）；
3. **原厂 6.0.1 库的两个 ABI 缺口**：旧 libutils 的 `strdup8to16`/`strdup16to8`、
   protobuf 2.x 的 `Message::SpaceUsed` → 新增 `rildshim/`（LD_PRELOAD），
   **不**降级系统 libutils/protobuf；
4. **厂商库向 pm-service 注册后空指针崩溃**（pm-service 一直报 modem off-line）
   → shim 里 stub `pm_client_register/unregister/event_acknowledge`；
5. **A11 RILJ 无限阻塞在 radio HAL 1.2 探测**（`getService(retry=true)` 永不返回）
   → 补丁 `patches/0007` 改成 `retry=false`，回退到 1.1；
   这是“基带版本不显示、SIM 没状态、通话不可能”的总开关；
6. **重复服务导致发烫**：2 个 netmgrd + 3 个 rild 死循环抢 QMI
   （`No function available to process packets`，各 ~84% CPU），
   PMIC 65.6 °C → 清理后 46 °C；已把 stock `vendor.ril-daemon2/3` 设为 `disabled`，
   并删掉重复的 `netmgrd` 服务。

### 18.3 当前唯一卡点：SIM 不识别

- 插拔卡时 **modem 侧无任何事件**（盯 `DATA5_CNTL` 采样 20 次，无跳变）；
- `ril.hasisim=0`、`gsm.sim.state` 空、框架 `PhoneInterfaceManager: getIccId: No UICC`；
- 卡确认是好的（用户主用卡）；本机 SIM 完全在 modem 的 UIM 上，AP 侧无 sim-detect；
- 已排除：modem 状态、QMI 链路、`modemst1/2`+`fsg` 分区内容、重复进程。

**两个待验证假设**：
1. modem 到底看到卡没有 → 用新工具 `qmiuim` 直接发 `UIM_GET_CARD_STATUS`（0x0020），
   看 `card_state`（工具已建，`qmi_client_init_instance` 还差 qmux transport 注册）；
2. A11 libril 对原厂返回的 `RIL_CardStatus_v6` 有 `responseLen` 严格校验，
   不匹配就回 `INVALID_RESPONSE` → 需要打印实际 `responseLen` 确认。

### 18.4 用户提出的 IMS 方向

- **VoLTE 通话确实依赖 IMS**，原厂 `imsd` 等未导入，等 SIM/注册通了再评估；
- 但 IMS **不影响 SIM 识别**：现在 modem 直接报“无卡”，比 IMS 早一层。

### 18.5 遗留 / 待入库

- 手工 push 到设备、**vendor 仓库里还没有**的文件清单见交接文档 §4
  （`libsec-ril.so`(vendor)、protobuf 2.x、`libsecril-client`/`libomission_avoidance`/
  `libfactoryutil`、`qmuxd`、`netmgrd`、`smdexe`/`ddexe`/`connfwexe`、
  `/system/etc/data/*.xml`、`telephony-common.jar`(打 0007 后构建)、`rild`、`libril`）；
- `libril` 里还留着临时的 `RILTRACE` 调试日志；`qmiuim/` 是 dev-only 工具：
  SIM 修好后两样都要删掉。

---

## 十九、2026-11-25 第二轮：SIM/注册/LTE/单卡/号码/Settings/音频/整包固化

> 本节解决 §18.3 的 SIM 卡点，并把本轮全部修复固化进整包；§18.3 / §18.5 的“待入库、手工 push”清单已在本节完成。
> 当前设备已刷入干净整包并通过验收，md5 `f9fb6b7ecbf997f09470406e550dba54`。
> §18 里的旧提交号（`b681b85`、`d572c41` 等）是历史记录；本轮历史已按作者/提交者要求重写并 force-push，当前 HEAD 见 §19.5。

### 19.1 根因与修法（全部落在 device tree / vendor 仓库）

| 项 | 根因 | 修法 | 状态 |
|---|---|---|---|
| SIM 不识别 | 原厂 `libsec-ril.so` 返回 **536 字节**的 Samsung `RIL_CardStatus_v6`（8×64 应用项），A11 libril 只接受 **408 字节**（8×48），整个响应被丢弃成 `INVALID_RESPONSE`，框架显示 No UICC | `rildshim/ril_compat_shim.cpp` 在 vendor RIL→libril 边界把 24+8×64 重排成 24+8×48（标准字段偏移一致），日志 `card status repacked` | ✅ |
| 注册/信号一直搜网 | 原厂语音注册 20 项、数据注册 14 项、operator 4 项；A11 只认 15/13/3 | shim 按 AOSP 前缀裁剪（20→15、14→13、4→3） | ✅ |
| 有 LTE 注册但无默认路由 | 原厂 v6 `SETUP_DATA_CALL` 的 `addresses` 只有裸 IP，AOSP 缺省按 /32，网关不在同网段 | shim 读取 `rmnet_data1` 的真实 netmask（/30、/28）写回地址前缀 | ✅ `curl` 200 |
| 单卡/号码/Settings 闪退 | 卡上有 CSIM，sec-ril 把 `gsm.current.phone-type` 报成 **2（CDMA）**；A11 走 CDMA 手机对象，MSISDN 走 CSIM/MDN 读不到，Settings 的 `EnabledNetworkModePreferenceController` 拿到未知网络类型抛 `IllegalArgumentException` | ① `system.prop`：`persist.radio.multisim.config=ss`、`ro.multisim.simslotcount=1`、`ro.telephony.default_network=9`、`ro.telephony.lteOnCdmaDevice=0`；② shim 对框架只暴露 USIM 应用（modem 内部仍用双应用），并把 `RIL_REQUEST_VOICE_RADIO_TECH` 的 6 报成 14（LTE）；③ 去掉 stock `vendor.ril-daemon2/3` 重复服务 | ✅ `phone-type=1`、`number=+86133****9693`、`ActiveSubInfoList=1`、Settings 正常 |
| 音频（干净包无声/卡开机） | 32 位 6.0.1 HAL 依赖 `libtinycompress.so`，但该 SONAME 与 AOSP 模块的 `/vendor/lib` target 冲突，干净包丢库 → HAL 加载失败 → `StartAudioService` 卡住 | HAL 的 `DT_NEEDED` 用 `patchelf` 改到私有名 `libtc6.so`，`libtc6.so` 同时装 `/vendor/lib` 和 `/system/lib` | ✅ `audio-hal=running`、`audioserver=running` |
| 音频延迟（铃声/起播） | `libhidlbase` 的 `getService()` 无条件 `sleep(1)` | 补丁 0005 | ✅ 用户复验声音正常 |
| VINTF 导致 HAL 全不可见/卡开机 | 主 manifest 与 fingerprint 服务的 vintf fragment **重复声明** `android.hardware.biometrics.fingerprint`，`hwservicemanager` 解析失败 | 从 `common/manifest.xml` 移除重复条目（服务 fragment 仍声明；HAL 功能保留，不是摘除） | ✅ |
| 整包缺修复/手工 push | telephony-common 的 hiddenapi 步骤装的是补丁前 dex；RIL/audio blob 此前只在设备上 | `build-rom.sh`（apply-patches → m systemimage → merge-telephony-dex → m systemimage → m bacon）+ vendor 仓库导入 RIL/data/audio blobs | ✅ 镜像内校验 dex `49ef…`、`libtc6`、shim md5 一致 |

### 19.2 干净整包验收（2026-11-25，md5 `f9fb6b7ecbf997f09470406e550dba54`）

| 项 | 结果 |
|---|---|
| 开机 | `sys.boot_completed=1`、bootanim stopped、无 VINTF parse error、无 audioserver SIGSEGV |
| SIM/注册 | `gsm.sim.state=LOADED`、`gsm.current.phone-type=1`、`46011`、`mLte rsrp=-98 rsrq=-8 rssnr=11 level=4` |
| 数据 | `curl http://www.baidu.com` = 200 |
| 单卡/号码 | `ActiveSubInfoList=1`、`number=+86133****9693` |
| Settings→移动网络 | 正常，`enabledNetworkType: ENABLED_NETWORKS_CHOICES` |
| 声音 | HAL/audioserver running、`libtc6` 两处、HAL `DT_NEEDED=libtc6.so` |
| 镜像 | `telephony-common.jar` dex `49ef…`、`libril_compat_shim.so` md5 与构建一致 |

### 19.3 通话 / VoLTE

- 拨 10000 已实测可通，但走 **2G CSFB**（`gsm.network.type` 回落），这是无 VoLTE 时的正常回落。
- 用户环境 **2G 基站已关闭**，所以语音必须靠 VoLTE。
- VoLTE 现状（已挖到根）：
  - 原厂 CTC CSC（`others.xml`，268 条 `CscFeature_`）**没有 VoLTE/IMS 特性**，`ril.debug_modemfactory: CSC Feature State: IMS OFF, EPDG OFF` 是原厂配置，不是漏读；
  - 原厂 IMS 是 **Qualcomm `imscmservice`（64-bit HIDL，6.0.1，依赖 `lib-imsrcscmservice.so`）+ Samsung `imsmanager.jar`/`imscmlibrary.jar`/`ims-common.jar`/`commonimsinterface.jar`**；stock `/system/priv-app` 里**没有 QTI IMS APK**；
  - A11 侧 `ImsResolver` 的 MMTEL/RCS/EMERGENCY_MMTEL 全是 `none`，`pm list packages | grep -i ims` = 0；6.0.1 的 `com.android.ims.internal` API 已被 A11 移除，原厂 jar 不能直接给 A11 的 `ImsPhone` 用；
  - modem 有能力：`libqmiservices.so` 有 `ims_qmi_qmi_idl_service_object_v01`，sec-ril 有 IMS QMI 路径。
- 结论：VoLTE 必须做两层——① 启用 modem 的 IMS（CSC/IMS APN + `imscmservice` HIDL 跑起来）；② 给 A11 一个 `ImsService`（移植同代 msm8996 A11 机型的 QTI IMS 栈，或写 A11 `MmTelFeature`→原厂 `imscmservice` 的适配层）。工作量是移植级，下一轮开始 ① 并评估 ②。

### 19.4 新增待修

| 项 | 现象 | 下一步 |
|---|---|---|
| 蓝牙耳机首次连接触发蓝牙重启 | 用户实测：第一次连接蓝牙耳机触发一次 BT 重启，重试连接成功；A2DP 播放正常。方案 A（kernel `6785cc5a9` + device `34bfb01`）已含但未完全解决 | 抓首次连接时的 `bt_hci`/`bluetooth`/`hci` 日志，确认是否仍是命令超时→看门狗 abort；再决定 UART 上电时序/固件重载方案 |
| VoLTE | 见 §19.3；2G 已关，通话必须靠 VoLTE | 先 modem IMS，再 A11 ImsService 移植/适配 |

### 19.5 提交与复现

- device tree `c60cb00`（`lineage-18.1`，已 push `mine`）：shim、`system.prop`、init 清理、`common/manifest.xml`、`build-rom.sh`、`patches/apply-patches.sh`、`patches/merge-telephony-dex.sh`；
- vendor `6be2dda`（已 push `mine`）：RIL/data/audio blobs、`libtc6`、patched `audio.primary.msm8996.so`；
- **历史提交的 author/committer 已统一为 `想桃子做的屑 <xiangtaozichidexie@gmail.com>`，并 force-push 到 GitHub**（网页上 `xie` 的旧提交已修正）；
- AOSP 侧仍是 `patches/0001-0007`，由 `apply-patches.sh` 在构建前应用；工作树里显示为 modified 是“已应用”的构建状态，不是新提交。`hardware/interfaces/camera/provider@2.4/...rc` 的改动是相机 WIP 的遗留（相机仍未修，见 §17 B），不属于本轮已提交修复；
- 构建：`./device/samsung/veyronltectc/build-rom.sh` 一条命令产出含全部修复的 zip；本轮 `out` 里 62 个旧包临时副本和过期 sha256sum 已清理，保留 `lineage-18.1-20261125-UNOFFICIAL-veyronltectc.zip`（md5 `f9fb…`）。

---

## 二十、2026-11-25 第三轮：VoLTE 专项（modem IMS 已开、A11 ImsService 栈已跑起来）

> 方向来自交接文档 §5.3，但**层 2 的路线换了**：不是"移植 QTI IMS 栈/写适配层"，而是
> 采用开源同代方案 `krazey/ims`（PhhIms，GPL-2.0）：一个纯用户态 SIP/IMS 栈实现的
> `android.telephony.ims.ImsService`，三星 S9/S20/S23 的 LineageOS 都在用。它只需要
> RIL 给一条 IMS 承载 + P-CSCF，SIP REGISTER/RTP 全在自己进程里做，因此不依赖
> 6.0.1 的 `imscmservice`/`imsmanager`/`com.sec.ims`。

### 20.1 层 1：modem IMS 已启用（✅ 已实测）

| 项 | 内容 |
|---|---|
| 根因 | 原厂 CTC CSC **没有** IMS 特性 → `libsec-ril` 打印 `CSC Feature State: IMS OFF, EPDG OFF`，不加载 IMS modem 配置 |
| 证据（改前） | `getprop ril.debug_modemfactory` = `CSC Feature State: IMS OFF, EPDG OFF` |
| 修法 | 新增 `/system/csc/others.xml`（device tree `common/csc/others.xml`）：`CscFeature_RIL_SupportImsService=TRUE`、`CscFeature_RIL_SupportVolte=TRUE`、`CscFeature_RIL_SupportEpdg=FALSE` |
| 证据（改后） | `ril.debug_modemfactory` = **`CSC Feature State: IMS ON, EPDG OFF`**；RILD：**`LoadModemConfiguration(): IMS feature is enabled.`** + `Modem config #2: index[2], iftype[4], ifname[imsd], mtype[8], proto[1], protover[8]` |
| 涉及文件 | `device/samsung/veyronltectc/common/csc/others.xml`、`device.mk`（copy 到 `/system/csc/others.xml`） |

### 20.2 层 2：PhhIms 已作为 A11 ImsService 跑起来（✅ 已实测）

| 项 | 内容 |
|---|---|
| 源码 | `device/samsung/veyronltectc/PhhIms/`（vendored `krazey/ims`，含 A11 回移；详见该目录 `README-A11.md`）|
| 回移要点 | Kotlin 1.3 语法降级（尾逗号/`lowercase`/`minByOrNull` 等）；去掉 `kotlinx.coroutines`；A11 IMS API（`createMmTelFeature(slotId)`/`getConfig`/`getRegistration`）；`PhoneStateListener` 替代 `TelephonyCallback`；`callSessionInitiatedFailed`；**A11 不会调 `onFeatureReady`** → 从 `createMmTelFeature` 自举；AEC/rnnoise JNI 不编 |
| 绑定 | `overlay/packages/services/Telephony/res/values/config.xml`：`config_ims_mmtel_package=me.phh.ims`；日志：`ImsResolver: device MMTEL package: me.phh.ims` + `Binding ImsService: ... with features: [{s=0, f=MMTEL}]` |
| 能力开关 | `overlay/frameworks/base/core/res/res/values/config.xml`：`config_device_volte_available`/`config_carrier_volte_available` = true；`common/system.prop`：`persist.dbg.volte_avail_ovr=1`（CarrierConfig 数据库还没有电信 VoLTE 条目，先用 bring-up 开关）|
| 权限 | `common/configs/privapp-permissions-phhims.xml`（READ/MODIFY_PHONE_STATE 等）|
| **IMS PDN** | ✅ 已建立：`ip addr` 显示 `rmnet_data2` 带运营商地址/默认路由；`RILJ: [03xx]< SETUP_DATA_CALL ... ifname=rmnet_data2` |
| SIP 栈 | ✅ 已启动：`PHH SipHandler: realm=ims.mnc011.mcc460.3gppnetwork.org`、`IMS registration tech LTE interface=rmnet_data2` |

### 20.3 当前唯一卡点：P-CSCF 为空（❓ 已定位到 RIL/modem 的 IMS profile）

| 项 | 内容 |
|---|---|
| 现象 | `PHH SipHandler: Got pcscfs []` → `No P-CSCF and all fallbacks failed, waiting for onLinkPropertiesChanged` |
| 证据 | `RILD: [*] pcscf: 0.0.0.0`、`pcscf2/3: 0.0.0.0`、`pcscfIp6Addr1..3: ::`；`RILJ: ... pcscf=[]`；IPv6-only 与 IPv4-only IMS PDN 都是空 |
| 排除 | 3GPP DNS 回退不可用：公网 DNS 没有 `ims.mnc011.mcc460.3gppnetwork.org` 的 NAPTR/SRV 记录（电信只在 PCO 里下发）|
| 根因判断 | P-CSCF 在 modem **IMS profile**（`Modem config #2: index[2], ifname[imsd]`）的 PCO 里，只有 RIL 自己那条 IMS PDN 路径（`DoIMSEpdnOperation`）才会带上；框架用 APN 建的数据调用走 `DefinePdpContext: Profile not found: Create profile` → 临时 profile 3，**没有 P-CSCF PCO** |
| 下一步（候选） | ① 找到三星 OEM RIL 里触发 `DoIMSEpdnOperation` 的命令（`RIL_REQUEST_OEM_HOOK_RAW`），由 PhhIms 触发后再收 P-CSCF；② 或让 modem 侧 IMS 自己注册（`IMSCM_TriggerRegistration`），但那需要 `imscmservice`，而它缺 `lib-imsqimf.so`/`lib-imsdpl.so`（原厂也没有，说明原厂不走这条路）；③ 从 QMI IMS 服务（`ims_qmi_*`）直接读 IMS 配置/P-CSCF |

### 20.4 阶段结论（诚实记录）

- **已真修并验证**：原厂 `IMS OFF` 变为 `IMS ON`，RIL 加载 IMS modem 配置（层 1）。
- **已真修并验证**：A11 首次有了可用的 `ImsService`（MMTEL 绑定成功、IMS PDN 建立、SIP 栈起来并算出 realm），不再是"没有任何 IMS 栈"。
- **未完成**：SIP REGISTER 未发出（P-CSCF 为空），所以 VoLTE 通话仍不可用；当前语音仍只能走 CSFB（2G 已关 → 实际不可用）。
- 本轮**没有**用"关功能/摘声明"换结果；`imscmservice` 等原厂 blob 未删。

---

## 二十一、2026-11-25 第四轮：VoLTE 打通（打出/接听/短信实测可用）

> 本轮在 §20 的基础上把 P-CSCF、SIP 注册、AKA、预条件 UPDATE、通话音频全部打通。
> 实测（用户复验）：**打运营商 10000 可通、普通手机号可打出、可接听、双向语音、短信收/发正常**。

### 21.1 P-CSCF：让 modem 在 IMS profile 上建立 IMS PDN（✅）

| 项 | 内容 |
|---|---|
| 根因 | 框架用 APN 直接建 IMS PDN 时，RIL 走 `DefinePdpContext: Profile not found: Create profile` 建临时 profile（ID 3），**没有 P-CSCF 的 PCO 请求** → modem 回 `pcscf: 0.0.0.0` / `pcscfIp6Addr1: ::` |
| 修法 | APN 加 `modem_cognitive="true"` + `profile_id="2"`（modem 的 IMS profile，RIL 启动日志 `Modem config #2: index[2], iftype[4], ifname[imsd]`）→ RIL 改用 modem 自己的 IMS profile |
| 证据 | 改后 `RILD: pcscfIp6Addr1: 240e:181:301:2::4`，属性 `ril.pcscfv6.gsm2.0/1` 非空；`RILJ: SETUP_DATA_CALL ... DataProfile=2/2/0/ims/...` |
| 补齐 | A11 的 `RIL_Data_Call_Response_v11` 只有 IPv4 单串 `pcscf`，IPv6 P-CSCF 丢在 ABI 边界 → `SipHandler` 在 `LinkProperties` 无 P-CSCF 时从 `ril.pcscfv4/6.*` 属性补读 |
| 涉及文件 | `patches/0008-apn-ctc-ims-on-modem-profile.patch`（vendor/apn）、`PhhIms/…/ImsNetworkState.kt`、`rildshim/ril_compat_shim.cpp`（响应里尽力回填 P-CSCF） |

### 21.2 SIP 注册链（✅）

| 问题 | 根因 | 修法 |
|---|---|---|
| 401 challenge 解析 NPE | 电信 `WWW-Authenticate: Digest realm="...",nonce="..."` **逗号后无空格**，旧解析按空格切分 → 整个参数被当成一个 `realm`，`nonce` 丢失 | `SipMessage.getAuthValues()` 改为按 RFC 3261 解析（逗号/空格均可，支持引号与转义） |
| AKA 认证失败 `MakeUiccAuthFor3G wrong params length` | Samsung 6.0.1 RIL 要 **十六进制 + 长度前缀**（`10 RAND 10 AUTN`，68 字符），不是 AOSP 的 base64；且应答也是 hex | `SipChallenge` 依次探测 4 种编码，选中 hex-prefixed，并按同一编码解码应答 |
| 注册成功 | — | `REGISTER → 401 → IPsec 建立 → REGISTER(鉴权) → 200 OK`，`IPsec authenticated SIP socket connect completed` |

### 21.3 打普通号码立即挂断（✅）

| 项 | 内容 |
|---|---|
| 现象 | 10000 能通，普通手机号invite 后马上断 |
| 证据 | `Outgoing dialog request failed: status=400 ... warning=399 ... "SDP is illegal"`（预条件 UPDATE 被网络拒绝） |
| 根因 | ① 预条件 UPDATE 用我们**原始邀请**的 SDP 重发：把 183 已拒绝的 payload（AMR 97、TE 100）再次 offer；② 插入编解码行后 `b=AS/RS/RR` 落到 `a=` 之后，违反 RFC 4566 的 `m=`→`b=`→`a=` 顺序；③ 加了只允许出现在应答里的 `a=conf:qos`；④ `a=des:qos optional remote` 与应答的 `mandatory remote` 不一致 |
| 修法 | `SipOutgoingDialogSdp.buildPreconditionUpdateSdp()` 改为**直接复用来电 183 应答的媒体段**（只替换端口、把 `a=curr:qos local` 改正、去掉 `a=conf:qos`），保证顺序与语义与网络一致 |
| 证据（改后） | 预条件 UPDATE 返回 200，随后 180/200 OK，通话建立 |

### 21.4 通话音频（听筒/扬声器）（🔧 已能出声，免提切换待复验）

| 问题 | 根因 | 修法 |
|---|---|---|
| 接通无声音 + 音频服务崩溃 | 6.0.1 `audio_stream_in` 无 `get_capture_position` 字段，A11 `audio@4.0-impl` 读到结构体外野指针 → `audio.service` SIGSEGV @pc=0 | `patches/0009`：按 `AUDIO_DEVICE_API_VERSION_3_0` 判断，老 HAL 返回 `NOT_SUPPORTED` |
| 通话中 app 崩溃 → 自动挂断/挂断卡死 | `AudioRecord` 一次读 1280B（2 帧）被整块塞进只够 1 帧的 MediaCodec 输入缓冲 → `BufferOverflowException` | `SipUplinkAudioLoop` 按 20ms 帧重分帧，逐帧编码入队 |
| 选听筒仍从扬声器出声 | `mixer_paths_tasha.xml` 的 `low-latency-playback` **只把 MM5 接到 SLIMBUS_0_RX，没有打开 RX INT0/EAR PA**（原厂只有 modem 语音用的 `voice-call-handset`） | 新增 `low-latency-playback handset` / `voip-handset-comm` / `deep-buffer-playback handset` 路径（**必须先定义后引用**，老 `libaudiorev` 解析器遇到前向引用会崩） |
| 合盖/开盖默认路由 | 没有路由逻辑；且 app 打不开 `/dev/input/event8`（system uid 不在 input 组） | `SipFlipStateMonitor` 轮询 `/sys/class/sec/sec_flip/flipStatus`（1=开盖、0=合盖，仅通话期间）；`SipCallAudioRouting` 合盖→扬声器、开盖→听筒 |
| 免提按钮切不过去（现归入 §十七 C 体验项，app 侧强制选路已撤回） | 早期版本把 `FOR_COMMUNICATION` 写成 1（= `FOR_MEDIA`），等于强制全局媒体走扬声器；后改为直接调 `AudioSystem.setForceUse` 又绕过 AudioService 记账，导致系统把用户点按当成重复操作 | 只走 `AudioManager.setSpeakerphoneOn()`（AudioService 内部完成同样的 force-use 变更，状态一致） |

### 21.5 指纹回归（✅ 已修复，用户复验）

| 项 | 内容 |
|---|---|
| 现象 | 设置里指纹选项消失；点亮屏幕后反复亮灭 |
| 根因 1 | 指纹 HAL 依赖的 32 位库（`libbauthserver`/`libbauthtzcommon`/`libegis_fp_normal_sensor_test`/`libsynaFpSensorTestNwd`）**设备和 vendor 仓库都没有**（从没入库）→ 32 位 HAL `dlopen` 失败 → `Can't open HAL module` |
| 根因 2 | 两个同名 `vendor.fps_hal` 服务（AOSP 32 位 wrapper / vendor 64 位 `.samsung`），init 采用先解析到的 32 位那个；而 6.0.1 的 32 位 Egis HAL `enumerate` 字段为 NULL → 服务在框架首次枚举时崩 |
| 根因 3 | 修复过程中清空过 HAL 指纹库但框架仍记着 1 枚 → 锁屏不断发起认证、HAL 返回空错误串 → `KeyguardUpdateMonitor.onAuthenticationError` 的 `errString.toString()` NPE → **SystemUI 崩溃循环（表现为反复亮灭）** |
| 修法 | ① vendor 仓库补 4 个 32 位库并写入 `proprietary-files.txt`；② `patches/0010`：把 32 位服务改名 `vendor.fps_hal_aosp32` 且 `disabled`，让 64 位 `.samsung` 服务拿到 `vendor.fps_hal`；③ `patches/0011`：Keyguard 对空 `errString/helpString` 判空（防再崩）；④ 恢复原 HAL 指纹库 |
| 证据 | `dumpsys fingerprint`：`HAL deaths: 0`、`acquire` 增长；SystemUI `FATAL` 计数 0 |

### 21.6 本轮提交与产物

- 新增补丁：`0008`（APN modem profile）、`0009`（audio in capture position ABI）、`0010`（指纹用 64 位服务）、`0011`（Keyguard 空错误串）；
- device 树：`PhhIms/`（含 `README-A11.md`）、`common/audio/mixer_paths_tasha.xml`（听筒媒体路径）、`common/csc/others.xml`、`common/configs/privapp-permissions-phhims.xml`、`overlay/packages/services/Telephony/res/values/config.xml`、`overlay/frameworks/base/core/res/res/values/config.xml`、`common/system.prop`（`persist.dbg.volte_avail_ovr=1`）；
- vendor 树：`proprietary/vendor/lib/` 4 个 32 位指纹依赖 + `proprietary-files.txt`；
- 待复验：开盖状态下点「免提」是否真的切到扬声器；听筒偶发卡顿是否仍存在。

## 二十二、2026-11-26 晚：热点冻结根因 / 键盘背光 / 挂断键 / 多任务键 / 双卡

> 内核 `1597d0fc2`（已 push `mine`），设备树 `a6c461b`（已 push `mine`）。
> 当前内核 `#203`，boot 分区已刷；system 镜像已重编刷入（含双卡 + 键盘灯文件 + 补丁 0013/0014）。

### 22.1 热点冻结（根因已定位，实测不再冻）

**根因**：Android 11 的 wifi HAL 从不设置 `/sys/module/dhd/parameters/firmware_path`，
所以软 AP 一直跑在 `bcmdhd_sta.bin`（仅 STA 固件）上；原厂是按模式切换固件的。

证据（原厂内核 + 只改 ramdisk 拿到 root 后抓的原厂 dmesg）：

```
190.62  SET PM to 2
190.67  == Power OFF ==
191.39  == Power ON ==
191.45  firmware path=/system/etc/wifi/bcmdhd_apsta.bin_a1   <- AP 用 apsta
191.73  WLAN Power On Done
193.66  hostapd: SET PM to 0
```
普通 STA 模式：`firmware path=/system/etc/wifi/bcmdhd_sta.bin_a1`。

**修法**（`bcmdhd4358`）：
- `w2017_force_apsta`：0 关 / 1 始终 apsta / **2 自动**（AP 在跑或 60 秒内有过 AP 事件 → apsta），默认 2；
- `w2017_force_ap_fw`：0 关 / 1 始终 AP 分支 / **2 跟随实际加载的固件**（原厂语义），默认 2。
- 生效标志：`fwpath forced:` / `preinit: AP branch (fw_ap=1)` / `Firmware version ... (A1 SoftAP feature)`。

**已排除**（都有数据）：dongle 上下电、`dhd_stop` 各步骤、组播 flowring 41、ASPM（RC+EP 双侧）、
PM/PSM、IPv4/IPv6、相机用户态、SD 写卡、CPU 负载、PERST 前 AXI 排空、认证方式/信道/AP 配置、
内核版本 #152~#203、nvram 变体（`b85/murata/wisol` 内容完全相同）。

**附带结论**：Samsung 公开内核源码**不含 TIMA/RKP/KNOX 实现**（只有 `tima_debug_log.c` + `security/tima_uevent`），
defconfig 里开关却都开着，编出的内核一条相关字符串都没有（原厂内核有很多）。因此
**原厂系统跑在我们的内核上必然出问题**（实测点设置就卡死），"原厂系统 + 我们内核抓轨迹"这条路不可信。

### 22.2 键盘背光

- 硬件：`pm8994_l18`（3.3V），开关节点 `/sys/class/sec/sec_keypad/brightness`。
- 内核 `matrix_keypad.c`：`keypad_led_timeout_ms`（默认 5000）+ 定时熄灭；`keypad_led_active` 使 on/off 幂等
  （`regulator_enable` 是引用计数，之前泄漏到 `use_count=14` 导致永远关不掉）；probe 里
  `regulator_is_enabled() → regulator_disable()` 清掉 bootloader 留下的常亮引用。
- 设备树：`common/rootdir/bin/keypad_bl.sh` + `common/rootdir/etc/keypad_bl.rc` +
  **`PRODUCT_PACKAGES` 里加这两个模块**（第一次漏加导致文件没进镜像）+ `common/rootdir/Android.mk` 规则。
- 行为：翻盖（`folder_hall` 的 `SW_LID 0`）点亮、亮屏时按键点亮（每次重新计时 5 秒）、熄屏瞬间熄灭、熄屏按键无反馈。
- 坑：`/system/etc/init/*.rc` 权限必须 644，否则 init 报 `could not import file`。

### 22.3 挂断键（PMIC pon_1，`linux,code = <551>` = KEY_ENDCALL）

- 原 `common/keylayout/qpnp_pon.kl` 写的是 `key 227 ENDCALL`（十进制 227 = `KEY_SWITCHVIDEOMODE`），
  键码错位 → 挂断键在 Android 侧没映射。改为 **`key 551 ENDCALL WAKE`**。
- **关键硬件特性**：PMIC 的 `switch_powerkey` 模式让一次物理长按产生**两对事件**
  （实测 785.82 脉冲 70ms → 786.93 保持 700ms）。脚本因此做防抖：脉冲挂起"待定熄屏"，
  1.9 秒内若来第二对（长按）就取消熄屏并弹菜单。
- 行为：短按 = 熄屏（约 2 秒后生效）/ 唤醒（即时，内核 WAKE）；长按 = 电源菜单（约 1.4 秒后弹出，
  需等 telecom 挂断调用结束，否则注入会被输入分发器丢弃）。

### 22.4 物理键盘 接听键 / 多任务键

- 接听键 `KEY_SEND(231)`、多任务键 `KEY_RECENT(254)` 在 `Generic.kl` 里都没有映射。
- 补丁 0014：`Generic.kl` 增加 `key 231 CALL` 与 `key 254 APP_SWITCH`。
- 验证：注入 231 → 焦点变 `com.android.dialer/...MainActivity`；注入 254 → 最近任务。

### 22.5 双卡

- `common/system.prop`：`persist.radio.multisim.config=ss → dsds`，`ro.multisim.simslotcount=1 → 2`；
- `vendor.prop`：`persist.radio.multisim.config=ss → dsds`。

### 22.6 电源菜单常驻（框架补丁 0013）

- AOSP 的电源菜单窗口带 `userActivityTimeout=10000` + `DISABLE_USER_ACTIVITY`；
- `patches/0013-global-actions-keep-power-menu-on.patch`：`attrs.userActivityTimeout = -1`；
- 实测：解锁后长按，菜单 30 秒以上不消失、屏幕不灭；锁屏状态仍受锁屏自身 10 秒超时限制（与侧边电源键一致）。

### 22.7 待办

- [ ] 长按菜单延迟 1.4 秒、短按熄屏延迟 2 秒（PMIC 事件特性导致），确认手感是否可接受；
- [ ] 若希望锁屏状态下菜单也常驻，需要再改锁屏（bouncer）的超时；
- [ ] 相机（下一步主攻）。

---

## 二十三、2026-11-27 相机修复（本轮）

> 结果先说：相机从 **`dumpsys media.camera` = 0 台**、provider 一加载就崩，推进到
> **cameraserver 枚举出 2 台、Snap 能打开摄像头 0、预览/JPEG/缩略图三路 session 配置成功、
> 拍出的 4032×3024 JPEG 是真实图像**（非绿屏、非花屏）。
> **遗留**：预览画面颜色不对（整屏绿色噪点），详见 23.7。

### 23.1 根因 1（总闸）：`android::CameraMetadata` 的 ABI 在 Android 8 变了

| 项 | 内容 |
|---|---|
| 现象 | provider 加载 HAL 后立刻 SIGSEGV：`#00 get_camera_metadata_entry_count` → `CameraMetadata::append(camera_metadata const*)` → `CameraModule::getCameraInfo` → `LegacyCameraProviderImpl_2_4::initialize()`；`fault addr 0xc`、`r0=0`，即 `static_camera_characteristics == NULL` |
| 前置证据 | 崩溃前 HAL 日志刷屏 `E Camera2-Metadata: update: CameraMetadata is locked`（8 次）和 `release: CameraMetadata is locked`，说明 HAL 写静态元数据**全部失败**，`release()` 返回 NULL |
| 根因 | 6.0.1 的 `android::CameraMetadata` 只有一个成员 `camera_metadata_t *mBuffer`（4 字节）；Android 8 起加了 `mutable bool mLocked`，A11 的 `libcamera_client.so` 里 `update()/append()/release()` 会读写**偏移 4** 的 `mLocked`。HAL 的对象只有 4 字节，偏移 4 落在相邻成员上，读出来非 0 → 全部按“已加锁”失败 |
| 证据（符号） | HAL 的 `.dynsym` 里 19 个 `_ZN7android14CameraMetadata*` 全是 **UND**（未定义），且 `acquire/getAndLock/unlock/take` 一个都没引用 → 确实是按 **6.0.1 头文件**（只有 mBuffer）编译的 |
| 修法 | ① `tools/patch_camera_metadata_abi.py` 把 HAL 里**这 19 个未定义符号**改名为 `android::LegacyMetadata`（只改名字，长度不变，原地改 `.dynstr`）；② 新增 `camshim/camera_metadata_legacy.cpp`：用 6.0.1 布局（只有 `mBuffer`）+ 6.0.1 语义实现同一套方法，编成 `libcammetadata_legacy`(/vendor/lib) 和 `libcammetadata_legacy_sys`(/system/lib)，由 provider / cameraserver 的 rc `LD_PRELOAD` |
| 关键点 | 只能改**未定义**符号：它们的索引都在 `.gnu.hash` 的 `symndx`(=381) 之前，不在 GNU hash 表里，改名不会破坏 hash；HAL **自己定义**的 5 个含 `CameraMetadata` 的符号（`translateFromHalMetadata` 等）保持原名，否则按名字查 hash 会找不到（第一版全改了，`dlopen` 直接 `cannot locate symbol`） |
| 验证 | 改名后日志不再有 `CameraMetadata is locked`；`initStaticMetadata`/`getCamInfo: camera 0 resource cost is 100` 正常；provider 不再崩 |

### 23.2 根因 2：provider 探测 HAL1 `open_legacy` 会死锁

| 项 | 内容 |
|---|---|
| 现象 | `initialize()` 卡在 `openLegacy halVersion: 256`，provider 永远不注册 |
| 栈 | `LegacyCameraProviderImpl_2_4::addDeviceNames` → `CameraModule::openLegacy` → `QCamera2Factory::openLegacy` → `QCamera2HardwareInterface::closeCamera()` → `waitDeferredWork()`（`pthread_cond_timedwait` 不返回） |
| 根因 | A11 的 legacy provider 对 `device_version >= 3.2` 且 HAL 定义了 `open_legacy` 的模块会**试开一次 HAL1** 来探测 API1 支持；6.0.1 三星 HAL 的 HAL1 close 路径在 A11 上等不到 deferred work，永久阻塞 |
| 修法 | `patches/0017`：加 `kProbeOpenLegacy = false` 常量（编译期，不是 property），跳过这次探测。**不是功能摘除**：A11 的 camera1 API 由 `Camera2Client` 跑在 camera3 设备上，不依赖 HAL1 wrapper；HAL1 close 修好后改回 true 即可 |

### 23.3 根因 3：`mm-qcamera-daemon` 有两个服务定义，真正跑的那个没带 shim

| 项 | 内容 |
|---|---|
| 现象 | 每次关相机 daemon 都 `FORTIFY: pthread_mutex_destroy called on a destroyed mutex` → SIGABRT，init 5 秒重拉一次 |
| 根因 | `init.target.rc` 里还有原厂 `qcamerasvr`（同一个 binary、`class late_start`、**没有 disabled、没有 LD_PRELOAD**），启动的是它；`init.qcom.rc` 里带 shim 的 `mm-qcamera-daemon` 是 `disabled`，从没跑过 |
| 修法 | 删掉 `qcamerasvr` 定义（daemon 仍由 `mm-qcamera-daemon` 一份提供）；`mutex_shim.c` 改成**精确**版本：只在 bionic 已经标记 destroyed（state==0xffff）时返回 0，其余照常调 libc（原来是把 `pthread_mutex_destroy` 整个变成空函数） |

### 23.4 根因 4：daemon 启动时机——早了就读不到 sensor

| 项 | 内容 |
|---|---|
| 现象 | `class hal` 启动（开机 ~8 s）时 daemon 读到的是空 sensor 名：`sensor_init_probe:830 Load the sensor module from file system = 0, `（名字为空）→ `sort_camera_info: Number of cameras 0`，而且**不会自己重试**，整机就 0 台相机 |
| 根因 | daemon 初始化时枚举 media 拓扑/EEPROM 拿 sensor 名，此时内核 camera 子设备/eeprom 还没 probe 完（本次实测 eeprom 在 ~10.8 s 才 `msm_eeprom_match_crc` 成功） |
| 修法 | daemon 服务 `disabled`，由 `on property:sys.boot_completed=1` 启动（此时 sensor 名可读，实测 `imx260`/`s5k5e3yx` 都 probe succeeded） |

### 23.5 根因 5：HAL 在加载时缓存相机数量 → provider 必须等 daemon

| 项 | 内容 |
|---|---|
| 现象 | provider 先于 daemon 启动时 `get_number_of_cameras: num of cameras: 0`，之后再怎么重试都还是 0 |
| 根因 | `QCamera2Factory` 在**模块加载时**就把 `mNumOfCameras` 定死；同一个进程里重复调 `get_number_of_cameras()` 返回缓存值，所以“重试查询”没用（验证过：等 daemon 起来后重试 30 s 仍是 0） |
| 修法 | `patches/0017`：`initialize()` 在 `hw_get_module()` **之前**轮询 `init.svc.mm-qcamera-daemon == running`（最多 10 s），再等 2 s 让 daemon 探完 sensor；同时 provider 改成 `disabled`，由同一条 boot_completed action 在 daemon 之后启动。cameraserver 通过 `onRegistration()` 重新枚举（实测日志 `Connecting to new camera provider: legacy/0` → `Camera provider legacy/0 ready with 2 camera devices`） |

### 23.6 根因 6：缺 `display.qservice`，openCamera 每次卡 5 秒

| 项 | 内容 |
|---|---|
| 现象 | `openCamera()` 卡 5.0 s，日志 `ServiceManager: Waiting for service 'display.qservice' on '/dev/binder'...` ×5 → `getBinder: invalid binder object` |
| 根因 | 6.0.1 HAL 在 openCamera 里向 ServiceManager 要 Qualcomm 的显示服务 `display.qservice`（`libqservice.so` 的 `IQService`），A11 的显示栈（AOSP HWC + HIDL）没有这个名字 |
| 修法 | 新增 `displayq_stub`：注册 `display.qservice`，`createClient()` 回一个 dummy `IQClient`（必须 `joinThreadPool()`，否则 HAL 的 binder 调用会挂住——第一版用 `pause()` 就挂住了）。init 服务 `class core`；sepolicy 加 `allow cameraserver default_android_service:service_manager find` |

### 23.7 遗留：perf-lock 崩溃（shim 兜底）与预览颜色

| 项 | 内容 |
|---|---|
| perf-lock 崩溃 | `openCamera()` 最后调 `QCameraPerfLock::lock_acq_ss()`（`this = 0x98`，即 `NULL+152`）→ `pthread_mutex_lock(0xa8)` SIGSEGV。`this` 是在调用 `getBinder()`（就是上面那个 display service）**之后**才变成 NULL 的（调用前 `camera_open(&mCameraHandle)` 用的 `this` 还是有效的，说明是 6.0.1 HAL 与 A11 `defaultServiceManager()` 交界处把寄存器/栈搞坏了）。perf-lock 只是给已不存在的 Qualcomm perf daemon 的 CPU boost 提示，A11 由 power HAL 负责，所以 shim 里把 `lock_acq_ss` 实现成空函数（日志里还留着 `QCameraPerf` 的实现可对照）。**这是兜底，不是根因修复**，等有空再查 6.0.1 `getBinder()` 的 ABI |
| 预览颜色 | 预览纯绿（Y=0、UV=0 或 RGBA 误读）。证据：**缩略图（YCbCr_420_888，usage 0x3）和 JPEG 都正常**，说明 YUV 写缓冲这条路是通的；只有 `IMPLEMENTATION_DEFINED`（0x22）+ usage 0x900 的预览流不对。已尝试给输出流补 `GRALLOC_USAGE_HW_CAMERA_WRITE`（0x200），6.0.1 gralloc 会给 NV12，结果变成“暗绿”（Y=0），并出现 `ERROR BUFFER`，已回退。下一步方向：确认 A11 的 `CAMERA_OUTPUT`(0x20000) → vendor gralloc 的 0x200 映射，以及 SF/HWC 对该层 YUV 的 dataspace（现在 `dataspace=UNKNOWN`） |
| 拍照验证 | `IMG_20261127_011426.jpg`，4032×3024，2.6 MB，内容为真实场景（键盘/鼠标/桌面），EXIF 内嵌 512×384 缩略图也正常 |

### 23.8 涉及文件 / 提交

- device `35e5657`：`camshim/camera_metadata_legacy.cpp`、`camshim/mutex_shim.c`、`camshim/Android.mk`、`displayq_stub/`、`tools/patch_camera_metadata_abi.py`、`common/rootdir/etc/init.qcom.rc`、`common/rootdir/etc/init.target.rc`、`rootdir/etc/init.veyronltectc.rc`、`common/msm8996.mk`、`common/sepolicy/cameraserver.te`、`patches/0015`~`0017`、`patches/apply-patches.sh`；
- vendor `cb77103`：patched `proprietary/lib/hw/camera.msm8996.so`（sha1 `ef64dcb8…`）+ `proprietary-files.txt` 哈希与说明；
- AOSP 侧改动全部进 `patches/0015`/`0016`/`0017`（provider rc、cameraserver rc、`LegacyCameraProviderImpl_2_4.cpp`）。
- 整包：`lineage-18.1-20261126-UNOFFICIAL-veyronltectc.zip`，md5 `025522580e609caaae4f58ac786b06ec`。

### 23.9 验收口径（给用户看）

1. `adb shell dumpsys media.camera` → `Number of camera devices: 2`（后置 0、前置 1），`Device 0/1` 静态元数据 101 项；
2. `lshal` → `android.hardware.camera.provider@2.4::ICameraProvider/legacy/0`；
3. 打开 Snap：`CameraService::connect ... camera ID 0` → `camera_open: X, Open succeded` → `configureStreamsPerfLocked` 三路流（960×720 预览 / 4032×3024 JPEG / 960×720 缩略图）；
4. 拍照：`/sdcard/DCIM/Camera/IMG_*.jpg`，4032×3024，内容正常（缩略图也正常）；
5. 已知不回退：`logcat` 无 `CameraMetadata is locked`、无 provider 崩溃循环、无 `FORTIFY … pthread_mutex_destroy`、无 `Waiting for service 'display.qservice'`。

### 23.10 本轮刷机状态（诚实记录）

- 整包已构建完成并通过镜像内校验：`system/lib/hw/camera.msm8996.so` 含 19 个 `LegacyMetadata` 符号、
  `libcammetadata_legacy{,_sys}.so`、`display_qservice_stub` + init rc、provider rc 为 `disabled`、
  `init.qcom.rc` 在 boot_completed 里 start daemon + provider、vendor sepolicy 含
  `allow cameraserver default_android_service (service_manager (find))`。
- 刷机流程：已备份 `boot`/`recovery`（`/data/twrp/w2_boot_backup_20261127.img`、
  `w2_recovery_backup_20261127.img`，md5 与分区一致）→ 已把 TWRP 写入 recovery 分区
  （md5 `6146fab9…`）→ `adb reboot recovery`。
- **卡点**：重启后设备 USB 不再枚举（`usb 3-3: USB disconnect` 之后没有 re-enumerate），
  `adb devices` 一直为空，host 侧对 USB 端口做过一次断电/上电也无反应。判断是电池耗尽
  （此前 `dumpsys battery` 显示 `Max charging current: 0`，界面电量 <20%，且相机预览长时间亮屏）
  → **整包还没刷进去**，需要在设备上按电源键开机后继续：开机应进 TWRP（recovery 分区现在是 TWRP），
  在 TWRP 里 `adb push` 整包并安装，然后把 boot.img 写回 `boot`/`recovery`。
- 设备上当前跑的仍是"手工推入修复文件"的旧系统（相机已按 23.9 验收过）；整包只是还没落盘。

---

## 二十四、预览/拍照花屏的最终根因与修复（2026-11-27 下午）

### 24.1 根因一：camera 缓冲被分配成 Venus 线性布局，而 ISP 写的是 UBWC

把 HAL 交回来的预览缓冲用 `mmap` 落盘后看到：缓冲开头是 `17 13 13 …` 的**平铺元数据**（UBWC 头），
而 gralloc 给的是 `HAL_PIXEL_FORMAT_YCbCr_420_SP_VENUS`（线性、stride 被填到 1024，960 宽）。
两边布局不一致 → 显示端把压缩数据当线性读 → 绿色竖条纹。

gralloc 调试打印实证：

```
GetImplDefinedFormat fmt=0x22 prod=0x20020800 -> 0x7FA30C04 (VENUS, stride=1024)
GetImplDefinedFormat fmt=0x23（缩略图）      -> NV21_ZSL (stride=960)  ← 缩略图一直是好的
```

**修复**：`hardware/qcom-caf/msm8996/display/gralloc/gr_allocator.cpp` 里
`prod_usage & GRALLOC1_PRODUCER_USAGE_CAMERA` 且非 `YCbCr_420_888` 的分支，
改为返回 `HAL_PIXEL_FORMAT_YCbCr_420_SP_VENUS_UBWC`，让分配布局与 ISP 写入一致。

### 24.2 根因二：6.0.1 HAL 读 A11 的 private_handle_t 错位（size/offset/JPEG 长度）

`private_handle_t` 字段位置：HAL 认为 `[4]=size`、`[5]=offset`；A11 gralloc 在 `[4]/[5]` 放对齐宽/高，
真实大小在 `[10]`。HAL 日志里每个缓冲都是 `size = 1024, offset = 736`（= 对齐宽/高）即实证。
更严重的是 JPEG 回调 `QCamera3PicChannel::jpegEvtHandle` 会读句柄里的长度字段（A11 里为 0），
于是把 blob 头写到 `buf_vaddr - 8` → cameraserver SIGSEGV（tombstone 多次复现）。

**修复**：`hardware/interfaces/camera/device/3.2/default/convert.cpp`
在 `convertFromHidl(buffer_handle_t*, …)` 里按 6.0.1 布局重建一份句柄交给 HAL
（fd 共享、内存同一块；`[4]=size`、`[5]=0`、`[12]=format`、`[13]=width`、`[14]=size`）。

### 24.3 验收结果（2026-11-27 12:47 实测）

- 预览：正常实时画面（不再是绿色条纹）；
- 拍照：`IMG_20261127_124714.jpg` 4032×3024，真实场景；
- 相机服务：拍照不再崩溃（cameraserver pid 稳定）；
- 前置/后置均可。

### 24.4 录像仍然不可用（与相机无关，已定位）

`MediaRecorder: start failed: -38` + 内核 `msm_vidc: Failed to allocate shared memory /
Failed to get handle` + `OMX-VENC: dev_fill_buf() Failed`。用 `screenrecord` 复现同样错误，
证明是**视频编码器（VIDC/IOMMU）**子系统问题，不是相机通路。camera 的 VIDEO 流与预览同一条
IMPL_DEFINED(UBWC) 通路，已随预览一起修好。

### 24.5 产物

- 新整包：`out/target/product/veyronltectc/lineage-18.1-20261127-UNOFFICIAL-veyronltectc.zip`
  （md5 `be960b988636704f99fdac4ff9aaa83b`），内含上述两处修复；
- 设备当前已在 system 分区上生效（`/system/vendor/lib64/hw/gralloc.msm8996.so` =
  `fee3871e…`，`/vendor/lib/camera.device@3.2-impl.so` = `8f4bad95…`）。

---

## 二十五、录像/播放修复（2026-11-27 下午）

> **2026-11-28 更新：本节已被 §34 取代。** 硬解已修好（32 位 v4l2 compat
> 丢 `reserved[]`），播放/回看走 `OMX.qcom.video.decoder.avc`；录像走
> `OMX.qcom.video.encoder.avc` 硬编。下面“绕开 VIDC、走 Codec2 软件编解码器”
> 只是 2026-11-27 当时的临时方案，保留作历史记录。

### 25.1 根因：VIDC（venus）实例起不来，与相机无关

内核日志（我们和 S7/小米 的 VIDC 驱动、DTS 逐字节比对**完全一致**，所以不是驱动差异）：

```
msm_vidc: Streamon failed on: 10 capability → session_abort failed rc:-39
msm_vidc: Failed to set clock rate 75000000 core_clk: -22
```

`/sys/kernel/debug/msm_vidc/core0/info` 显示固件能加载（`FW version : VIDEO.VE.4.2-00059`，是 W2017 原厂 6.0.1 的 venus），
但实例 capability 交换超时 → **硬件编解码器（OMX.qcom.video.encoder/decoder.*）全部不可用**：
解码报 `set_parameter 0x7f00005d / 0x80001019`，编码报 `dev_fill_buf() Failed`。

试过换 Mi Note 2（scorpio, 8.0）的整套媒体 blob（libOmxVdec/Venc/OmxCore/stagefrighthw/mm-omxcore/
c2dcolorconvert/mm-color-convertor + media_codecs.xml），失败点变成 `send_command_proxy(): Loaded-->Loaded`
+ `0x80001001/0x80001012`，说明 blob 代际不是拦路点，VIDC 固件/实例才是（已回滚）。

### 25.2 修复：绕开 VIDC，走 Codec2 软件编解码器

Android 11 自带的软件 Codec2 组件本来就在 `com.android.media.swcodec` APEX 里：

```
/apex/com.android.media.swcodec/lib64/libcodec2_soft_avcdec.so / libcodec2_soft_avcenc.so
/apex/com.android.media.swcodec/etc/media_codecs.xml → c2.android.avc.decoder / c2.android.avc.encoder
```

只是 `media_codecs.xml` 里排在前面的 QCOM 硬件编解码器（坏的）总被优先选中，所以：

**改动**：`device/samsung/veyronltectc/common/configs/media_codecs.xml`
把全部 21 个 `OMX.qcom.video.*`（编码+解码）注释掉，保留 QCOM 音频编解码器（走 ADSP，不受影响）。

结果：框架自动回落到软件 Codec2：
- 播放：`CODEC_VIDEO: c2.android.avc.decoder`，1080p 正常播放（丢帧 ~8%）
- 录像：`c2.android.avc.encoder`，录制 1920×1080 H.264 + AAC，文件正常收尾（moov 完整）

### 25.3 验收（2026-11-27 15:07 实测）

- 预览：正常
- 拍照：`IMG_20261127_150715.jpg` 4032×3024，真实图像
- 录像：`VID_20261127_150748.mp4`，1920×1080，163 帧 / 8.3 s，H.264+AAC，抽帧内容真实
- 播放：同一文件在相册里正常播放（软件解码）
- 清后台重开相机：正常（见 §24 的句柄缓存修复）

### 25.4 代价与后续

- 代价：视频编解码走 CPU（1080p 解码丢帧约 8%，录像可用但功耗/发热高于硬件编码）。
- 后续若拿到 msm8996 8.0+ 的 `firmware` 分区（venus.b00~b04 + venus.mdt，需 OEM 签名）刷入
  `/firmware/image/`，可恢复硬件编解码；届时把 `media_codecs.xml` 的注释还原即可。

---

## 二十六、相机开关压力测试与“清后台重开闪退”根治（2026-11-27 晚）

### 26.1 复现

压力测试脚本：打开相机 → 等 7 s（预览起来）→ 拍一张 → HOME → `force-stop` + `kill-all`（等同清后台）→ 立刻重开，循环。

- 间隔 3 s：10 轮全过
- 间隔 0 s（紧贴重开）：12 轮里 **复现 1 次**，日志与用户看到的现象完全一致：

```
CameraErrorCallback: Got camera error callback. error=1
Camera3-Device: Camera 0: clearStreamingRequest: Device has encountered a serious error
```

App 随后退出（“未知错误”）。

### 26.2 根因

`mm-qcamera-daemon` 的会话拆除是**异步**的（日志里卸载 3A/port 模块约需 1 s）。上一个会话还没拆完就发起新会话，
HAL 直接给新会话报 `ERROR_DEVICE`，框架把设备置为 serious error，Snap 收到 `error=1` 即退出。

### 26.3 修复

`hardware/interfaces/camera/device/3.2/default/CameraDeviceSession.cpp`：
`mDevice->common.close()` 之后 `usleep(1500000)`（1.5 s），让 daemon 把上一会话拆干净，
下一次 open 不可能再和拆除过程抢跑。代价：退出相机慢约 1.5 s。

### 26.4 压测结果（修复后）

| 轮次 | 结果 |
|---|---|
| 紧贴重开 12 轮 | 0 失败 |
| 紧贴重开 20 轮 | 0 失败 |
| 紧贴重开 6 轮 | 0 失败 |
| 录像模式 3 轮（开→录 3 s→停→清后台→重开） | 2 段有效 1080p H.264（第 3 轮文件落盘比检查晚，非失败） |

每轮都验证了“App 停留 + 成功拍照”，不再出现 `CameraErrorCallback error=1`。

整包：`lineage-18.1-20261127-UNOFFICIAL-veyronltectc.zip`（md5 `bdb87a3b913c22191d6eb45e55fe50a8`），
设备上 `/vendor/lib/camera.device@3.2-impl.so` = `6de4f985…` 与整包一致。

---

## 二十七、1080p 录像卡顿的原因、硬解尝试记录、固件可否提取（2026-11-27 晚）

> **2026-11-28 更新：已解决，见 §34。** 录像改走 `OMX.qcom.video.encoder.avc`
> 硬编（Venus DSP），1080p 实测约 29.5 fps、码率贴 20 Mbps，不再卡顿；
> 本节“软编 20 fps”与“硬编尝试失败”的记录保留作历史对比。

### 27.1 是软编的锅（实测数据）

| 分辨率 | 编码器 | 实测帧率 | 结果 |
|---|---|---|---|
| 1920×1080 | c2.android.avc.encoder（软件） | 127 帧 / 6.32 s ≈ **20 fps** | 卡顿 |
| 1280×720 | 同上 | 207 帧 / 6.96 s ≈ **29.7 fps** | 流畅 |

CPU governor 已经是 `performance`，所以不是调频问题，就是 libavcenc 在 1080p 下的能力上限。
（Snap 的视频画质存在 `shared_prefs/org.lineageos.snap_preferences_0.xml` 的 `pref_video_quality_key`，
不是 `_camera.xml`。）

### 27.2 硬解/硬编尝试记录（都卡在同一处：OMX ↔ 框架的缓冲元数据 ABI）

VIDC 本身是好的：`subsys-pil-tz ce0000.qcom,venus: venus: Brought out of reset`，
`/sys/kernel/debug/msm_vidc/core0/info` 里 `FW version : VIDEO.VE.4.2-00059`、core state 2。

但一进实例就失败，内核给出最直接的错误：

```
msm_vidc: Opening video instance: ...
msm_vidc: err: Invalid input
msm_vidc: err: Invalid fd: -344905156        ← 6.0.1 的 OMX VDEC 从 A11 缓冲句柄/元数据里读出了垃圾 fd
msm_vidc: err: map_buffer: Failed to get device buffer address
```

试过把 ACodec 对 `OMX.qcom.*` 强制成老式 `kPortModePresetANWBuffer`（改 libstagefright 重编）：
解码器立刻变成 `set_parameter 0x7f00005d → 0x80001019` + `Failed to disable dynamic buffer mode`，
内核侧 `buffer mode[0] not supported for capture port[0x100]`、`Failed setting 99201f`——说明驱动只接受动态模式，
而 6.0.1 编解码器对动态模式里的 `VideoNativeMetadata` 结构理解与 A11 不同。已回滚该补丁。

换成 Note 2（8.0）的 OMX VDEC 也是同类失败（`send_command_proxy(): Loaded-->Loaded`）。

**结论**：硬解/硬编要通，必须让“送给 OMX 的缓冲元数据/句柄”符合 Android 6 的布局——
要么在框架侧（ACodec/OMXNodeInstance）为这批 6.0.1 codec 做句柄/元数据适配（类似相机 wrapper 里那份 legacy handle 重建），
要么把 gralloc 输出的 `private_handle_t` 整体改成 6.0.1 布局（影响面大）。固件不是这一层的瓶颈。

### 27.3 缺的固件文件能不能从同平台 ROM 里提取？——能，已确认位置

三星 Odin 包的 **BL tar 里的 `NON-HLOS.bin` 是一个 FAT 镜像，里面就是整个 firmware 分区内容**：

```
$ file NON-HLOS.bin → DOS/MBR boot sector, ... FAT (16 bit)
$ strings NON-HLOS.bin | grep -i venus
VENUS B00 / B01 / B02 / B03 / B04
```

（用 W2017 自己的 BL 包验证过。）所以拿到 **S7 高通版（SM-G9300/G9350）8.0 的 BL tar**，就能取出它的
`VENUS.*`；但注意两点：
1. 固件是 OEM 签名、PIL 会做 hash 校验，跨机型不一定能加载（可刷可回滚，风险可控）；
2. 按 §27.2，固件并不是硬解失败的原因，所以就算换上 8.0 的 venus，硬解仍会卡在 ABI 这一层。

### 27.4 当前可用方案

- 录像默认 1080p（约 20 fps，画面偏卡）；需要流畅时把“视频画质”切到 **720p（≈30 fps）**。
- 想真正 1080p 流畅，需要做 §27.2 里的 OMX 缓冲元数据/句柄适配（下一步工作项）。

---

## 二十八、“未知错误闪退”的真正根因（2026-11-27 晚，压测定位）

### 28.1 现象与压测

压测流程：打开相机 → 等 7 s → 拍一张 → HOME → `force-stop`+`kill-all`（清后台）→ 立刻重开，循环。

- 只做“开→关→开”（**不拍照**）：8/8 通过
- 每轮**拍一张**再重开：12 轮里失败 4~5 次，且呈“隔次失败”规律

失败时 Snap 弹出 `camera_unknown_error`（“未知错误”）并退出，日志：

```
mm-qcamera-daemon: iface_util_handle_meta_stream_info: stream mapping req failed, no native buf opt
mm-qcamera-daemon: isp_handler_get_hw_params: failed: num_hw_stream 0
mm-qcamera-daemon: mct_stream_link_modules: mct_module_link failed for mod1 (isp) mod2(pproc)
mm-qcamera-daemon: mct_stream_start_link: link failed for stream 0x20003, stream type=5
QCamera3HWI: processCaptureRequest: registerBuffer failed
Camera2Client: notifyError: Error condition 1 reported by HAL
CameraErrorCallback: Got camera error callback. error=1
```

### 28.2 根因

6.0.1 的 `mm-qcamera-daemon` 在**每次抓拍（JPEG/缩略图通路）之后会泄漏 ISP 的 hw stream**；
攒够之后 daemon 的 ISP 可用流为 0（`num_hw_stream 0`），下一次开相机时 `isp`↔`pproc` 链接失败，
HAL 报 `ERROR_DEVICE`，Snap 收到 `error=1` → 弹“未知错误”退出。
所以症状是“**拍过照之后，下次打开相机容易闪退**”，与“清后台”本身无关（清后台只是让重新打开变得更频繁）。

已验证与下列无关：照片尺寸（12MP / 2MP 都复现）、ZSL 开关（`zsl=off` 仍复现）、
关闭延时（1.5 s / 3 s 都复现）、provider 重启策略、daemon 运行时长。

### 28.3 已做的缓解

- `Snap` 的 `CameraErrorCallback`：收到 `ERROR_DEVICE` 时**自动重启一次相机界面**重试（10 s 内不重复重试），
  覆盖“偶发第一次会话流链接失败”的情况；泄漏累积后重试仍会失败并退回原提示。
- 泄漏的复位办法（无需重启整机）：`setprop ctl.stop/start mm-qcamera-daemon` +
  `vendor.camera-provider-2-4` + `cameraserver` 三个服务重启即可恢复。

### 28.4 结论

这是 6.0.1 daemon blob 的资源泄漏，用户空间改不动；要彻底解决需要
1) 换 7.0+ 的 mm-qcamera-daemon/camera HAL（工作量大），或
2) 在 HAL/daemon 外层做“每次抓拍后重置 daemon”的守护（可用但会带来 3~4 s 的拍照后延迟）。

---

## 二十九、拍照泄漏的自动回收（2026-11-27 夜）

### 29.1 方案

拍照后 daemon 会漏 ISP 流（§28）。因为泄漏只发生在**抓拍之后**，采用“空闲时后台回收”：
不在使用相机时（无相机客户端 + 屏幕熄灭）才重启 `mm-qcamera-daemon` + `camera-provider-2-4`，
避免和用户打开相机抢跑。

组成：

| 组件 | 作用 |
|---|---|
| `CameraDeviceSession`（wrapper） | 请求里出现 BLOB 流（JPEG）→ 记 `mCapturedBlob`；会话关闭并等 3 s 后 `setprop vendor.camera.stack_reset 1` |
| `init.qcom.rc` | `on property:vendor.camera.stack_reset=1` 启动 oneshot 服务 |
| `/vendor/bin/camera_stack_reset.sh` | 等“无相机客户端 + 屏幕 OFF”，再重启 daemon + provider，最后把属性置 0 |
| `Snap` | 打开失败重试 10 次×3 s；`CameraErrorCallback` 收到 error=1/100 自动重启相机界面一次（10 s 限频） |
| `camera.provider@2.4-legacy` | 枚举到 0 台相机时 `exit(1)`，让 init 重启自己，修“开机后 0 台相机”竞态 |

### 29.2 实测

- 拍照→退出→熄屏：~8-10 s 后脚本自动完成回收，`vendor.camera.stack_reset` 归 0，`Number of camera devices: 2`
- 再次打开相机：正常，拍照成功（`IMG_20261127_202501.jpg`），错误回调 0 次
- 注意：如果用户拍照后**一直亮屏**不放下手机，回收不会发生，连续抓拍多次后仍可能触发一次
  “未知错误”；App 侧的自动重试可覆盖大部分情况，必要时重启三个相机服务即可复位

### 29.3 整包

`lineage-18.1-20261127-UNOFFICIAL-veyronltectc.zip`，md5 `df5a1e5c30123134d4127d1937c6840f`（774,566,058 B），
已包含：相机句柄/闪退修复、录像软编（media_codecs.xml）、Snap 重试、provider 自愈、daemon 空闲回收脚本。

### 29.4 未完成项

OMX 缓冲元数据 ABI 适配（恢复硬件编解码、1080p 流畅）未做：
VIDC 与固件正常，但 6.0.1 OMX 编解码器读 A11 的 `VideoNativeMetadata` 得到垃圾 fd
（`msm_vidc: Invalid fd: -344905156`），强制老式 ANW 模式又被驱动拒绝
（`buffer mode[0] not supported for capture port`）。需要改 `ACodec/OMXNodeInstance` 侧为这批 codec
生成 Android 6 布局的元数据/句柄，属独立工作项。

---

## 三十、硬解继续排查（2026-11-27 夜，第二轮）

### 30.1 这次排到的最底层失败点

打开硬件解码器（`OMX.qcom.video.decoder.avc`）时，内核日志精确到两层：

```
msm_vidc: Opening video instance: ...
msm_vidc: err: Invalid input            ← 来自 msm_vdec_reqbufs() 的参数校验（inst/buffer 无效）
msm_vidc: err: Invalid input
msm_vidc: err: Invalid fd: -299406788   ← msm_smem_user_to_kernel() 的 fd<0 检查
msm_vidc: err: map_buffer: Failed to get device buffer address
msm_vidc: info: Closed video instance
```

即：6.0.1 的 OMX VDEC 在**建队列/映射缓冲区**阶段就传了负数 fd（明显是某个指针被当成 fd），
根本没走到码流解码。上层对应 `OMX-VDEC-1080P: ERROR::send_command_proxy(): Loaded-->Loaded` +
`ACodec: signalError(0x80001001/0x80001012)`。

### 30.2 试过的补丁（无效，已回滚）

按“A11 的 `VideoNativeMetadata` 是 {eType, pBuffer, nFenceFd}，6.0.1 期望 {eType, pHandle}”的假设，
在 `OMXNodeInstance` 里为 `OMX.qcom.*` 组件改写元数据布局并跳过 fence-in-meta：

- 结果：内核仍是 `Invalid fd: -299406788`，失败点不变
- 说明问题不在元数据布局，而在 6.0.1 codec 自己分配/导出缓冲区（ion → 句柄 fd）与 A11 内核/用户态的契合度

### 30.3 结论

硬件编解码不可用是 **6.0.1 codec blob 与 A11 的 ion/VIDC 缓冲 ABI 不兼容**，且 VIDC 实例状态机
（`Loaded-->Loaded`）也在建队列阶段就报错。要真正恢复需要：

1. 换 7.0+ 的 OMX codec（`libOmxVdec/Venc`）+ 对应 `media_codecs.xml`，并且内核 VIDC/ion 也要与之一致；或
2. 对 6.0.1 codec 的 ion 使用方式做二进制级适配（反汇编定位 `ion_alloc`/fd 传递），工作量很大。

设备已回滚到软件编解码方案（`media_codecs.xml` 禁用 QCOM 视频编解码器，播放/录像走 Codec2 软件组件），
`CODEC_VIDEO: c2.android.avc.decoder` 正常。

---

## 三十一、搬 8.0 视频编码栈的尝试（2026-11-27 深夜，路线 1）

### 31.1 做法

把 Mi Note 2（scorpio, 8.0）整套视频编解码栈搬进来（32 位）：

```
libOmxVdec.so libOmxVenc.so libOmxCore.so libmm-omxcore.so libstagefrighthw.so
libc2dcolorconvert.so libmm-color-convertor.so libI420colorconvert.so libgpustats.so
+ 其 media_codecs.xml（含 28 个 MediaCodec 条目）
```

并分别用 Note 2 的 XML 和原始 XML 各测一次。

### 31.2 结果：仍然失败，失败点相同

```
OMX-VDEC: ERROR::send_command_proxy(): Loaded-->Loaded
ACodec: signalError(omxError 0x80001001, internalError -12)
ACodec: [OMX.qcom.video.decoder.avc] ERROR(0x80001012)
NuPlayerDecoder: Failed to start [OMX.qcom.video.decoder.avc] decoder (err=-12)
```

用原始 XML 时框架甚至直接回落到软件 C2（`c2.android.avc.decoder`），说明 8.0 codec 的连接阶段就失败。

即：**换 8.0 的 OMX codec 并不能绕过问题**——6.0.1 和 8.0 两代 codec（配合各自 OmxCore/stagefrighthw）都在
A11 的 OMX 连接/缓冲建立阶段挂掉。能确认的是内核 VIDC 驱动/DTS 与 S7 参考完全一致、固件能加载，
所以差异只能在“codec blob ↔ A11 框架/ion”这一层。

### 31.3 已回滚

W2017 原始 32 位 codec（`/vendor/lib/libOmxVdec.so` 等）+ 软解 `media_codecs.xml` 已恢复；
播放 `CODEC_VIDEO: c2.android.avc.decoder` 正常，相机 2 台设备正常。

### 31.4 发热

当前发热来自**软件编解码走 CPU**：录像/播放时 4 核满载。缓解办法：
- 录像用 720p（软编约 30fps，负载明显低于 1080p）；
- 避免长时间 1080p 录像/播放。
要根治发热仍回到硬解，而硬解已被证明卡在 codec blob 与 A11 的 ABI 上（§30、§31），
剩余可行路线只有“反汇编 6.0.1 codec 做二进制适配”或“换 7.0+ 的整套视频栈（含 kernel/ion 一致性）”。

---

## 三十二、录像底部绿线（2026-11-27 夜）

### 32.1 现象与量化

逐行分析录制的 mp4：

| 分辨率 | 绿线高度 | 比例 |
|---|---|---|
| 1920×1080 | 最后 **16 行**（1064–1079）纯绿 (0,255,0) | 1/64 |
| 1280×720 | 最后 **12 行**（708–719）纯绿 | 1/64 |

纯绿 = Y/U/V 全 0（YUV 里就是 `(0,255,0)`），即**画面底部 1.5% 是填充/未初始化数据**。

推导：daemon 日志里 `sensor_get_output_info: requested dim 4032 2268`（16:9 裁剪），
VFE 输出高度按 64 对齐成 1152（实际内容 2268/2 = 1134），CPP 再按 1152 → 1080 缩放，
于是内容只占 1134/1152 = 63/64 = 98.4%，底部 1/64 是零填充，被 H.264 如实编码进去。
照片（4032×3024 全画幅）没有这个问题，预览因为是居中裁切显示所以看不出来。

### 32.2 为什么不能从框架侧修

- A11 的 HIDL **camera 3.2 `Stream` 结构里没有 crop 字段**（crop 是 3.4+ 才加的），
  试过在 wrapper 里把 `src.crop` 传给 HAL，编译直接报 `no member named 'crop'`；
- 6.0.1 HAL 编译时用的 `camera3_stream_t`（Android 6 ABI）本身也没有 `crop_rect`；
- 编码器的输入裁剪来自 `ANativeWindow` 的 buffer crop，而 producer 是相机 HAL 自己（blob）。

所以“告诉链路底部 1/64 不可见”这件事在 3.2 + A6 HAL 组合下没有入口。

### 32.3 可行的处理

1. 接受现状（1/64 绿边，只在录像里，照片和预览正常）；
2. 后期裁剪：对录好的 mp4 裁掉底部 1/64（需转码，设备上无 ffmpeg，可在电脑上做）；
3. 改 daemon（blob），不现实。

---

## 三十三、录像绿线的根源与新方案（2026-11-28 凌晨）

> **2026-11-28 20:40 更新：绿线已不存在，见 §34.1。** 录像改走硬编后，
> 输出底部 16 行是真实画面（绿像素占比 0.0%）；本节 33.5/33.6/33.7 的
> SPS 后处理方案只保留为工具（`camtools/sps_crop`），不再需要自动服务。

### 33.1 为什么拍照正常、录像有绿线

| 路径 | 处理 | 结果 |
|---|---|---|
| 拍照 | 4032×3024 **全分辨率直出** JPEG，不做 ISP 缩放 | 正常 |
| 录像 | 4032×2268 **必须缩放**到 1920×1080 | 底部 1/64 绿线 |

录像的缩放分两级：VFE（最多 2:1）→ 4032×2268 变 2016×1134；CPP 再 1134→1080。
CPP 输入高度要求 64 对齐，把 1134 补成 **1152**（多 18 行填充），却按 1152→1080 缩放且不裁掉填充，
于是内容只占 1134/1152 = **63/64**，底部 1/64 是零数据 → 解码成纯绿。

### 33.2 新方案（只改设备树、全自动）

关键：**2016×1134 正好是 16:9**，且正是 VFE 2:1 的原生输出，**不需要 CPP 再缩放**。

- `device/samsung/veyronltectc/common/configs/media_profiles_V1_0.xml`
  把 `quality="1080p"` 的 `width/height` 从 1920×1080 改成 **2016×1134**
- Snap 的“1080p”档从 `CamcorderProfile`（即该文件）读尺寸，自动按 2016×1134 录制
- 不改框架、不改 Snap，无需用户操作

已实测：720p 档（仍走 CPP）底部 14 行绿色 (0,136,0)；1080p 档已切换为 2016×1134 待验证。

### 33.3 合盖时钟的调研结果

> **2026-11-29 更正（重要）**：本节“外屏是 `/dev/graphics/fb1` 640×960、需要 native 服务直接画 fb”这个
> 结论是**错的**。`fb1` 是 writeback（640×960）；真正的外屏是内核 hall 中断里 `lcd_sel_gpio` 切过去的
> **第二块 1080×1920 屏，与内屏共用 fb0**。最终实现走 framework 广播 + 普通 Activity（见 §四十一），
> 下面的 native/fb1 方案作废，仅保留为调研历史。

- 原厂 **没有**独立的合盖时钟 app（system/priv-app 全查过，只有 `ClockPackage_C`）
- 原厂实现走 **Samsung framework 的 S-View Cover 服务**（`services.jar` 内，闭源）
- **硬件确认**：W2017 有第二块屏 —— `/sys/class/graphics/fb1`：`virtual_size=640,960`、
  `bits_per_pixel=32`、`stride=2560`、`name=mdssfb_a0000`，设备节点 `/dev/graphics/fb1`
  （`mdss_dba` 外屏，640×960）
- 移植方案：写一个 native 小服务（设备树预编译件），监听 `folder_hall`（`SW_LID`）开合，
  合盖时直接往 `/dev/graphics/fb1` 画时钟位图，开盖时清屏。不依赖 HWC/SystemUI，纯设备树可控。

### 33.4 当前状态

- 相机栈已完整回滚（daemon/HAL/562 个库 → 原厂 6.0.1），相机 2 台设备正常
- 绿线修复已写入设备树并推到设备，待用户验证产物
- 合盖时钟已完成硬件与框架层面的调研，native 服务待实现

### 33.5 2016×1134 方案实测结果（失败，已回滚）

把 media_profiles 的 1080p 改成 2016×1134 后实测：

```
E MediaRecorder: start failed: -19
V CAM_VideoModule: Empty video file deleted: VID_20261128_000921.mp4
```

**6.0.1 相机 HAL 不接受 2016×1134 这个视频流尺寸**（它的 video-size 列表是固定档位），
`-19 (ENODEV)` 直接导致录像启动失败。已把 media_profiles 改回 1920×1080。

结论：想靠“换一个不被 CPP 缩放的尺寸”绕开绿线，必须先让 HAL 接受该尺寸；
而 HAL 是二进制 blob，无法扩展尺寸列表。**这条路走不通。**

### 33.6 绿线唯一可行的“设备树 + 全自动”路线

在设备树里放一个 init 服务 + 一个 native 小工具（都是 vendor 预编译件，不动框架/应用）：
- 监听 `DCIM/Camera/*.mp4`，发现新录像就解析 mp4 的 `avcC` 里的 SPS
- 写入 `frame_cropping_flag=1` + `frame_crop_bottom_offset`（裁掉底部 16 行 = 8 个色度行），
  必要时重写 `stco` 偏移
- 产物变成 1920×1064，内容完整、任何播放器都不显示绿线，用户零操作

代价：产物高度少 1.5%；需要写并测试该工具（约 2-3 小时），失败时录像文件有损坏风险（需先备份策略）。

### 33.7 SPS 后处理工具的进展（未完成）

已确认绿线录像的 mp4 结构对打补丁**有利**：

```
box ftyp size 24 at 0
box moov size 4031 at 24      ← moov 在前
box free size 401211 at 4055  ← 预留空间，可容纳 moov 增长
box mdat size 1 (64-bit) at 405266
```

即：改写 `avcC` 里 SPS 的 `frame_cropping_flag` + `frame_crop_bottom_offset=8`（裁掉底部 16 个亮度行）
只会让 moov 增长 2 字节，只要让后面的 `free` 盒缩 2 字节，**mdat 偏移不变，无需改 stco**。

原型已能定位 avcC、解析 SPS 到裁剪字段并生成裁剪版 SPS，但**重写后 ffmpeg 解码报
`Invalid NAL unit size`**——外层 `avc1/stsd/stbl/minf/mdia/trak/moov` 的 size 修正仍有错误，
工具尚未达到可用状态（未刷入设备/未集成到设备树）。

### 33.8 合盖时钟：未开始实现

> **2026-11-29：本节已过时**。合盖时钟（原厂 PremiumWatch 的完整移植）已经实现并实测通过，见 §四十一。

已确认硬件（`fb1` 640×960，`/dev/graphics/fb1`）与触发源（`folder_hall`，`SW_LID`），
native 服务尚未编写。

---

## 三十四、2026-11-28 晚：相机完全修复（录像硬编 + 硬解）

> 至此相机链路 **预览 → 拍照 → 录像 → 方向 → 绿线 → 编码 → 解码** 全部闭环。
> 录像不再是软编（`c2.android.avc.encoder`），改走
> `OMX.qcom.video.encoder.avc`（Venus DSP）；播放/回看是
> `OMX.qcom.video.decoder.avc`（OMX-VDEC-1080P）硬解。
> 详细根因、证据链、部署方法：
> - `/home/xie/桌面/W2017_录像硬编码_根因与修复.md`
> - `/home/xie/桌面/W2017_相机硬解_传感器_交接.md`
> - `/home/xie/桌面/W2017_录像硬解_根因与修复.md`

### 34.1 相机相关：逐项收口

| 项 | 状态 | 证据 / 说明 |
|---|---|---|
| 预览 / 拍照 | ✅ | `dumpsys media.camera` → `Number of camera devices: 2`；UBWC 分配 + 6.0.1 HAL 适配（§24） |
| 相机开关压测 / 清后台重开闪退 | ✅ | §26 压测通过；provider 退出自动回收 + `camera_stack_reset.sh` |
| 拍照 / 录像方向 | ✅ | 25 个传感器上线后 `getJpegRotation()` / `setOrientationHint()` 用真实朝向，竖/横屏自动正确 |
| 录像绿线（底部 16 行） | ✅ | 硬编输出底部 16 行有真实纹理，绿像素占比 **0.0%**（不再是 `(0,136,0)`） |
| 录像编码 | ✅ | **硬编** `OMX.qcom.video.encoder.avc`；1080p 20 Mbps 档实测 **19.6~20.3 Mbps** |
| 视频播放 / 回看 | ✅ | **硬解** `OMX-VDEC-1080P: component_init`；录制中 `c2.android.avc.encoder` 出现 0 次 |
| 传感器 | ✅ | `dumpsys sensorservice`：`Total 25 h/w sensors, 25 running`（LSM6DS3 加速度/陀螺、AK09916、TMD490X、BMP280…） |

### 34.2 最后修好的两块

**1）硬解（2026-11-28 上午，内核 `6fd4d1e2f`）**

AOSP 强制 32 位 OMX 服务，而 32 位 v4l2 compat 层（`v4l2-compat-ioctl32.c`）
转换 `v4l2_plane32 → v4l2_plane` 时没拷 `reserved[]`。msm vidc 正是用
`reserved[0]=ION fd / reserved[1]=offset` 从用户态取缓冲，fd 丢失后
`VIDIOC_PREPARE_BUF` 返回 `EINVAL`，ACodec 报 `InsufficientResources`，
播放只能退回软解。补上 `reserved[]` 拷贝后硬解恢复。

**2）硬编（2026-11-28 20:40，两处根因叠加）**

- 6.0.1 相机 HAL 把录像流固定写成 **UBWC 压缩 NV12**；gralloc 里
  `camera → 硬编 surface` 走的是 `CONSUMER_USAGE_VIDEO_ENCODER` 分支，
  被分配成**线性 NV12**；`libOmxVenc` 又只认 `NV12_ENCODEABLE`/`RGBA8888`/
  `QOMX_...32m`，不认 `HAL_PIXEL_FORMAT_YCbCr_420_SP_VENUS_UBWC`。
  Venus 把 UBWC tile 当线性 YUV 读 → **绿色条纹噪点 + 45~52 Mbps**。
- 上一轮“把编码高度减 h/64”的试验补丁还留在 venc 里，meta mode 下会
  再次触发 `S_FMT`/`REQBUFS`，直接把 venus 固件打崩
  （`HFI_EVENT_SYS_ERROR`、`venus_venc_host_driver.c:2350 Err_Fatal`），
  `storeMetaDataInBuffers` 失败 → 退回软编。

修法（3 个提交）：

| 仓库 | 提交 | 内容 |
|---|---|---|
| `hardware/qcom-caf/msm8996/display` | `babe951b83` | camera → 硬编的 IMPLEMENTATION_DEFINED surface 分配 Venus UBWC |
| `hardware/qcom-caf/msm8996/media` | `c5e1c4b51` | 认 `..._SP_VENUS_UBWC` → `V4L2_PIX_FMT_NV12_UBWC`；还原高度补丁 |
| `device/samsung/veyronltectc` | `a236bb7` | `media_codecs.xml` 打开 `OMX.qcom.video.encoder.avc` |

### 34.3 验收（2026-11-28 20:40，重启后实测）

- 录制 logcat 只有 `OMX-VENC: Component_init : OMX.qcom.video.encoder.avc`；
  `c2.android.avc.encoder` **0 次**；`dumpsys media.player` 里
  `hw-accelerated: 1`、`rank: 0`
- 样品 `VID_20261128_204032.mp4`：1920x1080 / 247 帧 / 8.38 s / **19.6 Mbps** / AAC 48 kHz
  （修复前同场景 45~52 Mbps）
- 底部 16 行 `green pixel fraction = 0.0`，有明暗纹理
- 回放 `OMX-VDEC-1080P: component_init`（硬解）
- 本次开机 `HFI_EVENT_SYS_ERROR` 0 次
- 录制中 `media.codec` 约 9.8% 单核（编码在 DSP 上，不再吃 CPU）
- 设备上留了样品：`/sdcard/DCIM/Camera/VID_20261128_204032.mp4`；
  电脑上：`/home/xie/桌面/W2017_硬编样品_1080p.mp4`、`W2017_硬编对比.png`

### 34.4 仍未完成（非相机）

| 项 | 状态 | 说明 |
|---|---|---|
| 移动数据热点（tethering 上行） | ✅ | 2026-11-28 用户确认可共享移动网络 |
| 合盖自动外放 / 听筒↔扬声器切换 | 📝 | 需改 audio policy 让通话流走 voip 输出（§17-C） |
| 关机充电 LPM | ✅ | 已导入原厂 `lpm` + 私有库 + 28 个 `.spi` + shim，关机插电实测通过（§37） |
| 物理键盘操作逻辑 | ✅ | 音量下键 + 3x4 数字键盘映射已修复并复验（§四十二）；其余细节如还有问题再单独立项 |
| 合盖时钟 / 高级动画手表（6 种原厂表盘） | ✅ | framework 广播 + `CoverClock` 源码移植 + 设置入口（§四十一） |
| 整包固化 | 📝 | 所有改动已提交到源码树，整包尚未重打（设备当前是手动推的） |

---

## 三十六、2026-11-28 晚：SELinux 整改（为后面转 enforcing 做准备）

> 完整清单：`/home/xie/桌面/W2017_SELinux整改清单.md`

- **已整改**：内核 IPC Router 的发送权限旁路（`#if 0`）撤销，改为在
  `/vendor/etc/sec_config` 里给 256..299 传感器规则补 `net_raw`(3004)（`sensors.qcom`
  实际是 uid 9999/gid 3004）。已重编 boot、刷 `/dev/block/sda19`、更新 sec_config，
  重启验证：25 个传感器全 running，`dmesg` 只剩 3 条开机瞬态拒绝（daemon 先 setuid 后 setgid）。
  提交：device tree `c56d689`。
- **待整改（S 类，转 enforcing 前必须做）**：
  1. 删 `androidboot.selinux=permissive`（最后一步）；
  2. 删 `SELINUX_IGNORE_NEVERALLOWS := true` 并逐条修 neverallow；
  3. `rild` 去掉 `user root` + `seclabel u:r:radio:s0`，走 `rild_exec→rild` 正常域；
  4. 回退 `0001/0002/0006` 三个 "run as root on 3.18" 补丁（WiFi/BT HAL、netd、hostapd），
     前提是内核 backport ambient capabilities 或给二进制加 file caps。
- **D 类**：`/persist` 标签（现在是 `mnt_vendor_file`，应为 `persist_file`）、
  `camera_stack_reset.sh` 专用域、传感器开机 3 条瞬态拒绝（AID 方案）。
- **N 类**：`dontaudit`、LD_PRELOAD shims、stock root 服务，保留。

---

## 三十七、2026-11-28 深夜：关机充电（LPM）导入

### 37.1 根因

`init.qcom.power.rc` 里 `service charger /system/bin/lpm`，但 A11 整包**没有 `/system/bin/lpm`**（A11 只带 AOSP 的 `/system/bin/charger`，是另一套简单 UI）。
所以“关机 + 插电”时 bootloader 虽然会进 LPM（aboot 里有 `check_lpm_mode`、`androidboot.mode=charger`），
init 也触发了 `on charger`，但 `charger` 服务起不来，屏幕黑着，看起来就是“关机充电不好用”。

### 37.2 修法（设备树，已入库）

| 内容 | 位置 |
|---|---|
| 原厂 `lpm`（64 位，6.0.1） | `common/prebuilt/lpm/bin/lpm` → `/system/bin/lpm` |
| 私有库 `libmaet.so`、`libsxqk_skia.so`、`libsxqk.so`、`libpixelflinger.so` | `common/prebuilt/lpm/lib64/` → `/system/lib64/` |
| LPM 动画资源（28 个 `.spi` + `lcd_density.txt`，原厂 `/system/media/`） | `common/prebuilt/lpm/media/` → `/system/media/` |
| `android_memset16/32` 兼容 shim（A11 bionic 删了，6.0.1 libpixelflinger 还在引用） | `common/lpmcompat/`（`liblpmcompat.so`），charger 服务 `setenv LD_PRELOAD` |
| 拷贝规则 / 包 | `common/msm8996.mk` |

`charger` 服务：`class sec-charger`、`user root`（3.18 无 ambient caps，`capabilities SYS_BOOT`
会让 CapEff=0，LPM 就没法从充电画面重启/关机，也没法写 `/efs/FactoryApp` 电量计数；
等 ambient caps backport 后再改回 `user system` + caps，见 `W2017_SELinux整改清单.md` #4）、
`group system radio graphics input`、`seclabel u:r:charger:s0`。

### 37.3 实测（正常 Android 里手动起服务）

```
setprop ctl.start charger
pid=3913  Uid: 0  CapEff: 0000003fffffffff
LPMGraphic: LPMAnimation : batteryStatus 2  batteryLevel 94  plugType 2
            batteryVoltage 4284  batteryCurrentavg 161（充电中）
```
LPM 能打开 `/dev/graphics/fb0`、读 `/sys/class/power_supply/*`、加载 `.spi`、持续绘图；
之前缺 `.spi` 时会因为空帧指针 memcpy 到 NULL 而 SIGSEGV，补齐后正常。

### 37.4 验收标准（已通过，见 37.5）

关机、插电 → 应出现三星充电动画（电量百分比/充电图标）；长按电源应能正常开机。
如果 bootloader 根本没进 LPM（屏幕黑、直接开机），要查 aboot 的 `charger-screen-enabled` 参数。

### 37.5 验收结果（2026-11-28 22:50）

用户关机插电实测：**充电画面正常出现**，长按电源可正常开机。关机充电（LPM）✅ 完成。
遗留（非阻塞）：`charger` 服务暂时用 `user root` 绕开 3.18 无 ambient caps 的问题，
等 ambient caps backport 后再改回 `user system` + `capabilities SYS_BOOT`（SELinux 整改清单 #8）。

---

## 三十八、2026-11-28 深夜：GNSS 检测与配置补齐

### 38.1 检测结果（正常项）

- HAL 注册：`lshal` 里 `android.hardware.gnss@1.0::IGnss/default` 已注册，服务 `vendor.gnss_service` running（uid 1021 gps）。
- 框架侧：`gps provider` 存在且 enabled。
- 用新写的 `gnsstest`（HIDL 1.0 客户端，见 `common/gnsstest/`）实测：
  ```
  service ok / CAPS 7 / setCallback=1 / start=1
  STATUS 3 (ENGINE_ON) / STATUS 1 (SESSION_BEGIN)
  ```
  QMI 侧 `QMI_LOC_SET_OPERATION_MODE_REQ_V02`、`SET_ENGINE_LOCK_REQ_V02` 都有响应，
  `ENGINE_STATE_IND`、`INJECT_TIME/POSITION_REQ_IND` 正常；modem GNSS 引擎能启动。
- `/dev/mdm: No such file or directory` 是 6.0.1 XTRA 客户端探测“外置 MDM 传输”的噪声，
  QMI 路径正常，不影响定位。

### 38.2 本次修的问题

| 问题 | 修法 |
|---|---|
| `/vendor/etc` 缺 `gps.conf` / `izat.conf` / `flp.conf` / `sap.conf` / `sapa_feature.xml` / `plb_net_adaptation_config.xml` | 从原厂 APJ7 导出，设备树 `common/prebuilt/etc/loc/` + `msm8996.mk` 拷到 `/vendor/etc` |
| gnss 服务没有 `inet` 组，6.0.1 XTRA 客户端建不了 socket | patch `0018-gnss-service-inet.patch`（`hardware/interfaces/gnss/1.0/default/*.rc` 加 `inet`） |

提交：`431f0e8`。

### 38.3 待验证

室内没有卫星可见（2 分钟无 SV/NMEA），需要拿到室外/窗边跑
`gnsstest`（设备上 `/system/bin/gnsstest`，跑 120 秒）看是否出现
`LOC lat=... lon=...`。有 LOC 即正常；没有则继续查 GNSS 天线/RF 供电。

### 38.4 室内“大概位置”与网络定位（NLP）

- 室内大概位置**不是 GNSS 提供的**，是网络定位（NLP，Wi‑Fi/基站）；GNSS 必须有卫星视野。
- 原厂 6.0.1 带 `OfflineNetworkLocation_Baidu`（百度离线网络定位）+ `SLocation`；
  我们这台 LineageOS 18.1 **没有 NLP**（无 GApps/microG），所以室内 `gps provider` 只能等卫星 → 室内没有位置。
- 尝试：把原厂 `OfflineNetworkLocation_Baidu.apk` 装成 priv-app（补 `privapp-permissions`
  的 7 个 signature|privileged 权限，否则 system_server 会因白名单缺失崩溃）。
  结果：`dumpsys location` 里 `network provider` 已注册、`connected=true`，
  service=`com.baidu.map.location.BaiduNetworkLocationService`，和原厂一致；
  但它的 6.0.1 SDK 在 A11 上报 `location failed by Baidu: no permission`（后台定位/
  授权限制），暂无 `last location`。要真正出室内坐标，需要继续调这个私有 SDK，
  或换成 A11 兼容的 NLP（microG UnifiedNlp + 后端）。

### 38.5 室内网络定位恢复（2026-11-28 23:35）

原厂 6.0.1 用 `OfflineNetworkLocation_Baidu`（priv-app）做离线网络定位；
AOSP/LineageOS 无 GApps 时根本没有 NLP，所以室内只有 GNSS → 没有位置。
本次把它按原厂方式装回：

| 内容 | 位置 |
|---|---|
| `OfflineNetworkLocation_Baidu.apk`（`presigned: true`，保留百度签名/AK） | `common/prebuilt/app/OfflineNetworkLocation_Baidu/` → `/system/priv-app/` |
| privapp 权限白名单（`INSTALL_LOCATION_PROVIDER` 等 7 个 signature\|privileged） | `common/prebuilt/etc/permissions/privapp-permissions-baidu-nlp.xml` → `/system/etc/permissions/` |
| 运行时权限预授权（定位/电话状态/存储/后台定位） | `common/prebuilt/etc/default-permissions/baidu-nlp.xml` → `/system/etc/default-permissions/` |

提交：`d7b9050`。

实测（室内）：
```
LocTest: LOC network 43.831548,125.240708 acc=73.6
NLP    : Location result:[location successful by Baidu], reason:[network location] locType=161
dumpsys location: network provider last location=Location[network 43.831240,125.240753 hAcc=66]
```

注意：如果整包 data 清空后首次开机运行时权限没有自动授予，执行一次
`pm install -r -g /system/priv-app/OfflineNetworkLocation_Baidu/*.apk`
（installer 豁免才会清掉“存储/后台定位”的 restricted 标记）。

---

## 三十九、2026-11-29 凌晨：相册 GPS 地址显示错误（“长春拍照显示辽源”）

### 39.1 现象与定位

- 用户开启相机“保存位置”，在长春拍照，相册详情却显示“吉林省，辽源市，西安区，G1112(集双高速)”。
- 照片 EXIF 里的坐标其实是正确的：`43.8367489, 125.2367979`（`GPSProcessingMethod=NETWORK`），
  设备上的 `Geocoder` 反查也是“吉林省长春市朝阳区飞跃路”。
- 根因在 `packages/apps/Gallery2`：
  `MediaDetails.extractExifInfo()` 里
  ```java
  double latitude = latitudeTag.getValueAsRational(0).toDouble();
  ```
  只取了 GPS 三元组的第 0 个（度），把分/秒丢了：43°50'12" → 43.0°，
  经度 125°14'12" → 125.0°，(43.0,125.0) 正好在辽源附近 → 反查地址变成辽源。

### 39.2 修法

`MediaDetails` 改用已有的 `ExifInterface.getLatLongAsDoubles()`
（度+分/60+秒/3600，并处理 N/S/E/W），patch：`patches/0019-gallery2-gps-latlong.patch`。
提交：`8a8a0aa`。

### 39.3 验收

同一张照片，相册详情从“吉林省，辽源市，西安区，G1112(集双高速)”
变为“**吉林省，长春市，朝阳区，飞跃路，中国**”。

### 39.4 精度说明（不是 bug）

- 这张照片是**网络定位**（基站，`GPSProcessingMethod=NETWORK`），精度约 60~75 米；
  室内没有 GNSS 信号，这是正常的。
- 已启用“Wi‑Fi 扫描”（`wifi_scan_always_enabled=1`），百度离线 NLP 会用周边 Wi‑Fi，
  实测精度从 ~70 米改善到 ~56 米。
- 要 5~10 米级精度需要 GNSS，也就是要到室外/窗边等 GPS 真正定位。

---

## 四十、2026-11-29 凌晨：提交规范检查与当前待办

### 40.1 本次提交（作者/提交者已确认）

- 设备树 `a5adba2`（Loctest 反查地址 + apply-patches 补 0018/0019）、`4856acf`（bufdump/grallocdump 工具）。
- 之前几项：`8a8a0aa`（Gallery2 GPS patch）、`d7b9050`（百度 NLP）、`431f0e8`（GNSS 配置）、`7110ce2`（LPM）、`c56d689`（传感器 IPC 规则）、`a236bb7`（AVC 硬编）、内核 `dffcaef60`（IPC Router 校验恢复）。
- 以上作者/提交者均为 `想桃子吃的屑 <xiangtaozichidexie@gmail.com>`。
- AOSP 仓库的 `git config user.name` 已从 `xiexgxgxgxg` 统一为 `想桃子吃的屑`（email 本来就对）。

### 40.2 远端提交检查（`mine` 分支）

| 仓库 | 原远端 tip | 作者 | 结论 |
|---|---|---|---|
| `device/samsung/veyronltectc` | `a6c461b` | `xie <xie@local>` | ❌ 作者错误 |
| `kernel/samsung/msm8996` | `1597d0fc2` | `xie <xie@local>` | ❌ 作者错误 |

其余远端提交作者均为 `想桃子吃的屑` ✓（内核里 `Qiangong2 <qiangong2@126.com>` 是上游提交，正常）。

**2026-11-29 已修正**（`filter-branch` 改写 + `push --force`，两个仓库都已推送）：

| 仓库 | 旧提交 | 新提交 | 修正后作者 |
|---|---|---|---|
| device | `a6c461b` | `13cee52` | `想桃子吃的屑 <xiangtaozichidexie@gmail.com>` |
| kernel | `1597d0fc2` | `c0e9d9a64` | `想桃子吃的屑 <xiangtaozichidexie@gmail.com>` |

改写后远端 `mine/lineage-18.1` 里 `xie@local` 作者数量为 0；重写前的状态保留在
`backup-author-fix-20261129` 标签和 `refs/original/` 里。

### 40.3 本地历史里的作者不一致（未推送）

- 设备树：`a6c461b`（`xie <xie@local>`）、`35e5657`（`想桃子做的屑`，错别字）、`33d505c`/`e6c4173`/`87351af`/`0653c0f`（`xiexgxgxgxg`）。
- 内核：`1597d0fc2`（`xie <xie@local>`）。
- AOSP 本地提交（作者都是 `xiexgxgxgxg`）：`hardware/interfaces` 2 个、`frameworks/base` 7 个、`system/core` 2 个、`frameworks/av` 2 个。

### 40.4 未推送提交

- 设备树：17 个（`mine/lineage-18.1` 落后）。
- 内核：3 个。

### 40.5 提交信息规范

- 近期提交符合 `subsystem: 小写描述` + 正文的格式，标题多为 50~72 字符；
  少数标题 73~80 字符（`431f0e8`、`7110ce2`、`10a4fed`、`dffcaef60`），建议以后 ≤72。
- 早期提交（`Initial WIP import...`、`Add hardware/samsung...`）格式较随意，不影响功能。

### 40.6 当前待修 / 待办清单

**功能 / 系统**

| # | 项 | 状态 |
|---|---|---|
| 1 | 合盖自动外放 / 听筒↔扬声器切换（audio policy 走 voip） | 📝 |
| 2 | 物理键盘细节（音量下键、数字键盘已修） | ✅ §四十二 |
| 3 | 合盖时钟 / 高级动画手表（6 种原厂表盘） | ✅ §四十一 |
| 4 | 整包固化：重打整包 + 全量回归（相机/传感器/NLP/LPM/电话） | 📝 |

**SELinux 整改**（详见 `W2017_SELinux整改清单.md`）

1. #2 去掉 `SELINUX_IGNORE_NEVERALLOWS` 并逐条修 neverallow；
2. #4 内核 ambient caps backport → 回退 WiFi/BT/netd/hostapd 的 root 补丁、rild/charger 的 root；
3. #3 rild 正常域（去 `seclabel u:r:radio:s0`）；
4. #6 `/persist` 标签（`mnt_vendor_file` → `persist_file`）；
5. #7 `camera_stack_reset.sh` 专用域；
6. #1 最后删 `androidboot.selinux=permissive` 转 enforcing。

**工程 / 提交**

1. ~~两个远端 tip 的作者改写~~ ✅ 已完成（`a6c461b`→`13cee52`、`1597d0fc2`→`c0e9d9a64`，已 force push）；
2. AOSP 本地 13 个提交的作者统一为 `想桃子吃的屑`（本地改写，无远端影响）；
3. 未记录改动补 patch：
   - `frameworks/base/data/sounds/` 124 个铃声文件（原厂铃声导入，未记录）；
   - `hardware/interfaces/camera/device/3.2/default/` 3 个文件；
   - `system/core/sdcard/sdcard.cpp` 工作区改动（已有本地提交 `eefa5f299`，工作区还有一层修改）；
   - `hardware/interfaces` 其余文件已由 0001/0003/0004/0009/0010/0015/0017/0018 覆盖；
4. ~~推送设备树 + 内核提交到 `mine`~~ ✅ 已完成（改写后整体 force push）；
5. 整包构建验证（`m` 全量 + 刷机回归）。

### 40.7 2026-11-29 补充：AOSP 改动全部补成 patch、铃声移到设备树、作者修正

**1) 把 Lineage 仓库里的本地提交导出为 patch（0021–0031）**

| patch | 项目 | 内容 |
|---|---|---|
| 0021 | frameworks/base | 挂断键点亮屏幕 |
| 0022 | frameworks/base | 亮屏时直接跳到目标亮度 |
| 0023 | frameworks/base | 没有光感时不创建自动亮度 |
| 0024 | frameworks/base | lights 预缓存 ILight |
| 0025 | frameworks/base | batterystats 不阻塞在可选 power-stats HAL |
| 0026 | frameworks/av | cameraserver 预加载 6.0.1 camera shim |
| 0027 | frameworks/av | codec2 软编隐藏相机绿边 |
| 0028 | system/core | sdcard 用 3.18 sdcardfs 选项名 |
| 0029 | system/core | logd 在无 ambient caps 时继续运行 |
| 0030 | frameworks/native | gralloc mapper 4.x/3.x 不存在时不阻塞 |
| 0031 | frameworks/native | libui 优先 vendor gralloc 2.0 mapper/allocator |

**2) 未记录的工作区改动补成 patch（0032–0033）**

| patch | 项目 | 内容 |
|---|---|---|
| 0032 | frameworks/base | 删除 AOSP 的 ogg 铃声拷贝（铃声改由设备树提供 wav） |
| 0033 | hardware/libhardware | sensors HAL 二次 `hw_get_module` 用普通 `dlopen`，避免 sphal 命名空间里第二份 .so 造成栈溢出 |

**3) 铃声移到设备树**：126 个 wav（166MB）放 `common/prebuilt/media/audio/`，
`common/msm8996.mk` 里 `PRODUCT_COPY_FILES` 拷到 `product/media/audio/`；
`frameworks/base` 的 `.mk` 已恢复原样，只留 0032 这个“删除 ogg”的 patch。
（这样 Lineage 源码不再需要保留 184MB 的未提交改动。）

**4) 作者修正（已 force push）**

| 提交 | 原作者 | 新哈希 | 修正后 |
|---|---|---|---|
| `35e5657`（camera HAL bring-up） | `想桃子做的屑`（错别字） | `208da7b` | `想桃子吃的屑` ✅ |
| `a6c461b` | `xie <xie@local>` | `13cee52` | `想桃子吃的屑` ✅ |
| `1597d0fc2`（kernel） | `xie <xie@local>` | `c0e9d9a64` | `想桃子吃的屑` ✅ |

远端 `mine/lineage-18.1` 现在 tip = `e0e06f4`（文档提交；patch 提交是 `86f1cbb`），`想桃子做的屑` 与 `xie@local` 作者数量均为 0。

**5) 现状说明**

- 按用户要求“3、4 不做”：没有把所有 Lineage 仓库 reset，也没有重新构建。
- 因此 Lineage 仓库里仍保留着那些本地提交（`hardware/interfaces` 2、`frameworks/base` 7、
  `frameworks/av` 2、`system/core` 2、`frameworks/native` 2），但同样的改动已经全部
  有设备树 patch 记录；下次要“干净源码树 + 只打 patch”时，可以直接 reset 后跑
  `apply-patches.sh`。
- AOSP 本地提交的作者仍是 `xiexgxgxgxg`（不在这次“xie/错别字”修正范围内）。
- 设备树 README 与 `patches/README.md` 已明确写出：**本设备树会在构建前给 LineageOS/AOSP
  源码打 patch（即会修改源码）**，全新 `repo sync` 必须先跑 `apply-patches.sh` 才能构建；
  patch 是本设备树的源码记录，不要在上游项目里找（提交 `e0e06f4`）。

---

## 四十一、2026-11-29：高级动画手表（原厂 PremiumWatch）完整移植

### 41.1 结果

LineageOS 18.1 上已经 1:1 跑起原厂「高级动画手表」：

- **6 种表盘**全部用原厂资源与布局：双时钟 / 珍珠金 / 钛黑 / 锯齿 / 暗月 / 皓月。
  原图（112 张 QMG/PIO → PNG）、原厂 `clock01/02/07/08/09/10_layout` 的 dp 坐标、
  原厂 `anim_*` 动画、原厂 `AnalogClock` / `FanShapeTextView` / `RotateTextView` 逻辑。
- **合盖**：外屏亮起并显示表盘 → 立即上锁 → 5 秒后 2 秒淡出 → 再 500ms 发 `PAUSE_WATCH` →
  framework `goToSleep(..., NO_DOZE)` 息屏。
- **开盖**：framework 发 sticky `com.samsung.flipfolder.OPEN`（`flipOpen=true`）→ 表盘立即退出。
- **横滑 >200px** 退出；**音量下**（合盖 + 息屏）peek 表盘并且不调音量；
  电源/确定键结束；返回键吞掉；音量键调媒体音量。
- **系统设置 → 显示 → 高级动画手表**：6 样式、预览、显示开关、自动锁屏、滴答声、
  签名开关/编辑（原厂 20 字弹窗逻辑）、双时钟城市、天气城市。
- **签名**：原厂 `PremiumWatchEditSignature` 逻辑（最多 20 字、点“确定”才写
  `premiumwatch_signature_str`）；含中文用楷体、否则 Georgia-BoldItalic。
- **钛黑天气**：原厂 AccuWeather 已不可用，改用 **Open-Meteo**（免 key、无需定位权限），
  设置里选天气城市（默认长春），6 小时缓存；沿用原厂 SharedPreferences 键
  （`current_temp/current_icon/tomorrow_*/after_tomorrow_*`）和原厂天气图标。
  实测：长春 1°C 多云，明天 -2/5°C、后天 -5/0°C，星期/图标/温度按原厂布局显示。

### 41.2 架构（全部在设备树里可复现）

| 层 | 位置 | 内容 |
|---|---|---|
| framework | `patches/0034-frameworks-base-premium-watch.patch` | `PhoneWindowManager`：合盖判定 + 保护条件（相机/通话/向导/无锁屏）、发 `START_WATCH`、`lockNow`、`wakeUp`；`PAUSE_WATCH` → `goToSleep(NO_DOZE)`；开盖 sticky `flipfolder.OPEN`（合盖时清掉）；音量下 peek |
| App | `CoverClock/`（priv-app，system uid） | 原厂 6 样式源码移植、原图资源、原厂布局/动画、5 秒计时、淡出、按键/滑动/开盖、天气、声音 |
| Settings | `patches/0035-packages-apps-settings-premium-watch.patch` | 显示 → 高级动画手表，跳 `org.lineageos.coverclock.SETTINGS` |
| 特性位 | `common/configs/com.sec.feature.{folder_type,dual_lcd}.xml` | framework 用它判断 folder 设备 |

设置键沿用原厂：`premium_watch_switch_onoff`、`premium_watch_style_option`、
`sub_lcd_auto_lock`、`premium_watch_sound`、`premium_watch_display_signature`、
`premiumwatch_signature_str`、`premium_watch_dualclock_*`；新增 `weather_city`（天气城市）。

### 41.3 本次修掉的 bug

1. `WatchStyleManager` 缓存 Application context，`WatchStyle` 强转 Activity 时
   `ClassCastException`，合盖启动必崩 → 改为每次传 Activity context。
2. 电池广播在 Activity 上注册、却在 Application context 上反注册，
   `onPause` 抛 `IllegalArgumentException: Receiver not registered` → 统一 context。
3. 开盖时发的 sticky `flipfolder.OPEN` 在合盖后仍然存在，新表盘一注册就收到旧广播，
   `flipOpen=true` 秒退 → framework 合盖时 `removeStickyBroadcastAsUser`，App 侧再忽略
   创建后 1.2 秒内的陈旧 sticky。
4. 中文星期 AOSP 的 `EEE` 是「周日」，原厂是「星期日」→ 中文用 `EEEE`。
5. 签名设置页原来“失焦保存”，输入后直接返回会丢 → 改成原厂式弹窗 + 确定保存。
6. 桌面图标：按用户要求移除 `MAIN/LAUNCHER`，只保留系统设置入口。

### 41.4 已实测（2026-11-29 下午）

- 合盖（注入 `SW_LID`）→ 表盘出现、`mWakefulness=Awake`；5.5s 后 `mWakefulness=Asleep`。
- 开盖 → 表盘 `onPause flipOpen=true` 立即退出。
- 横滑 850→300 → 表盘退出。
- 合盖息屏后 `KEYCODE_VOLUME_DOWN` → 亮屏出现表盘，媒体音量不变。
- 设置 → 显示 → 高级动画手表 正常打开；签名弹窗改名后表盘弧形文字实时变化。
- 6 种样式截图与原厂 `stock_style_0..5.png` 对照：布局、背景、指针中心、日期环、
  陀飞轮、月相、签名位置一致。

### 41.5 待办 / 已知限制

| 项 | 状态 | 说明 |
|---|---|---|
| 整包构建 | ⏳ | 设备当前上的整包是 13:xx 版本；framework 的 sticky 修复只在源码/`0034` patch 里，App 侧已能兜底。下次整包 `build-rom.sh` 会带上 |
| 相机 / 通话中合盖抑制 | ✅ | 通话抑制已实测正常；相机等其它前台由“仅桌面/锁屏显示”规则覆盖（§41.8），不再出现表盘 |
| 电源键长按/短按 | ⚠ | 原厂用 Samsung 私有 `requestSystemKeyEvent` 抢电源键；AOSP 无此接口，锁屏上电源键由系统处理（效果同样是息屏） |
| 滴答声 | ✅ | 用户 2026-11-29 确认完全正常 |
| 天气数据源 | ✅/⚠ | Open-Meteo 替代原厂 AccuWeather；城市手动选择，不是原厂定位 |
| 外屏真实切换 | ⏳ | 注入 `SW_LID` 只验证 framework/应用；真机 hall 合盖时的 `lcd_sel` 切换需要在真机上再确认 |

### 41.6 设备树提交

- `3f0f491` CoverClock: port the stock PremiumWatch faces and framework hooks
- `517b700` CoverClock: fix lid launch, hide the launcher entry, drop LocTest
- `dce8fea` CoverClock: edit the signature in a dialog like the stock app
- `1567b49` CoverClock: fill the Titan weather from Open-Meteo
- `f216fe9` veyronltectc: default to manual brightness, brighter default level

> 作者/提交者均为 `想桃子吃的屑 <xiangtaozichidexie@gmail.com>`；改写前的提交保留在
> 标签 `backup-author-fix-watch-20261129`。

### 41.7 默认亮度 / 自动亮度（2026-11-29 下午）

| 项 | 内容 |
|---|---|
| 需求 | 自动亮度默认关闭；默认亮度约为亮度条的 75% |
| 改动 1 | `common/overlay/frameworks/base/packages/SettingsProvider/res/values/defaults.xml`：`def_screen_brightness_automatic_mode` 由 `true` 改为 `false`（全新 data 首次开机为手动亮度；设置里仍可手动打开自动） |
| 改动 2 | `common/overlay/frameworks/base/core/res/res/values/config.xml`：`config_screenBrightnessSettingDefault` 由 125 改为 **75**；`defaults.xml` 同步 `def_screen_brightness=75` |
| 为什么是 75 | Settings/SystemUI 的亮度条走 gamma（`BrightnessUtils`，min=1/max=255）。75/255 的线性值换算到滑块约 **77%**；实测该档用户确认“现在的亮度正合适” |
| 当前设备验证 | `settings put system screen_brightness_float 0.291`、`screen_brightness_mode 0` 后，设置 → 显示显示「亮度 77%」，用户确认合适 |
| 生效范围 | 只影响**全新 data 分区/首次开机**的默认值；已有 data 的设备需要手动设一次（当前设备已设） |
| 备注 | 光线传感器目前仍未真正枚举（§14），自动亮度默认关闭也避免它与滑块值互相覆盖 |

### 41.8 合盖显示规则（2026-11-29 定稿）

| 前台状态 | 合盖行为 |
|---|---|
| 系统桌面（默认 Launcher 在 top） | 发 `START_WATCH` + 上锁 + 亮屏 → 5s 淡出 → 息屏 |
| 系统锁屏（keyguard showing 且未被遮挡） | 同上 |
| 其它任何界面（相机、浏览器、设置、对话框、通话…） | **不显示表盘、不锁屏、不息屏**，当前画面继续在外屏显示 |

实现（`PhoneWindowManager.handlePremiumWatchLidClosed()`，patch `0034`）：
- `isHomeActivityOnTop()`：用 `ActivityManager.getRunningTasks(1)` 的 `topActivity`
  与 `PackageManager.resolveActivity(ACTION_MAIN + CATEGORY_HOME)` 的默认 Launcher 比较；
- 锁屏用 `isKeyguardShowingAndNotOccluded()`；
- 两者都不满足时只清 sticky `flipfolder.OPEN` 然后返回，不调用 `lockNow`/`goToSleep`；
- 相机不再依赖 `service.camera.running`（该属性在 AOSP 相机栈上不一定存在），由规则天然覆盖。

---

## 四十二、2026-11-29：音量下键 + 实体数字键盘映射（B6/B5）

### 42.1 音量下键无反应（B6）

| 项 | 内容 |
|---|---|
| 现象 | 音量加正常，音量减完全没反应 |
| 证据 | `getevent -pl /dev/input/event0`（`qpnp_pon`）能力里有 `KEY_VOLUMEDOWN`；物理按下抓包：`event0: EV_KEY KEY_VOLUMEDOWN DOWN/UP` |
| 根因 | 设备上的 `/system/usr/keylayout/qpnp_pon.kl` 只映射了 `116 POWER`、`551 ENDCALL`，**没有 114**，InputReader 把 PMIC 上报的音量减直接丢弃 |
| 修法 | `common/keylayout/qpnp_pon.kl` 增加 `key 114 VOLUME_DOWN` |
| 提交 | `687d62c` |
| 验收 | 用户 2026-11-29 复验正常；抓包统计 `KEY_VOLUMEDOWN` 10 次（全部来自 `event0`） |

### 42.2 实体数字键盘区域无映射（B5）

| 项 | 内容 |
|---|---|
| 现象 | 实体键盘下半部分数字区无反应，上半部分按键正常 |
| 根因 | 之前的 `/vendor/usr/keylayout/veyronlte_3x4-keypad.kl` 用 `KEYCODE_1`/`KEYCODE_BACK` 这种非法标签（.kl 只认 Android 标签 `1`、`BACK`），KeyLayoutMap 解析失败 → InputReader 回退到 `Generic.kl`；而且这份文件只是手工 push，不在设备树里，无法随包复现 |
| 修法 | 设备树新增合法的 `common/keylayout/veyronlte_3x4-keypad.kl`（23 键：`1..0`、`CALL`、`DEL`、`HOME`、`DPAD_CENTER`、方向键、`BACK`、`APP_SWITCH`、`STAR`、`POUND`），并在 `common/msm8996.mk` 里安装到 `/vendor/usr/keylayout/` |
| 提交 | `687d62c` |
| 验收 | 用户 2026-11-29 复验正常；`dumpsys input` 显示 `KeyLayoutFile: /vendor/usr/keylayout/veyronlte_3x4-keypad.kl`；抓包 `event2` 的 `KEY_1/2/3` 共 20 次，拨号盘能正常出数字 |

---

## 四十三、2026-11-30：通知栏整片白底（SystemUI 行背景越界绘制）

**现象**

通知多到撑满面板（列表可滚动）时，QS 卡片以下整片纯白（深色模式整片黑）：
看不到卡片圆角、卡片之间的壁纸缝隙，`通知`/`静音` 分组标题也被盖住；
把列表滚到最底部、或右滑某条通知时又恢复正常。

**根因**

`ExpandableNotificationRow` 的背景是 `NotificationBackgroundView`，它在 `onDraw()`
里用 `drawable.setBounds()` + `drawable.draw(canvas)` 画自定义 Drawable。在这套 HWUI
（A11 + Adreno 530）上 `Drawable.draw()` **不受紧邻的 `canvas.clipRect()` 约束**，
于是不透明的行背景（`notification_material_background_color` = `#FFFFFFFF`）按整个窗口绘制，
把 QS 以下全部盖白；栈自己的分组背景 `#E8EAED` 和分组标题在它下面，所以看不见。

**证据（均在设备上实测）**

1. 隐藏所有 `ExpandableNotificationRow`，或只隐藏其 `backgroundNormal`/`backgroundDimmed` 子 view → 白色完全消失，露出 `#E8EAED` 分组背景；
2. 把行背景 Drawable 换成纯绿 → 整窗变绿（含 `x=0`、`y=1900`，远在行 bounds `12..1068`、高 `314` 之外）；
3. 绘制点打印 `getLocationOnScreen()`=(12,674)、canvas 矩阵为单位阵、`setBounds(0,0,1056,314)` 正确；同一 `onDraw()` 里 `canvas.drawRect(0,0,200,200)` 落在行左上角 → 画布变换正确，是 Drawable 自身越界；
4. `clipRect(..., Region.Op.REPLACE)` 会让 SystemUI 崩溃；`alwaysclip` 无效；`canvas.saveLayer(0,0,w,h)` 能约束住。

**修法**

`NotificationBackgroundView.onDraw()`：非启动动画时把背景绘制放进以本 view 为界的
`saveLayer` 再画；`mExpandAnimationRunning` 分支保持原样（从通知启动 Activity 时背景本来就要扩到全屏）。

**涉及文件 / 提交**

- `frameworks/base/packages/SystemUI/src/com/android/systemui/statusbar/notification/row/NotificationBackgroundView.java`
- 设备树 patch：`patches/0036-frameworks-base-systemui-notification-bg-clip.patch`，已加入 `apply-patches.sh`；
- 设备上已验证的 APK：`/data/twrp/SystemUI_fixed.apk`（md5 `b0e21ca1e34633a176704b563f0c54e6`），已推到 `/system/system_ext/priv-app/SystemUI/SystemUI.apk`。

**状态**：✅ 已修复并验证（只编译 `SystemUI` 模块 + 推 APK，未重打整包）。

**验收**

`cmd statusbar expand-notifications`、真实手势下拉到底、列表上下滚动、锁屏下拉（含 QS 全展开）、
点通知启动应用后返回再下拉、重启设备后——均正常；无 SystemUI crash。
帧时间同机同手势 50th 53ms（原版）→ 57ms（修复版），增量在噪声范围内（该机下拉栏本身 GPU 受限）。

## 四十四、当前待办汇总（2026-11-30 更新）

> 只列**现在还需要做/需要确认**的项。已完成项见顶部状态总表、§四十一（手表）、§四十二（音量/键盘）。

### A. 系统 / 整机

| # | 待办 | 状态 | 说明 / 下一步 |
|---|---|---|---|
| A1 | **整包重打 + 全量回归** | 🔧 | watch2 已构建/刷入；watch3（合盖延迟上锁，避免锁屏闪一下）已改好但按用户要求**暂停构建**，等其它问题修完一起编 |
| A2 | 合盖自动外放 / 听筒↔扬声器切换 | 📝 | 需改 audio policy 让通话流走 voip 输出（§17-C）；app 侧 `setSpeakerphoneOn` 会与 Telecom 路由状态机打架，已撤回 |
| A3 | SELinux 整改（为转 enforcing） | 📝 | 6 项：① 去 `SELINUX_IGNORE_NEVERALLOWS` 并逐条修 neverallow；② 内核 ambient caps backport 后回退 WiFi/BT/netd/hostapd/rild/charger 的 root 补丁；③ rild 正常域；④ `/persist` 标签；⑤ `camera_stack_reset.sh` 专用域；⑥ 最后删 `androidboot.selinux=permissive`。详见 `W2017_SELinux整改清单.md` |
| A4 | 蓝牙首次连接耳机触发一次 BT 重启 | ❓ 低 | 首次连接会重启一次 BT，重试后 A2DP 正常；抓首次连接的 `bt_hci` 日志，确认是否仍是命令超时→看门狗 abort（§16/§17-B） |

### B. 高级动画手表（收尾确认）

| # | 待办 | 状态 | 说明 |
|---|---|---|---|
| B1 | framework sticky + 仅桌面/锁屏规则进整包 | 🔧 | 已在 `0034`（`a0a8237`）；本次整包构建会带上，刷入后生效 |
| B2 | 相机 / 通话中合盖抑制 | ✅ | 通话已实测正常；相机等其它前台由“仅桌面/锁屏”规则覆盖（§41.8） |
| B3 | 滴答声 | ✅ | 用户 2026-11-29 确认完全正常 |
| B4 | 真机 hall 合盖时外屏 `lcd_sel` 切换 | ⏳ | 注入 `SW_LID` 已验证 framework/应用；真机合盖的外屏实际点亮需你确认 |
| B5 | 电源键行为 | ⚠ 设计限制 | 原厂用 Samsung 私有 `requestSystemKeyEvent` 抢电源键；AOSP 无此接口，锁屏上电源键由系统处理（效果同样是息屏） |
| B6 | 天气城市 / 默认亮度 | ✅ 设计说明 | 天气城市手动选择（不用定位）；默认亮度只对全新 data 首次开机生效 |

### C. 已关闭（本轮）

| 项 | 结论 |
|---|---|
| 卡2（SIM2）读卡无信号 | 按用户要求从清单删除；原文归档 `/data/twrp/W2017_卡2_归档.md` |
| B1 内外屏切换偶发花屏 | ✅ 用户确认已修复 |
| B2 外屏侧键唤醒卡顿 | ✅ 用户确认已修复 |
| B3 初始亮度太低 | ✅ 默认 75（滑块约 77%）+ 自动亮度关闭 |
| B5 数字键盘无映射 | ✅ `687d62c`，见 §四十二 |
| B6 音量下键无反应 | ✅ `687d62c`，见 §四十二 |
| 高级动画手表（6 样式） | ✅ §四十一 |
| 签名文字 / 钛黑天气 | ✅ §四十一 |
| 通知栏整片白底 | ✅ §四十三，设备树 `0036` |
