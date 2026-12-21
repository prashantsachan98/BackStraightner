# Posture Guard 🧘

> Your personal posture monitoring companion for a healthier back!

[![Android](https://img.shields.io/badge/Platform-Android-green.svg)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-purple.svg)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-blue.svg)](https://developer.android.com/jetpack/compose)
[![Material Design 3](https://img.shields.io/badge/Design-Material%203-teal.svg)](https://m3.material.io/)
[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](https://www.gnu.org/licenses/gpl-3.0)
[![F-Droid](https://img.shields.io/badge/F--Droid-Available-blue.svg)](https://f-droid.org/)

## 📱 About

**Posture Guard** is a free, open-source Android application that helps you maintain healthy posture by monitoring your device's tilt angle and providing real-time feedback. Track your progress, build streaks, and improve your posture health over time!

### 🆓 Get it on F-Droid

[<img src="https://fdroid.gitlab.io/artwork/badge/get-it-on.png"
     alt="Get it on F-Droid"
     height="80">](https://f-droid.org/packages/com.prashantsachan.postureguard/)

## ✨ Features

### Dashboard & Quick Controls
- **Today's Status & Daily Goal**: Live status indicator, warning count, and daily goal progress
- **Quick Pause / Snooze**: Pause for 15m, 30m, or 1h from the dashboard, notification, or Quick Settings Tile
- **Statistics**: Total, weekly, current streak, and personal best streak
- **Level Tiers & 7-Day Chart**: Progress tiers (`Novice` → `Legend`) and chronological weekly bar chart

### Privacy-First & Low Battery
- **100% Offline**: No `INTERNET` permission, no analytics, no ads
- **Minimal Battery**: Pauses automatically when the screen is off/locked, single-shot sensor sampling, and cached settings
- **Grace Period & Anti-Lockout**: Double-check before warning (`0–5s`), emergency **Snooze 5 min** on the overlay, and safe angle limits
- **Open Source**: GPL-3.0-or-later

### Customizable Settings
- **Check Interval**: `1–120s` (default `30s`)
- **Grace Period**: `0–5s` (default `3s`)
- **Quiet Hours**: Overnight-safe automatic pause schedule
- **Pocket Mode & Vibration**: Proximity sensor pause and optional continuous vibration
- **Daily Goal & Evening Summary**: Optional silent daily recap around 8 PM
- **Advanced Angle Calibration**: Warning-gated sliders enforcing `15°–65°` (`5°–45°` span)

### 🎨 Modern UI/UX
- Material Design 3
- Edge-to-edge display
- Warm, minimal color theme
- Smooth animations
- Professional appearance

## 🚀 Getting Started

### Prerequisites
- Android 8.0 (API 26) or higher
- Accelerometer sensor
- ~10 MB storage space

### Installation

#### From F-Droid (Recommended)
1. Install F-Droid from [f-droid.org](https://f-droid.org/)
2. Search for "Posture Guard"
3. Install the app

#### From Source
1. **Clone the repository**
```bash
git clone https://github.com/prashantsachan98/BackStraightner.git
cd BackStraightner
```

2. **Open in Android Studio**
- File → Open → Select project directory

3. **Build the app**
```bash
./gradlew assembleRelease
```

### Permissions Required
- `POST_NOTIFICATIONS` - For the silent foreground service notification (Android 13+) and optional evening summary
- `SYSTEM_ALERT_WINDOW` - For the optional blocking overlay reminder
- `FOREGROUND_SERVICE` & `FOREGROUND_SERVICE_SPECIAL_USE` - For low-battery background monitoring
- `RECEIVE_BOOT_COMPLETED` - To restart monitoring after reboot
- `VIBRATE` - For posture alert vibrations

## 📖 How It Works

1. **Background Service** monitors device tilt angle using accelerometer
2. **Sensor Detection** checks angle at configured intervals
3. **Warning Trigger** shows overlay if angle indicates poor posture
4. **Data Tracking** increments warning count and saves locally
5. **Dashboard Update** reflects new statistics in real-time
6. **Streak Calculation** updates based on daily performance

## 🛠️ Tech Stack

- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Design System**: Material Design 3
- **Navigation**: Jetpack Navigation Compose
- **Data Storage**: DataStore Preferences
- **Architecture**: MVVM-inspired with Compose
- **Async**: Kotlin Coroutines & Flow

## 📦 Dependencies

All dependencies are from official Android/Google repositories:
- Jetpack Compose (UI & Foundation HorizontalPager)
- Material3 (Design)
- Navigation Compose (Navigation)
- DataStore Preferences (Local storage)
- Lifecycle Components

No proprietary or closed-source dependencies.

## 🎨 Design

### Color Palette
- **Primary**: Warm Terracotta (#D97757)
- **Secondary**: Soft Peach (#E8A87C)
- **Success**: Soft Green (#81C784)
- **Warning**: Warm Orange (#FFB74D)
- **Error**: Soft Red (#E57373)

## 🔒 Privacy

- ✅ All data stored locally on device
- ✅ No internet connection required
- ✅ No personal information collected
- ✅ No analytics or tracking
- ✅ No ads or monetization
- ✅ Data cleared on app uninstall
- ✅ Fully open source

## 🤝 Contributing

Contributions are welcome! Please feel free to submit a Pull Request.

1. Fork the project
2. Create your feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit your changes (`git commit -m 'Add some AmazingFeature'`)
4. Push to the branch (`git push origin feature/AmazingFeature`)
5. Open a Pull Request

## 📝 License

This project is licensed under the GNU General Public License v3.0 - see the [LICENSE](LICENSE) file for details.

## 👨‍💻 Author

**Prashant Sachan**
- GitHub: [@prashantsachan98](https://github.com/prashantsachan98)

## 🙏 Acknowledgments

- Material Design 3 for beautiful components
- Jetpack Compose for modern UI development
- F-Droid community for open-source distribution
- Android community for excellent resources

## 📞 Support

For support or questions:
- Open an issue: [GitHub Issues](https://github.com/prashantsachan98/BackStraightner/issues)
- Email: prashantsachan98@example.com

## 🔧 Build & Test

### Build Debug APK
```bash
./gradlew assembleDebug
```

### Build Release APK
```bash
./gradlew assembleRelease
```

### Run Tests
```bash
./gradlew test
```

## 📈 Statistics Tracked

- Total warnings (all-time)
- Today's warnings (resets daily)
- Weekly warnings (last 7 days)
- Current streak (consecutive zero-warning days)
- Best streak (personal record)

## 🎯 Use Cases

- **Office Workers**: Monitor posture during desk work
- **Students**: Maintain good posture while studying
- **Mobile Users**: Prevent neck strain from phone use
- **Health Conscious**: Track and improve posture habits

## 🌟 Star History

If you find this project useful, please consider giving it a star! ⭐

---

**Made with ❤️ for better posture health**

*Remember: Good posture leads to better health!* 🧘‍♂️

## 📋 Changelog

See [CHANGELOG.md](CHANGELOG.md) for version history.
