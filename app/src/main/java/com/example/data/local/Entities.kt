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

@Entity(tableName = "sales_orders")
data class SalesOrderEntity(
    @PrimaryKey val orderId: String,
    val timestampMs: Long,
    val dateIso: String,      // yyyy-MM-dd
    val monthKey: String,     // yyyy-MM
    val itemsJson: String,    // JSON array of sold items with qty, price, cogs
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
) {
    val yearKey: String get() = monthKey.take(4)
}

@Entity(tableName = "expense_entries")
data class ExpenseEntryEntity(
    @PrimaryKey val expenseId: String,
    val timestampMs: Long,
    val dateIso: String,      // yyyy-MM-dd
    val monthKey: String,     // yyyy-MM
    val category: String,     // Kitchen | Business | Chef | Marketing | Rent | Utilities
    val description: String,
    val paidBy: String,       // Jatin | Aakash | Cart Cash
    val amount: Double,
    val syncStatus: String = "PENDING" // PENDING | SYNCED | ERROR
) {
    val yearKey: String get() = monthKey.take(4)
}

@Entity(tableName = "attendance_records")
data class AttendanceEntity(
    @PrimaryKey val attendanceId: String, // ATT_<employeeId>_<yyyy-MM-dd>
    val dateIso: String,                  // yyyy-MM-dd
    val monthKey: String,                 // yyyy-MM
    val employeeId: String,
    val employeeName: String,
    val role: String = "Chef",
    val status: String = "PRESENT",       // PRESENT | ABSENT
    val checkInTime: String = "",         // HH:mm (24h)
    val checkOutTime: String = "",        // HH:mm (24h)
    val totalHours: Double = 0.0,
    val notes: String = "",
    val updatedAtMs: Long = System.currentTimeMillis(),
    val syncStatus: String = "PENDING"    // PENDING | SYNCED | SANDBOX
)

@Entity(tableName = "pending_sync_ops")
data class PendingSyncOpEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val opType: String,     // ORDER_UPSERT | ORDER_STATUS | ORDER_DELETE | EXPENSE_UPSERT | EXPENSE_DELETE | MENU_UPSERT | EMP_UPSERT | EMP_DELETE | ATT_UPSERT | ATT_DELETE
    val entityId: String,
    val monthKey: String = "",
    val payload: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val attempts: Int = 0,
    val lastError: String = ""
)
