package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.model.AppLanguage
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.CustomerOrder
import com.example.model.DefaultVegetables
import com.example.model.OrderStatus
import com.example.model.PrepOption
import com.example.model.Vegetable
import com.example.model.VegetableCategory
import com.example.model.biText
import com.example.ui.components.VegetableIllustration
import com.example.ui.viewmodel.UiState

@Composable
fun AdminDashboardScreen(
    isAdmin: Boolean,
    vegetablesState: UiState<List<Vegetable>>,
    adminOrdersState: UiState<List<CustomerOrder>>,
    language: AppLanguage,
    onSeedDefaults: () -> Unit,
    onSaveVegetable: (Vegetable, Boolean, () -> Unit) -> Unit,
    onQuickUpdatePriceStock: (Vegetable, Long, Boolean) -> Unit,
    onDeleteVegetable: (Vegetable) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!isAdmin) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.AdminPanelSettings,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = biText("Admin Access Restricted", "एडमिन अनुमति आवश्यक है", language),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Sign in with the store admin Google account ($BOOTSTRAPPED_ADMIN_EMAIL) to manage prices, stock, and customer orders.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
        }
        return
    }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Inventory & Prices, 1 = Orders
    var editingVegetable by remember { mutableStateOf<Vegetable?>(null) }
    var isAddingNew by remember { mutableStateOf(false) }
    var confirmDeleteVeg by remember { mutableStateOf<Vegetable?>(null) }

    val vegList = (vegetablesState as? UiState.Success)?.data.orEmpty()
    val orderList = (adminOrdersState as? UiState.Success)?.data.orEmpty()
    val inStockCount = vegList.count { it.inStock }
    val pendingOrderCount = orderList.count { it.orderStatus == OrderStatus.PENDING }

    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxSize()
            .testTag("admin_lazy_list")
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = biText("Fresh Sabji Admin", "फ्रेश सब्जी एडमिन", language),
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = biText("Daily Rates, Stock & Orders", "दैनिक भाव, स्टॉक और ऑर्डर", language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onSeedDefaults,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("admin_seed_button")
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(biText("Sync 24", "24 सिंक", language))
                }
            }
        }

        // KPI Row
        item {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AdminKpiCard(
                    title = biText("Vegetables", "सब्ज़ियाँ", language),
                    value = "${vegList.size}",
                    subtitle = "$inStockCount in stock",
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    title = biText("Orders", "ऑर्डर", language),
                    value = "${orderList.size}",
                    subtitle = "$pendingOrderCount pending",
                    modifier = Modifier.weight(1f)
                )
                AdminKpiCard(
                    title = biText("Sales", "कुल बिक्री", language),
                    value = "₹${orderList.filter { it.orderStatus != OrderStatus.CANCELLED }.sumOf { it.totalAmount }}",
                    subtitle = "incl. delivery",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Sub-Tab Switcher
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("admin_tab_inventory")
                ) {
                    Text(biText("Prices & Stock (${vegList.size})", "भाव व स्टॉक (${vegList.size})", language))
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("admin_tab_orders")
                ) {
                    Text(biText("Orders (${orderList.size})", "ऑर्डर (${orderList.size})", language))
                }
            }
        }

        if (selectedTab == 0) {
            item {
                Button(
                    onClick = {
                        isAddingNew = true
                        editingVegetable = Vegetable(
                            category = VegetableCategory.DAILY_GOURDS.id,
                            pricePerKg = 40L,
                            inStock = true,
                            prepAvailable = true,
                            imageKey = "potato",
                            sortOrder = (vegList.size + 1).toLong()
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_add_veg_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(biText("Add New Vegetable", "नई सब्ज़ी जोड़ें", language))
                }
            }

            when (vegetablesState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item { Text(vegetablesState.message, color = MaterialTheme.colorScheme.error) }
                }

                is UiState.Success -> {
                    items(vegList, key = { it.id }) { veg ->
                        AdminVegetableRow(
                            vegetable = veg,
                            language = language,
                            onToggleStock = { checked ->
                                onQuickUpdatePriceStock(veg, veg.pricePerKg, checked)
                            },
                            onEditClick = {
                                isAddingNew = false
                                editingVegetable = veg
                            },
                            onDeleteClick = {
                                confirmDeleteVeg = veg
                            }
                        )
                    }
                }
            }
        } else {
            when (adminOrdersState) {
                is UiState.Loading -> {
                    item {
                        Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }

                is UiState.Error -> {
                    item { Text(adminOrdersState.message, color = MaterialTheme.colorScheme.error) }
                }

                is UiState.Success -> {
                    if (orderList.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = biText("No customer orders yet.", "अभी कोई ग्राहक ऑर्डर नहीं आया है।", language),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(24.dp)
                                )
                            }
                        }
                    } else {
                        items(orderList, key = { it.id }) { order ->
                            AdminOrderCard(
                                order = order,
                                language = language,
                                onStatusChange = { status -> onUpdateOrderStatus(order.id, status) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (editingVegetable != null) {
        VegetableEditorDialog(
            initial = editingVegetable!!,
            isNew = isAddingNew,
            language = language,
            onSave = { veg ->
                onSaveVegetable(veg, isAddingNew) { editingVegetable = null }
            },
            onDismiss = { editingVegetable = null }
        )
    }

    if (confirmDeleteVeg != null) {
        val target = confirmDeleteVeg!!
        AlertDialog(
            onDismissRequest = { confirmDeleteVeg = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            title = { Text(biText("Remove Vegetable?", "सब्ज़ी हटाएं?", language)) },
            text = { Text("Remove ${target.nameEn} (${target.nameHi}) from Fresh Sabji catalog?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteVegetable(target)
                        confirmDeleteVeg = null
                    },
                    modifier = Modifier.testTag("confirm_delete_veg_button")
                ) {
                    Text(biText("Remove", "हटाएं", language))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteVeg = null }) {
                    Text(biText("Cancel", "रद्द", language))
                }
            }
        )
    }
}

@Composable
private fun AdminKpiCard(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminVegetableRow(
    vegetable: Vegetable,
    language: AppLanguage,
    onToggleStock: (Boolean) -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            VegetableIllustration(
                imageKey = vegetable.imageKey,
                modifier = Modifier.size(54.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${vegetable.nameEn} • ${vegetable.nameHi}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "₹${vegetable.pricePerKg}/kg • " + if (vegetable.inStock) {
                        biText("In Stock", "स्टॉक में", language)
                    } else {
                        biText("Out of Stock", "स्टॉक खत्म", language)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (vegetable.inStock) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            Switch(
                checked = vegetable.inStock,
                onCheckedChange = onToggleStock,
                modifier = Modifier.testTag("admin_stock_switch_${vegetable.id}")
            )
            IconButton(
                onClick = onEditClick,
                modifier = Modifier.testTag("admin_edit_veg_${vegetable.id}")
            ) {
                Icon(Icons.Filled.Edit, contentDescription = "Edit ${vegetable.nameEn}", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.testTag("admin_delete_veg_${vegetable.id}")
            ) {
                Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${vegetable.nameEn}", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: CustomerOrder,
    language: AppLanguage,
    onStatusChange: (OrderStatus) -> Unit,
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "#${order.id.takeLast(6).uppercase()} • ${order.customerName}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "₹${order.totalAmount}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text("${order.phoneNumber} • ${order.deliveryAddress}", style = MaterialTheme.typography.bodyMedium)

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            order.items.forEach { item ->
                val prep = PrepOption.fromRaw(item.prepOption).label(language)
                Text(
                    text = "• ${item.nameEn} (${item.weightLabel}, $prep) × ${item.quantity} = ₹${item.lineTotal}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = biText("Update Order Status:", "ऑर्डर स्थिति बदलें:", language),
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(OrderStatus.entries) { status ->
                    FilterChip(
                        selected = order.orderStatus == status,
                        onClick = { onStatusChange(status) },
                        label = { Text(status.label(language), style = MaterialTheme.typography.labelSmall) },
                        modifier = Modifier.testTag("admin_status_${order.id}_${status.id}")
                    )
                }
            }
        }
    }
}

@Composable
private fun VegetableEditorDialog(
    initial: Vegetable,
    isNew: Boolean,
    language: AppLanguage,
    onSave: (Vegetable) -> Unit,
    onDismiss: () -> Unit,
) {
    var nameEn by remember { mutableStateOf(initial.nameEn) }
    var nameHi by remember { mutableStateOf(initial.nameHi) }
    var keywords by remember { mutableStateOf(initial.searchKeywords) }
    var priceText by remember { mutableStateOf(if (initial.pricePerKg > 0) initial.pricePerKg.toString() else "") }
    var selectedCategory by remember { mutableStateOf(VegetableCategory.fromRaw(initial.category)) }
    var selectedImageKey by remember { mutableStateOf(initial.imageKey.ifBlank { "potato" }) }
    var inStock by remember { mutableStateOf(initial.inStock) }
    var prepAvailable by remember { mutableStateOf(initial.prepAvailable) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        title = {
            Text(
                text = if (isNew) {
                    biText("Add Vegetable", "नई सब्ज़ी जोड़ें", language)
                } else {
                    biText("Update ${initial.nameEn}", "${initial.nameEn} अपडेट करें", language)
                }
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it },
                    label = { Text("English Name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("veg_editor_name_en")
                )
                OutlinedTextField(
                    value = nameHi,
                    onValueChange = { nameHi = it },
                    label = { Text("Hindi Name (हिंदी नाम)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("veg_editor_name_hi")
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { c -> c.isDigit() }.take(5) },
                    label = { Text("Daily Price per kg (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("veg_editor_price")
                )
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text("Search keywords (e.g., aloo, tamatar)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    VegetableCategory.entries.filter { it != VegetableCategory.ALL }.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.labelEn) }
                        )
                    }
                }

                Text("Illustration", style = MaterialTheme.typography.labelLarge)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    DefaultVegetables.allImageKeys.forEach { key ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                width = if (selectedImageKey == key) 2.dp else 1.dp,
                                color = if (selectedImageKey == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .clickable { selectedImageKey = key }
                        ) {
                            VegetableIllustration(imageKey = key, modifier = Modifier.fillMaxSize())
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = inStock, onCheckedChange = { inStock = it })
                    Spacer(Modifier.width(8.dp))
                    Text("In Stock")
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = prepAvailable, onCheckedChange = { prepAvailable = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Cleaned & Cut Option Available")
                }

                if (errorText != null) {
                    Text(errorText!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val price = priceText.toLongOrNull() ?: 0L
                    when {
                        nameEn.trim().isEmpty() -> errorText = "Enter English name"
                        nameHi.trim().isEmpty() -> errorText = "Enter Hindi name"
                        price !in 1L..10000L -> errorText = "Price must be between ₹1 and ₹10,000"
                        else -> onSave(
                            initial.copy(
                                nameEn = nameEn.trim(),
                                nameHi = nameHi.trim(),
                                searchKeywords = keywords.ifBlank { "${nameEn.trim().lowercase()} ${nameHi.trim()}" },
                                category = selectedCategory.id,
                                pricePerKg = price,
                                inStock = inStock,
                                prepAvailable = prepAvailable,
                                imageKey = selectedImageKey
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("veg_editor_save_button")
            ) {
                Text(biText("Save", "सहेजें", language))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(biText("Cancel", "रद्द", language))
            }
        }
    )
}
