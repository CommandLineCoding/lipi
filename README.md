# Lipi

[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg?style=flat-square)](LICENSE)
[![Core](https://github.com/CommandLineCoding/lipi/actions/workflows/core.yaml/badge.svg)](https://github.com/CommandLineCoding/lipi/actions/workflows/core.yaml)
[![Android](https://github.com/CommandLineCoding/lipi/actions/workflows/android.yaml/badge.svg)](https://github.com/CommandLineCoding/lipi/actions/workflows/android.yaml)

Lipi is a free document scanner for Android. It finds a page in a photo, straightens it, evens out the lighting and saves the result as an image or a PDF. Everything runs on the device, and the app does not request the network permission.

## Status

[v0.1.1](https://github.com/CommandLineCoding/lipi/releases/tag/v0.1.1) is the latest release of the Android app (Android 8 or newer, 64-bit), with the command-line tool for Linux. Download the APK from the release page. Text recognition (OCR) for Bengali and Hindi is planned for v0.2.0. See the [milestones](https://github.com/CommandLineCoding/lipi/milestones).

## Checking a download

Release APKs are signed with one key. Its SHA-256 certificate fingerprint is:

```
77:F0:CC:C5:DF:8E:83:AE:86:D0:C2:74:B0:16:EB:C5:D5:CA:EC:A2:6E:F0:DD:69:AE:16:11:1E:B9:E9:12:0F
```

`apksigner verify --print-certs lipi-*.apk` (Android SDK build-tools) prints it. Each release also lists a SHA-256 checksum for every file, and rebuilding the APK from the tag gives the same files inside it, apart from the signature ([docs/RELEASING.md](docs/RELEASING.md)).

## What works today

- Page detection with a small neural network. On held-out real photos the outline overlaps the true page with a median IoU of 0.98. On a Snapdragon 865 a preview frame takes 15 ms with four threads.
- Perspective correction, deskew, shadow removal and the Auto, B&W, Gray and Color filters.
- Multi-page PDF export with Lipi's own PDF writer.

Measurements and limits are in the [model card](models/page-net/MODEL_CARD.md).

## Build and try it

You need CMake 3.20 or newer and a C++17 compiler.

```
cmake -S . -B build -G Ninja
cmake --build build
ctest --test-dir build
./build/cli/lipi-cli scan photo.jpg -o page.png
```

To use the neural detector, build with ncnn as described in [CONTRIBUTING.md](CONTRIBUTING.md) and pass `--model models/page-net/page-net`. The [CLI reference](cli/README.md) lists all commands.

The Android app is built from `android/` with `./gradlew assembleDebug`.

## Repository

| Path | Contents |
|---|---|
| `core/` | Portable C++ library with a C API |
| `cli/` | `lipi-cli` command-line tool |
| `android/` | Kotlin and Compose app |
| `ml/`, `models/` | Training and evaluation code, the model, model and dataset cards |
| `docs/` | [Architecture](docs/ARCHITECTURE.md), [C API](docs/CORE_API.md), [design tokens](docs/DESIGN.md), [roadmap](docs/ROADMAP.md) |

The UI follows this [Figma design](https://www.figma.com/design/7BVcimN4rnR0zgMLh78RXF).

## Contributing

See [CONTRIBUTING.md](CONTRIBUTING.md). Report security issues as described in [SECURITY.md](SECURITY.md).

## License

[MIT](LICENSE). Dependencies licensed under the GPL or AGPL cannot be bundled.
