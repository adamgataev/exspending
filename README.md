# Exspending

A small, local-only cashflow app for Android: record income, expenses and transfers, and see where the money goes. No accounts, no ads, no internet permission.

Built with Kotlin, Jetpack Compose (Material 3) and Room. Requires Android 8.0 (API 26) or newer.

## Features

- **Transactions:** list grouped by month with a running balance, a jump-to-month picker, and search on category, note, amount or date.
- **Overview:** yearly and monthly stats with income vs. expenses per month, an expenses pie chart and bars per category. Swipe to move between periods.
- **Categories:** income, expense and transfer categories, each with its own color: one of 30, or one you mix yourself.
- **Backup:** export everything to an Excel file and import it again, for example on a new phone.

## Build

Open the project in a recent Android Studio and press **Run**, or use the command line:

```bash
./gradlew :app:installDebug         # build and install the debug version
./gradlew :app:testDebugUnitTest    # unit tests
```

The command line needs the Android SDK location, in `ANDROID_HOME` or in `local.properties` (Android Studio creates that file).

### Signed release

Create `keystore.properties` in the project root. It is ignored by Git, and so are keystore files:

```properties
storeFile=app/keystore/your-release-key.jks
storePassword=...
keyAlias=...
keyPassword=...
```

```bash
./gradlew :app:assembleRelease      # app/build/outputs/apk/release/app-release.apk
```

Keep a safe copy of the keystore and its passwords: without them, an installed app can't be updated, only uninstalled (which deletes its data). Android also refuses to install a debug build over a release build, or the other way around, because they are signed with different keys.

## Your data

Everything is stored on the phone. Android's own backup is enabled, so if you use it, Android may include the app's data in your Google backup. Importing an Excel backup **replaces** all data in the app. Exported files contain your full transaction history in readable form, so don't commit or share them.

## Documentation

- [docs/REQUIREMENTS.md](docs/REQUIREMENTS.md): what the app does and why.
- [CLAUDE.md](CLAUDE.md): architecture, data rules, pitfalls and history.

### Continuing with an AI assistant

Claude Code reads `CLAUDE.md` automatically when started in this folder. For a regular chat, attach `CLAUDE.md` and `docs/REQUIREMENTS.md` (plus the source files the question is about) and start with:

> This is Exspending, my Android cashflow app. Read both files first. They describe the behavior, the architecture and the rules that protect existing user data. Then briefly summarize what you understood before we change anything.
