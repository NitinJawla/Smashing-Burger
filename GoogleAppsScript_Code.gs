/**
 * SMASHING BURGERS — Automated Google Sheets Backend & Dashboard (Code.gs v2)
 * ----------------------------------------------------------------------------
 * Vivek Vihar, Delhi | 100% Pure Vegetarian
 *
 * Includes full Order Lifecycle support:
 * - record_sale        (creates order + deducts recipe inventory)
 * - update_order       (updates edited order + reverts old stock & deducts new stock)
 * - update_order_status(marks order PENDING / SERVED)
 * - delete_order       (deletes cancelled order + restores recipe inventory)
 * - record_restock     (adds inventory + updates unit cost + logs expense)
 * - record_expense     (logs operational/salary expense)
 * - upsert_menu_item   (updates menu price & COGS from app)
 * - upsert_inventory   (adds/updates raw materials)
 */

var TABS = {
  INVENTORY: 'Inventory',
  MENU: 'Menu_Recipes',
  SALES: 'Sales_Orders',
  EXPENSES: 'Expenses_Salary',
  HISTORY: 'Historical_Summary',
  DASHBOARD: 'Dashboard'
};

var BRAND = {
  HEADER_BG: '#171512',
  HEADER_FG: '#FFC107',
  ACCENT_BG: '#FFECA8',
  LOW_STOCK_BG: '#FEE2E2',
  LOW_STOCK_FG: '#B91C1C',
  SERVED_BG: '#DDF7E6',
  SERVED_FG: '#146C34'
};

function setupSmashingBurgersSheet() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  setupInventoryTab_(getOrCreateSheet_(ss, TABS.INVENTORY));
  setupMenuTab_(getOrCreateSheet_(ss, TABS.MENU));
  setupSalesTab_(getOrCreateSheet_(ss, TABS.SALES));
  setupExpensesTab_(getOrCreateSheet_(ss, TABS.EXPENSES));
  setupHistoryTab_(getOrCreateSheet_(ss, TABS.HISTORY));
  setupDashboardTab_(getOrCreateSheet_(ss, TABS.DASHBOARD));
  SpreadsheetApp.flush();
  return 'Smashing Burgers Sheet, Charts & API v2 initialized!';
}

function getOrCreateSheet_(ss, name) {
  return ss.getSheetByName(name) || ss.insertSheet(name);
}

function styleHeader_(sheet, numCols) {
  sheet.getRange(1, 1, 1, numCols)
    .setBackground(BRAND.HEADER_BG)
    .setFontColor(BRAND.HEADER_FG)
    .setFontWeight('bold')
    .setFontSize(10)
    .setHorizontalAlignment('left');
  sheet.setFrozenRows(1);
}

