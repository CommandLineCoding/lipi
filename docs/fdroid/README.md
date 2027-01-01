# F-Droid

`in.commandlinecoding.lipi.yml` is the build recipe for [fdroiddata](https://gitlab.com/fdroid/fdroiddata) (#44). F-Droid takes the store text, icon and screenshots from `fastlane/metadata/android` in the commit it builds.

**Check the recipe** in a copy of fdroiddata with the recipe in `metadata/`:

```
fdroid lint in.commandlinecoding.lipi
fdroid rewritemeta in.commandlinecoding.lipi      # should change nothing
fdroid scanner --exit-code in.commandlinecoding.lipi:<versionCode>
fdroid build in.commandlinecoding.lipi:<versionCode>
python3 android/tools/compare_apks.py unsigned/in.commandlinecoding.lipi_<versionCode>.apk lipi-vX.Y.Z-android.apk
```

The last line must report identical contents, since the recipe ships the developer-signed APK (`Binaries`).

**Screenshots** come from a debug build on an emulator (1080 × 2400), never from real documents:

- `adb shell am start -n in.commandlinecoding.lipi/.MainActivity --ez seed_demo true` fills an empty library with drawn sample documents.
- The Adjust and Enhance screens use a generated photo of a sample page, added with Choose photos.
- The status bar is set with the System UI demo mode (clock 9:41, full battery, no notifications).
