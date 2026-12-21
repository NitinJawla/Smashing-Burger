/**
 * ============================================================================
 *  SMASHING BURGER — SINGLE-SHEET DECADE-READY BACKEND (v5.0)
 *  Vivek Vihar, Delhi | 100% Pure Vegetarian
 * ----------------------------------------------------------------------------
 *  CLEAN FIXED-TAB ARCHITECTURE (ONLY 7 PERMANENT TABS FOREVER!):
 *    1. Dashboard     — Live Year / Month / Week dropdowns + 5 stacked charts
 *    2. Sales         — ALL orders for ALL years in ONE sheet
 *    3. Expenses      — ALL expenses for ALL years in ONE sheet
 *    4. Summary       — ALL Daily / Weekly / Monthly / Yearly rollups in ONE
 *                       sheet (filter by PeriodType, Year, Month, Week!)
 *    5. Item_Stats    — Best sellers across all years (Year column)
 *    6. Menu_Catalog  — 33 pure-veg menu items (fresh seed)
 *    7. Employees     — 5 staff members (fresh seed)
 *
 *  • NO Inventory / Stock tracking (removed completely)
 *  • NO per-year tabs (never creates Sales_2026, Sales_2027, Expenses_2026...)
 *  • NO separate Daily / Weekly / Monthly / Yearly summary tabs
 *  • Starts completely FRESH with Menu (33) & Employees (5) ONLY
 *  • Built to run smoothly for 10+ years with zero data overlap
 *
 *  FIRST-TIME SETUP:
 *   1. Create a brand-new blank Google Sheet.
 *   2. Extensions → Apps Script → replace ALL code with this file → Save.
 *   3. Select `setupSmashingBurgersSheet` → click Run (authorize once).
 *   4. Deploy → New deployment → Web app:
 *        - Execute as: Me
 *        - Who has access: Anyone
 *   5. Open `<YOUR_URL>?action=ping` in Incognito → verify {"ok":true,...}
 *   6. Share that `/exec` URL to connect the Android app.
 * ============================================================================
 */

var SCRIPT_VERSION = "5.1";
var GST_RATE_DEFAULT = 0.05;

var SHEETS = {
  DASHBOARD: "Dashboard",
  SALES: "Sales",
  EXPENSES: "Expenses",
  SUMMARY: "Summary",
  ITEM_STATS: "Item_Stats",
  MENU: "Menu_Catalog",
  EMPLOYEES: "Employees"
};

var COLORS = {
  CHARCOAL: "#171614",
  AMBER: "#F5B700",
  AMBER_SOFT: "#FFF4CC",
  GREEN: "#137333",
  GREEN_SOFT: "#E6F4EA",
  RED: "#C5221F",
  RED_SOFT: "#FCE8E6",
  BLUE: "#1967D2",
  BLUE_SOFT: "#E8F0FE",
  SLATE: "#F8F7F4",
  BORDER: "#DCD9D0",
  MUTED: "#5F5B53",
  TOTAL_BG: "#EFECE4"
};

var MONTH_OPTIONS = [
  "All Year",
  "01 - Jan", "02 - Feb", "03 - Mar", "04 - Apr",
  "05 - May", "06 - Jun", "07 - Jul", "08 - Aug",
  "09 - Sep", "10 - Oct", "11 - Nov", "12 - Dec"
];

var WEEK_OPTIONS = [
  "All Weeks",
  "Wk 1 (1-7)",
  "Wk 2 (8-14)",
  "Wk 3 (15-21)",
  "Wk 4 (22-28)",
  "Wk 5 (29-31)"
];

var MONTHS_SHORT = ["Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"];
var DAYS_SHORT = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];
var DAYS_ORDER = ["Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"];

// ---------------- INITIAL MASTER DATA (MENU + EMPLOYEES ONLY) ----------------

var SEED_MENU = [
  // Burgers
  ["BRG_ALOO", "Mr. Aloo Smash", "Burgers", "Chatpata bhaji-style masala aloo with veggies & sauces in a soft bun.", 110, 47.00, "Provisional", false, false, "Common ₹26.88 + Filling ~₹20.12 (range ₹45-49). 6×90g/batch.", true],
  ["BRG_PANEER", "Mr. Paneer Makhani", "Burgers", "Soft paneer chunks & veggies in sweet-spicy makhani sauce.", 140, 54.56, "Provisional", false, false, "Printed menu ₹140. Common ₹26.88 + Filling ~₹27.68.", true],
  ["BRG_VEGGIE", "Mr. Veggie Smash", "Burgers", "Paneer and veggies tossed in pizza sauce in a soft bun.", 140, 53.48, "Provisional", false, false, "Common ₹26.88 + Pizza Punch filling ~₹26.60 (range ₹50.50-57.50).", true],
  ["BRG_KEEMA", "Mr. Keema Smash", "Burgers", "Juicy & spicy nutri keema with veggies and sauces in a soft bun.", 160, 37.02, "Confirmed", true, false, "Confirmed 1.6kg batch, 90g portion. Printed menu ₹160.", true],
  ["BRG_CHAAP", "Mr. Chaap Smash", "Burgers", "Juicy tandoori chaap chunks with sauces in a soft bun.", 160, 43.24, "Provisional", false, false, "Common ₹26.88 + Chaap filling ~₹16.36 (range ₹40-47).", true],
  ["BRG_MUSH", "Chilli Cheese Mushroom", "Burgers", "Chilli cheese mushroom filling served in a soft toasted bun.", 170, 53.00, "Provisional", false, false, "Printed menu ₹170. Common ₹26.88 + Mushroom filling ~₹26.12.", true],
  // Frankies
  ["FRK_ALOO", "Aloo Frankie", "Frankies", "Chatpata bhaji-style masala aloo with sauces in a toasted tortilla.", 120, 43.50, "Estimated", false, false, "Est. wrap base + Aloo filling (~₹20.12).", true],
  ["FRK_PANEER", "Paneer Makhani Frankie", "Frankies", "Soft paneer chunks & veggies in makhani sauce wrapped in tortilla.", 150, 51.00, "Estimated", false, false, "Est. wrap base + Paneer Makhani filling (~₹27.68).", true],
  ["FRK_PIZZA", "Pizza Punch Frankie", "Frankies", "Paneer and veggies tossed in pizza sauce in a toasted tortilla.", 160, 50.00, "Estimated", false, false, "Est. wrap base + Pizza Punch filling (~₹26.60).", true],
  ["FRK_KEEMA", "Keema Frankie", "Frankies", "Juicy & spicy nutri keema with veggies wrapped in a tortilla.", 170, 35.00, "Estimated", false, false, "Est. wrap base + confirmed Keema filling (~₹10.14).", true],
  ["FRK_CHAAP", "Chaap Frankie", "Frankies", "Juicy tandoori chaap chunks with veggies & sauces in a tortilla.", 170, 40.50, "Estimated", true, false, "Menu Best Seller! Est. wrap base + Chaap filling (~₹16.36).", true],
  ["FRK_MUSH", "Chilli Cheese Mush Frankie", "Frankies", "Chilli cheese mushroom filling wrapped in a toasted tortilla.", 180, 49.50, "Estimated", false, false, "Est. wrap base + Mushroom filling (~₹26.12).", true],
  // Sandwiches
  ["SND_PIZZA", "Pizza Punch Sandwich", "Sandwiches", "Grilled sandwich loaded with paneer, veggies & pizza sauce.", 180, 62.00, "Estimated", false, false, "", true],
  ["SND_CHEESE", "Grilled Cheese Sandwich", "Sandwiches", "Rich melted cheese blend grilled golden in butter.", 180, 56.00, "Estimated", false, false, "", true],
  ["SND_PANEER", "Makhani Paneer Sandwich", "Sandwiches", "Toasted sandwich filled with makhani paneer and veggies.", 200, 66.00, "Estimated", false, false, "", true],
  ["SND_MUSH", "Chilli Cheese Mush Sandwich", "Sandwiches", "Grilled jumbo sandwich with chilli cheese mushroom filling.", 210, 68.00, "Estimated", false, false, "", true],
  // Fries
  ["FRS_SALT", "Salted Fries", "Fries", "Crispy golden fries dusted with sea salt.", 110, 32.00, "Estimated", false, false, "", true],
  ["FRS_PERI", "Peri Peri Fries", "Fries", "Golden fries tossed in house wholesale peri peri masala.", 120, 36.00, "Estimated", false, false, "", true],
  ["FRS_CHEESE", "Cheesy Overloaded Fries", "Fries", "Crisp fries drowned in liquid cheese & masala herbs.", 150, 49.00, "Estimated", false, false, "", true],
  // Sides
  ["SDS_BITES", "Cheesy Potato Bites (12 pcs)", "Sides", "Twelve bite-sized crispy cheesy potato poppers.", 120, 42.00, "Estimated", false, false, "", true],
  ["SDS_NACHOS", "Cheese Loaded Nachos", "Sides", "Crisp nachos topped with liquid cheese & spicy salsa.", 130, 44.00, "Estimated", false, true, "", true],
  ["SDS_CORN", "Cheese Corn Balls (6 pcs)", "Sides", "Six golden-fried cheese & sweet corn spheres.", 140, 48.00, "Estimated", false, true, "", true],
  ["SDS_SOYA", "Soya Popcorn", "Sides", "Crunchy masala-coated soya chunks.", 150, 40.00, "Estimated", false, true, "", true],
  // Drinks
  ["DRK_BANTA", "Nimbu Masala Banta", "Drinks", "Classic Delhi street-style fizzy masala lemon soda.", 70, 18.00, "Estimated", false, false, "", true],
  ["DRK_VIRGIN", "Virgin Mojito", "Drinks", "Chilled mint, fresh lime & sparkling soda refresher.", 100, 22.00, "Estimated", false, false, "", true],
  ["DRK_GUAVA", "Red Chilli Guava Mojito", "Drinks", "Tangy pink guava fizz with a mild chilli-salt rim.", 100, 25.00, "Estimated", false, false, "", true],
  ["DRK_MELON", "Watermelon Mojito", "Drinks", "Refreshing watermelon cooler with mint & lime.", 100, 24.00, "Estimated", false, false, "", true],
  // Meals
  ["MEL_ALOO_B", "Aloo Smash Burger Meal", "Meals", "Mr. Aloo Smash + Salted Fries + Any Mojito.", 300, 103.00, "Estimated", false, false, "", true],
  ["MEL_ALOO_F", "Aloo Frankie Meal", "Meals", "Aloo Frankie + Salted Fries + Any Mojito.", 310, 99.50, "Estimated", false, false, "", true],
  ["MEL_PANEER_B", "Paneer Makhani Burger Meal", "Meals", "Mr. Paneer Makhani + Salted Fries + Any Mojito.", 330, 110.56, "Estimated", false, false, "", true],
  ["MEL_PANEER_F", "Paneer Makhani Frankie Meal", "Meals", "Paneer Makhani Frankie + Salted Fries + Any Mojito.", 340, 107.00, "Estimated", false, false, "", true],
  ["MEL_KEEMA_B", "Keema Smash Burger Meal", "Meals", "Mr. Keema Smash + Salted Fries + Any Mojito.", 350, 93.02, "Estimated", true, false, "", true],
  ["MEL_KEEMA_F", "Keema Frankie Meal", "Meals", "Keema Frankie + Salted Fries + Any Mojito.", 360, 91.00, "Estimated", false, false, "", true]
];

