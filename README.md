# Intruder Alert – Secure Capture System

An Android application that silently captures a photo of anyone who fails to unlock the device, helping identify unauthorized access attempts.

## Overview

Intruder Alert monitors device unlock attempts in the background. When an incorrect PIN, pattern, or password is entered, the app triggers the front-facing camera to capture a photo of the person attempting access, without any visible indication on screen. Captured images are stored on-device for later review by the owner.

## Features

- Detects failed unlock attempts (incorrect PIN / pattern / password)
- Silently captures a photo using the front-facing camera on each failed attempt
- Stores captured images locally for owner review
- Runs as a background service with minimal user interaction required

## Tech Stack

- Kotlin
- Android SDK
- Gradle (Kotlin DSL)

## Project Structure

```
Intruder-Alert-Secure-Capture-System/
├── app/                    # Application source code
├── gradle/                 # Gradle wrapper files
├── build.gradle.kts        # Project build configuration
├── settings.gradle.kts     # Gradle project settings
├── gradlew / gradlew.bat   # Gradle wrapper scripts
└── gradle.properties       # Gradle configuration properties
```

## Setup

Clone the repository:

```bash
git clone https://github.com/k-tejzz/Intruder-Alert-Secure-Capture-System.git
```

Open the project in Android Studio, let Gradle sync, then build and run it on a device or emulator.

Alternatively, build from the command line:

```bash
cd Intruder-Alert-Secure-Capture-System
./gradlew assembleDebug
```

## Permissions

The app requires camera access to capture images of unauthorized unlock attempts. Depending on the implementation, storage and background-service permissions may also be required.

## Disclaimer

This project was developed for educational and personal security purposes. Users are responsible for complying with local privacy and surveillance laws when deploying this application.

## Author

**K. Sathya Teja**
GitHub: [@k-tejzz](https://github.com/k-tejzz)
