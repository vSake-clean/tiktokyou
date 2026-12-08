#!/usr/bin/env python3
"""Write compiled (binary) Android XML for simple vector drawables.

The APK's resource table cannot be changed by the patcher, but a drawable whose resource
entry already exists can be replaced file-for-file. Drawables stored as .xml must be binary
XML (what aapt2 produces), so this writes that format directly: a string pool, the resource
id map for android: attributes, and the element tree.

Supported: <vector> (width/height in dp, viewport), <group>, <clip-path pathData>,
<path fillColor pathData>. That covers flat icons and, with a clip-path plus colour stripes,
gradients.
"""
import struct

ANDROID_NS = "http://schemas.android.com/apk/res/android"

# android: attribute resource ids (public.xml)
ATTR = {
    "height": 0x01010155,
    "width": 0x01010159,
    "viewportWidth": 0x01010402,
    "viewportHeight": 0x01010403,
    "fillColor": 0x01010404,
    "pathData": 0x01010405,
}

TYPE_STRING = 0x03
TYPE_FLOAT = 0x04
TYPE_DIMENSION = 0x05
TYPE_INT_COLOR_ARGB8 = 0x1C
COMPLEX_UNIT_DIP = 1


class Elem:
    def __init__(self, name, attrs=None, children=None):
        self.name = name
        self.attrs = attrs or []  # list of (attr name, kind, value); kind: dp | float | color | string
        self.children = children or []


def vector(size_dp, viewport, children):
    return Elem("vector", [("height", "dp", size_dp), ("width", "dp", size_dp),
                           ("viewportWidth", "float", viewport), ("viewportHeight", "float", viewport)],
                children)


def path(color, data):
    return Elem("path", [("fillColor", "color", color), ("pathData", "string", data)])


def clip_path(data):
    return Elem("clip-path", [("pathData", "string", data)])


def group(children):
    return Elem("group", [], children)


def _utf8_len(n):
    return bytes([n]) if n < 0x80 else bytes([(n >> 8) | 0x80, n & 0xFF])


def _string_pool(strings):
    offsets, data = [], bytearray()
    for s in strings:
        offsets.append(len(data))
        raw = s.encode("utf-8")
        data += _utf8_len(len(s)) + _utf8_len(len(raw)) + raw + b"\0"
    while len(data) % 4:
        data += b"\0"
    header_size = 28
    strings_start = header_size + 4 * len(strings)
    size = strings_start + len(data)
    out = struct.pack("<HHIIIIII", 0x0001, header_size, size, len(strings), 0, 0x100, strings_start, 0)
    out += b"".join(struct.pack("<I", o) for o in offsets) + bytes(data)
    return out


def build(root: Elem) -> bytes:
    # attribute names come first so the resource map can cover them
    attr_names = sorted({a[0] for e in _walk(root) for a in e.attrs}, key=lambda n: ATTR[n])
    strings = list(attr_names)

    def idx(s):
        if s not in strings:
            strings.append(s)
        return strings.index(s)

    ns_prefix, ns_uri = idx("android"), idx(ANDROID_NS)
    body = bytearray()
    line = [1]

    def emit(e):
        name = idx(e.name)
        attrs = sorted(e.attrs, key=lambda a: ATTR[a[0]])
        packed = bytearray()
        for aname, kind, value in attrs:
            raw = 0xFFFFFFFF
            if kind == "dp":
                dtype, data = TYPE_DIMENSION, (int(value) << 8) | COMPLEX_UNIT_DIP
            elif kind == "float":
                dtype, data = TYPE_FLOAT, struct.unpack("<I", struct.pack("<f", float(value)))[0]
            elif kind == "color":
                dtype, data = TYPE_INT_COLOR_ARGB8, value & 0xFFFFFFFF
            else:
                dtype, data = TYPE_STRING, idx(value)
                raw = data
            packed += struct.pack("<IIIHBBI", ns_uri, strings.index(aname), raw, 8, 0, dtype, data)
        body.extend(struct.pack("<HHIIIIIHHHHHH", 0x0102, 16, 36 + len(packed), line[0], 0xFFFFFFFF,
                                0xFFFFFFFF, name, 20, 20, len(attrs), 0, 0, 0))
        body.extend(packed)
        line[0] += 1
        for c in e.children:
            emit(c)
        body.extend(struct.pack("<HHIIII", 0x0103, 16, 24, line[0], 0xFFFFFFFF, 0xFFFFFFFF) + struct.pack("<I", name))
        line[0] += 1

    emit(root)
    start_ns = struct.pack("<HHIIIII", 0x0100, 16, 24, 1, 0xFFFFFFFF, ns_prefix, ns_uri)
    end_ns = struct.pack("<HHIIIII", 0x0101, 16, 24, line[0], 0xFFFFFFFF, ns_prefix, ns_uri)
    pool = _string_pool(strings)
    resmap = struct.pack("<HHI", 0x0180, 8, 8 + 4 * len(attr_names)) + b"".join(
        struct.pack("<I", ATTR[n]) for n in attr_names)
    content = pool + resmap + start_ns + bytes(body) + end_ns
    return struct.pack("<HHI", 0x0003, 8, 8 + len(content)) + content


def _walk(e):
    yield e
    for c in e.children:
        yield from _walk(c)
