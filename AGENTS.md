# AGENTS.md — Drakdu Engineering Rules

Read this file before editing code or adding dependencies.

## Non-Negotiable Privacy & Identity Rules
- **Zero Google runtime SDKs:** Never add Play Services (`com.google.android.gms:*`), ML Kit, Firebase, AdMob, analytics, telemetry, crash reporters, or Google Fonts runtime downloads.
- **Offline-first:** Do not add `android.permission.INTERNET` in Bricks #1–#2. When Brick #3 adds pack downloads, keep them strictly user-triggered HTTPS `GET`-only with SHA-256 + Ed25519 manifest verification.
- **Zero-trace default:** Recent history stays OFF by default. If opted in, record only filename + brick + timestamp (no paths, sizes, hashes, thumbnails, or file contents).
- **Never overwrite originals:** Always save outputs as new files through an explicit save flow.
- **Password hygiene:** Accept passwords as `CharArray`, never convert to long-lived `String` or log them, and call `wipe()` inside `finally`.

## Licensing Rules
- Repository license: **Apache-2.0**.
- Dependencies must be permissive (Apache-2.0 / MIT / BSD / ISC / SIL-OFL). Never introduce AGPL (e.g. MuPDF) or GPL code into the main app.
- ML weights for future packs must have their individual checkpoint license verified before hosting.
- Desktop FFmpeg (Brick #6) must stay a separate optional external binary with its own license notice.

## Storage & Low-End Device Rules
- Always stream page-by-page or chunked to disk — never read whole PDFs/videos into RAM.
- Always configure PDFBox / PdfBox-Android scratch caches to Drakdu's job scratch directory.
- Run `DiskPreflight` (`2.5 × sum(inputs) + 200 MB` safety buffer) before launching any heavy job.
- Execute heavy jobs through the single-concurrency `JobQueue` and wipe the job scratch dir in `finally` (plus orphan sweep on launch).
- Respect `DeviceTier` (`Lite`, `Balanced`, `Pro`) for DPI/quality caps.

## UI & Brick Discipline
- **Read `.agents/skills/calm-compose-ui/SKILL.md` before creating or modifying any screen or component.**
- **Zero hardcoded UI strings:** Put every visible string in `composeApp/src/commonMain/composeResources/values/strings.xml`.
- **Accessibility:** Minimum `48.dp × 48.dp` touch targets, RTL-safe `start`/`end` spacing, respect `LocalReducedMotion`.
- **Shipped bricks only:** Do not add "Coming soon" tiles or urgent badges on Home.
- **Brick-by-brick:** Fix bugs and polish the active brick before starting the next.
- **Keep README synced:** Whenever features, fixes, test counts, or build outputs are committed and pushed, update `README.md` (and `verification-reports/PROJECT_MAP.md`) and include them in the push so GitHub stays accurate.

## Verification Commands (PowerShell)
```powershell
.\gradlew.bat :composeApp:desktopTest
.\gradlew.bat :androidApp:assembleDebug
```
Report exact test and build results honestly. If an iOS change cannot be compiled on Windows, state clearly that it requires macOS/Xcode verification.
- **Check CI after every push:** After pushing to GitHub, check the resulting GitHub Actions run (`gh run list` / `gh run watch` / `gh run view --log-failed`) and report the actual pass/fail outcome before telling the user it is done.
