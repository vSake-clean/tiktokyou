#!/usr/bin/env python3
"""Build the replacement libttmod.so (native/ttmod) for arm64-v8a.

The proprietary libttmod.so bundles an LSPlant that cannot initialise on newer ART mainline
builds, so no hook fires there. native/ttmod wraps it: the original ships as libttmod_orig.so and
keeps serving its other natives, while the hook natives run on a current LSPlant.

Needs the Android NDK (ANDROID_NDK_HOME, or the newest ndk/<version> under the SDK), CMake 3.28+
with Ninja (the SDK cmake/<version> package, or cmake/ninja on PATH) and a checkout of
https://github.com/JingMatrix/LSPlant with submodules (--lsplant, default native/third_party/LSPlant).
When the default checkout is missing it is cloned (network) and pinned to LSPLANT_COMMIT.

Usage: python3 tools/build_native.py [--lsplant DIR] [--out build/native] [--abi arm64-v8a]
Output: <out>/<abi>/libttmod.so
"""
import argparse
import os
import pathlib
import shutil
import subprocess
import sys

PROJECT = pathlib.Path(__file__).resolve().parent.parent
sys.path.insert(0, str(PROJECT / "tools"))
import env  # noqa: E402


def sdk_root() -> pathlib.Path | None:
    for key in ("ANDROID_HOME", "ANDROID_SDK_ROOT"):
        value = os.environ.get(key)
        if value and pathlib.Path(value).is_dir():
            return pathlib.Path(value)
    guess = getattr(env, "android_sdk", None)
    if callable(guess):
        found = guess()
        if found:
            return pathlib.Path(found)
    default = pathlib.Path.home() / "Android" / "Sdk"
    return default if default.is_dir() else None


def newest(directory: pathlib.Path) -> pathlib.Path | None:
    if not directory.is_dir():
        return None
    versions = sorted((p for p in directory.iterdir() if p.is_dir()),
                      key=lambda p: [int(x) if x.isdigit() else x for x in p.name.split(".")])
    return versions[-1] if versions else None


def find_ndk(sdk: pathlib.Path | None) -> pathlib.Path | None:
    value = os.environ.get("ANDROID_NDK_HOME") or os.environ.get("ANDROID_NDK_ROOT")
    if value and pathlib.Path(value).is_dir():
        return pathlib.Path(value)
    return newest(sdk / "ndk") if sdk else None


def find_cmake(sdk: pathlib.Path | None) -> tuple[str, str]:
    cmake_dir = newest(sdk / "cmake") if sdk else None
    if cmake_dir and (cmake_dir / "bin" / "cmake").is_file():
        return str(cmake_dir / "bin" / "cmake"), str(cmake_dir / "bin" / "ninja")
    cmake, ninja = shutil.which("cmake"), shutil.which("ninja")
    if not cmake or not ninja:
        raise SystemExit("ERROR: CMake 3.28+ and Ninja not found (install the SDK cmake package)")
    return cmake, ninja


LSPLANT_URL = "https://github.com/JingMatrix/LSPlant.git"
LSPLANT_COMMIT = "2d22a122fbd061b57501c678908d57f2616b5e0d"  # 2026-11-30, supports API 21-37
DEFAULT_LSPLANT = PROJECT / "native" / "third_party" / "LSPlant"


def fetch_lsplant(dest: pathlib.Path) -> None:
    print(f"cloning {LSPLANT_URL} @ {LSPLANT_COMMIT[:12]} into {dest}")
    dest.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(["git", "clone", LSPLANT_URL, str(dest)], check=True)
    subprocess.run(["git", "-C", str(dest), "checkout", "--detach", LSPLANT_COMMIT], check=True)
    subprocess.run(["git", "-C", str(dest), "submodule", "update", "--init", "--recursive"],
                   check=True)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--lsplant", type=pathlib.Path, default=DEFAULT_LSPLANT)
    ap.add_argument("--out", type=pathlib.Path, default=PROJECT / "build" / "native")
    ap.add_argument("--abi", default="arm64-v8a")
    ap.add_argument("--platform", default="android-23")
    args = ap.parse_args()

    lsplant = args.lsplant.resolve()
    if lsplant == DEFAULT_LSPLANT.resolve() and not lsplant.exists():
        fetch_lsplant(lsplant)
    if not (lsplant / "lsplant" / "src" / "main" / "jni" / "external" / "dex_builder"
            / "CMakeLists.txt").is_file():
        print(f"ERROR: no LSPlant checkout with submodules at {lsplant}\n"
              "  git clone --recurse-submodules https://github.com/JingMatrix/LSPlant.git "
              f"{lsplant}")
        return 1
    sdk = sdk_root()
    ndk = find_ndk(sdk)
    if ndk is None:
        print("ERROR: Android NDK not found (set ANDROID_NDK_HOME or install ndk/<version>)")
        return 1
    cmake, ninja = find_cmake(sdk)

    build_dir = args.out / "cmake" / args.abi
    out_dir = args.out / args.abi
    out_dir.mkdir(parents=True, exist_ok=True)
    configure = [
        cmake, "-G", "Ninja", "-S", str(PROJECT / "native" / "ttmod"), "-B", str(build_dir),
        f"-DCMAKE_MAKE_PROGRAM={ninja}",
        f"-DCMAKE_TOOLCHAIN_FILE={ndk / 'build' / 'cmake' / 'android.toolchain.cmake'}",
        f"-DANDROID_ABI={args.abi}",
        f"-DANDROID_PLATFORM={args.platform}",
        "-DANDROID_STL=c++_static",
        "-DCMAKE_BUILD_TYPE=Release",
        f"-DLSPLANT_DIR={lsplant}",
    ]
    print(f"NDK: {ndk}\nCMake: {cmake}\nLSPlant: {lsplant}")
    subprocess.run(configure, check=True)
    subprocess.run([cmake, "--build", str(build_dir), "--target", "ttmod"], check=True)
    built = build_dir / "libttmod.so"
    shutil.copy2(built, out_dir / "libttmod.so")
    print(f"built {out_dir / 'libttmod.so'} ({(out_dir / 'libttmod.so').stat().st_size} bytes)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
