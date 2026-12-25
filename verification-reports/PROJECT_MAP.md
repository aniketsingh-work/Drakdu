# Drakdu — Project Map & Regression Checklist

> Repo-relative reference map kept in sync with actual repository files and Gradle tasks.
> Update this file whenever a feature, screen, dependency, or Gradle task changes.

## 1. Repository & Toolchain Snapshot
- **Repository:** `Drakdu` (Apache-2.0, offline-first, zero-upload KMP + Compose Multiplatform app)
- **Base commit inspected:** `d08f5bd` (`Docs`) + Phase 1 polish/hygiene/CI pass (removed 4 dead legacy screens, interactive redaction drag-box preview, `CalmPasswordField` on Wi-Fi QR, async SAF writes + `.toUri()`, bounded `ImageReader` subsampling in `DesktopPdfEngine.imagesToPdf`, zero `AndroidPdfEngine` color deprecations, localized Emergency Card PDF strings, 3 new PDF engine tests, expanded CI with `testAndroidHostTest`, `lintDebug`, and macOS `compileKotlinIosSimulatorArm64`)
- **Gradle wrapper:** `9.6.0` (`gradle/wrapper/gradle-wrapper.properties`, `validateDistributionUrl=true`)
- **AGP:** `9.3.1` · **Kotlin:** `2.4.21` · **Compose Multiplatform:** `1.12.2` · **Material3:** `1.9.0`
- **Coroutines:** `1.11.0` · **Kotlinx Serialization:** `1.13.0`
- **Android SDK versions:** `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`
- **Core permissive libraries (`gradle/libs.versions.toml`):**
  - `org.apache.pdfbox:pdfbox:3.0.8` (Apache-2.0, Desktop)
  - `com.tom-roush:pdfbox-android:2.0.27.0` (Apache-2.0, Android; transitively pulls `org.bouncycastle:bc{prov,pkix,util}-jdk15to18:1.72`, MIT-style Bouncy Castle License)
  - `androidx.activity:activity-compose:1.13.1`, `androidx.core:core-ktx:1.20.0` (Apache-2.0)
  - Bundled font: `Plus Jakarta Sans` (`SIL-OFL-1.1`, `composeResources/font/OFL.txt`)
- **CI workflow (`.github/workflows/ci.yml`):**
  - `desktop-and-android` (`ubuntu-latest`, JDK 21): `./gradlew :composeApp:desktopTest :composeApp:testAndroidHostTest :androidApp:assembleDebug :androidApp:lintDebug --no-daemon` + zero `android.permission.INTERNET` check on merged `AndroidManifest.xml` (uploads test & lint reports on failure)
  - `ios-compile` (`macos-latest`, JDK 21): `./gradlew :composeApp:compileKotlinIosSimulatorArm64 --no-daemon`
- **Not configured in repo:** `detekt`, `ktlint`, Spotless, `gitleaks`, OWASP dependency-check, `iosApp/` Xcode project.

## 2. Modules & Source Sets
| Module | Source Set / Directory | Role |
|---|---|---|
| `:composeApp` | `commonMain` | Shared core logic, models (`PdfModels`, `PhotoModels`), `PackManager` + `PackManifestV2Validator` (additive Phase 2 foundation), `secureRandomBytes` expect, ViewModel, theme, components, 14 active screens, `strings.xml`, bundled font |
| `:composeApp` | `commonTest` | Pure KMP unit tests (14 test files, 44 tests incl. `PackManifestV2ValidatorTest`) |
| `:composeApp` | `androidMain` | `AndroidPdfEngine` (PdfBox-Android 2.0.27.0 + `PdfRenderer`, 0 deprecation warnings), `AndroidPhotoEngine`, `AndroidPackBlobStore` (`noBackupFilesDir`), `SecureRandom.android.kt`, `AndroidPlatform`, `PlatformUi.android.kt` |
| `:composeApp` | `desktopMain` | `DesktopPdfEngine` (PDFBox 3.0.8, bounded `ImageReader` subsampling in `imagesToPdf`), `DesktopPhotoEngine` (`ImageIO`), `DesktopPlatformBridge` (`FileDialog` / drag-drop / `pickDocxFile`), `DesktopPlatform` (`FilePackBlobStore`, `JavaPrefsKeyValueStore`, `FileScratchStorage`, `DesktopDeviceProbe`), `SecureRandom.desktop.kt`, `Main.kt` (`Ctrl+K` / `Cmd+K`), `PlatformUi.desktop.kt` |
| `:composeApp` | `desktopTest` | `DesktopPdfEngineTest` (16 tests) + `DesktopPhotoEngineTest` (3 tests) |
| `:composeApp` | `iosMain` (`iosArm64`, `iosSimulatorArm64`) | `IosPlatform.kt` (`excludeFromBackup`, `IosKeyValueStore`, `IosScratchStorage`, stub `IosPdfEngine`), `SecureRandom.ios.kt` (`arc4random_buf`), `PlatformUi.ios.kt` |
| `:androidApp` | `src/main` | `AndroidManifest.xml`, `data_extraction_rules.xml`, `DrakduApplication.kt`, `MainActivity.kt` (async SAF writes on `lifecycleScope` + `Dispatchers.IO`, dynamic MIME `CreateDocumentWithMimeContract`, `.toUri()`, intents), launcher icons/themes |