function setupInventoryTab_(sheet) {
  if (sheet.getLastRow() > 1) return;
  sheet.clear();
  var headers = ['ID', 'Item Name', 'Category', 'Unit', 'Current Stock', 'Reorder Level', 'Unit Cost (₹)', 'Pricing Source', 'Stock Value (₹)', 'Status'];
  sheet.appendRow(headers);
  styleHeader_(sheet, headers.length);

  var rows = [
    ['INV_BUN', 'Burger Bun', 'Assembly', 'pcs', 42, 50, 10, 'Confirmed'],
    ['INV_TORTILLA', 'Tortilla Wrap', 'Assembly', 'pcs', 36, 30, 12, 'Working Avg'],
    ['INV_PACK', 'Burger Packaging Box', 'Packaging', 'pcs', 55, 60, 5, 'Confirmed'],
    ['INV_LETTUCE', 'Lettuce (per burger)', 'Assembly', 'srv', 48, 35, 2, 'Confirmed'],
    ['INV_SAUCE', 'Assembly Sauces', 'Assembly', 'srv', 65, 40, 5, 'Confirmed'],
    ['INV_LIQ_CHEESE', 'Liquid Cheese', 'Assembly', 'kg', 2.4, 2.0, 190, 'Confirmed'],
    ['INV_BUTTER_GAS', 'Butter & Grilling Allowance', 'Assembly', 'srv', 80, 40, 2, 'Confirmed'],
    ['INV_PANEER', 'Paneer', 'Core', 'kg', 1.8, 2.5, 360, 'Confirmed'],
    ['INV_KEEMA', 'Dry Soya Keema', 'Core', 'kg', 4.5, 2.0, 120, 'Confirmed'],
    ['INV_CHAAP', 'Soya Chaap', 'Core', 'kg', 3.2, 2.5, 100, 'Confirmed'],
    ['INV_NUTRI', 'Nutri Chunks', 'Core', 'kg', 2.0, 1.5, 120, 'Confirmed'],
    ['INV_OIL', 'Cooking Oil', 'Core', 'L', 7.0, 5.0, 150, 'Confirmed'],
    ['INV_GHEE', 'Ghee (900g rate)', 'Core', 'kg', 1.2, 1.0, 888.89, 'Confirmed'],
    ['INV_SALT', 'Salt', 'Core', 'kg', 2.5, 1.0, 35, 'Confirmed'],
    ['INV_SUGAR', 'Sugar', 'Core', 'kg', 2.0, 1.0, 50, 'Confirmed'],
    ['INV_POTATO', 'Potato', 'Vegetable', 'kg', 9.0, 6.0, 22, 'Working Avg'],
    ['INV_ONION', 'Onion', 'Vegetable', 'kg', 6.5, 5.0, 50, 'Working Avg'],
    ['INV_TOMATO', 'Tomato', 'Vegetable', 'kg', 4.0, 3.0, 33, 'Working Avg'],
    ['INV_MUSHROOM', 'Mushroom (Packet)', 'Vegetable', 'pack', 3.0, 5.0, 45, 'Working Avg'],
    ['INV_CAPSICUM', 'Green Capsicum', 'Vegetable', 'kg', 2.0, 1.5, 70, 'Working Avg'],
    ['INV_PERI', 'Peri Peri Masala', 'Masala', 'kg', 0.6, 0.5, 380, 'Wholesale'],
    ['INV_CHAAT', 'Chaat Masala', 'Masala', 'kg', 0.8, 0.4, 165, 'Wholesale'],
    ['INV_PAVBHAJI', 'Pav Bhaji Masala', 'Masala', 'kg', 0.7, 0.4, 600, 'Wholesale'],
    ['INV_KKING', 'Kitchen King Masala', 'Masala', 'kg', 0.6, 0.4, 600, 'Wholesale'],
    ['INV_GARAM', 'Garam Masala', 'Masala', 'kg', 0.4, 0.3, 820, 'Wholesale'],
    ['INV_CHILLI', 'Regular Chilli Powder', 'Masala', 'kg', 0.9, 0.4, 260, 'Wholesale'],
    ['INV_TURMERIC', 'Turmeric Powder', 'Masala', 'kg', 0.9, 0.4, 280, 'Wholesale'],
    ['INV_BLKPEP', 'Black Pepper Powder', 'Masala', 'kg', 0.3, 0.2, 1040, 'Confirmed'],
    ['INV_KASHMIRI', 'Kashmiri/Deggi Chilli', 'Masala', 'kg', 0.25, 0.2, 1235, 'Metro'],
    ['INV_CORIANDER_P', 'Coriander Powder', 'Masala', 'kg', 0.5, 0.3, 335.96, 'Metro'],
    ['INV_CUMIN_P', 'Cumin Powder', 'Masala', 'kg', 0.35, 0.3, 599.90, 'Metro'],
    ['INV_FRIES_RAW', 'Frozen Fries', 'Core', 'kg', 5.5, 4.0, 145, 'Working Avg'],
    ['INV_BANTA_BTL', 'Banta / Soda Bottles', 'Beverage', 'pcs', 18, 24, 12, 'Working Avg']
  ];

  var out = rows.map(function(r, i) {
    var rowNum = i + 2;
    return r.concat([
      '=E' + rowNum + '*G' + rowNum,
      '=IF(E' + rowNum + '<=F' + rowNum + ',"LOW STOCK","OK")'
    ]);
  });
  sheet.getRange(2, 1, out.length, headers.length).setValues(out);
  sheet.getRange(2, 7, out.length, 1).setNumberFormat('₹#,##0.00');
  sheet.getRange(2, 9, out.length, 1).setNumberFormat('₹#,##0.00');

  var rule = SpreadsheetApp.newConditionalFormatRule()
    .whenTextEqualTo('LOW STOCK')
    .setBackground(BRAND.LOW_STOCK_BG)
    .setFontColor(BRAND.LOW_STOCK_FG)
    .setRanges([sheet.getRange('J2:J200')])
    .build();
  sheet.setConditionalFormatRules([rule]);
  sheet.autoResizeColumns(1, headers.length);
}

