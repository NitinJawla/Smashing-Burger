package com.example.util

import com.example.data.local.MenuItemEntity
import com.example.data.local.SalesOrderEntity
import org.json.JSONArray

data class CategoryBestSellerResult(
    val soldQtyByItemId: Map<String, Int>,
    val bestSellerIds: Set<String>
)

/**
 * Dynamically determines the BEST SELLER for each menu category based on actual
 * units sold across orders. If a category has no sales yet, it falls back to each
 * item's configured static `isBestSeller` flag.
 */
object BestSellerCalculator {

    fun compute(
        menuItems: List<MenuItemEntity>,
        orders: List<SalesOrderEntity>
    ): CategoryBestSellerResult {
        if (menuItems.isEmpty()) {
            return CategoryBestSellerResult(emptyMap(), emptySet())
        }

        val activeItems = menuItems.filter { it.active }
        val activeIds = activeItems.map { it.id }.toSet()
        val idByLowerName = activeItems.associate { it.name.trim().lowercase() to it.id }

        val soldCounts = mutableMapOf<String, Int>()
        for (order in orders) {
            runCatching {
                val arr = JSONArray(order.itemsJson)
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val qty = obj.optInt("qty", 0)
                    if (qty <= 0) continue

                    val rawId = obj.optString("id", "").trim()
                        .ifBlank { obj.optString("itemId", "").trim() }
                    val resolvedId = when {
                        rawId in activeIds -> rawId
                        else -> idByLowerName[obj.optString("name", "").trim().lowercase()]
                    } ?: continue

                    soldCounts[resolvedId] = (soldCounts[resolvedId] ?: 0) + qty
                }
            }
        }

        val winners = mutableSetOf<String>()
        val byCategory = activeItems.groupBy { it.category }
        for ((_, categoryItems) in byCategory) {
            val maxSold = categoryItems.maxOfOrNull { soldCounts[it.id] ?: 0 } ?: 0
            if (maxSold > 0) {
                val winner = categoryItems
                    .filter { (soldCounts[it.id] ?: 0) == maxSold }
                    .sortedWith(
                        compareByDescending<MenuItemEntity> { it.isBestSeller }
                            .thenBy { it.name.lowercase() }
                    )
                    .firstOrNull()
                if (winner != null) {
                    winners.add(winner.id)
                }
            } else {
                // No sales in this category yet: preserve configured fallback badge(s)
                categoryItems.filter { it.isBestSeller }.forEach { winners.add(it.id) }
            }
        }

        return CategoryBestSellerResult(
            soldQtyByItemId = soldCounts,
            bestSellerIds = winners
        )
    }

    fun sortForMenu(
        items: List<MenuItemEntity>,
        bestSellerIds: Set<String>,
        soldQtyByItemId: Map<String, Int>
    ): List<MenuItemEntity> {
        return items.sortedWith(
            compareBy<MenuItemEntity> { it.category }
                .thenBy { if (it.id in bestSellerIds) 0 else 1 }
                .thenByDescending { soldQtyByItemId[it.id] ?: 0 }
                .thenBy { it.name.lowercase() }
        )
    }
}
