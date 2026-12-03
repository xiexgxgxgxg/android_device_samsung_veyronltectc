# W2017 SIM 读卡修复完成（2026-12-03 02:50）

> 接 `W2017_SIM插卡交接_20261202.md`。
> **本轮 SIM 已修好并在真机验证**：`gsm.sim.state=LOADED,ABSENT`、
> `gsm.sim.operator.alpha=中国电信`、`gsm.operator.numeric=46011`、
> 语音+数据 LTE 均 IN_SERVICE、手机会读到本机号码 `+8619060148563`、
> IMEI1/IMEI2 都显示。相机 2 个设备、wlan0 存在、Enforcing 未回退。

---

## 一、最终成品

| 项 | 值 |
|---|---|
| 整包 | `/data/w2017/dist/lineage-18.1-20261203-user-simfix.zip` |
| md5 | `862515be89dec8847d8ef68316ac78b9` |
| 大小 | 965578349 字节 |
| 变体 | `user`，`ro.debuggable=0`，Enforcing，`18.1-20261202-UNOFFICIAL-veyronltectc` |
| 已验证 | SIM / 数据 / IMEI1+2 / 相机 2 设备 / wlan0 / 开机充电链接 |
| 上一版（SIM 空） | `/data/w2017/dist/lineage-18.1-20261202-user-camera-wifi-v2.zip` |
| 基线（SIM 正常，userdebug） | `/data/w2017/dist/lineage-18.1-20261201-cam-ksu.zip` |
| 证据 | `/data/w2017/sim_evidence/`（3 张截图 + RILSHIM 日志） |

---

## 二、根因（两个叠加的问题，都不是 SELinux 权限）

### 2.1 真正的机制：这个 vendor 进程里 `LD_PRELOAD` 根本不生效

`init` 给服务设的 `setenv LD_PRELOAD` 在 **enforcing** 下会失效：

1. init 对带 `seclabel` 的服务 `setexeccon()`（`system/core/init/service.cpp:245`）；
2. 内核 SELinux 在域切换时置 `AT_SECURE`，除非 `init → 目标域` 有
   `process noatsecure`（`kernel/samsung/msm8996/security/selinux/hooks.c:2321`）；
3. 平台策略 `neverallow init *:process noatsecure`（`system/sepolicy/public/init.te:617`），
   编译出来的策略里对 `radio`/`charger`/`cameraserver` 都没有 allow；
4. bionic 只在 `!AT_SECURE` 时读 `LD_PRELOAD`（`bionic/linker/linker_main.cpp:335`）。

所以 **userdebug + permissive 时代能用的 preload，切 enforcing 后全部静默失效**。
相机 HAL 早就踩过同一个坑（`tools/patch_camera_hal_shims.sh` 的注释），
rild 一直没改，于是 `libril_compat_shim.so` 从来没进过 rild 进程。

### 2.2 为什么表现在 SIM 上

shim（`device/samsung/veyronltectc/rildshim/ril_compat_shim.cpp`）除了补
`strdup8to16/16to8`、`Message::SpaceUsed` 之外，最关键的是**拦截
`RIL_onRequestComplete()`，把 Samsung 536 字节的 `RIL_CardStatus_v6`
重打包成 AOSP 的 408 字节**。shim 没加载 → libril 判定
`RadioError::INVALID_RESPONSE` → 框架认为卡不存在 → `gsm.sim.state` 空，
但 `ril.ICC_TYPE=4` 说明 modem 其实读到了卡（这就是最迷惑的地方）。

### 2.3 12-02 那轮为什么越修越坏

`cccf903`（12-02 04:30）把 `/vendor/lib64/libsec-ril.so` 从原厂 blob
（ad115…）换成了别的库（0697…/3ba5…）。shim 是**照着原厂 blob 的
536 字节布局写的**（`a6dedff`，SIM 首次跑通的提交），换了库之后
shim 即使生效也不匹配。所以「换库」和「preload 失效」两件事叠加，
怎么试都不对。

---

## 三、修法（3 处，已提交）

### 3.1 `/vendor/lib64/libsec-ril.so` 换回原厂 blob + 两个 DT_NEEDED

- 还原为原厂 6.0.1 blob（`ad115bbc…`，即 `cccf903^`）。
- `patchelf --add-needed libril_compat_shim.so`：把 shim 作为**第一个** NEEDED。
- 把它的 protobuf 依赖名从 `libprotobuf-cpp-full.so` 原地改成
  `libprotobuf-2x.so`（等长改名，文件大小不变），见
  `vendor/samsung/veyronltectc/tools/patch_rild_protobuf_needed.py`。
  原因：`/system/lib64` 比 `/vendor/lib64` 先搜，`libprotobuf-cpp-full.so`
  只会命中 AOSP 的 3.x（缺 18 个符号，第一个报 `Message::SpaceUsed`），
  所以 2.x blob 改名成 `/vendor/lib64/libprotobuf-2x.so` 并在 blob 里直接引用。

