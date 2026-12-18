# Drakdu Architecture

This document defines the module layout, platform boundaries, storage guarantees, low-end device rules, and offline pack specification.

## 1. High-Level Principles

1. **Privacy & offline-first:** Zero runtime Google SDKs (Play Services, ML Kit, Firebase, Downloadable Fonts), zero cloud AI, zero telemetry, zero uploads. In Brick #1, `androidApp` does not even declare `android.permission.INTERNET`.
2. **Permissive licenses only:** Core stays Apache-2.0 / MIT / BSD. Avoid AGPL libraries (such as MuPDF). Any optional Desktop FFmpeg binary in Brick #6 is downloaded separately under its own license notice.
3. **Save-as-new-file:** Never overwrite a user's source document. Output names are suffixed (e.g. `_merged.pdf`, `_compressed.pdf`, `_unlocked.pdf`, `_locked.pdf`) and written through explicit save pickers.
4. **Ship one brick at a time:** Every brick builds behind clean `commonMain` interfaces before moving on.

## 2. Module Layout (AGP 9 Native)

```text
Drakdu/
├── androidApp/        # Thin com.android.application shell (minSdk 26, targetSdk 36, compileSdk 37)
│                      # Hosts MainActivity, SAF pickers, ACTION_VIEW/SEND PDF intake, Application init
├── composeApp/        # KMP + Compose Multiplatform library (com.android.kotlin.multiplatform.library)
│   ├── commonMain/    # Core logic, state, Calm UI tokens/components, composeResources strings, contracts
│   ├── commonTest/    # Pure Kotlin unit tests (disk preflight, ranges, tiering, history, job queue)
│   ├── androidMain/   # PdfBox-Android 2.0.27.0 + PdfRenderer + SAF stream bridge + device probes
│   ├── desktopMain/   # Apache PDFBox 3.0.8 + PDFRenderer + Swing chooser + Desktop Window entry
│   ├── desktopTest/   # Real PDF round-trip integration tests (merge, split, compress, AES-256)
│   └── iosMain/       # Compiling contracts & NSURLIsExcludedFromBackupKey helper (PDFKit impl on macOS)
└── iosApp/            # Xcode/macOS CI wiring guide
```

Why split `androidApp` from `composeApp`? AGP 9 removes legacy `com.android.application` + KMP co-application in a single module; `com.android.kotlin.multiplatform.library` keeps shared KMP code fast and single-variant.

## 3. Core Contracts (`commonMain`)

| Component | Responsibility |
|---|---|
| `PdfEngine` | Async streaming API: `inspect`, `merge`, `split`, `compress`, `unlock`, `lock` |
| `JobQueue` | Single heavy job queue enforcing `concurrency = 1`, cooperative cancellation, progress reporting, and `finally` scratch cleanup |
| `DiskPreflight` | Pre-flight free space check requiring `2.5 × sum(inputBytes) + 200 MB` safety buffer |
| `DeviceTier` | Startup classification (`Lite`, `Balanced`, `Pro`) from total RAM, low-RAM flag, CPU cores, ABI, and free storage |
| `ScratchStorage` | Job-scoped temp directories, guaranteed post-job wipe, and orphan sweep on app launch |
| `PageRangeParser` | Parses `"1-3, 5, 8-10"` into validated, sorted, deduplicated 1-based page groups |
| `HistoryStore` | Zero-trace by default (`enabled = false`). Opt-in stores **filename + brick + timestamp only** (max 20, no paths/hashes/sizes/content) |
| `PasswordChars` | `CharArray` wrapper with deterministic `wipe()` invoked in `finally` blocks |

## 4. Engine Matrix (Brick #1)

| Operation | Desktop (`Apache PDFBox 3.0.8`) | Android (`PdfBox-Android 2.0.27.0`) | iOS (`PDFKit`, planned on Mac) |
|---|---|---|---|
| Stream cache | `StreamCacheCreateFunction` backed by `ScratchFile` in Drakdu scratch dir | `MemoryUsageSetting.setupTempFileOnly().setTempDir(scratchDir)` | Disk-backed temporary URLs inside excluded scratch dir |
| Merge | `PDFMergerUtility` (temp-file-only cache) + metadata cleanup | `PDFMergerUtility` (temp-file-only cache) | `PDFDocument.insert(_:at:)` |
| Split | Page extraction per group/range into new temp PDFs | Page extraction per group/range into new temp PDFs | `PDFDocument` page copy per range |
| Compress: *Keep Text Sharp* | Iterate page image XObjects; skip `/SMask` / soft-masked alpha or CMYK edge cases safely; re-encode large RGB/grayscale raster images to JPEG if smaller; strip metadata/thumbnails | Same strategy with Android `Bitmap` + `BitmapFactory` re-encode; safe fallback keeps original image if unsupported | CoreGraphics selective image rewrite (fallback noted in Roadmap if needed) |
| Compress: *Smaller Scanned Copy / Target KB* | `PDFRenderer` page-by-page at tier-capped DPI → JPEG encode → binary search over DPI/quality (bounded iterations) → rebuild PDF page-by-page | `PdfRenderer` page-by-page → JPEG encode → binary search → rebuild PDF page-by-page | `PDFPage.thumbnail`/CoreGraphics render → JPEG encode → rebuild PDF |
| Unlock / Lock | AES-256 (`StandardProtectionPolicy`, 256-bit key) with `CharArray` wipe | AES-256 (`StandardProtectionPolicy`, 256-bit key) with `CharArray` wipe | `PDFDocument.unlock` / write encryption options |