var SEED_EMPLOYEES = [
  ["EMP_VIJAY", "Vijay", "Chef", "", 27500, "2026-09-15", "Active", "Head smash chef"],
  ["EMP_MANOJ", "Manoj", "Chef", "", 12500, "2026-10-01", "Active", "Prep & line chef"],
  ["EMP_ROHIT", "Rohit", "Helper", "", 9000, "2026-11-01", "Active", "Kitchen support & packing"],
  ["EMP_AAKASH", "Aakash", "Partner", "", 0, "2026-09-01", "Active", "Co-owner • Procurement & operations"],
  ["EMP_JATIN", "Jatin", "Partner", "", 0, "2026-09-01", "Active", "Co-owner • Finance & expansion"]
];

// ---------------- CUSTOM MENU ----------------

function onOpen() {
  SpreadsheetApp.getUi()
    .createMenu("Smashing Burger")
    .addItem("Run First-Time Setup", "setupSmashingBurgersSheet")
    .addItem("Rebuild Summary & Dashboard", "rebuildAllSummariesAndDashboard")
    .addToUi();
}

// ---------------- FIRST-TIME SETUP ----------------

function setupSmashingBurgersSheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();

  // 1. Dashboard tab first
  getOrCreateSheet_(ss, SHEETS.DASHBOARD, 0);

  // 2. Single Sales ledger (all years in one sheet)
  ensureSalesSheet_(ss);

  // 3. Single Expenses ledger (all years in one sheet)
  ensureExpensesSheet_(ss);

  // 4. Single Summary sheet (DAILY, WEEKLY, MONTHLY, YEARLY in one sheet)
  getOrCreateSheet_(ss, SHEETS.SUMMARY);

  // 5. Item_Stats sheet (all years with Year column)
  getOrCreateSheet_(ss, SHEETS.ITEM_STATS);

  // 6. Master Menu Catalog (fresh seed only if empty)
  var menuSheet = getOrCreateSheet_(ss, SHEETS.MENU);
  if (menuSheet.getLastRow() <= 1) {
    menuSheet.clear();
    var menuHeader = [
      "ID", "Name", "Category", "Description", "SellingPrice", "COGS",
      "CostStatus", "IsBestSeller", "IsNew", "Note", "Active",
      "NetExGST", "Contribution", "FoodCostPct"
    ];
    menuSheet.getRange(1, 1, 1, menuHeader.length).setValues([menuHeader]);
    styleHeader_(menuSheet, 1, menuHeader.length);
    var rows = SEED_MENU.map(function (r, idx) {
      var rowNum = idx + 2;
      return r.concat([
        "=E" + rowNum + "/(1+" + GST_RATE_DEFAULT + ")",
        "=L" + rowNum + "-F" + rowNum,
        "=IF(L" + rowNum + ">0,F" + rowNum + "/L" + rowNum + ",0)"
      ]);
    });
    menuSheet.getRange(2, 1, rows.length, menuHeader.length).setValues(rows);
    menuSheet.getRange(2, 5, rows.length, 2).setNumberFormat("₹#,##0.00");
    menuSheet.getRange(2, 12, rows.length, 2).setNumberFormat("₹#,##0.00");
    menuSheet.getRange(2, 14, rows.length, 1).setNumberFormat("0.0%");
    menuSheet.setFrozenRows(1);
    menuSheet.autoResizeColumns(1, menuHeader.length);
  }

  // 7. Employees directory (fresh seed only if empty)
  var empSheet = getOrCreateSheet_(ss, SHEETS.EMPLOYEES);
  if (empSheet.getLastRow() <= 1) {
    empSheet.clear();
    var empHeader = ["ID", "Name", "Role", "Phone", "MonthlySalary", "JoiningDate", "Status", "Notes"];
    empSheet.getRange(1, 1, 1, empHeader.length).setValues([empHeader]);
    styleHeader_(empSheet, 1, empHeader.length);
    empSheet.getRange(2, 1, SEED_EMPLOYEES.length, empHeader.length).setValues(SEED_EMPLOYEES);
    empSheet.getRange(2, 5, SEED_EMPLOYEES.length, 1).setNumberFormat("₹#,##0");
    empSheet.getRange(2, 6, SEED_EMPLOYEES.length, 1).setNumberFormat("@");
    empSheet.setFrozenRows(1);
    empSheet.autoResizeColumns(1, empHeader.length);
  }

  // 8. Remove unused blank default Sheet1
  var sheet1 = ss.getSheetByName("Sheet1");
  if (sheet1 && ss.getSheets().length > 1 && sheet1.getLastRow() === 0) {
    ss.deleteSheet(sheet1);
  }

  // 9. Build Summary & Executive Dashboard
  rebuildAllSummariesAndDashboard();

  try {
    ss.setActiveSheet(ss.getSheetByName(SHEETS.DASHBOARD));
    ss.toast(
      "v" + SCRIPT_VERSION + " ready! 7 fixed sheets total — Sales, Expenses & Summary unified.",
      "Smashing Burger",
      8
    );
  } catch (_) {}
  Logger.log("Setup complete! Single-sheet architecture v" + SCRIPT_VERSION + " ready.");
}

// ---------------- DATE & ISO WEEK HELPERS (TIMEZONE-SAFE UTC) ----------------

