package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Menu
    @Query("SELECT * FROM menu_items WHERE active = 1 ORDER BY category, isBestSeller DESC, name")
    fun observeMenuItems(): Flow<List<MenuItemEntity>>

    @Query("SELECT * FROM menu_items ORDER BY category, name")
    suspend fun getAllMenuItems(): List<MenuItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItems(items: List<MenuItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMenuItem(item: MenuItemEntity)

    // Inventory
    @Query("SELECT * FROM inventory_items ORDER BY (currentStock <= reorderLevel) DESC, category, name")
    fun observeInventory(): Flow<List<InventoryItemEntity>>

    @Query("SELECT * FROM inventory_items WHERE id = :id")
    suspend fun getInventoryById(id: String): InventoryItemEntity?

    @Query("SELECT * FROM inventory_items")
    suspend fun getAllInventory(): List<InventoryItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItems(items: List<InventoryItemEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertInventoryItem(item: InventoryItemEntity)

    @Query("UPDATE inventory_items SET currentStock = MAX(0.0, currentStock - :qty) WHERE id = :id")
    suspend fun deductStock(id: String, qty: Double)

    @Query("UPDATE inventory_items SET currentStock = currentStock + :qty WHERE id = :id")
    suspend fun restoreStock(id: String, qty: Double)

    @Query("UPDATE inventory_items SET currentStock = currentStock + :qty, unitCost = :newUnitCost WHERE id = :id")
    suspend fun addStockAndUpdateCost(id: String, qty: Double, newUnitCost: Double)

    // Recipes
    @Query("SELECT * FROM recipe_lines WHERE menuItemId = :menuItemId")
    suspend fun getRecipesForMenuItem(menuItemId: String): List<RecipeLineEntity>

    @Query("SELECT * FROM recipe_lines")
    suspend fun getAllRecipes(): List<RecipeLineEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecipes(lines: List<RecipeLineEntity>)

    // Sales
    @Query("SELECT * FROM sales_orders ORDER BY timestampMs DESC")
    fun observeSalesOrders(): Flow<List<SalesOrderEntity>>

    @Query("SELECT * FROM sales_orders WHERE orderId = :orderId")
    suspend fun getOrderById(orderId: String): SalesOrderEntity?

    @Query("SELECT * FROM sales_orders WHERE syncStatus != 'SYNCED' ORDER BY timestampMs ASC")
    suspend fun getPendingSalesOrders(): List<SalesOrderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesOrder(order: SalesOrderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalesOrders(orders: List<SalesOrderEntity>)

    @Query("UPDATE sales_orders SET syncStatus = :status WHERE orderId = :orderId")
    suspend fun updateSalesSyncStatus(orderId: String, status: String)

    @Query("UPDATE sales_orders SET orderStatus = :orderStatus, syncStatus = 'PENDING' WHERE orderId = :orderId")
    suspend fun updateOrderStatus(orderId: String, orderStatus: String)

    @Query("DELETE FROM sales_orders WHERE orderId = :orderId")
    suspend fun deleteSalesOrder(orderId: String)

    // Expenses
    @Query("SELECT * FROM expense_entries ORDER BY timestampMs DESC")
    fun observeExpenses(): Flow<List<ExpenseEntryEntity>>

    @Query("SELECT * FROM expense_entries WHERE syncStatus != 'SYNCED' AND isHistoricalSeed = 0 ORDER BY timestampMs ASC")
    suspend fun getPendingExpenses(): List<ExpenseEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntryEntity>)

    @Query("UPDATE expense_entries SET syncStatus = :status WHERE expenseId = :expenseId")
    suspend fun updateExpenseSyncStatus(expenseId: String, status: String)

    @Query("DELETE FROM expense_entries WHERE expenseId = :expenseId")
    suspend fun deleteExpense(expenseId: String)

    // Historical Monthly Summary
    @Query("SELECT * FROM monthly_history ORDER BY monthKey ASC")
    fun observeMonthlyHistory(): Flow<List<MonthlyHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMonthlyHistory(rows: List<MonthlyHistoryEntity>)

    // Employees
    @Query("SELECT * FROM employees ORDER BY (status = 'Active') DESC, role, name")
    fun observeEmployees(): Flow<List<EmployeeEntity>>

    @Query("SELECT * FROM employees ORDER BY name")
    suspend fun getAllEmployees(): List<EmployeeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployees(employees: List<EmployeeEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEmployee(employee: EmployeeEntity)

    @Query("DELETE FROM employees WHERE id = :id")
    suspend fun deleteEmployee(id: String)

    @Query("SELECT COUNT(*) FROM employees")
    suspend fun countEmployees(): Int

    // Counts for initial seed check
    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun countMenuItems(): Int

    @Transaction
    suspend fun recordSaleAndDeductInventory(
        order: SalesOrderEntity,
        deductions: Map<String, Double>
    ) {
        insertSalesOrder(order)
        deductions.forEach { (invId, qty) ->
            if (qty > 0.0) deductStock(invId, qty)
        }
    }

    @Transaction
    suspend fun updateOrderAndAdjustInventory(
        updatedOrder: SalesOrderEntity,
        oldDeductions: Map<String, Double>,
        newDeductions: Map<String, Double>
    ) {
        // Restore old recipe quantities then deduct new ones
        oldDeductions.forEach { (invId, qty) ->
            if (qty > 0.0) restoreStock(invId, qty)
        }
        newDeductions.forEach { (invId, qty) ->
            if (qty > 0.0) deductStock(invId, qty)
        }
        insertSalesOrder(updatedOrder)
    }

    @Transaction
    suspend fun deleteOrderAndRestoreInventory(
        orderId: String,
        restoreDeductions: Map<String, Double>
    ) {
        restoreDeductions.forEach { (invId, qty) ->
            if (qty > 0.0) restoreStock(invId, qty)
        }
        deleteSalesOrder(orderId)
    }

    @Transaction
    suspend fun recordRestockAndExpense(
        inventoryId: String,
        qtyAdded: Double,
        totalCost: Double,
        expense: ExpenseEntryEntity
    ) {
        val current = getInventoryById(inventoryId)
        if (current != null && qtyAdded > 0.0) {
            val newUnitCost = totalCost / qtyAdded
            addStockAndUpdateCost(inventoryId, qtyAdded, newUnitCost)
        }
        insertExpense(expense)
    }

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)
}
