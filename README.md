# Synthetic Signals AI — Native Android App (Kotlin + Jetpack Compose)

Market-analysis and rule-based signals application for Deriv synthetic indices.
Read-only public market data (`wss://api.derivws.com/trading/v1/options/ws/public`).
Never places trades, executes orders, or handles deposits/withdrawals.

## Open & Build in Android Studio
1. Open the `android/` directory in Android Studio Ladybug or newer.
2. Sync Gradle (AGP 8.7.3, Kotlin 2.1.0, Compose BOM 2024.12.01, Room 2.6.1, OkHttp 4.12.0).
3. Run on a physical device (e.g., Samsung Galaxy A05s) or Android Emulator (API 26+).
