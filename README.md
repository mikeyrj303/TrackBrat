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
- **Backup & restore (v1.3)** — one-file JSON backup, selective restore, CSV export and import from other trackers or Health Connect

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

The debug APK is signed with the bundled `debug.keystore` (tracked in this repository
since v1.3.0 so builds from any machine share one signature) and appears at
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

Download `TrackBrat-v1.3.0-debug.apk` from the [Releases](../../releases) page
and open it on your phone (allow "Install from unknown sources" when prompted).
Requires Android 8.0+ (minSdk 26).

> **⚠️ One-time reinstall for v1.3.0.** Releases up to v1.2.1 were signed with a
> debug key that only existed on the machine that built them and was never added to
> this repository. From v1.3.0 on, the debug keystore ships in the repo
> (`debug.keystore`, credentials `android` / `androiddebugkey`) so every build shares
> one signature and the in-app updater can install over an existing copy. Because
> Android refuses to install an APK signed with a different key over an installed app,
> the **first** move to v1.3.0 needs a manual step:
>
> 1. Export a backup first if you can (Settings → Backup everything) — or rely on
>    Health Connect, which keeps the nutrition, hydration and weigh-in records the app
>    wrote and can re-import them (Settings → Import from other apps → Health Connect).
> 2. Uninstall the old TrackBrat, then install `TrackBrat-v1.3.0-debug.apk`.
>
> Future updates install over v1.3.0 normally.

## 🆕 v1.3.0 — Weigh-in Rules, Fullscreen History & Backups

- **One weigh-in per day** — logging a weight for a day that already has one edits that
  entry instead of adding a second row (a unique index in the database enforces it, and
  existing duplicate days are collapsed on upgrade). Health Connect sync keeps the latest
  reading per day and never overrides a manual entry. Weigh-ins can be edited or deleted
  — with a confirmation warning — from the new fullscreen history or Trends.
- **Weight logging bug fixed** — completing the body-profile setup wizard or saving
  Settings no longer logs a weigh-in unless the weight actually changed.
- **Settings weight follows your weigh-ins** — logging a weight by hand or syncing one
  from Health Connect updates the body-profile weight in Settings; the card says so.
- **Body profile edit mode** — the card is read-only until you press **Edit**. While
  editing, a *Changes* list shows only the values that differ (old → new); **Save**
  applies exactly those and **Cancel** discards the draft. The big "Save Everything"
  button became "Save Targets & Preferences" (body values no longer ride along).
- **Remove mis-tapped water** — every quick drink offers **Undo** in the snackbar;
  holding the water glass (or opening its ⋯ menu) lists the day's drinks for individual
  removal and "Undo last drink". Undoing also retracts the matching Health Connect record.
- **Delete meal plans directly** — each plan on the Today card has a delete button (with
  a confirmation), in addition to the Foods tab.
- **Diary date picker** — the Diary tab always opens on today; a date bar above the week
  strip opens a Material 3 year / month / day picker themed to match the app, plus a
  "Today" shortcut when you are browsing another day.
- **Navigation fix** — tapping the current tab scrolls it back to the top, switching
  tabs lands at the top, and widgets on the Today screen (meal rows, collections, charts)
  now use proper tab navigation so the selected tab always matches what you see.
- **Fullscreen history** — the BODYWEIGHT and THIS WEEK cards (and Trends → Body Weight)
  gained a single-icon ⛶ button. It opens a near-fullscreen frosted-glass sheet with a
  pinned close button, six shortcuts (1W · 1M · 3M · 6M · 1Y · Max), a chart that glides
  smoothly between ranges, and every log below: weigh-ins are editable/deletable and
  calorie days open in the Diary or can be cleared — each action asks for confirmation.
- **Backup, restore & import** (Settings → Backup, Restore & Import)
  - *Backup everything* writes one JSON file with your profile, targets, diary, drinks,
    shakes, weigh-ins, supplements, meal plans, meal prep, workouts and settings.
  - *Restore* lets you pick sections and choose **Merge** (keep existing rows) or
    **Replace**.
  - *Spreadsheet export* of the weight log and food diary as CSV.
  - *Import from other apps*: weight-history CSVs and food-diary CSVs (MyFitnessPal,
    Cronometer, Libra, Withings, … — columns are detected by name, dates and units are
    handled with overrides for ambiguous day/month order and lb/kg), plus a Health
    Connect import that pulls nutrition, hydration and weigh-in records written by any
    app and skips anything you already have.
- **Database upgrade** — schema v6 adds the one-per-day weigh-in index.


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
