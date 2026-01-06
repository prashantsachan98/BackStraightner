# Creating a Signed Release APK - Guide

## Option 1: Create New Keystore (Recommended for Local Testing)

### Step 1: Generate a New Keystore
```bash
keytool -genkey -v -keystore posture-guard-release.keystore \
  -alias posture-guard \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

You'll be prompted for:
- **Keystore password**: Choose a strong password (remember it!)
- **Key password**: Can be same as keystore password
- **Name, Organization, etc.**: Fill in your details

### Step 2: Create keystore.properties File
Create `keystore.properties` in the project root (NOT in git):

```properties
storeFile=posture-guard-release.keystore
storePassword=YOUR_KEYSTORE_PASSWORD
keyAlias=posture-guard
keyPassword=YOUR_KEY_PASSWORD
```

### Step 3: Update build.gradle.kts
Add signing configuration to `app/build.gradle.kts`:

```kotlin
android {
    // ... existing config ...
    
    signingConfigs {
        create("release") {
            val keystorePropertiesFile = rootProject.file("keystore.properties")
            if (keystorePropertiesFile.exists()) {
                val keystoreProperties = java.util.Properties()
                keystoreProperties.load(java.io.FileInputStream(keystorePropertiesFile))
                
                storeFile = file(keystoreProperties["storeFile"] as String)
                storePassword = keystoreProperties["storePassword"] as String
                keyAlias = keystoreProperties["keyAlias"] as String
                keyPassword = keystoreProperties["keyPassword"] as String
            }
        }
    }
    
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
}
```

### Step 4: Update .gitignore
Add to `.gitignore`:
```
# Keystore files
*.keystore
*.jks
keystore.properties
```

### Step 5: Build Signed APK
```bash
./gradlew assembleRelease
```

Output: `app/build/outputs/apk/release/app-release.apk` (signed)

---

## Option 2: Build Unsigned APK (For F-Droid)

For F-Droid submission, you don't need to sign the APK yourself.

### Build Unsigned Release
```bash
./gradlew assembleRelease
```

If you don't have signing configured, this will create:
`app/build/outputs/apk/release/app-release-unsigned.apk`

F-Droid will sign it with their own key when publishing.

---

## Option 3: Quick Fix for Existing Keystore Issue

If you have an existing keystore but forgot the password:

### You cannot recover the password!
You must create a new keystore (see Option 1).

### If you remember the password but it's not working:
1. Check the keystore file path is correct
2. Verify the password has no special characters causing issues
3. Try typing the password manually instead of copy-paste

---

## Troubleshooting

### Error: "failed to decrypt safe contents entry"
**Cause**: Wrong password or corrupted keystore
**Solution**: Create a new keystore (Option 1)

### Error: "Keystore file not found"
**Cause**: Wrong path in keystore.properties
**Solution**: Use absolute path or verify relative path

### Error: "Key with alias not found"
**Cause**: Wrong alias name
**Solution**: List aliases with:
```bash
keytool -list -v -keystore your-keystore.keystore
```

---

## For Local Testing (Easiest)

Just use the debug build - it's already signed with debug key:
```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Debug builds are perfect for local testing and don't require keystore setup.

---

## Important Notes

### For F-Droid Release:
- ❌ Don't include your keystore in the repository
- ❌ Don't sign the APK yourself
- ✅ F-Droid will build and sign from source
- ✅ Just provide the source code

### For Google Play / Other Stores:
- ✅ You need to sign with your own keystore
- ✅ Keep the keystore file safe (backup!)
- ✅ Never share the keystore or passwords
- ✅ Use the same keystore for all updates

### Keystore Security:
- 🔒 Never commit keystore to git
- 🔒 Never share keystore password
- 🔒 Keep backup in secure location
- 🔒 Use strong passwords

---

## Quick Commands

### Create keystore:
```bash
keytool -genkey -v -keystore posture-guard-release.keystore -alias posture-guard -keyalg RSA -keysize 2048 -validity 10000
```

### List keystore contents:
```bash
keytool -list -v -keystore posture-guard-release.keystore
```

### Build signed release:
```bash
./gradlew assembleRelease
```

### Install release APK:
```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```