function normalizeDateIso_(val, fallbackYear) {
  if (Object.prototype.toString.call(val) === "[object Date]" && !isNaN(val.getTime())) {
    var y = val.getFullYear();
    var m = ("0" + (val.getMonth() + 1)).slice(-2);
    var d = ("0" + val.getDate()).slice(-2);
    return y + "-" + m + "-" + d;
  }
  var clean = String(val || "").replace(/^'/, "").trim();
  if (clean) return clean;
  var yr = String(fallbackYear || new Date().getFullYear());
  return yr + "-01-01";
}

function normalizeMonthKey_(val, fallbackYear) {
  if (Object.prototype.toString.call(val) === "[object Date]" && !isNaN(val.getTime())) {
    return val.getFullYear() + "-" + ("0" + (val.getMonth() + 1)).slice(-2);
  }
  return String(val || "").replace(/^'/, "").trim();
}

function parseDateParts_(dateIso, fallbackYear) {
  var raw = normalizeDateIso_(dateIso, fallbackYear);
  var m = raw.match(/^(\d{4})-(\d{2})-(\d{2})/);
  if (m) {
    return {
      y: Number(m[1]),
      m: Number(m[2]),
      d: Number(m[3]),
      iso: m[1] + "-" + m[2] + "-" + m[3],
      monthKey: m[1] + "-" + m[2],
      yearStr: m[1]
    };
  }
  var ym = raw.match(/^(\d{4})-(\d{2})/);
  if (ym) {
    return {
      y: Number(ym[1]),
      m: Number(ym[2]),
      d: 1,
      iso: ym[1] + "-" + ym[2] + "-01",
      monthKey: ym[1] + "-" + ym[2],
      yearStr: ym[1]
    };
  }
  var yr = String(fallbackYear || new Date().getFullYear());
  return { y: Number(yr), m: 1, d: 1, iso: yr + "-01-01", monthKey: yr + "-01", yearStr: yr };
}

function getDateMeta_(dateIso, fallbackYear) {
  var p = parseDateParts_(dateIso, fallbackYear);
  var dt = new Date(Date.UTC(p.y, p.m - 1, p.d));
  var dayName = DAYS_SHORT[dt.getUTCDay()];

  // Week-of-month buckets: Wk 1 (1-7), Wk 2 (8-14), Wk 3 (15-21), Wk 4 (22-28), Wk 5 (29-31)
  var womNum = Math.min(5, Math.floor((p.d - 1) / 7) + 1);
  var weekOfMonth = "Wk " + womNum;

  // ISO-8601 week (Monday start, Sunday end)
  var isoDay = dt.getUTCDay() || 7; // 1=Mon .. 7=Sun
  var thu = new Date(dt.getTime());
  thu.setUTCDate(thu.getUTCDate() + 4 - isoDay);
  var isoYear = thu.getUTCFullYear();
  var yearStart = new Date(Date.UTC(isoYear, 0, 1));
  var isoWeekNum = Math.ceil((((thu - yearStart) / 86400000) + 1) / 7);
  var weekPad = ("0" + isoWeekNum).slice(-2);

  var monday = new Date(dt.getTime());
  monday.setUTCDate(monday.getUTCDate() - (isoDay - 1));
  var sunday = new Date(monday.getTime());
  sunday.setUTCDate(monday.getUTCDate() + 6);
  var dateRange = formatShortUtc_(monday) + "–" + formatShortUtc_(sunday);

  return {
    dateIso: p.iso,
    yearNum: p.y,
    yearStr: p.yearStr,
    monthKey: p.monthKey,
    monthNum: p.m,
    dayOfMonth: p.d,
    dayName: dayName,
    weekOfMonth: weekOfMonth,
    isoYear: isoYear,
    isoWeekLabel: "W" + weekPad,
    weekKey: isoYear + "-W" + weekPad,
    dateRange: dateRange
  };
}

function formatShortUtc_(dt) {
  return dt.getUTCDate() + " " + MONTHS_SHORT[dt.getUTCMonth()];
}

// ---------------- SINGLE UNIFIED LEDGER HELPERS ----------------

function ensureSalesSheet_(ss) {
  var sh = getOrCreateSheet_(ss, SHEETS.SALES);
  if (sh.getLastRow() === 0) {
    var headers = [
      "OrderID", "TimestampMs", "Date", "Year", "Month", "WeekOfMonth", "ISOWeek",
      "OrderStatus", "Customer", "PaymentMode", "TotalQty", "GrossSales", "GST",
      "NetRevenue", "TotalCOGS", "Contribution", "Summary", "ItemsJSON", "Note"
    ];
    sh.getRange(1, 1, 1, headers.length).setValues([headers]);
    styleHeader_(sh, 1, headers.length);
    var safeRows = Math.max(2, sh.getMaxRows());
    sh.getRange(2, 3, safeRows - 1, 1).setNumberFormat("@");
    sh.getRange(2, 4, safeRows - 1, 1).setNumberFormat("0");
    sh.getRange(2, 5, safeRows - 1, 3).setNumberFormat("@");
    sh.getRange(2, 11, safeRows - 1, 1).setNumberFormat("#,##0");
    sh.getRange(2, 12, safeRows - 1, 5).setNumberFormat("₹#,##0.00");
    sh.setFrozenRows(1);
    sh.setColumnWidth(1, 165);
    sh.setColumnWidth(17, 260);
    sh.setColumnWidth(18, 180);
    applyBasicFilter_(sh, 1, headers.length);
  }

  var maxR = Math.max(2, sh.getMaxRows());
  var statusRange = sh.getRange(2, 8, maxR - 1, 1); // Column H = OrderStatus
  var pendingRule = SpreadsheetApp.newConditionalFormatRule()
    .whenTextEqualTo("PENDING")
    .setBackground(COLORS.AMBER_SOFT).setFontColor("#7A4F00").setBold(true)
    .setRanges([statusRange]).build();
  var servedRule = SpreadsheetApp.newConditionalFormatRule()
    .whenTextEqualTo("SERVED")
    .setBackground(COLORS.GREEN_SOFT).setFontColor(COLORS.GREEN).setBold(true)
    .setRanges([statusRange]).build();
  sh.setConditionalFormatRules([pendingRule, servedRule]);
  return sh;
}

function ensureExpensesSheet_(ss) {
  var sh = getOrCreateSheet_(ss, SHEETS.EXPENSES);
  if (sh.getLastRow() === 0) {
    var headers = [
      "ExpenseID", "TimestampMs", "Date", "Year", "Month", "WeekOfMonth", "ISOWeek",
      "Category", "Description", "PaidBy", "Amount"
    ];
    sh.getRange(1, 1, 1, headers.length).setValues([headers]);
    styleHeader_(sh, 1, headers.length);
    var safeRows = Math.max(2, sh.getMaxRows());
    sh.getRange(2, 3, safeRows - 1, 1).setNumberFormat("@");
    sh.getRange(2, 4, safeRows - 1, 1).setNumberFormat("0");
    sh.getRange(2, 5, safeRows - 1, 3).setNumberFormat("@");
    sh.getRange(2, 11, safeRows - 1, 1).setNumberFormat("₹#,##0.00");
    sh.setFrozenRows(1);
    sh.setColumnWidth(1, 165);
    sh.setColumnWidth(9, 280);
    applyBasicFilter_(sh, 1, headers.length);
  }
  return sh;
}

// ---------------- WEB APP GET ----------------

function doGet(e) {
  try {
    var action = (e && e.parameter && e.parameter.action) ? String(e.parameter.action) : "snapshot";
    if (action === "ping") {
      return jsonOut_({
        ok: true,
        version: SCRIPT_VERSION,
        message: "Connected to Smashing Burger Sheet v" + SCRIPT_VERSION + " (Single-Sheet)"
      });
    }

    var ss = SpreadsheetApp.getActiveSpreadsheet();
    var isFastPull = (action === "pull");

    var menu = readObjects_(ss.getSheetByName(SHEETS.MENU), [
      "id", "name", "category", "description", "sellingPrice", "cogs",
      "costStatus", "isBestSeller", "isNew", "note", "active"
    ]).map(function (m) {
      m.id = String(m.id || "").trim();
      m.name = String(m.name || m.id);
      m.category = String(m.category || "Burgers");
      m.description = String(m.description || "");
      m.sellingPrice = Number(m.sellingPrice || 0);
      m.cogs = Number(m.cogs || 0);
      m.costStatus = String(m.costStatus || "Estimated");
      m.isBestSeller = String(m.isBestSeller).toLowerCase() === "true";
      m.isNew = String(m.isNew).toLowerCase() === "true";
      m.note = String(m.note || "");
      m.active = String(m.active).toLowerCase() !== "false";
      return m;
    });

    var employees = readObjects_(ss.getSheetByName(SHEETS.EMPLOYEES), [
      "id", "name", "role", "phone", "monthlySalary", "joiningDate", "status", "notes"
    ]).map(function (emp) {
      emp.id = String(emp.id || "").trim();
      emp.name = String(emp.name || emp.id);
      emp.role = String(emp.role || "Chef");
      emp.phone = String(emp.phone || "");
      emp.monthlySalary = Number(emp.monthlySalary || 0);
      emp.joiningDate = normalizeDateIso_(emp.joiningDate, "");
      emp.status = String(emp.status || "Active");
      emp.notes = String(emp.notes || "");
      return emp;
    });

    // Read full unified Sales ledger (19 columns) for historical + multi-device order sync
    var salesSheet = ss.getSheetByName(SHEETS.SALES);
    var sales = [];
    var salesComplete = false;
    if (salesSheet) {
      salesComplete = true;
      if (salesSheet.getLastRow() > 1) {
        var sRows = salesSheet.getRange(2, 1, salesSheet.getLastRow() - 1, 19).getValues();
        for (var si = 0; si < sRows.length; si++) {
          var sr = sRows[si];
          var orderId = String(sr[0] || "").trim();
          if (!orderId) continue;
          var sDateIso = normalizeDateIso_(sr[2], sr[3]);
          var sMonthKey = normalizeMonthKey_(sr[4], sr[3]) || sDateIso.slice(0, 7);
          var sTs = Number(sr[1]);
          if (!sTs || isNaN(sTs)) {
            sTs = Date.parse(sDateIso + "T12:00:00Z") || 0;
          }
          var sItemsJson = String(sr[17] || "[]").trim();
          if (!sItemsJson) sItemsJson = "[]";
          sales.push({
            orderId: orderId,
            timestampMs: sTs,
            dateIso: sDateIso,
            monthKey: sMonthKey,
            orderStatus: String(sr[7] || "SERVED").trim().toUpperCase(),
            customerName: String(sr[8] || ""),
            paymentMode: String(sr[9] || "UPI"),
            totalQty: Math.round(Number(sr[10] || 0)),
            grossAmount: Number(sr[11] || 0),
            gstAmount: Number(sr[12] || 0),
            netRevenue: Number(sr[13] || 0),
            totalCogs: Number(sr[14] || 0),
            netProfit: Number(sr[15] || 0),
            summaryText: String(sr[16] || ""),
            itemsJson: sItemsJson,
            note: String(sr[18] || "")
          });
        }
      }
    }

    // Read full unified Expenses ledger (11 columns) for historical + multi-device expense sync
    var expSheet = ss.getSheetByName(SHEETS.EXPENSES);
    var expenses = [];
    var expensesComplete = false;
    if (expSheet) {
      expensesComplete = true;
      if (expSheet.getLastRow() > 1) {
        var eRows = expSheet.getRange(2, 1, expSheet.getLastRow() - 1, 11).getValues();
        for (var ei = 0; ei < eRows.length; ei++) {
          var er = eRows[ei];
          var expenseId = String(er[0] || "").trim();
          if (!expenseId) continue;
          var eDateIso = normalizeDateIso_(er[2], er[3]);
          var eMonthKey = normalizeMonthKey_(er[4], er[3]) || eDateIso.slice(0, 7);
          var eTs = Number(er[1]);
          if (!eTs || isNaN(eTs)) {
            eTs = Date.parse(eDateIso + "T12:00:00Z") || 0;
          }
          expenses.push({
            expenseId: expenseId,
            timestampMs: eTs,
            dateIso: eDateIso,
            monthKey: eMonthKey,
            category: String(er[7] || "Kitchen"),
            description: String(er[8] || ""),
            paidBy: String(er[9] || "Aakash"),
            amount: Number(er[10] || 0)
          });
        }
      }
    }

    if (isFastPull) {
      return jsonOut_({
        ok: true,
        version: SCRIPT_VERSION,
        serverTimeMs: Date.now(),
        menu: menu,
        employees: employees,
        sales: sales,
        expenses: expenses,
        salesComplete: salesComplete,
        expensesComplete: expensesComplete
      });
    }

    var allSummaries = readObjects_(ss.getSheetByName(SHEETS.SUMMARY), [
      "periodType", "periodKey", "year", "month", "monthNum", "day",
      "weekOfMonth", "isoWeek", "weekKey", "dateRange", "dayName",
      "orders", "itemsSold", "grossSales", "gst", "netRevenue", "cogs",
      "contribution", "expenses", "operatingProfit", "marginPct",
      "jatinSpend", "aakashSpend", "cartCashSpend", "pendingOrders"
    ]);

    var yearlySummary = allSummaries.filter(function (r) { return r.periodType === "YEARLY"; }).map(function (r) {
      return {
        year: r.year, orders: r.orders, itemsSold: r.itemsSold,
        grossSales: r.grossSales, netRevenue: r.netRevenue, cogs: r.cogs,
        expenses: r.expenses, operatingProfit: r.operatingProfit, marginPct: r.marginPct
      };
    });

    var monthlySummary = allSummaries.filter(function (r) { return r.periodType === "MONTHLY"; }).map(function (r) {
      return {
        month: r.month, year: r.year, orders: r.orders, itemsSold: r.itemsSold,
        grossSales: r.grossSales, gst: r.gst, netRevenue: r.netRevenue, cogs: r.cogs,
        contribution: r.contribution, expenses: r.expenses, operatingProfit: r.operatingProfit,
        jatinSpend: r.jatinSpend, aakashSpend: r.aakashSpend, cartCashSpend: r.cartCashSpend,
        marginPct: r.marginPct, pendingOrders: r.pendingOrders
      };
    });

    var weeklySummary = allSummaries.filter(function (r) { return r.periodType === "WEEKLY"; }).map(function (r) {
      return {
        weekKey: r.weekKey, year: r.year, weekLabel: r.isoWeek, dateRange: r.dateRange,
        orders: r.orders, itemsSold: r.itemsSold, grossSales: r.grossSales, gst: r.gst,
        netRevenue: r.netRevenue, cogs: r.cogs, contribution: r.contribution,
        expenses: r.expenses, operatingProfit: r.operatingProfit, jatinSpend: r.jatinSpend,
        aakashSpend: r.aakashSpend, cartCashSpend: r.cartCashSpend,
        marginPct: r.marginPct, pendingOrders: r.pendingOrders
      };
    });

    return jsonOut_({
      ok: true,
      version: SCRIPT_VERSION,
      serverTimeMs: Date.now(),
      menu: menu,
      employees: employees,
      sales: sales,
      expenses: expenses,
      salesComplete: salesComplete,
      expensesComplete: expensesComplete,
      yearlySummary: yearlySummary,
      monthlySummary: monthlySummary,
      weeklySummary: weeklySummary
    });
  } catch (err) {
    return jsonOut_({ ok: false, error: err.message || String(err) });
  }
}

// ---------------- WEB APP POST ----------------

function doPost(e) {
  var lock = LockService.getScriptLock();
  try {
    lock.waitLock(15000);
    var body = JSON.parse(e.postData.contents || "{}");
    var action = String(body.action || "");
    var ss = SpreadsheetApp.getActiveSpreadsheet();

    switch (action) {
      case "record_sale":
      case "update_order":
        upsertOrder_(ss, body.order);
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action, orderId: body.order.orderId });

      case "update_order_status":
        updateOrderStatus_(ss, body.orderId, body.orderStatus);
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action, orderId: body.orderId, orderStatus: body.orderStatus });

      case "delete_order":
        deleteRowById_(ensureSalesSheet_(ss), String(body.orderId || ""));
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action, orderId: body.orderId });

      case "record_expense":
        upsertExpense_(ss, body.expense);
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action, expenseId: body.expense.expenseId });

      case "delete_expense":
        deleteRowById_(ensureExpensesSheet_(ss), String(body.expenseId || ""));
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action, expenseId: body.expenseId });

      case "upsert_menu_item":
        upsertMenuItem_(ss, body.item);
        return jsonOut_({ ok: true, action: action, id: body.item.id });

      case "upsert_employee":
        upsertEmployee_(ss, body.employee);
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action, id: body.employee.id });

      case "delete_employee":
        deleteRowById_(ss.getSheetByName(SHEETS.EMPLOYEES), String(body.id || ""));
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action, id: body.id });

      case "rebuild_dashboard":
        rebuildAllSummariesAndDashboard();
        return jsonOut_({ ok: true, action: action });

      default:
        return jsonOut_({ ok: false, error: "Unknown action: " + action });
    }
  } catch (err) {
    return jsonOut_({ ok: false, error: err.message || String(err) });
  } finally {
    try { lock.releaseLock(); } catch (_) {}
  }
}

