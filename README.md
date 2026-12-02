# StepCounterLab

A Kotlin + Jetpack Compose Android step counter.

## Features
- Live step count from Android TYPE_STEP_COUNTER hardware sensor
- Activity recognition runtime permission
- Distance and calorie estimates (approximate)
- In-app Demo Mode with simulated values; demo values are not written to Google Fit
- GitHub Actions workflow builds a debug APK on push or manual run

## Download APK
Open the repository's **Actions** tab, select the latest **Build Android APK** run, and download the `StepCounterLab-debug-apk` artifact.

## Build locally
Requires JDK 17, Android SDK, and Gradle 8.9:
`gradle assembleDebug`
