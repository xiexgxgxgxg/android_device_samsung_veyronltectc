# W2017 Magisk 31.1 / GApps / TWRP 交接（2026-12-03 13:50）

> 接 `W2017_SIM读卡修复完成_20261203.md`。
> 这一轮目标：去掉 KernelSU → 验证 Magisk 31.1 → 找可用的 GApps → 从设备侧修好 TWRP（xattr / adb reboot / SD 卡）。
> **结果：KSU 已移除并验证；Magisk 31.1 工作正常；GApps 仍不可用；我做的"修复版 TWRP"启动会重启，设备现在卡在这一步。**

---

## 0. 一句话现状

| 项 | 状态 |
|---|---|
| KernelSU | ✅ 已从内核移除（revert 两个提交），`uname -r` 无 KSU 后缀，构建/刷入/验证过，已推送 |
| Magisk 31.1 | ✅ 工作：magiskd 常驻、`magisk -v = 31.1:MAGISK:R`、su 可用、Magisk 30+ 门槛的模块能装 |
| GApps | ❌ 不可用。根因是 **TWRP 写 /system 的文件全是 `unlabeled`**（见 §2.3） |
| 修复版 TWRP（加载 SELinux 策略） | ❌ **进 recovery 会重启循环**（用户实测），原因待用 log 定位（见 §3） |
| SD 卡 | ❌ 被内核 `veyron_sdlog` 驱动写坏（往已挂载的卡尾 8MiB 持续写日志）；**代码已修并推送，但还没构建/刷入** |
| 设备 boot 分区 | ⚠️ 用户为进 TWRP 曾格式化过，之后刷过 boot；现在状态不明 |

---

## 1. 设备当前状态（换窗口接手先看这里）

- 进 recovery（刷了我做的修复版 TWRP）= **重启循环**。
- 内部存储 `/sdcard/` 里已放好全套回滚镜像（§4），但设备现在连不上 adb，所以要用 **Odin（AP 槽）** 或者让设备能进 TWRP 后再刷。
- **不要把 download 模式当日常刷写通道**（用户要求）；heimdall 只用来**只读 dump** 拿 log。

---

## 2. 这轮做了什么

### 2.1 去掉 KernelSU

- 内核 `git revert` 掉两个 KSU 提交（`39e72c018`、`3a8aab89e`），新提交 **`6e35cccba`**；校验 `git diff 79e05e46f HEAD` 为空（与 pre-KSU 完全一致）。
- `m bootimage` 构建 → TWRP 里 dd 刷 `BOOT` → `uname -r = 3.18.140-g6e35cccba-dirty`，`/system/bin/su` 消失，KSU 残留 `/data/adb/ksu*` 和 KernelSU app 已清。
- 已推送 `mine/lineage-18.1`。

### 2.2 Magisk 31.1（可用，流程见 §5）

- 用 APK 自带二进制 + `assets/boot_patch.sh` 在 TWRP 里给 boot 打补丁，刷 `BOOT` 后 magiskd 起来。
- app（`/data/twrp/magisk/magisk-v31.1.apk`）安装后首页显示 `31.1 (31100)`，Ramdisk=是。
- **首次打开 app 会弹"需要修复运行环境"→ 必须点"确定"**：它会把 binaries 解到 `/data/adb/magisk` 并重打 boot、自动重启。不点的话 `/data/adb/magisk` 是空的，`magisk --install-module` 会报 "Please install Magisk v20.4+"。
- su 授权：app 首页 → 超级用户 → 右下"+" → 勾 `Shell (com.android.shell)`（这样 `adb shell` 里能用 `/debug_ramdisk/su`）。
- 已验证：我做的"只支持 Magisk 30+/KernelSU"测试模块（`/data/twrp/simwork/w2017_test30.zip`）能装，`customize.sh` 里 `magisk=31.1 (31100)`、`gate passed`，模块出现在 app 模块列表。
- Zygisk：默认关闭。我在 settings 表里写 `zygisk=1` 后 app 显示"启用"，但运行时没有 zygisk 注入（`/debug_ramdisk` 无 zygisk 目录、无 zygiskd 日志）。**要 Zygisk 请在 app 设置里打开并重启后自行验证。**

### 2.3 GApps 为什么坏（关键结论）

| 包 | 机制 | 现象 | 归类 |
|---|---|---|---|
| WeebGApps | **Magisk 模块** | 只写了 `module.prop`，`system/` 为空 → "刷了没内容" | Magisk 环境不完整（`/data/adb/magisk` 空）→ 安装器没解 payload |
| BitGApps / LiteGApps | **system 模式**写 `/system` | 文件 `unlabeled` → GMS 启动即 FATAL（读不到自己的 APK） | **TWRP 不加载 SELinux 策略** |