// ---------------- CRUD OPERATIONS ----------------

function upsertOrder_(ss, o) {
  if (!o || !o.orderId) throw new Error("Missing orderId");
  var sh = ensureSalesSheet_(ss);
  var rawDate = o.dateIso || (o.monthKey ? String(o.monthKey) + "-01" : "");
  var meta = getDateMeta_(rawDate, new Date().getFullYear());

  var rowVals = [
    String(o.orderId),
    Number(o.timestampMs || Date.now()),
    meta.dateIso,
    meta.yearNum,
    meta.monthKey,
    meta.weekOfMonth,
    meta.weekKey,
    String(o.orderStatus || "PENDING"),
    String(o.customerName || ""),
    String(o.paymentMode || "UPI"),
    Number(o.totalQty || 0),
    Number(o.grossAmount || 0),
    Number(o.gstAmount || 0),
    Number(o.netRevenue || 0),
    Number(o.totalCogs || 0),
    Number(o.netProfit || 0),
    String(o.summaryText || ""),
    String(o.itemsJson || "[]"),
    String(o.note || "")
  ];

  var rowIdx = findRowById_(sh, String(o.orderId));
  var targetRow = rowIdx > 0 ? rowIdx : sh.getLastRow() + 1;
  sh.getRange(targetRow, 3, 1, 1).setNumberFormat("@");
  sh.getRange(targetRow, 4, 1, 1).setNumberFormat("0");
  sh.getRange(targetRow, 5, 1, 3).setNumberFormat("@");
  sh.getRange(targetRow, 1, 1, rowVals.length).setValues([rowVals]);
  sh.getRange(targetRow, 11, 1, 1).setNumberFormat("#,##0");
  sh.getRange(targetRow, 12, 1, 5).setNumberFormat("₹#,##0.00");
}

function updateOrderStatus_(ss, orderId, status) {
  var id = String(orderId || "");
  if (!id) return;
  var sh = ensureSalesSheet_(ss);
  var r = findRowById_(sh, id);
  if (r > 0) sh.getRange(r, 8).setValue(String(status || "SERVED")); // Col H = OrderStatus
}

function upsertExpense_(ss, exp) {
  if (!exp || !exp.expenseId) throw new Error("Missing expenseId");
  var sh = ensureExpensesSheet_(ss);
  var rawDate = exp.dateIso || (exp.monthKey ? String(exp.monthKey) + "-01" : "");
  var meta = getDateMeta_(rawDate, new Date().getFullYear());

  var rowVals = [
    String(exp.expenseId),
    Number(exp.timestampMs || Date.now()),
    meta.dateIso,
    meta.yearNum,
    meta.monthKey,
    meta.weekOfMonth,
    meta.weekKey,
    String(exp.category || "Kitchen"),
    String(exp.description || ""),
    String(exp.paidBy || "Aakash"),
    Number(exp.amount || 0)
  ];

  var rowIdx = findRowById_(sh, String(exp.expenseId));
  var targetRow = rowIdx > 0 ? rowIdx : sh.getLastRow() + 1;
  sh.getRange(targetRow, 3, 1, 1).setNumberFormat("@");
  sh.getRange(targetRow, 4, 1, 1).setNumberFormat("0");
  sh.getRange(targetRow, 5, 1, 3).setNumberFormat("@");
  sh.getRange(targetRow, 1, 1, rowVals.length).setValues([rowVals]);
  sh.getRange(targetRow, 11, 1, 1).setNumberFormat("₹#,##0.00");
}

function upsertMenuItem_(ss, item) {
  if (!item || !item.id) throw new Error("Missing menu item id");
  var sh = getOrCreateSheet_(ss, SHEETS.MENU);
  var rowIdx = findRowById_(sh, String(item.id));
  var targetRow = rowIdx > 0 ? rowIdx : sh.getLastRow() + 1;
  var vals = [
    String(item.id), String(item.name || ""), String(item.category || "Burgers"),
    String(item.description || ""), Number(item.sellingPrice || 0), Number(item.cogs || 0),
    String(item.costStatus || "Estimated"), Boolean(item.isBestSeller), Boolean(item.isNew),
    String(item.note || ""), item.active !== false,
    "=E" + targetRow + "/(1+" + GST_RATE_DEFAULT + ")",
    "=L" + targetRow + "-F" + targetRow,
    "=IF(L" + targetRow + ">0,F" + targetRow + "/L" + targetRow + ",0)"
  ];
  sh.getRange(targetRow, 1, 1, vals.length).setValues([vals]);
  sh.getRange(targetRow, 5, 1, 2).setNumberFormat("₹#,##0.00");
  sh.getRange(targetRow, 12, 1, 2).setNumberFormat("₹#,##0.00");
  sh.getRange(targetRow, 14, 1, 1).setNumberFormat("0.0%");
}

function upsertEmployee_(ss, emp) {
  if (!emp || !emp.id) throw new Error("Missing employee id");
  var sh = getOrCreateSheet_(ss, SHEETS.EMPLOYEES);
  var rowVals = [
    String(emp.id), String(emp.name || ""), String(emp.role || "Chef"),
    String(emp.phone || ""), Number(emp.monthlySalary || 0),
    String(emp.joiningDate || ""), String(emp.status || "Active"), String(emp.notes || "")
  ];
  var rowIdx = findRowById_(sh, String(emp.id));
  var targetRow = rowIdx > 0 ? rowIdx : sh.getLastRow() + 1;
  sh.getRange(targetRow, 6).setNumberFormat("@");
  sh.getRange(targetRow, 1, 1, rowVals.length).setValues([rowVals]);
  sh.getRange(targetRow, 5).setNumberFormat("₹#,##0");
}

