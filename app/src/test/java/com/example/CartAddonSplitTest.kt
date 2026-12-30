package com.example

import com.example.data.local.MenuItemEntity
import com.example.data.repository.CartLine
import com.example.data.repository.computeOrderTotals
import com.example.data.repository.formatOrderSummary
import com.example.data.repository.toggleCartLineUnitAddon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CartAddonSplitTest {

    private val keemaSmash = MenuItemEntity(
        id = "B05",
        name = "Keema Smash",
        category = "Burgers",
        description = "Smoked veg keema patty",
        sellingPrice = 150.0,
        cogs = 55.0
    )

    @Test
    fun togglingAddonOnFirstOfTwoItems_splitsIntoOneCustomizedAndOnePlain() {
        val initial = listOf(CartLine(keemaSmash, qty = 2, extraCheese = false, makeSpicier = false))

        val updated = toggleCartLineUnitAddon(initial, lineIndex = 0, unitIndex = 0, cheese = true)

        assertEquals(2, updated.size)
        assertEquals(1, updated[0].qty)
        assertTrue(updated[0].extraCheese)
        assertFalse(updated[0].makeSpicier)
        assertEquals(1, updated[1].qty)
        assertFalse(updated[1].extraCheese)

        val totals = computeOrderTotals(updated, gstInclusive = true, gstRatePercent = 5.0)
        assertEquals(2, totals.totalQty)
        assertEquals(320.0, totals.gross, 0.001)
        assertEquals("1× Keema Smash (+Cheese), 1× Keema Smash", formatOrderSummary(updated))
    }

    @Test
    fun togglingAddonOnSecondOfTwoItems_keepsFirstPlainAndSecondCustomized() {
        val initial = listOf(CartLine(keemaSmash, qty = 2, extraCheese = false, makeSpicier = false))

        val updated = toggleCartLineUnitAddon(initial, lineIndex = 0, unitIndex = 1, spicy = true)

        assertEquals(2, updated.size)
        assertEquals(1, updated[0].qty)
        assertFalse(updated[0].makeSpicier)
        assertEquals(1, updated[1].qty)
        assertTrue(updated[1].makeSpicier)
        assertEquals("1× Keema Smash, 1× Keema Smash (Spicier)", formatOrderSummary(updated))
    }

    @Test
    fun togglingAddonOff_mergesBackIntoSinglePlainLine() {
        val split = listOf(
            CartLine(keemaSmash, qty = 1, extraCheese = true, makeSpicier = false),
            CartLine(keemaSmash, qty = 1, extraCheese = false, makeSpicier = false)
        )

        val merged = toggleCartLineUnitAddon(split, lineIndex = 0, unitIndex = 0, cheese = false)

        assertEquals(1, merged.size)
        assertEquals(2, merged[0].qty)
        assertFalse(merged[0].extraCheese)
        assertEquals("2× Keema Smash", formatOrderSummary(merged))
    }
}
