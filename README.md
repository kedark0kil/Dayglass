# Dayglass

100% offline personal productivity & expense tracking Android app (Kotlin, Jetpack Compose, Room, DataStore).

## Version Management & GitHub Releases

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Commit and push to `main`:
   ```bash
   git add .
   git commit -m "Release v1.5.0"
   git push origin main
   ```
3. Tag a release to trigger an automatic GitHub Release with Debug & Release APKs attached:
   ```bash
   git tag v1.5.0
   git push origin v1.5.0
   ```

## GitHub Actions Secrets (Optional for Signed Release APKs)

In **Repository → Settings → Secrets and variables → Actions**, add:
- `ANDROID_KEYSTORE_BASE64`: `base64 -w 0 dayglass-release.jks`
- `ANDROID_STORE_PASSWORD`: Keystore password
- `ANDROID_KEY_ALIAS`: Key alias (`dayglass`)
- `ANDROID_KEY_PASSWORD`: Key password

If these secrets are omitted, GitHub Actions still runs all unit tests, builds the **Debug APK**, and builds an unsigned **Release APK**.

## iOS (.ipa) Note

Dayglass is currently a native Android app (Jetpack Compose + Room) with no iOS Xcode target yet. `.github/workflows/ios.yml` is provided as a manual (`workflow_dispatch`) template for when an `iosApp/` Xcode project (SwiftUI or Kotlin/Compose Multiplatform) is added.
