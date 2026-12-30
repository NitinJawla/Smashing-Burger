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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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
    private lateinit var settingsStore: SettingsDataStore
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
        settingsStore = SettingsDataStore(context)
        runBlocking {
            settingsStore.saveShowPaymentOptions(true)
            settingsStore.saveShowMarkServedStep(true)
        }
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

    @Test
    fun submitOrder_withExplicitUpiAndCash_persistsSelectedPaymentMode() = runTest {
        val upiOrder = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            paymentMode = SmashingRepository.PAYMENT_MODE_UPI,
            customerName = "Meera",
            note = ""
        )
        val cashOrder = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            paymentMode = SmashingRepository.PAYMENT_MODE_CASH,
            customerName = "Dev",
            note = ""
        )

        assertEquals(SmashingRepository.PAYMENT_MODE_UPI, db.appDao().getOrderById(upiOrder.orderId)!!.paymentMode)
        assertEquals("PENDING", db.appDao().getOrderById(upiOrder.orderId)!!.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_CASH, db.appDao().getOrderById(cashOrder.orderId)!!.paymentMode)
        assertEquals("PENDING", db.appDao().getOrderById(cashOrder.orderId)!!.orderStatus)
    }

    @Test
    fun updateOrderState_markServedImmediately_preservesUnpaidAndQueuesUpsert() = runTest {
        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 2)),
            paymentMode = SmashingRepository.PAYMENT_MODE_UNPAID,
            customerName = "Sia",
            note = ""
        )
        // Clear initial insert sync op to prove immediate served save queues a new upsert.
        db.appDao().getPendingSyncOps().forEach { db.appDao().deleteSyncOp(it.id) }
        db.appDao().updateSalesSyncStatus(order.orderId, "SYNCED")
        val synced = db.appDao().getOrderById(order.orderId)!!

        val (savedStatus, savedPayment) = liveRepo.updateOrderState(
            order = synced,
            orderStatus = "SERVED",
            paymentMode = synced.paymentMode
        )

        assertEquals("SERVED", savedStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UNPAID, savedPayment)

        val stored = db.appDao().getOrderById(order.orderId)!!
        assertEquals("SERVED", stored.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UNPAID, stored.paymentMode)
        assertEquals("PENDING", stored.syncStatus)

        val ops = db.appDao().getPendingSyncOps()
        assertEquals(1, ops.size)
        assertEquals(SmashingRepository.OP_ORDER_UPSERT, ops[0].opType)
    }

    @Test
    fun updateOrderState_payServedUnpaidOrderWithUpi_thenUndoRestoresServedUnpaid() = runTest {
        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            paymentMode = SmashingRepository.PAYMENT_MODE_UNPAID,
            customerName = "Raj",
            note = ""
        )
        liveRepo.updateOrderState(order, "SERVED", SmashingRepository.PAYMENT_MODE_UNPAID)
        val servedUnpaid = db.appDao().getOrderById(order.orderId)!!

        // Pay with UPI while staying SERVED.
        liveRepo.updateOrderState(servedUnpaid, servedUnpaid.orderStatus, SmashingRepository.PAYMENT_MODE_UPI)
        val servedUpi = db.appDao().getOrderById(order.orderId)!!
        assertEquals("SERVED", servedUpi.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UPI, servedUpi.paymentMode)

        // Undo accidental payment tap -> restores SERVED + Unpaid so UPI/Cash buttons reappear.
        liveRepo.updateOrderState(servedUpi, servedUnpaid.orderStatus, servedUnpaid.paymentMode)
        val undonePayment = db.appDao().getOrderById(order.orderId)!!
        assertEquals("SERVED", undonePayment.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UNPAID, undonePayment.paymentMode)

        // Undo served tap -> restores PENDING + Unpaid.
        liveRepo.updateOrderState(undonePayment, order.orderStatus, order.paymentMode)
        val undoneServe = db.appDao().getOrderById(order.orderId)!!
        assertEquals("PENDING", undoneServe.orderStatus)
        assertEquals(SmashingRepository.PAYMENT_MODE_UNPAID, undoneServe.paymentMode)
    }

    @Test
    fun workflowToggles_disabledPaymentAndMarkServed_defaultNewOrdersToCashAndServed() = runTest {
        settingsStore.saveShowPaymentOptions(false)
        settingsStore.saveShowMarkServedStep(false)

        val persisted = settingsStore.settingsFlow.first()
        assertEquals(false, persisted.showPaymentOptions)
        assertEquals(false, persisted.showMarkServedStep)

        val order = liveRepo.submitOrder(
            cartLines = listOf(CartLine(sampleBurger, qty = 1)),
            customerName = "Counter",
            note = ""
        )
        val stored = db.appDao().getOrderById(order.orderId)!!
        assertEquals(SmashingRepository.PAYMENT_MODE_CASH, stored.paymentMode)
        assertEquals("SERVED", stored.orderStatus)
    }

    @Test
    fun allToggleSettings_persistIndependentlyWithoutOverwritingEachOther() = runTest {
        settingsStore.saveShowPaymentOptions(false)
        settingsStore.saveShowMarkServedStep(true)
        settingsStore.saveAutoCutEnabled(false)
        settingsStore.savePrintBillOnSubmit(true)
        settingsStore.savePrintKotOnSubmit(true)
        settingsStore.saveGstInclusive(false)
        settingsStore.savePrinterEnabled(false)

        val s = settingsStore.settingsFlow.first()
        assertEquals(false, s.showPaymentOptions)
        assertEquals(true, s.showMarkServedStep)
        assertEquals(false, s.autoCutEnabled)
        assertEquals(true, s.printBillOnSubmit)
        assertEquals(true, s.printKotOnSubmit)
        assertEquals(false, s.gstInclusive)
        assertEquals(false, s.printerEnabled)
    }

    @Test
    fun printerEnabled_gatesIsPrinterActiveEvenWhenPaired() = runTest {
        settingsStore.savePrinterSettings(
            name = "Posiflow KP307",
            mac = "00:11:22:33:44:55",
            paperWidthChars = 48,
            autoCut = true,
            autoPrintBill = true,
            autoPrintKot = false
        )
        settingsStore.savePrinterEnabled(false)
        val off = settingsStore.settingsFlow.first()
        assertEquals(true, off.hasPrinter)
        assertEquals(false, off.printerEnabled)
        assertEquals(false, off.isPrinterActive)

        settingsStore.savePrinterEnabled(true)
        val on = settingsStore.settingsFlow.first()
        assertEquals(true, on.hasPrinter)
        assertEquals(true, on.printerEnabled)
        assertEquals(true, on.isPrinterActive)
    }
}