### 3.2 `rild` 也要依赖 shim（关键，容易漏）

bionic 的符号作用域规则：

- **全局组只有 somain 和 LD_PRELOAD 的库**；
- 某个库的 DT_NEEDED 只在该库自己的**局部组**里可见，对之后 `dlopen`
  进来的库不可见；
- 局部组里的**解析顺序按加载顺序**，不是 NEEDED 列表顺序。

所以只把 shim 绑在 blob 上：符号可见（不再报 `strdup8to16`），
但 `RIL_onRequestComplete` 仍被**先加载的 libril** 抢走（实测 RILSHIM 一行日志都没有）。
必须让 shim 比 libril **先加载**：

- `hardware/ril/rild/Android.mk`：`LOCAL_SHARED_LIBRARIES` 里
  `libril_compat_shim` 排在 `libril` 之前；
- `hardware/ril/rild/rild.c`：加一个符号锚点，防止 `--as-needed` 把它丢掉。

> 两处都要：blob 上的 NEEDED 解决「可见」，rild 上的 NEEDED 解决「顺序」。
> 只留任意一个都会坏（都实测过）。

### 3.3 删掉无效的 `setenv LD_PRELOAD`

`device/samsung/veyronltectc/rootdir/etc/init.vendor.rilchip.rc` 里两个 rild 服务的
`setenv LD_PRELOAD …` 已删除并写明原因（留着只会误导后人）。

### 3.4 顺手修的同源隐藏 bug：关机充电（LPM）

`/system/bin/lpm`（原厂充电 UI）链的 6.0.1 `libpixelflinger` 需要
`android_memset16/32`，靠 `setenv LD_PRELOAD /system/lib64/liblpmcompat.so`
提供 —— 同一个 AT_SECURE 机制失效，于是 enforcing 后关机插电是黑屏
（`cannot locate symbol android_memset16`）。已改成
`patchelf --add-needed liblpmcompat.so`（`tools/patch_lpm_shim.sh`），
并删掉那条 setenv。

---

## 四、真机验证记录

```
getprop gsm.sim.state            → LOADED,ABSENT
getprop ril.ICC_TYPE             → 4,0
getprop gsm.sim.operator.alpha   → 中国电信
getprop gsm.operator.numeric     → 46011,
getprop gsm.network.type         → LTE,Unknown
dumpsys telephony.registry       → mVoiceRegState=0(IN_SERVICE) mDataRegState=0(IN_SERVICE)
logcat RILSHIM                   → card status repacked: state=1 apps=1 gsm=0
                                 → voice rat 6 -> 14
                                 → data call addresses fixed: 10.124.82.225/30 240e:410:720:…
```
界面截图（`/data/w2017/sim_evidence/`）：

- `01_about_phone_phone_number.png`：Phone number (sim slot 1) = `+8619060148563`
  （说明 USIM MSISDN 路径也通了）
- `02_sim_status_and_imei.png`：SIM status (sim slot 1) = 中国电信；
  IMEI (sim slot 1) = 352344082258886；IMEI (sim slot 2) = 352611082258888
- `03_ip_data.png`：IP address 有 IPv4 + IPv6（数据真的通了）

其它未回退项：`dumpsys media.camera` → **2 个设备**；`/sys/class/net` 有 **wlan0**；
`getenforce` → **Enforcing**；`ro.build.type` → **user**，`ro.debuggable=0`。

---

## 五、以后不要再做的事（踩过的坑）

1. **不要**把 `/vendor/lib64/libsec-ril.so` 换成任何非原厂 6.0.1 blob。
   shim 的 536→408 重打包是按原厂布局写的，换库必坏。
2. **不要**用 `setenv LD_PRELOAD` 给 vendor 服务注入 shim（enforcing 下无效）。
   要么 DT_NEEDED，要么把逻辑并进 libril 源码。
3. **不要**只给 blob 加 shim NEEDED 就以为完事 —— 顺序问题会让
   `RIL_onRequestComplete` 仍被 libril 抢走（症状：没有 RILSHIM 日志）。
4. 判断 SIM 是否真的好了，看这三样一起：`gsm.sim.state`、
   `RILSHIM: card status repacked`、`dumpsys telephony.registry` 的 IN_SERVICE。
5. TWRP 下不能写 `security.selinux` xattr（`ls -Z` 全显示 unlabeled），
   要换文件：要么整包刷，要么**原地 dd 覆盖已有 inode**（标签跟着 inode 走），
   要么借用别的同标签文件 inode（先 dd 内容再 mv）。

