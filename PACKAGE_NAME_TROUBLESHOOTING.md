# Package Name Change - Troubleshooting Guide

## Issue
After changing the package name from `com.example.tiltsensor` to `com.prashantsachan.postureguard`, you may see errors like:
```
Activity class {com.example.tiltsensor/com.prashantsachan.postureguard.MainActivity} does not exist
```

## Root Cause
This happens because:
1. The old app with the old package name is still installed on your device
2. Android Studio/ADB is trying to launch the old package
3. The build system cache may have stale references

## Solution

### Step 1: Uninstall Old Versions
```bash
# Uninstall debug version (if exists)
adb uninstall com.example.tiltsensor

# Uninstall new debug version
adb uninstall com.prashantsachan.postureguard.debug

# Uninstall release version (if exists)
adb uninstall com.prashantsachan.postureguard
```

### Step 2: Clean Build
```bash
# Clean the project
./gradlew clean

# Rebuild
./gradlew assembleDebug
```

### Step 3: Fresh Install
```bash
# Install the new APK
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Step 4: Launch the App
```bash
# Launch manually
adb shell am start -n com.prashantsachan.postureguard.debug/com.prashantsachan.postureguard.MainActivity
```

## Alternative: Manual Uninstall

If ADB uninstall fails:
1. Go to device Settings → Apps
2. Find "Posture Guard" or the old app
3. Tap "Uninstall"
4. Then install the new APK

## Verification

Check installed packages:
```bash
adb shell pm list packages | grep -E "(tiltsensor|postureguard)"
```

Expected output (for debug build):
```
package:com.prashantsachan.postureguard.debug
```

## Package Names Reference

### Debug Build
- **Package**: `com.prashantsachan.postureguard.debug`
- **Activity**: `com.prashantsachan.postureguard.MainActivity`
- **APK**: `app/build/outputs/apk/debug/app-debug.apk`

### Release Build
- **Package**: `com.prashantsachan.postureguard`
- **Activity**: `com.prashantsachan.postureguard.MainActivity`
- **APK**: `app/build/outputs/apk/release/app-release-unsigned.apk`

## Android Studio Run Configuration

If using Android Studio to run the app:

1. **Edit Run Configuration**
   - Run → Edit Configurations
   - Select "app"
   - Module: app
   - Package: Should auto-detect

2. **Invalidate Caches**
   - File → Invalidate Caches / Restart
   - Select "Invalidate and Restart"

3. **Sync Gradle**
   - File → Sync Project with Gradle Files

## Common Errors

### Error: "DELETE_FAILED_INTERNAL_ERROR"
**Solution**: Uninstall manually from device settings

### Error: "INSTALL_FAILED_UPDATE_INCOMPATIBLE"
**Solution**: Uninstall all versions first, then install fresh

### Error: Activity not found
**Solution**: Make sure you're using the correct package name:
- Debug: `com.prashantsachan.postureguard.debug`
- Release: `com.prashantsachan.postureguard`

## Quick Commands

### Check what's installed
```bash
adb shell pm list packages | grep posture
```

### Uninstall all versions
```bash
adb uninstall com.example.tiltsensor
adb uninstall com.prashantsachan.postureguard.debug
adb uninstall com.prashantsachan.postureguard
```

### Clean install debug
```bash
./gradlew clean assembleDebug
adb uninstall com.prashantsachan.postureguard.debug
adb install app/build/outputs/apk/debug/app-debug.apk
```

### Launch app
```bash
adb shell am start -n com.prashantsachan.postureguard.debug/com.prashantsachan.postureguard.MainActivity
```

## Notes

- The package name change is necessary for F-Droid release
- Debug builds have `.debug` suffix to allow side-by-side installation
- Always clean and rebuild after package name changes
- Old data will be lost when changing package names (different app to Android)

---

**Status**: ✅ Resolved  
**Package**: com.prashantsachan.postureguard  
**Debug Package**: com.prashantsachan.postureguard.debug
