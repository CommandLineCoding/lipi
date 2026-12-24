#!/usr/bin/env python3
"""List the licence of every dependency of the app and fail on (A)GPL.

    cd android && ./gradlew :app:dependencies --configuration releaseRuntimeClasspath | python3 tools/licence_report.py

Reads Gradle's dependency tree from stdin and looks each coordinate up in the Gradle cache (the .pom files of the
libraries the build has just downloaded), following the parent POM when a library does not name its licence itself.
The project is MIT, so GPL and AGPL libraries are not allowed; LGPL is flagged for a reviewer. A library whose licence
cannot be found is listed as "unknown" and does not fail the check, so that a reviewer looks at it. The report is
printed as a table and, with --out, written to a file (the CI job keeps it as an artifact).
"""
import argparse
import glob
import os
import re
import sys
import xml.etree.ElementTree as ET

COORD = re.compile(r"([A-Za-z0-9_.\-]+):([A-Za-z0-9_.\-]+):([A-Za-z0-9_.\-]+)")
NS = {"m": "http://maven.apache.org/POM/4.0.0"}


def cache_dirs():
    home = os.environ.get("GRADLE_USER_HOME", os.path.expanduser("~/.gradle"))
    return [os.path.join(home, "caches", "modules-2", "files-2.1")]


def find_pom(group, artifact, version):
    for root in cache_dirs():
        hits = glob.glob(os.path.join(root, group, artifact, version, "*", "*.pom"))
        if hits:
            return hits[0]
    return None


def text(node, path):
    found = node.find(path, NS)
    if found is None:
        found = node.find(path.replace("m:", ""))
    return found.text.strip() if found is not None and found.text else None


def licences_of(group, artifact, version, depth=0):
    """Licence names from the POM, or from its parent when it names none."""
    pom = find_pom(group, artifact, version)
    if pom is None or depth > 4:
        return None
    try:
        root = ET.parse(pom).getroot()
    except ET.ParseError:
        return None
    names = []
    for lic in list(root.iter("{http://maven.apache.org/POM/4.0.0}license")) + list(root.iter("license")):
        name = text(lic, "m:name") or text(lic, "name") or text(lic, "m:url") or text(lic, "url")
        if name:
            names.append(name)
    if names:
        return sorted(set(names))
    parent = root.find("m:parent", NS) if root.find("m:parent", NS) is not None else root.find("parent")
    if parent is not None:
        g, a, v = (text(parent, "m:groupId") or text(parent, "groupId"), text(parent, "m:artifactId") or text(parent, "artifactId"),
                   text(parent, "m:version") or text(parent, "version"))
        if g and a and v:
            return licences_of(g, a, v, depth + 1)
    return None


def classify(names):
    joined = " ".join(names).lower()
    if re.search(r"\bagpl\b|affero", joined):
        return "AGPL"
    if re.search(r"\blgpl\b|lesser general", joined):
        return "LGPL"
    if re.search(r"\bgpl\b|general public license", joined):
        return "GPL"
    return "ok"


def main():
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--out", help="also write the table to this file")
    args = ap.parse_args()
    seen = set()
    for line in sys.stdin:
        if not re.match(r"^[|+\\ -]*[+\\]--- ", line):
            continue
        m = COORD.search(line.split("--- ", 1)[1])
        if m:
            g, a, v = m.groups()
            if "->" in line:  # resolved to a different version than requested: the last number after the arrow
                after = line.split("->", 1)[1].strip().split()[0]
                v = after
            seen.add((g, a, v))
    if not seen:
        sys.exit("no dependencies found in the input; was the right Gradle configuration used?")
    rows, bad, review, unknown = [], [], [], []
    for g, a, v in sorted(seen):
        names = licences_of(g, a, v)
        label = "; ".join(names) if names else "unknown"
        kind = classify(names) if names else "unknown"
        rows.append((f"{g}:{a}:{v}", label, kind))
        if kind in ("GPL", "AGPL"):
            bad.append(rows[-1])
        elif kind == "LGPL":
            review.append(rows[-1])
        elif kind == "unknown":
            unknown.append(rows[-1])
    width = max(len(r[0]) for r in rows)
    out = [f"{r[0]:<{width}}  {r[1]}" for r in rows]
    out.append("")
    out.append(f"{len(rows)} dependencies; {len(unknown)} without a licence in their POM; {len(review)} LGPL to review; {len(bad)} (A)GPL")
    report = "\n".join(out)
    print(report)
    if args.out:
        with open(args.out, "w", encoding="utf-8") as f:
            f.write(report + "\n")
    if review:
        print("\nREVIEW (LGPL):", ", ".join(r[0] for r in review))
    if bad:
        print("\nFAIL: GPL or AGPL, not compatible with the MIT licence:", ", ".join(r[0] for r in bad))
        sys.exit(1)


if __name__ == "__main__":
    main()
