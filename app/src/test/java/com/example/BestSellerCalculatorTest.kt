package com.example

import com.example.data.local.MenuItemEntity
import com.example.data.local.SalesOrderEntity
import com.example.util.BestSellerCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BestSellerCalculatorTest {

    private val menu = listOf(
        MenuItemEntity(
            id = "BRG_KEEMA",
            name = "Mr. Keema Smash",
            category = "Burgers",
            description = "",
            sellingPrice = 160.0,
            cogs = 37.02,
            isBestSeller = true
        ),
        MenuItemEntity(
            id = "BRG_ALOO",
            name = "Mr. Aloo Smash",
            category = "Burgers",
            description = "",
            sellingPrice = 110.0,
            cogs = 47.0,
            isBestSeller = false
        ),
        MenuItemEntity(
            id = "FRK_CHAAP",
            name = "Chaap Frankie",
            category = "Frankies",
            description = "",
            sellingPrice = 170.0,
            cogs = 40.5,
            isBestSeller = true
        ),
        MenuItemEntity(
            id = "FRK_ALOO",
            name = "Aloo Frankie",
            category = "Frankies",
            description = "",
            sellingPrice = 120.0,
            cogs = 43.5,
            isBestSeller = false
        )
    )

    private fun orderWith(id: String, itemsJson: String) = SalesOrderEntity(
        orderId = id,
        timestampMs = 1_750_000_000_000L,
        dateIso = "2026-12-30",
        monthKey = "2026-12",
        itemsJson = itemsJson,
        summaryText = "",
        totalQty = 1,
        grossAmount = 100.0,
        gstAmount = 0.0,
        netRevenue = 100.0,
        totalCogs = 40.0,
        netProfit = 60.0,
        paymentMode = "Cash",
        customerName = "",
        note = "",
        orderStatus = "SERVED",
        syncStatus = "SYNCED"
    )

    @Test
    fun zeroSales_fallsBackToStaticBestSellerDefaults() {
        val result = BestSellerCalculator.compute(menu, emptyList())
        assertEquals(setOf("BRG_KEEMA", "FRK_CHAAP"), result.bestSellerIds)
        assertTrue(result.soldQtyByItemId.isEmpty())
    }

    @Test
    fun liveSales_overrideDefaultPerCategoryIndependently() {
        val orders = listOf(
            orderWith("O1", """[{"id":"BRG_ALOO","name":"Mr. Aloo Smash","qty":3},{"id":"BRG_KEEMA","name":"Mr. Keema Smash","qty":1}]"""),
            // Split add-on line for same item must sum together
            orderWith("O2", """[{"id":"BRG_ALOO","name":"Mr. Aloo Smash","qty":2,"extraCheese":true}]""")
        )
        val result = BestSellerCalculator.compute(menu, orders)
        assertTrue("Expected Mr. Aloo Smash to become Burgers Best Seller", "BRG_ALOO" in result.bestSellerIds)
        assertFalse("Mr. Keema Smash should no longer be Burgers Best Seller", "BRG_KEEMA" in result.bestSellerIds)
        assertTrue("Frankies has zero sales, so keep fallback Chaap Frankie", "FRK_CHAAP" in result.bestSellerIds)
        assertEquals(5, result.soldQtyByItemId["BRG_ALOO"])
        assertEquals(1, result.soldQtyByItemId["BRG_KEEMA"])
    }

    @Test
    fun legacyOrderWithoutId_matchesByItemNameSafely() {
        val orders = listOf(
            orderWith("O1", """[{"name":"Aloo Frankie","qty":4}]"""),
            orderWith("O2", "not valid json")
        )
        val result = BestSellerCalculator.compute(menu, orders)
        assertTrue("FRK_ALOO" in result.bestSellerIds)
        assertFalse("FRK_CHAAP" in result.bestSellerIds)
        assertEquals(4, result.soldQtyByItemId["FRK_ALOO"])
    }

    @Test
    fun tieBreak_prefersStaticDefaultThenAlphabetical() {
        val orders = listOf(
            orderWith("O1", """[{"id":"BRG_ALOO","name":"Mr. Aloo Smash","qty":2},{"id":"BRG_KEEMA","name":"Mr. Keema Smash","qty":2}]""")
        )
        val result = BestSellerCalculator.compute(menu, orders)
        assertEquals(setOf("BRG_KEEMA", "FRK_CHAAP"), result.bestSellerIds)
    }

    @Test
    fun sortForMenu_placesLiveBestSellerFirstWithinEachCategory() {
        val orders = listOf(
            orderWith("O1", """[{"id":"BRG_ALOO","name":"Mr. Aloo Smash","qty":5},{"id":"BRG_KEEMA","name":"Mr. Keema Smash","qty":1}]""")
        )
        val result = BestSellerCalculator.compute(menu, orders)
        val sortedBurgers = BestSellerCalculator.sortForMenu(
            menu.filter { it.category == "Burgers" },
            result.bestSellerIds,
            result.soldQtyByItemId
        )
        assertEquals(listOf("BRG_ALOO", "BRG_KEEMA"), sortedBurgers.map { it.id })
    }
}