function setupMenuTab_(sheet) {
  if (sheet.getLastRow() > 1) return;
  sheet.clear();
  var headers = ['ID', 'Item Name', 'Category', 'Selling Price (₹ incl. GST)', 'Net Rev (₹ ex-5% GST)', 'Direct COGS (₹)', 'Contribution (₹)', 'Food Cost %', 'Cost Status', 'Best Seller'];
  sheet.appendRow(headers);
  styleHeader_(sheet, headers.length);

  var items = [
    ['BRG_ALOO', 'Mr. Aloo Smash', 'Burgers', 110, 47.00, 'Provisional', 'NO'],
    ['BRG_PANEER', 'Mr. Paneer Makhani', 'Burgers', 140, 54.56, 'Provisional', 'NO'],
    ['BRG_VEGGIE', 'Mr. Veggie Smash', 'Burgers', 140, 53.48, 'Provisional', 'NO'],
    ['BRG_KEEMA', 'Mr. Keema Smash', 'Burgers', 160, 37.02, 'Confirmed', 'YES'],
    ['BRG_CHAAP', 'Mr. Chaap Smash', 'Burgers', 160, 43.24, 'Provisional', 'NO'],
    ['BRG_MUSH', 'Chilli Cheese Mushroom', 'Burgers', 170, 53.00, 'Provisional', 'NO'],
    ['FRK_ALOO', 'Aloo Frankie', 'Frankies', 120, 43.50, 'Estimated', 'NO'],
    ['FRK_PANEER', 'Paneer Makhani Frankie', 'Frankies', 150, 51.00, 'Estimated', 'NO'],
    ['FRK_PIZZA', 'Pizza Punch Frankie', 'Frankies', 160, 50.00, 'Estimated', 'NO'],
    ['FRK_KEEMA', 'Keema Frankie', 'Frankies', 170, 35.00, 'Estimated', 'NO'],
    ['FRK_CHAAP', 'Chaap Frankie', 'Frankies', 170, 40.50, 'Estimated', 'YES'],
    ['FRK_MUSH', 'Chilli Cheese Mush Frankie', 'Frankies', 180, 49.50, 'Estimated', 'NO'],
    ['SND_PIZZA', 'Pizza Punch Sandwich', 'Sandwiches', 180, 62.00, 'Estimated', 'NO'],
    ['SND_CHEESE', 'Grilled Cheese Sandwich', 'Sandwiches', 180, 56.00, 'Estimated', 'NO'],
    ['SND_PANEER', 'Makhani Paneer Sandwich', 'Sandwiches', 200, 66.00, 'Estimated', 'NO'],
    ['SND_MUSH', 'Chilli Cheese Mush Sandwich', 'Sandwiches', 210, 68.00, 'Estimated', 'NO'],
    ['FRS_SALT', 'Salted Fries', 'Fries', 110, 32.00, 'Estimated', 'NO'],
    ['FRS_PERI', 'Peri Peri Fries', 'Fries', 120, 36.00, 'Estimated', 'NO'],
    ['FRS_CHEESE', 'Cheesy Overloaded Fries', 'Fries', 150, 49.00, 'Estimated', 'NO'],
    ['SDS_BITES', 'Cheesy Potato Bites (12 pcs)', 'Sides', 120, 42.00, 'Estimated', 'NO'],
    ['SDS_NACHOS', 'Cheese Loaded Nachos', 'Sides', 130, 44.00, 'Estimated', 'NO'],
    ['SDS_CORN', 'Cheese Corn Balls (6 pcs)', 'Sides', 140, 48.00, 'Estimated', 'NO'],
    ['SDS_SOYA', 'Soya Popcorn', 'Sides', 150, 40.00, 'Estimated', 'NO'],
    ['DRK_BANTA', 'Nimbu Masala Banta', 'Drinks', 70, 18.00, 'Estimated', 'NO'],
    ['DRK_VIRGIN', 'Virgin Mojito', 'Drinks', 100, 22.00, 'Estimated', 'NO'],
    ['DRK_GUAVA', 'Red Chilli Guava Mojito', 'Drinks', 100, 25.00, 'Estimated', 'NO'],
    ['DRK_MELON', 'Watermelon Mojito', 'Drinks', 100, 24.00, 'Estimated', 'NO'],
    ['MEL_ALOO_B', 'Aloo Smash Burger Meal', 'Meals', 300, 103.00, 'Estimated', 'NO'],
    ['MEL_ALOO_F', 'Aloo Frankie Meal', 'Meals', 310, 99.50, 'Estimated', 'NO'],
    ['MEL_PANEER_B', 'Paneer Makhani Burger Meal', 'Meals', 330, 110.56, 'Estimated', 'NO'],
    ['MEL_PANEER_F', 'Paneer Makhani Frankie Meal', 'Meals', 340, 107.00, 'Estimated', 'NO'],
    ['MEL_KEEMA_B', 'Keema Smash Burger Meal', 'Meals', 350, 93.02, 'Estimated', 'YES'],
    ['MEL_KEEMA_F', 'Keema Frankie Meal', 'Meals', 360, 91.00, 'Estimated', 'NO']
  ];

  var out = items.map(function(m, i) {
    var r = i + 2;
    return [m[0], m[1], m[2], m[3], '=D' + r + '/1.05', m[4], '=E' + r + '-F' + r, '=IF(E' + r + '>0,F' + r + '/E' + r + ',0)', m[5], m[6]];
  });
  sheet.getRange(2, 1, out.length, headers.length).setValues(out);
  sheet.getRange(2, 4, out.length, 4).setNumberFormat('₹#,##0.00');
  sheet.getRange(2, 8, out.length, 1).setNumberFormat('0.0%');
  sheet.autoResizeColumns(1, headers.length);
}

