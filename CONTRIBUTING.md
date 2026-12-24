# Contributing to Lipi

Thanks for your interest in Lipi! It's a small, friendly project: a portable C++ core, a few on-device models, and an Android app on top. You don't need to know machine learning to help; most work is ordinary app and systems code.

Ways to help:

- Build a feature or fix a bug from the [issue tracker](https://github.com/CommandLineCoding/lipi/issues)
- Improve the docs ([docs/](docs/), this file, the README)
- Contribute scanned test documents (see [#7](https://github.com/CommandLineCoding/lipi/issues/7))
- Share ideas in [Discussions → Ideas](https://github.com/CommandLineCoding/lipi/discussions/categories/ideas)

## Find something to work on

- **New here?** Start with [`good first issue`](https://github.com/CommandLineCoding/lipi/issues?q=is%3Aissue+is%3Aopen+label%3A%22good+first+issue%22). These are small and well scoped.
- **Done a few PRs?** Try [`help wanted`](https://github.com/CommandLineCoding/lipi/issues?q=is%3Aissue+is%3Aopen+label%3A%22help+wanted%22) or `difficulty: medium`.
- **Want something big?** Issues labelled `difficulty: hard` (models, the OCR pipeline, dewarping) should be discussed in the issue before you write code.
- **Open questions:** issues labelled `decision` need an answer before work can start. Adding your view there is a valuable contribution.
- **What's next for the project:** the [milestones](https://github.com/CommandLineCoding/lipi/milestones) group issues by release.

Labels tell you where the work is (`area: core`, `area: android`, `area: ml`, `area: ocr`, `area: export`, `area: infra`, `area: design`), how soon it is needed (`P0` is the first release, `P1` comes next) and how big it is (`good first issue`, `difficulty: medium`, `difficulty: hard`).

**Claiming an issue:** comment that you'd like to take it, and a maintainer will assign you. If there's no activity for two weeks, we may hand it to someone else. Just comment again if you're still on it. Please work on one issue at a time until your first PR is merged.

## Ground rules

- **No proprietary or network-dependent dependencies.** The app must build for F-Droid: no ML Kit, Firebase, Play Services or closed-source SDKs.
- **Check licenses.** The project is MIT. Do not add (A)GPL-licensed code or dependencies (for example MuPDF, iText or Ultralytics YOLO).
- **Keep the core portable.** Code under `core/` must not depend on Android types.
- **Models need provenance.** Any bundled or downloadable model comes with a model card, a dataset card and its training script.
- **Test data must be redistributable.** Only add images you have the right to publish, and record their source and license in the dataset card.

## Set up

You need Git, CMake 3.20+ and a C++17 compiler. Ninja is optional but faster. For the Android app you also need a full JDK (17 or newer, not just a runtime) and the Android SDK with NDK 28.2 and CMake 3.22.

### Core and CLI

```bash
git clone --recurse-submodules https://github.com/<you>/lipi.git
cd lipi
cmake -S . -B build -G Ninja
cmake --build build
ctest --test-dir build --output-on-failure
./build/cli/lipi-cli scan photo.jpg -o page.png   # try it on a photo
```

To include the learned detector, build ncnn once and point CMake at it:

```bash
git clone --depth 1 --branch 20261020 https://github.com/Tencent/ncnn.git
cmake -S ncnn -B ncnn/build -G Ninja -DCMAKE_BUILD_TYPE=Release -DNCNN_VULKAN=OFF -DNCNN_BUILD_TOOLS=OFF \
  -DNCNN_BUILD_EXAMPLES=OFF -DNCNN_BUILD_BENCHMARK=OFF -DNCNN_BUILD_TESTS=OFF -DNCNN_OPENMP=OFF \
  -DNCNN_SIMPLEOCV=ON -DCMAKE_INSTALL_PREFIX=$PWD/ncnn-install
cmake --build ncnn/build && cmake --install ncnn/build
cmake -S . -B build -G Ninja -DLIPI_WITH_NCNN=ON -DCMAKE_PREFIX_PATH=$PWD/ncnn-install
```

See [cli/README.md](cli/README.md) for the commands and exit codes.

Add `-DLIPI_SANITIZE=ON` (and `-DCMAKE_BUILD_TYPE=Debug`) to build with AddressSanitizer and UndefinedBehaviorSanitizer, as CI does. The core has no third-party dependencies; single-header libraries used by the CLI and tests live in `third_party/` with their licenses.

### App

Open `android/` in Android Studio, or build from the command line (set `sdk.dir` in `android/local.properties`, or `ANDROID_HOME`):

```bash
cd android
./gradlew assembleDebug testDebugUnitTest
python3 tools/check_no_network.py app/build/outputs/apk/debug/app-debug.apk
python3 tools/check_alignment.py app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:dependencies --configuration releaseRuntimeClasspath -q | python3 tools/check_dependencies.py
```

The first build compiles ncnn (the inference engine, a git submodule in `third_party/ncnn`, so clone with `--recurse-submodules` or run `git submodule update --init --depth 1`) and takes several minutes; installing `ccache` makes later clean builds quick. The bundled page-detection model is copied from `models/page-net/` at build time.

The last three lines are the same checks CI runs: the app must not ask for any network permission, its native libraries must be 16 KB page-aligned, and it must not depend on proprietary or incompatible libraries. The Gradle, plugin, NDK and library versions are pinned in `android/gradle/libs.versions.toml` and `android/app/build.gradle.kts`, so builds stay reproducible.

## Where things live

| Path | What's there |
|---|---|
| `core/` | The C++ image pipeline and its C ABI. A good place to start reading |
| `cli/` | The desktop command-line tool built on the core |
| `tests/` | Unit tests for the core and the CLI |
| `android/` | The Kotlin + Compose app: screens, CameraX capture, Room database |
| `ml/` | Training scripts and the evaluation harness |
| `models/` | Model cards, dataset cards and checksums |
| `fastlane/metadata/android/` | Store listing text, screenshots and changelogs for F-Droid |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | How the pieces fit together |
| [docs/CORE_API.md](docs/CORE_API.md) | The C ABI contract of the core library |

## Making a change

1. **Branch from `main`**, named `<issue number>-<short-description>`, e.g. `11-perspective-warp`.
2. **Keep the PR focused** on one issue. Unrelated cleanups go in their own PR.
3. **Write commit messages** as `type(scope): summary`, e.g. `feat(core): add perspective warp`. Types: `feat`, `fix`, `docs`, `chore`, `refactor`, `test`. Scopes: `core`, `cli`, `android`, `ml`, `ocr`, `docs`, `ci`.
4. **Run the checks** for the part you changed:

   ```bash
   # core and CLI
   cmake --build build && ctest --test-dir build --output-on-failure

   # app
   cd android
   ./gradlew lint test
   ```

5. **Open a PR into `main`** and fill in the template. Put `Closes #<issue>` in the description. For UI changes, add screenshots and name the Figma frame you followed.

A maintainer will review it. Small follow-up commits on the same branch are fine; you don't need to squash.

### Core API changes

- Update [docs/CORE_API.md](docs/CORE_API.md) in the same PR.
- Keep the C ABI stable: add functions rather than changing existing signatures.

### Model changes

- Update the model card and dataset card in `models/` in the same PR.
- Report the evaluation numbers (corner error, IoU, latency, size) before and after.

## Questions

Ask in [Discussions → Q&A](https://github.com/CommandLineCoding/lipi/discussions/categories/q-a), or comment on the issue you're working on. No question is too small.

By contributing, you agree that your contributions are licensed under the project's [MIT license](LICENSE), and to follow our [Code of Conduct](CODE_OF_CONDUCT.md).
