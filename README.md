<div align="center">

# 🌿 TrackBrat

**A modern, open-source nutrition & hydration tracker for Android.**

Dark, minimalist, glassmorphic. Fast, offline-first, privacy-respecting.

</div>

---

## ✨ Features

- **Today screen** — animated water & protein shake tiles with ambient back-lighting, total nutrition hero, daily vitamins card, protein quality radar
- **Food search** — searches Open Food Facts (100k+ foods) with a bundled offline catalog of common foods
- **Barcode scanning** — point your camera at any product barcode to log it instantly
- **Diary** — meal-by-meal food journal with macros and micronutrients, correct energy-balance banner (Goal + Burn − Eaten = Left)
- **Trends** — charts for calories, macros, hydration, and body weight over time
- **Protein profile** — protein quality radar (per-amino-acid coverage) and supplement tracking
- **Health Connect** — reads workouts, calories burned, and body weight; writes nutrition, hydration, and weight entries back (only with your permission); bulk 30-day history backfill on first sync
- **Offline-first** — everything is stored locally (Room database + DataStore); no account needed, no data leaves your device except Open Food Facts lookups; food photos are cached for offline display
- **Theme engine (v1.2)** — 10 themes: Matte Graphite, Daylight, Neon, Blossom 🌸, Ocean, Forest, 3 colour-blind-safe sets (protan / deutan / tritan) and a fully custom 3-accent theme; applied instantly from Settings with frosted-glass preview tiles
- **In-app updates** — Settings → App Updates checks this repo's GitHub releases, downloads the APK and prompts to install (or opens the release page)

## 🌿 Supplements (v1.1.0)

- **Schedules** — show a supplement every day, only on picked days of the week, or every N days (e.g. every 3rd day)
- **Icons** — pick a 💧 drink or 💊 medicine icon per supplement
- **Add with water** — taking the supplement also logs a set amount of water automatically
- **Label content** — enter what the supplement really contains (e.g. `vitamin d:25mcg, b12:100mcg`) and the Daily Vitamins card uses your numbers instead of guesses
- **Consumed look** — taken supplements fade out and their name is crossed off
- **Editable & removable** — long-press any supplement (including the defaults) to edit or remove it

## 📸 Screenshots

<div align="center">
<img src="public/assets/aistudio/IMG_20261227_181141.jpg" width="280" alt="TrackBrat Today screen" />
<img src="public/assets/aistudio/IMG_20261227_181151.jpg" width="280" alt="Water, protein shaker & supplements tiles" />
<img src="public/assets/aistudio/IMG_20261227_181211.jpg" width="280" alt="Supplements checklist" />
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

Download `TrackBrat-v1.2.1-debug.apk` from the [Releases](../../releases) page
and open it on your phone (allow "Install from unknown sources" when prompted).
Requires Android 8.0+ (minSdk 26).

## 🆕 v1.2.1 — Measurements, Readability & Glass Panels

- **Body measurements now really save** — fixed the locale bug that silently
  reverted edited height/weight/neck/waist/hip/body-fat values (fields were
  pre-filled in comma-decimal format but parsed dot-only, so Save wrote the
  OLD value back); height keeps its decimal fraction; weight edited in
  Settings is now also written to the weight log so the Today card & Trends
  charts update immediately; invalid input shows an error instead of failing
  silently, and the Log Bodyweight dialog validates too
- **Readability sweep for every theme** — activity & fitness-goal chips get
  explicit colors (no more white-on-white buttons), the home 7-day strip and
  diary week selector, chart labels, axis text, and recessed rings/tracks all
  follow the theme; the Daylight theme's muted text was darkened to a 6.8:1 AA
  pair; dead code in the theme's on-secondary role fixed
- **Colour-blind-safe vitamin sources** — the Daily Vitamins & Protein Quality
  cards now colour plant / animal / supplement contributions with a dedicated
  Okabe-Ito-derived trio (green / orange / blue) that stays distinguishable
  under protan, deutan & tritan vision AND re-tunes with every theme
- **Frosted glass + haze on the vessel panels** — the water bottle panel gets
  a blue haze glow and frosted-glass sheen; the protein shaker panel gets the
  same treatment tinted to the protein drink colour, which changes with the
  theme (copper, blossom pink, neon orange…)
- **Light themes de-blacked** — hard-coded graphite tracks, plates and discs
  (meal dial, sugar/sodium rings, macro bars, food placeholder plates) now
  render as soft neutral grays in light themes instead of glare-black

## 🆕 v1.2.0 — Themes, Ambiance & Fixes

- **Theme engine** — 10 themes (Matte Graphite, Daylight, Neon, Blossom 🌸, Ocean, Forest, 3 colour-blind-safe sets, Custom 3-accent) applied instantly from Settings with frosted-glass preview tiles; every preset is contrast-checked so text stays readable
- **Ambiance lighting** — shuttle-blue backlight behind the water bottle and light-orange behind the protein shaker, with clean card edges
- **Foggy stained-glass supplement dialog** — the add/edit supplement page is now a polished glass card
- **Frosted-glass supplement popup** — long-press a supplement for a rounded glass box with Edit and Delete
- **Sticky meal category** — adding food to Dinner keeps you on Dinner instead of snapping back to Lunch
- **Protein quality radar fixed** — scores above 100% now plot correctly on the 0–150% scale and the chart follows the active theme
- **Settings that actually save** — one "Save Everything" button persists body profile, targets and theme; daily requirements recompute live as body values change
- **Contrast fixes** — snackbar, chips and dialogs now use explicit colors (no more white-on-white on older devices)

## 🤝 License

Released under the [MIT License](LICENSE) — free to use, modify, and
redistribute. Open-source forever. 🌿

## 🙏 Credits

- Food data from [Open Food Facts](https://openfoodfacts.org) (Open Database License)
- Built with Jetpack Compose, Room, Retrofit, CameraX, and ML Kit barcode scanning
- Originally generated with Google AI Studio, rebranded to TrackBrat and open-sourced
