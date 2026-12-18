## Summary

What does this PR change and which brick does it belong to?

## Privacy, Licensing & UI Checklist

- [ ] No Google Play Services, ML Kit, Firebase, ads, telemetry, or downloadable fonts added
- [ ] No `android.permission.INTERNET` added (Bricks #1–#2)
- [ ] Dependencies are permissive only (Apache-2.0 / MIT / BSD / ISC / SIL-OFL) — no AGPL/GPL
- [ ] Source files are never overwritten silently; passwords use `CharArray` with `wipe()` in `finally`
- [ ] Heavy work streams via scratch dir, checks `DiskPreflight`, and cleans up in `finally`
- [ ] Zero hardcoded UI strings (added to `composeResources/values/strings.xml`)
- [ ] UI follows `.agents/skills/calm-compose-ui/SKILL.md` (48dp targets, RTL-safe, reduced motion, Light & Dark screenshots attached if UI changed)

## Verification

Paste exact command results:
- `desktopTest`:
- `androidApp:assembleDebug`:
- iOS note (if applicable):
