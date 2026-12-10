# CHIT MANAGER — Android starter project

Bilingual (Tamil/English) Kotlin + Jetpack Compose starter for an auction chit management app.

## Included in this starter
- Dashboard overview
- Member list and add-member dialog
- Dynamic chit group creation (amount, member count, duration, commission are per group)
- Collection entry with Cash / GPay / Bank mode
- Auction module placeholder for agreement-specific rules
- Tamil / English toggle

## Important current limitations
- This is an early UI prototype. Data is held in app memory and is lost when the app process is closed.
- Firebase Authentication, Firestore, secure Admin/Staff roles, receipt printing, PDF/Excel reports, audit trail and full auction settlement are not connected yet.
- Do not use this prototype to record real chit money or make prize payments.
- Auction calculation rules must be configured to the registered chit agreement and applicable law; the sample project intentionally does not assume a universal dividend/commission rule.

## Build APK in Android Studio
1. Install the latest stable Android Studio and Android SDK Platform 36.
2. Open this `ChitManager` folder in Android Studio.
3. Allow Gradle Sync to download the Android Gradle Plugin, Kotlin and Compose dependencies.
4. Select **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. The debug APK will be under `app/build/outputs/apk/debug/app-debug.apk`.

## Package
`com.chitmanager.app`
