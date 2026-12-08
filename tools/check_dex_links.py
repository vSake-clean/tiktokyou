#!/usr/bin/env python3
"""Link-check the mod's dex files inside a patched APK.

javac only proves the mod compiles against libs/tiktok.jar and the Maven
ni.shikatu jars. At runtime the classes come from the APK: the host dexes,
the rebuilt stable dex, the carried-over (R8-shrunk) shim dex and the bundled
payload. A member javac accepted but the runtime dex lacks is a
NoSuchMethodError / NoSuchFieldError / NoClassDefFoundError on the device.

This walks every type, method and field reference made by the mod dexes
(payload, stable, shim) and resolves it against all class definitions in the
APK (class, superclasses, interfaces). A reference is reported when the owner
class is defined in the APK but the member is missing from its whole known
hierarchy, or when the owner class is missing and lives in a mod-owned
namespace. Classes absent from the APK outside those namespaces (java.*,
android.*, ...) are assumed to come from the framework and are not reported.

Usage: python3 tools/check_dex_links.py <patched.apk> [--payload-only]
Exit code 1 when unresolved references are found.
"""
import argparse
import collections
import struct
import sys
import zipfile

PAYLOAD_ENTRY = "assets/tty/bundled/classes.dex"
STABLE_MARKER = b"Lcom/windukk/stable/StableBootstrap;"
SHIM_MARKERS = (b"RuntimeRegistered", b"ni/shikatu")
MOD_NAMESPACES = ("LZ/", "Lni/shikatu/", "Lorg/lsposed/", "Lcom/windukk/", "La/", "Lb/", "Lc/",
                  "Lutil/", "Lcom/vapro/")
NO_INDEX = 0xFFFFFFFF


def uleb(buf, off):
    result = shift = 0
    while True:
        b = buf[off]
        off += 1
        result |= (b & 0x7F) << shift
        if b < 0x80:
            return result, off
        shift += 7


