# Dayglass (Flutter — Android & iOS)

100% offline cross-platform personal productivity, habits, goals, ideas, notes, and expense tracker built with Flutter. Uses a single codebase and Neumorphic design system for both **Android** and **iOS**.

## Key Features
- **Strictly Offline**: Zero `INTERNET` permission on Android; all data stays in local SQLite (`dayglass.db`) via `sqflite`.
- **Neumorphism UI**: Dark, Light, and System theme modes matching the original native Android Dayglass palette.
- **Full Feature Parity**:
  - **Today**: KPIs, overdue tasks, today's tasks, events, and daily habit check-ins with streaks.
  - **Calendar**: Month grid with customizable week start (Monday/Sunday) and selected-day agenda.
  - **Expenses**: Income / Expense / Transfer tracking with TimePicker (`timeMinutes`), account & payment method, case-insensitive category breakdown, and CSV import/export (formula-injection protected).
  - **Goals & Habits**: Progress tracking, milestones (auto or manual progress), and daily habits.
  - **Ideas & Notes**: Favorites, pinned notes, categories/tags, and promote-idea-to-task.
  - **Progress & Search**: Offline analytics and unified search across all records.
  - **Settings**: Theme mode, currency symbol, date format, week start, JSON backup/restore (compatible with Android Dayglass v1 backup schema), CSV export/import, and clear all data.
- **Security Hardening**: CSV formula prefix neutralization (`=`, `+`, `-`, `@`, `\t`, `\r`), strict backup validation (`isFinite`, `> 0`, `timeMinutes 0..1439`, duplicate-ID rejection).

## Quick Start (Local)
```bash
flutter create --org com.dayglass --project-name dayglass --platforms=android,ios .
flutter pub get
flutter analyze
flutter test
flutter run
```

## GitHub Actions Builds (Android + iOS)
Push to GitHub and `.github/workflows/flutter.yml` will automatically:
1. Run `flutter analyze` and `flutter test`.
2. Build the **Android Release APK** (`ubuntu-latest`) with `INTERNET` permission stripped from `AndroidManifest.xml`.
3. Build the **unsigned iOS `.ipa`** (`macos-latest`) on manual dispatch or version tags (`v*`).

### Android Signing Secrets
Configure these 4 secrets in **Settings → Secrets and variables → Actions** for signed production APKs:
- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_STORE_PASSWORD`
- `ANDROID_KEY_ALIAS`
- `ANDROID_KEY_PASSWORD`
