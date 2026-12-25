# Phase 2 Initialization & Architecture Decisions (ADR)

> **Status:** Decisions **A (Mixture)** & **B (B3)** approved — foundation committed; **zero** existing screens, permissions, or dependencies modified. Implementation starts on user go-ahead.

## 1. Current Baseline (End of Phase 1)
- **Local & CI status:** `main` at `cc47435` — GitHub Actions CI run `#51726278827` **passed** on both `desktop-and-android` (`ubuntu-latest`) and `ios-compile` (`macos-latest`).
- **Tests:** `63/63` Desktop (`DesktopPdfEngineTest`: 16, `DesktopPhotoEngineTest`: 3, `PackManifestV2ValidatorTest`: 5) · `44/44` Android Host · `0` Kotlin warnings · APK `21.62 MB` · JAR `1.85 MB` · `lintDebug` `0` errors (`6` pre-existing warnings from prior run).
- **Privacy posture:** `0` `android.permission.INTERNET` declarations, `0` Google SDKs/ads/analytics, `allowBackup="false"`, `dependenciesInfo` stripped.
- **Open Phase 1 hardware/visual items:**
  - Manual QA on a physical low-RAM Android device (`adb devices` currently shows none attached).
  - Visual screenshot refresh for `assets/screenshots/` (Dark mode + `PdfStudioScreen` redaction canvas + `PhotoCompressScreen`).

---

## 2. Decisions Needed Before Heavy Phase 2 / Brick #3 Code

### Decision A — LAN File Drop (`NetworkScreen`) vs Zero-`INTERNET` Policy — **APPROVED: Mixture (`A1 + Browser QR` now → optional `A2` later)**
Right now, `NetworkScreen` toggles persist booleans only; real local Wi-Fi/hotspot sockets on Android require `android.permission.INTERNET`, which conflicts with `AGENTS.md` Bricks #1–#2.

| Option | Privacy / F-Droid Impact | Scope | Trade-Off |
|---|---|---|---|
| **A1 + Browser QR Mixture** *(Approved — phase now)* | Keeps Drakdu Android APK **zero-`INTERNET`** | Desktop starts a temporary local server bound strictly to RFC1918/hotspot IP with ephemeral port + CSPRNG 1-time PIN/token shown as QR; **any Android/iPhone/laptop** transfers via its normal Camera/Browser | Requires laptop; advises home Wi-Fi/hotspot (not public Wi-Fi), auto-expires, never overwrites |
| **A2. Android Product Flavors (`offline` / `lan`)** *(Optional future phase)* | `offline` flavor stays **zero-`INTERNET`** (F-Droid default); `lan` flavor declares `INTERNET` strictly for local RFC1918/hotspot transfer | Reuses the exact same QR/PIN protocol for direct Phone ↔ Phone later | Higher CI & dual-APK complexity; only add when needed |
| **A3. Single Android App with `INTERNET`** *(Rejected)* | Loses the "Zero `INTERNET` permission" badge and trust guarantee | One APK | Users must trust code audit instead of OS manifest enforcement |

### Decision B — Ed25519 Signature Verification (`.pack` v2) — **APPROVED: `B3` (Platform-Native Hybrid)**
`PackManager.kt` already exposes `PackManifestV2` and `PackSignatureVerifier`. Now we need a concrete verifier implementation across Android (`minSdk 26`), Desktop (JVM), and iOS.

