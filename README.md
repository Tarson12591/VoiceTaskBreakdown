# VoiceTask — Android Voice-to-Mini-Tasks & Timeline Organizer

A native Android application built with **Kotlin**, **Jetpack Compose (Material 3)**, and **Room** that turns spoken to-do lists into small, manageable mini-tasks categorized by deadline — with customizable font sizes and color themes.

## Key Features

- **Vocal To-Do List Input:** Speak one goal or a full list of items in one go (e.g., *"Clean the garage by Saturday, renew my driver's license, and prepare slides by Friday"*). Includes an editable text preview before breaking tasks down.
- **Automatic Mini-Task Breakdown:**
  - Works **out of the box offline** via a domain-aware on-device breakdown engine (`OnDeviceTaskBreakdownService`) that creates 3–4 concrete mini-tasks with time estimates per item.
  - Optionally connects to the **Gemini API** (`gemini-2.5-flash` / `gemini-2.5-flash-lite`) when you enter your own API key in Settings, with automatic offline fallback.
- **Timeline Categorization:** Dynamically organizes tasks into **Overdue**, **Today**, **This Week**, **This Month**, and **Later** based on natural-language deadlines (`today`, `tomorrow`, `by Friday`, `next Monday`, `in 5 days`, `January 15`, etc.).
- **Automatic Deadline Querying:** Whenever an overarching spoken item has no deadline, the app immediately prompts you for one — supporting **spoken deadline replies** (*"next Tuesday"*, *"in 3 days"*), quick-select timeline chips, or a full calendar picker.
- **Customizable UI (Font Size & Colors):** Tap the palette icon in the top bar to adjust **Font Size** (`S`, `M`, `L`, `XL`), **Accent Color** (`Indigo`, `Emerald`, `Ocean`, `Sunset`, `Plum`, `Rose`), and **Appearance Mode** (`System`, `Light`, `Dark`) with live preview and automatic persistence.
- **Local Room Persistence:** All overarching tasks, deadlines, and mini-task checklists are saved locally on your device.

## Project Structure

- `app/src/main/java/com/voicetaskbreakdown/app/domain/` — Timeline categorization, natural-language `DeadlineParser`, `SpokenTodoParser`, and `OnDeviceTaskBreakdownService` / `HybridTaskBreakdownService`.
- `app/src/main/java/com/voicetaskbreakdown/app/data/` — Room entities, DAO, `AppDatabase`, `RoomTodoRepository`, and `AppPreferences`.
- `app/src/main/java/com/voicetaskbreakdown/app/ui/` — `TodoViewModel`, customizable `VoiceTaskTheme`, `TodoTimelineScreen`, `VoiceCaptureDialog`, `DeadlinePromptDialog`, and `AppearanceAndSettingsDialog`.

## Building & Testing

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

The debug APK outputs to `app/build/outputs/apk/debug/app-debug.apk`.
