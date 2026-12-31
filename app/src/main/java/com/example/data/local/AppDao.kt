package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

    @Update
    suspend fun updateMenuItem(item: MenuItemEntity)

    @Query("DELETE FROM menu_items WHERE id = :id")
    suspend fun deleteMenuItem(id: String)

    @Query("DELETE FROM menu_items WHERE id IN (:ids)")
    suspend fun deleteMenuItemsByIds(ids: List<String>)

    @Query("SELECT COUNT(*) FROM menu_items")
    suspend fun countMenuItems(): Int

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

    // Sales Orders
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

    @Query("UPDATE sales_orders SET orderStatus = :orderStatus, paymentMode = :paymentMode, syncStatus = 'PENDING' WHERE orderId = :orderId")
    suspend fun updateOrderServedWithPayment(orderId: String, orderStatus: String, paymentMode: String)

    @Query("SELECT * FROM sales_orders ORDER BY timestampMs DESC")
    suspend fun getAllSalesOrders(): List<SalesOrderEntity>

    @Query("DELETE FROM sales_orders WHERE orderId = :orderId")
    suspend fun deleteSalesOrder(orderId: String)

    @Query("DELETE FROM sales_orders WHERE orderId IN (:ids)")
    suspend fun deleteSalesOrdersByIds(ids: List<String>)

    // Expenses
    @Query("SELECT * FROM expense_entries ORDER BY timestampMs DESC")
    fun observeExpenses(): Flow<List<ExpenseEntryEntity>>

    @Query("SELECT * FROM expense_entries WHERE syncStatus != 'SYNCED' ORDER BY timestampMs ASC")
    suspend fun getPendingExpenses(): List<ExpenseEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpenses(expenses: List<ExpenseEntryEntity>)

    @Query("UPDATE expense_entries SET syncStatus = :status WHERE expenseId = :expenseId")
    suspend fun updateExpenseSyncStatus(expenseId: String, status: String)

    @Query("SELECT * FROM menu_items WHERE id = :id")
    suspend fun getMenuItemById(id: String): MenuItemEntity?

    @Query("SELECT * FROM employees WHERE id = :id")
    suspend fun getEmployeeById(id: String): EmployeeEntity?

    @Query("SELECT * FROM expense_entries WHERE expenseId = :expenseId")
    suspend fun getExpenseById(expenseId: String): ExpenseEntryEntity?

    @Query("SELECT * FROM expense_entries ORDER BY timestampMs DESC")
    suspend fun getAllExpenses(): List<ExpenseEntryEntity>

    @Query("DELETE FROM expense_entries WHERE expenseId = :expenseId")
    suspend fun deleteExpense(expenseId: String)

    @Query("DELETE FROM expense_entries WHERE expenseId IN (:ids)")
    suspend fun deleteExpensesByIds(ids: List<String>)

    // Durable Background Sync Queue
    @Query("SELECT COUNT(*) FROM pending_sync_ops")
    fun observePendingSyncOpsCount(): Flow<Int>

    @Query("SELECT * FROM pending_sync_ops ORDER BY createdAtMs ASC, id ASC")
    suspend fun getPendingSyncOps(): List<PendingSyncOpEntity>

    @Query("SELECT COUNT(*) FROM pending_sync_ops WHERE entityId = :entityId AND opType IN (:types)")
    suspend fun countPendingOpsForEntity(entityId: String, types: List<String>): Int

    @Query("SELECT DISTINCT entityId FROM pending_sync_ops WHERE opType IN (:types)")
    suspend fun getPendingSyncEntityIds(types: List<String>): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueueSyncOp(op: PendingSyncOpEntity)

    @Query("DELETE FROM pending_sync_ops WHERE id = :id")
    suspend fun deleteSyncOp(id: Long)

    @Query("DELETE FROM pending_sync_ops WHERE entityId = :entityId AND opType IN (:types)")
    suspend fun deleteSyncOpsByEntityAndTypes(entityId: String, types: List<String>)

    @Query("UPDATE pending_sync_ops SET attempts = :attempts, lastError = :lastError WHERE id = :id")
    suspend fun updateSyncOpFailure(id: Long, attempts: Int, lastError: String)

    // Staff Attendance
    @Query("SELECT * FROM attendance_records ORDER BY dateIso DESC, employeeName ASC")
    fun observeAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records WHERE dateIso = :dateIso ORDER BY employeeName ASC")
    fun observeAttendanceForDate(dateIso: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance_records ORDER BY dateIso DESC, employeeName ASC")
    suspend fun getAllAttendance(): List<AttendanceEntity>

    @Query("SELECT * FROM attendance_records WHERE attendanceId = :attendanceId")
    suspend fun getAttendanceById(attendanceId: String): AttendanceEntity?

    @Query("SELECT * FROM attendance_records WHERE syncStatus != 'SYNCED' ORDER BY updatedAtMs ASC")
    suspend fun getPendingAttendance(): List<AttendanceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendance(record: AttendanceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttendances(records: List<AttendanceEntity>)

    @Query("UPDATE attendance_records SET syncStatus = :status WHERE attendanceId = :attendanceId")
    suspend fun updateAttendanceSyncStatus(attendanceId: String, status: String)

    @Query("DELETE FROM attendance_records WHERE attendanceId = :attendanceId")
    suspend fun deleteAttendance(attendanceId: String)

    @Query("DELETE FROM attendance_records WHERE attendanceId IN (:ids)")
    suspend fun deleteAttendancesByIds(ids: List<String>)
}
