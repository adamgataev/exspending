# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

Exspending is a local-only personal cashflow app for Android (Kotlin, Jetpack Compose, Room). Single `:app` module, no network, no accounts.

## Commands

```bash
./gradlew :app:assembleDebug          # build debug APK
./gradlew :app:installDebug           # install on connected device/emulator
./gradlew :app:testDebugUnitTest      # all JVM unit tests
./gradlew :app:testDebugUnitTest --tests "com.example.exspending.domain.BalanceCalculatorTest"   # one class (append .methodName for one test)
./gradlew :app:connectedDebugAndroidTest   # instrumented tests; uninstalls the app (and its data) from the device afterwards
./gradlew :app:lintDebug              # Android lint
./gradlew :app:assembleRelease        # R8-optimized; signing needs keystore.properties (gitignored) in the repo root
```

A fresh clone builds and tests without `keystore.properties`; only `assembleRelease` needs it. JVM tests cover `domain/` and `TransactionListMapper`; `ExspendingRepositoryTest` (instrumented) covers Room, migrations and Excel backup behavior. Dependency versions live in `gradle/libs.versions.toml`.

`docs/REQUIREMENTS.md` describes the intended behavior. Update it, and this file, when a change makes them wrong.

## Status and history

In daily use with real financial data, installed as a signed release APK (no Play Store). Protecting existing data and old backups matters more than anything else here.

- **Nov 2026, database version 2:** first release. It still had templates (named sets of default transactions). UI and default categories had already moved from Dutch to English.
- **Dec 2026, database version 4:** templates removed, category colors added, transaction search and month picker added, Overview reworked. Released with `versionCode` 1, like the first release.
- **Jan 2027, `versionCode` 2 (1.1):** glass navigation and top bars, decimal commas, color picker, a warning before an import. No database or backup change. Raise `versionCode` for every release.

Leftovers that are there on purpose:

- Migrations and Dutch names (`CategorySeed.dutchToEnglish`, `Beginsaldo`) keep old installs and backups working.
- `ExcelImportExport.importLegacy` reads the spreadsheet used before the app existed. No UI calls it; Settings only imports app backups.
- `com.example.exspending` looks like a placeholder, but changing the `applicationId` creates a separate app without the existing data.

Debug and release builds have different signatures, so one can't be installed over the other. Never suggest uninstalling without exporting a backup first.

## Architecture

Data flow: Room DAOs → `ExspendingRepository` → ViewModels (`StateFlow`) → Compose screens.

- **Manual DI.** `ExspendingApp` builds the one repository and `MainActivity` passes it to `ExspendingNav`. Every new ViewModel must be registered in `ui/AppViewModelFactory.kt`, or it throws at runtime. Routes are all in `ui/ExspendingNav.kt`.
- **`TransactionListItem` is the shared read model.** It lives in `ui/transactions` but is produced by the repository and consumed by `domain/OverviewAggregator`. Both the transaction list and Overview derive from `observeTransactionListItems()`. `TransactionListMapper` builds the rows on `Dispatchers.Default` and parses dates once per month; use the item's `year`/`month` instead of re-parsing `dateTime`.
- **Multi-step writes** go in one `db.withTransaction { }` in the repository, so they are atomic and observers update once.

### Data invariants

- `amount` is stored positive; the sign comes from the category's type via `BalanceCalculator.signedDelta`. Transfers reduce the balance just like expenses.
- Balances are never stored. They are recomputed in `date_time`, then `id` order.
- The opening balance is a `transactions` row with `is_initial_balance = 1`. It *resets* the running balance to its amount, and Overview totals exclude it. Its category is identified by name (`SpecialCategories`). It only enters the app through a backup import; the edit screen shows it read-only, although the ViewModel can save it.
- Datetimes are `yyyy-MM-dd HH:mm` strings in Brussels wall time, and SQL sorts them as text. Use `DateTimeHelper` for the current time, parsing and formatting.
- Categories in use can't be deleted (foreign key `RESTRICT`); use `deleteCategoryRemapping`.
- `categories.color_index` is a position in `CategoryPalette` (`ui/theme/Color.kt`) and is also saved in backups, so never reorder or remove palette entries. A color the user mixed is stored in the same column as `0x1000000 + RGB` (`CategoryColors.custom`). Each color belongs to at most one category. `CategoryColors.assignMissing`, called by the repository, enforces that and fills in missing colors (upgrades, old backups, new categories). Null shows gray: the opening balance, or more categories than colors.

### Things that will bite

- `ensureSeeded()` runs on every app start and after a backup import, not just once. It renames or merges the old Dutch default categories into English ones and forces `Investments` to be an expense, so user edits that conflict with this are undone.
- The database uses `fallbackToDestructiveMigration()`: bumping `version` in `ExspendingDatabase` without adding a `Migration` silently wipes user data. Schemas are not exported.
- Excel backup (`data/excel/ExcelImportExport.kt`) has one sheet per table and reads columns **by position**. When an entity changes, update its writer and reader together, and append new columns at the end so older backups still import. Import replaces all data.
- FastExcel needs the explicit StAX/Aalto dependencies because Android lacks `javax.xml.stream`. R8 keep rules are in `app/src/main/keepRules/rules.keep`; check release builds after touching Room or Excel code.

## Conventions

- Code, comments and KDoc are in English.
- The theme is dark only; colors are defined in `ui/theme/Color.kt`. Format and parse money only with `ui/util/MoneyFormat`; `NumberFormat` and `"%.2f".format()` follow the phone's language.
- The tab bar (`GlassNavigationBar`) floats over the pages; nothing pads the `NavHost` for it. Each tab page adds `navigationBarClearance()` below its content, and below snackbars. Action buttons go in `ActionBottomBar`, which includes that space.
- Every screen uses `GlassScaffold` for the glass top bar and adds its top padding inside the scrolling area. Glass buttons (`GlassButton`) go in its `bottomBar`, outside the recorded content. Use `PinnedHeader` instead of `stickyHeader`, which would stick behind that bar.
- The tab bar shows what `Modifier.glassSource` (on the `NavHost`) records, so it must stay outside the `NavHost`. Blur needs API 31; `Modifier.glass` handles older versions.
