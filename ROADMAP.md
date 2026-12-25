# Drakdu Roadmap

Shipping philosophy: **Brick by brick.** Polish UX, fix bugs, and tighten edge-case tests on the current brick before starting the next. Only shipped bricks appear on the Home screen.

## Brick Matrix

| Brick | Scope | Primary Engines (Permissive Only) | Packs | Status |
|---|---|---|---|---|
| **Brick #1** | PDF Merge, Split, Compress (*Keep Text Sharp* & *Smaller Scanned Copy / Target KB*), Rotate, Local Unlock / Lock (AES-256), Extract Text, PDF → Images, Calm UI Kit, Pre-flight + Scratch Wipe + Auto-Tier + Zero-Trace History | `Apache PDFBox 3.0.8` (Desktop), `PdfBox-Android 2.0.27.0` (Android), `PDFKit` contract (`iosMain`) | None (zero `INTERNET` perm) | **Shipped & tested** *(Android & Desktop; iOS pending macOS)* |
| **Brick #1.5** | Per-page Organizer, Watermark, Page Numbers, True Redaction (flattened bitmap + drag-box preview); basic annotations & optional OS-native App Lock (`androidx.biometric` / `LocalAuthentication`) | Same PDF engines + AndroidX Biometric (Apache-2.0) | None | **Core shipped & tested** *(annotations & App Lock planned)* |
| **Brick #2** | Format conversions: Images → PDF (`Fit A4` / `Original`), best-effort `.docx` → PDF (ZIP-bomb & XXE guarded, *honest UI copy*) | OS image pipelines + JDK `ZipInputStream`/XML + PDFBox | None | **Shipped & tested** *(Android & Desktop)* |
| **Brick #4** | Photo Compression & Resizing (exact KB target mode for forms & IDs, EXIF/GPS metadata stripped automatically) | OS-native `Bitmap` / `ImageIO` | None | **Shipped & tested** *(Android & Desktop)* |
| **Suite** | App Library drawer, Knowledge Reader, Notes & Checklist (`.md`/`.txt` I/O), Emergency Card PDF, 8-cat Unit Converter, Calculator, QR (Text/Wi-Fi/vCard 3.0 + PNG export), CSPRNG Text Tools, SHA-256 & Diff, Global Search (`Ctrl+K`) | Pure Kotlin zero-dep | None | **Shipped & tested** |
| **Brick #3** | Offline OCR + **Offline Pack Manager v2** (`GET`-only HTTPS, SHA-256 + Ed25519 manifest, `Range` resume, SD card option, `isExcludedFromBackup`, manual `.pack` import, Android `:worker` process isolation) | `Tesseract` (Apache-2.0) / **Decision `B3`** (JDK Ed25519, updated Bouncy Castle, iOS `CryptoKit`) / optional `ONNX Runtime` (MIT) | Per-language optional packs | **Foundation ready** *(file-backed blob store + mandatory SHA-256 + `PackManifestV2Validator` shipped)* |
| **LAN** | Local Wi-Fi / hotspot File Drop via QR + 1-time PIN | Local socket server + `QrEncoder` | None | **Decision approved (`A1 + Browser QR Mixture`)** *(Desktop ↔ Phone Browser first; optional `A2` flavor later — Android stays zero-`INTERNET`)* |
| **Brick #5** | Background Removal & Basic Cleanup | Apple Vision (`@available(iOS 17, *)`) + quantized `ONNX Runtime` (MIT) | Optional segmentation pack (checkpoint license audited first!) | Planned |
| **Brick #6** | Audio/Video Trim & Convert (lossless stream-copy first) | `androidx.media3` (Apache-2.0, no cast/ima), `AVFoundation`, optional separate Desktop FFmpeg binary (LGPL + license notice) | Optional Desktop FFmpeg external binary | Planned |
| **Brick #7** | On-Device Speech-to-Text & RAM-gated local LLM | Quantized `whisper.cpp` (MIT) | Optional quantized model packs | Planned *(after `:worker` + `.pack` v2 + Lite RAM gating)* |

## Release & QA Checklist (Current Phase)

- [x] Desktop & Android builds succeed with zero Play Services / AGPL / `INTERNET` deps.
- [x] Automated `commonTest` + `desktopTest` + `testAndroidHostTest` suites pass (incl. merge, split, compress, lock/unlock, rotate, extract text, export images, organizer, images→PDF, watermark, page numbers, true redaction, `.docx`→PDF, Emergency Card, Photo Compress).
- [x] GitHub Actions CI runs Desktop tests, Android host tests, Android debug APK, `lintDebug`, merged manifest `INTERNET` check, and macOS `iosMain` compilation.
- [ ] Manual check on a low-RAM / mid-range Android phone: `ACTION_VIEW`/`ACTION_SEND` intake, rotation, large PDF pre-flight denial, mid-job cancel + scratch cleanup, Dark & Light modes, large font scale, reduced motion.
- [ ] Golden PDF edge-case corpus expansion: alpha PNG (`/SMask`), CMYK, scanned multipage, complex `.docx` tables/styles.
- [ ] iOS Xcode wrapper (`iosApp/`), `IosPdfEngine` (`PDFKit`), and `IosPhotoEngine` implementation on macOS.
- [x] Desktop App Library screenshot & `social-preview.png` refreshed (`assets/screenshots/desktop-home-app-library.png`, `assets/brand/social-preview.png`).
- [ ] Additional captures (Dark mode, PDF Studio redaction canvas, Photo Compress) + Desktop installers (`.msi` / `.dmg` / `.deb`).

## Licensing Watchlist

- Avoid AGPL (`MuPDF`, `iText` AGPL) and GPL-tainted binaries inside the main app.
- Verify individual **ML model checkpoint licenses** before hosting any Brick #3 / #5 / #7 pack (some popular segmentation weights are CC-BY-NC).
- Keep Desktop FFmpeg strictly optional and separately fetched under its own license notice (prefer LGPL build with source link).
- Verify no transitive `com.google.android.gms:*` or Firebase artifacts appear in Gradle dependency reports.