function setupSalesTab_(sheet) {
  if (sheet.getLastRow() >= 1) return;
  var headers = ['Order ID', 'Timestamp', 'Date', 'Month', 'Summary', 'Items JSON', 'Total Qty', 'Gross (₹)', 'GST (₹)', 'Net Rev (₹)', 'COGS (₹)', 'Net Profit (₹)', 'Payment Mode', 'Customer', 'Note', 'Status'];
  sheet.appendRow(headers);
  styleHeader_(sheet, headers.length);

  var servedRule = SpreadsheetApp.newConditionalFormatRule()
    .whenTextEqualTo('SERVED')
    .setBackground(BRAND.SERVED_BG)
    .setFontColor(BRAND.SERVED_FG)
    .setRanges([sheet.getRange('P2:P2000')])
    .build();
  var pendingRule = SpreadsheetApp.newConditionalFormatRule()
    .whenTextEqualTo('PENDING')
    .setBackground(BRAND.ACCENT_BG)
    .setFontColor('#14120F')
    .setRanges([sheet.getRange('P2:P2000')])
    .build();
  sheet.setConditionalFormatRules([servedRule, pendingRule]);
  sheet.autoResizeColumns(1, headers.length);
}

function setupExpensesTab_(sheet) {
  if (sheet.getLastRow() > 1) return;
  var headers = ['Expense ID', 'Timestamp', 'Date', 'Month', 'Category', 'Description', 'Paid By', 'Amount (₹)', 'Linked Inv ID', 'Restock Qty'];
  sheet.appendRow(headers);
  styleHeader_(sheet, headers.length);

  var seed = [
    ['HIST_N30_1', '2026-11-30', '2026-11-30', '2026-11', 'Chef', 'Vijay Salary (November)', 'Aakash', 27500, '', ''],
    ['HIST_N30_2', '2026-11-30', '2026-11-30', '2026-11', 'Chef', 'Manoj Salary (November)', 'Aakash', 5850, '', ''],
    ['HIST_D14_2', '2026-12-14', '2026-12-14', '2026-12', 'Kitchen', 'Lucky Marketing, Metro Mall, BlinkIT', 'Aakash', 20353, '', ''],
    ['HIST_D15_2', '2026-12-15', '2026-12-15', '2026-12', 'Business', 'Police monthly', 'Aakash', 2500, '', ''],
    ['HIST_D16_2', '2026-12-16', '2026-12-16', '2026-12', 'Kitchen', 'Plenum Printout new & Misc', 'Aakash', 3746, '', ''],
    ['HIST_D17_1', '2026-12-17', '2026-12-17', '2026-12', 'Chef', 'Advance to Vijay and Manoj', 'Aakash', 3000, '', '']
  ];
  sheet.getRange(2, 1, seed.length, headers.length).setValues(seed);
  sheet.getRange(2, 8, seed.length, 1).setNumberFormat('₹#,##0.00');
  sheet.autoResizeColumns(1, headers.length);
}

