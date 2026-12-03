package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.data.model.PaintInquiry
import com.example.data.model.PaintOrder
import com.example.data.model.StoreOwnerConfig
import java.text.NumberFormat
import java.util.Locale

object OwnerDispatchHelper {

    private val inrFormat: NumberFormat by lazy {
        NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
            maximumFractionDigits = 0
        }
    }

    fun formatInr(amount: Number): String = "₹${inrFormat.format(amount.toLong())}"

    fun buildOrderDispatchText(order: PaintOrder, owner: StoreOwnerConfig): String {
        val sb = StringBuilder()
        sb.appendLine("🎨 *NEW ORDER — ${owner.shopName} (${owner.shopLocation})*")
        sb.appendLine("Order No: ${order.orderNumber}")
        sb.appendLine("--------------------------------")
        sb.appendLine("👤 Customer: ${order.customerName}")
        sb.appendLine("📞 Mobile: ${order.customerPhone}")
        sb.appendLine("📍 Address: ${order.addressLine}, ${order.city}, ${order.state} - ${order.pincode}")
        sb.appendLine("🚚 Delivery: All Over India")
        sb.appendLine("--------------------------------")
        sb.appendLine("📦 Items: ${order.itemsSummary}")
        sb.appendLine("🛢 Total Litres: ${order.totalLitres.toInt()} L")
        sb.appendLine("💰 Total Amount: ${formatInr(order.totalAmount)}")
        sb.appendLine("💳 Payment Mode: ${order.paymentMethod}")
        if (!order.notes.isNullOrBlank()) {
            sb.appendLine("📝 Note: ${order.notes}")
        }
        sb.append("--------------------------------")
        return sb.toString()
    }

    fun buildInquiryDispatchText(inquiry: PaintInquiry, owner: StoreOwnerConfig): String {
        return buildString {
            appendLine("📋 *NEW INQUIRY — ${owner.shopName} (${owner.shopLocation})*")
            appendLine("Inquiry No: ${inquiry.inquiryNumber}")
            appendLine("👤 Name: ${inquiry.customerName}")
            appendLine("📞 Mobile: ${inquiry.customerPhone}")
            appendLine("📍 City/State: ${inquiry.city}, ${inquiry.state}")
            appendLine("🎨 Product: ${inquiry.productInterest}")
            appendLine("📦 Est. Quantity: ${inquiry.estimatedQuantity}")
            append("💬 Message: ${inquiry.message}")
        }
    }

    fun openWhatsApp(context: Context, phoneDigits: String, message: String) {
        val clean = phoneDigits.filter { it.isDigit() }.takeLast(10)
        val uri = Uri.parse("https://wa.me/91$clean?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            openSms(context, clean, message)
        }
    }

    fun openSms(context: Context, phoneDigits: String, message: String) {
        val clean = phoneDigits.filter { it.isDigit() }.takeLast(10)
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$clean")).apply {
            putExtra("sms_body", message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copyToClipboard(context, "Order Details", message)
            Toast.makeText(context, "Details copied! Send to $clean", Toast.LENGTH_LONG).show()
        }
    }

    fun dialOwner(context: Context, phoneDigits: String) {
        val clean = phoneDigits.filter { it.isDigit() }.takeLast(10)
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:+91$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            copyToClipboard(context, "Owner Mobile", clean)
            Toast.makeText(context, "Number copied: $clean", Toast.LENGTH_SHORT).show()
        }
    }

    fun launchPaytmOrUpi(context: Context, owner: StoreOwnerConfig, amount: Double, orderRef: String) {
        val clean = owner.ownerPhone.filter { it.isDigit() }.takeLast(10)
        val upiUri = Uri.Builder()
            .scheme("upi")
            .authority("pay")
            .appendQueryParameter("pa", "$clean@paytm")
            .appendQueryParameter("pn", owner.ownerName)
            .appendQueryParameter("tn", "Mary Kom Paint $orderRef")
            .appendQueryParameter("am", String.format(Locale.US, "%.2f", amount))
            .appendQueryParameter("cu", "INR")
            .build()
        val intent = Intent(Intent.ACTION_VIEW, upiUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Pay via Paytm / UPI"))
        } catch (_: Exception) {
            copyToClipboard(context, "Paytm Number", clean)
            Toast.makeText(
                context,
                "Paytm No. $clean copied! Pay ${formatInr(amount)} to ${owner.ownerName}.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun copyToClipboard(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, "$label copied", Toast.LENGTH_SHORT).show()
    }
}
