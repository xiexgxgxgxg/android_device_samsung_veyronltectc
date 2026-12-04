#!/usr/bin/env python3
"""Retarget the stock W2017 Widevine plugin and its 32-bit protobuf."""

import sys
from pathlib import Path

PROTOBUF_OLD = b"libprotobuf-cpp-lite.so"
PROTOBUF_NEW = b"libprotobuf-wv2017.so"


def replace_string(data, old, new):
    if len(new) > len(old):
        raise ValueError(f"{new!r} is longer than {old!r}")
    original = old + b"\0"
    replacement = new.ljust(len(original), b"\0")
    if data.count(original) == 0 and data.count(replacement) == 1:
        return data
    if data.count(original) != 1:
        raise ValueError(f"Expected exactly one ELF string {old!r}")
    return data.replace(original, replacement, 1)


def main():
    kind, filename = sys.argv[1:]
    path = Path(filename)
    original = path.read_bytes()
    updated = replace_string(original, PROTOBUF_OLD, PROTOBUF_NEW)
    if kind == "engine":
        updated = replace_string(updated, b"/data/mediadrm/IDM", b"/data/vendor/wv/ID")
    elif kind != "protobuf":
        raise ValueError(f"Unknown Widevine file type {kind!r}")
    if updated != original:
        path.write_bytes(updated)


if __name__ == "__main__":
    main()