function setupHistoryTab_(sheet) {
  sheet.clear();
  var headers = ['Month Key', 'Label', 'Base Items', 'Base Customers', 'Base Sales (₹)', 'Base Expenses (₹)', 'Live App Sales (₹)', 'Live App Expenses (₹)', 'Total Sales (₹)', 'Total Expenses (₹)', 'Net Balance (₹)'];
  sheet.appendRow(headers);
  styleHeader_(sheet, headers.length);

  var rows = [
    ['2026-09', 'Sept (Capital)', 0, 0, 800000, 650000],
    ['2026-10', 'Oct 2026', 1684, 949, 202705, 199796],
    ['2026-11', 'Nov 2026', 1083, 681, 130761, 260427],
    ['2026-12', 'Dec 2026', 479, 271, 66520, 127690]
  ];
  var out = rows.map(function(x, i) {
    var r = i + 2;
    return x.concat([
      '=SUMIF(Sales_Orders!D:D,A' + r + ',Sales_Orders!H:H)',
      '=SUMIF(Expenses_Salary!D:D,A' + r + ',Expenses_Salary!H:H)',
      '=E' + r + '+G' + r,
      '=F' + r + '+H' + r,
      '=I' + r + '-J' + r
    ]);
  });
  sheet.getRange(2, 1, out.length, headers.length).setValues(out);
  sheet.getRange(2, 5, out.length, 7).setNumberFormat('₹#,##0');
  sheet.autoResizeColumns(1, headers.length);
}