**根因链**：

1. TWRP 的 `system/core/init/selinux.cpp` 里 `SelinuxInitialize()` 第一行就 `return;`
   （注释写着 "pisces 3.4 kernel cannot load Android 9 SELinux policy"，是从 3.4 移植时留下的）。
2. 于是内核的 SELinux LSM 从未初始化 → 每个挂载点 `sbsec->initialized = 0`
   → 任何 `security.selinux` 写入返回 `EOPNOTSUPP`（**连 /dev、tmpfs 都一样**）。
3. TWRP 写进 `/system` 的每个文件都是 `u:object_r:unlabeled:s0`。
4. GMS 进程域 `gmscore_app` 无权 search/read `unlabeled` → `FATAL EXCEPTION` → "GApps 不可用"。

证据（TWRP dmesg）：

```
init: SELinux initialization skipped (pisces 3.4 kernel)
selinux: Could not set context for /dev/random: Operation not supported on transport endpoint
ueventd: Cannot set 'u:object_r:random_device:s0' SELinux label on '/dev/random' ...
```

反过来验证：在 **Android 里** `mount -o remount,rw /` 后 `restorecon` 能把
`GmsCore.apk` 从 `unlabeled` 改成 `system_file`，改完 GMS 就不再 FATAL（这也证明了是标签问题）。

### 2.4 修复版 TWRP（**失败：启动循环**）

- 改动：删掉 `selinux.cpp` 里那句 `return;`，让 init 正常 `LoadPolicy()`；TWRP 仍 permissive，不拒绝任何操作。
- 提交：`/data/twrp/source-9.0/system/core` **`b13f458`**；patch 导出在
  `/data/twrp/patches/0001-init-load-selinux-policy.patch`。
- 构建（可用命令，第一次因为 lunch 没生效报 "Theme selection failed"，注意用显式 lunch）：

```bash
source /data/twrp/env.sh
cd $TWRP_SOURCE                     # /data/twrp/source-9.0
source build/envsetup.sh
lunch omni_veyronltectc-eng         # 必须看到 TARGET_PRODUCT=omni_veyronltectc
mka recoveryimage -j32
```

- 产物：`out/target/product/veyronltectc/recovery.img` = 20,041,744 字节
  md5 `cd8e1b58f35bf336f60f23e57af9c937`
  已验证：ramdisk 里 `SELinux initialization skipped` **消失**、`Loading SELinux policy` 在、
  `/sepolicy` 387,957 字节在。
- **刷进去后：进 recovery 重启循环。** 可能原因（待 §3 的 log 确认）：
  1. `LoadPolicy()` 在 recovery 里找不到它要的策略（`IsSplitPolicyDevice()` /
     precompiled 路径），走 `LOG(FATAL)` → init panic → 重启；
  2. 加载这份 387,957 字节策略时内核卡死/panic
     （我在**运行的 TWRP** 里 `cat /sepolicy > /sys/fs/selinux/load` 就整机卡死过一次，用户强制重启）；
  3. 修复版用的是 `prebuilt/Image.gz` = **stock 3.18.20 内核**，与之前能跑的
     3.18.140 TWRP 内核（`#33`）不是同一个，行为可能不同。

---

## 3. 拿 log 的办法（现在的首要任务）

1. **SD 卡的 sdlog（用户提示，最靠谱）**：卡尾 8MiB 是记录环，magic `2DLG`（旧记录 `SDLG`）。
   - 格式在 `drivers/misc/veyron_sdlog.c` 顶部注释：sector 0..16381 记录环，
     sector 16382/16383 两个 superblock 副本；每条记录 = 48 字节 `sdlog_rec_hdr`
     （magic `2DLG`）+ 偏移 512 起的日志文本。
   - 读法（把卡插到 Linux 主机读卡器）：
     `dd if=/dev/sdX of=/tmp/sdlog.bin bs=512 skip=$((总扇区-16384)) count=16384`
   - **解码脚本没找到现成的**（`grep -rln "2DLG"` 那次被中断了，需要重新找；上次留下的
     样本在 `/data/w2017/hotspot_freeze/sdlog*.bin` + `sdlog*-full.log`，可以照着重写一个解码器）。
