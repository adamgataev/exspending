# Exspending requirements

What the app does and why. How the code is organized is in [CLAUDE.md](../CLAUDE.md).

## Product decisions

- Local-only personal cashflow app: no accounts, no sync, no internet.
- One cashflow balance; no separate bank accounts.
- The UI is in English and always dark.
- Amounts are shown the European way, whatever the phone's language is: € in front, a decimal comma, two decimals and no thousands separator (€1234,56). Chart axes use a short form (€1,5k).
- In the amount field a typed point becomes a comma. Saving and searching accept both.
- The tabs are in a floating frosted glass bar with icons only, and the top bar is frosted glass too. Pages scroll behind both. Before Android 12 the bars are nearly opaque, because those versions can't blur.
- Date and time to the minute, in Brussels wall time (`Europe/Brussels`), stored as `yyyy-MM-dd HH:mm` text.
- Prefer simple solutions. Features that weren't used have been removed (templates and recurring transactions).

## Data

| Table | Purpose |
|-------|---------|
| `categories` | Flat list; `type` is `income`, `expense` or `transfer`; each has its own color |
| `transactions` | Cash movements; `amount` is always positive, the category type gives the direction |
| `app_meta` | Key/value metadata |

- Transfers (savings) lower the balance, like expenses. Investments are an expense.
- The balance is always calculated: the opening balance plus and minus everything after it.
- The opening balance is a special transaction. It comes from an imported backup: the app shows it, but has no screen to create, change or delete it. It isn't counted as income in Overview.

Default categories:

- Income: Salary, Investment income, Other income
- Expense: Rent, Utilities, Internet and phone, Insurance, Subscriptions, Groceries, Eating out, Transport, Health, Shopping, Entertainment, Investments, Other
- Transfer: Savings

## Transactions

- Newest first, with a sticky header per month and the running balance on each row.
- Category names have the category's color. Amounts are green (income), red (expense) or yellow (transfer).
- **+ Income** and **+ Expense** start a new transaction at the current time. A transfer is made with **+ Expense** and a transfer category.
- The calendar icon jumps to a month. Months without transactions can't be chosen.
- Search is a filter on category, note, amount and date; every word has to match ("rent 2025"). It runs one second after typing stops, keeps the month headers, and shows everything again when cleared.
- Tapping the page title or the balance scrolls to the top.

## Overview

- Yearly stats (Total, then years newest first) or monthly stats, chosen with buttons or by swiping. Months continue across years.
- The period title stays visible while scrolling; the buttons scroll away. Tapping "Overview" scrolls to the top.
- Yearly: totals, income vs. expenses by month (tap a month for its amounts), an expenses pie chart, and monthly averages per category.
- Pie chart: percentages where they fit. Tapping a slice or legend item highlights it and dims the rest.
- Monthly: totals and bars per category, always with amounts.

## Categories

- Create, delete and recolor. Deleting a used category asks for a replacement and moves its transactions.
- 30 ready-made colors, and a color picker to mix any other. A color belongs to at most one category, across all types. New categories get a free ready-made color; when all 30 are taken they are gray until the user picks one.
- Section titles show the number of categories.

## Excel backup

- One `.xlsx` file with a sheet per table; headers are the SQL column names. Amounts are real numbers, not text.
- Import replaces all data, after a warning that the user can cancel.
- Backups from every earlier version must stay importable. Missing colors are assigned automatically, and old template sheets are ignored.

## Non-goals

- Multiple accounts
- Budgets
- Cloud sync or login
- Seconds precision
