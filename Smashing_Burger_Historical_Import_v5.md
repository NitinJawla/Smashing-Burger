# Smashing Burger — Historical Data Import (Google Sheet v5.0 Schema)

Cleaned, date-corrected, and deduplicated historical records formatted **exactly** for the **Smashing Burger v5.0 Single-Sheet Google Apps Script** (`Sales` & `Expenses` tabs).

## Verified Import Summary

| Metric | Value | Notes |
| --- | --- | --- |
| Active Sales Days (`Sales` tab) | 63 rows | 25 Sep 2026 – 16 Dec 2026 (`Amount > 0` only) |
| Total Gross Sales (incl. 5% GST) | ₹399,986.00 | Matches old tracker exactly (₹2,02,705 Oct + ₹1,30,761 Nov + ₹66,520 Dec) |
| Total GST (5% extracted) | ₹19,046.95 | `GrossSales - (GrossSales / 1.05)` |
| Total Net Revenue (Ex-GST) | ₹380,939.05 | `GrossSales / 1.05` |
| Historical COGS | ₹0.00 | Old Excel did not store item-wise COGS — flagged in `Note` column |
| Deduplicated Expenses (`Expenses` tab) | 341 rows | 24 Aug 2026 – 17 Dec 2026 |
| Total Expenses (deduplicated) | ₹1,188,613.00 | Removed **20 exact duplicate rows (₹49,300.00)** from 04–13 Oct that appeared in both `Capital` and `October` sheets |
| Initial Capital Introduced (Note) | ₹8,00,000.00 | From old `SB Balance Sheet` (not a sales order, so excluded from `Sales` tab) |

### Fixes Applied Automatically
- **Fixed Excel DD/MM ↔ MM/DD date swap bug** on rows like `2026-01-09` → `2026-09-01`, `2026-04-10` → `2026-10-04`, `2026-01-11` → `2026-11-01`, and `2026-01-12` → `2026-12-01`.
- **Removed 20 exact duplicate October rows** (`₹49,300.00`) that were pasted into both `Capital - 6,50,000` and `October`.
- **Pre-computed v5.0 helper columns:** `Year`, `Month` (`yyyy-MM`), `WeekOfMonth` (`Wk 1`–`Wk 5`), `ISOWeek` (`yyyy-Www`), and `TimestampMs`.
- **Zero Inventory / Stock columns** — matches v5.0 7-tab architecture (`Dashboard`, `Sales`, `Expenses`, `Summary`, `Item_Stats`, `Menu_Catalog`, `Employees`).
- **Skipped `0`-amount closed days** so Dashboard order/day averages stay accurate.

## Target Sheet Schema (Do Not Change Column Order)
- **`Sales` (19 cols, A–S):** `OrderID | TimestampMs | Date | Year | Month | WeekOfMonth | ISOWeek | OrderStatus | Customer | PaymentMode | TotalQty | GrossSales | GST | NetRevenue | TotalCOGS | Contribution | Summary | ItemsJSON | Note`
- **`Expenses` (11 cols, A–K):** `ExpenseID | TimestampMs | Date | Year | Month | WeekOfMonth | ISOWeek | Category | Description | PaidBy | Amount`
- **Important formatting:** Keep `Date`, `Month`, `WeekOfMonth`, and `ISOWeek` as **Plain Text (`@`)** (no leading apostrophes).
- After importing into `Sales` and `Expenses`, run **Smashing Burger → Rebuild Summary & Dashboard** to refresh `Summary`, `Item_Stats`, and all 5 Dashboard charts.

---

## Instructions for Gemini (If Importing via Gemini)
> Copy the rows from **Table 1 (`Sales`)** into the `Sales` tab starting at the first empty row below the header (columns A–S). Copy the rows from **Table 2 (`Expenses`)** into the `Expenses` tab starting at the first empty row below the header (columns A–K). Keep `Date`, `Month`, `WeekOfMonth`, and `ISOWeek` as plain text strings. Do not add `Total` rows, do not create new tabs, and do not modify `Menu_Catalog` or `Employees`. After pasting both tables, run `rebuildAllSummariesAndDashboard()`.

---

## Table 1: `Sales` (Columns A–S — 63 Rows)

