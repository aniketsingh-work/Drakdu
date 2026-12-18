# Drakdu

**Offline-first, zero-upload everyday file utilities** built with Kotlin Multiplatform and Compose Multiplatform for Android, Desktop, and iOS.

Drakdu is designed around two ideas: **strict privacy** and a **calm sanctuary UI**. Core tools work immediately with zero internet access, zero accounts, zero Google Play Services / ML Kit, zero cloud AI, zero ads, zero telemetry, and zero uploads.

## Brick #1 (Current)

- **Combine PDFs (Merge)** — reorder and merge multiple PDFs into a new file.
- **Split PDF** — extract page ranges (e.g. `1-3, 5, 8-10`) or split into individual single-page PDFs.
- **Make PDF Smaller (Compress)** — two distinct modes:
  - *Keep Text Sharp*: recompresses embedded raster images while keeping vector text and fonts crisp, stripping metadata/thumbnails.
  - *Smaller Scanned Copy / Target KB*: renders page-by-page with bounded binary search over DPI/JPEG quality to meet a target file size.
- **Unlock / Lock PDF** — local password removal and AES-256 encryption. Password `CharArray` buffers are wiped immediately after each job and never logged or persisted.
- **Zero-trace by default** — recent history is OFF by default (optional recent filenames only, capped at 20, one-tap clear).
- **Safe storage & low-end device rules** — temp-file-backed PDF streaming, pre-flight disk check (`2.5 × sum(inputs) + 200 MB`), immediate scratch cleanup after every job plus orphan sweep on launch, startup auto-tiering (`Lite / Balanced / Pro`), and single heavy job queue.
- **Zero network permission** in Brick #1 (`INTERNET` is not requested in `AndroidManifest.xml`).

> Only shipped bricks appear on the Home screen. See [ROADMAP.md](ROADMAP.md) for Brick #1.5 and Bricks #2–#7.

## Privacy & Trust Guarantees

- Zero Google Play Services, ML Kit, Firebase, or downloadable fonts API.
- Zero ads, analytics, crash reporters, or cloud AI endpoints.
- Original files are never overwritten silently — every output saves as a new file.
- Android `allowBackup="false"` with explicit `data_extraction_rules.xml`, and `dependenciesInfo` disabled for F-Droid / reproducible-build friendliness.
- iOS helper marks app data, scratch, and future pack directories with `isExcludedFromBackup = true`.
- Optional heavy packs (starting in Brick #3) will use `GET`-only HTTPS from GitHub Releases with SHA-256 + Ed25519-signed manifests, resumable downloads, Android SD card support, and manual `.pack` import.

## Project Structure

- `composeApp/` — Shared KMP + Compose Multiplatform UI, core domain rules, Calm UI design system, `commonMain` engines/contracts, `androidMain` (`PdfBox-Android`), `desktopMain` (`Apache PDFBox 3.x`), and `iosMain` contracts.
- `androidApp/` — Thin AGP 9 Android application shell (`minSdk 26`, `targetSdk 36`, `ACTION_VIEW`/`ACTION_SEND` for PDFs).
- `iosApp/` — Setup guide for wiring the shared framework into Xcode / macOS CI.
- `ARCHITECTURE.md` — Technical architecture, engine matrix, storage safety, and `.pack` v1 manifest specification.
- `DESIGN_SYSTEM.md` — Calm sanctuary visual tokens, components, typography, motion, and accessibility rules.
- `ROADMAP.md` — Brick-by-brick shipping roadmap and licensing audit.
- `AGENTS.md` & `.agents/skills/calm-compose-ui/SKILL.md` — Guardrails so every brick matches Brick #1.

## Build & Run (Windows / Android + Desktop)

Prerequisites:
- JDK 17–25 (configured via `JAVA_HOME` or Android Studio's JBR).
- Android SDK (`android-37.0` / `build-tools 36.0.0`) configured in `local.properties` (`sdk.dir=...`).

Commands (PowerShell):

```powershell
# Run shared + Desktop PDF engine tests
.\gradlew.bat :composeApp:desktopTest

# Run Desktop app
.\gradlew.bat :composeApp:run

# Build Android debug APK
.\gradlew.bat :androidApp:assembleDebug
```

iOS targets (`iosArm64`, `iosSimulatorArm64`) require macOS + Xcode (or macOS CI) to compile and link native binaries; `iosMain` contracts live in `composeApp/src/iosMain` so the full architecture stays aligned from Day 1.

## Tech & Licensing

Licensed under the **Apache License 2.0** — see [LICENSE](LICENSE).

Key permissive engines used or planned (no AGPL MuPDF):
- Apache PDFBox `3.x` (Desktop) — Apache-2.0
- PdfBox-Android `2.0.27.0` (Android) — Apache-2.0
- Future bricks: Tesseract (Apache-2.0), ONNX Runtime (MIT), whisper.cpp (MIT), OS-native PDFKit / Vision / ImageIO / AVFoundation / Media3 (Apache-2.0 Jetpack), optional separate Desktop FFmpeg binary under its own license notice.

## Status

Branch `feat/brick-1-scaffold` — Brick #1 scaffold & core test suite. Polish and bug fixes come before Brick #1.5 or Brick #2.
