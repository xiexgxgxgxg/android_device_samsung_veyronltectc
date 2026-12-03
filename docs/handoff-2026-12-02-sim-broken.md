# W2017 SIM 插卡问题交接（2026-12-02 23:40）

> 接 `W2017_user变体SELinux收尾_20261202.md`。
> 本轮已经把 **相机 / WiFi / 手电筒 / SELinux(Enforcing, 0 产品 denial)** 收完；
> **SIM 仍未通**，且已确认 **不是 SELinux**。换窗口后从这里继续。

---

## 一、当前可用的最终包

| 项 | 值 |
|---|---|
| 整包 | `/data/w2017/dist/lineage-18.1-20261202-user-camera-wifi-v2.zip` |
| 源码产物 | `/data/lineage-18.1/out/target/product/veyronltectc/lineage-18.1-20261202-UNOFFICIAL-veyronltectc.zip` |
| md5 | `b8909ee6567c91cc7316e665d3678c33` |
| 变体 | `user`，`ro.debuggable=0`，Enforcing |
| 实测 | 相机 2 个设备、`wlan0` 存在、WiFi 可开、手电筒正常 |
| SIM | **仍空**（`gsm.sim.state=`，`ril.ICC_TYPE=4` 能识别卡） |

设备现在刷的就是这个包。

### 基线（已知 SIM 正常）

`/data/w2017/dist/lineage-18.1-20261201-cam-ksu.zip`（userdebug，md5 `0268db985b02af0869523b8d57aa6cbb`）

基线实测：`gsm.sim.state=LOADED,ABSENT`，`gsm.operator.numeric=46011`，相机/WiFi 也正常。
同一张卡、同一 `/data`，切回基线 SIM 立刻正常，所以不是卡/数据/modem 损坏。

---

## 二、这轮已经修好的（不要回退）

### 2.1 相机/WiFi/手电筒的根因：deferred initcalls 没触发

`wifiloader` 负责读 `/proc/deferred_initcalls`，触发内核 deferred initcall
（WiFi BCM4358、camera sensor/eeprom 等）。之前把它从 init 移到
`sec_roothelper` 后，这个读被拒，于是：

- WiFi 没有 `wlan0`
- 相机 HAL 报 0 个 camera，sensor/eeprom 没注册
- 手电筒也受影响

修复：

- `wifiloader.c` 恢复读 `/proc/deferred_initcalls`，并继续发布 `wlan.driver.status=ok`
- 设备策略新建类型 `sec_roothelper_proc`，用 `genfs_contexts` 只给
  `/proc/deferred_initcalls` 打这个标签，授权 `sec_roothelper` 读
- **不要**再给 `/proc` 整个 `proc_type` 授权（会撞 `proc_security` neverallow）

### 2.2 RIL 助手

`ddexe/smdexe/connfwexe` 之前被我改短路径，ELF 被改坏；现已恢复原始 blob：

- `/data/.socket_stream` 原路径
- `init.rilcommon.rc` / `init.rilchip.rc` 里 `seclabel u:r:init:s0`
- 平台 `public/init.te` neverallow 放行 `init system_file:file execute_no_trans`
- `init.te` 补 `sysfs_sec_switch/sysfs_sec_keypad/smd_device/sensors/...`
- `init.qcom.rc` 建 `/data/misc/camera`、`/data/camera`、`/data/secroot`，但
  `/data/secroot` 现在没被助手使用（保留不碍事）

三个助手实测都在 running。

### 2.3 其它 SELinux

最终包 `avc: denied` 为 **0**（产品相关）。
之前收掉的有：rmt_storage debugfs、netmgrd netd/dnsresolver、fingerprint qseecom
ioctl、vendor_init `sys_rawio`、camera `/data/camera` open、bluetooth proc 写
（`dontaudit`）、noatsecure、mediaprovider TWRP 无标签文件等。

---

## 三、SIM 问题的完整实测记录（重点）

### 现象

- `ril.ICC_TYPE=4,0`：卡 1 能识别
- `gsm.sim.state=` 空，`gsm.operator.numeric=` 空，`gsm.operator.iso-country=cn`
- `RIL_REQUEST_GET_ICC_STATUS` 返回 `INVALID_RESPONSE`
- `rild` 能起，`libsec-ril.so` 能加载（用 `-2x` protobuf 时）

### 已排除