function setupDashboardTab_(sheet) {
  sheet.clear();
  sheet.getCharts().forEach(function(c) { sheet.removeChart(c); });

  sheet.getRange('A1:G1').merge()
    .setValue('SMASHING BURGERS — LIVE COMMAND DASHBOARD')
    .setBackground(BRAND.HEADER_BG)
    .setFontColor(BRAND.HEADER_FG)
    .setFontSize(14)
    .setFontWeight('bold');

  var kpis = [
    ['Today Sales (₹)', '=SUMIF(Sales_Orders!C:C,TEXT(TODAY(),"yyyy-mm-dd"),Sales_Orders!H:H)'],
    ['Today Net Profit (₹)', '=SUMIF(Sales_Orders!C:C,TEXT(TODAY(),"yyyy-mm-dd"),Sales_Orders!L:L)'],
    ['Pending Kitchen Orders', '=COUNTIF(Sales_Orders!P:P,"PENDING")'],
    ['Total Ops Sales (₹)', '=SUM(Historical_Summary!I3:I5)'],
    ['Low Stock Alerts', '=COUNTIF(Inventory!J2:J200,"LOW STOCK")']
  ];
  for (var i = 0; i < kpis.length; i++) {
    var col = i + 1;
    sheet.getRange(3, col).setValue(kpis[i][0]).setBackground(BRAND.ACCENT_BG).setFontWeight('bold');
    sheet.getRange(4, col).setFormula(kpis[i][1]).setFontSize(13).setFontWeight('bold')
      .setNumberFormat((i === 2 || i === 4) ? '0' : '₹#,##0');
  }

  sheet.getRange('A6:D6').setValues([['Month', 'Revenue', 'Expenses', 'Net Profit']])
    .setBackground(BRAND.HEADER_BG).setFontColor(BRAND.HEADER_FG).setFontWeight('bold');
  sheet.getRange('A7:D9').setValues([
    ['=Historical_Summary!B3', '=Historical_Summary!I3', '=Historical_Summary!J3', '=Historical_Summary!K3'],
    ['=Historical_Summary!B4', '=Historical_Summary!I4', '=Historical_Summary!J4', '=Historical_Summary!K4'],
    ['=Historical_Summary!B5', '=Historical_Summary!I5', '=Historical_Summary!J5', '=Historical_Summary!K5']
  ]);
  sheet.getRange('B7:D9').setNumberFormat('₹#,##0');

  sheet.getRange('F6:G6').setValues([['Low Stock Item', 'Current Qty']])
    .setBackground(BRAND.LOW_STOCK_BG).setFontColor(BRAND.LOW_STOCK_FG).setFontWeight('bold');
  sheet.getRange('F7').setFormula('=IFERROR(FILTER({Inventory!B2:B200,Inventory!E2:E200},Inventory!J2:J200="LOW STOCK"),{"All Stock Healthy",""})');

  sheet.getRange('A12:B12').setValues([['Top Sold Menu Orders', 'Revenue (₹)']])
    .setBackground(BRAND.HEADER_BG).setFontColor(BRAND.HEADER_FG).setFontWeight('bold');
  sheet.getRange('A13').setFormula('=IFERROR(QUERY(Sales_Orders!E2:H,"select E, sum(H) where E is not null group by E order by sum(H) desc limit 6 label E \'\', sum(H) \'\'",0),{"Place orders in app",""})');

  sheet.insertChart(sheet.newChart()
    .setChartType(Charts.ChartType.COLUMN)
    .addRange(sheet.getRange('A6:C9'))
    .setPosition(15, 1, 0, 0)
    .setOption('title', 'Monthly Revenue vs Expenses (Oct–Dec 2026)')
    .setOption('colors', ['#146C34', '#B91C1C'])
    .setOption('width', 520)
    .setOption('height', 300)
    .build());

  sheet.insertChart(sheet.newChart()
    .setChartType(Charts.ChartType.BAR)
    .addRange(sheet.getRange('A6:A9'))
    .addRange(sheet.getRange('D6:D9'))
    .setPosition(15, 6, 0, 0)
    .setOption('title', 'Monthly Net Balance (₹)')
    .setOption('colors', ['#FFC107'])
    .setOption('width', 420)
    .setOption('height', 300)
    .build());

  sheet.autoResizeColumns(1, 7);
}

// ==========================================
// REST API ENDPOINTS (doGet / doPost)
// ==========================================

function doGet(e) {
  try {
    var action = (e && e.parameter && e.parameter.action) ? e.parameter.action : 'all';
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    if (action === 'ping') {
      return jsonOut_({ ok: true, message: 'Connected to ' + ss.getName(), timestamp: new Date().toISOString() });
    }
    return jsonOut_({
      ok: true,
      spreadsheet: ss.getName(),
      timestamp: new Date().toISOString(),
      inventory: readInventory_(ss),
      menu: readMenu_(ss)
    });
  } catch (err) {
    return jsonOut_({ ok: false, error: err.message });
  }
}

