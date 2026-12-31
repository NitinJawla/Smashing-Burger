package com.example.util

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.data.local.SalesOrderEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class PairedPrinter(
    val name: String,
    val address: String,
    val isLikelyThermal: Boolean
)

/**
 * ESC/POS Classic Bluetooth SPP driver tailored for the Posiflow KP307-UEWB
 * (80mm / 48-column Font A, Auto Cutter) as well as 58mm (32-column) printers.
 */
object EscPosPrinterManager {

    private val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")

    private val PRINTER_HINTS = listOf(
        "posiflow", "kp307", "kp", "pos", "thermal", "printer", "bt-", "rpp", "mtp", "pt-", "epson", "xprinter"
    )

    // Standard ESC/POS control sequences
    private val CMD_INIT = byteArrayOf(0x1B, 0x40)
    private val CMD_ALIGN_LEFT = byteArrayOf(0x1B, 0x61, 0x00)
    private val CMD_ALIGN_CENTER = byteArrayOf(0x1B, 0x61, 0x01)
    private val CMD_ALIGN_RIGHT = byteArrayOf(0x1B, 0x61, 0x02)
    private val CMD_BOLD_ON = byteArrayOf(0x1B, 0x45, 0x01)
    private val CMD_BOLD_OFF = byteArrayOf(0x1B, 0x45, 0x00)
    private val CMD_SIZE_NORMAL = byteArrayOf(0x1D, 0x21, 0x00)
    private val CMD_SIZE_DOUBLE_H = byteArrayOf(0x1D, 0x21, 0x01)
    private val CMD_SIZE_DOUBLE_WH = byteArrayOf(0x1D, 0x21, 0x11)
    private val CMD_FEED_4 = byteArrayOf(0x1B, 0x64, 0x04)
    private val CMD_PARTIAL_CUT = byteArrayOf(0x1D, 0x56, 0x42, 0x03) // GS V 66 3 — feed & partial cut

    fun hasConnectPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun getAdapter(context: Context): BluetoothAdapter? {
        val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
        return manager?.adapter
    }

