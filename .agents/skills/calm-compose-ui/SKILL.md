---
name: calm-compose-ui
description: Design tokens, typography, adaptive bento layout, hover/focus craft, shared components, tone rules, and accessibility guardrails for every Drakdu Compose Multiplatform screen (grounded with ui-ux-pro-max-skill MIT patterns).
---

# Calm Compose UI Skill (Drakdu v2)

Use this skill whenever you add or edit any screen, card, dialog, badge, or component in Drakdu.

## 1. Visual Direction (Calm Sanctuary × Soft Bento Evolution)

- **Atmosphere:** Luminous icy sky-mist → warm off-white porcelain canvas with subtle ambient top-end aqua & lower warm halos (`SanctuaryScaffold`). Deep coastal twilight wash in Dark mode.
- **Typography:** Offline-bundled **Plus Jakarta Sans** (`SIL-OFL-1.1`, `composeResources/font/plusjakartasans_*.ttf`) — zero runtime font network fetches. Never fall back to unstyled system sans.
- **Depth without clutter:** `24.dp` squircle cards (`surfaceCard`) with subtle slate-teal-tinted ambient shadows (`shadowElevation = 6.dp` resting, `12.dp` hovered on Desktop) + crisp hairline borders (`outlineSoft` → `outlineHover` on hover).
- **Color discipline:** Deep slate-teal primary CTA accent (`#1A5A64` light / `#77C1CA` dark), plus 4 subtle muted coastal icon-tile accents (`toolMerge`, `toolSplit`, `toolCompress`, `toolSecurity`) — never neon, never rainbow, never urgent red badges.
- **Zero clutter:** No pulsing indicators, no promo ribbons, no "Coming soon" tiles on Home, no stacked redundant taglines.

## 2. Adaptive Layout & Desktop Craft

- **Home (`>= 640.dp`):** Unified brand header (`DrakduBrandMark` + `"Drakdu"` + inline `OfflineReadyBadge` + Settings icon) → 1-line subtitle → **2×2 Bento Grid** of generous squircle tool cards → compact drag-and-drop / quick-open bar → quiet privacy footer line.
- **Home (`< 640.dp`):** Clean single-column vertical stack with `14.dp` spacing rhythm.
- **Desktop interactions (mandatory on interactive surfaces):**
  - Subtle hover lift (`6.dp → 12.dp`) + border tint + `surfaceCardHover` background within `150ms` (or `0ms` under `LocalReducedMotion`).
  - `PointerIcon.Hand` cursor on clickable cards/buttons.
  - Native OS file pickers (`java.awt.FileDialog` on Windows/macOS) — never legacy Swing `JFileChooser`.
  - Drag-and-drop PDF intake on the window, **always paired with a button alternative** (WCAG 2.2 AA).

## 3. Component Rules (Always Reuse)

Import from `io.github.aniketsinghwork.drakdu.ui.theme.*` and `io.github.aniketsinghwork.drakdu.ui.components.*`:

- `SanctuaryScaffold` — atmospheric gradient + radial halos + safe-area insets + centered max width (`920.dp` on Home bento, `740.dp` on tool flows).
- `DrakduBrandMark` — layered folded-document brand squircle.
- `CalmToolCard` — `24.dp` bento tile with muted tinted icon container, title, concise description, hover lift/border, and subtle `"Open →"` cue.
- `CalmOptionCard` — selectable vertical radio card (title + 1-line subtitle + calm check circle). **Mandatory for multi-word mode choices!**
- `CalmSegmentedToggle` — **1–2 word labels ONLY** (`Unlock | Lock`, `System | Light | Dark`, `Gentle | Balanced | Smaller`). Never wrap multi-word phrases inside horizontal pills.
- `CalmDropzoneCard` — inviting file-picker hero card shown inside tool screens before a file is chosen (soft tinted surface + dashed rounded border + icon + button).
- `CalmSectionCard`, `CalmFileRow`, `CalmCallout`, `CalmPrimaryButton` (`52.dp`), `CalmSecondaryButton` (`48.dp`), `CalmSwitchRow`, `CalmTextField`, `CalmPasswordField`.
- `OfflineReadyBadge`, `CalmProgressCard`, `CalmResultCard` (with visual **Before → After** size bar).

## 4. Screen Craft Checklist (Pre-Delivery)

- [ ] **Zero hardcoded UI strings** — 100% in `composeResources/values/strings.xml`.
- [ ] **Zero emojis as structural icons** — cohesive rounded `CalmIcons` vectors only (uniform `1.8` stroke).
- [ ] **>= 48.dp touch targets** & button alternatives for every drag/drop/reorder interaction.
- [ ] **Contrast >= 4.5:1** independently checked in BOTH Light & Dark modes.
- [ ] **RTL-safe** (`start`/`end` only).
- [ ] **Reduced motion** (`LocalReducedMotion.current` collapses durations to `0ms`).
- [ ] **Never hide the entire screen behind an empty file picker box** — show the calm mode preview below the dropzone so the screen immediately communicates what it does.
- [ ] **Flat layout hierarchy** — avoid unnecessary wrapper `Box`/`Column` nesting and keep `Arrangement.spacedBy(...)` on the 4/8dp rhythm.
- [ ] **Visual inspection:** Capture or view the rendered app screen after major UI changes before shipping.
