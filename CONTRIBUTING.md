# Contributing to TextExplorer

Thank you for your interest in contributing to **TextExplorer**!

## Development Requirements
- **JDK 17**
- **Android SDK** (`compileSdk = 35`, `minSdk = 26`, `targetSdk = 35`)
- **Gradle 8.9** (AGP 8.7.3)

## Local Checks
```bash
# Run unit tests
gradle testDebugUnitTest

# Build debug APK
gradle assembleDebug
```

## Guidelines
- Keep business logic (`FileRepository`, `ArchiveManager`, `TrashManager`, `FileTypeDetector`, `TextEditorEngine`) pure JVM-testable with unit tests in `app/src/test/`.
- Preserve full hidden file (`.dotfiles`) compatibility across file listing, archives, search, trash, and `TextExplorerDocumentsProvider`.
- Keep UI text consistent and responsive in both portrait and landscape/split-pane layouts.