function doPost(e) {
  var lock = LockService.getScriptLock();
  lock.waitLock(10000);
  try {
    var raw = (e && e.postData && e.postData.contents) ? e.postData.contents : '{}';
    var payload = JSON.parse(raw);
    var action = payload.action || '';
    var ss = SpreadsheetApp.getActiveSpreadsheet();

    if (action === 'ping') {
      return jsonOut_({ ok: true, message: 'Connected to ' + ss.getName() });
    }

    if (action === 'record_sale') {
      var salesSheet = getOrCreateSheet_(ss, TABS.SALES);
      salesSheet.appendRow(orderRow_(payload.order));
      if (payload.deductions) applyInventoryDelta_(ss, payload.deductions, -1, null);
      return jsonOut_({ ok: true, action: action, orderId: payload.order.orderId });
    }

    if (action === 'update_order') {
      var sSheet = getOrCreateSheet_(ss, TABS.SALES);
      var ord = payload.order;
      var rowIdx = findRowById_(sSheet, ord.orderId);
      var newRow = orderRow_(ord);
      if (rowIdx > 0) {
        sSheet.getRange(rowIdx, 1, 1, newRow.length).setValues([newRow]);
      } else {
        sSheet.appendRow(newRow);
      }
      if (payload.oldDeductions) applyInventoryDelta_(ss, payload.oldDeductions, +1, null);
      if (payload.newDeductions) applyInventoryDelta_(ss, payload.newDeductions, -1, null);
      return jsonOut_({ ok: true, action: action, orderId: ord.orderId });
    }

    if (action === 'update_order_status') {
      var stSheet = getOrCreateSheet_(ss, TABS.SALES);
      var stRow = findRowById_(stSheet, payload.orderId);
      if (stRow > 0) {
        stSheet.getRange(stRow, 16).setValue(payload.orderStatus || 'SERVED');
      }
      return jsonOut_({ ok: true, action: action, orderId: payload.orderId, status: payload.orderStatus });
    }

    if (action === 'delete_order') {
      var dSheet = getOrCreateSheet_(ss, TABS.SALES);
      var dRow = findRowById_(dSheet, payload.orderId);
      if (dRow > 0) {
        dSheet.deleteRow(dRow);
      }
      if (payload.restoreDeductions) applyInventoryDelta_(ss, payload.restoreDeductions, +1, null);
      return jsonOut_({ ok: true, action: action, orderId: payload.orderId });
    }

    if (action === 'record_restock') {
      var expSheet = getOrCreateSheet_(ss, TABS.EXPENSES);
      var ex = payload.expense;
      expSheet.appendRow([
        ex.expenseId, new Date(ex.timestampMs).toISOString(), ex.dateIso, ex.monthKey,
        ex.category, ex.description, ex.paidBy, ex.amount, ex.linkedInventoryId || '', ex.restockQty || ''
      ]);
      if (ex.linkedInventoryId && ex.restockQty > 0) {
        var delta = {}; delta[ex.linkedInventoryId] = Number(ex.restockQty);
        applyInventoryDelta_(ss, delta, +1, { id: ex.linkedInventoryId, unitCost: Number(ex.amount) / Number(ex.restockQty) });
      }
      return jsonOut_({ ok: true, action: action, expenseId: ex.expenseId });
    }

    if (action === 'record_expense') {
      var eSheet = getOrCreateSheet_(ss, TABS.EXPENSES);
      var x = payload.expense;
      eSheet.appendRow([
        x.expenseId, new Date(x.timestampMs).toISOString(), x.dateIso, x.monthKey,
        x.category, x.description, x.paidBy, x.amount, '', ''
      ]);
      return jsonOut_({ ok: true, action: action, expenseId: x.expenseId });
    }

    if (action === 'upsert_menu_item') {
      var mSheet = getOrCreateSheet_(ss, TABS.MENU);
      var m = payload.item;
      var mRow = findRowById_(mSheet, m.id);
      if (mRow > 0) {
        mSheet.getRange(mRow, 2).setValue(m.name);
        mSheet.getRange(mRow, 3).setValue(m.category);
        mSheet.getRange(mRow, 4).setValue(m.sellingPrice);
        mSheet.getRange(mRow, 6).setValue(m.cogs);
        mSheet.getRange(mRow, 9).setValue(m.costStatus || 'Confirmed');
      } else {
        var r = mSheet.getLastRow() + 1;
        mSheet.appendRow([m.id, m.name, m.category, m.sellingPrice, '=D' + r + '/1.05', m.cogs, '=E' + r + '-F' + r, '=IF(E' + r + '>0,F' + r + '/E' + r + ',0)', m.costStatus || 'Confirmed', m.isBestSeller ? 'YES' : 'NO']);
      }
      return jsonOut_({ ok: true, action: action, id: m.id });
    }

    if (action === 'upsert_inventory') {
      var iSheet = getOrCreateSheet_(ss, TABS.INVENTORY);
      var inv = payload.item;
      var iRow = findRowById_(iSheet, inv.id);
      if (iRow > 0) {
        iSheet.getRange(iRow, 2, 1, 7).setValues([[inv.name, inv.category, inv.unit, inv.currentStock, inv.reorderLevel, inv.unitCost, inv.pricingSource]]);
      } else {
        var nr = iSheet.getLastRow() + 1;
        iSheet.appendRow([inv.id, inv.name, inv.category, inv.unit, inv.currentStock, inv.reorderLevel, inv.unitCost, inv.pricingSource, '=E' + nr + '*G' + nr, '=IF(E' + nr + '<=F' + nr + ',"LOW STOCK","OK")']);
      }
      return jsonOut_({ ok: true, action: action, id: inv.id });
    }

    return jsonOut_({ ok: false, error: 'Unknown action: ' + action });
  } catch (err) {
    return jsonOut_({ ok: false, error: err.message });
  } finally {
    lock.releaseLock();
  }
}

