# VoltSense ⚡

**Track Every Kilowatt, Master Every Bill.**

VoltSense is an Android app that calculates a monthly electricity bill using a block tariff, applies a rebate of 0% to 5%, and saves each month's bill in a local SQLite database so the user can view, edit and delete their records.

Developed for **ICT602 Mobile Technology and Development** (Individual Assignment 1), UiTM Shah Alam.

---

## Features

- Select the month, enter the electricity units used (1 to 1000 kWh), and choose a rebate (0% to 5%) with a slider
- Shows the total charges, the rebate amount and the final cost, formatted in RM to 2 decimal places
- Clear error messages for empty, invalid or out-of-range input
- Saves one bill per month in SQLite (asks before replacing an existing month)
- History list of all saved bills, ordered January to December
- Detail page for each bill, with Edit and Delete (confirmation before deleting)
- About page with developer details and a clickable link to this repository
- Emerald green theme with a visible title bar, icons and a consistent card layout

## Tariff used

| Block | Units (kWh) | Rate (RM per kWh) |
|-------|-------------|-------------------|
| 1 | 1 to 200 | 0.218 |
| 2 | 201 to 300 | 0.334 |
| 3 | 301 to 600 | 0.516 |
| 4 | 601 to 1000 | 0.546 |

**Final cost = Total charges − (Total charges × Rebate %)**

Example: 350 kWh with a 2% rebate gives total charges of RM 102.80 and a final cost of RM 100.74.

## Technology

- Language: Java
- Build: Gradle (Groovy DSL)
- UI: XML layouts with Material Components
- Database: SQLite (SQLiteOpenHelper)
- Minimum SDK: API 24 (Android 7.0)
- Calculations use BigDecimal with HALF_UP rounding

## Screens

1. **Main**: calculator form, result card, Save, History and About buttons
2. **History**: list of saved bills (ListView)
3. **Detail**: full breakdown of one bill, with Edit and Delete
4. **About**: developer photo and details, course, copyright, GitHub link and instructions

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/01-main.jpg" width="220" alt="Main screen"><br>Main</td>
    <td align="center"><img src="docs/screenshots/02-result.jpg" width="220" alt="Calculation result"><br>Result</td>
    <td align="center"><img src="docs/screenshots/03-error.jpg" width="220" alt="Error message"><br>Error message</td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/04-history.jpg" width="220" alt="History list"><br>History</td>
    <td align="center"><img src="docs/screenshots/05-detail.jpg" width="220" alt="Bill detail"><br>Detail</td>
    <td align="center"><img src="docs/screenshots/06-about.jpg" width="220" alt="About page"><br>About</td>
  </tr>
</table>

## How to run

1. Clone this repository or download it as a ZIP.
2. Open the project folder in Android Studio.
3. Wait for Gradle sync to finish.
4. Connect an Android phone (USB debugging on) or start an emulator.
5. Click **Run**.

## Download

- APK: [Download VoltSense v1.0.0](https://github.com/muhdnasrullah162-crypto/Ind_Lab_Assignment-MNasrullah/releases/latest)
- Demo video (YouTube): _link will be added after the video is uploaded_

## Developer

- **Name:** Muhammad Nasrullah Bin Ismail
- **Student ID:** 2023918463
- **Class:** NBCS2408A
- **Course:** ICT602 Mobile Technology and Development
- **University:** UiTM Shah Alam

© 2026 Muhammad Nasrullah Bin Ismail. All rights reserved.
