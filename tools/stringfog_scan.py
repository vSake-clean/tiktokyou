#!/usr/bin/env python3
"""List the StringFog-encrypted string literals in the Java sources, decrypted.

The recovered payload hides many literals (URLs, branding, log text) behind
com.vapro.vae.stringfog: calls look like X.a("<base64>", "<key>", "aes", ...) or
StringFogRuntime.decrypt("<base64>", "<key>", "xor"). A plain grep therefore misses
them. This prints one line per call: path:line: decrypted text.

Usage: python3 tools/stringfog_scan.py [src] [--grep REGEX]
       python3 tools/stringfog_scan.py --replace OLD NEW [src]
--replace re-encrypts, in place, every literal whose decrypted text contains OLD, with OLD
replaced by NEW (same key and algorithm), so a hidden string can be edited without touching
the surrounding call.
"""
import os
import argparse
import base64
import hashlib
import pathlib
import re
import sys

from cryptography.hazmat.primitives import padding
from cryptography.hazmat.primitives.ciphers import Cipher, algorithms, modes

CALL = re.compile(r'"([A-Za-z0-9+/=]{8,})",\s*"([^"\\]*)",\s*"(aes|xor)"')


def aes(data: bytes, key: bytes) -> bytes:
    k = hashlib.sha256(key).digest()[:16]
    dec = Cipher(algorithms.AES(k), modes.CBC(data[:16])).decryptor()
    raw = dec.update(data[16:]) + dec.finalize()
    unpad = padding.PKCS7(128).unpadder()
    return unpad.update(raw) + unpad.finalize()


def xor(data: bytes, key: bytes) -> bytes:
    return bytes(b ^ key[i % len(key)] for i, b in enumerate(data)) if key else data


def aes_encrypt(data: bytes, key: bytes) -> bytes:
    k = hashlib.sha256(key).digest()[:16]
    iv = os.urandom(16)
    pad = padding.PKCS7(128).padder()
    enc = Cipher(algorithms.AES(k), modes.CBC(iv)).encryptor()
    return iv + enc.update(pad.update(data) + pad.finalize()) + enc.finalize()


def encrypt(text: str, key: str, algo: str) -> str:
    data = text.encode("utf-8")
    out = aes_encrypt(data, key.encode()) if algo == "aes" else xor(data, key.encode())
    return base64.b64encode(out).decode()


def decrypt(b64: str, key: str, algo: str) -> str:
    data = base64.b64decode(b64)
    out = aes(data, key.encode()) if algo == "aes" else xor(data, key.encode())
    return out.decode("utf-8")


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("root", nargs="?", default="src", type=pathlib.Path)
    ap.add_argument("--grep", help="only print decrypted strings matching this regex (case-insensitive)")
    ap.add_argument("--replace", nargs=2, metavar=("OLD", "NEW"))
    args = ap.parse_args()
    if args.replace:
        old, new = args.replace
        count = 0
        for path in sorted(args.root.rglob("*.java")):
            text = path.read_text(errors="replace")

            def sub(m: re.Match) -> str:
                nonlocal count
                b64, key, algo = m.groups()
                try:
                    plain = decrypt(b64, key, algo)
                except Exception:  # noqa: BLE001
                    return m.group(0)
                if old not in plain:
                    return m.group(0)
                count += 1
                print(f"{path}: {plain!r} -> {plain.replace(old, new)!r}")
                return f'"{encrypt(plain.replace(old, new), key, algo)}", "{key}", "{algo}"'

            updated = CALL.sub(sub, text)
            if updated != text:
                path.write_text(updated)
        print(f"re-encrypted {count} literal(s)")
        return 0
    pattern = re.compile(args.grep, re.I) if args.grep else None
    bad = 0
    for path in sorted(args.root.rglob("*.java")):
        for lineno, line in enumerate(path.read_text(errors="replace").splitlines(), 1):
            for m in CALL.finditer(line):
                try:
                    text = decrypt(*m.groups())
                except Exception as exc:  # noqa: BLE001
                    bad += 1
                    text = f"<undecryptable: {exc}>"
                if pattern and not pattern.search(text):
                    continue
                print(f"{path}:{lineno}: {text!r}")
    if bad:
        print(f"{bad} literal(s) failed to decrypt", file=sys.stderr)
    return 0


if __name__ == "__main__":
    sys.exit(main())
