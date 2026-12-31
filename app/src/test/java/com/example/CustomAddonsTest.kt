package com.example

import com.example.data.local.AddonOption
import com.example.data.local.MenuItemEntity
import com.example.data.repository.CartLine
import com.example.data.repository.computeOrderTotals
import com.example.data.repository.formatOrderSummary
import com.example.data.repository.mergeSyncedAddons
import com.example.data.repository.toggleCartLineUnitCustomAddon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class CustomAddonsTest {

    private val classicSmash = MenuItemEntity(
        id = "B01",
        name = "Classic Smash",
        category = "Burgers",
        description = "Crispy smash patty",
        sellingPrice = 120.0,
        cogs = 45.0
    )

    private val extraPatty = AddonOption(
        id = "ADD_PATTY",
        name = "Extra Patty",
        price = 50.0,
        cogs = 22.0
    )

    @Test
    fun decodeList_nullReturnsDefaults_emptyArrayStaysEmpty_roundTripsCustom() {
        val defaults = AddonOption.decodeList(null)
        assertEquals(2, defaults.size)
        assertEquals(AddonOption.ID_EXTRA_CHEESE, defaults[0].id)
        assertEquals(AddonOption.ID_MAKE_SPICIER, defaults[1].id)

        val empty = AddonOption.decodeList("[]")
        assertTrue(empty.isEmpty())

        val customList = listOf(
            defaults[0],
            extraPatty,
            AddonOption(id = "ADD_JALAPENO", name = "Jalapenos", price = 15.0, cogs = 4.0)
        )
        val encoded = AddonOption.encodeList(customList)
        val decoded = AddonOption.decodeList(encoded)
        assertEquals(customList, decoded)
    }

    @Test
    fun toggleCustomAddon_onQtyTwo_splitsLineAndComputesPriceAndCogs() {
        val initial = listOf(CartLine(classicSmash, qty = 2))

        val split = toggleCartLineUnitCustomAddon(
            lines = initial,
            lineIndex = 0,
            unitIndex = 0,
            addon = extraPatty
        )

        assertEquals(2, split.size)
        assertEquals(1, split[0].qty)
        assertTrue(split[0].hasAddon(extraPatty.id))
        assertEquals(170.0, split[0].unitPrice, 0.001)
        assertEquals(67.0, split[0].unitCogs, 0.001)
        assertEquals("+Extra Patty", split[0].addonTags())
        assertEquals(1, split[1].qty)
        assertFalse(split[1].hasAddon(extraPatty.id))

        val totals = computeOrderTotals(split, gstInclusive = true, gstRatePercent = 5.0)
        assertEquals(2, totals.totalQty)
        assertEquals(290.0, totals.gross, 0.001)
        assertEquals(112.0, totals.totalCogs, 0.001)
        assertEquals("1× Classic Smash (+Extra Patty), 1× Classic Smash", formatOrderSummary(split))

        val merged = toggleCartLineUnitCustomAddon(
            lines = split,
            lineIndex = 0,
            unitIndex = 0,
            addon = extraPatty
        )
        assertEquals(1, merged.size)
        assertEquals(2, merged[0].qty)
        assertFalse(merged[0].hasAddon(extraPatty.id))
        assertEquals("2× Classic Smash", formatOrderSummary(merged))
    }

    @Test
    fun toggleDefaultCheeseViaCustomAddon_syncsLegacyFlagAndLabel() {
        val cheese = AddonOption.DEFAULTS[0]
        val initial = listOf(CartLine(classicSmash, qty = 1))

        val withCheese = toggleCartLineUnitCustomAddon(initial, lineIndex = 0, unitIndex = 0, addon = cheese)
        assertTrue(withCheese[0].extraCheese)
        assertFalse(withCheese[0].makeSpicier)
        assertEquals("+Cheese", withCheese[0].addonTags())

        val withoutCheese = toggleCartLineUnitCustomAddon(withCheese, lineIndex = 0, unitIndex = 0, addon = cheese)
        assertFalse(withoutCheese[0].extraCheese)
        assertTrue(withoutCheese[0].effectiveAddons.isEmpty())
    }

    @Test
    fun legacyCartLineBooleans_stillResolveViaEffectiveAddons() {
        val legacy = CartLine(classicSmash, qty = 2, extraCheese = true, makeSpicier = false)
        assertEquals(1, legacy.effectiveAddons.size)
        assertTrue(legacy.hasAddon(AddonOption.ID_EXTRA_CHEESE))
        assertEquals(20.0, legacy.addOnUnitPrice, 0.001)
        assertEquals("+Cheese", legacy.addonTags())
        assertEquals("2× Classic Smash (+Cheese)", formatOrderSummary(listOf(legacy)))
    }

    @Test
    fun mergeSyncedAddons_completeRemoteRemovesDeleted_andProtectsPendingOps() {
        val cheese = AddonOption.DEFAULTS[0]
        val spicy = AddonOption.DEFAULTS[1]
        val localUpdatedCheese = cheese.copy(price = 25.0)
        val localUnsyncedDip = AddonOption(id = "ADD_DIP", name = "Garlic Dip", price = 30.0, cogs = 7.0)

        val merged = mergeSyncedAddons(
            local = listOf(localUpdatedCheese, spicy, localUnsyncedDip),
            remote = listOf(cheese, spicy),
            addonsComplete = true,
            pendingUpsertIds = setOf(cheese.id, localUnsyncedDip.id),
            pendingDeleteIds = setOf(spicy.id)
        )

        assertEquals(listOf(localUpdatedCheese, localUnsyncedDip), merged)

        // When complete remote is empty and nothing is pending, local list clears cleanly.
        val cleared = mergeSyncedAddons(
            local = listOf(cheese, spicy),
            remote = emptyList(),
            addonsComplete = true,
            pendingUpsertIds = emptySet(),
            pendingDeleteIds = emptySet()
        )
        assertTrue(cleared.isEmpty())
    }
}
