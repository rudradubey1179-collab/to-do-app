# Aura (To-Do App)

![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white)
![Room](https://img.shields.io/badge/Database-Room%20SQLite-4479A1)
![Electron](https://img.shields.io/badge/Desktop-Electron%20%2B%20React-47848F?logo=electron&logoColor=white)

A cross-device task manager, focus timer, and academic mastery tracker built with **Kotlin + Jetpack Compose** for Android and an **Electron + React + TypeScript** companion app for Windows (`windows-app/`), synced over your local Wi-Fi / LAN.

> Looking for the full technical architecture and math/design specification? See [`APP_SUMMARY.md`](APP_SUMMARY.md).

## Key Features

### Daily Execution & Scheduling
- **Today Dashboard (`TodayScreen`):** Daily yield ring, priority tiers (`Low`, `Medium`, `High`, `Critical`), domain tags (`Study`, `Problem Solving`, `Revision`, `Mock Test`, `General`), subtask checklists, star pinning, daily reflection scratchpad, and 1-tap overdue rescheduling.
- **Future Horizon (`FutureScreen`):** 30-day date carousel, workload density indicators, and quick rescheduling.
- **History & Analytics (`HistoryScreen`):** Monthly completion heatmap, focus-minute totals, streaks, and daily reflection archive.

### Focus Mode & AI Planner
- **Persistent Focus Timer (`FocusTimerService`):** Android Foreground Service countdown with live notification actions and a floating status-bar timer pill (`StatusBarTimerPill`).
- **Gemini AI Task Planner (`GeminiTaskPlannerService`):** Turns unstructured goals into prioritized daily schedules with time blocks and domain tags (with multi-model failover).

### Mastery / Syllabus Tracker
- **Chapter Progress Tracking (`MasteryTrackerScreen`):** Covers Physics, Chemistry, and Mathematics syllabus defaults (`MasterySyllabusDefaults`), 4-stage chapter checkpoints (Theory, Notes, DPP, PYQs), question counters, and chapter notes.
- **Interactive Halo Yield Meter:** Touch-draggable bezel with spring-back physics.

### Local Wi-Fi / LAN Sync & Desktop App
- **Aura Sync Engine (`AuraSyncEngine`):** Syncs tasks and state over local Wi-Fi IP without requiring a cloud backend.
- **Windows Companion (`windows-app/`):** Electron + React + Vite + Tailwind CSS desktop workspace with Today, Schedule, Mastery, Insights, Focus Drawer, and AI Plan modals.

### Backup & Theme
- **Local Backup (`DataBackupManager`):** Export and restore app data.
- **Liquid Glass UI:** Custom translucent card primitives (`LiquidGlassSurface`, `GlassComponents`) with Obsidian Dark and Luminous Light themes.

## Tech Stack

| Layer | Technology |
| --- | --- |
| **Android** | Kotlin, Jetpack Compose (Material 3), Coroutines & Flow, MVVM (`StateFlow`) |
| **Persistence** | Room SQLite (`KSP`) |
| **Android SDK** | `minSdk 24`, `targetSdk 36`, `compileSdk 36` |
| **Windows Companion** | Electron, React, TypeScript, Vite, Tailwind CSS |
| **Sync** | Local Wi-Fi / LAN IP (`AuraSyncEngine`) |
| **AI (Optional)** | Gemini API (`GeminiTaskPlannerService`) |

## Getting Started

### Android App
1. **Clone the repository:**
   ```bash
   git clone https://github.com/rudradubey1179-collab/to-do-app.git
   cd to-do-app
   ```
2. **Environment & Firebase config (optional):**
   - Copy `.env.example` to `.env` and fill in any required keys.
   - If using Firebase Analytics, copy `app/google-services.json.example` to `app/google-services.json` and replace with your own config (the build uses `MissingGoogleServicesStrategy.WARN`, so it can warn if absent).
3. **Build the debug APK:**
   ```bash
   ./gradlew assembleDebug
   ```
   Or open the project in **Android Studio** and run it on an emulator or device.

### Windows Companion App (`windows-app/`)
```bash
cd windows-app
npm install
npm run dev
```
You can also check `windows-app/launcher/Start-Todoery.ps1` and `windows-app/launcher/Todoery.cmd` for launcher scripts.

## Project Structure

```text
to-do-app/
├── app/src/main/java/com/example/
│   ├── data/
│   │   ├── ai/            # GeminiTaskPlannerService
│   │   ├── backup/        # DataBackupManager
│   │   ├── dao/           # TaskDao, DailyNoteDao, MasteryNodeDao
│   │   ├── database/      # AppDatabase, MasterySyllabusDefaults
│   │   ├── model/         # Task, DailyNote, DailyRecord, MasteryNode
│   │   ├── repository/    # TaskRepository, MasteryNodeRepository
│   │   └── sync/          # AuraSyncEngine, SyncDatabaseBridge, SyncModels
│   ├── service/           # FocusTimerService, TaskNotificationHelper
│   ├── ui/
│   │   ├── components/    # Glass cards, Halo/tier bars, confetti, timer pill
│   │   ├── desktop/       # Desktop shell, command palette, pairing QR dialog
│   │   ├── dialogs/       # Add/Edit task, AI planner, focus, backup, profile
│   │   ├── glass/         # ContinuousSquircleShape, LiquidGlassSurface
│   │   ├── screens/       # Today, Future, MasteryTracker, History, Analytics
│   │   ├── theme/         # Color, Theme, Type
│   │   └── viewmodel/     # ViewModels
│   └── MainActivity.kt
├── windows-app/           # Electron + React + Vite desktop companion
├── APP_SUMMARY.md         # Detailed architecture & design documentation
└── build.gradle.kts
```

## Contributing

Issues and pull requests are welcome. If you find this project useful, consider giving it a star!
