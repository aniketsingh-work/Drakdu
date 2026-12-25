<div align="center">

<img src="assets/brand/drakdu-banner.svg" alt="Drakdu — Calm, offline-first file tools" width="100%" />

<br />

[![CI](https://github.com/aniketsingh-work/Drakdu/actions/workflows/ci.yml/badge.svg)](https://github.com/aniketsingh-work/Drakdu/actions/workflows/ci.yml)
[![License](https://img.shields.io/badge/License-Apache--2.0-1A5A64?style=flat-square)](LICENSE)
[![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin_Multiplatform-2.4.21-1F6671?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org/multiplatform/)
[![Compose Multiplatform](https://img.shields.io/badge/Compose_Multiplatform-1.12.2-285678?style=flat-square)](https://www.jetbrains.com/compose-multiplatform/)
[![Internet Permission](https://img.shields.io/badge/Android_INTERNET_Perm-None-23664E?style=flat-square)](androidApp/src/main/AndroidManifest.xml)
[![Tests](https://img.shields.io/badge/Tests-63_Desktop_%7C_44_Android_Host-1A5A64?style=flat-square)](verification-reports/PROJECT_MAP.md)

**Private, calm, everyday offline utilities that run 100% on your device.**  
No uploads · No accounts · No Google Play Services · No ML Kit · No ads · No telemetry

[Features](#what-works-today) · [Preview](#preview) · [Why Drakdu](#why-drakdu) · [Roadmap](#roadmap-status) · [Platform Status](#platform-status) · [Quick Start](#quick-start) · [Contribute](#contributing)

</div>

---

## Preview

<div align="center">
  <img src="assets/screenshots/desktop-home-app-library.png" alt="Drakdu Desktop Home screen — App Library UI" width="840" />
  <p><sub>Live Desktop App Library capture — categorized folders (Knowledge, Local AI, Files, Network, Utilities, Survival), global <code>Ctrl+K</code> / <code>Cmd+K</code> search, and floating dock (Library · AI · Network).</sub></p>
</div>

---

## Why Drakdu?

Most "free" PDF, photo, and file tools ask you to upload private invoices, IDs, or family photos to someone else's cloud — or bundle trackers, ads, and nagging subscriptions. Drakdu is built to be the opposite: **quiet, trustworthy, open-source tools you can run in airplane mode.**

| | Typical online / ad-funded tools | **Drakdu (Current Build)** |
|---|---|---|
| **Where files are processed** | Remote cloud servers | **100% locally on your device** |
| **Network permission** | Always online | **None declared** (`INTERNET` absent) |
| **Google SDKs / ML Kit / Ads** | Often bundled | **Zero** |
| **Original file safety** | Easy to overwrite or lose track | **Always saves as a new file** (dynamic `.pdf`, `.png`, `.jpg`, `.md`, `.txt`) |
| **Passwords & RNG** | Uploaded or weak RNG | **`CharArray` wiped in `finally`** · **OS CSPRNG** (`SecureRandom` / `arc4random_buf`) |
| **Low-RAM phones** | Crashes or eats RAM | **Temp-file streaming, `2.5× + 200 MB` pre-flight, auto-tiering** |
| **License** | Proprietary / AGPL | **Apache-2.0** (no AGPL MuPDF) |

---

## What Works Today

Drakdu ships **brick by brick** with **zero new external dependencies** across its everyday suite:

### PDF Studio (13 offline tools)
- **Organize & convert:** **Merge**, **Split** (ranges / extract / every page), **Per-page Organizer** (2-column thumbnail grid with reorder, per-page `90°` rotate, delete, restore all), **Rotate**, **Images → PDF** (`Fit A4` / `Original`), and best-effort **`.docx → PDF`** (ZIP-bomb & XXE-hardened).
- **Optimize & edit:** **Compress** (*Keep Text Sharp* or *Smaller Scanned Copy / Target KB*), **Watermark** (diagonal text stamp with page ranges), **Page Numbers** (header/footer formats, skip cover page), and **True Redaction** (interactive click-drag box preview + percentage fields; clears stale boxes on file switch, clamps pages, rejects out-of-range-only redactions, and flattens redacted pages to opaque bitmaps so removed text cannot be copied or recovered).
- **Security & extraction:** **Unlock / Lock (AES-256)** with `PasswordChars` wiping, **Extract Text**, and **PDF → Images** (plus bounded `ImageReader` subsampling in Desktop `imagesToPdf` to guard against oversized images).

### Photo & Everyday Utilities
- **Photo Compress & Resize:** JPEG/PNG, presets (`Original`, `Max 1600`, `Passport 413×531`, `ID 300×300`, `Custom W×H`), **exact KB target** binary search, and automatic **EXIF / GPS / camera metadata stripping**.
- **QR Tool:** Text/URL, Wi-Fi (masked password toggle via `CalmPasswordField`), and **vCard 3.0 Contact** (CR/LF & delimiter hardened) with zero-dependency pure-Kotlin **PNG export**.
- **Notes & Emergency Checklist:** save/delete notes and checklists, local **`.md` / `.txt` export & import** (with plain-text fallback), and localized printable **Emergency Card PDF export** (`strings.xml`-backed).
- **Unit Converter (8 categories):** Length, Weight, Temperature, Volume, Speed, **Data Size** (B–TB & KiB–GiB), **Time**, and **Area**, with 1-tap swap.
- **More offline tools:** **Calculator**, **Text Tools** (Case, Base64, URL, JSON, CSPRNG password generator), **File Tools** (SHA-256 hash & line diff), **Global Home Search (`Ctrl+K` / `Cmd+K` on Desktop)**.

### Knowledge Library, Packs & Privacy Architecture
- **App Library UI:** Calm Sanctuary design, offline-bundled **Plus Jakarta Sans** (`SIL-OFL-1.1`), Follow System / Light / Dark modes, `>= 48dp` touch targets on updated controls, RTL-safe layouts, reduced-motion respect, and 100% `composeResources` strings.
- **Knowledge Reader & Local Pack Manager:** built-in offline survival/reference articles + bookmarks + local `.pack`/`.json` import with **mandatory SHA-256**, file-backed storage (`FilePackBlobStore` / Android `noBackupFilesDir`), and hardened **`PackManifestV2Validator`** (domain-separated `drakdu.pack.manifest.v2`, UTF-8 byte-length canonical payload, BiDi/control-char/Windows-reserved-name/path-traversal hygiene, swap-attack `expectedPackId` pinning, and adjustable RAM/storage compatibility policies).
- **Zero-trace & reliability:** recent history is **OFF** by default (opt-in stores *filename + tool + timestamp only*, capped at 20). Android uses async SAF saves (`Dispatchers.IO` + `NonCancellable` + partial multi-file rollback), disables backups (`allowBackup="false"` + `data_extraction_rules.xml`, `dependenciesInfo` stripped), and keeps **0 Kotlin compiler warnings**; iOS marks scratch dirs `isExcludedFromBackup = true`.

---

## Roadmap Status

When optional heavy packs arrive, they will be **user-triggered HTTPS `GET`-only** downloads from GitHub Releases with **SHA-256 + Ed25519** signed manifests, resumable transfers, Android SD card support, and manual `.pack` import.

| Brick | Scope | Permissive Engines | Status |
|---|---|---|---|
| **#1** | PDF Merge, Split, Compress (2 modes + Target KB), Rotate, Unlock/Lock (AES-256), Extract Text, PDF → Images | Apache PDFBox `3.0.8` · PdfBox-Android `2.0.27.0` | **Shipped & tested** |
| **#1.5** | Per-page Organizer, Watermark, Page Numbers, True Redaction (flattened bitmap + drag-box preview) | Same | **Core shipped & tested** *(annotations & App Lock planned)* |
| **#2** | Images → PDF & best-effort `.docx → PDF` (ZIP-bomb & XXE guarded) | Built-in `ImageIO`/`Bitmap` · JDK `ZipInputStream`/XML | **Shipped & tested** |
| **#4** | Photo Compress & Resize (exact KB mode + EXIF/GPS strip) | OS-native `ImageIO` / `Bitmap` | **Shipped & tested** |
| **Suite** | App Library drawer, Knowledge Reader, Notes/Checklist `.md`, Emergency Card PDF, 8-cat Units, Calc, QR vCard/PNG, CSPRNG Text Tools, SHA-256/Diff, Global Search (`Ctrl+K`) | Pure Kotlin zero-dep | **Shipped & tested** |
| **#3** | Offline OCR + Signed `.pack` v2 (`Ed25519`) + Android `:worker` isolation | Tesseract (`Apache-2.0`) · **Decision `B3`** (JDK Ed25519 / updated Bouncy Castle / iOS `CryptoKit`) | **Foundation ready** *(file-backed storage, mandatory SHA-256, `PackManifestV2Validator` shipped)* |
| **LAN** | Local Wi-Fi / hotspot File Drop via QR + 1-time PIN | Local socket server + `QrEncoder` | **Decision approved (`A1 + Browser QR Mixture`)** *(Desktop ↔ Phone Browser first; optional `A2` flavor later — Android stays zero-`INTERNET`)* |
| **#5** | Background Removal & Basic Cleanup | Apple Vision (`iOS 17+`) / quantized ONNX (`MIT`*) | Planned |
| **#6** | Audio / Video Trim & Convert (stream-copy first) | Media3 (`Apache-2.0`) · AVFoundation · optional external Desktop FFmpeg | Planned |
| **#7** | On-Device Speech-to-Text & gated local LLM | Quantized `whisper.cpp` (`MIT`) | Planned *(after `:worker` + `.pack` v2 + Lite RAM gating)* |

<sub>*Individual ML checkpoint licenses will be verified before hosting any downloadable pack. Full details in [ROADMAP.md](ROADMAP.md).</sub>

---

## Platform Status

| Platform | Engine | Verified Status |
|---|---|---|
| **Desktop (JVM)** | Apache PDFBox `3.0.8` · `ImageIO` (subsampled bounded reads) · native `FileDialog` · drag & drop · `Ctrl+K` search | **63 / 63 tests pass** · `composeApp-desktop.jar` (**1.85 MB**) |
| **Android** (`minSdk 26`) | PdfBox-Android `2.0.27.0` · `PdfRenderer` · `Bitmap` · async SAF (`Dispatchers.IO`, dynamic MIME) · `ACTION_VIEW` / `SEND` | **44 / 44 host tests pass** · Debug APK (**21.62 MB**, zero `INTERNET` perm) · `lintDebug` **0 errors** (6 pre-existing warnings) |
| **iOS** (`15.0+`) | `PDFKit` contract + `NSURLIsExcludedFromBackupKey` + `arc4random_buf` CSPRNG | **CI compile verified** (`compileKotlinIosSimulatorArm64` passed on `macos-latest` `#51730210317`); Xcode wrapper & `IosPdfEngine` pending |

<sub>See latest module & verification map in [verification-reports/PROJECT_MAP.md](verification-reports/PROJECT_MAP.md) and historical audit [verification-reports/2026-12-19_23-41_report.md](verification-reports/2026-12-19_23-41_report.md).</sub>

---

## Quick Start

**Prerequisites:** JDK 17–25 (CI uses JDK 21) and Android SDK (`android-37.0` / `build-tools 36.0.0`) configured in `local.properties` (`sdk.dir=...`).

```powershell
# Run shared unit tests + real Desktop PDF & Photo engine tests
.\gradlew.bat :composeApp:desktopTest

# Run Android host unit tests
.\gradlew.bat :composeApp:testAndroidHostTest

# Launch the Desktop app
.\gradlew.bat :composeApp:run

# Build Android debug APK (F-Droid-friendly, dependenciesInfo stripped) + lint
.\gradlew.bat :androidApp:assembleDebug :androidApp:lintDebug
```

<sub>On macOS / Linux, replace `.\gradlew.bat` with `./gradlew`.</sub>

---

## Project Docs & Architecture

- [ARCHITECTURE.md](ARCHITECTURE.md) — module layout, storage & low-RAM rules, `.pack` spec, `:worker` isolation plan
- [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md) — Calm Sanctuary v2 tokens, typography, adaptive layout, and accessibility rules
- [ROADMAP.md](ROADMAP.md) — brick-by-brick milestones, exit checklists, and licensing watchlist
- [docs/PHASE2_PLAN.md](docs/PHASE2_PLAN.md) — Phase 2 decisions (LAN `INTERNET`, Ed25519 signing, native ML/OCR licensing) & additive improvements
- [verification-reports/PROJECT_MAP.md](verification-reports/PROJECT_MAP.md) — live module/source-set map, real Gradle tasks, coverage matrix, and regression checklist
- [AGENTS.md](AGENTS.md) & [.agents/skills/calm-compose-ui/SKILL.md](.agents/skills/calm-compose-ui/SKILL.md) — engineering & UI guardrails
- [SECURITY.md](SECURITY.md) — privacy guarantees & vulnerability reporting

---

## Contributing

Star the repo to follow along, or jump in where help matters most right now:

- **Test on a low-RAM Android phone** (and emulator rotation / Dark mode) and open a [Bug report](.github/ISSUE_TEMPLATE/bug_report.yml)
- **Contribute anonymized edge-case PDFs & `.docx` files** (scans, `/SMask` alpha, CMYK, rotated pages, tables)
- **Help finish `IosPdfEngine.kt`** & `iosApp/` Xcode wrapper (`iosMain` + `SecureRandom.ios.kt` already compile on macOS CI)
- **Add translations** under `composeApp/src/commonMain/composeResources/`
- **Capture extra screenshots** (Dark mode, PDF Studio redaction canvas, and Photo Compress)

See [CONTRIBUTING.md](CONTRIBUTING.md) and [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) to get started.

---

## License

Drakdu is licensed under the **Apache License 2.0** — see [LICENSE](LICENSE).  
Bundled typography: **Plus Jakarta Sans** under the **SIL Open Font License 1.1** (`composeApp/src/commonMain/composeResources/font/OFL.txt`).  
Visual system grounded with open-source **MIT** `ui-ux-pro-max-skill` patterns.
