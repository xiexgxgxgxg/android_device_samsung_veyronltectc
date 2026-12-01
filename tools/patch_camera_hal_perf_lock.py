#!/usr/bin/env python3
"""Neutralise QCameraPerfLock::lock_acq_ss() in the Samsung 6.0.1 camera HAL.

The 6.0.1 HAL calls QCameraPerfLock::lock_acq_ss() from
QCamera3HardwareInterface::openCamera() right after it has talked to the
display qservice.  In cameraserver (which dlopen()s this HAL for the
passthrough provider fallback) that call receives `this = 0x98`, i.e. a
NULL-based pointer, so the perf-lock mutex lives at an unmapped address and
the process dies in pthread_mutex_lock() before openCamera() returns:

    Fatal signal 11 (SIGSEGV), fault addr 0xa8
      #00 pthread_mutex_lock+6
      #01 camera.msm8996.so
      #02 qcamera::QCameraPerfLock::lock_acq_ss(...)+40
      #03 qcamera::QCamera3HardwareInterface::openCamera()+332

The class only forwards a CPU-boost hint to the closed Qualcomm perf daemon
(which Android 11 does not have; the AOSP power HAL boosts instead).  It is
an interposable C++ method (every in-library call goes through the PLT), but
bionic looks the HAL's own symbols up in the library's local group first, so
a shim preloaded into the process cannot override it.  Rewriting the entry
point in place works for every caller, in every process, regardless of
symbol resolution order:

    lock_acq_ss:  movs r0, #0 ; bx lr     (return 0 = "lock acquired")

Nothing else reads or writes the QCameraPerfLock object, and the function
returns an int (0 on success), so the callers keep working unchanged.

Usage: patch_camera_hal_perf_lock.py <camera.msm8996.so>
"""
import struct
import sys

SYMBOL = ("_ZN7qcamera15QCameraPerfLock11lock_acq_ssE"
          "20perflock_type_enum_t24min_max_lock_type_enum_tj")
PROLOGUE = bytes.fromhex("2de9f04f")   # stmdb sp!, {r4-r11,lr}
NOP_BODY = bytes.fromhex("00207047")   # movs r0, #0 ; bx lr


def parse_elf(d):
    if d[:4] != b"\x7fELF" or d[4] != 1:
        raise SystemExit("not a 32-bit ELF file")
    e_phoff = struct.unpack_from("<I", d, 0x1C)[0]
    e_phentsize = struct.unpack_from("<H", d, 0x2A)[0]
    e_phnum = struct.unpack_from("<H", d, 0x2C)[0]
    loads, dynamic = [], None
    for i in range(e_phnum):
        off = e_phoff + i * e_phentsize
        p_type = struct.unpack_from("<I", d, off)[0]
        p_offset, p_vaddr = struct.unpack_from("<II", d, off + 4)
        p_filesz = struct.unpack_from("<I", d, off + 16)[0]
        if p_type == 1:
            loads.append((p_vaddr, p_offset, p_filesz))
        elif p_type == 2:
            dynamic = (p_offset, p_filesz)
    if dynamic is None:
        raise SystemExit("no PT_DYNAMIC")
    return loads, dynamic


def va_to_off(loads, va):
    for vaddr, offset, filesz in loads:
        if vaddr <= va < vaddr + filesz:
            return offset + (va - vaddr)
    raise SystemExit("0x%x is not backed by a PT_LOAD segment" % va)


def find_symbol(d, loads, dynamic, name):
    dyn_off, dyn_sz = dynamic
    strtab = symtab = strsz = syment = None
    for i in range(dyn_sz // 8):
        tag, val = struct.unpack_from("<iI", d, dyn_off + 8 * i)
        if tag == 5:
            strtab = val
        elif tag == 6:
            symtab = val
        elif tag == 10:
            strsz = val
        elif tag == 11:
            syment = val
    if None in (strtab, symtab, strsz, syment):
        raise SystemExit("missing .dynstr/.dynsym")
    str_off = va_to_off(loads, strtab)
    sym_off = va_to_off(loads, symtab)
    for i in range(strsz):  # generous upper bound, stops at the first match
        off = sym_off + i * syment
        st_name, st_value = struct.unpack_from("<II", d, off)
        if st_value == 0 or st_name >= strsz:
            continue
        end = d.index(b"\0", str_off + st_name)
        if d[str_off + st_name:end].decode("ascii", "replace") == name:
            return st_value
    raise SystemExit("symbol not found: %s" % name)


def main():
    if len(sys.argv) != 2:
        raise SystemExit("usage: %s <camera.msm8996.so>" % sys.argv[0])
    path = sys.argv[1]
    with open(path, "rb") as f:
        data = bytearray(f.read())

    loads, dynamic = parse_elf(data)
    thumb = find_symbol(data, loads, dynamic, SYMBOL)
    addr = thumb & ~1
    off = va_to_off(loads, addr)

    cur = bytes(data[off:off + 4])
    if cur == NOP_BODY:
        print("%s: already patched (lock_acq_ss @ 0x%x)" % (path, addr))
        return
    if cur != PROLOGUE:
        raise SystemExit("%s: unexpected prologue %s at 0x%x (0x%x)"
                         % (path, cur.hex(), addr, off))
    data[off:off + 4] = NOP_BODY
    with open(path, "wb") as f:
        f.write(data)
    print("%s: lock_acq_ss @ 0x%x (file offset 0x%x) neutralised"
          % (path, addr, off))


if __name__ == "__main__":
    main()
