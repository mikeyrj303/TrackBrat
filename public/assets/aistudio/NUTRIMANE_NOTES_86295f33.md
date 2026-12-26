# TrackBrat build status

## Saved
- `TrackBrat-source.zip` — full Flutter source for the merged nutrition app

## What works in the source
- GymMane-style dark theme and custom nutrition home page
- Animated water and protein shake tiles
- Supplements tracker with daily check-off
- Protein profile card
- OpenNutriTracker’s food search, barcode scanning, diary, and trends
- Health Connect integration for workouts, calories, body weight, and nutrition write-back
- Local encrypted Hive storage for meals, water, supplements, and favourites
- Offline food cache and recent/favourite foods

## What is not finished
- No debug APK was produced in this sandbox. Gradle ran out of disk space while downloading the Android NDK.
- The app is a first-pass GymMane-style redesign, not a pixel-for-pixel port of GymMane’s nutrition screen.

## To build locally
1. Install Flutter 3.50+, Android SDK 36, Android NDK 28.2, Gradle 9.5, and Android Gradle Plugin 9.1.1.
2. Unzip `TrackBrat-source.zip`.
3. Run:
   ```bash
   flutter pub get
   dart run build_runner build
   flutter build apk --debug --flavor full
   ```

## Original projects
- GymMane: https://github.com/InlitX/GymMane
- OpenNutriTracker: https://github.com/simonoppowa/OpenNutriTracker

Both are GPL-3.0. The merged source keeps that license and credits both authors.
