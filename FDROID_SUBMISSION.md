# F-Droid Submission Guide — Posture Guard

Everything in this repository is now prepared for F-Droid submission. Because publishing to F-Droid requires pushing to your public GitHub repository and submitting on GitLab, follow these final steps:

## 1. Review & Commit the Changes

Check modified and new files:

```bash
git status
```

> **Note on `app/release/app-release.apk`:** F-Droid always builds from source and dislikes prebuilt APKs committed inside the source repository. Before tagging, consider removing it from git tracking (keeping it ignored or distributing it on GitHub Releases instead):
> ```bash
> git rm -r --cached app/release/
> echo -e "\n# Prebuilt release APKs\napp/release/" >> .gitignore
> ```

Commit and push to `master`:

```bash
git add -A
git commit -m "chore: prepare v1.0.0 release for F-Droid"
git push origin master
```

## 2. Create & Push the `v1.0.0` Tag

F-Droid's recipe (`fdroid/com.prashantsachan.postureguard.yml`) builds from tag `v1.0.0`:

```bash
git tag -a v1.0.0 -m "Posture Guard 1.0.0"
git push origin v1.0.0
```

## 3. Submit to F-Droid (Choose One)

### Option A — Request for Packaging (Recommended / Easiest)
1. Go to https://gitlab.com/fdroid/rfp/-/issues/new
2. Fill in the template:
   - **App Name:** Posture Guard
   - **Package ID:** `com.prashantsachan.postureguard`
   - **Source Code:** `https://github.com/prashantsachan98/BackStraightner`
   - **License:** `GPL-3.0-or-later`
   - **Metadata:** Available in `fastlane/metadata/android/en-US/` (including `icon.png`, `title.txt`, `short_description.txt`, `full_description.txt`, `changelogs/1.txt`)
   - **Summary:** Offline posture monitor with tilt reminders, daily goals, and streak tracking.
   - **Note:** Zero proprietary dependencies, no `INTERNET` permission, no ads or analytics. Uses `SYSTEM_ALERT_WINDOW`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, `RECEIVE_BOOT_COMPLETED`, and `VIBRATE`.
3. Optionally attach or link `fdroid/com.prashantsachan.postureguard.yml`.

### Option B — Self-Submit Merge Request to `fdroiddata`
1. Fork https://gitlab.com/fdroid/fdroiddata
2. Copy `fdroid/com.prashantsachan.postureguard.yml` into `metadata/com.prashantsachan.postureguard.yml` in your fork.
3. Validate locally if you have `fdroidserver` installed:
   ```bash
   fdroid readmeta
   fdroid lint com.prashantsachan.postureguard
   fdroid build -v -l com.prashantsachan.postureguard
   ```
4. Open a Merge Request to `fdroid/fdroiddata`.

## 4. Recommended Screenshot Addition (Optional)
F-Droid listings look even better with 2–4 phone screenshots placed under:
```text
fastlane/metadata/android/en-US/images/phoneScreenshots/
  1.png   # Dashboard
  2.png   # Settings
  3.png   # Advanced angle calibration
  4.png   # Onboarding
```

## 5. Future Updates Checklist
1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Add `fastlane/metadata/android/en-US/changelogs/<versionCode>.txt`.
3. Update `CHANGELOG.md`.
4. Commit, push, and push tag `v<versionName>` — F-Droid auto-updates from Git tags.
