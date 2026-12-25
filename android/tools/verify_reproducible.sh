#!/usr/bin/env bash
# Build the release APK twice from a clean state and check that the two are identical, entry by entry.
#
#   android/tools/verify_reproducible.sh
#
# Run it from a clean checkout of the tag you want to check (git status should show nothing). It needs the same
# toolchain the release workflow uses: JDK 21, the pinned NDK and CMake (see docs/RELEASING.md). Each build is a cold
# native build, so expect two builds' worth of time. The APKs are left in the output directory for inspection.
set -euo pipefail

# The comparison is of unsigned builds, so leave the signing key out even if it is set in this shell.
unset LIPI_KEYSTORE

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
out="${1:-$root/build/reproducible}"
mkdir -p "$out"
cd "$root"

if [ -n "$(git status --porcelain --untracked-files=no)" ]; then
  echo "warning: the working tree has uncommitted changes; the result only describes this working tree." >&2
fi

build() {
  # No Gradle build cache and no daemon, so nothing from the first build can be reused by the second.
  ./gradlew --no-daemon --no-build-cache --console=plain clean assembleRelease
  cp app/build/outputs/apk/release/app-release-unsigned.apk "$out/$1.apk"
}

echo "== build 1 =="; build first
echo "== build 2 =="; build second

echo
sha256sum "$out/first.apk" "$out/second.apk"
python3 tools/compare_apks.py "$out/first.apk" "$out/second.apk"
