## Install

Download the `.apk` below, open it on your phone and allow installs from your browser or file manager when asked. The app asks for the camera only and never connects to the internet.

Check the download: `sha256sum -c lipi-*-android.apk.sha256`. The command line tool for Linux is the `.tar.gz` (same check with its `.sha256`).

## Changes

The first release of the Android app.

- **Scan:** a live outline of the page from an on-device detector, auto-capture when the page is held steady (can be turned off), the torch, and hints when the picture is too dark or blurry. Photos can also be added from the gallery.
- **Adjust and clean up:** drag the corners or let the detector place them, then pick a filter (Auto removes shadows, B&W, Gray, Color), set brightness and contrast, rotate and crop.
- **Save and share:** export as PDF or JPG at three quality levels. Saved documents stay in the Library, where they can be opened, renamed, shared, exported again and deleted.
- **Private:** no network permission, no account, ads or trackers. Light and dark theme.
- **Reproducible:** the release workflow rebuilds the app on a second machine and checks both builds are identical before publishing.

Text recognition (OCR) for Bengali and Hindi is planned for v0.2.0.