## 3. Latest Local Verification Results
- `:composeApp:desktopTest`: **63 / 63 passed** (0 failures, 0 errors, 0 skipped)
- `:composeApp:testAndroidHostTest`: **44 / 44 passed** (0 failures, 0 errors, 0 skipped)
- `:composeApp:desktopJar`: **1.85 MB** (`1,944,918` bytes)
- `:androidApp:assembleDebug`: **21.62 MB** (`22,665,207` bytes), **0** `android.permission.INTERNET` matches in merged manifest
- `:androidApp:lintDebug`: **0 errors, 6 pre-existing warnings** (`OldTargetApi`, 3× transitive Bouncy Castle `1.72` `TrustAllX509TrustManager`, `ObsoleteSdkInt`, `MonochromeLauncherIcon`)
- Kotlin deprecation warnings: **0** (all 5 `AndroidPdfEngine` color deprecations resolved)
- `iosMain` compilation: **PASS on GitHub Actions `macos-latest`** (`#51730210317`, `compileKotlinIosSimulatorArm64` succeeded incl. `PackManifestV2Validator.kt`)

## 4. Real Gradle Tasks
- **CI / Routine:** `:composeApp:desktopTest`, `:composeApp:testAndroidHostTest`, `:androidApp:assembleDebug`, `:androidApp:lintDebug`
- **Additional Host Tests:** `:androidApp:testDebugUnitTest` (no unit test sources yet), `:composeApp:desktopTestClasses`
- **Android Lint:** `:androidApp:lint`, `:androidApp:lintDebug`, `:androidApp:lintRelease`, `:androidApp:lintVitalRelease`
- **Desktop Build & Run:** `:composeApp:desktopJar`, `:composeApp:run`, `:composeApp:runDistributable`, `:composeApp:packageUberJarForCurrentOS`, `:composeApp:packageMsi`, `:composeApp:packageDmg`, `:composeApp:packageDeb`, `:composeApp:packageDistributionForCurrentOS`
- **Clean:** `:composeApp:clean`, `:androidApp:clean`, `:composeApp:cleanAllTests`
- **Dependencies:** `:androidApp:dependencies`, `:composeApp:dependencies`, `:androidApp:checkJetifier`
- **iOS (macOS only):** `:composeApp:compileKotlinIosSimulatorArm64`, `:composeApp:iosSimulatorArm64Test`, `:composeApp:iosArm64Binaries`, `:composeApp:iosSimulatorArm64Binaries`

