package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.MenuItemEntity
import com.example.data.local.PendingSyncOpEntity
import com.example.data.local.SettingsDataStore
import com.example.data.remote.GoogleSheetsClient
import com.example.data.repository.CartLine
import com.example.data.repository.SmashingRepository
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OrderPaymentFlowRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: AppDatabase
    private lateinit var liveRepo: SmashingRepository
    private lateinit var testingRepo: SmashingRepository

    private val sampleBurger = MenuItemEntity(
        id = "B01",
        name = "Classic Smashed Burger",
        category = "Burgers",
        description = "Crispy veg patty",
        sellingPrice = 120.0,
        cogs = 45.0
    )

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val settingsStore = SettingsDataStore(context)
        val sheetsClient = GoogleSheetsClient()
        liveRepo = SmashingRepository(db.appDao(), settingsStore, sheetsClient, isTestingMode = false)
        testingRepo = SmashingRepository(db.appDao(), settingsStore, sheetsClient, isTestingMode = true)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun submitOrder_defaultsToUnpaidAndPendingWithUpsertQueued() = runTest {
        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 2)),
            customerName = "Riya",
            note = "No onion"
        )

        val stored = db.appDao().getOrderById(order.orderId)
        assertNotNull(stored)
        assertEquals("PENDING", stored!!.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UNPAID, stored.paymentMode)
        assertEquals("PENDING", stored.syncStatus)

        val ops = db.appDao().getPendingSyncOps()
        assertEquals(1, ops.size)
        assertEquals(SmashingRepository.OP_ORDER_UPSERT, ops[0].opType)
        assertEquals(order.orderId, ops[0].entityId)
    }

    @Test
    fun submitOrder_blankPaymentMode_fallsBackToUnpaid() = runTest {
        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            paymentMode = "   ",
            customerName = "",
            note = ""
        )

        assertEquals(SmashingRepository.PAYMENT_MODE_UNPAID, order.paymentMode)
    }

    @Test
    fun markOrderServed_withUpi_updatesStatusAndPaymentAndQueuesFullUpsert() = runTest {
        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            customerName = "Aman",
            note = ""
        )
        // Simulate a stray OP_ORDER_STATUS op already in the queue to confirm deduplication.
        db.appDao().enqueueSyncOp(
            PendingSyncOpEntity(
                opType = SmashingRepository.OP_ORDER_STATUS,
                entityId = order.orderId,
                monthKey = order.monthKey,
                payload = "PENDING"
            )
        )

        val chosen = liveRepo.markOrderServed(order, SmashingRepository.PAYMENT_MODE_UPI)
        assertEquals(SmashingRepository.PAYMENT_MODE_UPI, chosen)

        val updated = db.appDao().getOrderById(order.orderId)!!
        assertEquals("SERVED", updated.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UPI, updated.paymentMode)
        assertEquals("PENDING", updated.syncStatus)

        val ops = db.appDao().getPendingSyncOps()
        assertEquals(1, ops.size)
        assertEquals(SmashingRepository.OP_ORDER_UPSERT, ops[0].opType)
        assertEquals(order.orderId, ops[0].entityId)
    }

    @Test
    fun markOrderServed_syncedOrderWithCash_updatesBothFieldsAndQueuesUpsert() = runTest {
        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 3)),
            customerName = "Kabir",
            note = ""
        )
        // Pretend the initial order already synced cleanly to Sheets.
        db.appDao().getPendingSyncOps().forEach { db.appDao().deleteSyncOp(it.id) }
        db.appDao().updateSalesSyncStatus(order.orderId, "SYNCED")
        val synced = db.appDao().getOrderById(order.orderId)!!

        val chosen = liveRepo.markOrderServed(synced, SmashingRepository.PAYMENT_MODE_CASH)
        assertEquals(SmashingRepository.PAYMENT_MODE_CASH, chosen)

        val updated = db.appDao().getOrderById(order.orderId)!!
        assertEquals("SERVED", updated.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_CASH, updated.paymentMode)
        assertEquals("PENDING", updated.syncStatus)

        // Must queue OP_ORDER_UPSERT (not OP_ORDER_STATUS) so Apps Script updates PaymentMode too.
        val ops = db.appDao().getPendingSyncOps()
        assertEquals(1, ops.size)
        assertEquals(SmashingRepository.OP_ORDER_UPSERT, ops[0].opType)
    }

    @Test
    fun toggleOrderStatus_revertToPending_preservesLastPaymentMode() = runTest {
        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            customerName = "Neha",
            note = ""
        )
        liveRepo.markOrderServed(order, SmashingRepository.PAYMENT_MODE_CASH)
        val served = db.appDao().getOrderById(order.orderId)!!

        val nextStatus = liveRepo.toggleOrderStatus(served)
        assertEquals("PENDING", nextStatus)

        val reverted = db.appDao().getOrderById(order.orderId)!!
        assertEquals("PENDING", reverted.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_CASH, reverted.paymentMode)
    }

    @Test
    fun markOrderServed_inTestingMode_staysSandboxWithNoSyncOps() = runTest {
        val order = testingRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            customerName = "Test",
            note = ""
        )
        testingRepo.markOrderServed(order, SmashingRepository.PAYMENT_MODE_UPI)

        val updated = db.appDao().getOrderById(order.orderId)!!
        assertEquals("SERVED", updated.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UPI, updated.paymentMode)
        assertEquals("SANDBOX", updated.syncStatus)
        assertTrue(db.appDao().getPendingSyncOps().isEmpty())
    }
}
