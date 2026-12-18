# Security Policy

Privacy and local security are core to Drakdu.

## Security Guarantees (Brick #1)

- **Zero network permission** (`android.permission.INTERNET` is not declared in `AndroidManifest.xml`).
- **Zero telemetry / third-party SDKs** (no Play Services, ML Kit, Firebase, ads, or analytics).
- **Backup exclusions** (`allowBackup="false"` + `data_extraction_rules.xml` on Android; `NSURLIsExcludedFromBackupKey` helper on iOS).
- **Password hygiene** — passwords are wrapped in `PasswordChars` (`CharArray`), never logged or persisted, and wiped in `finally`.
- **Save-as-new-file** — source PDFs are never overwritten silently.
- **Deterministic temp cleanup** — job scratch files are wiped immediately after each task and orphaned dirs are swept on launch.

## Future Pack Verification (Brick #3+)

When optional downloadable packs ship in Brick #3, they will use HTTPS `GET`-only requests and require both **Ed25519 signature** verification (pinned public key) and **SHA-256** digest verification — for both remote downloads and manual `.pack` imports.

## Reporting a Vulnerability

If you discover a security or privacy issue (for example: temp file leakage, password retention, unintended network permission, path traversal, or malformed-PDF crash/OOM), please avoid opening a public issue with exploit details.

Instead, report it privately via **GitHub Security Advisories** (`Security` tab → *Report a vulnerability*) on this repository, or include reproduction steps with an anonymized sample file.

We aim to acknowledge reports within a few days and publish a fix note once resolved.
