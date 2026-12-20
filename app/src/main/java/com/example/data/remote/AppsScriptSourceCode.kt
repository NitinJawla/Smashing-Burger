package com.example.data.remote

object AppsScriptSourceCode {
    val CODE_GS: String = """
/**
 * SMASHING BURGERS — Automated Google Sheets Backend & Dashboard (Code.gs)
 * -------------------------------------------------------------------------
 * 1. Open a new Google Sheet → Extensions → Apps Script
 * 2. Paste this entire file into Code.gs and Save
 * 3. Select `setupSmashingBurgersSheet` and click Run (grant permissions)
 * 4. Deploy → New deployment → Web app
 *    - Execute as: Me
 *    - Who has access: Anyone
 * 5. Copy the Web App URL and paste it in Smashing Ops → Settings.
 */

var TABS = {
  INVENTORY: 'Inventory',
  MENU: 'Menu_Recipes',
  SALES: 'Sales_Orders',
  EXPENSES: 'Expenses_Salary',
  HISTORY: 'Historical_Summary',
  DASHBOARD: 'Dashboard'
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
}

function getOrCreateSheet_(ss, name) {
  return ss.getSheetByName(name) || ss.insertSheet(name);
}

function styleHeader_(sheet, numCols) {
  sheet.getRange(1, 1, 1, numCols)
    .setBackground('#171512').setFontColor('#F5C400').setFontWeight('bold');
  sheet.setFrozenRows(1);
}

function setupInventoryTab_(sheet) {
  if (sheet.getLastRow() > 1) return;
  sheet.clear();
  var h = ['ID','Item Name','Category','Unit','Current Stock','Reorder Level','Unit Cost (₹)','Pricing Source','Stock Value (₹)','Status'];
  sheet.appendRow(h); styleHeader_(sheet, h.length);
  var rows = [
    ['INV_BUN','Burger Bun','Assembly','pcs',42,50,10,'Confirmed'],
    ['INV_TORTILLA','Tortilla Wrap','Assembly','pcs',36,30,12,'Working Avg'],
    ['INV_PACK','Burger Packaging Box','Packaging','pcs',55,60,5,'Confirmed'],
    ['INV_LETTUCE','Lettuce (per burger)','Assembly','srv',48,35,2,'Confirmed'],
    ['INV_SAUCE','Assembly Sauces','Assembly','srv',65,40,5,'Confirmed'],
    ['INV_LIQ_CHEESE','Liquid Cheese','Assembly','kg',2.4,2.0,190,'Confirmed'],
    ['INV_PANEER','Paneer','Core','kg',1.8,2.5,360,'Confirmed'],
    ['INV_KEEMA','Dry Soya Keema','Core','kg',4.5,2.0,120,'Confirmed'],
    ['INV_CHAAP','Soya Chaap','Core','kg',3.2,2.5,100,'Confirmed'],
    ['INV_POTATO','Potato','Vegetable','kg',9.0,6.0,22,'Working Avg'],
    ['INV_MUSHROOM','Mushroom (Packet)','Vegetable','pack',3.0,5.0,45,'Working Avg'],
    ['INV_PERI','Peri Peri Masala','Masala','kg',0.6,0.5,380,'Wholesale'],
    ['INV_FRIES_RAW','Frozen Fries','Core','kg',5.5,4.0,145,'Working Avg'],
    ['INV_BANTA_BTL','Banta / Soda Bottles','Beverage','pcs',18,24,12,'Working Avg']
  ];
  var out = rows.map(function(r,i){var n=i+2;return r.concat(['=E'+n+'*G'+n,'=IF(E'+n+'<=F'+n+',"LOW STOCK","OK")']);});
  sheet.getRange(2,1,out.length,h.length).setValues(out);
}

function setupMenuTab_(sheet) {
  if (sheet.getLastRow() > 1) return;
  sheet.clear();
  var h = ['ID','Item Name','Category','Selling Price (₹)','Net Rev (ex-GST)','Direct COGS (₹)','Contribution (₹)','Food Cost %','Cost Status','Best Seller'];
  sheet.appendRow(h); styleHeader_(sheet, h.length);
  var items = [
    ['BRG_ALOO','Mr. Aloo Smash','Burgers',110,47.00,'Provisional','NO'],
    ['BRG_PANEER','Mr. Paneer Makhani','Burgers',140,54.56,'Provisional','NO'],
    ['BRG_VEGGIE','Mr. Veggie Smash','Burgers',140,53.48,'Provisional','NO'],
    ['BRG_KEEMA','Mr. Keema Smash','Burgers',160,37.02,'Confirmed','YES'],
    ['BRG_CHAAP','Mr. Chaap Smash','Burgers',160,43.24,'Provisional','NO'],
    ['BRG_MUSH','Chilli Cheese Mushroom','Burgers',170,53.00,'Provisional','NO'],
    ['FRK_CHAAP','Chaap Frankie','Frankies',170,40.50,'Estimated','YES']
  ];
  var out = items.map(function(m,i){var r=i+2;return [m[0],m[1],m[2],m[3],'=D'+r+'/1.05',m[4],'=E'+r+'-F'+r,'=IF(E'+r+'>0,F'+r+'/E'+r+',0)',m[5],m[6]];});
  sheet.getRange(2,1,out.length,h.length).setValues(out);
}

function setupSalesTab_(sheet) {
  if (sheet.getLastRow() >= 1) return;
  var h = ['Order ID','Timestamp','Date','Month','Summary','Items JSON','Total Qty','Gross (₹)','GST (₹)','Net Rev (₹)','COGS (₹)','Net Profit (₹)','Payment Mode','Customer','Note'];
  sheet.appendRow(h); styleHeader_(sheet, h.length);
}

function setupExpensesTab_(sheet) {
  if (sheet.getLastRow() >= 1) return;
  var h = ['Expense ID','Timestamp','Date','Month','Category','Description','Paid By','Amount (₹)','Linked Inv ID','Restock Qty'];
  sheet.appendRow(h); styleHeader_(sheet, h.length);
}

function setupHistoryTab_(sheet) {
  sheet.clear();
  var h = ['Month Key','Label','Base Items','Base Customers','Base Sales','Base Expenses','App Sales','App Expenses','Total Sales','Total Expenses','Net Balance'];
  sheet.appendRow(h); styleHeader_(sheet, h.length);
  var rows = [['2026-09','Sept (Capital)',0,0,800000,650000],['2026-10','Oct 2026',1684,949,202705,199796],['2026-11','Nov 2026',1083,681,130761,260427],['2026-12','Dec 2026',479,271,66520,127690]];
  var out = rows.map(function(x,i){var r=i+2;return x.concat(['=SUMIF(Sales_Orders!D:D,A'+r+',Sales_Orders!H:H)','=SUMIF(Expenses_Salary!D:D,A'+r+',Expenses_Salary!H:H)','=E'+r+'+G'+r,'=F'+r+'+H'+r,'=I'+r+'-J'+r]);});
  sheet.getRange(2,1,out.length,h.length).setValues(out);
}

function setupDashboardTab_(sheet) {
  sheet.clear();
  sheet.getCharts().forEach(function(c){sheet.removeChart(c);});
  sheet.getRange('A1:G1').merge().setValue('SMASHING BURGERS — LIVE COMMAND DASHBOARD').setBackground('#171512').setFontColor('#F5C400').setFontWeight('bold');
  sheet.getRange('A6:D9').setValues([['Month','Revenue','Expenses','Net Profit'],['=Historical_Summary!B3','=Historical_Summary!I3','=Historical_Summary!J3','=Historical_Summary!K3'],['=Historical_Summary!B4','=Historical_Summary!I4','=Historical_Summary!J4','=Historical_Summary!K4'],['=Historical_Summary!B5','=Historical_Summary!I5','=Historical_Summary!J5','=Historical_Summary!K5']]);
  sheet.insertChart(sheet.newChart().setChartType(Charts.ChartType.COLUMN).addRange(sheet.getRange('A6:C9')).setPosition(11,1,0,0).setOption('title','Revenue vs Expenses').setOption('colors',['#15803D','#DC2626']).build());
  sheet.insertChart(sheet.newChart().setChartType(Charts.ChartType.BAR).addRange(sheet.getRange('A6:A9')).addRange(sheet.getRange('D6:D9')).setPosition(11,6,0,0).setOption('title','Net Profit (₹)').setOption('colors',['#F5C400']).build());
}

function doGet(e) {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  if (e && e.parameter && e.parameter.action === 'ping') {
    return jsonOut_({ok:true, message:'Connected to ' + ss.getName()});
  }
  return jsonOut_({ok:true, spreadsheet:ss.getName(), inventory:readInv_(ss), menu:readMenu_(ss)});
}

function doPost(e) {
  var lock = LockService.getScriptLock(); lock.waitLock(10000);
  try {
    var p = JSON.parse(e.postData.contents || '{}');
    var ss = SpreadsheetApp.getActiveSpreadsheet();
    if (p.action === 'ping') return jsonOut_({ok:true, message:'Connected to ' + ss.getName()});
    if (p.action === 'record_sale') {
      var d = p.order;
      getOrCreateSheet_(ss,TABS.SALES).appendRow([d.orderId,new Date(d.timestampMs).toISOString(),d.dateIso,d.monthKey,d.summaryText,d.itemsJson,d.totalQty,d.grossAmount,d.gstAmount,d.netRevenue,d.totalCogs,d.netProfit,d.paymentMode,d.customerName||'',d.note||'']);
      if (p.deductions) applyDelta_(ss,p.deductions,-1,null);
      return jsonOut_({ok:true, action:'record_sale'});
    }
    if (p.action === 'record_restock') {
      var ex = p.expense;
      getOrCreateSheet_(ss,TABS.EXPENSES).appendRow([ex.expenseId,new Date(ex.timestampMs).toISOString(),ex.dateIso,ex.monthKey,ex.category,ex.description,ex.paidBy,ex.amount,ex.linkedInventoryId||'',ex.restockQty||'']);
      if (ex.linkedInventoryId && ex.restockQty > 0) {
        var dl = {}; dl[ex.linkedInventoryId] = Number(ex.restockQty);
        applyDelta_(ss,dl,1,{id:ex.linkedInventoryId,unitCost:ex.amount/ex.restockQty});
      }
      return jsonOut_({ok:true, action:'record_restock'});
    }
    if (p.action === 'record_expense') {
      var x = p.expense;
      getOrCreateSheet_(ss,TABS.EXPENSES).appendRow([x.expenseId,new Date(x.timestampMs).toISOString(),x.dateIso,x.monthKey,x.category,x.description,x.paidBy,x.amount,'','']);
      return jsonOut_({ok:true, action:'record_expense'});
    }
    if (p.action === 'upsert_menu_item') {
      var m = p.item, ms = getOrCreateSheet_(ss,TABS.MENU), vals = ms.getDataRange().getValues();
      var row = -1; for (var i=1;i<vals.length;i++) if (String(vals[i][0])===String(m.id)) {row=i+1;break;}
      if (row>0) { ms.getRange(row,4).setValue(m.sellingPrice); ms.getRange(row,6).setValue(m.cogs); }
      return jsonOut_({ok:true, action:'upsert_menu_item'});
    }
    return jsonOut_({ok:false, error:'Unknown action'});
  } catch (err) { return jsonOut_({ok:false, error:err.message}); }
  finally { lock.releaseLock(); }
}

function applyDelta_(ss, deltas, sign, costUpdate) {
  var sh = getOrCreateSheet_(ss,TABS.INVENTORY), v = sh.getDataRange().getValues();
  for (var i=1;i<v.length;i++) {
    var id = String(v[i][0]);
    if (deltas.hasOwnProperty(id)) {
      sh.getRange(i+1,5).setValue(Math.max(0,(Number(v[i][4])||0)+sign*Number(deltas[id])));
      if (costUpdate && costUpdate.id===id) sh.getRange(i+1,7).setValue(Math.round(costUpdate.unitCost*100)/100);
    }
  }
}

function readInv_(ss) {
  var sh = ss.getSheetByName(TABS.INVENTORY); if (!sh||sh.getLastRow()<2) return [];
  return sh.getRange(2,1,sh.getLastRow()-1,8).getValues().filter(function(r){return r[0];}).map(function(r){
    return {id:String(r[0]),name:String(r[1]),category:String(r[2]),unit:String(r[3]),currentStock:Number(r[4])||0,reorderLevel:Number(r[5])||0,unitCost:Number(r[6])||0,pricingSource:String(r[7]||'Confirmed')};
  });
}

function readMenu_(ss) {
  var sh = ss.getSheetByName(TABS.MENU); if (!sh||sh.getLastRow()<2) return [];
  return sh.getRange(2,1,sh.getLastRow()-1,10).getValues().filter(function(r){return r[0];}).map(function(r){
    return {id:String(r[0]),name:String(r[1]),category:String(r[2]),sellingPrice:Number(r[3])||0,cogs:Number(r[5])||0,costStatus:String(r[8]||'Provisional'),isBestSeller:String(r[9]).toUpperCase()==='YES'};
  });
}

function jsonOut_(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj)).setMimeType(ContentService.MimeType.JSON);
}
""".trimIndent()
}
