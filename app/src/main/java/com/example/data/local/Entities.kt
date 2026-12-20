package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "menu_items")
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val description: String,
    val sellingPrice: Double, // Menu price (incl. 5% GST)
    val cogs: Double,         // Direct making cost per unit
    val isBestSeller: Boolean = false,
    val isNew: Boolean = false,
    val costStatus: String = "Provisional", // Confirmed | Provisional | Estimated
    val note: String = "",
    val active: Boolean = true,
    val totalSoldSeed: Int = 0,
    val imageUri: String = ""
) {
    fun netRevenueExGst(gstInclusive: Boolean, gstRatePercent: Double): Double {
        return if (gstInclusive && gstRatePercent > 0.0) {
            sellingPrice / (1.0 + gstRatePercent / 100.0)
        } else {
            sellingPrice
        }
    }

    fun contribution(gstInclusive: Boolean, gstRatePercent: Double): Double {
        return netRevenueExGst(gstInclusive, gstRatePercent) - cogs
    }

    fun foodCostPercent(gstInclusive: Boolean, gstRatePercent: Double): Double {
        val net = netRevenueExGst(gstInclusive, gstRatePercent)
        return if (net > 0.0) (cogs / net) * 100.0 else 0.0
    }
}

@Entity(tableName = "inventory_items")
data class InventoryItemEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,     // Assembly | Core | Vegetable | Masala | Packaging | Beverage
    val unit: String,         // pcs | kg | L | pack | unit
    val currentStock: Double,
    val reorderLevel: Double,
    val unitCost: Double,
    val pricingSource: String, // Confirmed | Wholesale | Metro | Working Avg
    val imageUri: String = ""
) {
    val isLowStock: Boolean get() = currentStock <= reorderLevel
    val stockValue: Double get() = currentStock * unitCost
}

@Entity(tableName = "employees")
data class EmployeeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val role: String,           // Chef | Helper | Cashier | Partner | Manager
    val phone: String = "",
    val monthlySalary: Double = 0.0,
    val joiningDate: String = "",
    val status: String = "Active", // Active | Inactive
    val notes: String = "",
    val imageUri: String = ""
)

@Entity(tableName = "recipe_lines", primaryKeys = ["menuItemId", "inventoryItemId"])
data class RecipeLineEntity(
    val menuItemId: String,
    val inventoryItemId: String,
    val qtyPerUnit: Double
)

@Entity(tableName = "sales_orders")
data class SalesOrderEntity(
    @PrimaryKey val orderId: String,
    val timestampMs: Long,
    val dateIso: String,      // yyyy-MM-dd
    val monthKey: String,     // yyyy-MM
    val itemsJson: String,    // JSON array of sold items with qty, price, cogs, add-ons
    val summaryText: String,
    val totalQty: Int,
    val grossAmount: Double,  // Customer pays (incl. GST)
    val gstAmount: Double,
    val netRevenue: Double,   // Ex-GST
    val totalCogs: Double,
    val netProfit: Double,    // netRevenue - totalCogs
    val paymentMode: String,  // UPI | Cash | Card | Swiggy/Zomato
    val customerName: String = "",
    val note: String = "",
    val orderStatus: String = "PENDING", // PENDING | SERVED
    val syncStatus: String = "PENDING"   // PENDING | SYNCED | ERROR
)

@Entity(tableName = "expense_entries")
data class ExpenseEntryEntity(
    @PrimaryKey val expenseId: String,
    val timestampMs: Long,
    val dateIso: String,      // yyyy-MM-dd
    val monthKey: String,     // yyyy-MM
    val category: String,     // Kitchen | Business | Chef | Marketing | Rent | Utilities | Restock
    val description: String,
    val paidBy: String,       // Jatin | Aakash | Cart Cash
    val amount: Double,
    val linkedInventoryId: String? = null,
    val restockQty: Double? = null,
    val isHistoricalSeed: Boolean = false,
    val syncStatus: String = "PENDING" // PENDING | SYNCED | ERROR
)

@Entity(tableName = "monthly_history")
data class MonthlyHistoryEntity(
    @PrimaryKey val monthKey: String, // e.g. "2026-09", "2026-10", "2026-11", "2026-12"
    val label: String,
    val totalItemsSold: Int,
    val totalCustomers: Int,
    val baseSales: Double,
    val baseExpenses: Double,
    val isCapitalPeriod: Boolean = false
)