// ---------------- UNIFIED SUMMARY ROLLUP ENGINE ----------------

function rebuildAllSummariesAndDashboard() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  var currentYear = String(new Date().getFullYear());

  var dailyMap = {};
  var weeklyMap = {};
  var monthlyMap = {};
  var yearlyMap = {};
  var itemMap = {};
  var yearsSet = {};
  yearsSet[currentYear] = true;

  function blankBucket_() {
    return {
      orders: 0, itemsSold: 0, grossSales: 0, gst: 0, netRevenue: 0,
      cogs: 0, contribution: 0, expenses: 0,
      jatin: 0, aakash: 0, cartCash: 0, pendingOrders: 0
    };
  }

  function ensureDaily_(meta) {
    yearsSet[meta.yearStr] = true;
    if (!dailyMap[meta.dateIso]) {
      var b = blankBucket_();
      b.dateIso = meta.dateIso;
      b.yearNum = meta.yearNum;
      b.monthKey = meta.monthKey;
      b.monthNum = meta.monthNum;
      b.dayOfMonth = meta.dayOfMonth;
      b.weekOfMonth = meta.weekOfMonth;
      b.isoWeekLabel = meta.isoWeekLabel;
      b.weekKey = meta.weekKey;
      b.dayName = meta.dayName;
      dailyMap[meta.dateIso] = b;
    }
    return dailyMap[meta.dateIso];
  }

  function ensureWeekly_(meta) {
    yearsSet[String(meta.isoYear)] = true;
    if (!weeklyMap[meta.weekKey]) {
      var b = blankBucket_();
      b.weekKey = meta.weekKey;
      b.yearNum = meta.isoYear;
      b.isoWeekLabel = meta.isoWeekLabel;
      b.dateRange = meta.dateRange;
      weeklyMap[meta.weekKey] = b;
    }
    return weeklyMap[meta.weekKey];
  }

  function ensureMonth_(mk) {
    var yr = mk.slice(0, 4);
    yearsSet[yr] = true;
    if (!monthlyMap[mk]) {
      var b = blankBucket_();
      b.monthKey = mk;
      b.yearNum = Number(yr);
      b.monthNum = Number(mk.slice(5, 7));
      monthlyMap[mk] = b;
    }
    return monthlyMap[mk];
  }

  function ensureYear_(yr) {
    yearsSet[yr] = true;
    if (!yearlyMap[yr]) {
      var b = blankBucket_();
      b.yearStr = yr;
      b.yearNum = Number(yr);
      yearlyMap[yr] = b;
    }
    return yearlyMap[yr];
  }

  // 1. Scan single Sales sheet
  var salesSheet = ensureSalesSheet_(ss);
  var sLast = salesSheet.getLastRow();
  if (sLast > 1) {
    var sData = salesSheet.getRange(2, 1, sLast - 1, 19).getValues();
    sData.forEach(function (r) {
      if (!r[0]) return;
      var fallbackYear = r[3] ? String(r[3]) : currentYear;
      var dateRaw = r[2] ? normalizeDateIso_(r[2], fallbackYear) : (normalizeMonthKey_(r[4], fallbackYear) + "-01");
      var meta = getDateMeta_(dateRaw, fallbackYear);
      var status = String(r[7] || "PENDING").toUpperCase();
      var qty = Number(r[10] || 0);
      var gross = Number(r[11] || 0);
      var gst = Number(r[12] || 0);
      var netRev = Number(r[13] || 0);
      var cogs = Number(r[14] || 0);
      var contrib = Number(r[15] || 0);
      var isPending = status !== "SERVED" ? 1 : 0;

      [ensureDaily_(meta), ensureWeekly_(meta), ensureMonth_(meta.monthKey), ensureYear_(meta.yearStr)].forEach(function (b) {
        b.orders += 1;
        b.itemsSold += qty;
        b.grossSales += gross;
        b.gst += gst;
        b.netRevenue += netRev;
        b.cogs += cogs;
        b.contribution += contrib;
        b.pendingOrders += isPending;
      });

      try {
        var items = JSON.parse(String(r[17] || "[]"));
        items.forEach(function (it) {
          var name = String(it.name || "Item");
          var q = Number(it.qty || 1);
          var rev = Number(it.unitPrice || 0) * q;
          var cg = Number(it.unitCogs || 0) * q;
          var net = rev / (1 + GST_RATE_DEFAULT);
          var key = meta.yearStr + "||" + name;
          if (!itemMap[key]) itemMap[key] = { year: meta.yearStr, name: name, qty: 0, gross: 0, cogs: 0, contrib: 0 };
          itemMap[key].qty += q;
          itemMap[key].gross += rev;
          itemMap[key].cogs += cg;
          itemMap[key].contrib += (net - cg);
        });
      } catch (_) {}
    });
  }

  // 2. Scan single Expenses sheet
  var expSheet = ensureExpensesSheet_(ss);
  var eLast = expSheet.getLastRow();
  if (eLast > 1) {
    var eData = expSheet.getRange(2, 1, eLast - 1, 11).getValues();
    eData.forEach(function (r) {
      if (!r[0]) return;
      var fallbackYear = r[3] ? String(r[3]) : currentYear;
      var dateRaw = r[2] ? normalizeDateIso_(r[2], fallbackYear) : (normalizeMonthKey_(r[4], fallbackYear) + "-01");
      var meta = getDateMeta_(dateRaw, fallbackYear);
      var paidBy = String(r[9] || "");
      var amt = Number(r[10] || 0);

      [ensureDaily_(meta), ensureWeekly_(meta), ensureMonth_(meta.monthKey), ensureYear_(meta.yearStr)].forEach(function (b) {
        b.expenses += amt;
        if (paidBy === "Jatin") b.jatin += amt;
        else if (paidBy === "Aakash") b.aakash += amt;
        else if (paidBy === "Cart Cash") b.cartCash += amt;
      });
    });
  }

  // 3. Ensure every seen year has a YEARLY bucket even if zero orders yet
  var allYears = Object.keys(yearsSet).sort();
  allYears.forEach(function (yr) { ensureYear_(yr); });

  // 4. Write ALL rollups into ONE single `Summary` sheet (Columns A–Y)
  var sumSheet = getOrCreateSheet_(ss, SHEETS.SUMMARY);
  clearFilter_(sumSheet);
  sumSheet.clear();
  var sHeaders = [
    "PeriodType", "PeriodKey", "Year", "Month", "MonthNum", "Day",
    "WeekOfMonth", "ISOWeek", "WeekKey", "DateRange", "DayName",
    "Orders", "ItemsSold", "GrossSales", "GST", "NetRevenue", "COGS",
    "Contribution", "Expenses", "OperatingProfit", "MarginPct",
    "JatinSpend", "AakashSpend", "CartCashSpend", "PendingOrders"
  ];
  sumSheet.getRange(1, 1, 1, sHeaders.length).setValues([sHeaders]);
  styleHeader_(sumSheet, 1, sHeaders.length);

  var summaryRows = [];

  // YEARLY rows (ascending for Decade timeline)
  allYears.forEach(function (yr) {
    var a = yearlyMap[yr];
    var op = a.netRevenue - a.cogs - a.expenses;
    var margin = a.netRevenue > 0 ? op / a.netRevenue : 0;
    summaryRows.push([
      "YEARLY", yr, a.yearNum, "", "", "", "", "", "", "", "",
      a.orders, a.itemsSold, a.grossSales, a.gst, a.netRevenue, a.cogs,
      a.contribution, a.expenses, op, margin, a.jatin, a.aakash, a.cartCash, a.pendingOrders
    ]);
  });

  // MONTHLY rows (newest first)
  Object.keys(monthlyMap).sort().reverse().forEach(function (mk) {
    var a = monthlyMap[mk];
    var op = a.netRevenue - a.cogs - a.expenses;
    var margin = a.netRevenue > 0 ? op / a.netRevenue : 0;
    summaryRows.push([
      "MONTHLY", a.monthKey, a.yearNum, a.monthKey, a.monthNum, "", "", "", "", "", "",
      a.orders, a.itemsSold, a.grossSales, a.gst, a.netRevenue, a.cogs,
      a.contribution, a.expenses, op, margin, a.jatin, a.aakash, a.cartCash, a.pendingOrders
    ]);
  });

  // WEEKLY rows (ISO Mon–Sun, newest first)
  Object.keys(weeklyMap).sort().reverse().forEach(function (wk) {
    var a = weeklyMap[wk];
    var op = a.netRevenue - a.cogs - a.expenses;
    var margin = a.netRevenue > 0 ? op / a.netRevenue : 0;
    summaryRows.push([
      "WEEKLY", a.weekKey, a.yearNum, "", "", "", "", a.isoWeekLabel, a.weekKey, a.dateRange, "",
      a.orders, a.itemsSold, a.grossSales, a.gst, a.netRevenue, a.cogs,
      a.contribution, a.expenses, op, margin, a.jatin, a.aakash, a.cartCash, a.pendingOrders
    ]);
  });

  // DAILY rows (newest first — powers live Year + Month + Week + Day-of-Week dropdowns!)
  Object.keys(dailyMap).sort().reverse().forEach(function (dk) {
    var a = dailyMap[dk];
    var op = a.netRevenue - a.cogs - a.expenses;
    var margin = a.netRevenue > 0 ? op / a.netRevenue : 0;
    summaryRows.push([
      "DAILY", a.dateIso, a.yearNum, a.monthKey, a.monthNum, a.dayOfMonth,
      a.weekOfMonth, a.isoWeekLabel, a.weekKey, "", a.dayName,
      a.orders, a.itemsSold, a.grossSales, a.gst, a.netRevenue, a.cogs,
      a.contribution, a.expenses, op, margin, a.jatin, a.aakash, a.cartCash, a.pendingOrders
    ]);
  });

  if (summaryRows.length > 0) {
    // Set text formats BEFORE writing so YYYY-MM and YYYY-MM-DD stay exact text
    sumSheet.getRange(2, 2, summaryRows.length, 1).setNumberFormat("@");
    sumSheet.getRange(2, 4, summaryRows.length, 1).setNumberFormat("@");
    sumSheet.getRange(2, 7, summaryRows.length, 5).setNumberFormat("@");
    sumSheet.getRange(2, 1, summaryRows.length, sHeaders.length).setValues(summaryRows);
    sumSheet.getRange(2, 3, summaryRows.length, 1).setNumberFormat("0");
    sumSheet.getRange(2, 12, summaryRows.length, 2).setNumberFormat("#,##0");
    sumSheet.getRange(2, 14, summaryRows.length, 7).setNumberFormat("₹#,##0.00");
    sumSheet.getRange(2, 21, summaryRows.length, 1).setNumberFormat("0.0%");
    sumSheet.getRange(2, 22, summaryRows.length, 3).setNumberFormat("₹#,##0.00");
    sumSheet.getRange(2, 25, summaryRows.length, 1).setNumberFormat("#,##0");
  }
  sumSheet.setFrozenRows(1);
  applySummaryBadges_(sumSheet);
  applyBasicFilter_(sumSheet, Math.max(1, summaryRows.length + 1), sHeaders.length);

  // 5. Write Item_Stats (all years in one sheet with Year column)
  var iSheet = getOrCreateSheet_(ss, SHEETS.ITEM_STATS);
  clearFilter_(iSheet);
  iSheet.clear();
  var iHeaders = ["Year", "ItemName", "QtySold", "GrossSales", "COGS", "NetContribution", "AvgPrice"];
  iSheet.getRange(1, 1, 1, iHeaders.length).setValues([iHeaders]);
  styleHeader_(iSheet, 1, iHeaders.length);
  var iRows = Object.keys(itemMap)
    .map(function (k) { return itemMap[k]; })
    .sort(function (a, b) { return b.year.localeCompare(a.year) || b.qty - a.qty; })
    .map(function (it) {
      return [Number(it.year), it.name, it.qty, it.gross, it.cogs, it.contrib, it.qty > 0 ? it.gross / it.qty : 0];
    });
  if (iRows.length > 0) {
    iSheet.getRange(2, 1, iRows.length, iHeaders.length).setValues(iRows);
    iSheet.getRange(2, 1, iRows.length, 1).setNumberFormat("0");
    iSheet.getRange(2, 3, iRows.length, 1).setNumberFormat("#,##0");
    iSheet.getRange(2, 4, iRows.length, 4).setNumberFormat("₹#,##0.00");
  }
  iSheet.setFrozenRows(1);

  // 6. Render Executive Dashboard
  renderDashboard_(ss, allYears);
}

