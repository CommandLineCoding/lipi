#!/usr/bin/env python3
"""Compare two APKs entry by entry.

Two builds of the same source are reproducible when every file inside the APK is byte-identical. The signature is not
part of that: a signed release and an unsigned rebuild differ only in META-INF/ (the v1 signature files) and in the
signing block between the entries and the central directory, which zipfile does not read as an entry. So this compares
the entries and leaves META-INF/ out.

    compare_apks.py first.apk second.apk

Exits 0 when the entries match, 1 when they do not (listing what differs), 2 on bad input.
"""
import hashlib
import sys
import zipfile


def entries(path):
    out = {}
    with zipfile.ZipFile(path) as z:
        for info in z.infolist():
            if info.is_dir() or info.filename.startswith("META-INF/"):
                continue
            data = z.read(info)
            out[info.filename] = (hashlib.sha256(data).hexdigest(), len(data), info.compress_type)
    return out


def main(argv):
    if len(argv) != 3:
        print(__doc__.strip().splitlines()[0] + "\nusage: compare_apks.py first.apk second.apk", file=sys.stderr)
        return 2
    try:
        a, b = entries(argv[1]), entries(argv[2])
    except (OSError, zipfile.BadZipFile) as e:
        print(f"cannot read an APK: {e}", file=sys.stderr)
        return 2

    only_a = sorted(set(a) - set(b))
    only_b = sorted(set(b) - set(a))
    content = sorted(n for n in set(a) & set(b) if a[n][0] != b[n][0])
    method = sorted(n for n in set(a) & set(b) if a[n][0] == b[n][0] and a[n][2] != b[n][2])

    for n in only_a:
        print(f"only in the first:   {n}")
    for n in only_b:
        print(f"only in the second:  {n}")
    for n in content:
        print(f"content differs:     {n}  ({a[n][1]} vs {b[n][1]} bytes)")
    for n in method:
        print(f"stored differently:  {n}")

    if only_a or only_b or content or method:
        print(f"\nNOT reproducible: {len(only_a) + len(only_b) + len(content) + len(method)} of {len(set(a) | set(b))} entries differ.")
        return 1
    print(f"Reproducible: all {len(a)} entries are identical (META-INF/ left out).")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
