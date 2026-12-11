package com.example.model

import android.net.Uri

object WhatsAppOrderFormatter {
    fun buildMessage(order: CustomerOrder, language: AppLanguage): String {
        val sb = StringBuilder()
        if (language == AppLanguage.HI) {
            sb.appendLine("🥬 *Fresh Sabji (फ्रेश सब्जी) - नया ऑर्डर*")
            if (order.id.isNotBlank()) {
                sb.appendLine("ऑर्डर आईडी: #${order.id.takeLast(6).uppercase()}")
            }
            sb.appendLine("ग्राहक: ${order.customerName}")
            sb.appendLine("फ़ोन: ${order.phoneNumber}")
            sb.appendLine("पता: ${order.deliveryAddress}")
            sb.appendLine("शहर: ${order.deliveryCity}")
            sb.appendLine("")
            sb.appendLine("*सब्ज़ियाँ:*")
            order.items.forEachIndexed { index, item ->
                val prepLabel = PrepOption.fromRaw(item.prepOption).labelHi
                sb.appendLine("${index + 1}. ${item.nameHi} (${item.nameEn}) - ${item.weightLabel} [$prepLabel] x ${item.quantity} = ₹${item.lineTotal}")
            }
            sb.appendLine("")
            sb.appendLine("उप-कुल: ₹${order.subtotal}")
            sb.appendLine("डिलीवरी शुल्क: ₹${order.deliveryCharge}")
            sb.appendLine("*कुल राशि: ₹${order.totalAmount}*")
        } else {
            sb.appendLine("🥬 *Fresh Sabji - New Order*")
            if (order.id.isNotBlank()) {
                sb.appendLine("Order ID: #${order.id.takeLast(6).uppercase()}")
            }
            sb.appendLine("Customer: ${order.customerName}")
            sb.appendLine("Phone: ${order.phoneNumber}")
            sb.appendLine("Address: ${order.deliveryAddress}")
            sb.appendLine("City: ${order.deliveryCity}")
            sb.appendLine("")
            sb.appendLine("*Items:*")
            order.items.forEachIndexed { index, item ->
                val prepLabel = PrepOption.fromRaw(item.prepOption).labelEn
                sb.appendLine("${index + 1}. ${item.nameEn} (${item.nameHi}) - ${item.weightLabel} [$prepLabel] x ${item.quantity} = ₹${item.lineTotal}")
            }
            sb.appendLine("")
            sb.appendLine("Subtotal: ₹${order.subtotal}")
            sb.appendLine("Delivery Charge: ₹${order.deliveryCharge}")
            sb.appendLine("*Total Amount: ₹${order.totalAmount}*")
        }
        return sb.toString().trim()
    }

    fun buildWhatsAppUrl(order: CustomerOrder, language: AppLanguage): String {
        val message = buildMessage(order, language)
        val encoded = Uri.encode(message)
        return "https://wa.me/$STORE_WHATSAPP_COUNTRY_NUMBER?text=$encoded"
    }
}
