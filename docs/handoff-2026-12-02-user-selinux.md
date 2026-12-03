
---

## 八、2026-12-02 19:20 最终状态

最终包：`/data/w2017/dist/lineage-18.1-20261202-user-camera-wifi.zip`
md5：`a6d0f5a66d857a24f73fb756b98c157d`
构建：`ro.build.type=user`、`ro.debuggable=0`、Enforcing、0 条产品 avc denial。

已恢复：
- 相机：`dumpsys media.camera` = 2 个设备；`mm-qcamerad` 正常。
- WiFi：`wlan0` 存在，WiFi 可开。
- 手电筒：用户实测正常。
- RIL 助手 ddexe/smdexe/connfwexe 运行。
- 相机/WiFi 的关键修复：`wifiloader` 读取 `/proc/deferred_initcalls` 触发 deferred kernel initcall；该文件单独标 `sec_roothelper_proc` 并授权。之前 `wifiloader` 在 sec_roothelper 里被拒后跳过读取，导致 WiFi/camera sensor/eeprom 全不初始化。

仍未通：
- SIM：`ril.ICC_TYPE=4` 能识别卡，但 `RIL_REQUEST_GET_ICC_STATUS` 返回 `INVALID_RESPONSE`，`gsm.sim.state` 空。
- 已验证**不是 SELinux**：把 `radio` 域设为 permissive 后仍然失败；也没有任何 radio AVC。
- 与 userdebug 基线在 `/data`、RIL 库、`rild` 二进制、`ro.build.type` 上做过对照；差异仍未定位到单点。下一步应直接在 `libsec-ril.so` 的 `RouteGetSimStatus`/`QmiUimService` 路径加日志，或用 baseline 的完整 `/system` 二分。

KernelSU 的 user 变体 root 限制仍在，不影响上述硬件。

## 九、2026-12-02 23:30 SIM 排查结论（停止点）

最终仍可启动的 user 包：`/data/w2017/dist/lineage-18.1-20261202-user-camera-wifi-v2.zip`
md5：`b8909ee6567c91cc7316e665d3678c33`
状态：camera 2 个、wlan0、手电筒正常；**SIM 仍空**。

本轮用 KernelSU `su` 做了在线验证，结论：

- `su` 存在，`uid=0`，但 **CapEff=0**（KernelSU su 不带 capabilities）。
- 不能 `mount -o remount,rw /vendor`、不能 `mount --bind`、不能 `chcon /vendor`；TWRP 也不支持 system ext4 的 SELinux xattr（`Operation not supported`）。
- 因此无法在线替换 `/vendor/lib64/libsec-ril.so`；KernelSU `ksud module install` 也失败（`os error 2`），手工放 module 后 `ksud post-fs-data` 没有挂载。
- **全局 `setenforce 0` 后 kill/重启 rild，SIM 仍然空** → 彻底排除 SELinux。
- 原始 `libsec-ril.so` + 系统 protobuf：缺 `SpaceUsed`；补 `SpaceUsed` shim 后继续缺 `empty_string_once_init_` 等一串 protobuf 符号；`v28` 缺 `ReadVarint32Fallback`；`-2x` 能加载但 ICC 仍 `INVALID_RESPONSE`。
- 所以 SIM 的剩余原因在 **RIL/protobuf ABI + QMI UIM userspace**，不在 sepolicy；需要能写 system 的调试通道（可 remount 的 userdebug 内核/或整包迭代）才能继续。

当前已停止继续改 SIM，设备保持在可启动、相机/WiFi/手电筒正常的 user 包。