| OrderID | TimestampMs | Date | Year | Month | WeekOfMonth | ISOWeek | OrderStatus | Customer | PaymentMode | TotalQty | GrossSales | GST | NetRevenue | TotalCOGS | Contribution | Summary | ItemsJSON | Note |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| HIST-SALE-20260925 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | SERVED |  | Historical | 92 | 11490.0 | 547.14 | 10942.86 | 0.0 | 10942.86 | Historical Day Total (46 customers, 92 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261002 | 1790922600000 | 2026-10-02 | 2026 | 2026-10 | Wk 1 | 2026-W40 | SERVED |  | Historical | 71 | 8660.0 | 412.38 | 8247.62 | 0.0 | 8247.62 | Historical Day Total (35 customers, 71 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261003 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | SERVED |  | Historical | 82 | 9370.0 | 446.19 | 8923.81 | 0.0 | 8923.81 | Historical Day Total (48 customers, 82 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261004 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | SERVED |  | Historical | 102 | 12000.0 | 571.43 | 11428.57 | 0.0 | 11428.57 | Historical Day Total (54 customers, 102 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261005 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | SERVED |  | Historical | 67 | 7580.0 | 360.95 | 7219.05 | 0.0 | 7219.05 | Historical Day Total (26 customers, 67 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261006 | 1791268200000 | 2026-10-06 | 2026 | 2026-10 | Wk 1 | 2026-W41 | SERVED |  | Historical | 66 | 7520.0 | 358.1 | 7161.9 | 0.0 | 7161.9 | Historical Day Total (33 customers, 66 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261008 | 1791441000000 | 2026-10-08 | 2026 | 2026-10 | Wk 2 | 2026-W41 | SERVED |  | Historical | 60 | 7070.0 | 336.67 | 6733.33 | 0.0 | 6733.33 | Historical Day Total (34 customers, 60 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261009 | 1791527400000 | 2026-10-09 | 2026 | 2026-10 | Wk 2 | 2026-W41 | SERVED |  | Historical | 67 | 7950.0 | 378.57 | 7571.43 | 0.0 | 7571.43 | Historical Day Total (35 customers, 67 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261012 | 1791786600000 | 2026-10-12 | 2026 | 2026-10 | Wk 2 | 2026-W42 | SERVED |  | Historical | 64 | 7430.0 | 353.81 | 7076.19 | 0.0 | 7076.19 | Historical Day Total (45 customers, 64 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261013 | 1791873000000 | 2026-10-13 | 2026 | 2026-10 | Wk 2 | 2026-W42 | SERVED |  | Historical | 57 | 6900.0 | 328.57 | 6571.43 | 0.0 | 6571.43 | Historical Day Total (29 customers, 57 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261014 | 1791959400000 | 2026-10-14 | 2026 | 2026-10 | Wk 2 | 2026-W42 | SERVED |  | Historical | 44 | 5160.0 | 245.71 | 4914.29 | 0.0 | 4914.29 | Historical Day Total (26 customers, 44 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261015 | 1792045800000 | 2026-10-15 | 2026 | 2026-10 | Wk 3 | 2026-W42 | SERVED |  | Historical | 75 | 8870.0 | 422.38 | 8447.62 | 0.0 | 8447.62 | Historical Day Total (36 customers, 75 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261016 | 1792132200000 | 2026-10-16 | 2026 | 2026-10 | Wk 3 | 2026-W42 | SERVED |  | Historical | 46 | 5530.0 | 263.33 | 5266.67 | 0.0 | 5266.67 | Historical Day Total (26 customers, 46 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261017 | 1792218600000 | 2026-10-17 | 2026 | 2026-10 | Wk 3 | 2026-W42 | SERVED |  | Historical | 93 | 11090.0 | 528.1 | 10561.9 | 0.0 | 10561.9 | Historical Day Total (45 customers, 93 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261018 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | SERVED |  | Historical | 75 | 9150.0 | 435.71 | 8714.29 | 0.0 | 8714.29 | Historical Day Total (41 customers, 75 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261020 | 1792477800000 | 2026-10-20 | 2026 | 2026-10 | Wk 3 | 2026-W43 | SERVED |  | Historical | 132 | 15300.0 | 728.57 | 14571.43 | 0.0 | 14571.43 | Historical Day Total (59 customers, 132 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261021 | 1792564200000 | 2026-10-21 | 2026 | 2026-10 | Wk 3 | 2026-W43 | SERVED |  | Historical | 49 | 6290.0 | 299.52 | 5990.48 | 0.0 | 5990.48 | Historical Day Total (26 customers, 49 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261022 | 1792650600000 | 2026-10-22 | 2026 | 2026-10 | Wk 4 | 2026-W43 | SERVED |  | Historical | 55 | 6980.0 | 332.38 | 6647.62 | 0.0 | 6647.62 | Historical Day Total (33 customers, 55 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261023 | 1792737000000 | 2026-10-23 | 2026 | 2026-10 | Wk 4 | 2026-W43 | SERVED |  | Historical | 45 | 5540.0 | 263.81 | 5276.19 | 0.0 | 5276.19 | Historical Day Total (35 customers, 45 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261024 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | SERVED |  | Historical | 73 | 9070.0 | 431.9 | 8638.1 | 0.0 | 8638.1 | Historical Day Total (45 customers, 73 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261025 | 1792909800000 | 2026-10-25 | 2026 | 2026-10 | Wk 4 | 2026-W43 | SERVED |  | Historical | 63 | 7120.0 | 339.05 | 6780.95 | 0.0 | 6780.95 | Historical Day Total (44 customers, 63 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261027 | 1793082600000 | 2026-10-27 | 2026 | 2026-10 | Wk 4 | 2026-W44 | SERVED |  | Historical | 56 | 6990.0 | 332.86 | 6657.14 | 0.0 | 6657.14 | Historical Day Total (37 customers, 56 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261028 | 1793169000000 | 2026-10-28 | 2026 | 2026-10 | Wk 4 | 2026-W44 | SERVED |  | Historical | 29 | 3730.0 | 177.62 | 3552.38 | 0.0 | 3552.38 | Historical Day Total (22 customers, 29 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261030 | 1793341800000 | 2026-10-30 | 2026 | 2026-10 | Wk 5 | 2026-W44 | SERVED |  | Historical | 48 | 6215.0 | 295.95 | 5919.05 | 0.0 | 5919.05 | Historical Day Total (40 customers, 48 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261031 | 1793428200000 | 2026-10-31 | 2026 | 2026-10 | Wk 5 | 2026-W44 | SERVED |  | Historical | 73 | 9700.0 | 461.9 | 9238.1 | 0.0 | 9238.1 | Historical Day Total (49 customers, 73 items) | [] | Imported from old tracker (October). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261101 | 1793514600000 | 2026-11-01 | 2026 | 2026-11 | Wk 1 | 2026-W44 | SERVED |  | Historical | 44 | 5620.0 | 267.62 | 5352.38 | 0.0 | 5352.38 | Historical Day Total (35 customers, 44 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261103 | 1793687400000 | 2026-11-03 | 2026 | 2026-11 | Wk 1 | 2026-W45 | SERVED |  | Historical | 60 | 7199.0 | 342.81 | 6856.19 | 0.0 | 6856.19 | Historical Day Total (41 customers, 60 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261104 | 1793773800000 | 2026-11-04 | 2026 | 2026-11 | Wk 1 | 2026-W45 | SERVED |  | Historical | 42 | 4058.0 | 193.24 | 3864.76 | 0.0 | 3864.76 | Historical Day Total (25 customers, 42 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261105 | 1793860200000 | 2026-11-05 | 2026 | 2026-11 | Wk 1 | 2026-W45 | SERVED |  | Historical | 41 | 4300.0 | 204.76 | 4095.24 | 0.0 | 4095.24 | Historical Day Total (27 customers, 41 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261106 | 1793946600000 | 2026-11-06 | 2026 | 2026-11 | Wk 1 | 2026-W45 | SERVED |  | Historical | 37 | 4503.0 | 214.43 | 4288.57 | 0.0 | 4288.57 | Historical Day Total (24 customers, 37 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261107 | 1794033000000 | 2026-11-07 | 2026 | 2026-11 | Wk 1 | 2026-W45 | SERVED |  | Historical | 75 | 9958.0 | 474.19 | 9483.81 | 0.0 | 9483.81 | Historical Day Total (51 customers, 75 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261110 | 1794292200000 | 2026-11-10 | 2026 | 2026-11 | Wk 2 | 2026-W46 | SERVED |  | Historical | 59 | 7018.0 | 334.19 | 6683.81 | 0.0 | 6683.81 | Historical Day Total (40 customers, 59 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261111 | 1794378600000 | 2026-11-11 | 2026 | 2026-11 | Wk 2 | 2026-W46 | SERVED |  | Historical | 37 | 5350.0 | 254.76 | 5095.24 | 0.0 | 5095.24 | Historical Day Total (26 customers, 37 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261112 | 1794465000000 | 2026-11-12 | 2026 | 2026-11 | Wk 2 | 2026-W46 | SERVED |  | Historical | 33 | 3950.0 | 188.1 | 3761.9 | 0.0 | 3761.9 | Historical Day Total (22 customers, 33 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261113 | 1794551400000 | 2026-11-13 | 2026 | 2026-11 | Wk 2 | 2026-W46 | SERVED |  | Historical | 24 | 3310.0 | 157.62 | 3152.38 | 0.0 | 3152.38 | Historical Day Total (13 customers, 24 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261114 | 1794637800000 | 2026-11-14 | 2026 | 2026-11 | Wk 2 | 2026-W46 | SERVED |  | Historical | 38 | 4640.0 | 220.95 | 4419.05 | 0.0 | 4419.05 | Historical Day Total (30 customers, 38 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261117 | 1794897000000 | 2026-11-17 | 2026 | 2026-11 | Wk 3 | 2026-W47 | SERVED |  | Historical | 46 | 5960.0 | 283.81 | 5676.19 | 0.0 | 5676.19 | Historical Day Total (27 customers, 46 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261118 | 1794983400000 | 2026-11-18 | 2026 | 2026-11 | Wk 3 | 2026-W47 | SERVED |  | Historical | 30 | 3850.0 | 183.33 | 3666.67 | 0.0 | 3666.67 | Historical Day Total (17 customers, 30 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261119 | 1795069800000 | 2026-11-19 | 2026 | 2026-11 | Wk 3 | 2026-W47 | SERVED |  | Historical | 26 | 3310.0 | 157.62 | 3152.38 | 0.0 | 3152.38 | Historical Day Total (15 customers, 26 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261120 | 1795156200000 | 2026-11-20 | 2026 | 2026-11 | Wk 3 | 2026-W47 | SERVED |  | Historical | 44 | 5660.0 | 269.52 | 5390.48 | 0.0 | 5390.48 | Historical Day Total (26 customers, 44 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261121 | 1795242600000 | 2026-11-21 | 2026 | 2026-11 | Wk 3 | 2026-W47 | SERVED |  | Historical | 41 | 5100.0 | 242.86 | 4857.14 | 0.0 | 4857.14 | Historical Day Total (23 customers, 41 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261122 | 1795329000000 | 2026-11-22 | 2026 | 2026-11 | Wk 4 | 2026-W47 | SERVED |  | Historical | 39 | 5050.0 | 240.48 | 4809.52 | 0.0 | 4809.52 | Historical Day Total (22 customers, 39 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261123 | 1795415400000 | 2026-11-23 | 2026 | 2026-11 | Wk 4 | 2026-W48 | SERVED |  | Historical | 33 | 3855.0 | 183.57 | 3671.43 | 0.0 | 3671.43 | Historical Day Total (20 customers, 33 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261124 | 1795501800000 | 2026-11-24 | 2026 | 2026-11 | Wk 4 | 2026-W48 | SERVED |  | Historical | 51 | 5790.0 | 275.71 | 5514.29 | 0.0 | 5514.29 | Historical Day Total (30 customers, 51 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261125 | 1795588200000 | 2026-11-25 | 2026 | 2026-11 | Wk 4 | 2026-W48 | SERVED |  | Historical | 18 | 2250.0 | 107.14 | 2142.86 | 0.0 | 2142.86 | Historical Day Total (10 customers, 18 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261126 | 1795674600000 | 2026-11-26 | 2026 | 2026-11 | Wk 4 | 2026-W48 | SERVED |  | Historical | 48 | 5420.0 | 258.1 | 5161.9 | 0.0 | 5161.9 | Historical Day Total (26 customers, 48 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261127 | 1795761000000 | 2026-11-27 | 2026 | 2026-11 | Wk 4 | 2026-W48 | SERVED |  | Historical | 41 | 4620.0 | 220.0 | 4400.0 | 0.0 | 4400.0 | Historical Day Total (26 customers, 41 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261128 | 1795847400000 | 2026-11-28 | 2026 | 2026-11 | Wk 4 | 2026-W48 | SERVED |  | Historical | 78 | 9020.0 | 429.52 | 8590.48 | 0.0 | 8590.48 | Historical Day Total (43 customers, 78 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261129 | 1795933800000 | 2026-11-29 | 2026 | 2026-11 | Wk 5 | 2026-W48 | SERVED |  | Historical | 71 | 8070.0 | 384.29 | 7685.71 | 0.0 | 7685.71 | Historical Day Total (44 customers, 71 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261130 | 1796020200000 | 2026-11-30 | 2026 | 2026-11 | Wk 5 | 2026-W49 | SERVED |  | Historical | 27 | 2900.0 | 138.1 | 2761.9 | 0.0 | 2761.9 | Historical Day Total (18 customers, 27 items) | [] | Imported from old tracker (November). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261203 | 1796279400000 | 2026-12-03 | 2026 | 2026-12 | Wk 1 | 2026-W49 | SERVED |  | Historical | 26 | 3970.0 | 189.05 | 3780.95 | 0.0 | 3780.95 | Historical Day Total (18 customers, 26 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261204 | 1796365800000 | 2026-12-04 | 2026 | 2026-12 | Wk 1 | 2026-W49 | SERVED |  | Historical | 29 | 3660.0 | 174.29 | 3485.71 | 0.0 | 3485.71 | Historical Day Total (21 customers, 29 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261205 | 1796452200000 | 2026-12-05 | 2026 | 2026-12 | Wk 1 | 2026-W49 | SERVED |  | Historical | 40 | 5700.0 | 271.43 | 5428.57 | 0.0 | 5428.57 | Historical Day Total (21 customers, 40 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261206 | 1796538600000 | 2026-12-06 | 2026 | 2026-12 | Wk 1 | 2026-W49 | SERVED |  | Historical | 22 | 3160.0 | 150.48 | 3009.52 | 0.0 | 3009.52 | Historical Day Total (14 customers, 22 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261207 | 1796625000000 | 2026-12-07 | 2026 | 2026-12 | Wk 1 | 2026-W50 | SERVED |  | Historical | 13 | 1920.0 | 91.43 | 1828.57 | 0.0 | 1828.57 | Historical Day Total (8 customers, 13 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261208 | 1796711400000 | 2026-12-08 | 2026 | 2026-12 | Wk 2 | 2026-W50 | SERVED |  | Historical | 57 | 7850.0 | 373.81 | 7476.19 | 0.0 | 7476.19 | Historical Day Total (27 customers, 57 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261210 | 1796884200000 | 2026-12-10 | 2026 | 2026-12 | Wk 2 | 2026-W50 | SERVED |  | Historical | 28 | 3900.0 | 185.71 | 3714.29 | 0.0 | 3714.29 | Historical Day Total (18 customers, 28 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261211 | 1796970600000 | 2026-12-11 | 2026 | 2026-12 | Wk 2 | 2026-W50 | SERVED |  | Historical | 42 | 4460.0 | 212.38 | 4247.62 | 0.0 | 4247.62 | Historical Day Total (25 customers, 42 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261212 | 1797057000000 | 2026-12-12 | 2026 | 2026-12 | Wk 2 | 2026-W50 | SERVED |  | Historical | 45 | 7120.0 | 339.05 | 6780.95 | 0.0 | 6780.95 | Historical Day Total (27 customers, 45 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261213 | 1797143400000 | 2026-12-13 | 2026 | 2026-12 | Wk 2 | 2026-W50 | SERVED |  | Historical | 48 | 7560.0 | 360.0 | 7200.0 | 0.0 | 7200.0 | Historical Day Total (28 customers, 48 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261214 | 1797229800000 | 2026-12-14 | 2026 | 2026-12 | Wk 2 | 2026-W51 | SERVED |  | Historical | 35 | 5250.0 | 250.0 | 5000.0 | 0.0 | 5000.0 | Historical Day Total (18 customers, 35 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261215 | 1797316200000 | 2026-12-15 | 2026 | 2026-12 | Wk 3 | 2026-W51 | SERVED |  | Historical | 49 | 7070.0 | 336.67 | 6733.33 | 0.0 | 6733.33 | Historical Day Total (25 customers, 49 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |
| HIST-SALE-20261216 | 1797402600000 | 2026-12-16 | 2026 | 2026-12 | Wk 3 | 2026-W51 | SERVED |  | Historical | 45 | 4900.0 | 233.33 | 4666.67 | 0.0 | 4666.67 | Historical Day Total (21 customers, 45 items) | [] | Imported from old tracker (December). Item-wise COGS not recorded in old sheet. |

---

## Table 2: `Expenses` (Columns A–K — 341 Deduplicated Rows)

| ExpenseID | TimestampMs | Date | Year | Month | WeekOfMonth | ISOWeek | Category | Description | PaidBy | Amount |
| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |
| HIST-EXP-20260824-001 | 1787553000000 | 2026-08-24 | 2026 | 2026-08 | Wk 4 | 2026-W35 | Business | Petrol | Aakash | 1000.0 |
| HIST-EXP-20260824-002 | 1787553000000 | 2026-08-24 | 2026 | 2026-08 | Wk 4 | 2026-W35 | Kitchen | Stickers and Frame | Jatin | 400.0 |
| HIST-EXP-20260825-003 | 1787639400000 | 2026-08-25 | 2026 | 2026-08 | Wk 4 | 2026-W35 | Chef | Chef(Naresh) | Aakash | 6000.0 |
| HIST-EXP-20260901-004 | 1788244200000 | 2026-09-01 | 2026 | 2026-09 | Wk 1 | 2026-W36 | Kitchen | Base Kitchen Deposite and rent | Aakash | 16000.0 |
| HIST-EXP-20260902-005 | 1788330600000 | 2026-09-02 | 2026 | 2026-09 | Wk 1 | 2026-W36 | Kitchen | Deep Fridger | Jatin | 15000.0 |
| HIST-EXP-20260902-006 | 1788330600000 | 2026-09-02 | 2026 | 2026-09 | Wk 1 | 2026-W36 | Business | Food Cart Advance | Aakash | 20000.0 |
| HIST-EXP-20260906-007 | 1788676200000 | 2026-09-06 | 2026 | 2026-09 | Wk 1 | 2026-W36 | Kitchen | Mixy | Jatin | 3400.0 |
| HIST-EXP-20260908-008 | 1788849000000 | 2026-09-08 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Flipkart kitchen | Jatin | 1740.0 |
| HIST-EXP-20260908-009 | 1788849000000 | 2026-09-08 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Kadhai Begone and kitchen equiments | Jatin | 4893.0 |
| HIST-EXP-20260908-010 | 1788849000000 | 2026-09-08 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Kitchen equipments griller, tava, fryer and fries | Jatin | 31000.0 |
| HIST-EXP-20260908-011 | 1788849000000 | 2026-09-08 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Business | Porter | Jatin | 950.0 |
| HIST-EXP-20260908-012 | 1788849000000 | 2026-09-08 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Table for Base kitchen | Jatin | 11000.0 |
| HIST-EXP-20260909-013 | 1788935400000 | 2026-09-09 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Chef | Advance to Vijay | Jatin | 5000.0 |
| HIST-EXP-20260909-014 | 1788935400000 | 2026-09-09 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Amazon Items | Jatin | 4000.0 |
| HIST-EXP-20260909-015 | 1788935400000 | 2026-09-09 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Exhaust | Jatin | 1350.0 |
| HIST-EXP-20260909-016 | 1788935400000 | 2026-09-09 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Lucky Trading | Jatin | 1330.0 |
| HIST-EXP-20260909-017 | 1788935400000 | 2026-09-09 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Metro mall | Jatin | 3400.0 |
| HIST-EXP-20260909-018 | 1788935400000 | 2026-09-09 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Business | Porter | Aakash | 837.0 |
| HIST-EXP-20260909-019 | 1788935400000 | 2026-09-09 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Business | Porter | Aakash | 950.0 |
| HIST-EXP-20260910-020 | 1789021800000 | 2026-09-10 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | 16gej 304 sheet | Jatin | 20000.0 |
| HIST-EXP-20260910-021 | 1789021800000 | 2026-09-10 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Chopper and plastic | Jatin | 1550.0 |
| HIST-EXP-20260910-022 | 1789021800000 | 2026-09-10 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Cylinder | Jatin | 2300.0 |
| HIST-EXP-20260910-023 | 1789021800000 | 2026-09-10 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Electrical | Jatin | 3080.0 |
| HIST-EXP-20260910-024 | 1789021800000 | 2026-09-10 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Business | Food Cart Advance | Aakash | 20000.0 |
| HIST-EXP-20260910-025 | 1789021800000 | 2026-09-10 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Masale + Grocery + Dusting Clothes + Safai and Cement | Jatin | 2140.0 |
| HIST-EXP-20260910-026 | 1789021800000 | 2026-09-10 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Rent Commission | Jatin | 4000.0 |
| HIST-EXP-20260911-027 | 1789108200000 | 2026-09-11 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Business | 16gej 304 sheet | Aakash | 2500.0 |
| HIST-EXP-20260911-028 | 1789108200000 | 2026-09-11 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Grocery and Spices | Jatin | 270.0 |
| HIST-EXP-20260911-029 | 1789108200000 | 2026-09-11 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Kitchen Matterial | Jatin | 500.0 |
| HIST-EXP-20260911-030 | 1789108200000 | 2026-09-11 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Porter Fridge | Aakash | 736.0 |
| HIST-EXP-20260911-031 | 1789108200000 | 2026-09-11 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Tub + Masale Boxes | Aakash | 750.0 |
| HIST-EXP-20260911-032 | 1789108200000 | 2026-09-11 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Zepto | Aakash | 978.0 |
| HIST-EXP-20260912-033 | 1789194600000 | 2026-09-12 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Amazon Items | Jatin | 750.0 |
| HIST-EXP-20260912-034 | 1789194600000 | 2026-09-12 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Bun Bread, Butter, Jeera and Coldrinks | Jatin | 820.0 |
| HIST-EXP-20260912-035 | 1789194600000 | 2026-09-12 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Dustbin | Jatin | 485.0 |
| HIST-EXP-20260912-036 | 1789194600000 | 2026-09-12 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Sheesha and Exhaust | Jatin | 350.0 |
| HIST-EXP-20260913-037 | 1789281000000 | 2026-09-13 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Amazon Items | Jatin | 960.0 |
| HIST-EXP-20260913-038 | 1789281000000 | 2026-09-13 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Amazon MOP | Aakash | 600.0 |
| HIST-EXP-20260913-039 | 1789281000000 | 2026-09-13 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Grocery | Jatin | 250.0 |
| HIST-EXP-20260913-040 | 1789281000000 | 2026-09-13 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Business | Petrol | Jatin | 4500.0 |
| HIST-EXP-20260913-041 | 1789281000000 | 2026-09-13 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Sauce and Chesse and oil and burger buns | Aakash | 465.0 |
| HIST-EXP-20260913-042 | 1789281000000 | 2026-09-13 | 2026 | 2026-09 | Wk 2 | 2026-W37 | Kitchen | Zepto | Aakash | 760.0 |
| HIST-EXP-20260914-043 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Business | Amazon Products | Jatin | 1998.0 |
| HIST-EXP-20260914-044 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Business | Fire Extinguisher | Aakash | 1450.0 |
| HIST-EXP-20260914-045 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Business | Flipkart | Jatin | 1532.0 |
| HIST-EXP-20260914-046 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Business | Nera Globals | Aakash | 46764.0 |
| HIST-EXP-20260914-047 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Business | Porter | Jatin | 1150.0 |
| HIST-EXP-20260914-048 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Kitchen | Sabji + Sauce + Butter | Jatin | 1130.0 |
| HIST-EXP-20260914-049 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Kitchen | Zepto | Aakash | 205.0 |
| HIST-EXP-20260914-050 | 1789367400000 | 2026-09-14 | 2026 | 2026-09 | Wk 2 | 2026-W38 | Kitchen | Zepto | Jatin | 340.0 |
| HIST-EXP-20260915-051 | 1789453800000 | 2026-09-15 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Chef | Advance to Vijay | Jatin | 500.0 |
| HIST-EXP-20260915-052 | 1789453800000 | 2026-09-15 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Bakery | Aakash | 850.0 |
| HIST-EXP-20260915-053 | 1789453800000 | 2026-09-15 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Key + Screws + Aloo | Aakash | 280.0 |
| HIST-EXP-20260915-054 | 1789453800000 | 2026-09-15 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Metro mall | Aakash | 7170.0 |
| HIST-EXP-20260915-055 | 1789453800000 | 2026-09-15 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Veggy + Paneer + Plates | Jatin | 700.0 |
| HIST-EXP-20260915-056 | 1789453800000 | 2026-09-15 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Zepto | Jatin | 190.0 |
| HIST-EXP-20260916-057 | 1789540200000 | 2026-09-16 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Alumium + Jhadu + Pani + Burger bun | Jatin | 1420.0 |
| HIST-EXP-20260916-058 | 1789540200000 | 2026-09-16 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Chopping board, Knifes, Dustpan, Sauce bottle | Aakash | 1890.0 |
| HIST-EXP-20260916-059 | 1789540200000 | 2026-09-16 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Food Cart Advance | Jatin | 40000.0 |
| HIST-EXP-20260916-060 | 1789540200000 | 2026-09-16 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Onion, Safai, Bun Bread | Jatin | 870.0 |
| HIST-EXP-20260916-061 | 1789540200000 | 2026-09-16 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Tshirts Print | Aakash | 5077.0 |
| HIST-EXP-20260917-062 | 1789626600000 | 2026-09-17 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Gimmik Burger | Aakash | 720.0 |
| HIST-EXP-20260917-063 | 1789626600000 | 2026-09-17 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | KItchen Saman | Jatin | 575.0 |
| HIST-EXP-20260917-064 | 1789626600000 | 2026-09-17 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Lettuce and bun | Jatin | 260.0 |
| HIST-EXP-20260917-065 | 1789626600000 | 2026-09-17 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Petpooja | Jatin | 12980.0 |
| HIST-EXP-20260917-066 | 1789626600000 | 2026-09-17 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Stamp | Jatin | 1650.0 |
| HIST-EXP-20260917-067 | 1789626600000 | 2026-09-17 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Utensills | Aakash | 590.0 |
| HIST-EXP-20260917-068 | 1789626600000 | 2026-09-17 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Vegetables and Paneer | Jatin | 300.0 |
| HIST-EXP-20260918-069 | 1789713000000 | 2026-09-18 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | BlinkIT | Aakash | 215.0 |
| HIST-EXP-20260919-070 | 1789799400000 | 2026-09-19 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | BlinkIT | Aakash | 222.0 |
| HIST-EXP-20260919-071 | 1789799400000 | 2026-09-19 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Kamraan Bakery | Aakash | 350.0 |
| HIST-EXP-20260919-072 | 1789799400000 | 2026-09-19 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Masale + Rubber + Spoon stand | Jatin | 865.0 |
| HIST-EXP-20260919-073 | 1789799400000 | 2026-09-19 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Metro mall | Aakash | 3220.0 |
| HIST-EXP-20260920-074 | 1789885800000 | 2026-09-20 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Exhaust | Aakash | 900.0 |
| HIST-EXP-20260920-075 | 1789885800000 | 2026-09-20 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Kitchen | Kitchen Expense | Jatin | 580.0 |
| HIST-EXP-20260920-076 | 1789885800000 | 2026-09-20 | 2026 | 2026-09 | Wk 3 | 2026-W38 | Business | Petrol | Aakash | 4500.0 |
| HIST-EXP-20260921-077 | 1789972200000 | 2026-09-21 | 2026 | 2026-09 | Wk 3 | 2026-W39 | Business | A.V Packers | Aakash | 12400.0 |
| HIST-EXP-20260921-078 | 1789972200000 | 2026-09-21 | 2026 | 2026-09 | Wk 3 | 2026-W39 | Business | Food Cart Advance | Aakash | 10000.0 |
| HIST-EXP-20260921-079 | 1789972200000 | 2026-09-21 | 2026 | 2026-09 | Wk 3 | 2026-W39 | Kitchen | Satyam Kitchen Expense | Jatin | 1000.0 |
| HIST-EXP-20260921-080 | 1789972200000 | 2026-09-21 | 2026 | 2026-09 | Wk 3 | 2026-W39 | Business | Sink for Cart | Aakash | 460.0 |
| HIST-EXP-20260921-081 | 1789972200000 | 2026-09-21 | 2026 | 2026-09 | Wk 3 | 2026-W39 | Business | Tanki | Aakash | 1700.0 |
| HIST-EXP-20260922-082 | 1790058600000 | 2026-09-22 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Hinges for Foldable table | Aakash | 650.0 |
| HIST-EXP-20260922-083 | 1790058600000 | 2026-09-22 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Kitchen, Bun, Porter, Cheese, Tortillas | Jatin | 2365.0 |
| HIST-EXP-20260923-084 | 1790145000000 | 2026-09-23 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Food Cart Advance | Aakash | 9000.0 |
| HIST-EXP-20260923-085 | 1790145000000 | 2026-09-23 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Kitchen Expense | Jatin | 2690.0 |
| HIST-EXP-20260924-086 | 1790231400000 | 2026-09-24 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Bun Bread | Jatin | 2250.0 |
| HIST-EXP-20260924-087 | 1790231400000 | 2026-09-24 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Factory + Palstic | Aakash | 2200.0 |
| HIST-EXP-20260924-088 | 1790231400000 | 2026-09-24 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Nera Globals | Jatin | 3311.0 |
| HIST-EXP-20260924-089 | 1790231400000 | 2026-09-24 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Porter | Aakash | 700.0 |
| HIST-EXP-20260925-090 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Baloon Decoration | Jatin | 1000.0 |
| HIST-EXP-20260925-091 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Baloon Decoration | Aakash | 2500.0 |
| HIST-EXP-20260925-092 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Banta | Jatin | 130.0 |
| HIST-EXP-20260925-093 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Cylinder | Aakash | 4000.0 |
| HIST-EXP-20260925-094 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Kitchen Material | Jatin | 2690.0 |
| HIST-EXP-20260925-095 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Lucky Trading | Aakash | 2640.0 |
| HIST-EXP-20260925-096 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Metro Mall | Aakash | 7316.0 |
| HIST-EXP-20260925-097 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Opening Misleneous | Aakash | 7000.0 |
| HIST-EXP-20260925-098 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Opening Misleneous | Jatin | 1690.0 |
| HIST-EXP-20260925-099 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Paytm Machine | Aakash | 12506.0 |
| HIST-EXP-20260925-100 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Shagun Sweet | Aakash | 2300.0 |
| HIST-EXP-20260925-101 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Tampoo | Aakash | 2000.0 |
| HIST-EXP-20260925-102 | 1790317800000 | 2026-09-25 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Veggies | Jatin | 260.0 |
| HIST-EXP-20260926-103 | 1790404200000 | 2026-09-26 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Bun Bread | Jatin | 1440.0 |
| HIST-EXP-20260926-104 | 1790404200000 | 2026-09-26 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Cylinder | Aakash | 6000.0 |
| HIST-EXP-20260926-105 | 1790404200000 | 2026-09-26 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Kaju and everything | Jatin | 2130.0 |
| HIST-EXP-20260926-106 | 1790404200000 | 2026-09-26 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Pandit Ji | Jatin | 1100.0 |
| HIST-EXP-20260926-107 | 1790404200000 | 2026-09-26 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Paneer and miscellaneous | Aakash | 2090.0 |
| HIST-EXP-20260926-108 | 1790404200000 | 2026-09-26 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Business | Prateek Bhaiya | Aakash | 20000.0 |
| HIST-EXP-20260926-109 | 1790404200000 | 2026-09-26 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Veggies | Jatin | 1140.0 |
| HIST-EXP-20260927-110 | 1790490600000 | 2026-09-27 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | BlinkIT and miscellaneous | Aakash | 1097.0 |
| HIST-EXP-20260927-111 | 1790490600000 | 2026-09-27 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Gas, Refind, Water | Jatin | 810.0 |
| HIST-EXP-20260927-112 | 1790490600000 | 2026-09-27 | 2026 | 2026-09 | Wk 4 | 2026-W39 | Kitchen | Tortilla | Aakash | 1030.0 |
| HIST-EXP-20260929-113 | 1790663400000 | 2026-09-29 | 2026 | 2026-09 | Wk 5 | 2026-W40 | Chef | Vijay Salary (September) | Jatin | 2500.0 |
| HIST-EXP-20260929-114 | 1790663400000 | 2026-09-29 | 2026 | 2026-09 | Wk 5 | 2026-W40 | Kitchen | miscellaneous | Aakash | 600.0 |
| HIST-EXP-20260930-115 | 1790749800000 | 2026-09-30 | 2026 | 2026-09 | Wk 5 | 2026-W40 | Kitchen | Kitchen Material | Jatin | 700.0 |
| HIST-EXP-20260930-116 | 1790749800000 | 2026-09-30 | 2026 | 2026-09 | Wk 5 | 2026-W40 | Business | Rizwan | Jatin | 5000.0 |
| HIST-EXP-20260930-117 | 1790749800000 | 2026-09-30 | 2026 | 2026-09 | Wk 5 | 2026-W40 | Business | Rizwan, Bartan and Petrol | Aakash | 5230.0 |
| HIST-EXP-20260930-118 | 1790749800000 | 2026-09-30 | 2026 | 2026-09 | Wk 5 | 2026-W40 | Chef | Vijay Salary (September) | Aakash | 14500.0 |
| HIST-EXP-20261001-119 | 1790836200000 | 2026-10-01 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Iron Tikki, Ice Box, Cylinder, Standies | Aakash | 6205.0 |
| HIST-EXP-20261001-120 | 1790836200000 | 2026-10-01 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Pay to Prateek | Jatin | 5000.0 |
| HIST-EXP-20261001-121 | 1790836200000 | 2026-10-01 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Vynalye to Shivam | Jatin | 12000.0 |
| HIST-EXP-20261001-122 | 1790836200000 | 2026-10-01 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Welding, Chatkni, Building Material | Jatin | 10200.0 |
| HIST-EXP-20261002-123 | 1790922600000 | 2026-10-02 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Bread | Aakash | 240.0 |
| HIST-EXP-20261002-124 | 1790922600000 | 2026-10-02 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Paneer and Ice berg, Refind | Jatin | 1370.0 |
| HIST-EXP-20261002-125 | 1790922600000 | 2026-10-02 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Parking for cart | Aakash | 500.0 |
| HIST-EXP-20261002-126 | 1790922600000 | 2026-10-02 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Petrol | Aakash | 4200.0 |
| HIST-EXP-20261002-127 | 1790922600000 | 2026-10-02 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Regulator | Jatin | 200.0 |
| HIST-EXP-20261002-128 | 1790922600000 | 2026-10-02 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Silicon, Thinner and Gas regulator + Blinkit | Aakash | 1698.0 |
| HIST-EXP-20261003-129 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Bread and Bun | Jatin | 520.0 |
| HIST-EXP-20261003-130 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Ketchup and Stationary | Aakash | 313.0 |
| HIST-EXP-20261003-131 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Keys and Chain | Jatin | 885.0 |
| HIST-EXP-20261003-132 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Marketing | Marketing | Jatin | 5000.0 |
| HIST-EXP-20261003-133 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Paneer and Veggies | Jatin | 1475.0 |
| HIST-EXP-20261003-134 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Zepto | Jatin | 1674.0 |
| HIST-EXP-20261003-135 | 1791009000000 | 2026-10-03 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Zepto | Aakash | 597.0 |
| HIST-EXP-20261004-136 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Amul Butter | Jatin | 620.0 |
| HIST-EXP-20261004-137 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Inverter, Refind, Plastic, Paneer and Veggies | Jatin | 4310.0 |
| HIST-EXP-20261004-138 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Metro Mall | Aakash | 11983.0 |
| HIST-EXP-20261004-139 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Porter | Aakash | 366.0 |
| HIST-EXP-20261004-140 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Cheese Blend, Tortilla, and Ketchup | Aakash | 4560.0 |
| HIST-EXP-20261004-141 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Cylinder | Aakash | 2900.0 |
| HIST-EXP-20261004-142 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Dustbin, Garbage bag and channi | Aakash | 1270.0 |
| HIST-EXP-20261004-143 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Kitchen | Ice and miscellaneous | Aakash | 400.0 |
| HIST-EXP-20261004-144 | 1791095400000 | 2026-10-04 | 2026 | 2026-10 | Wk 1 | 2026-W40 | Business | Porter | Aakash | 320.0 |
| HIST-EXP-20261005-145 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | Sabji + Banta + Paneer + Paan | Jatin | 1378.0 |
| HIST-EXP-20261005-146 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Business | Tyre Puncture | Jatin | 550.0 |
| HIST-EXP-20261005-147 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | Amazon | Aakash | 2489.0 |
| HIST-EXP-20261005-148 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | BlinkIT, Juna and IceCube | Aakash | 657.0 |
| HIST-EXP-20261005-149 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Chef | Rohit Salary | Aakash | 11200.0 |
| HIST-EXP-20261005-150 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Business | Tyre Puncture | Aakash | 700.0 |
| HIST-EXP-20261005-151 | 1791181800000 | 2026-10-05 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Chef | Vijay Convence | Aakash | 500.0 |
| HIST-EXP-20261006-152 | 1791268200000 | 2026-10-06 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | Banta including | Jatin | 660.0 |
| HIST-EXP-20261006-153 | 1791268200000 | 2026-10-06 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | Burger Bun | Jatin | 860.0 |
| HIST-EXP-20261006-154 | 1791268200000 | 2026-10-06 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Business | Maintainance September | Jatin | 500.0 |
| HIST-EXP-20261006-155 | 1791268200000 | 2026-10-06 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | Paneer | Jatin | 170.0 |
| HIST-EXP-20261006-156 | 1791268200000 | 2026-10-06 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | BlinkIT | Aakash | 404.0 |
| HIST-EXP-20261006-157 | 1791268200000 | 2026-10-06 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | Soda, Limonata, Bisleri | Jatin | 720.0 |
| HIST-EXP-20261007-158 | 1791354600000 | 2026-10-07 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Business | Cook and Chef | Aakash | 1061.0 |
| HIST-EXP-20261007-159 | 1791354600000 | 2026-10-07 | 2026 | 2026-10 | Wk 1 | 2026-W41 | Kitchen | Plastic Boxes | Aakash | 1000.0 |
| HIST-EXP-20261008-160 | 1791441000000 | 2026-10-08 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Kitchen | Paneer, Butter, Masale, Refind, Veggies, Bun Bread | Jatin | 3235.0 |
| HIST-EXP-20261008-161 | 1791441000000 | 2026-10-08 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Kitchen | BlinkIT | Aakash | 441.0 |
| HIST-EXP-20261008-162 | 1791441000000 | 2026-10-08 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Kitchen | Metro Mall | Aakash | 4980.0 |
| HIST-EXP-20261009-163 | 1791527400000 | 2026-10-09 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Kitchen | Veggies | Jatin | 640.0 |
| HIST-EXP-20261010-164 | 1791613800000 | 2026-10-10 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Kitchen | Paneer and Burger | Jatin | 1179.0 |
| HIST-EXP-20261010-165 | 1791613800000 | 2026-10-10 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Business | Police | Jatin | 10000.0 |
| HIST-EXP-20261010-166 | 1791613800000 | 2026-10-10 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Business | Printer | Jatin | 4300.0 |
| HIST-EXP-20261010-167 | 1791613800000 | 2026-10-10 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Kitchen | BlinkIT | Aakash | 1448.0 |
| HIST-EXP-20261010-168 | 1791613800000 | 2026-10-10 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Business | Petrol two times | Aakash | 5700.0 |
| HIST-EXP-20261010-169 | 1791613800000 | 2026-10-10 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Business | Puncture | Aakash | 700.0 |
| HIST-EXP-20261011-170 | 1791700200000 | 2026-10-11 | 2026 | 2026-10 | Wk 2 | 2026-W41 | Business | Tyre | Jatin | 3000.0 |
| HIST-EXP-20261012-171 | 1791786600000 | 2026-10-12 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | Amazon | Jatin | 1700.0 |
| HIST-EXP-20261012-172 | 1791786600000 | 2026-10-12 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Kitchen | Paneer and Burger | Jatin | 410.0 |
| HIST-EXP-20261012-173 | 1791786600000 | 2026-10-12 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | Petrol | Jatin | 500.0 |
| HIST-EXP-20261012-174 | 1791786600000 | 2026-10-12 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | Welding, Tyre | Jatin | 3700.0 |
| HIST-EXP-20261013-175 | 1791873000000 | 2026-10-13 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | Metro Mall | Aakash | 7850.0 |
| HIST-EXP-20261013-176 | 1791873000000 | 2026-10-13 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | Porter | Aakash | 486.0 |
| HIST-EXP-20261013-177 | 1791873000000 | 2026-10-13 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Kitchen | Veggies and Paneer | Jatin | 1220.0 |
| HIST-EXP-20261014-178 | 1791959400000 | 2026-10-14 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | BlinkIT and Zepto | Aakash | 505.0 |
| HIST-EXP-20261014-179 | 1791959400000 | 2026-10-14 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Kitchen | Paneer | Jatin | 340.0 |
| HIST-EXP-20261014-180 | 1791959400000 | 2026-10-14 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | Pay for Mandir | Aakash | 500.0 |
| HIST-EXP-20261014-181 | 1791959400000 | 2026-10-14 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Chef | Pay to Vijay Advance and Travel and recharge | Aakash | 2299.0 |
| HIST-EXP-20261014-182 | 1791959400000 | 2026-10-14 | 2026 | 2026-10 | Wk 2 | 2026-W42 | Business | Petrol | Aakash | 4100.0 |
| HIST-EXP-20261015-183 | 1792045800000 | 2026-10-15 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Fry Pan | Jatin | 1180.0 |
| HIST-EXP-20261015-184 | 1792045800000 | 2026-10-15 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Business | Porter | Jatin | 410.0 |
| HIST-EXP-20261015-185 | 1792045800000 | 2026-10-15 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Business | Rent | Jatin | 8000.0 |
| HIST-EXP-20261015-186 | 1792045800000 | 2026-10-15 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Zepto | Aakash | 319.0 |
| HIST-EXP-20261016-187 | 1792132200000 | 2026-10-16 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Marketing | Google Ads | Jatin | 500.0 |
| HIST-EXP-20261016-188 | 1792132200000 | 2026-10-16 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Metro Mall | Aakash | 3420.0 |
| HIST-EXP-20261016-189 | 1792132200000 | 2026-10-16 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Pan, Koyla, Liquid | Aakash | 710.0 |
| HIST-EXP-20261016-190 | 1792132200000 | 2026-10-16 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Paneer | Jatin | 920.0 |
| HIST-EXP-20261016-191 | 1792132200000 | 2026-10-16 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Paneer and Kirana and Veggies | Jatin | 2172.0 |
| HIST-EXP-20261017-192 | 1792218600000 | 2026-10-17 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | BlinkIT and Zepto | Aakash | 3009.0 |
| HIST-EXP-20261017-193 | 1792218600000 | 2026-10-17 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | GN Pan | Aakash | 5730.0 |
| HIST-EXP-20261017-194 | 1792218600000 | 2026-10-17 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Panner | Jatin | 740.0 |
| HIST-EXP-20261018-195 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | BlinkIT and Zepto | Aakash | 1118.0 |
| HIST-EXP-20261018-196 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Burger Bun | Aakash | 250.0 |
| HIST-EXP-20261018-197 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Cylinder + Security | Aakash | 6500.0 |
| HIST-EXP-20261018-198 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Business | Electrician | Jatin | 240.0 |
| HIST-EXP-20261018-199 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Business | Electricity Bill | Jatin | 2300.0 |
| HIST-EXP-20261018-200 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Kitchen | Paneer and Veggies | Jatin | 1900.0 |
| HIST-EXP-20261018-201 | 1792305000000 | 2026-10-18 | 2026 | 2026-10 | Wk 3 | 2026-W42 | Chef | Pay to Vijay Advance and Travel | Aakash | 2000.0 |
| HIST-EXP-20261019-202 | 1792391400000 | 2026-10-19 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Kitchen | Bun Bread and Kitchen | Jatin | 2200.0 |
| HIST-EXP-20261019-203 | 1792391400000 | 2026-10-19 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Business | Petrol | Jatin | 1000.0 |
| HIST-EXP-20261020-204 | 1792477800000 | 2026-10-20 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Kitchen | BlinkIT | Aakash | 913.0 |
| HIST-EXP-20261020-205 | 1792477800000 | 2026-10-20 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Kitchen | Metro Mall | Aakash | 4854.0 |
| HIST-EXP-20261020-206 | 1792477800000 | 2026-10-20 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Kitchen | Paneer and Kirana | Jatin | 1740.0 |
| HIST-EXP-20261021-207 | 1792564200000 | 2026-10-21 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Kitchen | Cash Bag | Aakash | 530.0 |
| HIST-EXP-20261021-208 | 1792564200000 | 2026-10-21 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Kitchen | Paneer and Kirana | Jatin | 512.0 |
| HIST-EXP-20261021-209 | 1792564200000 | 2026-10-21 | 2026 | 2026-10 | Wk 3 | 2026-W43 | Kitchen | Zepto | Aakash | 205.0 |
| HIST-EXP-20261022-210 | 1792650600000 | 2026-10-22 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Bun Bread and Kitchen | Jatin | 1760.0 |
| HIST-EXP-20261022-211 | 1792650600000 | 2026-10-22 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Lucky Marketing | Aakash | 2400.0 |
| HIST-EXP-20261022-212 | 1792650600000 | 2026-10-22 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Paneer and Kirana and Veggies and Satyam | Jatin | 2552.0 |
| HIST-EXP-20261022-213 | 1792650600000 | 2026-10-22 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Zepto | Aakash | 649.0 |
| HIST-EXP-20261023-214 | 1792737000000 | 2026-10-23 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Chips | Jatin | 200.0 |
| HIST-EXP-20261023-215 | 1792737000000 | 2026-10-23 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Cylinder | Aakash | 3000.0 |
| HIST-EXP-20261023-216 | 1792737000000 | 2026-10-23 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Kirana | Jatin | 510.0 |
| HIST-EXP-20261023-217 | 1792737000000 | 2026-10-23 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Zepto and Satyam | Aakash | 1235.0 |
| HIST-EXP-20261024-218 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Bread and Bun | Jatin | 1440.0 |
| HIST-EXP-20261024-219 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Business | Containers and Porter | Aakash | 550.0 |
| HIST-EXP-20261024-220 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Kettel Repair and Panner | Jatin | 472.0 |
| HIST-EXP-20261024-221 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Nutri Blender | Jatin | 4830.0 |
| HIST-EXP-20261024-222 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Marketing | Pay to Naitik | Aakash | 1730.0 |
| HIST-EXP-20261024-223 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Marketing | Pay to Yuvraj and Influencer | Aakash | 1500.0 |
| HIST-EXP-20261024-224 | 1792823400000 | 2026-10-24 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Tortilla, Cheese Blend, and Tandoori | Aakash | 6240.0 |
| HIST-EXP-20261025-225 | 1792909800000 | 2026-10-25 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Business | Amazon | Jatin | 1200.0 |
| HIST-EXP-20261025-226 | 1792909800000 | 2026-10-25 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Paneer, Sabji and BlinkIT | Jatin | 1730.0 |
| HIST-EXP-20261025-227 | 1792909800000 | 2026-10-25 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Chef | Pay to Vijay Advance | Aakash | 3000.0 |
| HIST-EXP-20261025-228 | 1792909800000 | 2026-10-25 | 2026 | 2026-10 | Wk 4 | 2026-W43 | Kitchen | Stand and BlinkIT | Aakash | 1228.0 |
| HIST-EXP-20261026-229 | 1792996200000 | 2026-10-26 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Kitchen | Amul Butter and Paneer | Jatin | 1530.0 |
| HIST-EXP-20261026-230 | 1792996200000 | 2026-10-26 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Kitchen | Metro Mall | Aakash | 7244.0 |
| HIST-EXP-20261027-231 | 1793082600000 | 2026-10-27 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Business | Cylinder | Aakash | 3000.0 |
| HIST-EXP-20261027-232 | 1793082600000 | 2026-10-27 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Business | Petrol | Aakash | 4210.0 |
| HIST-EXP-20261027-233 | 1793082600000 | 2026-10-27 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Kitchen | Zepto | Jatin | 550.0 |
| HIST-EXP-20261027-234 | 1793082600000 | 2026-10-27 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Kitchen | Zepto | Aakash | 930.0 |
| HIST-EXP-20261028-235 | 1793169000000 | 2026-10-28 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Business | Garbage Bag and Paper roll | Aakash | 1580.0 |
| HIST-EXP-20261028-236 | 1793169000000 | 2026-10-28 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Kitchen | Ice | Aakash | 100.0 |
| HIST-EXP-20261028-237 | 1793169000000 | 2026-10-28 | 2026 | 2026-10 | Wk 4 | 2026-W44 | Kitchen | Panner and Salt and Veggies | Jatin | 1335.0 |
| HIST-EXP-20261029-238 | 1793255400000 | 2026-10-29 | 2026 | 2026-10 | Wk 5 | 2026-W44 | Kitchen | Bun Bread | Jatin | 1540.0 |
| HIST-EXP-20261029-239 | 1793255400000 | 2026-10-29 | 2026 | 2026-10 | Wk 5 | 2026-W44 | Kitchen | Refind, Kaju and Magaj | Jatin | 3230.0 |
| HIST-EXP-20261030-240 | 1793341800000 | 2026-10-30 | 2026 | 2026-10 | Wk 5 | 2026-W44 | Kitchen | Paneer | Jatin | 272.0 |
| HIST-EXP-20261030-241 | 1793341800000 | 2026-10-30 | 2026 | 2026-10 | Wk 5 | 2026-W44 | Kitchen | Zepto | Aakash | 952.0 |
| HIST-EXP-20261031-242 | 1793428200000 | 2026-10-31 | 2026 | 2026-10 | Wk 5 | 2026-W44 | Chef | Vijay Salary | Aakash | 22875.0 |
| HIST-EXP-20261031-243 | 1793428200000 | 2026-10-31 | 2026 | 2026-10 | Wk 5 | 2026-W44 | Kitchen | Welder, Lighter and Patties | Jatin | 1600.0 |
| HIST-EXP-20261031-244 | 1793428200000 | 2026-10-31 | 2026 | 2026-10 | Wk 5 | 2026-W44 | Kitchen | paneer, paint, tava cleaning liquid and screws | Jatin | 500.0 |
| HIST-EXP-20261101-245 | 1793514600000 | 2026-11-01 | 2026 | 2026-11 | Wk 1 | 2026-W44 | Kitchen | Bun and Veggies | Jatin | 1364.0 |
| HIST-EXP-20261101-246 | 1793514600000 | 2026-11-01 | 2026 | 2026-11 | Wk 1 | 2026-W44 | Kitchen | Miscellaneous | Aakash | 1727.0 |
| HIST-EXP-20261103-247 | 1793687400000 | 2026-11-03 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | Paneer and Dhoti | Jatin | 410.0 |
| HIST-EXP-20261103-248 | 1793687400000 | 2026-11-03 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | Zepto and Miscellaneous | Aakash | 3906.0 |
| HIST-EXP-20261105-249 | 1793860200000 | 2026-11-05 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | Metro Mall | Aakash | 6041.0 |
| HIST-EXP-20261105-250 | 1793860200000 | 2026-11-05 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | Miscellaneous | Aakash | 450.0 |
| HIST-EXP-20261105-251 | 1793860200000 | 2026-11-05 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | Paneer, Butter, fifo Bottles and Veggies | Jatin | 3765.0 |
| HIST-EXP-20261106-252 | 1793946600000 | 2026-11-06 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | BlinkIT and Zepto, old order Cash Payment | Aakash | 3824.0 |
| HIST-EXP-20261106-253 | 1793946600000 | 2026-11-06 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Business | Car Service | Aakash | 8000.0 |
| HIST-EXP-20261106-254 | 1793946600000 | 2026-11-06 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | Paneer | Jatin | 205.0 |
| HIST-EXP-20261106-255 | 1793946600000 | 2026-11-06 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Business | Tyre puncture, Google Review and Maid salary | Aakash | 3700.0 |
| HIST-EXP-20261107-256 | 1794033000000 | 2026-11-07 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Kitchen | BlinkIT | Aakash | 1800.0 |
| HIST-EXP-20261107-257 | 1794033000000 | 2026-11-07 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Business | Menu Prints and Pickles | Jatin | 1500.0 |
| HIST-EXP-20261107-258 | 1794033000000 | 2026-11-07 | 2026 | 2026-11 | Wk 1 | 2026-W45 | Business | Petrol | Aakash | 4800.0 |
| HIST-EXP-20261108-259 | 1794119400000 | 2026-11-08 | 2026 | 2026-11 | Wk 2 | 2026-W45 | Kitchen | BlinkIT and Miscellaneous | Aakash | 1776.0 |
| HIST-EXP-20261108-260 | 1794119400000 | 2026-11-08 | 2026 | 2026-11 | Wk 2 | 2026-W45 | Kitchen | Burger and Petrol | Jatin | 2140.0 |
| HIST-EXP-20261108-261 | 1794119400000 | 2026-11-08 | 2026 | 2026-11 | Wk 2 | 2026-W45 | Business | Diwali Bonus | Aakash | 2100.0 |
| HIST-EXP-20261110-262 | 1794292200000 | 2026-11-10 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Kitchen | Banta, Burger Bun, Keema and Paneer | Jatin | 1828.0 |
| HIST-EXP-20261110-263 | 1794292200000 | 2026-11-10 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Kitchen | BlinkIT and Miscellaneous | Aakash | 2951.0 |
| HIST-EXP-20261111-264 | 1794378600000 | 2026-11-11 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Kitchen | BlinkIT, Paper roll, Cylinder and Zepto | Aakash | 4626.0 |
| HIST-EXP-20261111-265 | 1794378600000 | 2026-11-11 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Chef | Pay to Vijay Advance | Aakash | 1000.0 |
| HIST-EXP-20261112-266 | 1794465000000 | 2026-11-12 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Kitchen | Gease remover, Lucky Marketing and Metro Mall | Aakash | 16375.0 |
| HIST-EXP-20261112-267 | 1794465000000 | 2026-11-12 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Kitchen | Paneer, Burner and Zepto | Jatin | 2082.0 |
| HIST-EXP-20261113-268 | 1794551400000 | 2026-11-13 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Business | Advance for New shop | Aakash | 30000.0 |
| HIST-EXP-20261113-269 | 1794551400000 | 2026-11-13 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Kitchen | Items for Kitchen and Petrol | Jatin | 1500.0 |
| HIST-EXP-20261113-270 | 1794551400000 | 2026-11-13 | 2026 | 2026-11 | Wk 2 | 2026-W46 | Business | Nera Global - Disposable and Porter | Aakash | 19874.0 |
| HIST-EXP-20261115-271 | 1794724200000 | 2026-11-15 | 2026 | 2026-11 | Wk 3 | 2026-W46 | Kitchen | BlinkIT | Aakash | 632.0 |
| HIST-EXP-20261115-272 | 1794724200000 | 2026-11-15 | 2026 | 2026-11 | Wk 3 | 2026-W46 | Kitchen | Burger | Jatin | 1600.0 |
| HIST-EXP-20261116-273 | 1794810600000 | 2026-11-16 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | Water and Paneer | Jatin | 510.0 |
| HIST-EXP-20261117-274 | 1794897000000 | 2026-11-17 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | Zepto, Butter and Challan | Aakash | 3663.0 |
| HIST-EXP-20261118-275 | 1794983400000 | 2026-11-18 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | Kitchen and Ice | Jatin | 300.0 |
| HIST-EXP-20261119-276 | 1795069800000 | 2026-11-19 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | Paneer | Jatin | 272.0 |
| HIST-EXP-20261119-277 | 1795069800000 | 2026-11-19 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Business | Police Monthly, BlinkIT, Zepto and Water | Aakash | 4208.0 |
| HIST-EXP-20261119-278 | 1795069800000 | 2026-11-19 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Business | Shop Electricity Bill | Jatin | 1800.0 |
| HIST-EXP-20261120-279 | 1795156200000 | 2026-11-20 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | Metro Mall, Zepto | Aakash | 8805.0 |
| HIST-EXP-20261120-280 | 1795156200000 | 2026-11-20 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | Paneer, Chilli, Burger, Rent and maintainance | Jatin | 6492.0 |
| HIST-EXP-20261120-281 | 1795156200000 | 2026-11-20 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Business | Petrol | Aakash | 4550.0 |
| HIST-EXP-20261121-282 | 1795242600000 | 2026-11-21 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | BlitnkIT | Aakash | 565.0 |
| HIST-EXP-20261121-283 | 1795242600000 | 2026-11-21 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Business | Grass Mat and Miscellaneous | Aakash | 8700.0 |
| HIST-EXP-20261121-284 | 1795242600000 | 2026-11-21 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Kitchen | Kitchen and Paneer | Jatin | 490.0 |
| HIST-EXP-20261121-285 | 1795242600000 | 2026-11-21 | 2026 | 2026-11 | Wk 3 | 2026-W47 | Chef | Pay to Vijay Advance | Aakash | 2500.0 |
| HIST-EXP-20261122-286 | 1795329000000 | 2026-11-22 | 2026 | 2026-11 | Wk 4 | 2026-W47 | Kitchen | Paneer | Jatin | 272.0 |
| HIST-EXP-20261122-287 | 1795329000000 | 2026-11-22 | 2026 | 2026-11 | Wk 4 | 2026-W47 | Kitchen | Zepto | Aakash | 223.0 |
| HIST-EXP-20261123-288 | 1795415400000 | 2026-11-23 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Paneer and Veggies and Miscellaneous | Jatin | 2942.0 |
| HIST-EXP-20261123-289 | 1795415400000 | 2026-11-23 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Chef | Pay to Manoj Advance | Aakash | 2000.0 |
| HIST-EXP-20261124-290 | 1795501800000 | 2026-11-24 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Kitchen Material | Jatin | 1600.0 |
| HIST-EXP-20261125-291 | 1795588200000 | 2026-11-25 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Chaap, Paneer, Cleaner, Pani, Rent, Burger | Jatin | 7232.0 |
| HIST-EXP-20261125-292 | 1795588200000 | 2026-11-25 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Cylinder | Aakash | 3000.0 |
| HIST-EXP-20261126-293 | 1795674600000 | 2026-11-26 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Bartan, Cylinder and Rickshaw | Aakash | 7870.0 |
| HIST-EXP-20261126-294 | 1795674600000 | 2026-11-26 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Butter, Chaap, Lettuce and Miscellaneous | Jatin | 1650.0 |
| HIST-EXP-20261127-295 | 1795761000000 | 2026-11-27 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Chef | Pay to Vijay Advance | Aakash | 500.0 |
| HIST-EXP-20261127-296 | 1795761000000 | 2026-11-27 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Zepto and Miscellaneous | Aakash | 2169.0 |
| HIST-EXP-20261128-297 | 1795847400000 | 2026-11-28 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Miscellaneous | Aakash | 3060.0 |
| HIST-EXP-20261128-298 | 1795847400000 | 2026-11-28 | 2026 | 2026-11 | Wk 4 | 2026-W48 | Kitchen | Paneer, Chaap, Origano, Miscellaneous, Lock, BlinkIT | Jatin | 2142.0 |
| HIST-EXP-20261129-299 | 1795933800000 | 2026-11-29 | 2026 | 2026-11 | Wk 5 | 2026-W48 | Business | Lucky Marketing and Zepto | Aakash | 3369.0 |
| HIST-EXP-20261129-300 | 1795933800000 | 2026-11-29 | 2026 | 2026-11 | Wk 5 | 2026-W48 | Kitchen | Paneer, Dahi, Chaap, Pani, Baraf, Rickshaw, Miscellaneous | Jatin | 1347.0 |
| HIST-EXP-20261129-301 | 1795933800000 | 2026-11-29 | 2026 | 2026-11 | Wk 5 | 2026-W48 | Chef | Pay to Manoj Advance | Jatin | 500.0 |
| HIST-EXP-20261129-302 | 1795933800000 | 2026-11-29 | 2026 | 2026-11 | Wk 5 | 2026-W48 | Business | Racks | Aakash | 4200.0 |
| HIST-EXP-20261130-303 | 1796020200000 | 2026-11-30 | 2026 | 2026-11 | Wk 5 | 2026-W49 | Business | Electricity | Jatin | 6840.0 |
| HIST-EXP-20261130-304 | 1796020200000 | 2026-11-30 | 2026 | 2026-11 | Wk 5 | 2026-W49 | Kitchen | Liquid and Miscellaneous | Jatin | 2960.0 |
| HIST-EXP-20261130-305 | 1796020200000 | 2026-11-30 | 2026 | 2026-11 | Wk 5 | 2026-W49 | Chef | Manoj Salary | Aakash | 5850.0 |
| HIST-EXP-20261130-306 | 1796020200000 | 2026-11-30 | 2026 | 2026-11 | Wk 5 | 2026-W49 | Business | Pani and Rickshaw | Aakash | 370.0 |
| HIST-EXP-20261130-307 | 1796020200000 | 2026-11-30 | 2026 | 2026-11 | Wk 5 | 2026-W49 | Chef | Vijay Salary | Aakash | 27500.0 |
| HIST-EXP-20261201-308 | 1796106600000 | 2026-12-01 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Miscellaneous | Aakash | 624.0 |
| HIST-EXP-20261201-309 | 1796106600000 | 2026-12-01 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Shisha, Meetha, Khana, Burger, Pani and Miscellaneous | Jatin | 7300.0 |
| HIST-EXP-20261202-310 | 1796193000000 | 2026-12-02 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Business | Naresha and Welding, Electrical work and Porter | Jatin | 5600.0 |
| HIST-EXP-20261203-311 | 1796279400000 | 2026-12-03 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Keema and Paneer | Jatin | 922.0 |
| HIST-EXP-20261203-312 | 1796279400000 | 2026-12-03 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Zepto, BlinkIT and Miscellaneous | Aakash | 2771.0 |
| HIST-EXP-20261204-313 | 1796365800000 | 2026-12-04 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Gas Nozzle, Cold Drink, Maid salary, Magaj, Kaju, Miscellaneous | Jatin | 5370.0 |
| HIST-EXP-20261204-314 | 1796365800000 | 2026-12-04 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Business | Tyre Change | Jatin | 5000.0 |
| HIST-EXP-20261205-315 | 1796452200000 | 2026-12-05 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Burger | Jatin | 2080.0 |
| HIST-EXP-20261205-316 | 1796452200000 | 2026-12-05 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Paneer, Chaap, Rickshaw, Petrol | Jatin | 900.0 |
| HIST-EXP-20261205-317 | 1796452200000 | 2026-12-05 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Kitchen | Zepto, Miscellaneous | Aakash | 3837.0 |
| HIST-EXP-20261206-318 | 1796538600000 | 2026-12-06 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Business | Napkin, Pani, Rickshaw | Aakash | 510.0 |
| HIST-EXP-20261206-319 | 1796538600000 | 2026-12-06 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Business | Welding | Jatin | 2400.0 |
| HIST-EXP-20261206-320 | 1796538600000 | 2026-12-06 | 2026 | 2026-12 | Wk 1 | 2026-W49 | Business | Zepto, Scooty Service, Rent Stair, Tyre | Jatin | 5135.0 |
| HIST-EXP-20261207-321 | 1796625000000 | 2026-12-07 | 2026 | 2026-12 | Wk 1 | 2026-W50 | Business | Petrol, Lucky Marketing, Metro Mall, Rickshaw | Aakash | 7049.0 |
| HIST-EXP-20261208-322 | 1796711400000 | 2026-12-08 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Chef | Advance to Manoj and Vijay | Aakash | 2000.0 |
| HIST-EXP-20261208-323 | 1796711400000 | 2026-12-08 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Kitchen Item | Jatin | 605.0 |
| HIST-EXP-20261208-324 | 1796711400000 | 2026-12-08 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Lucky Marketing | Aakash | 3630.0 |
| HIST-EXP-20261208-325 | 1796711400000 | 2026-12-08 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Business | Zepto, Mobile Phone and Printout | Jatin | 3080.0 |
| HIST-EXP-20261209-326 | 1796797800000 | 2026-12-09 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Miscellaneous | Aakash | 1693.0 |
| HIST-EXP-20261209-327 | 1796797800000 | 2026-12-09 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Business | Print, Welding, Doll, Electricity | Jatin | 3650.0 |
| HIST-EXP-20261210-328 | 1796884200000 | 2026-12-10 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Chef | Advance to Manoj | Aakash | 120.0 |
| HIST-EXP-20261210-329 | 1796884200000 | 2026-12-10 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Kitchen Item, Dhoti, Ice, Plastic Box | Jatin | 1635.0 |
| HIST-EXP-20261211-330 | 1796970600000 | 2026-12-11 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Miscellaneous, Furniture | Aakash | 11636.0 |
| HIST-EXP-20261211-331 | 1796970600000 | 2026-12-11 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Paneer and Chaap | Jatin | 220.0 |
| HIST-EXP-20261212-332 | 1797057000000 | 2026-12-12 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Zepto, Burger, Paneer, Food, Soda | Jatin | 3151.0 |
| HIST-EXP-20261213-333 | 1797143400000 | 2026-12-13 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Chef | Advance to Manoj and Vijay | Aakash | 8500.0 |
| HIST-EXP-20261213-334 | 1797143400000 | 2026-12-13 | 2026 | 2026-12 | Wk 2 | 2026-W50 | Kitchen | Zepto, Plumber | Aakash | 3527.0 |
| HIST-EXP-20261214-335 | 1797229800000 | 2026-12-14 | 2026 | 2026-12 | Wk 2 | 2026-W51 | Kitchen | Lucky Marketing, Metro Mall, BlinkIT | Aakash | 20353.0 |
| HIST-EXP-20261214-336 | 1797229800000 | 2026-12-14 | 2026 | 2026-12 | Wk 2 | 2026-W51 | Kitchen | Petrol, Plumber, Paneer, Chaap, Kitchen, Rickshaw, Decloger | Jatin | 2250.0 |
| HIST-EXP-20261215-337 | 1797316200000 | 2026-12-15 | 2026 | 2026-12 | Wk 3 | 2026-W51 | Kitchen | Kitchen Item, Rickshaw, Porter, Zepto | Jatin | 2710.0 |
| HIST-EXP-20261215-338 | 1797316200000 | 2026-12-15 | 2026 | 2026-12 | Wk 3 | 2026-W51 | Business | Police | Aakash | 2500.0 |
| HIST-EXP-20261216-339 | 1797402600000 | 2026-12-16 | 2026 | 2026-12 | Wk 3 | 2026-W51 | Kitchen | Paneer | Jatin | 186.0 |
| HIST-EXP-20261216-340 | 1797402600000 | 2026-12-16 | 2026 | 2026-12 | Wk 3 | 2026-W51 | Kitchen | Plenum Printout new, Miscellaneous | Aakash | 3746.0 |
| HIST-EXP-20261217-341 | 1797489000000 | 2026-12-17 | 2026 | 2026-12 | Wk 3 | 2026-W51 | Chef | Advance to Vijay and Manoj | Aakash | 3000.0 |
