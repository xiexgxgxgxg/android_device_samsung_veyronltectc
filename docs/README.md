# W2017 (SM-W2017, veyronltectc) notes and evidence

Everything that used to live outside the git remotes of this port is kept here:
session hand-offs, the flashing helper and the verification evidence for the
SIM/RIL bring-up.

## Hand-offs

| File | What it covers |
|---|---|
| `handoff-2026-12-02-user-selinux.md` | finishing the `user` variant: enforcing, 0 product avc denials, camera / WiFi / flashlight runtime fixes |
| `handoff-2026-12-02-sim-broken.md` | state when SIM was still dead: what had been ruled out (SELinux, build type, the helper daemons, the card) and the RIL/protobuf experiments |
| `handoff-2026-12-03-sim-fix.md` | the actual root cause and fix (AT_SECURE kills `LD_PRELOAD` for vendor services; the shim has to be a `DT_NEEDED` of both rild and the vendor RIL blob), plus the verification results and the traps not to repeat |

## Verification evidence (`evidence/`)

Captured on the device running the final `user` build
(`lineage-18.1-20261203-user-simfix.zip`, md5 `862515be89dec8847d8ef68316ac78b9`):

| File | Shows |
|---|---|
| `01_about_phone_phone_number.png` | Phone number (sim slot 1) read from the USIM: `+8619060148563` |
| `02_sim_status_and_imei.png` | SIM status (sim slot 1) = 中国电信, IMEI (sim slot 1) = 352344082258886, IMEI (sim slot 2) = 352611082258888 |
| `03_ip_data.png` | LTE data call up, IPv4 + IPv6 addresses assigned |
| `rilshim.log` | `RILSHIM: card status repacked ...`, `voice rat 6 -> 14`, `data call addresses fixed ...` |

`gsm.sim.state=LOADED,ABSENT`, `gsm.operator.numeric=46011`, voice and data
both `IN_SERVICE` on LTE, camera reports 2 devices, `wlan0` present,
`getenforce` is `Enforcing`.

## Tooling (`../tools/`)

| File | What it does |
|---|---|
| `build-veyron.sh` | build environment for this port (`source build-veyron.sh user && m -j36 bacon`); the canonical copy still lives at the root of the build tree |
| `flash_ota.sh` | push a ~1 GB OTA zip to TWRP in 20 MB chunks with a per-chunk md5 check, reassemble, verify, then `twrp install` (TWRP's adb drops large single pushes) |
| `patch_lpm_shim.sh` | add `liblpmcompat.so` as a `DT_NEEDED` of the stock `lpm` (off-mode charging screen) |

The RIL blob patches are reproducible with
`../vendor/.../tools/patch_rild_protobuf_needed.py` from the vendor repo.
