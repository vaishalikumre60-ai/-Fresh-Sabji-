package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.CartItem
import com.example.model.CustomerOrder
import com.example.model.DELIVERY_CHARGE_INR
import com.example.model.STORE_WHATSAPP_NUMBER
import com.example.model.SavedAddress
import com.example.model.WhatsAppOrderFormatter
import com.example.model.biText
import com.example.ui.components.VegetableIllustration

fun launchWhatsAppOrder(context: Context, order: CustomerOrder, language: AppLanguage) {
    val url = WhatsAppOrderFormatter.buildWhatsAppUrl(order, language)
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(
            context,
            "Please install WhatsApp or message $STORE_WHATSAPP_NUMBER",
            Toast.LENGTH_LONG
        ).show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutSheet(
    cartItems: List<CartItem>,
    cartSubtotal: Int,
    savedAddresses: List<SavedAddress>,
    defaultCustomerName: String,
    language: AppLanguage,
    isPlacingOrder: Boolean,
    lastPlacedOrder: CustomerOrder?,
    onIncrement: (String) -> Unit,
    onDecrement: (String) -> Unit,
    onRemove: (String) -> Unit,
    onPlaceOrder: (
        name: String,
        phone: String,
        address: String,
        saveAddress: Boolean,
        label: String,
    ) -> Unit,
    onOrderWhatsAppLaunched: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var customerName by rememberSaveable { mutableStateOf(defaultCustomerName) }
    var phoneNumber by rememberSaveable { mutableStateOf("") }
    var deliveryAddress by rememberSaveable { mutableStateOf("") }
    var saveForFuture by rememberSaveable { mutableStateOf(true) }
    var addressLabel by rememberSaveable { mutableStateOf("Home") }
    var validationError by rememberSaveable { mutableStateOf<String?>(null) }

    // Prefill from default saved address if inputs are blank
    LaunchedEffect(savedAddresses) {
        val def = savedAddresses.firstOrNull { it.defaultAddress } ?: savedAddresses.firstOrNull()
        if (def != null) {
            if (customerName.isBlank()) customerName = def.recipientName
            if (phoneNumber.isBlank()) phoneNumber = def.phoneNumber
            if (deliveryAddress.isBlank()) deliveryAddress = def.formattedFullAddress()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            if (lastPlacedOrder != null) {
                OrderConfirmationContent(
                    order = lastPlacedOrder,
                    language = language,
                    onSendWhatsApp = {
                        onOrderWhatsAppLaunched(lastPlacedOrder.id)
                        launchWhatsAppOrder(context, lastPlacedOrder, language)
                    },
                    onDone = onDismiss
                )
                return@Column
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = biText("Your Basket & Checkout", "आपकी टोकरी व ऑर्डर", language),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${cartItems.sumOf { it.quantity }} items",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(Modifier.height(14.dp))

            if (cartItems.isEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ShoppingBag,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = biText("Your cart is empty", "आपकी टोकरी खाली है", language),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                return@Column
            }

            // Cart Item Rows
            cartItems.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VegetableIllustration(
                            imageKey = item.imageKey,
                            modifier = Modifier.size(52.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (language == AppLanguage.HI) {
                                    "${item.nameHi} (${item.nameEn})"
                                } else {
                                    "${item.nameEn} (${item.nameHi})"
                                },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "${item.weightOption.label(language)} • ${item.prepOption.label(language)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "₹${item.unitPrice} × ${item.quantity} = ₹${item.lineTotal}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { onDecrement(item.cartKey) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("cart_dec_${item.cartKey}")
                            ) {
                                Icon(Icons.Filled.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = item.quantity.toString(),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            IconButton(
                                onClick = { onIncrement(item.cartKey) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("cart_inc_${item.cartKey}")
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
                            }
                            IconButton(
                                onClick = { onRemove(item.cartKey) },
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("remove_cart_${item.cartKey}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteOutline,
                                    contentDescription = "Remove from cart",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // Quick-select Saved Addresses
            if (savedAddresses.isNotEmpty()) {
                Text(
                    text = biText("Saved Wardha Addresses", "सहेजे गए पते चुनें", language),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(savedAddresses, key = { it.id }) { addr ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .clickable {
                                    customerName = addr.recipientName
                                    phoneNumber = addr.phoneNumber
                                    deliveryAddress = addr.formattedFullAddress()
                                }
                                .testTag("saved_addr_chip_${addr.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Home,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text(addr.label, style = MaterialTheme.typography.labelLarge)
                                    Text(
                                        addr.streetAddress,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Text(
                text = biText("Delivery Details (Wardha, Maharashtra)", "डिलीवरी विवरण (वर्धा, महाराष्ट्र)", language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = customerName,
                onValueChange = { customerName = it; validationError = null },
                label = { Text(biText("Customer Name", "ग्राहक का नाम", language)) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_name_input")
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = phoneNumber,
                onValueChange = { phoneNumber = it.filter { ch -> ch.isDigit() || ch == '+' }.take(13); validationError = null },
                label = { Text(biText("Mobile Number (10 digits)", "मोबाइल नंबर (10 अंक)", language)) },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_phone_input")
            )
            Spacer(Modifier.height(8.dp))

            OutlinedTextField(
                value = deliveryAddress,
                onValueChange = { deliveryAddress = it; validationError = null },
                label = { Text(biText("Wardha Delivery Address & Landmark", "पूरा पता व पहचान (वर्धा)", language)) },
                minLines = 2,
                maxLines = 3,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("customer_address_input")
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { saveForFuture = !saveForFuture }
                    .padding(vertical = 4.dp)
            ) {
                Checkbox(
                    checked = saveForFuture,
                    onCheckedChange = { saveForFuture = it }
                )
                Text(
                    text = biText("Save address & phone for future orders", "भविष्य के ऑर्डर के लिए पता सहेजें", language),
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (saveForFuture) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Home", "Work", "Other").forEach { lbl ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (addressLabel == lbl) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                            border = if (addressLabel == lbl) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                            modifier = Modifier.clickable { addressLabel = lbl }
                        ) {
                            Text(
                                text = lbl,
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            // Order Summary Card
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = biText("Order Summary", "ऑर्डर सारांश", language),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(biText("Vegetables Subtotal", "सब्ज़ियों का कुल", language), style = MaterialTheme.typography.bodyMedium)
                        Text("₹$cartSubtotal", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(biText("Wardha Delivery Charge", "डिलीवरी शुल्क (वर्धा)", language), style = MaterialTheme.typography.bodyMedium)
                        }
                        Text("₹$DELIVERY_CHARGE_INR", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = biText("Total Amount", "कुल देय राशि", language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "₹${cartSubtotal + DELIVERY_CHARGE_INR}",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (validationError != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = validationError!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(14.dp))

            Button(
                onClick = {
                    val digits = phoneNumber.filter { it.isDigit() }
                    when {
                        customerName.trim().length < 2 -> {
                            validationError = biText("Please enter your full name", "कृपया अपना नाम लिखें", language)
                        }
                        digits.length < 10 -> {
                            validationError = biText("Please enter a valid 10-digit phone number", "कृपया सही 10 अंकों का मोबाइल नंबर लिखें", language)
                        }
                        deliveryAddress.trim().length < 5 -> {
                            validationError = biText("Please enter your Wardha delivery address", "कृपया वर्धा का पूरा पता लिखें", language)
                        }
                        else -> {
                            onPlaceOrder(customerName, phoneNumber, deliveryAddress, saveForFuture, addressLabel)
                        }
                    }
                },
                enabled = !isPlacingOrder,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(vertical = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("place_order_button")
            ) {
                if (isPlacingOrder) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = biText(
                        "Place Order • ₹${cartSubtotal + DELIVERY_CHARGE_INR}",
                        "ऑर्डर करें • ₹${cartSubtotal + DELIVERY_CHARGE_INR}",
                        language
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun OrderConfirmationContent(
    order: CustomerOrder,
    language: AppLanguage,
    onSendWhatsApp: () -> Unit,
    onDone: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = "Order Confirmed",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(56.dp)
        )
        Spacer(Modifier.height(10.dp))
        Text(
            text = biText("Order Saved Successfully!", "आपका ऑर्डर दर्ज हो गया!", language),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Order #${order.id.takeLast(6).uppercase()} • ₹${order.totalAmount}",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(12.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = WhatsAppOrderFormatter.buildMessage(order, language),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(14.dp)
            )
        }

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = onSendWhatsApp,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF128C7E),
                contentColor = Color.White
            ),
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("whatsapp_order_button")
        ) {
            Text(
                text = biText(
                    "Send Order on WhatsApp ($STORE_WHATSAPP_NUMBER)",
                    "व्हाट्सएप पर ऑर्डर भेजें ($STORE_WHATSAPP_NUMBER)",
                    language
                ),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }

        Spacer(Modifier.height(10.dp))

        OutlinedButton(
            onClick = onDone,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("order_done_button")
        ) {
            Text(biText("Continue Shopping", "खरीदारी जारी रखें", language))
        }
    }
}
