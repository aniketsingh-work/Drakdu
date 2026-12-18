# Drakdu Roadmap

Shipping philosophy: **Brick by brick.** Polish UX, fix bugs, and tighten edge-case tests on the current brick before starting the next. Only shipped bricks appear on the Home screen.

## Brick Matrix

| Brick | Scope | Primary Engines (Permissive Only) | Packs | Status |
|---|---|---|---|---|
| **Brick #1** | PDF Merge, Split, Compress (*Keep Text Sharp* & *Smaller Scanned Copy / Target KB*), Local Unlock / Lock (AES-256), Calm UI Kit, Pre-flight + Scratch Wipe + Auto-Tier + Zero-Trace History | `Apache PDFBox 3.0.8` (Desktop), `PdfBox-Android 2.0.27.0` (Android), `PDFKit` contract (`iosMain`) | None (zero `INTERNET` perm) | **In progress (scaffold)** |
| **Brick #1.5** | PDF polish pass, redaction (true content-stream removal, not black overlay boxes), basic annotations, optional OS-native App Lock (`androidx.biometric` / `LocalAuthentication`), golden PDF regression suite expansion | Same PDF engines + AndroidX Biometric (Apache-2.0) | None | Planned |
| **Brick #2** | Format conversions: Image → PDF (lossless/compressed layouts), best-effort `.docx` → PDF (*honest UI copy: "Best-effort offline layout"*) | Streaming OOXML zip/XML parser + PDFBox / PDFKit | None | Planned |
| **Brick #3** | Offline OCR + **Offline Pack Manager v1** (`GET`-only HTTPS, SHA-256 + Ed25519 manifest, `Range` resume, SD card option, `isExcludedFromBackup`, manual `.pack` import, Android `:worker` process isolation) | `Tesseract` (Apache-2.0) / optional `ONNX Runtime` (MIT) | Per-language optional packs | Planned |
| **Brick #4** | Photo Compression & Resizing (exact KB target mode for forms & IDs, EXIF stripping option) | OS-native `Bitmap` / `ImageIO` / JVM image pipeline | None | Planned |
| **Brick #5** | Background Removal & Basic Cleanup | Apple Vision (`@available(iOS 17, *)`) + quantized `ONNX Runtime` (MIT) | Optional segmentation pack (checkpoint license audited first!) | Planned |
| **Brick #6** | Audio/Video Trim & Convert (lossless stream-copy first) | `androidx.media3` (Apache-2.0, no cast/ima), `AVFoundation`, optional separate Desktop FFmpeg binary (LGPL + license notice) | Optional Desktop FFmpeg external binary | Planned |
| **Brick #7** | On-Device Speech-to-Text | Quantized `whisper.cpp` (MIT) | Optional quantized model packs | Planned |

## Brick #1 Exit Checklist (Before Brick #1.5 / #2)

- [ ] Desktop & Android builds succeed cleanly with zero warnings about unused/Play Services deps.
- [ ] All `commonTest` and `desktopTest` suites pass (including real PDF round-trips).
- [ ] Golden test PDFs verified: text+photo, alpha PNG (`/SMask`), scanned multipage, rotated pages, password-protected (AES-256).
- [ ] Manual check on a low-RAM / mid-range Android phone: `ACTION_VIEW`/`ACTION_SEND` intake, large PDF pre-flight denial, mid-job cancel + scratch cleanup, Dark & Light modes, large font scale, reduced motion.
- [ ] iOS `PDFKit` implementation completed on macOS / GitHub Actions macOS runner.
- [ ] Desktop installers (`.msi` / `.dmg` / `.AppImage`) and GitHub Actions CI configured once Brick #1 is green locally.

## Licensing Watchlist

- Avoid AGPL (`MuPDF`, `iText` AGPL) and GPL-tainted binaries inside the main app.
- Verify individual **ML model checkpoint licenses** before hosting any Brick #3 / #5 / #7 pack (some popular segmentation weights are CC-BY-NC).
- Keep Desktop FFmpeg strictly optional and separately fetched under its own license notice (prefer LGPL build with source link).
- Verify no transitive `com.google.android.gms:*` or Firebase artifacts appear in Gradle dependency reports.