// ---------------- EXECUTIVE MULTI-PERIOD DASHBOARD ----------------

function renderDashboard_(ss, allYears) {
  var dash = getOrCreateSheet_(ss, SHEETS.DASHBOARD, 0);

  // Preserve previous dropdown selections across rebuilds
  var prevYear = String(dash.getRange("B4").getValue() || "").trim();
  var prevMonth = String(dash.getRange("D4").getValue() || "").trim();
  var prevWeek = String(dash.getRange("F4").getValue() || "").trim();

  var selectedYear = (prevYear && allYears.indexOf(prevYear) >= 0)
    ? prevYear
    : allYears[allYears.length - 1];
  var selectedMonth = (prevMonth && MONTH_OPTIONS.indexOf(prevMonth) >= 0) ? prevMonth : "All Year";
  var selectedWeek = (prevWeek && WEEK_OPTIONS.indexOf(prevWeek) >= 0) ? prevWeek : "All Weeks";

  // Clean reset (safe against previous merges/validations/charts)
  dash.getCharts().forEach(function (c) { dash.removeChart(c); });
  var maxR = Math.max(1, dash.getMaxRows());
  var maxC = Math.max(1, dash.getMaxColumns());
  var fullRange = dash.getRange(1, 1, maxR, maxC);
  fullRange.breakApart();
  fullRange.clearDataValidations();
  dash.clear();
  dash.setHiddenGridlines(true);

  // --- BANNER (Rows 1-2) ---
  dash.getRange("A1:G1").merge()
    .setValue("SMASHING BURGER — DECADE-READY OPERATIONS DASHBOARD")
    .setBackground(COLORS.CHARCOAL).setFontColor(COLORS.AMBER)
    .setFontWeight("bold").setFontSize(15).setHorizontalAlignment("left").setVerticalAlignment("middle");
  dash.setRowHeight(1, 38);

  dash.getRange("A2:G2").merge()
    .setValue("Vivek Vihar, Delhi • 100% Pure Veg • Single-Sheet Ledgers & Summary • Live Year / Month / Week Drill-Down")
    .setBackground(COLORS.CHARCOAL).setFontColor("#E6E2D8").setFontSize(9).setHorizontalAlignment("left");
  dash.setRowHeight(2, 22);
  dash.setRowHeight(3, 8);

  // --- INTERACTIVE DROPDOWN BAR (Row 4) ---
  styleDropdownLabel_(dash.getRange("A4"), "Year:");
  styleDropdownCell_(dash.getRange("B4"), String(selectedYear), allYears.map(String));

  styleDropdownLabel_(dash.getRange("C4"), "Month:");
  styleDropdownCell_(dash.getRange("D4"), selectedMonth, MONTH_OPTIONS);

  styleDropdownLabel_(dash.getRange("E4"), "Week:");
  styleDropdownCell_(dash.getRange("F4"), selectedWeek, WEEK_OPTIONS);

  dash.getRange("G4")
    .setValue("Instant live filter")
    .setFontColor(COLORS.MUTED).setFontSize(8).setFontStyle("italic")
    .setHorizontalAlignment("center").setVerticalAlignment("middle");
  dash.setRowHeight(4, 28);

  // Summary sheet column map:
  // A=PeriodType, B=PeriodKey, C=Year, D=Month, E=MonthNum, F=Day,
  // G=WeekOfMonth, H=ISOWeek, I=WeekKey, J=DateRange, K=DayName,
  // L=Orders, M=ItemsSold, N=GrossSales, O=GST, P=NetRevenue, Q=COGS,
  // R=Contribution, S=Expenses, T=OperatingProfit, U=MarginPct,
  // V=JatinSpend, W=AakashSpend, X=CartCashSpend, Y=PendingOrders
  var cDaily = 'Summary!$A:$A,"DAILY"';
  var cYear = "Summary!$C:$C,VALUE($B$4)";
  var cMonth = 'Summary!$D:$D,IF($D$4="All Year","*",TEXT($B$4,"0")&"-"&LEFT($D$4,2))';
  var cWeek = 'Summary!$G:$G,IF($F$4="All Weeks","*",LEFT($F$4,4))';
  var filterArgs = cDaily + "," + cYear + "," + cMonth + "," + cWeek;

  // --- FILTERED KPI CARDS (Rows 5-7, live on B4 + D4 + F4) ---
  dash.getRange("A5:G5").merge()
    .setFormula('="ACTIVE VIEW: YEAR "&$B$4&IF($D$4="All Year"," • ALL MONTHS"," • "&$D$4)&IF($F$4="All Weeks",""," • "&$F$4)')
    .setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);

  drawKpiCard_(dash, 6, 1, "REVENUE", "=SUMIFS(Summary!$N:$N," + filterArgs + ")", "₹#,##0", COLORS.GREEN_SOFT, COLORS.GREEN);
  drawKpiCard_(dash, 6, 2, "EXPENSES", "=SUMIFS(Summary!$S:$S," + filterArgs + ")", "₹#,##0", COLORS.RED_SOFT, COLORS.RED);
  drawKpiCard_(dash, 6, 3, "NET PROFIT", "=SUMIFS(Summary!$T:$T," + filterArgs + ")", "₹#,##0", COLORS.AMBER_SOFT, "#7A4F00");
  drawKpiCard_(dash, 6, 4, "PROFIT MARGIN", "=IFERROR(SUMIFS(Summary!$T:$T," + filterArgs + ")/SUMIFS(Summary!$P:$P," + filterArgs + "),0)", "0.0%", COLORS.BLUE_SOFT, COLORS.BLUE);
  drawKpiCard_(dash, 6, 5, "ITEMS SOLD", "=SUMIFS(Summary!$M:$M," + filterArgs + ")", "#,##0", COLORS.SLATE, COLORS.CHARCOAL);
  drawKpiCard_(dash, 6, 6, "ORDERS", "=SUMIFS(Summary!$L:$L," + filterArgs + ")", "#,##0", COLORS.SLATE, COLORS.CHARCOAL);
  drawKpiCard_(dash, 6, 7, "PENDING", "=SUMIFS(Summary!$Y:$Y," + filterArgs + ")", "#,##0", COLORS.RED_SOFT, COLORS.RED);

  // --- ALL-TIME LIFETIME TOTALS (Rows 9-11) ---
  dash.getRange("A9:G9").merge().setValue("ALL-TIME LIFETIME TOTALS (NEVER FILTERED)").setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  drawKpiCard_(dash, 10, 1, "LIFETIME SALES", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$N:$N)', "₹#,##0", COLORS.GREEN_SOFT, COLORS.GREEN);
  drawKpiCard_(dash, 10, 2, "LIFETIME EXPENSES", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$S:$S)', "₹#,##0", COLORS.RED_SOFT, COLORS.RED);
  drawKpiCard_(dash, 10, 3, "LIFETIME PROFIT", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$T:$T)', "₹#,##0", COLORS.AMBER_SOFT, "#7A4F00");
  drawKpiCard_(dash, 10, 4, "LIFETIME ORDERS", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$L:$L)', "#,##0", COLORS.SLATE, COLORS.CHARCOAL);
  drawKpiCard_(dash, 10, 5, "LIFETIME ITEMS", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$M:$M)', "#,##0", COLORS.SLATE, COLORS.CHARCOAL);
  drawKpiCard_(dash, 10, 6, "ACTIVE PAYROLL/MO", '=SUMIF(Employees!G:G,"Active",Employees!E:E)', "₹#,##0", COLORS.BLUE_SOFT, COLORS.BLUE);
  drawKpiCard_(dash, 10, 7, "MENU ITEMS", "=COUNTA(Menu_Catalog!A2:A)", "#,##0", COLORS.SLATE, COLORS.CHARCOAL);

  // --- MONTHLY BREAKDOWN (Rows 13-27, Selected Year B4) ---
  dash.getRange("A13:G13").merge()
    .setFormula('="MONTHLY BREAKDOWN (JAN – DEC • "&$B$4&")"')
    .setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  dash.getRange(14, 1, 1, 7).setValues([["Month", "Gross Sales", "Expenses", "Net Profit", "Orders", "Items Sold", "Margin %"]]);
  styleHeader_(dash, 14, 7);

  var mTableRows = MONTHS_SHORT.map(function (label, idx) {
    var mm = ("0" + (idx + 1)).slice(-2);
    var mkExpr = 'TEXT($B$4,"0")&"-' + mm + '"';
    var mArgs = 'Summary!$A:$A,"MONTHLY",Summary!$B:$B,' + mkExpr;
    var r = 15 + idx;
    return [
      label,
      "=SUMIFS(Summary!$N:$N," + mArgs + ")",
      "=SUMIFS(Summary!$S:$S," + mArgs + ")",
      "=SUMIFS(Summary!$T:$T," + mArgs + ")",
      "=SUMIFS(Summary!$L:$L," + mArgs + ")",
      "=SUMIFS(Summary!$M:$M," + mArgs + ")",
      "=IFERROR(D" + r + "/SUMIFS(Summary!$P:$P," + mArgs + "),0)"
    ];
  });
  dash.getRange(15, 1, 12, 7).setValues(mTableRows);
  dash.getRange(27, 1, 1, 7).setValues([[
    "Year Total", "=SUM(B15:B26)", "=SUM(C15:C26)", "=SUM(D15:D26)",
    "=SUM(E15:E26)", "=SUM(F15:F26)",
    '=IFERROR(D27/SUMIFS(Summary!$P:$P,Summary!$A:$A,"MONTHLY",Summary!$C:$C,VALUE($B$4)),0)'
  ]]);
  styleTotalRow_(dash, 27, 7);
  dash.getRange(15, 2, 13, 3).setNumberFormat("₹#,##0");
  dash.getRange(15, 5, 13, 2).setNumberFormat("#,##0");
  dash.getRange(15, 7, 13, 1).setNumberFormat("0.0%");

  // --- WEEKLY BREAKDOWN (Rows 29-36, live for Year B4 + Month D4) ---
  dash.getRange("A29:G29").merge()
    .setFormula('="WEEKLY BREAKDOWN ("&IF($D$4="All Year","FULL YEAR "&$B$4,$D$4&" "&$B$4)&")"')
    .setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  dash.getRange(30, 1, 1, 7).setValues([["Week", "Gross Sales", "Expenses", "Net Profit", "Orders", "Items Sold", "Margin %"]]);
  styleHeader_(dash, 30, 7);

  var wLabels = ["Wk 1 (1-7)", "Wk 2 (8-14)", "Wk 3 (15-21)", "Wk 4 (22-28)", "Wk 5 (29-31)"];
  var wTableRows = wLabels.map(function (lbl, idx) {
    var r = 31 + idx;
    var wArgs = cDaily + "," + cYear + "," + cMonth + ",Summary!$G:$G,LEFT($A" + r + ",4)";
    return [
      lbl,
      "=SUMIFS(Summary!$N:$N," + wArgs + ")",
      "=SUMIFS(Summary!$S:$S," + wArgs + ")",
      "=SUMIFS(Summary!$T:$T," + wArgs + ")",
      "=SUMIFS(Summary!$L:$L," + wArgs + ")",
      "=SUMIFS(Summary!$M:$M," + wArgs + ")",
      "=IFERROR(D" + r + "/SUMIFS(Summary!$P:$P," + wArgs + "),0)"
    ];
  });
  dash.getRange(31, 1, 5, 7).setValues(wTableRows);
  dash.getRange(36, 1, 1, 7).setValues([[
    "Total", "=SUM(B31:B35)", "=SUM(C31:C35)", "=SUM(D31:D35)",
    "=SUM(E31:E35)", "=SUM(F31:F35)",
    "=IFERROR(D36/SUMIFS(Summary!$P:$P," + cDaily + "," + cYear + "," + cMonth + "),0)"
  ]]);
  styleTotalRow_(dash, 36, 7);
  dash.getRange(31, 2, 6, 3).setNumberFormat("₹#,##0");
  dash.getRange(31, 5, 6, 2).setNumberFormat("#,##0");
  dash.getRange(31, 7, 6, 1).setNumberFormat("0.0%");

  // --- DAY-OF-WEEK PERFORMANCE (Rows 38-46, active filter) ---
  dash.getRange("A38:G38").merge().setValue("DAY-OF-WEEK SALES PATTERN (MON – SUN • ACTIVE FILTER)").setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  dash.getRange(39, 1, 1, 7).setValues([["Day", "Gross Sales", "Expenses", "Net Profit", "Orders", "Items Sold", "Avg Order"]]);
  styleHeader_(dash, 39, 7);

  var dowRows = DAYS_ORDER.map(function (day, idx) {
    var r = 40 + idx;
    var dArgs = filterArgs + ",Summary!$K:$K,$A" + r;
    return [
      day,
      "=SUMIFS(Summary!$N:$N," + dArgs + ")",
      "=SUMIFS(Summary!$S:$S," + dArgs + ")",
      "=SUMIFS(Summary!$T:$T," + dArgs + ")",
      "=SUMIFS(Summary!$L:$L," + dArgs + ")",
      "=SUMIFS(Summary!$M:$M," + dArgs + ")",
      "=IFERROR(B" + r + "/E" + r + ",0)"
    ];
  });
  dash.getRange(40, 1, 7, 7).setValues(dowRows);
  dash.getRange(40, 2, 7, 3).setNumberFormat("₹#,##0");
  dash.getRange(40, 5, 7, 2).setNumberFormat("#,##0");
  dash.getRange(40, 7, 7, 1).setNumberFormat("₹#,##0");

  // --- OWNER SPEND SPLIT (Rows 48-52, Cols A-C) ---
  dash.getRange("A48:C48").merge().setValue("OWNER SPEND SPLIT").setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  dash.getRange(49, 1, 1, 3).setValues([["Paid By", "Active Filter", "All-Time"]]);
  styleHeader_(dash, 49, 3);
  dash.getRange(50, 1, 3, 3).setValues([
    ["Jatin", "=SUMIFS(Summary!$V:$V," + filterArgs + ")", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$V:$V)'],
    ["Aakash", "=SUMIFS(Summary!$W:$W," + filterArgs + ")", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$W:$W)'],
    ["Cart Cash", "=SUMIFS(Summary!$X:$X," + filterArgs + ")", '=SUMIF(Summary!$A:$A,"YEARLY",Summary!$X:$X)']
  ]);
  dash.getRange(50, 2, 3, 2).setNumberFormat("₹#,##0");

  // --- TOP 10 BEST SELLERS (Rows 48-59, Cols E-G, LIVE on Year B4!) ---
  dash.getRange("E48:G48").merge()
    .setFormula('="TOP 10 SELLERS ("&$B$4&")"')
    .setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  dash.getRange(49, 5, 1, 3).setValues([["Item", "Qty Sold", "Gross Sales"]]);
  styleHeader_(dash, 49, 7, 5);
  dash.getRange("E50")
    .setFormula('=IFERROR(QUERY(Item_Stats!A2:D,"SELECT B, C, D WHERE A = "&VALUE($B$4)&" ORDER BY C DESC LIMIT 10",0),"No orders logged yet for "&$B$4)');
  dash.getRange(50, 6, 10, 1).setNumberFormat("#,##0");
  dash.getRange(50, 7, 10, 1).setNumberFormat("₹#,##0");

  // --- ISO WEEKLY LOG (MON–SUN, LATEST 12 WEEKS OF SELECTED YEAR B4) ---
  dash.getRange("A61:G61").merge()
    .setFormula('="ISO WEEKLY LOG (MON–SUN • LATEST 12 WEEKS OF "&$B$4&")"')
    .setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  dash.getRange(62, 1, 1, 7).setValues([["ISO Week", "Date Range", "Gross Sales", "Expenses", "Net Profit", "Orders", "Items Sold"]]);
  styleHeader_(dash, 62, 7);
  dash.getRange("A63")
    .setFormula('=IFERROR(QUERY(Summary!A2:Y,"SELECT H, J, N, S, T, L, M WHERE A = \'WEEKLY\' AND C = "&VALUE($B$4)&" ORDER BY B DESC LIMIT 12",0),"No weekly entries logged yet for "&$B$4)');
  dash.getRange(63, 3, 12, 3).setNumberFormat("₹#,##0");
  dash.getRange(63, 6, 12, 2).setNumberFormat("#,##0");

  // --- DECADE YEAR-OVER-YEAR SUMMARY (Rows 76+) ---
  dash.getRange("A76:G76").merge().setValue("DECADE GROWTH SUMMARY (YEAR-OVER-YEAR)").setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL);
  dash.getRange(77, 1, 1, 7).setValues([["Year", "Orders", "Items Sold", "Gross Sales", "Expenses", "Net Profit", "Margin %"]]);
  styleHeader_(dash, 77, 7);
  var yCount = allYears.length;
  if (yCount > 0) {
    var yRows = allYears.map(function (yr, idx) {
      var r = 78 + idx;
      var yCond = 'Summary!$A:$A,"YEARLY",Summary!$C:$C,$A' + r;
      return [
        Number(yr),
        "=SUMIFS(Summary!$L:$L," + yCond + ")",
        "=SUMIFS(Summary!$M:$M," + yCond + ")",
        "=SUMIFS(Summary!$N:$N," + yCond + ")",
        "=SUMIFS(Summary!$S:$S," + yCond + ")",
        "=SUMIFS(Summary!$T:$T," + yCond + ")",
        "=IFERROR(F" + r + "/SUMIFS(Summary!$P:$P," + yCond + "),0)"
      ];
    });
    dash.getRange(78, 1, yCount, 7).setValues(yRows);
    dash.getRange(78, 1, yCount, 1).setNumberFormat("0");
    dash.getRange(78, 2, yCount, 2).setNumberFormat("#,##0");
    dash.getRange(78, 4, yCount, 3).setNumberFormat("₹#,##0");
    dash.getRange(78, 7, yCount, 1).setNumberFormat("0.0%");
  }

  // Column widths
  dash.setColumnWidth(1, 140);
  dash.setColumnWidth(2, 130);
  dash.setColumnWidth(3, 125);
  dash.setColumnWidth(4, 125);
  dash.setColumnWidth(5, 165);
  dash.setColumnWidth(6, 125);
  dash.setColumnWidth(7, 115);
  dash.setColumnWidth(8, 22); // gutter before charts

  SpreadsheetApp.flush();

  // --- EMBEDDED CHARTS (Cols I+, cleanly stacked with zero overlap) ---
  dash.insertChart(dash.newChart()
    .setChartType(Charts.ChartType.COLUMN)
    .addRange(dash.getRange("A14:D26"))
    .setNumHeaders(1)
    .setPosition(5, 9, 0, 0)
    .setOption("title", "Monthly Revenue vs Expenses vs Profit")
    .setOption("colors", [COLORS.GREEN, COLORS.RED, COLORS.AMBER])
    .setOption("legend", { position: "bottom" })
    .setOption("useFirstColumnAsDomain", true)
    .setOption("width", 560).setOption("height", 280).build());

  dash.insertChart(dash.newChart()
    .setChartType(Charts.ChartType.COLUMN)
    .addRange(dash.getRange("A30:D35"))
    .setNumHeaders(1)
    .setPosition(20, 9, 0, 0)
    .setOption("title", "Weekly Breakdown (Wk 1–Wk 5)")
    .setOption("colors", [COLORS.GREEN, COLORS.RED, COLORS.AMBER])
    .setOption("legend", { position: "bottom" })
    .setOption("useFirstColumnAsDomain", true)
    .setOption("width", 560).setOption("height", 260).build());

  dash.insertChart(dash.newChart()
    .setChartType(Charts.ChartType.COLUMN)
    .addRange(dash.getRange("A39:B46"))
    .setNumHeaders(1)
    .setPosition(34, 9, 0, 0)
    .setOption("title", "Day-of-Week Gross Sales (Mon–Sun)")
    .setOption("colors", [COLORS.BLUE])
    .setOption("legend", { position: "none" })
    .setOption("useFirstColumnAsDomain", true)
    .setOption("width", 560).setOption("height", 250).build());

  dash.insertChart(dash.newChart()
    .setChartType(Charts.ChartType.PIE)
    .addRange(dash.getRange("A49:B52"))
    .setNumHeaders(1)
    .setPosition(48, 9, 0, 0)
    .setOption("title", "Owner Spend Split (Active Filter)")
    .setOption("pieHole", 0.45)
    .setOption("colors", [COLORS.BLUE, COLORS.AMBER, COLORS.GREEN])
    .setOption("width", 560).setOption("height", 250).build());

  if (yCount > 0) {
    dash.insertChart(dash.newChart()
      .setChartType(Charts.ChartType.COLUMN)
      .addRange(dash.getRange(77, 1, yCount + 1, 1))
      .addRange(dash.getRange(77, 4, yCount + 1, 3))
      .setNumHeaders(1)
      .setPosition(62, 9, 0, 0)
      .setOption("title", "Decade Growth: Yearly Revenue vs Expenses vs Profit")
      .setOption("colors", [COLORS.GREEN, COLORS.RED, COLORS.AMBER])
      .setOption("legend", { position: "bottom" })
      .setOption("useFirstColumnAsDomain", true)
      .setOption("width", 560).setOption("height", 250).build());
  }
}