| Candidate | Platforms | Notes |
|---|---|---|
| **B1. JDK `java.security` Ed25519** *(Rejected)* | Desktop (JDK 17+) & Android API 33+ only | Does **not** cover Android `minSdk 26–32` or iOS |
| **B2. Bouncy Castle `bcprov`** *(Partial)* | Desktop & Android `minSdk 26+` | Already transitively present via `pdfbox-android:2.0.27.0` at `1.72` (review upgrade to newer `1.78+` before Brick #3 downloads); still needs iOS verifier |
| **B3. Platform-native hybrid** *(Approved)* | Desktop (`JDK Ed25519`), Android (updated/audited `Bouncy Castle`), iOS (`CryptoKit` `Curve25519.Signing.PublicKey`) | Zero new native C blobs; matches `expect/actual` pattern used by `SecureRandom.*.kt`; pin key IDs + backup rotation key |

### Decision C — Native Engines, `:worker` Isolation & Checkpoint Licensing (Bricks #3, #5–#7)
- **Brick #3 OCR:** `Tesseract` (`Apache-2.0`) inside Android `android:process=":worker"` so native `SIGSEGV`/`SIGABRT` never crashes the main UI process. Verify each `tessdata_fast` language file license before hosting.
- **Brick #5 Background Removal:** Apple Vision (`@available(iOS 17, *)`) + quantized `ONNX Runtime` (`MIT`). **Watchlist:** audit *every* individual segmentation weight license (avoid `CC-BY-NC`!).
- **Brick #6 Audio/Video Trim & Convert:** `androidx.media3` (`Apache-2.0`, exclude cast/IMA), `AVFoundation`, optional external Desktop FFmpeg binary (LGPL build with separate license notice).
- **Brick #7 STT & Local LLM:** Quantized `whisper.cpp` (`MIT`), strictly gated by `DeviceProfile` RAM & `PackManifestV2Validator.checkDeviceCompatibility(...)` (`Lite` blocked for multi-GB LLMs).

---

## 3. Strictly Additive Improvements Ready Right Now (Zero Risk, Zero New Deps)
These can be built **without touching existing tools, permissions, or dependencies**:
1. **`PackManifestV2Validator` + unit tests** *(added & hardened in Phase 2 init)* — domain-separated (`drakdu.pack.manifest.v2\n`), UTF-8 byte-length-prefixed canonical signing payload (cross-language safe), BiDi/control-char/Windows-reserved-name/path-traversal/version hygiene, defensive-copied payload bytes with value equality, swap-attack `expectedPackId` pinning, fail-closed Ed25519 signature hook, and adjustable `PackValidationPolicy` / `PackCompatibilityPolicy`.
2. **Offline golden-test corpus expansion** — synthetic PDFBox fixtures for rotated pages, `cropBox != mediaBox`, alpha PNG (`/SMask`), and multi-page redaction verification (no user files committed).
3. **Desktop `NetworkScreen` prototype (Option A1, if approved)** — additive JVM-only local socket drop behind `PlatformBridge` with zero Android manifest changes.
4. **Release readiness hygiene (additive)** — `detekt`/`ktlint` config in report-only mode, `Android` release signing template (env vars, never committed keys), Desktop `.msi`/`.deb` smoke test script.
5. **Non-Latin PDF font check (planning)** — evaluate bundling a compact permissive TTF subset (`SIL-OFL-1.1`) so Emergency Card PDFs render non-ASCII translations instead of `safeAscii` stripping.

---

## 4. Known Problems & Risks to Solve Together
- **Transitive Bouncy Castle `1.72`:** `pdfbox-android:2.0.27.0` pulls BC `1.72` (triggers 3 `TrustAllX509TrustManager` lint warnings; unreachable today with zero `INTERNET`, **must** be reviewed before Brick #3 enables HTTPS `GET` pack downloads!).
- **Android `minSdk 26` + Ed25519:** JDK `Ed25519` requires API 33+, so Android 8–12 needs a permissive verifier (e.g., Bouncy Castle directly or audited pure-Kotlin/native lib).
- **iOS host wrapper:** `iosMain` now compiles cleanly in CI (`#51726278827`), but `iosApp/` still needs an Xcode project plus real `IosPdfEngine` (`PDFKit`) and `IosPhotoEngine`.
- **Non-ASCII Emergency Card PDFs:** `safeAscii` strips characters outside printable ASCII under built-in Helvetica Type 1 — solve before adding Hindi/Arabic/CJK translations.
- **Touch drag vs scroll on `REDACT`:** Needs real phone testing to decide whether to add a quick `Draw / Scroll` toggle on mobile.
