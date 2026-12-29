# Frontend Changelog — StockLens Pro

## [2.0.0] — 2026-12-29
### Added
- Refined v2.0 financial-terminal palette (`#090E17`, `#111827`, `#192233`, `#38D9A9`, `#22C55E`, `#F87171`).
- `ThemeMode.SYSTEM` honoring Android system dark/light preference.
- Modular tokens: `theme/Spacing.kt`, `theme/Elevation.kt`, `theme/Motion.kt`.
- Premium components: `StockLensHairlineDivider`, `StockLensSearchTriggerBar`, `StockLensPrivacyToggle`, `StockLensAnimatedCount`, `StockLensRangeBar`, `StockLensSectorPerformanceRow`, `StockLensThemePreviewCard`.
- **Adaptive Navigation:** `NavigationRail` on tablets/landscape (`maxWidth >= 600.dp`) and hairline-bordered filled/outlined `NavigationBar` on phones.
- Smooth `NavHost` enter/exit/pop transitions (`StockLensMotion`).
- **Portfolio Privacy Mode** persisted via DataStore (`₹••••••` toggle on Portfolio & Settings).
- **Watchlist Undo Snackbar** when removing stocks.
- Personalized time-of-day greeting (`Asia/Kolkata`) + search pill on Dashboard.
- Animated live marker dot on Stock Details 52-week range bar.
- Animated matching stock count on Screener.
- Visual animated sector performance bars on Markets screen.
- Visual mini-window theme preview swatch cards on Settings screen.
- Fixed `Icons.AutoMirrored.Rounded.CompareArrows` deprecation warnings.
- Updated `web-demo/index.html` to match v2.0 palette and Privacy Mode toggle.