// ---------------- UI & DATA HELPERS ----------------

function styleDropdownLabel_(cell, text) {
  cell.setValue(text)
    .setFontWeight("bold").setFontSize(10).setFontColor(COLORS.CHARCOAL)
    .setHorizontalAlignment("right").setVerticalAlignment("middle");
}

function styleDropdownCell_(cell, defaultValue, options) {
  cell.setNumberFormat("@")
    .setValue(defaultValue)
    .setBackground(COLORS.AMBER_SOFT)
    .setFontColor(COLORS.CHARCOAL)
    .setFontWeight("bold").setFontSize(11)
    .setHorizontalAlignment("center").setVerticalAlignment("middle")
    .setBorder(true, true, true, true, false, false, COLORS.AMBER, SpreadsheetApp.BorderStyle.SOLID_MEDIUM);
  cell.setDataValidation(
    SpreadsheetApp.newDataValidation().requireValueInList(options, true).setAllowInvalid(true).build()
  );
}

function drawKpiCard_(sh, startRow, col, label, formula, numFmt, bg, fg) {
  sh.getRange(startRow, col).setValue(label).setBackground(bg).setFontColor(fg)
    .setFontSize(8).setFontWeight("bold").setHorizontalAlignment("center")
    .setBorder(true, true, false, true, false, false, COLORS.BORDER, SpreadsheetApp.BorderStyle.SOLID);
  sh.getRange(startRow + 1, col).setFormula(formula).setNumberFormat(numFmt).setBackground(bg).setFontColor(COLORS.CHARCOAL)
    .setFontSize(13).setFontWeight("bold").setHorizontalAlignment("center")
    .setBorder(false, true, true, true, false, false, COLORS.BORDER, SpreadsheetApp.BorderStyle.SOLID);
  sh.setRowHeight(startRow + 1, 30);
}

