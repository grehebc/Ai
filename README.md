# AI COLLAB – Android Starter

Native Android starter project using Kotlin + Jetpack Compose.

## Build APK
Push to `main` or run the **Build AI COLLAB APK** workflow in GitHub Actions. The workflow uploads `app-debug.apk` as `AI-COLLAB-debug-apk`.

## Current implementation
- Six agent roles and sequential demo orchestration.
- Workflow event history and three model slots.
- `DemoLocalProvider` is a placeholder: real on-device model inference is not integrated yet.

Open in Android Studio, sync Gradle, then run on an Android device. The workflow creates a debug APK, not a Play Store release-signed APK.
