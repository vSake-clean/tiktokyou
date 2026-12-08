#!/usr/bin/env python3
"""Helpers for shipping the replacement libttmod.so next to the original.

The original library keeps its natives and is loaded by the replacement as libttmod_orig.so. Both
files have DT_SONAME "libttmod.so"; the copy gets a different SONAME of the same length so the
dynamic linker never treats the two as one library.

CLI: python3 tools/native_lib.py <original libttmod.so> <out libttmod_orig.so>
"""
import pathlib
import struct
import sys

ORIGINAL_SONAME = b"libttmod.so"
RENAMED_SONAME = b"libttorg.so"  # same length as ORIGINAL_SONAME
DT_STRTAB, DT_SONAME = 5, 14


def rename_soname(data: bytes, new: bytes = RENAMED_SONAME) -> bytes:
    """Return a copy of a 64-bit little-endian ELF whose DT_SONAME string is replaced in place."""
    if data[:4] != b"\x7fELF" or data[4] != 2 or data[5] != 1:
        raise ValueError("not a 64-bit little-endian ELF")
    phoff, = struct.unpack_from("<Q", data, 0x20)
    phentsize, phnum = struct.unpack_from("<HH", data, 0x36)
    segments, dynamic = [], None
    for i in range(phnum):
        p_type, _, p_offset, p_vaddr, _, p_filesz, _, _ = struct.unpack_from(
            "<IIQQQQQQ", data, phoff + i * phentsize)
        if p_type == 1:
            segments.append((p_vaddr, p_offset, p_filesz))
        elif p_type == 2:
            dynamic = (p_offset, p_filesz)
    if dynamic is None:
        raise ValueError("no PT_DYNAMIC")

    def to_offset(vaddr: int) -> int:
        for seg_vaddr, seg_offset, seg_size in segments:
            if seg_vaddr <= vaddr < seg_vaddr + seg_size:
                return seg_offset + vaddr - seg_vaddr
        raise ValueError(f"vaddr {vaddr:#x} outside PT_LOAD")

    strtab = soname = None
    for off in range(dynamic[0], dynamic[0] + dynamic[1], 16):
        tag, value = struct.unpack_from("<qQ", data, off)
        if tag == DT_STRTAB:
            strtab = value
        elif tag == DT_SONAME:
            soname = value
        elif tag == 0:
            break
    if strtab is None or soname is None:
        raise ValueError("no DT_STRTAB/DT_SONAME")
    pos = to_offset(strtab) + soname
    old = data[pos:data.index(b"\0", pos)]
    if len(old) != len(new):
        raise ValueError(f"SONAME {old!r} has a different length than {new!r}")
    out = bytearray(data)
    out[pos:pos + len(new)] = new
    return bytes(out)


def main() -> int:
    src, dst = map(pathlib.Path, sys.argv[1:3])
    dst.write_bytes(rename_soname(src.read_bytes()))
    print(f"{dst}: SONAME {ORIGINAL_SONAME.decode()} -> {RENAMED_SONAME.decode()}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
