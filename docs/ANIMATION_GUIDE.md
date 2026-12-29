# StockLens Pro — Animation & Motion Guide

Centralized in `core/designsystem/src/main/java/com/stocklens/pro/core/designsystem/theme/Motion.kt`.

## Motion Duration Tokens
| Token | Duration | Usage |
|---|---|---|
| `INSTANT_MS` | `100ms` | Haptic/press response |
| `SMALL_MS` | `180ms` | Chips, counters, border tint changes |
| `COMPONENT_MS` | `260ms` | Pop-enter transitions, modals |
| `SCREEN_MS` | `320ms` | Forward `NavHost` transitions |
| `COMPLEX_MS` | `440ms` | 52W range dot & sector bar fills |

## Screen Transition Flow
```mermaid
flowchart LR
    TabA["Current Screen"] -->|fadeOut 180ms| Out["Exit"]
    TabB["Next Screen"] -->|fadeIn 320ms + subtle slideX| In["Enter"]
```
- Uses `FastOutSlowInEasing` consistently.
- Zero distracting continuous price blinking.
- Subtle `HapticFeedbackType.TextHandleMove` on tab switches, privacy toggle, and theme swatch taps.