> **Golden PDF test coverage target:** text + photo, alpha PNG (`/SMask`), scanned multipage, rotated pages, and AES-256 encrypted PDFs.

## 5. Storage & Low-End Device Rules

1. **Page-by-page / chunked streaming:** Never read an entire PDF/video into a `ByteArray`. Use file/URI streaming into our job scratch directory and configure PDFBox temp caches to point inside that scratch directory.
2. **Pre-flight disk check:** Refuse heavy jobs calmly before allocating temp files when `freeBytes < (inputBytes × 2.5) + 200 MB` (for merge, `inputBytes = sum(all selected files)`).
3. **Immediate wipe + orphan sweep:** Every job runs inside `try { ... } finally { scratch.deleteJobDir(jobId) }`. App launch sweeps any stale directories left by killed processes or crashes.
4. **Startup auto-tier:**
   - **Lite:** `lowRamDevice`, RAM `< 3 GB`, 32-bit ABI (`armeabi-v7a` / `x86`), or free storage `< 1 GB`. Caps raster DPI (max 120–150 DPI), tighter binary search steps, conservative warnings before heavy tasks.
   - **Balanced:** Default mid-range profile (RAM 3–6 GB, 64-bit). Max 180–200 DPI.
   - **Pro:** RAM `≥ 6 GB`, `≥ 6` cores, free storage `≥ 4 GB`. Max 250–300 DPI.
   - Users can inspect their detected tier calmly in Settings.
5. **Single heavy job queue:** Prevents concurrent PDF/ML workloads from competing for RAM and I/O.
6. **ML lifecycle (Brick #3+):** Unload native ML models immediately after each task finishes (or on cancel/error).

## 6. Offline Pack Specification (v1 — Built in Brick #3)

Brick #1 requires **zero** downloadable packs. This contract is frozen now so Brick #3 implements it cleanly:

- **Transport:** Strictly HTTPS `GET`-only (no `POST`, no telemetry headers, no user-agent fingerprinting). Resumable via `Range: bytes=<offset>-` and `If-Range` / `ETag`.
- **Source:** Public GitHub Releases (if the main repo ever becomes private, packs live in a separate public `Drakdu-packs` repo).
- **Never auto-download:** User must explicitly tap to download; Wi-Fi-only toggle ON by default. Core tools work immediately with zero packs installed.
- **Verification (both downloaded and manually imported `.pack` files):**
  1. Fetch or load `manifest.json` + `manifest.json.sig`.
  2. Verify **Ed25519 signature** against the pinned public key compiled into Drakdu.
  3. Verify exact byte length and **SHA-256** digest of each `.pack` archive before extraction.
  4. Extract atomically into a versioned pack directory (Android: internal storage or user-chosen SD card SAF/app-specific external dir; iOS: `isExcludedFromBackup = true`).
  5. Show the calm *"Ready to go offline"* status once desired packs finish (or when core-only mode is selected).
- **Manual import (v1):** User picks a local `.pack` file + manifest/signature bundle, feeding directly into steps 2–4 above.

```json
{
  "schemaVersion": 1,
  "generatedAtUtc": "2026-12-18T00:00:00Z",
  "minAppVersion": "1.0.0",
  "packs": [
    {
      "id": "ocr-eng",
      "brick": 3,
      "version": "1.0.0",
      "license": "Apache-2.0",
      "sizeBytes": 12345678,
      "sha256": "<hex>",
      "url": "https://github.com/aniketsingh-work/Drakdu/releases/download/packs-v1/ocr-eng-1.0.0.pack",
      "minTier": "Lite"
    }
  ]
}
```

## 7. Future Android Process Isolation (Brick #3)

Brick #1 runs PDFBox jobs in-process behind `JobQueue` + file-backed scratch directories. Starting in **Brick #3**, native C/C++ engines (Tesseract, ONNX Runtime, whisper.cpp) can trigger uncatchable `SIGSEGV`/`SIGABRT`, so heavy job execution will move to a dedicated `android:process=":worker"` service sharing the same file-backed job queue and scratch contract.

## 8. Backup & F-Droid / Reproducible Build Notes

- `android:allowBackup="false"` + `res/xml/data_extraction_rules.xml` exclude all app storage, temp files, history, and packs from cloud backup and device transfer.
- `androidApp/build.gradle.kts` disables `dependenciesInfo { includeInApk = false; includeInBundle = false }`.
- No prebuilt opaque blobs or Play Services dependencies.
