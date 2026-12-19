# Drakdu iOS Design System

Sleek, quiet, Apple HIG-inspired mobile UI for **Drakdu** — an offline-first all-in-one survival, knowledge, local AI, utility, and mesh-networking app.

## Aesthetic Philosophy
- **Calm, tactile iOS clarity:** Feels like a native first-party Apple app (App Library, Notes, Books, Settings, AirDrop). Crisp geometry, generous breathing room, whisper-quiet hierarchy.
- **Strict zero-slop discipline:** NO status pills ("Ready to go offline", "100% Private", "Local Active"), NO pulsing dots, NO fake telemetry/CPU/RAM gauges, NO marketing footers, NO redundant "Open ->" buttons inside cards, NO neon/cyberpunk gradients, NO glass-over-busy-blobs clutter.
- **Restraint over decoration:** Every pixel earns its place. One clear primary action per screen. Content, icons, and whitespace do the work.

## Color Tokens (Light Mode Primary)
- **Canvas (grouped background):** `#F2F5F6` (cool porcelain mist)
- **Elevated Surface / Card:** `#FFFFFF` (crisp pure white squircles)
- **Subtle Fill (inputs, icon wells, secondary pills):** `#E8EEF0`
- **Translucent Chrome (nav & floating dock):** `rgba(248, 250, 251, 0.82)` with `backdrop-filter: blur(24px)`
- **Hairline Border:** `rgba(18, 35, 40, 0.08)` (`0.5px` / `1px` crisp iOS separator)
- **Primary Text:** `#111E22`
- **Secondary Text:** `#5C6F76`
- **Tertiary / Placeholder Text:** `#8B9CA2`
- **Primary Accent (Drakdu Slate-Teal):** `#1A5A64` (used sparingly for key interactive states, active tab, send button, and links)
- **Primary Accent Soft Tint:** `#E3EFF1`

### Muted Category Icon Tints (Desaturated, refined)
- **Knowledge:** tint `#E3ECF2`, stroke `#265371`
- **Local AI:** tint `#E4ECEB`, stroke `#1A5A64`
- **Files:** tint `#E8EBF4`, stroke `#3C4B74`
- **Network:** tint `#E2EFEA`, stroke `#22614B`
- **Utilities:** tint `#F0ECE6`, stroke `#6C5A41`
- **Survival:** tint `#F2E7E5`, stroke `#7B423D`

## Typography
- **Font:** SF Pro Display / SF Pro Text fallback to **Plus Jakarta Sans** / **Inter** (`-apple-system, BlinkMacSystemFont, "Plus Jakarta Sans", sans-serif`).
- **Editorial Reader font:** New York / Georgia serif strictly inside offline Wikipedia article prose for effortless long-form reading.
- **Large Title:** `34px`, Bold (`700`), tracking `-0.03em`, line-height `1.12`
- **Sheet / Modal Title:** `20px`, SemiBold (`600`), tracking `-0.02em`
- **Category Label:** `13px`, SemiBold (`600`), centered or clean start-aligned
- **Row Title / Body:** `16px`, Regular (`400`) or Medium (`500`), line-height `1.35`
- **Meta / Size Caption:** `13px`, Regular (`400`), color `#5C6F76`

## Geometry & Spacing
- **Device frame:** iPhone 16 Pro mobile viewport (`390 × 844`), authentic iOS status bar (`9:41`, minimal signal/battery) and subtle home indicator pill (`134 × 5`).
- **Screen horizontal margin:** `20px`
- **Squircle radii:** Folder cards `26px`, inner mini-app icons `12px`, expanded tool icons `16px`, grouped list cards `18px`, search/composer pills `999px`.
- **Elevation:** Ultra-subtle ambient lift only (`0 2px 12px rgba(18, 35, 40, 0.04)`), paired with `0.5px` hairline border. Never heavy drop shadows.
- **Touch targets:** Minimum `44 × 44px` (`48px` preferred) on all interactive controls.

## Iconography
- Thin-to-medium rounded stroke monochrome line icons matching Apple SF Symbols (`1.75px` stroke width, rounded caps/joins).
- Zero glossy 3D icons, zero emoji icons, zero filled neon circles.

## Navigation Pattern
- **App Drawer Home:** Large `Drakdu` title + crisp circular `+` icon button (top right, opens Install Modules sheet). Subtle rounded search pill directly below. 2-column grid of categorized App Library folder cards (each containing a neat 2×2 grid of app icons inside) that expand on tap into a clean category drawer.
- **Floating Bottom Pill:** Translucent compact iOS pill dock with 3 quiet tabs only: `Drawer`, `AI`, `Network` (no text overload, clean icon + tiny label, subtle active tint).