---

## 六、构建 / 刷机

```bash
cd /data/lineage-18.1
source build-veyron.sh user
m -j36 bacon
# 产物：out/target/product/veyronltectc/lineage-18.1-20261202-UNOFFICIAL-veyronltectc.zip
```

刷机（整包 966MB，必须分块 + 校验，别用 download 模式刷大文件）：

```bash
/data/twrp/simwork/flash_ota.sh /data/w2017/dist/lineage-18.1-20261203-user-simfix.zip --install
# 脚本会 20MB 分块 push + 逐块 md5 + 重组校验 + twrp install
```

---

## 七、提交状态

| 仓库 | 提交 | 内容 |
|---|---|---|
| `vendor/samsung/veyronltectc` | `b0fdfc4` | 原厂 blob + shim NEEDED + protobuf 改名 + 工具脚本 |
| `vendor/samsung/veyronltectc` | `a4c2b58` | 前一步（原厂 blob 还原、protobuf 名字、说明） |
| `hardware/ril` | `50f4690` | rild 在 libril 之前依赖 shim + 锚点 |
| `device/samsung/veyronltectc` | `f7a406e` | 删掉 rild 的无效 LD_PRELOAD |
| `device/samsung/veyronltectc` | `7399a49` | LPM 充电 shim 改 DT_NEEDED + `tools/patch_lpm_shim.sh` |

## 七之二、提交与补丁（2026-12-03 复核）

所有改动已推到对应远端（`mine` / `origin` = `github.com:xiexgxgxgxg/...`），
远端 head 与本地一致：

| 仓库 | 远端 | 本地 HEAD |
|---|---|---|
| `device/samsung/veyronltectc` | `mine/lineage-18.1` | 见 `git log` |
| `vendor/samsung/veyronltectc` | `mine/lineage-18.1` | `b0fdfc4` |
| `hardware/samsung` | `origin/lineage-18.1` | `d9cb17d` |
| `kernel/samsung/msm8996` | `mine/lineage-18.1` | `3a8aab89e` |

**不在我们远端仓库里的平台侧改动**（`hardware/ril`、`system/sepolicy`、
`art`、`hardware/qcom-caf/msm8996/{display,media}`、`frameworks/*`、
`system/{core,bt,netd,libhidl}`、`packages/apps/*`、`vendor/apn`、
`external/wpa_supplicant_8` 等）全部以 patch 形式落在
`device/samsung/veyronltectc/patches/`（0001-0051），由
`patches/apply-patches.sh` 应用到干净树；`patches/README.md` 里有每个补丁的
英文说明。

本轮新增：`0043`(rild 先加载 shim) `0044` `0045`(sepolicy) `0046`(vdec 调试日志)
`0047`(Snap 相机重试) `0048`(BT 超时/重发) `0049`(art JIT RWX) `0050` `0051`(相机 UBWC)。

复核方法：把补丁应用到 pristine checkout 后与真实树逐文件比对；
反向 `git apply --check` 每个补丁也都能通过（说明补丁与树完全一致）。

## 八、索引
| 内容 | 路径 |
|---|---|
| 最终整包 | `/data/w2017/dist/lineage-18.1-20261203-user-simfix.zip` |
| 验证截图/日志 | `/data/w2017/sim_evidence/` |
| RIL blob 补丁脚本 | `vendor/samsung/veyronltectc/tools/patch_rild_protobuf_needed.py` |
| LPM 补丁脚本 | `device/samsung/veyronltectc/tools/patch_lpm_shim.sh` |
| RIL 兼容层 | `device/samsung/veyronltectc/rildshim/ril_compat_shim.cpp` |
| 刷机脚本 | `/data/twrp/simwork/flash_ota.sh` |
| 上一份交接 | `/home/xie/桌面/W2017_SIM插卡交接_20261202.md` |

## 九、遗留小事（不影响使用）

- 设备的 `/data/local/tmp/` 里还有上一轮调试留下的 `u.zip`（737MB）、`testril.zip`、
  `ddexe.log`、`run_ddexe.sh`，属 root 所有、shell/su 都删不掉（sticky 目录 + SELinux），
  下次进 TWRP 时 `rm -rf /data/local/tmp/*` 即可。`/data` 目前还有 50G 空闲。
- 相机 provider / cameraserver 的 rc 里各还有一条 `setenv LD_PRELOAD`，同样是死代码
  （相机 HAL 已经用 DT_NEEDED 自带 shim，功能正常）。要清理需要改
  `patches/0015`、`0016`、`0026`，本轮没动。
- `/system/lib{,64}/libsec-ril(-dsds).so` 是装进去但没人 `-l` 的死文件
  （它们缺 `strdup8to16`，一旦被加载会挂），保持现状即可。