function orderRow_(d) {
  return [
    d.orderId,
    new Date(d.timestampMs).toISOString(),
    d.dateIso,
    d.monthKey,
    d.summaryText,
    d.itemsJson,
    d.totalQty,
    d.grossAmount,
    d.gstAmount,
    d.netRevenue,
    d.totalCogs,
    d.netProfit,
    d.paymentMode,
    d.customerName || '',
    d.note || '',
    d.orderStatus || 'PENDING'
  ];
}

function findRowById_(sheet, id) {
  var vals = sheet.getDataRange().getValues();
  for (var i = 1; i < vals.length; i++) {
    if (String(vals[i][0]) === String(id)) return i + 1;
  }
  return -1;
}

function applyInventoryDelta_(ss, deltas, sign, costUpdate) {
  var sheet = getOrCreateSheet_(ss, TABS.INVENTORY);
  var values = sheet.getDataRange().getValues();
  for (var i = 1; i < values.length; i++) {
    var id = String(values[i][0]);
    if (deltas.hasOwnProperty(id)) {
      var current = Number(values[i][4]) || 0;
      var next = Math.max(0, current + sign * Number(deltas[id]));
      sheet.getRange(i + 1, 5).setValue(Math.round(next * 1000) / 1000);
      if (costUpdate && costUpdate.id === id && costUpdate.unitCost > 0) {
        sheet.getRange(i + 1, 7).setValue(Math.round(costUpdate.unitCost * 100) / 100);
      }
    }
  }
}

function readInventory_(ss) {
  var sheet = ss.getSheetByName(TABS.INVENTORY);
  if (!sheet || sheet.getLastRow() < 2) return [];
  var vals = sheet.getRange(2, 1, sheet.getLastRow() - 1, 8).getValues();
  return vals.filter(function(r) { return r[0]; }).map(function(r) {
    return {
      id: String(r[0]), name: String(r[1]), category: String(r[2]), unit: String(r[3]),
      currentStock: Number(r[4]) || 0, reorderLevel: Number(r[5]) || 0,
      unitCost: Number(r[6]) || 0, pricingSource: String(r[7] || 'Confirmed')
    };
  });
}

function readMenu_(ss) {
  var sheet = ss.getSheetByName(TABS.MENU);
  if (!sheet || sheet.getLastRow() < 2) return [];
  var vals = sheet.getRange(2, 1, sheet.getLastRow() - 1, 10).getValues();
  return vals.filter(function(r) { return r[0]; }).map(function(r) {
    return {
      id: String(r[0]), name: String(r[1]), category: String(r[2]),
      sellingPrice: Number(r[3]) || 0, cogs: Number(r[5]) || 0,
      costStatus: String(r[8] || 'Provisional'), isBestSeller: String(r[9]).toUpperCase() === 'YES'
    };
  });
}

function jsonOut_(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}
