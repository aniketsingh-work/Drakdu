<div align="center">

<img src="assets/brand/drakdu-banner.svg" alt="Drakdu — Calm, offline-first file tools" width="100%" />

<br />

[![CI](https://github.com/aniketsingh-work/Drakdu/actions/workflows/ci.yml/badge.svg)](https://github.com/aniketsingh-work/Drakdu/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache--2.0-1A5A64?style=flat-square)](LICENSE)
[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin_Multiplatform-2.4.21-1F6671?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/multiplatform/)
[![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-1.12.2-285678?style=flat-square)](https://www.jetbrains.com/compose-multiplatform/)
[![Internet Permission](https://img.shields.io/badge/Android_INTERNET_Perm-None_(Brick_1)-23664E?style=flat-square)](androidApp/src/main/AndroidManifest.xml)

**Private, calm, everyday file utilities that run 100% on your device.**  
No uploads · No accounts · No Google Play Services · No ML Kit · No ads · No telemetry

[Features](#what-works-today--brick-1) · [Screenshot](#preview) · [Why Drakdu](#why-drakdu) · [Roadmap](#7-brick-roadmap) · [Run Locally](#quick-start) · [Contribute](#contributing)

</div>

---

## Preview

<div align="center">
  <img src="assets/screenshots/desktop-home-dark.png" alt="Drakdu Desktop Home screen — Calm Sanctuary v2 Dark Mode" width="880" />
  <p><sub>Actual Desktop app (Windows, Dark Mode) — adaptive 2×2 bento grid, offline-bundled Plus Jakarta Sans, native file pickers, and PDF drag-and-drop.</sub></p>
</div>

---

## Why Drakdu?

Most "free" PDF and media tools ask you to upload private invoices, IDs, or family photos to someone else's cloud — or ship trackers, ads, and nagging subscriptions. Drakdu is built to be the opposite: **quiet, trustworthy, open-source tools you can run in airplane mode.**

| | Typical online / ad-funded tools | **Drakdu (Brick #1)** |
|---|---|---|
| **Where files are processed** | Remote cloud servers | **100% locally on your device** |
| **Network permission** | Always online | **None declared** (`INTERNET` absent) |
| **Google SDKs / ML Kit / Ads** | Often bundled | **Zero** |
| **Original file safety** | Easy to overwrite or lose track | **Always saves as a new file** |
| **Passwords** | Uploaded or stored | **`CharArray` wiped immediately in `finally`** |
| **Low-RAM phones** | Crashes or eats RAM | **Temp-file streaming, `2.5× + 200 MB` pre-flight, auto-tiering** |
| **License** | Proprietary / AGPL | **Apache-2.0** (no AGPL MuPDF) |

---

## What Works Today — Brick #1

Drakdu ships **brick by brick**: polish and fix bugs on the active brick before starting the next. Home shows **only shipped tools** — zero "Coming soon" clutter.

- **Combine PDFs** — pick multiple PDFs (or drag & drop), reorder cleanly, and merge via temp-file-backed streaming.
- **Split PDF** — extract selected pages into one PDF, split by ranges (`1-3, 5, 8-10`), or export every page individually.
- **Make PDF smaller** — two honest compression styles:
  - *Keep Text Sharp*: recompresses embedded raster photos while keeping vector text and fonts crisp (safely skips `/SMask` / alpha & CMYK images).
  - *Smaller Scanned Copy / Target KB*: page-by-page rendering with bounded binary search to hit a target file size.
- **Unlock or lock PDF** — remove a known password or apply **AES-256** encryption locally. Password buffers are zeroed immediately after each job.
- **Calm Sanctuary v2 UI** — Follow System / Light / Dark modes, offline-bundled **Plus Jakarta Sans** (`SIL-OFL-1.1`), `>= 48dp` touch targets, RTL-safe layouts, reduced-motion respect, and 100% localized `composeResources` strings.
- **Zero-trace by default** — recent history is **OFF** by default (opt-in stores *filename + tool + timestamp only*, capped at 20). Android disables backups (`allowBackup="false"` + `data_extraction_rules.xml`), and iOS marks scratch/pack dirs `isExcludedFromBackup = true`.

---

## 7-Brick Roadmap

Core tools always work immediately offline. When optional heavy packs arrive in Brick #3, they will be **user-triggered HTTPS `GET`-only** downloads from GitHub Releases with **SHA-256 + Ed25519** signed manifests, resumable transfers, Android SD card support, and manual `.pack` import.

| Brick | Scope | Permissive Engines | Status |
|---|---|---|---|
| **#1** | PDF Merge, Split, Compress (2 modes + Target KB), Unlock/Lock (AES-256) | Apache PDFBox `3.0.8` · PdfBox-Android `2.0.27.0` · PDFKit contract | **Active (scaffolded & tested)** |
| **#1.5** | PDF polish, true redaction, annotations, optional OS-native App Lock | Same + AndroidX Biometric (`Apache-2.0`) | Planned |
| **#2** | Image → PDF & best-effort `.docx` → PDF | Streaming OOXML XML + PDF engines | Planned |
| **#3** | Offline OCR + Signed Pack Manager v1 + Android `:worker` isolation | Tesseract (`Apache-2.0`) / ONNX Runtime (`MIT`) | Planned |
| **#4** | Photo Compress & Resize (exact KB mode for forms/IDs) | OS-native `Bitmap` / `ImageIO` | Planned |
| **#5** | Background Removal & Basic Cleanup | Apple Vision (`iOS 17+`) / quantized ONNX (`MIT`*) | Planned |
| **#6** | Audio / Video Trim & Convert (stream-copy first) | Media3 (`Apache-2.0`) · AVFoundation · optional external Desktop FFmpeg | Planned |
| **#7** | On-Device Speech-to-Text | Quantized `whisper.cpp` (`MIT`) | Planned |

<sub>*Individual ML checkpoint licenses will be verified before hosting any downloadable pack. Full details in [ROADMAP.md](ROADMAP.md).</sub>

---

## Platform Status

| Platform | Engine | Status |
|---|---|---|
| **Desktop (JVM)** | Apache PDFBox `3.0.8` · native `FileDialog` · drag & drop | Builds, passes 20/20 tests, visually checked on Windows |
| **Android** (`minSdk 26`) | PdfBox-Android `2.0.27.0` · `PdfRenderer` · `ACTION_VIEW` / `SEND` | Debug APK builds cleanly (**20.27 MB**, zero `INTERNET` perm) |
| **iOS** (`15.0+`) | `PDFKit` contract + `NSURLIsExcludedFromBackupKey` helper | Needs macOS / Xcode CI to compile & finish `IosPdfEngine` |

---

## Quick Start

**Prerequisites:** JDK 17–25 (CI uses JDK 21) and Android SDK (`android-37.0` / `build-tools 36.0.0`) configured in `local.properties` (`sdk.dir=...`).

```powershell
# Run shared unit tests + real Desktop PDF round-trip tests
.\gradlew.bat :composeApp:desktopTest

# Launch the Desktop app
.\gradlew.bat :composeApp:run

# Build Android debug APK (F-Droid-friendly, dependenciesInfo stripped)
.\gradlew.bat :androidApp:assembleDebug
```

<sub>On macOS / Linux, replace `.\gradlew.bat` with `./gradlew`.</sub>

---

## Project Docs & Architecture

- [ARCHITECTURE.md](ARCHITECTURE.md) — module layout, storage & low-RAM rules, `.pack` v1 manifest spec, `:worker` isolation plan
- [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) — Calm Sanctuary v2 tokens, typography, adaptive bento grid, and accessibility rules
- [ROADMAP.md](ROADMAP.md) — brick-by-brick milestones, exit checklists, and licensing watchlist
- [AGENTS.md](AGENTS.md) & [.agents/skills/calm-compose-ui/SKILL.md](.agents/skills/calm-compose-ui/SKILL.md) — guardrails so every future brick matches Brick #1
- [SECURITY.md](SECURITY.md) — privacy guarantees & vulnerability reporting

---

## Contributing

Star the repo to follow along, or jump in with what helps Brick #1 most right now:

- **Test on a low-RAM Android phone** and open a [Bug report](.github/ISSUE_TEMPLATE/bug_report.yml)
- **Contribute anonymized edge-case PDFs** (scans, `/SMask` alpha, CMYK, rotated pages)
- **Help finish `IosPdfEngine.kt`** on macOS / Xcode
- **Add translations** under `composeApp/src/commonMain/composeResources/`

See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) to get started.

---

## License

Drakdu is licensed under the **Apache License 2.0** — see [LICENSE](LICENSE).  
Bundled typography: **Plus Jakarta Sans** under the **SIL Open Font License 1.1** (`composeApp/src/commonMain/composeResources/font/OFL.txt`).  
Visual system grounded with open-source **MIT** `ui-ux-pro-max-skill` patterns.
