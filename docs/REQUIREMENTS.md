# Exspending requirements

What the app does and why. How the code is organized is in [CLAUDE.md](../CLAUDE.md).

## Product decisions

- Local-only personal cashflow app: no accounts, no sync, no internet.
- One cashflow balance; no separate bank accounts.
- The UI is in English and always dark.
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
- A fixed set of 30 colors, not a free color picker. A color belongs to at most one category, across all types. Categories beyond 30 are gray.
- Section titles show the number of categories.

## Excel backup

- One `.xlsx` file with a sheet per table; headers are the SQL column names.
- Import replaces all data.
- Backups from every earlier version must stay importable. Missing colors are assigned automatically, and old template sheets are ignored.

## Non-goals

- Multiple accounts
- Budgets
- Cloud sync or login
- Seconds precision