class Dex:
    def __init__(self, name, data):
        self.name = name
        self.d = data
        u = struct.unpack_from
        (self.n_str, self.o_str, self.n_type, self.o_type, self.n_proto, self.o_proto,
         self.n_field, self.o_field, self.n_meth, self.o_meth, self.n_cls, self.o_cls) = \
            u("<12I", data, 0x38)
        self._str = {}

    def string(self, i):
        s = self._str.get(i)
        if s is None:
            off = struct.unpack_from("<I", self.d, self.o_str + 4 * i)[0]
            _, off = uleb(self.d, off)
            end = self.d.index(b"\0", off)
            s = self.d[off:end].decode("utf-8", "replace")
            self._str[i] = s
        return s

    def type(self, i):
        return self.string(struct.unpack_from("<I", self.d, self.o_type + 4 * i)[0])

    def type_list(self, off):
        if off == 0:
            return []
        n = struct.unpack_from("<I", self.d, off)[0]
        return [self.type(struct.unpack_from("<H", self.d, off + 4 + 2 * k)[0]) for k in range(n)]

    def proto(self, i):
        _, ret, params = struct.unpack_from("<III", self.d, self.o_proto + 12 * i)
        return "(" + "".join(self.type_list(params)) + ")" + self.type(ret)

    def field_ref(self, i):
        c, t, n = struct.unpack_from("<HHI", self.d, self.o_field + 8 * i)
        return self.type(c), self.string(n), self.type(t)

    def method_ref(self, i):
        c, p, n = struct.unpack_from("<HHI", self.d, self.o_meth + 8 * i)
        return self.type(c), self.string(n), self.proto(p)

    def class_defs(self):
        for k in range(self.n_cls):
            off = self.o_cls + 32 * k
            cls, _, sup, ifaces, _, _, data_off, _ = struct.unpack_from("<8I", self.d, off)
            yield self.type(cls), (self, sup, ifaces, data_off)

    def members(self, sup, ifaces, data_off):
        superclass = None if sup == NO_INDEX else self.type(sup)
        interfaces = self.type_list(ifaces)
        fields, methods = set(), set()
        if data_off:
            off = data_off
            sf, off = uleb(self.d, off)
            inf, off = uleb(self.d, off)
            dm, off = uleb(self.d, off)
            vm, off = uleb(self.d, off)
            for count in (sf, inf):
                idx = 0
                for _ in range(count):
                    diff, off = uleb(self.d, off)
                    _, off = uleb(self.d, off)
                    idx += diff
                    _, name, typ = self.field_ref(idx)
                    fields.add((name, typ))
            for count in (dm, vm):
                idx = 0
                for _ in range(count):
                    diff, off = uleb(self.d, off)
                    _, off = uleb(self.d, off)
                    _, off = uleb(self.d, off)
                    idx += diff
                    _, name, proto = self.method_ref(idx)
                    methods.add((name, proto))
        return superclass, interfaces, fields, methods


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("apk")
    ap.add_argument("--payload-only", action="store_true",
                    help="check references made by the payload dex only")
    args = ap.parse_args()

    z = zipfile.ZipFile(args.apk)
    dexes, mod = [], []
    for n in z.namelist():
        if not n.endswith(".dex"):
            continue
        dx = Dex(n, z.read(n))
        dexes.append(dx)
        if n == PAYLOAD_ENTRY:
            mod.append(dx)
        elif not args.payload_only and (STABLE_MARKER in dx.d or any(m in dx.d for m in SHIM_MARKERS)):
            mod.append(dx)

    # Class lookup order: like the app classloader, the module (payload) is
    # prepended, then classes.dex, classes2.dex, ... First definition wins.
    def order(dx):
        if dx.name == PAYLOAD_ENTRY:
            return -1
        num = dx.name[len("classes"):-len(".dex")]
        return int(num) if num else 1
    defs = {}
    for dx in sorted(dexes, key=order):
        for cls, entry in dx.class_defs():
            defs.setdefault(cls, entry)

    cache = {}

    def info(cls):
        if cls not in cache:
            e = defs.get(cls)
            cache[cls] = None if e is None else e[0].members(*e[1:])
        return cache[cls]

    def find(cls, kind, key, seen):
        """True/False when decidable, None when the hierarchy leaves the APK."""
        if cls in seen:
            return False
        seen.add(cls)
        inf = info(cls)
        if inf is None:
            return None
        sup, ifaces, fields, methods = inf
        if key in (fields if kind == "F" else methods):
            return True
        unknown = False
        for parent in ([sup] if sup else []) + ifaces:
            r = find(parent, kind, key, seen)
            if r:
                return True
            if r is None:
                unknown = True
        return None if unknown else False

    problems = collections.defaultdict(set)
    checked = 0
    for dx in mod:
        for i in range(dx.n_type):
            t = dx.type(i)
            base = t.lstrip("[")
            if base.startswith("L") and base.startswith(MOD_NAMESPACES) and base not in defs:
                problems[(dx.name, "missing class")].add(base)
        for kind, count, ref in (("M", dx.n_meth, dx.method_ref), ("F", dx.n_field, dx.field_ref)):
            for i in range(count):
                cls, name, sig = ref(i)
                if cls.startswith("["):
                    continue
                checked += 1
                if cls not in defs:
                    if cls.startswith(MOD_NAMESPACES):
                        problems[(dx.name, "missing class")].add(cls)
                    continue
                if find(cls, kind, (name, sig), set()) is False:
                    what = "missing method" if kind == "M" else "missing field"
                    problems[(dx.name, what)].add(f"{cls}->{name}{sig if kind == 'M' else ':' + sig}")

    total = sum(len(v) for v in problems.values())
    print(f"dex files: {len(dexes)}, mod dexes: {[d.name for d in mod]}, "
          f"classes: {len(defs)}, member refs checked: {checked}")
    for (dex_name, what), items in sorted(problems.items()):
        print(f"\n{dex_name}: {what} ({len(items)})")
        for it in sorted(items):
            print(f"  {it}")
    print(f"\nunresolved: {total}")
    return 1 if total else 0


if __name__ == "__main__":
    sys.exit(main())