2. **persdata（3.18.20 内核的 `veyron_lastlog` 写）**：标记 @ `skip=2172 count=4`，
   日志 @ `skip=2176 count=136`（bs=4096）。
   download 模式下可**只读** dump：`heimdall dump --PERSDATA /tmp/persdata.img`（不写，安全）。
3. TWRP 能进的话：`/tmp/recovery.log`、`/cache/twrplog`、`dmesg`。

---

## 4. 现成镜像（设备 `/sdcard/` + 主机 `/data/twrp/dist/`）

设备内部存储 `/sdcard/`（已推好）：

| 文件 | 大小 | md5 | 用途 |
|---|---|---|---|
| `twrp-fixed-selinux.img` | 20,041,744 | `cd8e1b58f35bf336f60f23e57af9c937` | 修复版 TWRP（会重启，**仅用于取 log**） |
| `twrp-stock-backup.img` | 79,691,776 | `7e506cc7cc501cada8a790374e556520` | **回滚**：原来能用的 TWRP |
| `boot-plain-nomagisk.img` | 12,931,088 | `3d7b88b94e7671729caedfe4fa1a1241` | 普通 boot（无 Magisk / 无 KSU） |
| `boot-magisk-enforcing.img` | 79,691,776 | `b05025cb1ae150350fb287588ef9bcfa` | Magisk boot（enforcing） |
| `boot-magisk-permissive.img` | 79,691,776 | `45306441efcf10e050967ebba6a2db36` | Magisk boot + SELinux permissive（救援/重标标签） |

主机 Odin 用（AP 槽，`tar.md5`）：`/data/twrp/dist/`

- `w2017-recovery-stock.tar.md5`（79 MB，回滚 TWRP）
- `w2017-recovery-fixed.tar.md5`（20 MB，修复版）
- `w2017-boot-recovery-normal.tar.md5`（159 MB，boot + recovery）
- `w2017-boot-permissive.tar.md5`（79 MB，permissive 救援 boot）

TWRP 里刷镜像：**安装 → 刷入镜像 → 选 /sdcard/xxx.img → 目标选 Recovery/Boot**。

---

## 5. Magisk 31.1 给 boot 打补丁的可复现流程

```bash
# 主机
unzip -o magisk-v31.1.apk 'assets/*' 'lib/arm64-v8a/*' -d /tmp/m
cd /tmp/m
cp lib/arm64-v8a/libmagiskboot.so  magiskboot
cp lib/arm64-v8a/libmagiskinit.so  magiskinit
cp lib/arm64-v8a/libmagisk.so      magisk
cp lib/arm64-v8a/libinit-ld.so     init-ld
cp assets/boot_patch.sh assets/util_functions.sh .
# 推到 TWRP
adb shell 'mkdir -p /data/local/tmp/magisk'
for f in magiskboot magiskinit magisk init-ld boot_patch.sh util_functions.sh <boot.img>; do adb push $f /data/local/tmp/magisk/; done
adb shell 'cd /data/local/tmp/magisk && chmod -R 755 . && sh boot_patch.sh boot.img'
# 刷入
adb shell 'dd if=/data/local/tmp/magisk/new-boot.img of=/dev/block/bootdevice/by-name/boot; sync'
adb shell 'twrp reboot system'
# 首次开机：Magisk app → 弹"需要修复运行环境" → 确定
```

注意：`boot_patch.sh` 打印的 `Failed to patch` ×3 是 Samsung/knox 的 hexpatch 尝试，正常。

---

## 6. 我踩过的坑（别人接手别再踩）

1. **`restorecon -R /system`（在 Android 里）会连 `/system/vendor/**` 一起按 plat 上下文重标成
   `system_file`** → vendor 服务全挂 → **bootloop**。修 vendor 必须走 `/vendor` 路径：
   `restorecon -R /vendor`（`/vendor` 是 `/system/vendor` 的符号链接，但上下文匹配按你给的路径走）。
2. TWRP 里 `ls -Z` **永远**显示 `unlabeled`（内核/挂载读不到 xattr），别用它判断标签对不对。
3. TWRP 的 `ls|grep`、`find` 管道组合会 **segfault**；用 `stat -c "%n %s"`、`test -f` 代替。
4. 在**运行的 TWRP** 里 `cat /sepolicy > /sys/fs/selinux/load` → **整机卡死**（必须强制重启），
   所以策略加载只能在 init 阶段做，并且要准备好回滚。
5. download 模式只用来**读**（heimdall dump）；刷写按用户要求走 Windows/Odin。
6. TWRP 构建：`lunch` 没生效时 `TW_THEME` 为空，会报 `Theme selection failed; exiting`，
   不是代码问题，是环境没选对产品。