## 5. Shipped Features, Screens & Test Coverage Matrix
| Feature / Screen | Files | Automated Test Coverage |
|---|---|---|
| Home / App Drawer + Global Search (`Ctrl+K`) | `HomeScreen.kt`, `CategoryDrawerOverlay.kt`, `GlobalSearch.kt`, `Main.kt` | `QuickWinsCoreTest` (search ranking); **UI/shortcut untested** |
| PDF Studio — Merge, Split, Compress (Sharp + Scanned/Target KB), Rotate, Security (AES-256 Lock/Unlock), Extract Text, Export Images | `PdfStudioScreen.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest` (merge, split, compress sharp/target KB, lock/unlock/wrong pw, rotate, extractText, exportImages), `PageRangeParserTest` |
| PDF Studio — Per-page Organizer | `PdfStudioScreen.kt`, `PdfModels.kt` (`PageEdit`), `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.organizePagesReordersRotatesAndDeletesIndividually` |
| PDF Studio — Images → PDF (bounded `ImageReader` subsampling on Desktop) | `PdfStudioScreen.kt`, `PdfModels.kt` (`ImagePdfFit`), `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.imagesToPdfCreatesMultiPageDocument`, `imagesToPdfRejectsCorruptFileWithDisplayName` |
| PDF Studio — Watermark & Page Numbers | `PdfStudioScreen.kt`, `PdfModels.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.watermarkAndPageNumbersPreserveContent` |
| PDF Studio — True Redaction (interactive drag-box preview + numeric fields) | `PdfStudioScreen.kt`, `PdfModels.kt` (`RedactionRect`), `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.redactPagesFlattensAndRemovesUnderlyingText`, `redactPagesRejectsOutOfRangePages` |
| PDF Studio — Best-effort `.docx → PDF` | `PdfStudioScreen.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.convertDocxToPdfReadsHeadingsBulletsAndTable`, `convertDocxToPdfRejectsInvalidArchive` |
| Photo Compress & Resize (exact KB + EXIF strip) | `PhotoCompressScreen.kt`, `PhotoModels.kt`, `DesktopPhotoEngine.kt`, `AndroidPhotoEngine.kt` | `DesktopPhotoEngineTest` (3 tests: exact KB target, Passport 413×531, corrupt image) |
| Knowledge Library & Wikipedia Reader + Add Modules / Local Pack Manager (v1 + v2 file-backed foundation + `PackManifestV2Validator`) | `KnowledgeListScreen.kt`, `WikipediaReaderScreen.kt`, `AddModulesSheet.kt`, `KnowledgeLibrary.kt`, `ModuleCatalog.kt`, `PackManager.kt`, `PackManifestV2Validator.kt`, `FilePackBlobStore`, `AndroidPackBlobStore` | `KnowledgeLibraryTest`, `ModuleCatalogTest`, `PackManagerTest` (3 tests), `PackManifestV2ValidatorTest` (5 tests) |
| Notes & Emergency Readiness Checklist + `.md`/`.txt` Export/Import | `NotesScreen.kt`, `Utilities.kt` (`NotesMarkdownCodec`) | `UtilitiesTest`, `QuickWinsCoreTest.notesMarkdownRoundTripAndPlainTextFallback` |
| Emergency Card PDF Export (localized via `strings.xml`) | `NotesScreen.kt`, `CategoryDrawerOverlay.kt`, `DrakduViewModel.kt`, `DesktopPdfEngine.kt`, `AndroidPdfEngine.kt` | `DesktopPdfEngineTest.createEmergencyCardPdfProducesReadableDocument` |
| Unit Converter (8 categories incl. Data, Time, Area) | `ConverterScreen.kt`, `Utilities.kt` | `UtilitiesTest`, `QuickWinsCoreTest.unitConverterSupportsDataTimeAndArea` |
| QR Tool (Text / Wi-Fi w/ masked password toggle / vCard Contact + PNG export) | `QrToolScreen.kt`, `QrEncoder.kt` | `QrAndDiffTest`, `QuickWinsCoreTest.qrVCardAndPngEncodingProduceValidPng` |
| Text Tools (Case, Base64, JSON, CSPRNG Password gen) | `TextToolsScreen.kt`, `TextUtilities.kt` | `TextUtilitiesTest` |
| Calculator | `CalculatorScreen.kt`, `Utilities.kt` (`SimpleCalculator`) | `UtilitiesTest` |
| File Tools (SHA-256 & line diff) | `FileToolsScreen.kt`, `FileToolsCore.kt`, `Sha256.kt` | `Sha256Test`, `QrAndDiffTest` |
| Settings, Theme, Zero-trace History, DeviceTier, DiskPreflight, JobQueue | `SettingsScreen.kt`, `HistoryStore.kt`, `DeviceTier.kt`, `DiskPreflight.kt`, `JobQueue.kt` | `HistoryStoreTest`, `DeviceTierTest`, `DiskPreflightTest`, `JobQueueTest` |
| Local AI / Network info hubs | `LocalAiScreen.kt`, `NetworkScreen.kt` | **Honest placeholder hubs (no inference/networking yet)** |
| iOS Platform Bridge & `IosPdfEngine` | `IosPlatform.kt`, `PlatformUi.ios.kt`, `SecureRandom.ios.kt` | **NOT VERIFIED on Windows (stub engine; macOS CI compile check added)** |

## 6. Regression Checklist (run on every PR / release gate)
- [x] Zero `android.permission.INTERNET` in merged `AndroidManifest.xml` (Bricks #1–#2)
- [ ] Zero Play Services, ML Kit, Firebase, AdMob, analytics, telemetry, downloadable fonts (re-verify on dependency changes)
- [ ] `allowBackup="false"`, `data_extraction_rules.xml`, `dependenciesInfo` stripped (`false`)
- [ ] Zero AGPL/GPL dependencies in `gradle/libs.versions.toml` and runtime dependency trees
- [ ] Zero hardcoded user-visible strings outside `strings.xml`
- [ ] Touch targets `>= 48.dp × 48.dp`, RTL-safe `start`/`end`, `LocalReducedMotion`
- [ ] Home Global Search (`Ctrl+K` / `Cmd+K` on Desktop)
- [ ] PDF Studio: Merge, Split, Compress (Sharp + Target KB), Rotate, Security, Extract Text, Export Images, Images → PDF, Organizer, Watermark, Page Numbers, True Redaction (drag-box + percentage fallback), `.docx → PDF`
- [ ] QR Tool: Text, Wi-Fi (masked password toggle), vCard Contact (escaping), PNG export
- [ ] Notes & Checklist `.md`/`.txt` export/import + localized Emergency Card PDF export
- [ ] Photo Compress & Resize (JPEG/PNG, presets, exact KB target, EXIF/GPS strip)
- [ ] Pack Manager v2 foundation (mandatory SHA-256, disk blob store)
- [ ] Manual low-RAM Android phone QA (rotation, Dark mode, large font scale, `ACTION_VIEW`/`SEND`, cancel + scratch cleanup)
- [ ] Additional visual captures (`Home` Dark mode, `PdfStudioScreen` redaction canvas, `PhotoCompressScreen`); `assets/screenshots/desktop-home-app-library.png` & `assets/brand/social-preview.png` updated.
