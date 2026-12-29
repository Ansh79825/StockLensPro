# StockLens Pro — Frontend Modernization Learning Guide (Hinglish)

> Ye guide actual v2.0 Compose frontend improvements ko beginner-friendly Hinglish mein samjhati hai!

## 1. Design Tokens (`Spacing.kt`, `Motion.kt`, `Theme.kt`)
- **Ye kya hai?** Har screen mein random `13.dp`, `#123456`, ya `300ms` likhne ke bajaye humne saari values central files mein rakhi hain.
- **Iski zarurat kyu hai?** Agar kal primary brand color badalna ho to 50 files nahi, sirf `Theme.kt` mein 1 line badalni padti hai!
- **Actual files:**
  - `core/designsystem/src/main/java/com/stocklens/pro/core/designsystem/theme/Spacing.kt`
  - `core/designsystem/src/main/java/com/stocklens/pro/core/designsystem/theme/Motion.kt`
  - `core/designsystem/src/main/java/com/stocklens/pro/core/designsystem/Theme.kt`

## 2. Adaptive Navigation (`MainActivity.kt`)
- **Ye kaise kaam karta hai?** `BoxWithConstraints` screen ki `maxWidth` check karta hai:
  - Phone (`< 600.dp`) → sleek bottom `NavigationBar`
  - Tablet / Landscape (`>= 600.dp`) → side `NavigationRail`
- **Benefit:** Ek hi app phone, foldable aur tablet sab par native feel deta hai!

## 3. Centralized Motion (`StockLensMotion`)
- `NavHost` par `enterTransition`, `exitTransition`, `popEnterTransition`, `popExitTransition` lagane se har screen navigation smooth slide + fade ke saath hoti hai (bilkul iOS/Stripe/Revolut jaisa!).
- `StockLensAnimatedCount` `AnimatedContent` use karke Screener result count ko vertically slide + fade karta hai.

## 4. Portfolio Privacy Mode (DataStore Persistence)
- Public metro/office mein apna ₹ balance hide karne ke liye `privacyMode: Boolean` ko `UserPreferencesDataSource` (DataStore) mein save kiya hai.
- `PortfolioScreen` aur `SettingsScreen` dono same DataStore flow read karte hain — ek jagah toggle karo to turant doosri jagah update ho jaata hai!

## 5. Undo Pattern (`WatchlistScreen.kt`)
- Delete hone par user ko dar nahi lagta kyuki `SnackbarHost` turant **"Undo"** button dikhata hai — tap karte hi stock wapas add ho jaata hai! (Nielsen usability heuristic: *User Control and Freedom*.)

## 6. Eliminating "Card Soup"
- Har row ko dabbe (card) mein band karne se screen heavy lagti hai. `StockLensHairlineDivider` (0.8dp subtle line) aur typography hierarchy se UI airy, premium aur fast-scanning banta hai!