function styleHeader_(sh, row, endCol, startCol) {
  var sc = startCol || 1;
  sh.getRange(row, sc, 1, endCol - sc + 1)
    .setBackground(COLORS.CHARCOAL).setFontColor(COLORS.AMBER)
    .setFontWeight("bold").setFontSize(9).setHorizontalAlignment("center").setVerticalAlignment("middle");
  sh.setRowHeight(row, 26);
}

function styleTotalRow_(sh, row, endCol) {
  sh.getRange(row, 1, 1, endCol)
    .setBackground(COLORS.TOTAL_BG).setFontColor(COLORS.CHARCOAL)
    .setFontWeight("bold").setFontSize(9)
    .setBorder(true, false, true, false, false, false, COLORS.CHARCOAL, SpreadsheetApp.BorderStyle.SOLID);
}

function applySummaryBadges_(sh) {
  var maxR = Math.max(2, sh.getMaxRows());
  var range = sh.getRange(2, 1, maxR - 1, 1);
  var rules = [
    SpreadsheetApp.newConditionalFormatRule().whenTextEqualTo("YEARLY")
      .setBackground(COLORS.AMBER_SOFT).setFontColor("#7A4F00").setBold(true).setRanges([range]).build(),
    SpreadsheetApp.newConditionalFormatRule().whenTextEqualTo("MONTHLY")
      .setBackground(COLORS.BLUE_SOFT).setFontColor(COLORS.BLUE).setBold(true).setRanges([range]).build(),
    SpreadsheetApp.newConditionalFormatRule().whenTextEqualTo("WEEKLY")
      .setBackground(COLORS.GREEN_SOFT).setFontColor(COLORS.GREEN).setBold(true).setRanges([range]).build(),
    SpreadsheetApp.newConditionalFormatRule().whenTextEqualTo("DAILY")
      .setBackground(COLORS.SLATE).setFontColor(COLORS.MUTED).setBold(true).setRanges([range]).build()
  ];
  sh.setConditionalFormatRules(rules);
}

function clearFilter_(sh) {
  try {
    var f = sh.getFilter();
    if (f) f.remove();
  } catch (_) {}
}

function applyBasicFilter_(sh, numRows, numCols) {
  try {
    clearFilter_(sh);
    sh.getRange(1, 1, Math.max(1, numRows), numCols).createFilter();
  } catch (_) {}
}

function getOrCreateSheet_(ss, name, indexOpt) {
  var sh = ss.getSheetByName(name);
  if (!sh) sh = (typeof indexOpt === "number") ? ss.insertSheet(name, indexOpt) : ss.insertSheet(name);
  return sh;
}

function findRowById_(sh, id) {
  if (!sh || sh.getLastRow() <= 1) return -1;
  var vals = sh.getRange(2, 1, sh.getLastRow() - 1, 1).getValues();
  for (var i = 0; i < vals.length; i++) {
    if (String(vals[i][0]) === id) return i + 2;
  }
  return -1;
}

function deleteRowById_(sh, id) {
  var r = findRowById_(sh, id);
  if (r > 0) { sh.deleteRow(r); return true; }
  return false;
}

function readObjects_(sh, keys) {
  if (!sh || sh.getLastRow() <= 1) return [];
  var values = sh.getRange(2, 1, sh.getLastRow() - 1, keys.length).getValues();
  var out = [];
  values.forEach(function (row) {
    if (!row[0]) return;
    var obj = {};
    keys.forEach(function (k, i) { obj[k] = row[i]; });
    out.push(obj);
  });
  return out;
}

function jsonOut_(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