---

## 7. 仓库 / 提交 / 推送状态

| 仓库 | 提交 | 内容 | 远端 |
|---|---|---|---|
| `kernel/samsung/msm8996` | `6e35cccba` | revert KernelSU（无 KSU 内核） | ✅ 已推 `mine/lineage-18.1` |
| `kernel/samsung/msm8996` | `1c234e4c3` | **sdlog 默认关 + 块设备出现即停写**（未构建/刷入） | ✅ 已推 |
| `vendor/samsung/veyronltectc` | `b0fdfc4` | SIM 修复：原厂 libsec-ril + shim NEEDED + protobuf 改名 | ✅ 已推 |
| `device/samsung/veyronltectc` | `aa443d8` / `6291da3` / `7e063cd` | 交接文档、patch 0001-0051、LPM 充电、RIL 说明 | ✅ 已推 |
| `hardware/ril` | `50f4690` | rild 先加载 shim（已转 patch 0043） | 上游仓库不可推 → patch |
| W2017 TWRP 树 `system/core` | `b13f458` | init 加载 SELinux 策略（**导致重启，未通过**） | 本地；patch 在 `/data/twrp/patches/0001-init-load-selinux-policy.patch` |

**sdlog 修复的内核还没构建**（用户要求停构建）；构建命令：
`cd /data/lineage-18.1 && source build-veyron.sh user && m -j36 bootimage`。

---

## 8. 下一步建议（按优先级）

1. **先回滚到能进 TWRP**：用 `twrp-stock-backup.img` 刷 Recovery（或 Odin `w2017-recovery-stock.tar.md5`）；
   boot 分区若空/坏，再刷 `boot-plain-nomagisk.img` 或 `boot-magisk-enforcing.img`。
2. **读 SD 卡 sdlog / persdata**（§3）→ 判定修复版 TWRP 是"策略加载失败 panic"还是"加载即卡死"。
3. 若是**找不到策略**：修正 `LoadPolicy()` 的策略路径/`IsSplitPolicyDevice`，或改用
   **最小策略**（用 AOSP 的 `checkpolicy` 编一份只含 `fs_use_xattr ext4`/`tmpfs` 的几十行策略）。
4. 若是**加载即卡死**：放弃"TWRP 加载策略"路线，改 **ROM 侧 relabel 钩子**
   （TWRP 刷完 GApps 只写 `/data/.relabel_pending`，ROM 的 init 下次开机 `restorecon` 后重启）。
5. sdlog 内核构建 + 刷入；之后 SD 卡数据用 Windows `chkdsk /f` 或 Linux `fsck.vfat` 修一次
   （**驱动没停之前别格式化，会再坏**）。
6. GApps：TWRP 标签问题解决后，用 system 模式包
   （`/data/twrp/simwork/LiteGapps-arm64-11.0.zip`，sha256 已核对 = 官方
   `3b6266bb9cc8972555ed16d3396e96e6ced5f7e0cf13c86cb982ab83712c1299`）刷入；
   刷之前先把 `/system/vendor` 的标签用 `restorecon -R /vendor` 修正。

---

## 9. 索引

| 内容 | 路径 |
|---|---|
| 修复版 TWRP 源码改动 | `/data/twrp/source-9.0/system/core/init/selinux.cpp`（提交 `b13f458`） |
| 该改动的 patch | `/data/twrp/patches/0001-init-load-selinux-policy.patch` |
| TWRP 设备树 | `/data/twrp/source-9.0/device/samsung/veyronltectc/`（`recovery/twrp.fstab`、`recovery/root/sbin/*`） |
| TWRP 构建日志 | `/data/twrp/simwork/build_twrp_fix2.log`（成功）、`build_twrp_fix.log`（Theme 失败那次） |
| sdlog 驱动 | `/data/w2017/kernel/drivers/misc/veyron_sdlog.c` |
| sdlog 旧样本 | `/data/w2017/hotspot_freeze/sdlog*.bin`、`sdlog*-full.log` |
| Magisk 31.1 APK | `/data/twrp/magisk/magisk-v31.1.apk` |
| Magisk 测试模块 | `/data/twrp/simwork/w2017_test30.zip` |
| LiteGApps 11 arm64 | `/data/twrp/simwork/LiteGapps-arm64-11.0.zip` |
| 干净整包（无 KSU） | `/data/w2017/dist/lineage-18.1-20261203-user-simfix-noksu.zip` |
| 上一份交接 | `~/桌面/W2017_SIM读卡修复完成_20261203.md` |
