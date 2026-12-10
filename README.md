<p align="center"><img src="docs/icon.png" width="128" alt="PDF Merger"></p>

<h1 align="center">Simple PDF Merger</h1>

<p align="center"><b>Merge PDF files on Android – sorted, with bookmarks, fully offline</b><br>Folder or file selection · bookmarks from file names · background processing · 11 interface languages</p>

<p align="center">
  <img src="https://img.shields.io/badge/License-Apache--2.0-blue" alt="License Apache-2.0">
  <img src="https://img.shields.io/badge/Android-10%2B-3DDC84" alt="Android 10+">
  <img src="https://img.shields.io/badge/Version-5.0-brightgreen" alt="Version 5.0">
  <img src="https://img.shields.io/badge/Offline-100%25-087F83" alt="Offline">
</p>

<p align="center"><b>English</b> · <a href="README.de.md">Deutsch</a> · <a href="README.fr.md">Français</a> · <a href="README.ru.md">Русский</a> · <a href="README.zh.md">中文</a> · <a href="README.hi.md">हिन्दी</a></p>

---

Simple PDF Merger combines several PDF files into one PDF on your Android phone. The files are sorted alphabetically by file name, and each of them can get its own bookmark in the new document, named after the original file. Everything happens on the device: the app has no internet permission and uploads nothing.

On the phone the app is called **PDF Merger**.

<p align="center">
  <img src="docs/screenshots/en/1-language.png" width="190" alt="Language selection on first start">
  <img src="docs/screenshots/en/2-main.png" width="190" alt="Main screen">
  <img src="docs/screenshots/en/3-progress.png" width="190" alt="Progress">
  <img src="docs/screenshots/en/4-settings.png" width="190" alt="Settings">
</p>
<p align="center"><sub>Language selection on first start · Main screen · Progress · Settings</sub></p>

## Features

- **Folder or files:** pick a folder (subfolders included) or individual PDFs. Further selections are added to the list; duplicates are skipped.
- **Alphabetical order** by file name.
- **Bookmarks from file names** (on by default): letters and digits are kept, special characters are removed. When switched off, the result has no outline at all.
- **Output folder** of your choice, kept for next time; otherwise the file goes to Downloads.
- **Progress** in percent with elapsed time and estimated time left, also in the notification.
- **Background processing** as a foreground service. Android 15 limits this kind of service to about 6 hours per day; the app then stops cleanly and tells you.
- **Reset, cancel and exit** buttons.
- **11 interface languages:** English, German, Mandarin Chinese (simplified), Hindi, Spanish, French, Arabic, Bengali, Portuguese, Russian and Urdu. Arabic and Urdu are shown right to left.
- **Debug log** that switches itself off (see below).

## Download and installation

1. Open the [latest release](../../releases/latest) and download `PDF-Merger-v5.0.apk`.
2. Optionally compare the file with `SHA256SUMS.txt` from the same release.
3. Open the APK on your phone and allow installation from this source when Android asks.
4. On first start, choose your language. You can change it later under **Settings**.

Requires Android 10 or newer.

## How to use

1. Tap **Choose folder** or **Choose PDFs**.
2. Optionally set an output folder and switch the bookmarks on or off.
3. Tap **Merge PDFs now**. You can leave the app while it works; the progress stays visible in the notification.
4. When it is done, tap **Open last PDF**. The file is called `merged_<date>_<time>.pdf`.

## Debug log

- On during the first 24 hours after installation, afterwards only for a chosen period after each app start (1 minute by default, up to permanently).
- Can be switched on at once from the ⋮ menu or in the settings; it then stays on until you switch it off.
- A merge that starts while logging is on is logged until it ends.
- One UTF-8 text file per app start and per merge. You can view, export or share it in the app. Files older than 30 days are deleted automatically, at most 100 are kept.
- Logs are written in English, so that bug reports look the same in every language.

## Privacy

- No internet permission, no ads, no tracking, no account.
- PDFs are opened through Android's own file picker and processed only on the device.
- Logs contain file names, steps, times, the device model and errors – never PDF contents – and stay on the device unless you share them.

## Build from source

Requirements: JDK 17 or newer, Android SDK Platform 35 and Build Tools 35.0.0. The project uses Gradle 8.7 (wrapper), Android Gradle Plugin 8.6.1 and PDFBox-Android 2.0.27.0.

```sh
./gradlew assembleRelease
```

This creates an unsigned APK in `app/build/outputs/apk/release/`. To sign it, pass a folder that contains `github-signing.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) and the keystore with `-PsigningDir=/path/to/folder`. Keys are not part of this repository.

## Translations

All interface texts are in `tools/strings_data.py`. After a change, `python3 tools/gen_strings.py app/src/main/res` rewrites every `values*/strings.xml` and checks that the placeholders match.

## License

Apache License 2.0 – see [LICENSE](LICENSE) and [NOTICE](NOTICE). The app uses PDFBox-Android (Apache License 2.0).

---

<sub>This page and the app's translations were created with AI assistance. Corrections are welcome.</sub>
