package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToInt

const val DELIVERY_CHARGE_INR = 50L
const val STORE_WHATSAPP_NUMBER = "9527394584"
const val STORE_WHATSAPP_COUNTRY_NUMBER = "919527394584"
const val DEFAULT_CITY = "Wardha, Maharashtra"
const val BOOTSTRAPPED_ADMIN_EMAIL = "vaishalikumre60@gmail.com"

enum class AppLanguage {
    EN,
    HI,
}

fun biText(en: String, hi: String, language: AppLanguage): String =
    if (language == AppLanguage.HI) hi else en

enum class VegetableCategory(
    val id: String,
    val labelEn: String,
    val labelHi: String,
) {
    ALL("ALL", "All", "सभी"),
    ROOTS("ROOTS", "Roots & Tubers", "जड़ व कंद"),
    LEAFY("LEAFY", "Leafy Greens", "पत्तेदार"),
    DAILY_GOURDS("DAILY_GOURDS", "Daily & Gourds", "रोज़ाना व बेल"),
    SALAD_PODS("SALAD_PODS", "Salad & Pods", "सलाद व फली");

    fun label(language: AppLanguage): String = if (language == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): VegetableCategory =
            entries.firstOrNull { it.id == raw } ?: DAILY_GOURDS
    }
}

enum class WeightOption(
    val grams: Int,
    val labelEn: String,
    val labelHi: String,
) {
    W250G(250, "250g", "250 ग्राम"),
    W500G(500, "500g", "500 ग्राम"),
    W1KG(1000, "1kg", "1 किलो");

    fun label(language: AppLanguage): String = if (language == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromLabel(label: String?): WeightOption =
            entries.firstOrNull { it.labelEn == label } ?: W500G
    }
}

enum class PrepOption(
    val id: String,
    val labelEn: String,
    val labelHi: String,
) {
    WHOLE("WHOLE", "Whole", "साबुत"),
    CLEANED_CUT("CLEANED_CUT", "Cleaned & Cut", "साफ व कटी हुई");

    fun label(language: AppLanguage): String = if (language == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): PrepOption =
            entries.firstOrNull { it.id == raw } ?: WHOLE
    }
}

enum class OrderStatus(
    val id: String,
    val labelEn: String,
    val labelHi: String,
) {
    PENDING("PENDING", "Pending", "लंबित"),
    CONFIRMED("CONFIRMED", "Confirmed", "स्वीकृत"),
    OUT_FOR_DELIVERY("OUT_FOR_DELIVERY", "Out for Delivery", "रास्ते में"),
    DELIVERED("DELIVERED", "Delivered", "पहुँचा दिया"),
    CANCELLED("CANCELLED", "Cancelled", "रद्द");

    fun label(language: AppLanguage): String = if (language == AppLanguage.HI) labelHi else labelEn

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.id == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class Vegetable(
    @DocumentId val id: String = "",
    val nameEn: String = "",
    val nameHi: String = "",
    val searchKeywords: String = "",
    val category: String = VegetableCategory.DAILY_GOURDS.id,
    val pricePerKg: Long = 0L,
    val inStock: Boolean = true,
    val prepAvailable: Boolean = true,
    val imageKey: String = "",
    val sortOrder: Long = 0L,
    val catalogActive: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun unitPriceFor(weight: WeightOption): Int {
        val raw = (pricePerKg.toDouble() * weight.grams.toDouble()) / 1000.0
        return raw.roundToInt().coerceAtLeast(1)
    }

    fun displayName(language: AppLanguage): String =
        if (language == AppLanguage.HI) nameHi else nameEn

    fun secondaryName(language: AppLanguage): String =
        if (language == AppLanguage.HI) nameEn else nameHi
}

data class CartItem(
    val vegId: String,
    val nameEn: String,
    val nameHi: String,
    val imageKey: String,
    val pricePerKg: Long,
    val weightOption: WeightOption,
    val prepOption: PrepOption,
    val quantity: Int,
) {
    val cartKey: String get() = "${vegId}_${weightOption.name}_${prepOption.name}"
    val unitPrice: Int get() = ((pricePerKg.toDouble() * weightOption.grams.toDouble()) / 1000.0).roundToInt().coerceAtLeast(1)
    val lineTotal: Int get() = unitPrice * quantity

    fun toOrderItem(): OrderItem = OrderItem(
        vegId = vegId,
        nameEn = nameEn,
        nameHi = nameHi,
        weightLabel = weightOption.labelEn,
        prepOption = prepOption.id,
        pricePerKg = pricePerKg,
        unitPrice = unitPrice.toLong(),
        quantity = quantity.toLong(),
        lineTotal = lineTotal.toLong(),
    )
}

@Keep
@IgnoreExtraProperties
data class OrderItem(
    val vegId: String = "",
    val nameEn: String = "",
    val nameHi: String = "",
    val weightLabel: String = "500g",
    val prepOption: String = PrepOption.WHOLE.id,
    val pricePerKg: Long = 0L,
    val unitPrice: Long = 0L,
    val quantity: Long = 1L,
    val lineTotal: Long = 0L,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "vegId" to vegId,
        "nameEn" to nameEn,
        "nameHi" to nameHi,
        "weightLabel" to weightLabel,
        "prepOption" to prepOption,
        "pricePerKg" to pricePerKg,
        "unitPrice" to unitPrice,
        "quantity" to quantity,
        "lineTotal" to lineTotal,
    )
}

@Keep
@IgnoreExtraProperties
data class CustomerOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val phoneNumber: String = "",
    val deliveryAddress: String = "",
    val deliveryCity: String = DEFAULT_CITY,
    val items: List<OrderItem> = emptyList(),
    val subtotal: Long = 0L,
    val deliveryCharge: Long = DELIVERY_CHARGE_INR,
    val totalAmount: Long = 0L,
    val status: String = OrderStatus.PENDING.id,
    val whatsappSent: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val orderStatus: OrderStatus get() = OrderStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    @DocumentId val id: String = "",
    val label: String = "Home",
    val recipientName: String = "",
    val phoneNumber: String = "",
    val streetAddress: String = "",
    val landmark: String = "",
    val city: String = DEFAULT_CITY,
    val pincode: String = "442001",
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun formattedFullAddress(): String {
        val parts = buildList {
            if (streetAddress.isNotBlank()) add(streetAddress.trim())
            if (landmark.isNotBlank()) add("Near ${landmark.trim()}")
            if (city.isNotBlank()) add(city.trim())
            if (pincode.isNotBlank()) add(pincode.trim())
        }
        return parts.joinToString(", ")
    }
}
