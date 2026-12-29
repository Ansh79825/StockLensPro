# StockLens Pro — Frontend Audit Report

> Audited: 2026-12-29 · Baseline: `v1.1.0` (commit `23affcb`)

## 1. Current UI/UX Problems Identified
- **Card Soup:** `DashboardScreen`, `WatchlistScreen`, `PortfolioScreen`, `ScreenerScreen`, and `StockDetailsScreen` wrap nearly every list item inside identical bordered `TerminalCard` rectangles, reducing scannability and creating visual fatigue.
- **No Motion System:** `MainActivity.kt`'s `NavHost` uses abrupt default swaps with no forward/reverse slide+fade transitions. Filter counts, price updates, and theme switches lack centralized motion tokens.
- **Phone-Only Navigation:** Bottom `NavigationBar` renders across all screen widths; no adaptive `NavigationRail` for tablets/landscape (`>= 600dp`), and no top hairline border separating chrome from content.
- **Missing System Theme Support:** `ThemeMode` only supports `DARK`, `AMOLED`, and `LIGHT`; no `SYSTEM` option honoring `isSystemInDarkTheme()`.
- **No Portfolio Privacy Mode:** Monetary balances are always visible in `PortfolioScreen` (common fintech requirement in public spaces).
- **Missing Undo / Haptics:** Removing a Watchlist item deletes immediately with no Undo snackbar. Key interactive controls lack tactile haptic feedback.
- **Minor Deprecations & Accessibility Gaps:** `Icons.Rounded.CompareArrows` deprecation warnings in `DashboardScreen.kt` and `StockDetailsScreen.kt`. Some compact rows rely heavily on color pills rather than explicit accessible sign descriptions.

## 2. Visual & Palette Direction (v2.0)
- Refined high-contrast dark financial-terminal palette:
  - Background: `#090E17` | Surface: `#111827` | Elevated: `#192233`
  - Primary Accent: `#38D9A9` (mint-emerald) | Positive: `#22C55E` | Negative: `#F87171`
  - Text Primary: `#F1F5F9` | Secondary: `#94A3B8` | Borders: `#263244`
- Dedicated `theme/Spacing.kt`, `theme/Motion.kt`, `theme/Elevation.kt`, plus reusable premium components in `:core:designsystem`.

## 3. Screen-by-Screen Improvement Plan
| Screen | Key v2.0 Upgrade |
|---|---|
| `MainActivity` | Adaptive `NavigationRail` (`>= 600dp`), top hairline bottom bar, filled/outlined icons, smooth `NavHost` transitions |
| `DashboardScreen` | Time-of-day greeting, global search pill bar, non-boxy hairline movers list, visual sector bars, haptic feedback, `AutoMirrored` icon fix |
| `StockDetailsScreen` | Hero price typography, live dot on 52W range bar, clean underline/pill tabs, `AutoMirrored` icon fix, accessible descriptions |
| `ScreenerScreen` | Animated result count (`AnimatedContent`), refined query builder surface, haptic chip toggles |
| `WatchlistScreen` | Hairline compact rows, **Undo Snackbar** on item removal, `animateItem()` smooth list updates |
| `PortfolioScreen` | **Privacy Mode** eye toggle (`₹••••••`), hero balance hierarchy, hairline holdings list |
| `MarketsScreen` | Refined treemap contrast & visual sector bar comparison |
| `SettingsScreen` | **Visual Theme Preview Swatch Cards** (`System`, `Dark`, `AMOLED`, `Light`), Privacy Mode toggle |
| `web-demo/index.html` | Updated `#090E17` / `#38D9A9` palette + Portfolio Privacy Mode toggle |

## 4. Implementation Priorities
1. Design system tokens (`Spacing`, `Motion`, `Color`, `Components`) + `ThemeMode.SYSTEM` + Privacy Mode preference
2. Adaptive navigation + smooth transitions in `MainActivity.kt`
3. Core screen polish (`Dashboard`, `Portfolio`, `Watchlist`, `StockDetails`, `Screener`, `Markets`, `Settings`)
4. Documentation (`DESIGN_SYSTEM.md`, `ANIMATION_GUIDE.md`, `FRONTEND_LEARNING_GUIDE.md`, `FRONTEND_CHANGELOG.md`)
5. Compile, run unit tests, assemble `v2.0.0` APK, push & publish release!
