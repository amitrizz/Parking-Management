# Offline-First Vehicle Parking Management System

## Download Android APK
- **[Download Parking Manager APK (arm64-v8a)](https://github.com/amitrizz/Parking-Management/raw/main/releases/parking-manager-debug.apk)** (`releases/parking-manager-debug.apk`)

Monorepo containing:
- **`android/`**: Offline-first Kotlin + Jetpack Compose Android app (Clean Architecture + MVVM, Room, CameraX, OpenCV, Bundled Offline ML Kit OCR, WorkManager, Hindi-first UI + TTS, AES-256-GCM encrypted backup/restore).
- **`backend/`**: NestJS + TypeScript + PostgreSQL licensing & subscription backend (7-day trial with server-side reinstall protection, 30-day Razorpay subscriptions, Ed25519 signed entitlements).

## Backend Setup

1. Start PostgreSQL:
   ```bash
   docker compose up -d
   ```
2. Configure `backend/.env` (copy from `backend/.env.example`).
3. Install, migrate, and run:
   ```bash
   cd backend
   npm install
   npx prisma migrate dev --name init
   npm run start:dev
   ```
4. Run backend tests:
   ```bash
   npm test
   ```

## Android Setup

1. Open `android/` in Android Studio (or run via Gradle with JDK 17).
2. `android/gradle.properties` is configured for JDK 17 (`org.gradle.java.home`).
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```

