# Contributing to Drakdu

Thanks for wanting to help make everyday file tools calmer, safer, and 100% offline.

Before opening a pull request, skim [AGENTS.md](AGENTS.md) and [.agents/skills/calm-compose-ui/SKILL.md](.agents/skills/calm-compose-ui/SKILL.md) — they keep every brick consistent with Brick #1.

## Great Places to Help Right Now

- **Golden PDF edge-case tests** — anonymized test PDFs covering transparency (`/SMask`), CMYK, rotated pages, scans, and AES-256 encryption. *(Never upload private or sensitive documents.)*
- **Android testing on real devices** — especially low-RAM / 32-bit phones (`Lite` tier), `ACTION_VIEW` / `ACTION_SEND` intents, and large font scales.
- **iOS `PDFKit` engine** — wiring `composeApp/src/iosMain` (`IosPdfEngine.kt`) on macOS / Xcode.
- **Translations** — additional `composeApp/src/commonMain/composeResources/values-*/strings.xml` files.
- **Calm UI polish** — spacing, keyboard navigation, accessibility contrast, Desktop title bar polish.

## Non-Negotiable Rules

1. **Zero Google runtime SDKs** — no Play Services, ML Kit, Firebase, ads, telemetry, crash reporters, or downloadable font APIs.
2. **Offline-first** — no `android.permission.INTERNET` in Bricks #1–#2.
3. **Permissive licenses only** — Apache-2.0 / MIT / BSD / ISC / SIL-OFL (no AGPL MuPDF or GPL code in the main app).
4. **Never overwrite user originals** — always save outputs as new files.
5. **Streaming & scratch safety** — configure temp-file-only caches inside the job scratch dir, run `DiskPreflight`, and wipe scratch files in `finally`.
6. **Zero hardcoded UI strings** — every visible label lives in `composeResources/values/strings.xml`.
7. **Brick-by-brick shipping** — polish and fix bugs on the active brick before starting the next.

## Local Setup & Checks

```powershell
# Run shared + Desktop PDF engine tests
.\gradlew.bat :composeApp:desktopTest

# Run Desktop app
.\gradlew.bat :composeApp:run

# Build Android debug APK
.\gradlew.bat :androidApp:assembleDebug
```

On macOS / Linux, replace `.\gradlew.bat` with `./gradlew`.

## Pull Request Flow

1. Fork and create a focused branch (e.g. `fix/smask-image-skip` or `feat/brick-1-5-annotations`).
2. Keep changes scoped and attach screenshots (Light and Dark mode) for UI updates.
3. Run the verification commands above and report exact results in the PR checklist (and state clearly if iOS changes need macOS/Xcode verification).

By contributing, you agree your contributions are licensed under the **Apache License 2.0** ([LICENSE](LICENSE)).
