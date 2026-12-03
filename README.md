# DocScanner (Android Native - Kotlin & Jetpack Compose)

An offline-first document scanner app for Android built with Kotlin, Jetpack Compose, Room, and Google ML Kit Document Scanner + Text Recognition (OCR).

## Features Included
- **Multi-Page Scanning & PDF Export:** Uses Google ML Kit Document Scanner (`16.0.0`) with gallery import, auto edge detection, perspective correction, and PDF output.
- **Local Persistence:** Stores scanned PDFs and cover thumbnails inside app-private storage (`files/scanned_docs`) and indexes metadata in a Room database (`doc_scanner.db`) with schema migration v1 -> v2.
- **Folder / Category Filtering:** Filter scans by folder chips (`All`, `General`, and custom folders) and move documents between folders.
- **In-App PDF Viewer:** Renders PDF pages locally via Android's `PdfRenderer` with a share action and a dialog to inspect/copy recognized OCR text.
- **Offline OCR & Search Snippets:** Runs on-device ML Kit Latin text recognition (`16.0.1`) in the background, supports searching titles and extracted text, and displays match snippets on search results.
- **CSV & JSON Metadata Export:** Exports document metadata and OCR text to CSV or JSON and shares via `FileProvider`.

## Building on GitHub or Android Studio
1. Push this repository to GitHub (or import into Android Studio).
2. If building via GitHub Actions or CLI without a committed `gradle-wrapper.jar`, you can generate or run with Gradle (`gradle wrapper` or `setup-gradle` action in GitHub Actions).
3. Build the debug APK (`./gradlew assembleDebug`).
