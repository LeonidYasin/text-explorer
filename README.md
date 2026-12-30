<div align="center">

# TextExplorer for Android

**Native Android file manager, text/code editor, archive extractor, SAF provider, and built-in terminal with first-class hidden files (`.dotfiles`) support.**

[English](README.md) | [Русский](README.ru.md)

[![Release](https://img.shields.io/github/v/release/LeonidYasin/text-explorer?style=flat-square&logo=github)](https://github.com/LeonidYasin/text-explorer/releases/latest)
[![Android CI](https://img.shields.io/github/actions/workflow/status/LeonidYasin/text-explorer/android-ci.yml?branch=master&style=flat-square&label=CI)](https://github.com/LeonidYasin/text-explorer/actions/workflows/android-ci.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg?style=flat-square)](LICENSE)
[![Platform](https://img.shields.io/badge/Android-8.0%2B%20(API%2026--35)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/LeonidYasin/text-explorer/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose%20M3-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](app/build.gradle.kts)
[![Downloads](https://img.shields.io/github/downloads/LeonidYasin/text-explorer/total?style=flat-square)](https://github.com/LeonidYasin/text-explorer/releases)

[Download Latest APK](https://github.com/LeonidYasin/text-explorer/releases/latest) • [Report Issue](https://github.com/LeonidYasin/text-explorer/issues) • [Russian Docs](README.ru.md)

</div>

---

## Why TextExplorer?

TextExplorer combines a fast Material 3 file manager, developer-friendly text editor, archive viewer, and Android shell terminal in one zero-ads, **no-`INTERNET`-permission** native APK:

- **Hidden Files & Dotfiles First:** `.env`, `.gitignore`, `.config`, `.nomedia` and nested hidden folders are visible by default, badged clearly, and editable everywhere (explorer, archives, search, SAF picker).
- **Zero Network Access (`INTERNET` permission not requested):** 100% offline local operation — your files never leave your device unless you explicitly share them.

## Key Features

### File Explorer & Multi-Window Navigation
- **Browser-Style Tabs & Dual-Pane Split View:** Open multiple tabs (`+`, `×`, *"Open in new tab"*), toggle **2-pane Split-View** (side-by-side in landscape, stacked in portrait), and copy/move effortlessly across tabs or panes.
- **System-Wide Android Integration (`DocumentsProvider` + Picker + Share Target):**
  - Registers **`TextExplorer • Память`** and **`TextExplorer • Закладки`** directly inside Android's system file picker (Chrome, Telegram, Gmail, etc.) with search and thumbnail support.
  - Handles `GET_CONTENT`, `OPEN_DOCUMENT`, `PICK` (single & multi-select), folder viewing (`resource/folder`), and saving shared files/text (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`).
- **Smart Paste Conflict Dialog & Recycle Bin (`.Trash`):**
  - Prompts **Replace / Skip / Rename** (with *"Apply to all remaining"*) whenever destination files already exist.
  - Move files/folders to a reversible **Trash Bin** (`.TextExplorerTrash` with `.nomedia` protection and metadata index) to restore to original locations or delete permanently.
- **Storage Disks & Folder Content Sizes:** Top-level **Disks** view showing total, used, and free space (`StatFs`), background recursive folder size calculation, and sorting folders by actual content size.
- **Filters, Natural Sorting & Recursive Search:** Filters (`All`, `Files only`, `Folders`, `Text files`, `Hidden`), 7 sort modes with natural number ordering, and recursive subfolder search.
- **Thumbnails, Grid Mode & Built-in Image Viewer:** Async `LruCache` thumbnails for photos (EXIF-aware), videos, and APK icons; List/Grid toggle; pinch-to-zoom Image Viewer with `90°` rotation and folder swiping.
- **Clear Bookmarks:** One-tap `★` star toggle in the breadcrumb bar, `"Bookmark"` in every file/folder context menu, bookmark renaming, and recent files history.

### Text & Code Editor
- **Encoding & Line Ending Control:** `UTF-8`, `UTF-8 BOM`, `Windows-1251`, `ISO-8859-1`, `UTF-16 LE/BE`, and `LF` / `CRLF` preservation/conversion.
- **Mobile Developer Ergonomics:** Line numbers aligned with wrapped lines, Undo/Redo stack, case-sensitive Find & Replace, Go-to-Line, quick symbol bar (`{}`, `[]`, `()`, `=`, `/`, `Tab`, etc.), and UI + editor font scaling (`75%–135%`).
- **Safe Script Handling:** Scripts (`.sh`, `.py`, `#!`) open safely in the editor first (no accidental tap execution) with an explicit `▶` run button.

### Archives, APKs & Terminal
- **Native Archive Manager:** Browse folder trees inside `.zip`, `.tar`, `.tar.gz`, `.tgz`, `.gz`, `.apk`, `.jar`; preview text entries without extracting; extract full archives or selected items; compress selections to `.zip`.
- **APK Installer & System Sharing:** Install APKs (`REQUEST_INSTALL_PACKAGES`) and share single or multiple files (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`) via `FileProvider`.
- **Built-in Shell & Termux:** Built-in `/system/bin/sh` + `toybox` terminal in any folder with `stdin`, command history, session state (`cd`, `export`), and `com.termux.RUN_COMMAND` integration.

## Screenshots

<p align="center">
  <img src="screenshots/01_explorer_main.jpg" width="280" alt="TextExplorer File List" />
</p>

## Installation

1. Download the latest APK from **[GitHub Releases](https://github.com/LeonidYasin/text-explorer/releases/latest)**.
2. Install on Android 8.0+ (grant *"All files access"* when prompted to manage shared storage and hidden dotfiles).

## Build from Source

Requires **JDK 17**, **Android SDK (API 35)**, and **Gradle 8.9** (AGP 8.7.3).

```bash
# Run unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug
```

Built APKs are named `text-explorer-v<versionName>-<buildType>.apk` in `app/build/outputs/apk/debug/`.

## Project Structure

- `app/src/main/java/com/textexplorer/app/data/model/` — file, tab, filter, sort, clipboard, trash, and bookmark models
- `app/src/main/java/com/textexplorer/app/data/files/` — `FileRepository`, `FileTypeDetector`, `StorageHelper`, `ThumbnailCache`, `TrashManager`
- `app/src/main/java/com/textexplorer/app/data/archive/` — `ArchiveManager` (`ZIP`, `TAR`, `TAR.GZ`, `GZ`, Zip-Slip protection)
- `app/src/main/java/com/textexplorer/app/data/provider/` — `TextExplorerDocumentsProvider` (Android SAF integration)
- `app/src/main/java/com/textexplorer/app/data/shell/` — `ShellRunner`, `TermuxHelper`
- `app/src/main/java/com/textexplorer/app/ui/` — Jetpack Compose UI (`explorer/`, `editor/`, `archive/`, `terminal/`, `viewer/`, `trash/`, `MainViewModel`)
- `app/src/test/java/com/textexplorer/app/` — JVM unit tests

## License

Licensed under the [MIT License](LICENSE).
