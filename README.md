# NOW Clock (Android)

100% offline monochrome Android clock app, home/lock screen widget, and OLED sleep screen implementing the 6 watchfaces and visual aesthetic of **NOW** (`F:\01_PROJECTS\331_NOW\p5\studio`).

## Watchfaces
- **01 Feeling Alive** — `NOW` / `LIFE % PASSED` / `WEEKS LEFT` (configurable birthday + target weeks)
- **02 Balance** — Dual-circle harmonic with 3-hour 90° rotation + exact bundled 200×200 base bitmaps
- **03 Sagacity** — Logarithmic time-distortion curve driven by daily phone unlocks (`UsageStatsManager` `KEYGUARD_HIDDEN` with local `ACTION_USER_PRESENT` fallback)
- **04 Aion** — `4×4` ordered ↔ daily-random circle grid & extended lines
- **05 Spacetimemattering** — Dual angular line-interference grids
- **06 Re-Entry** — *The return stroke* (Spencer-Brown 12-hour cycle, optional rail/divisions & dust trace)

Plus shared **FACE 1 // DIGITAL** view (tap the watchface or widget to toggle).

## Surfaces
- **Clock App**: Live `200×200` 1-bit E-Ink viewport, polarity toggle, chronometry scrub (`-1H/-15M/LIVE/+15M/+1H`), full Settings screen
- **Home & Lock Screen Widget**: Resizable `AppWidgetProvider` (`widgetCategory="home_screen|keyguard"`) with minute-boundary updates
- **Sleep / Always-On Clock**: Fullscreen void-black `#000000` mode (`SleepClockActivity`) with OLED anti-burn-in shift and brightness slider
- **Screen Saver (Daydream)**: `NowClockDreamService` for charging/docked sleep screen

## Build APK (GitHub Actions)
Push to `main` (or trigger **Actions → Build Android APK**). Downloads `nowclock-release-apk` with no `INTERNET` permission enforced by CI.
