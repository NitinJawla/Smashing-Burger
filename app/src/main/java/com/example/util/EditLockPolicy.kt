package com.example.util

import com.example.data.local.ExpenseEntryEntity
import com.example.data.local.SalesOrderEntity
import com.example.data.repository.SmashingRepository

class EntryLockedException(message: String) : IllegalStateException(message)

/**
 * Client-side 12-hour lock evaluation for UI badges and offline guards.
 * Password storage and verification live strictly on the Google Apps Script server (v6.0+)
 * so switching devices or altering the phone clock can never bypass the lock.
 */
object EditLockPolicy {
    const val LOCK_WINDOW_MS: Long = 12L * 60L * 60L * 1000L

    fun effectiveNowMs(serverClockOffsetMs: Long, deviceNowMs: Long = System.currentTimeMillis()): Long {
        return deviceNowMs + serverClockOffsetMs
    }

    fun isCompletedOrder(orderStatus: String, paymentMode: String): Boolean {
        val cleanPayment = paymentMode.trim().ifBlank { SmashingRepository.PAYMENT_MODE_UNPAID }
        return orderStatus.equals("SERVED", ignoreCase = true) &&
            !cleanPayment.equals(SmashingRepository.PAYMENT_MODE_UNPAID, ignoreCase = true)
    }

    fun isOrderLocked(order: SalesOrderEntity, nowMs: Long = System.currentTimeMillis()): Boolean {
        if (!isCompletedOrder(order.orderStatus, order.paymentMode)) return false
        return (nowMs - order.timestampMs) >= LOCK_WINDOW_MS
    }

    fun isExpenseLocked(expense: ExpenseEntryEntity, nowMs: Long = System.currentTimeMillis()): Boolean {
        return (nowMs - expense.timestampMs) >= LOCK_WINDOW_MS
    }

    fun remainingUnlockMs(timestampMs: Long, nowMs: Long = System.currentTimeMillis()): Long {
        return (LOCK_WINDOW_MS - (nowMs - timestampMs)).coerceAtLeast(0L)
    }

    fun formatRemainingTime(remainingMs: Long): String {
        val totalMinutes = (remainingMs / 60_000L).coerceAtLeast(0L)
        if (totalMinutes <= 0L) return "< 1m left"
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (hours > 0L) "${hours}h ${minutes}m left" else "${minutes}m left"
    }
}