    @SuppressLint("MissingPermission")
    fun listPairedPrinters(context: Context): Result<List<PairedPrinter>> {
        if (!hasConnectPermission(context)) {
            return Result.failure(IllegalStateException("Grant Bluetooth permission to view paired printers."))
        }
        val adapter = getAdapter(context)
            ?: return Result.failure(IllegalStateException("Bluetooth is not supported on this device."))
        if (!adapter.isEnabled) {
            return Result.failure(IllegalStateException("Turn on Bluetooth in phone Settings first."))
        }
        val devices = adapter.bondedDevices.orEmpty()
        val mapped = devices.map { device ->
            val label = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "Bluetooth Device" }
            val likely = PRINTER_HINTS.any { label.contains(it, ignoreCase = true) }
            PairedPrinter(name = label, address = device.address, isLikelyThermal = likely)
        }.sortedWith(compareByDescending<PairedPrinter> { it.isLikelyThermal }.thenBy { it.name })
        return Result.success(mapped)
    }

    suspend fun printTestSlip(
        context: Context,
        printerMac: String,
        printerName: String,
        paperWidthChars: Int,
        autoCut: Boolean
    ): Result<Unit> {
        val cols = paperWidthChars.coerceIn(32, 48)
        val payload = buildBytes(autoCut) {
            write(CMD_ALIGN_CENTER)
            write(CMD_BOLD_ON)
            write(CMD_SIZE_DOUBLE_WH)
            line("SMASHING BURGER")
            write(CMD_SIZE_NORMAL)
            write(CMD_BOLD_OFF)
            line("Vivek Vihar, Delhi | 100% Pure Veg")
            line(repeat('-', cols))
            write(CMD_BOLD_ON)
            line("PRINTER TEST OK")
            write(CMD_BOLD_OFF)
            write(CMD_ALIGN_LEFT)
            line("Printer : ${printerName.ifBlank { printerMac }}")
            line("Address : $printerMac")
            line("Width   : ${if (cols >= 48) "80mm (48 cols)" else "58mm (32 cols)"}")
            line("Cutter  : ${if (autoCut) "Auto-Cut ON" else "Manual Tear"}")
            line("Time    : ${formatReceiptTime(System.currentTimeMillis())}")
            line(repeat('-', cols))
            line("123456789012345678901234567890123456789012345678".take(cols))
            write(CMD_ALIGN_CENTER)
            line("Ready to print Bills & KOT!")
        }
        return sendRaw(context, printerMac, payload)
    }

    suspend fun printCustomerBill(
        context: Context,
        printerMac: String,
        order: SalesOrderEntity,
        gstInclusive: Boolean,
        gstRatePercent: Double,
        paperWidthChars: Int,
        autoCut: Boolean
    ): Result<Unit> {
        val cols = paperWidthChars.coerceIn(32, 48)
        val items = parseReceiptItems(order.itemsJson)
        val payload = buildBytes(autoCut) {
            write(CMD_ALIGN_CENTER)
            write(CMD_BOLD_ON)
            write(CMD_SIZE_DOUBLE_WH)
            line("SMASHING BURGER")
            write(CMD_SIZE_NORMAL)
            write(CMD_BOLD_OFF)
            line("Vivek Vihar, Delhi")
            line("100% Pure Vegetarian")
            line(repeat('=', cols))
            write(CMD_BOLD_ON)
            line(if (gstInclusive && gstRatePercent > 0.0) "TAX INVOICE" else "CUSTOMER BILL")
            write(CMD_BOLD_OFF)

            write(CMD_ALIGN_LEFT)
            line(twoCol("Bill: ${order.orderId}", formatShortDate(order.timestampMs), cols))
            line(twoCol("Mode: ${order.paymentMode}", "Qty: ${order.totalQty}", cols))
            if (order.customerName.isNotBlank()) {
                line("Customer: ${order.customerName}")
            }
            line(repeat('-', cols))

            // Header row
            write(CMD_BOLD_ON)
            if (cols >= 48) {
                line(String.format(Locale.US, "%-26s %4s %7s %8s", "ITEM", "QTY", "RATE", "AMT"))
            } else {
                line(twoCol("ITEM x QTY", "AMT", cols))
            }
            write(CMD_BOLD_OFF)
            line(repeat('-', cols))

            // Item lines
            for (it in items) {
                val cleanName = toAscii(it.name)
                if (cols >= 48) {
                    val firstChunk = cleanName.take(26)
                    line(
                        String.format(
                            Locale.US,
                            "%-26s %4d %7.2f %8.2f",
                            firstChunk,
                            it.qty,
                            it.unitPrice,
                            it.unitPrice * it.qty
                        )
                    )
                    if (cleanName.length > 26) {
                        line("  ${cleanName.substring(26).take(cols - 2)}")
                    }
                } else {
                    val label = "${it.qty}x $cleanName"
                    val amt = formatMoney(it.unitPrice * it.qty)
                    line(twoCol(label.take(cols - amt.length - 1), amt, cols))
                }
                for (addonName in it.addons) {
                    line("  + ${toAscii(addonName)}")
                }
            }

            line(repeat('-', cols))
            if (gstInclusive && gstRatePercent > 0.0) {
                val halfRate = gstRatePercent / 2.0
                val halfGst = order.gstAmount / 2.0
                line(twoCol("Taxable Value", "Rs. ${formatMoney(order.netRevenue)}", cols))
                line(twoCol("CGST (${formatRate(halfRate)}%)", "Rs. ${formatMoney(halfGst)}", cols))
                line(twoCol("SGST (${formatRate(halfRate)}%)", "Rs. ${formatMoney(halfGst)}", cols))
                line(repeat('-', cols))
            }

            write(CMD_BOLD_ON)
            write(CMD_SIZE_DOUBLE_H)
            line(twoCol("TOTAL", "Rs. ${formatMoney(order.grossAmount)}", cols))
            write(CMD_SIZE_NORMAL)
            write(CMD_BOLD_OFF)
            line(repeat('=', cols))

            if (order.note.isNotBlank()) {
                line("Note: ${order.note}")
                line(repeat('-', cols))
            }

            write(CMD_ALIGN_CENTER)
            line("Thank you for ordering!")
            line("Visit us again at Smashing Burger")
        }
        return sendRaw(context, printerMac, payload)
    }

    suspend fun printKot(
        context: Context,
        printerMac: String,
        order: SalesOrderEntity,
        paperWidthChars: Int,
        autoCut: Boolean
    ): Result<Unit> {
        val cols = paperWidthChars.coerceIn(32, 48)
        val items = parseReceiptItems(order.itemsJson)
        val shortOrderNo = order.orderId.substringAfterLast('-').ifBlank { order.orderId }
        val payload = buildBytes(autoCut) {
            write(CMD_ALIGN_CENTER)
            write(CMD_BOLD_ON)
            write(CMD_SIZE_DOUBLE_H)
            line("KITCHEN ORDER TICKET")
            write(CMD_SIZE_DOUBLE_WH)
            line("ORDER #$shortOrderNo")
            write(CMD_SIZE_NORMAL)
            write(CMD_BOLD_OFF)
            line(repeat('=', cols))

            write(CMD_ALIGN_LEFT)
            line(twoCol("ID: ${order.orderId}", formatReceiptTime(order.timestampMs).takeLast(8), cols))
            if (order.customerName.isNotBlank()) {
                write(CMD_BOLD_ON)
                line("Customer: ${order.customerName}")
                write(CMD_BOLD_OFF)
            }
            line(twoCol("Pay: ${order.paymentMode}", "Total Qty: ${order.totalQty}", cols))
            line(repeat('-', cols))

            write(CMD_BOLD_ON)
            for (it in items) {
                write(CMD_SIZE_DOUBLE_H)
                wrapText("${it.qty} x ${toAscii(it.name)}", cols).forEach { line(it) }
                write(CMD_SIZE_NORMAL)
                for (addonName in it.addons) {
                    line("   >> ADD ${toAscii(addonName).uppercase(Locale.US)}")
                }
            }
            write(CMD_BOLD_OFF)

            if (order.note.isNotBlank()) {
                line(repeat('-', cols))
                write(CMD_BOLD_ON)
                write(CMD_SIZE_DOUBLE_H)
                wrapText("NOTE: ${toAscii(order.note)}", cols).forEach { line(it) }
                write(CMD_SIZE_NORMAL)
                write(CMD_BOLD_OFF)
            }

            line(repeat('-', cols))
            write(CMD_ALIGN_CENTER)
            write(CMD_BOLD_ON)
            line("KITCHEN COPY")
            write(CMD_BOLD_OFF)
        }
        return sendRaw(context, printerMac, payload)
    }

    @SuppressLint("MissingPermission")
    private suspend fun sendRaw(
        context: Context,
        printerMac: String,
        payload: ByteArray
    ): Result<Unit> = withContext(Dispatchers.IO) {
        if (printerMac.isBlank()) {
            return@withContext Result.failure(
                IllegalStateException("No printer selected. Go to Setup → Thermal Printer first.")
            )
        }
        if (!hasConnectPermission(context)) {
            return@withContext Result.failure(
                IllegalStateException("Grant Bluetooth permission in Setup → Thermal Printer.")
            )
        }
        val adapter = getAdapter(context)
            ?: return@withContext Result.failure(IllegalStateException("Bluetooth unavailable on this device."))
        if (!adapter.isEnabled) {
            return@withContext Result.failure(IllegalStateException("Turn on Bluetooth to print."))
        }

        runCatching {
            val device: BluetoothDevice = adapter.getRemoteDevice(printerMac.trim())
            var socket: BluetoothSocket? = null
            try {
                socket = openSocketWithFallback(device)
                val out = socket.outputStream
                out.write(payload)
                out.flush()
                // Give Posiflow KP307 buffer a brief moment before closing RFCOMM socket
                Thread.sleep(250L)
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun openSocketWithFallback(device: BluetoothDevice): BluetoothSocket {
        return try {
            device.createRfcommSocketToServiceRecord(SPP_UUID).apply { connect() }
        } catch (_: Exception) {
            device.createInsecureRfcommSocketToServiceRecord(SPP_UUID).apply { connect() }
        }
    }

    private data class ReceiptLine(
        val name: String,
        val qty: Int,
        val unitPrice: Double,
        val addons: List<String>
    )

    private fun parseReceiptItems(itemsJson: String): List<ReceiptLine> {
        val list = mutableListOf<ReceiptLine>()
        runCatching {
            val arr = JSONArray(itemsJson)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val addonNames = mutableListOf<String>()
                val addonsArr = o.optJSONArray("addons")
                if (addonsArr != null) {
                    for (j in 0 until addonsArr.length()) {
                        val ao = addonsArr.optJSONObject(j) ?: continue
                        val name = ao.optString("name", "").trim()
                        if (name.isNotBlank()) addonNames.add(name)
                    }
                } else {
                    if (o.optBoolean("extraCheese", false)) addonNames.add("Extra Cheese")
                    if (o.optBoolean("makeSpicier", false)) addonNames.add("Make Spicier")
                }
                list.add(
                    ReceiptLine(
                        name = o.optString("name", "Item"),
                        qty = o.optInt("qty", 1),
                        unitPrice = o.optDouble("unitPrice", 0.0),
                        addons = addonNames
                    )
                )
            }
        }
        return list
    }

    private class EscPosBuilder {
        private val stream = ByteArrayOutputStream()
        fun write(bytes: ByteArray) = stream.write(bytes)
        fun line(text: String) {
            stream.write(toAscii(text).toByteArray(Charsets.US_ASCII))
            stream.write(0x0A)
        }
        fun toByteArray(): ByteArray = stream.toByteArray()
    }

    private fun buildBytes(autoCut: Boolean, block: EscPosBuilder.() -> Unit): ByteArray {
        return EscPosBuilder().apply {
            write(CMD_INIT)
            block()
            write(CMD_FEED_4)
            if (autoCut) write(CMD_PARTIAL_CUT)
        }.toByteArray()
    }

    private fun toAscii(input: String): String {
        return input
            .replace("₹", "Rs.")
            .replace("×", "x")
            .replace("–", "-")
            .replace("—", "-")
            .replace("•", "*")
            .replace("’", "'")
            .replace("“", "\"")
            .replace("”", "\"")
            .replace(Regex("[^\\x20-\\x7E]"), "")
    }

    private fun twoCol(left: String, right: String, cols: Int): String {
        val l = toAscii(left)
        val r = toAscii(right)
        val space = (cols - l.length - r.length).coerceAtLeast(1)
        return (l + " ".repeat(space) + r).take(cols)
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        val clean = toAscii(text).trim()
        if (clean.length <= maxChars) return listOf(clean)
        val out = mutableListOf<String>()
        var remaining = clean
        while (remaining.isNotEmpty()) {
            if (remaining.length <= maxChars) {
                out.add(remaining)
                break
            }
            val splitAt = remaining.lastIndexOf(' ', maxChars).takeIf { it > 0 } ?: maxChars
            out.add(remaining.substring(0, splitAt).trim())
            remaining = remaining.substring(splitAt).trim()
        }
        return out
    }

    private fun repeat(ch: Char, count: Int): String = ch.toString().repeat(count)
    private fun formatMoney(v: Double): String = String.format(Locale.US, "%.2f", v)
    private fun formatRate(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else String.format(Locale.US, "%.1f", v)
    private fun formatReceiptTime(ms: Long): String =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date(ms))
    private fun formatShortDate(ms: Long): String =
        SimpleDateFormat("dd/MM/yy HH:mm", Locale.US).format(Date(ms))
}
