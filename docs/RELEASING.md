# Releasing

A release is a tag `vX.Y.Z`. Pushing it builds the Linux command line tool and the Android app, checks both, and publishes them with SHA-256 checksums on the GitHub release page ([#45](https://github.com/CommandLineCoding/lipi/issues/45)).

## 1. One-time: the signing key

**Create it once, keep it forever.** Every update of the app must be signed with the same key, so losing it means users cannot upgrade. Keep a copy offline. Never commit it.

```
keytool -genkeypair -v -keystore release.keystore -alias lipi -keyalg RSA -keysize 4096 -validity 10000
```

**Put it in the repository secrets** (the commands read the secret from the terminal or a file, so nothing is pasted anywhere else):

```
base64 -w0 release.keystore | gh secret set LIPI_KEYSTORE_BASE64 -R CommandLineCoding/lipi
gh secret set LIPI_KEYSTORE_PASSWORD -R CommandLineCoding/lipi
gh secret set LIPI_KEY_ALIAS -R CommandLineCoding/lipi
gh secret set LIPI_KEY_PASSWORD -R CommandLineCoding/lipi
```

**Publish the fingerprint** (`keytool -list -v -keystore release.keystore`, the SHA-256 line) in the README so anyone can check that an APK comes from this project.

## 2. Before tagging

- **Bump the versions** together: `versionName` and `versionCode` in `android/app/build.gradle.kts` (`versionCode` must go up with every release), and `project(lipi VERSION ...)` in `CMakeLists.txt` with `LIPI_VERSION_*` in `core/include/lipi/lipi.h`. The workflow stops if a tag does not match them.
- **Write the changes** under "Changes" in `.github/release-notes.md` (GitHub also appends the list of merged pull requests).
- **Check main is green** and the release candidate has run on at least two devices.

## 3. Dry run

Run the *Release* workflow by hand (Actions, Release, Run workflow). It builds and checks everything and keeps the files as workflow artifacts, but publishes nothing. Without the signing secrets it builds an unsigned APK, which cannot be installed, only checked.

## 4. Tag

```
git tag vX.Y.Z
git push upstream vX.Y.Z
```

The workflow refuses to publish an unsigned app. Pre-releases (`v0.2.0-rc1`) are marked as such.

## 5. After

- **Install** the published APK on a phone and open a document, to be sure the signed build works (the release build is shrunk, which can break things a debug build does not).
- **Check** `sha256sum -c` against the attached checksum.

## Reproducible builds

Two builds of the same tag give the same APK, apart from the signature ([#42](https://github.com/CommandLineCoding/lipi/issues/42)). The release workflow checks this on every run: a second job rebuilds the app on a fresh runner with no caches and no key, and `android/tools/compare_apks.py` compares the two entry by entry, leaving out `META-INF/` (the signature). A release is not published if they differ.

**What is pinned:** the Gradle wrapper, every library and plugin version (`android/gradle/libs.versions.toml`, no ranges), the NDK, CMake and build-tools versions, compile and target SDK, the ncnn source (a submodule at a fixed commit), JDK 21 and the runner image (`ubuntu-24.04`). The APK carries no dependency metadata block and no build time.

**Where it is built does not matter.** Release native code is compiled without debug info (`-g0`), because with it clang writes the absolute source path of every OpenMP region into the library. Two builds of the same commit in different directories were checked to give byte-identical unsigned APKs.

**To check a release yourself**, from a clean checkout of the tag with the same toolchain:

```
android/tools/verify_reproducible.sh                                # two clean builds of this checkout, compared
python3 android/tools/compare_apks.py lipi-vX.Y.Z-android.apk \
    android/build/reproducible/first.apk                             # the published APK against your build
```