| 假设 | 实验 | 结果 |
|---|---|---|
| SELinux | `su -c setenforce 0` 全局 permissive，kill rild 让 init 重启 | SIM 仍空 → **不是 SELinux** |
| 只 radio 域 | `permissive radio` 编译 | SIM 仍空 |
| `ro.build.type` | user 包临时 `ro.build.type=userdebug` | SIM 仍空 |
| `ro.debuggable` | user 包临时 `ro.debuggable=1` | SIM 仍空 |
| 助手没起 | `ddexe/smdexe/connfwexe` 全 running | SIM 仍空 |
| `/dev/ttyGS0` | 加 `symlink /dev/null /dev/ttyGS0`，后来移除 | 都仍空 |
| 卡/数据 | 切回 userdebug 基线 | SIM 正常 → 不是数据 |
| 全局 permissive + rild 重启 | 见上 | 仍空 |

### RIL 库实验

| 库组合 | 结果 |
|---|---|
| 原始 `libsec-ril.so`（`ad115...`）+ 系统 `libprotobuf-cpp-full.so` | dlopen 失败：缺 `Message::SpaceUsed` |
| 原始 + 只加 `libril_compat_shim.so`（补 `strdup8to16` + `SpaceUsed`） | 继续缺 `empty_string_once_init_` 等一串 protobuf 符号 |
| 原始 + `-2x` protobuf + compat shim | 能加载、rild 能跑，但 ICC 仍 `INVALID_RESPONSE` |
| 系统 patched `0fb36...` + `v28` protobuf | 缺 `ReadVarint32Fallback` |
| 系统 patched `0fb36...` + `-2x` + compat | 能加载，ICC 仍 invalid（当前最终包用的就是这套） |

当前 vendor 库：`vendor/samsung/veyronltectc/proprietary/vendor/lib64/libsec-ril.so`
md5 `3ba5fb79299465af182e6b987c53fbd3`，NEEDED 前两项：

```
libprotobuf-cpp-full-2x.so
libril_compat_shim.so
```

系统库 `/system/lib64/libsec-ril.so` 是 `0fb36...`（与基线 system 副本相同）。

### 关键结论

SIM 的剩余问题在 **`libsec-ril` / protobuf ABI + QMI UIM userspace 路径**，
不是 SELinux、不是 build type、不是助手没起、不是卡/数据。

---

## 四、为什么 KernelSU su 不能在线换库测试

- `su` 存在，`uid=0`，`context=u:r:su:s0`
- 但 `CapEff=0`：KernelSU 的 su 没有 capabilities
- 因此：
  - `mount -o remount,rw /vendor` → 失败
  - `mount --bind` 测试库到 `/vendor/lib64/libsec-ril.so` → 失败
  - `chcon` `/data` 文件为 `vendor_file` → `Operation not permitted`
- TWRP 直接换 system 文件：TWRP 的 ext4 挂载不支持 SELinux xattr，
  `chcon` 报 `Operation not supported`，换完是 `unlabeled`，rild 不加载
- `ksud module install` 报 `os error 2`；手工放 `/data/adb/modules/testril` 后
  `ksud post-fs-data` 也没挂载成功
- `ksud sepolicy patch 'allow su self:capability { sys_admin ... }'` 后
  `CapEff` 仍是 0

结论：**这版 user 包没法在线换 RIL 库**，只能整包或先做一个可 remount 的调试包。

---

## 五、源码/提交状态

### 已提交（本轮 WIP）

| 仓库 | 提交 |
|---|---|
| `device/samsung/veyronltectc` | `ce12a87` WIP: deferred initcalls, init-domain RIL helpers, camera/WiFi runtime fixes |
| `hardware/samsung` | `d9cb17d` WIP: wifiloader triggers deferred initcalls |
| `vendor/samsung/veyronltectc` | `e2c0ad9` WIP: restore original RIL helper blobs; patched vendor libsec-ril |
| `system/sepolicy` | `4e850b385` WIP: allow init execute stock system_file helpers（detached HEAD，本地分支 `w2017` 已指到它） |

### 重要文件

- `device/samsung/veyronltectc/common/sepolicy/genfs_contexts`：
  `/proc/deferred_initcalls` → `sec_roothelper_proc`
- `device/samsung/veyronltectc/common/sepolicy/init.te`：
  `allow init system_file:file execute_no_trans;` + 助手 sysfs/smd/sensors
