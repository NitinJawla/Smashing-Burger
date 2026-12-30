package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.MenuItemEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.GoogleSheetsClient
import com.example.data.repository.CartLine
import com.example.data.repository.SmashingRepository
import com.example.util.EditLockPolicy
import com.example.util.EntryLockedException
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class EditLockPolicyTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var repo: SmashingRepository

    private val twelveHoursMs = EditLockPolicy.LOCK_WINDOW_MS
    private val baseNowMs = 1_750_000_000_000L

    private val sampleBurger = MenuItemEntity(
        id = "B01",
        name = "Classic Smashed Burger",
        category = "Burgers",
        description = "Crispy veg patty",
        sellingPrice = 120.0,
        cogs = 45.0
    )

    private fun makeOrder(
        id: String,
        timestampMs: Long,
        status: String = "SERVED",
        paymentMode: String = "UPI"
    ) = SalesOrderEntity(
        orderId = id,
        timestampMs = timestampMs,
        dateIso = "2026-12-20",
        monthKey = "2026-12",
        itemsJson = "[]",
        summaryText = "1× Classic Smashed Burger",
        totalQty = 1,
        grossAmount = 120.0,
        gstAmount = 5.71,
        netRevenue = 114.29,
        totalCogs = 45.0,
        netProfit = 69.29,
        paymentMode = paymentMode,
        customerName = "Test",
        note = "",
        orderStatus = status,
        syncStatus = "SYNCED"
    )

    private fun makeExpense(
        id: String,
        timestampMs: Long
    ) = ExpenseEntryEntity(
        expenseId = id,
        timestampMs = timestampMs,
        dateIso = "2026-12-20",
        monthKey = "2026-12",
        category = "Kitchen",
        description = "Cheese slices",
        paidBy = "Aakash",
        amount = 450.0,
        syncStatus = "SYNCED"
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = SmashingRepository(
            dao = db.appDao(),
            settingsStore = SettingsDataStore(context),
            sheetsClient = GoogleSheetsClient(),
            isTestingMode = true
        )
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun isCompletedOrder_requiresServedAndNonUnpaidPayment() {
        assertTrue(EditLockPolicy.isCompletedOrder("SERVED", "UPI"))
        assertTrue(EditLockPolicy.isCompletedOrder("SERVED", "Cash"))
        assertFalse(EditLockPolicy.isCompletedOrder("SERVED", "Unpaid"))
        assertFalse(EditLockPolicy.isCompletedOrder("SERVED", "  "))
        assertFalse(EditLockPolicy.isCompletedOrder("PENDING", "UPI"))
        assertFalse(EditLockPolicy.isCompletedOrder("PENDING", "Unpaid"))
    }

    @Test
    fun lockWindowBoundary_locksAtExact12HoursForCompletedOrdersAndExpenses() {
        val justBefore = baseNowMs - (twelveHoursMs - 1L)
        val exactTwelve = baseNowMs - twelveHoursMs

        assertFalse(EditLockPolicy.isOrderLocked(makeOrder("O1", justBefore), baseNowMs))
        assertTrue(EditLockPolicy.isOrderLocked(makeOrder("O2", exactTwelve), baseNowMs))
        assertFalse(EditLockPolicy.isOrderLocked(makeOrder("O3", exactTwelve, status = "PENDING", paymentMode = "Cash"), baseNowMs))
        assertFalse(EditLockPolicy.isOrderLocked(makeOrder("O4", exactTwelve, status = "SERVED", paymentMode = "Unpaid"), baseNowMs))
        assertFalse(EditLockPolicy.isOrderLocked(makeOrder("O5", exactTwelve, status = "SERVED", paymentMode = ""), baseNowMs))

        assertFalse(EditLockPolicy.isExpenseLocked(makeExpense("E1", justBefore), baseNowMs))
        assertTrue(EditLockPolicy.isExpenseLocked(makeExpense("E2", exactTwelve), baseNowMs))
    }

    @Test
    fun effectiveNowMs_appliesServerClockOffset() {
        val deviceNow = 1_750_000_000_000L
        val twoHoursAhead = 2L * 60L * 60L * 1000L
        assertEquals(deviceNow + twoHoursAhead, EditLockPolicy.effectiveNowMs(twoHoursAhead, deviceNow))
        assertEquals(deviceNow - twoHoursAhead, EditLockPolicy.effectiveNowMs(-twoHoursAhead, deviceNow))
        assertEquals(deviceNow, EditLockPolicy.effectiveNowMs(0L, deviceNow))
    }

    @Test
    fun formatRemainingTime_formatsHoursMinutesAndSubMinute() {
        val fiveHoursEighteenMins = (5L * 60L + 18L) * 60_000L
        assertEquals("5h 18m left", EditLockPolicy.formatRemainingTime(fiveHoursEighteenMins))
        assertEquals("42m left", EditLockPolicy.formatRemainingTime(42L * 60_000L))
        assertEquals("< 1m left", EditLockPolicy.formatRemainingTime(30_000L))
        assertEquals("< 1m left", EditLockPolicy.formatRemainingTime(0L))
    }

    @Test
    fun repository_blocksLockedOrderModificationInTestingOrWithoutPassword() = runTest {
        val lockedOrder = makeOrder("SB-LOCKED-1", baseNowMs - twelveHoursMs - 60_000L, status = "SERVED", paymentMode = "Cash")
        db.appDao().insertSalesOrder(lockedOrder)

        var editBlocked = false
        try {
            repo.updateExistingOrder(
                original = lockedOrder,
                newLines = listOf(CartLine(sampleBurger, qty = 2)),
                paymentMode = "Cash",
                customerName = "Updated",
                note = "",
                orderStatus = "SERVED",
                overridePassword = null,
                nowMs = baseNowMs
            )
        } catch (_: EntryLockedException) {
            editBlocked = true
        }
        assertTrue(editBlocked)

        var deleteBlocked = false
        try {
            repo.deleteCancelledOrder(lockedOrder, overridePassword = "any", nowMs = baseNowMs)
        } catch (_: EntryLockedException) {
            deleteBlocked = true
        }
        assertTrue(deleteBlocked)
    }

    @Test
    fun repository_blocksLockedExpenseModificationInTestingOrWithoutPassword() = runTest {
        val lockedExpense = makeExpense("EXP-LOCKED-1", baseNowMs - twelveHoursMs - 10_000L)
        db.appDao().insertExpense(lockedExpense)

        var updateBlocked = false
        try {
            repo.updateExpense(
                original = lockedExpense,
                category = "Kitchen",
                description = "Updated cheese",
                paidBy = "Jatin",
                amount = 500.0,
                dateIso = lockedExpense.dateIso,
                overridePassword = null,
                nowMs = baseNowMs
            )
        } catch (_: EntryLockedException) {
            updateBlocked = true
        }
        assertTrue(updateBlocked)

        var deleteBlocked = false
        try {
            repo.deleteExpense(lockedExpense, overridePassword = "any", nowMs = baseNowMs)
        } catch (_: EntryLockedException) {
            deleteBlocked = true
        }
        assertTrue(deleteBlocked)
    }

    @Test
    fun repository_keepsUnpaidOldOrderMutableWithoutPassword() = runTest {
        val oldUnpaid = makeOrder("SB-OLD-UNPAID", baseNowMs - (24L * 60L * 60L * 1000L), status = "SERVED", paymentMode = "Unpaid")
        db.appDao().insertSalesOrder(oldUnpaid)

        val (status, mode) = repo.updateOrderState(oldUnpaid, "SERVED", "UPI", overridePassword = null, nowMs = baseNowMs)
        assertEquals("SERVED", status)
        assertEquals("UPI", mode)
    }
}
