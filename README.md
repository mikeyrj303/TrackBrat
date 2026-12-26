<div align="center">

# 🌿 TrackBrat

**A modern, open-source nutrition & hydration tracker for Android.**

Dark, minimalist, glassmorphic. Fast, offline-first, privacy-respecting.

</div>

---

## ✨ Features

- **Today screen** — animated water & protein shake tiles, total nutrition hero, daily vitamins card, protein quality radar
- **Food search** — searches Open Food Facts (100k+ foods) with a bundled offline catalog of common foods
- **Barcode scanning** — point your camera at any product barcode to log it instantly
- **Diary** — meal-by-meal food journal with macros and micronutrients, correct energy-balance banner (Goal + Burn − Eaten = Left)
- **Trends** — charts for calories, macros, hydration, and body weight over time
- **Protein profile** — protein quality radar (per-amino-acid coverage) and supplement tracking
- **Health Connect** — reads workouts, calories burned, and body weight; writes nutrition, hydration, and weight entries back (only with your permission); bulk 30-day history backfill on first sync
- **Offline-first** — everything is stored locally (Room database + DataStore); no account needed, no data leaves your device except Open Food Facts lookups; food photos are cached for offline display
- **Dark glass UI** — matte black surfaces, translucent glass sheen, ambient emerald glow, clean typography
- **In-app updates** — Settings → App Updates checks this repo's GitHub releases, downloads the APK and prompts to install (or opens the release page)

## 🌿 Supplements (v1.1.0)

- **Schedules** — show a supplement every day, only on picked days of the week, or every N days (e.g. every 3rd day)
- **Icons** — pick a 💧 drink or 💊 medicine icon per supplement
- **Add with water** — taking the supplement also logs a set amount of water automatically
- **Label content** — enter what the supplement really contains (e.g. `vitamin d:25mcg, b12:100mcg`) and the Daily Vitamins card uses your numbers instead of guesses
- **Consumed look** — taken supplements fade out and their name is crossed off
- **Editable & removable** — long-press any supplement (including the defaults) to edit or remove it

## 📸 Screenshot

<div align="center">
<img src="public/assets/aistudio/Screenshot_2026-12-26-15-41-28-923_com.gymmane.app_cd32ee38.jpg" width="280" alt="TrackBrat Today screen" />
</div>

## 🔧 Building from source

**Prerequisites:** [Android Studio](https://developer.android.com/studio) (or a terminal with JDK 11+, Android SDK 36)

```bash
git clone https://github.com/<your-user>/TrackBrat.git
cd TrackBrat
```

**In Android Studio:** open the project, let it sync, then Run ▶.

**On the command line:**

```bash
./gradlew assembleDebug
```

The debug APK is signed with the bundled `debug.keystore` and appears at
`app/build/outputs/apk/debug/app-debug.apk`.

### Optional: Gemini API key

The app has no server-side dependency by default. If you want to enable the AI
features scaffolded by the original AI Studio export, create a `.env` file in
the project root:

```bash
cp .env.example .env
# then set GEMINI_API_KEY=... in .env
```

The `.env` file is git-ignored, so your key never leaves your machine.

## 📦 Installing the APK

Download `TrackBrat-v1.0.0-debug.apk` from the [Releases](../../releases) page
and open it on your phone (allow "Install from unknown sources" when prompted).
Requires Android 8.0+ (minSdk 26).

## 🤝 License

Released under the [MIT License](LICENSE) — free to use, modify, and
redistribute. Open-source forever. 🌿

## 🙏 Credits

- Food data from [Open Food Facts](https://openfoodfacts.org) (Open Database License)
- Built with Jetpack Compose, Room, Retrofit, CameraX, and ML Kit barcode scanning
- Originally generated with Google AI Studio, rebranded to TrackBrat and open-sourced