- `device/samsung/veyronltectc/rootdir/etc/init.rilcommon.rc`/`init.rilchip.rc`：
  助手 `seclabel u:r:init:s0`
- `hardware/samsung/wifiloader/wifiloader.c`：读 deferred_initcalls
- `device/samsung/veyronltectc/rildshim/ril_compat_shim.cpp`：
  目前包含 `strdup8to16`、P-CSCF、`Message::SpaceUsed`（后者当前 -2x 库用不到，保留）
- `vendor/samsung/veyronltectc/proprietary/lib64/libsec-ril.so`：
  基线 system 副本 `0fb36...`
- `/tmp/libsec-ril.orig`：原始 `ad115...`（如果还在；不在就从基线包解）
- `/tmp/libsec-ril.work.so`：当前 `-2x` patched 库 `3ba5...`

### 构建

```bash
cd /data/lineage-18.1
source build-veyron.sh user
m -j36 bacon
```

---

## 六、下一步建议（按优先级）

### 1. 先试基线内核 #283 + 当前 user system

这是最快判断“内核差异”的实验，不需要重编：

- 从基线包取出 `boot.img`（`lineage-18.1-20261201-cam-ksu.zip` 里的 `boot.img`，
  kernel `#283`）
- TWRP 里 `dd if=boot.img of=/dev/block/bootdevice/by-name/boot`
- 启动当前 user system，看 SIM
- 如果 SIM 正常 → 问题在 user 内核（对比 `#283` vs `#329` 的 QMI/UIM/ipc_router 配置）
- 如果仍空 → 回到 RIL/protobuf

### 2. 做一个可 remount 的 **userdebug 调试内核/包**

- 用 userdebug 构建（或只把 boot 改成 `adb root` 可用），确认 `mount -o remount,rw /`
  可写、`chcon` 可用
- 然后在线替换 `/vendor/lib64/libsec-ril.so` + protobuf，快速穷举组合，
  找到能读卡的组合后再映射回 user 包
- 不要在 TWRP 里换 system 文件（xattr 不支持）

### 3. RIL/protobuf 组合

- 目标：**原始 `ad115...` 代码 + 系统 protobuf 的其余 ABI + 一个只补缺失符号的 shim**
- 缺的符号不止 `SpaceUsed`，还有 `empty_string_once_init_` 等；建议直接
  从 AOSP 11 的 `libprotobuf-cpp-full` 源码加回这些符号，或从基线 system
  取一份“能被原始库使用”的 protobuf 库（不要用 `-2x` 替换整个解析路径）
- 如果确认 `-2x` 导致 ICC invalid，就不要再用 `-2x`

### 4. 抓 `libsec-ril` 内部

- 在 `RouteGetSimStatus` / `QmiUimService` 路径加日志（二进制 patch 或重建 shim）
- 看 `INVALID_RESPONSE` 是 QMI 超时、UIM 读失败、还是 protobuf 解析失败

---

## 七、刷机/救砖命令（本机验证过）

### 掉 download 模式

```bash
heimdall flash --BOOT /data/twrp/backups/20261130/twrp-recovery-backup-20261130.img
```

设备重启进 TWRP。

### 传整包（TWRP adb 大文件会断/损坏，必须分块+校验）

```bash
# 主机
split -b 20M -d pkg.zip /tmp/chunks/c_
# 每块 adb push 后 md5sum 对比；全过后
adb shell 'cd /data/local/tmp; cat c_* > pkg.zip; md5sum pkg.zip'
adb shell 'twrp install /data/local/tmp/pkg.zip'
adb shell 'twrp reboot system'
```

### 直接 push 921M 经常 `failed to read copy response`，不要偷懒。

---

## 八、索引

| 内容 | 路径 |
|---|---|
| 当前最终包 | `/data/w2017/dist/lineage-18.1-20261202-user-camera-wifi-v2.zip` |
| 基线（SIM 正常） | `/data/w2017/dist/lineage-18.1-20261201-cam-ksu.zip` |
| 设备树 | `device/samsung/veyronltectc`（`ce12a87`） |
| wifiloader | `hardware/samsung/wifiloader/wifiloader.c`（`d9cb17d`） |
| RIL blob | `vendor/samsung/veyronltectc`（`e2c0ad9`） |
| 平台策略 | `system/sepolicy`（`4e850b385`，分支 `w2017`） |
| 上一份交接 | `/home/xie/桌面/W2017_user变体SELinux收尾_20261202.md` |
