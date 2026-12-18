# Drakdu Design System — Calm Sanctuary UI (v2)

Grounded with open-source MIT `ui-ux-pro-max-skill` patterns (`Bento Box Grid` + `Soft UI Evolution` + `Plus Jakarta Sans`), tuned specifically for Drakdu's calm coastal identity.

All values live in [CalmTokens.kt](composeApp/src/commonMain/kotlin/io/github/aniketsinghwork/drakdu/ui/theme/CalmTokens.kt) and are enforced by [.agents/skills/calm-compose-ui/SKILL.md](.agents/skills/calm-compose-ui/SKILL.md).

## 1. Visual Identity & Atmosphere

- **Surface wash:** Luminous icy sky-mist fading into calm off-white porcelain (`#CDE5EE → #E4F1F4 → #F3F7F7`) with subtle top-end aqua and lower warm radial halos. Restful deep coastal twilight in Dark mode (`#102830 → #0E1D23 → #0B1316`).
- **Primary accent:** Deep slate-teal (`#1A5A64` light / `#77C1CA` dark).
- **Muted coastal icon-tile accents:** Calm, desaturated tints per tool (`toolMerge` glacier teal, `toolSplit` sky mist, `toolCompress` sea sage, `toolSecurity` indigo mist) — never neon or rainbow.
- **No urgency:** No pulsing dots, no promo ribbons, no greyed-out "Coming soon" cards on Home.

## 2. Typography (Offline-Bundled SIL-OFL)

Bundled locally in `composeApp/src/commonMain/composeResources/font/` with zero network fetches:
- **Plus Jakarta Sans** (`Regular`, `Medium`, `SemiBold`, `Bold`) + `OFL.txt` (`SIL-OFL-1.1`).
- Scale: `displayTitle` (`32.sp` Bold, `-0.6.sp`), `screenTitle` (`26.sp` Bold), `cardTitle` (`17.sp` SemiBold), `sectionTitle` (`15.sp` SemiBold), `body` (`15.sp`), `bodySmall` (`13.5.sp`), `label` (`14.sp` SemiBold), `caption` (`12.sp` Medium).

## 3. Adaptive Layout & Depth

- **Home (`>= 640.dp`):** Unified header (`DrakduBrandMark` + `"Drakdu"` + `OfflineReadyBadge` + Settings icon) → **2×2 Bento Grid** → compact drag-and-drop / quick-open bar → quiet privacy footer.
- **Home (`< 640.dp`):** Clean vertical stack (`14.dp` gaps).
- **Depth:** `24.dp` squircle cards with soft slate-teal-tinted shadows (`8.dp` resting → `18.dp` hover on Desktop) + crisp hairline border (`outlineSoft` → `outlineHover`).
- **Tool screens:** Show `CalmDropzoneCard` + mode `CalmOptionCard` preview immediately (never hollow empty screens). Multi-word choices use vertical selectable cards; short 1–2 word toggles use `CalmSegmentedToggle`.
- **Result feedback:** Visual **Before → After** proportional size comparison bar.

## 4. Accessibility, Desktop Craft & Motion

- **Touch targets:** `>= 48.dp × 48.dp` everywhere; button alternatives for drag-and-drop and reordering.
- **Contrast:** `>= 4.5:1` verified independently for Light and Dark modes (`textSecondary` `#475D64` light / `#A0B6BC` dark).
- **Desktop:** Hover lift, `PointerIcon.Hand`, native OS file dialogs (`java.awt.FileDialog`), window drag-and-drop, centered window with custom app icon.
- **Motion:** `150ms` hover, `220ms` standard transition, collapsed to `0ms` when `LocalReducedMotion.current` is true.
- **Localization & RTL:** 100% of visible UI text in `composeResources/values/strings.xml`; `start`/`end` spacing only.
