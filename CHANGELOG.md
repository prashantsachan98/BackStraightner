# Changelog

All notable changes to Posture Guard are documented in this file.

## [1.0.1] - 2026-12-31

### Added
- **One-tap calibration** in Settings: measures how you hold the phone while upright and sets the warning angles from it.
- Screen slide transitions and animated dashboard cards, charts, progress bars and warning count.
- **Buy me a coffee** section in Settings with a link and QR code.
- **By time of day** chart on the dashboard showing which hours get the most warnings. Counts start from this update and are cleared by **Reset statistics**.

### Fixed
- White flash at launch and between screens in dark mode.

## [1.0.0] - 2026-12-21

### Added
- Real-time, single-shot accelerometer posture monitoring with configurable check interval (`1–120s`, default `30s`).
- Grace period double-check (`0–5s`, default `3s`) before triggering a warning to prevent false alarms.
- Full-screen minimalist blocking overlay with toggle and emergency **Snooze 5 min** button.
- Optional **Aggressive vibration** mode for continuous alerts until posture is corrected.
- **Pocket mode** using the proximity sensor to pause monitoring while covered.
- **Quick Pause / Snooze** controls on the dashboard (`15m`, `30m`, `1h`) and ongoing notification (`Pause 30m` / `Resume`).
- **Quick Settings Tile** for one-tap pause/resume from the notification shade.
- **Quiet hours** overnight-safe scheduling to keep sensors completely idle during rest hours.
- **Daily warning goal** progress bar, **Best streak** display, chronological **7-day activity chart**, and **Gamification levels** (`Novice` → `Legend`).
- Optional silent **Evening summary** notification (~8 PM).
- **Advanced Settings** angle calibration gated behind a warning dialog, enforcing hard safety limits (`15°–65°`, span `5°–45°`) so flat and upright holding always stays unlocked.
- **Reset statistics** button with confirmation dialog.
- Automatic monitoring pause when the screen is off or locked, plus in-memory cached settings for minimal battery drain.
- Safe auto-restart on boot and app update (`specialUse` foreground service with fallback notification if restricted by OEM ROMs).
- Custom minimalist posture logo, monochrome status bar/tile icon, and unified custom vector icons.
- Native Compose onboarding with reliable overlay permission refresh.
- Unit tests (`PostureLogicTest`) for tilt angle math, angle safety bounds, calendar rollover, and schedule helpers.
- Complete F-Droid metadata, GPL-3.0 `LICENSE`, and reproducible/unsigned release build configuration.
