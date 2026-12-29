# StockLens Pro — Design System v2.0

## Color Tokens
| Token | Dark (`#090E17`) | AMOLED (`#000000`) | Light (`#F6F8FB`) |
|---|---|---|---|
| `background` | `#090E17` | `#000000` | `#F6F8FB` |
| `surface` | `#111827` | `#080C12` | `#FFFFFF` |
| `surfaceElevated` | `#192233` | `#111722` | `#F1F5F9` |
| `primary` | `#38D9A9` | `#38D9A9` | `#059669` |
| `positive` | `#22C55E` | `#22C55E` | `#16A34A` |
| `negative` | `#F87171` | `#F87171` | `#DC2626` |
| `textPrimary` | `#F1F5F9` | `#F1F5F9` | `#0F172A` |
| `textSecondary` | `#94A3B8` | `#94A3B8` | `#475569` |
| `border` | `#263244` | `#1E293B` | `#D5DEE9` |

`ThemeMode.SYSTEM` automatically maps to `DarkStockLensColors` or `LightStockLensColors` via `isSystemInDarkTheme()`.

## Spacing Scale (`StockLensSpacing`)
`4dp (Xxs)` · `8dp (Xs)` · `12dp (Sm)` · `16dp (Md)` · `20dp (Lg)` · `24dp (Xl)` · `32dp (Xxl)` · `40dp (Xxxl)` · `48dp (Huge)`.

## Reusable v2 Components (`:core:designsystem`)
- `StockLensHairlineDivider` — subtle 0.8dp editorial separator
- `StockLensSearchTriggerBar` — pill-shaped search entry bar
- `StockLensPrivacyToggle` — eye on/off toggle with accessible labels & haptics
- `StockLensAnimatedCount` — `AnimatedContent` vertical slide+fade counter
- `StockLensRangeBar` — 52-week range track with animated glowing marker
- `StockLensSectorPerformanceRow` — animated horizontal sector bar row
- `StockLensThemePreviewCard` — mini window preview swatch cards for Theme selection
