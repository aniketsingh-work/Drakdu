# Drakdu — Project Map & Regression Checklist

> Repo-relative reference map created from actual repository files and `.\gradlew.bat tasks --all --no-daemon`.
> Update this file whenever a feature, screen, dependency, or Gradle task changes.

## 1. Repository & Toolchain Snapshot
- **Repository:** `Drakdu` (Apache-2.0, offline-first, zero-upload KMP + Compose Multiplatform app)
- **Base commit inspected:** `c2fc8b8` (`Merge pull request #1 from aniketsingh-work/feat/ios-app-drawer-offline-foundation`) + uncommitted 7 Quick Wins + Wave 1 (Photo Compress, Watermark, Page Numbers, True Redaction, `.docx → PDF`, CSPRNG, `runLock` fix, PackManager v2 foundation)
- **Gradle wrapper:** `9.6.0` (`gradle/wrapper/gradle-wrapper.properties`, `validateDistributionUrl=true`)
- **AGP:** `9.3.1` · **Kotlin:** `2.4.21` · **Compose Multiplatform:** `1.12.2` · **Material3:** `1.9.0`
- **Coroutines:** `1.11.0` · **Kotlinx Serialization:** `1.13.0`
- **Android SDK versions:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`
- **Core permissive libraries (`gradle/libs.versions.toml`):**
  - `org.apache.pdfbox:pdfbox:3.0.8` (Apache-2.0, Desktop)
  - `com.tom-roush:pdfbox-android:2.0.27.0` (Apache-2.0, Android; transitively pulls `org.bouncycastle:bc{prov,pkix,util}-jdk15to18:1.72`, MIT-style Bouncy Castle License)
  - `androidx.activity:activity-compose:1.13.1`, `androidx.core:core-ktx:1.20.0` (Apache-2.0)
  - Bundled font: `Plus Jakarta Sans` (`SIL-OFL-1.1`, `composeResources/font/OFL.txt`)
- **CI workflow:** `.github/workflows/ci.yml` (`ubuntu-latest`, JDK 21) runs `./gradlew :composeApp:desktopTest :androidApp:assembleDebug --no-daemon` and asserts zero `android.permission.INTERNET` in merged `AndroidManifest.xml`.
- **Not configured in repo:** `detekt`, `ktlint`, Spotless, `gitleaks`, OWASP dependency-check, `iosApp/` Xcode project.

## 2. Modules & Source Sets
| Module | Source Set / Directory | Role |
|---|---|---|
| `:composeApp` | `commonMain` | Shared core logic, models (`PdfModels`, `PhotoModels`), `PackManager` v2 foundation, `secureRandomBytes` expect, ViewModel, theme, components, 18+ screens, `strings.xml`, bundled font |
| `:composeApp` | `commonTest` | Pure KMP unit tests (13 test files, 39 tests) |
| `:composeApp` | `androidMain` | `AndroidPdfEngine` (PdfBox-Android 2.0.27.0 + `PdfRenderer`), `AndroidPhotoEngine`, `AndroidPackBlobStore` (`noBackupFilesDir`), `SecureRandom.android.kt`, `AndroidPlatform`, `PlatformUi.android.kt` |
| `:composeApp` | `desktopMain` | `DesktopPdfEngine` (PDFBox 3.0.8), `DesktopPhotoEngine` (`ImageIO`), `DesktopPlatformBridge` (`FileDialog` / drag-drop / `pickDocxFile`), `DesktopPlatform` (`FilePackBlobStore`, `JavaPrefsKeyValueStore`, `FileScratchStorage`, `DesktopDeviceProbe`), `SecureRandom.desktop.kt`, `Main.kt` (`Ctrl+K` / `Cmd+K`), `PlatformUi.desktop.kt` |
| `:composeApp` | `desktopTest` | `DesktopPdfEngineTest` (11 tests) + `DesktopPhotoEngineTest` (3 tests) |
| `:composeApp` | `iosMain` (`iosArm64`, `iosSimulatorArm64`) | `IosPlatform.kt` (`excludeFromBackup`, `IosKeyValueStore`, `IosScratchStorage`, stub `IosPdfEngine`), `SecureRandom.ios.kt` (`arc4random_buf`), `PlatformUi.ios.kt` |
| `:androidApp` | `src/main` | `AndroidManifest.xml`, `data_extraction_rules.xml`, `DrakduApplication.kt`, `MainActivity.kt` (SAF pickers, dynamic MIME `CreateDocumentWithMimeContract`, intents), launcher icons/themes |

## 3. Real Gradle Tasks (verified via `.\gradlew.bat tasks --all --no-daemon`)
- **CI / Routine:** `:composeApp:desktopTest`, `:androidApp:assembleDebug`
- **Additional Host Tests:** `:composeApp:testAndroidHostTest`, `:androidApp:testDebugUnitTest` (no unit test sources yet), `:composeApp:desktopTestClasses`
- **Android Lint:** `:androidApp:lint`, `:androidApp:lintDebug`, `:androidApp:lintRelease`, `:androidApp:lintVitalRelease`
- **Desktop Build & Run:** `:composeApp:desktopJar`, `:composeApp:run`, `:composeApp:runDistributable`, `:composeApp:packageUberJarForCurrentOS`, `:composeApp:packageMsi`, `:composeApp:packageDmg`, `:composeApp:packageDeb`, `:composeApp:packageDistributionForCurrentOS`
- **Clean:** `:composeApp:clean`, `:androidApp:clean`, `:composeApp:cleanAllTests`
- **Dependencies:** `:androidApp:dependencies`, `:composeApp:dependencies`, `:androidApp:checkJetifier`
- **iOS (macOS only):** `:composeApp:iosSimulatorArm64Test`, `:composeApp:iosArm64Binaries`, `:composeApp:iosSimulatorArm64Binaries`

## 4. Shipped Features, Screens & Test Coverage Matrix
| Feature / Screen | Files | Automated Test Coverage |
|---|---|---|
| Home / App Drawer + Global Search (`Ctrl+K`) | `HomeScreen.kt`, `CategoryDrawerOverlay.kt`, `GlobalSearch.kt`, `Main.kt` | `QuickWinsCoreTest` (search ranking); **UI/shortcut untested** |
| PDF Studio — Merge, Split, Compress (Sharp + Scanned/Target KB), Rotate, Security (AES-256 Lock/Unlock), Extract Text, Export Images | `PdfStudioScreen.kt`, `MergeScreen.kt`, `SplitScreen.kt`, `CompressScreen.kt`, `SecurityScreen.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest` (merge/split, compress sharp/target KB, lock/unlock/wrong pw), `PageRangeParserTest`; **rotate/text/exportImages UI/engine uncovered** |
| PDF Studio — Per-page Organizer *(Quick Win)* | `PdfStudioScreen.kt`, `PdfModels.kt` (`PageEdit`), `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.organizePagesReordersRotatesAndDeletesIndividually` |
| PDF Studio — Images → PDF *(Quick Win)* | `PdfStudioScreen.kt`, `PdfModels.kt` (`ImagePdfFit`), `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.imagesToPdfCreatesMultiPageDocument` |
| PDF Studio — Watermark & Page Numbers *(Wave 1)* | `PdfStudioScreen.kt`, `PdfModels.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.watermarkAndPageNumbersPreserveContent` |
| PDF Studio — True Redaction *(Wave 1)* | `PdfStudioScreen.kt`, `PdfModels.kt` (`RedactionRect`), `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.redactPagesFlattensAndRemovesUnderlyingText` |
| PDF Studio — Best-effort `.docx → PDF` *(Wave 1)* | `PdfStudioScreen.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.convertDocxToPdfReadsHeadingsBulletsAndTable`, `convertDocxToPdfRejectsInvalidArchive` |
| Photo Compress & Resize (exact KB + EXIF strip) *(Wave 1)* | `PhotoCompressScreen.kt`, `PhotoModels.kt`, `DesktopPhotoEngine.kt`, `AndroidPhotoEngine.kt` | `DesktopPhotoEngineTest` (3 tests: exact KB target, Passport 413×531, corrupt image) |
| Knowledge Library & Wikipedia Reader + Add Modules / Local Pack Manager (v1 + v2 file-backed foundation) | `KnowledgeListScreen.kt`, `WikipediaReaderScreen.kt`, `AddModulesSheet.kt`, `KnowledgeLibrary.kt`, `ModuleCatalog.kt`, `PackManager.kt`, `FilePackBlobStore`, `AndroidPackBlobStore` | `KnowledgeLibraryTest`, `ModuleCatalogTest`, `PackManagerTest` (3 tests incl. mandatory SHA-256 & blob store) |
| Notes & Emergency Readiness Checklist + `.md`/`.txt` Export/Import *(Quick Win)* | `NotesScreen.kt`, `Utilities.kt` (`NotesMarkdownCodec`) | `UtilitiesTest`, `QuickWinsCoreTest.notesMarkdownRoundTripAndPlainTextFallback` |
| Emergency Card PDF Export *(Quick Win)* | `NotesScreen.kt`, `CategoryDrawerOverlay.kt`, `DrakduViewModel.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.createEmergencyCardPdfProducesReadableDocument` |
| Unit Converter (8 categories incl. Data, Time, Area) *(Quick Win)* | `ConverterScreen.kt`, `Utilities.kt` | `UtilitiesTest`, `QuickWinsCoreTest.unitConverterSupportsDataTimeAndArea` |
| QR Tool (Text / Wi-Fi / vCard Contact + PNG export) *(Quick Win)* | `QrToolScreen.kt`, `QrEncoder.kt` | `QrAndDiffTest`, `QuickWinsCoreTest.qrVCardAndPngEncodingProduceValidPng` |
| Text Tools (Case, Base64, JSON, Password gen) | `TextToolsScreen.kt`, `TextUtilities.kt` | `TextUtilitiesTest` |
| Calculator | `CalculatorScreen.kt`, `Utilities.kt` (`SimpleCalculator`) | `UtilitiesTest` |
| File Tools (SHA-256 & line diff) | `FileToolsScreen.kt`, `FileToolsCore.kt`, `Sha256.kt` | `Sha256Test`, `QrAndDiffTest` |
| Settings, Theme, Zero-trace History, DeviceTier, DiskPreflight, JobQueue | `SettingsScreen.kt`, `HistoryStore.kt`, `DeviceTier.kt`, `DiskPreflight.kt`, `JobQueue.kt` | `HistoryStoreTest`, `DeviceTierTest`, `DiskPreflightTest`, `JobQueueTest` |
| Local AI / Network info hubs | `LocalAiScreen.kt`, `NetworkScreen.kt` | **Uncovered (static info/navigation screens)** |
| iOS Platform Bridge & `IosPdfEngine` | `IosPlatform.kt`, `PlatformUi.ios.kt` | **Uncovered / NOT VERIFIED (stub engine; requires macOS/Xcode)** |

## 5. Regression Checklist (run on every PR / release gate)
- [ ] Zero `android.permission.INTERNET` in merged `AndroidManifest.xml` (Bricks #1–#2)
- [ ] Zero Play Services, ML Kit, Firebase, AdMob, analytics, telemetry, downloadable fonts
- [ ] `allowBackup="false"`, `data_extraction_rules.xml`, `dependenciesInfo` stripped (`false`)
- [ ] Zero AGPL/GPL dependencies in `gradle/libs.versions.toml` and runtime dependency trees
- [ ] Zero hardcoded user-visible strings outside `strings.xml`
- [ ] Touch targets `>= 48.dp × 48.dp`, RTL-safe `start`/`end`, `LocalReducedMotion`
- [ ] Home Global Search (`Ctrl+K` / `Cmd+K` on Desktop): tools, PDF tabs, guides, notes, unit categories, empty query, no-match query
- [ ] PDF Studio: Merge, Split (ranges/all), Compress (Sharp + Target KB), Rotate, Security (Lock/Unlock/wrong pw), Extract Text, Export Images
- [ ] PDF Studio — Images → PDF: add/reorder/remove images, Fit A4 vs Original, empty/invalid image handling
- [ ] PDF Studio — Per-page Organizer: move earlier/later, per-page 90° rotate, delete (guards keeping >= 1 page), restore all, save organized PDF
- [ ] QR Tool: Text, Wi-Fi, vCard Contact (including CR/LF & `;`/`,`/`\` escaping), PNG export saves valid `.png` without overwriting
- [ ] Notes & Checklist: save/delete note, checklist toggle/add/reset/clear, `.md`/`.txt` export & import, plain `.txt` fallback, empty file notice
- [ ] Emergency Card PDF export: generates readable A4 PDF from Checklist and Survival drawer, cleans scratch dir in `finally`
- [ ] Unit Converter: all 8 categories (Length, Weight, Temp, Volume, Speed, Data, Time, Area), swap button, invalid/empty input
- [ ] Calculator, Text Tools, File Hash & Diff, Knowledge Reader & Bookmark, Pack Manager import/uninstall
- [ ] Settings: Light / Dark / System theme, History OFF by default (bare filename only when ON), clear history, clear scratch cache
- [ ] Dynamic save extensions/MIME types (`.pdf`, `.png`, `.jpg`, `.md`, `.txt`) never force `.pdf` on non-PDF saves
- [ ] Photo Compress & Resize: JPEG/PNG, Passport (413×531), ID (300×300), Custom W×H, exact KB target, corrupt image error, EXIF/GPS stripped
- [ ] PDF Watermark & Page Numbers: range targeting, diagonal stamp, skip cover page, preserves selectable text
- [ ] PDF True Redaction: redacted pages flattened to opaque bitmap so underlying text cannot be extracted/copied
- [ ] `.docx → PDF`: headings, bullets, simple tables; rejects non-docx archives, >250 ZIP entries, >10 MB XML, and DOCTYPE/XXE
- [ ] Pack Manager v2 foundation: rejects blank SHA-256 (`MissingChecksum`), writes payloads to disk (`FilePackBlobStore` / `AndroidPackBlobStore`), never stores large packs inside preferences
- [ ] CSPRNG password generator uses `secureRandomBytes` (zero `Random.Default`) and `runLock` wipes `pw` on early returns
