# Privacy Policy for Posture Guard

**Last updated:** January 1, 2027  
**App:** Posture Guard (`com.prashantsachan.postureguard`)  
**Developer:** Prashant Sachan  
**Source Code:** https://github.com/prashantsachan98/BackStraightner

## Overview

Posture Guard is a free, open-source (GPL-3.0) Android app built to be completely offline and privacy-first. **We do not collect, store, transmit, sell, or share any personal data.**

## Data Collection & Storage

- **No internet access:** Posture Guard does **not** request the `INTERNET` permission and cannot send data over the network.
- **No analytics, tracking, or ads:** The app contains no advertising SDKs, analytics libraries, crash reporters, or third-party trackers.
- **Local-only storage:** All preferences (angle thresholds, check interval, grace period, quiet hours, daily goal) and usage statistics (warning counts, streaks, hourly and weekly summaries) are stored exclusively on your device using Android DataStore.
- **No cloud backup:** Android cloud backup and device-to-device data transfer are disabled (`android:allowBackup="false"` and DataStore/SharedPreferences are explicitly excluded from backup and transfer rules).
- **Sensor data:** Accelerometer and proximity sensor readings are processed in real time in memory solely to detect device tilt angle and pocket state. Raw sensor readings are never recorded, saved, or shared.
- **Data deletion:** You can clear your statistics anytime using **Settings → Reset stats**, or remove all app data by clearing the app's storage or uninstalling Posture Guard.

## Permissions Used

- **`FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE`:** Runs lightweight posture checks while your screen is active (automatically paused when the screen is off or locked).
- **`POST_NOTIFICATIONS`:** Displays the silent ongoing monitoring status notification, posture alert reminders (when the overlay is off or unavailable), and the optional evening summary.
- **`SYSTEM_ALERT_WINDOW`:** Optional permission used only to show the blocking posture reminder overlay (can be skipped during onboarding or disabled in Settings).
- **`VIBRATE`:** Delivers posture reminder vibrations.
- **`RECEIVE_BOOT_COMPLETED`:** Restarts posture monitoring after a device reboot when enabled.

## External Links

Settings includes an optional **Buy me a coffee** link and QR code that open `https://buymeacoffee.com/prashantsachan` in your device's web browser. Posture Guard itself does not connect to that service or process any payments. Any interaction on external websites is governed by their respective privacy policies.

## Children's Privacy

Because Posture Guard does not collect any personal information from anyone, it does not knowingly collect data from children.

## Changes to This Policy

If this privacy policy is updated, the latest version will always be available at this URL.

## Contact

For questions or privacy concerns, please open an issue at:  
https://github.com/prashantsachan98/BackStraightner/issues
