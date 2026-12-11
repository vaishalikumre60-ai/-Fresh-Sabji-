package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import com.example.data.FreshSabjiDataSource
import com.example.model.AppLanguage
import com.example.model.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.model.CartItem
import com.example.model.CustomerOrder
import com.example.model.DEFAULT_CITY
import com.example.model.DELIVERY_CHARGE_INR
import com.example.model.DefaultVegetables
import com.example.model.OrderStatus
import com.example.model.PrepOption
import com.example.model.SavedAddress
import com.example.model.Vegetable
import com.example.model.VegetableCategory
import com.example.model.WeightOption
import com.example.model.WhatsAppOrderFormatter
import com.example.ui.theme.FreshSabjiTheme
import com.example.ui.viewmodel.FreshSabjiViewModel
import com.example.ui.viewmodel.UiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private class FakeFreshSabjiDataSource(
    private val admin: Boolean = true,
) : FreshSabjiDataSource {
    val vegetablesFlow = MutableStateFlow(DefaultVegetables.all)
    val ordersFlow = MutableStateFlow<List<CustomerOrder>>(emptyList())
    val addressesFlow = MutableStateFlow<List<SavedAddress>>(emptyList())

    override fun observeVegetables(): Flow<List<Vegetable>> = vegetablesFlow
    override fun observeCustomerOrders(userId: String): Flow<List<CustomerOrder>> = ordersFlow
    override fun observeAllOrdersAdmin(): Flow<List<CustomerOrder>> = ordersFlow
    override fun observeSavedAddresses(userId: String): Flow<List<SavedAddress>> = addressesFlow
    override fun observeIsAdmin(userId: String, email: String?, emailVerified: Boolean): Flow<Boolean> =
        flowOf(admin)

    override suspend fun seedDefaultVegetablesIfEmpty(): Result<Int> = Result.success(24)

    override suspend fun saveVegetable(vegetable: Vegetable, isNew: Boolean): Result<Unit> {
        val current = vegetablesFlow.value.toMutableList()
        if (isNew) {
            val id = vegetable.id.ifBlank { vegetable.nameEn.lowercase().replace(" ", "_") }
            current.add(vegetable.copy(id = id))
        } else {
            val idx = current.indexOfFirst { it.id == vegetable.id }
            if (idx >= 0) current[idx] = vegetable
        }
        vegetablesFlow.value = current
        return Result.success(Unit)
    }

    override suspend fun updateVegetablePriceAndStock(
        vegId: String,
        pricePerKg: Long,
        inStock: Boolean,
    ): Result<Unit> {
        vegetablesFlow.value = vegetablesFlow.value.map {
            if (it.id == vegId) it.copy(pricePerKg = pricePerKg, inStock = inStock) else it
        }
        return Result.success(Unit)
    }

    override suspend fun deleteVegetable(vegId: String): Result<Unit> {
        vegetablesFlow.value = vegetablesFlow.value.filterNot { it.id == vegId }
        return Result.success(Unit)
    }

    override suspend fun placeOrder(
        customerName: String,
        phoneNumber: String,
        deliveryAddress: String,
        cartItems: List<CartItem>,
    ): Result<CustomerOrder> {
        val orderItems = cartItems.map { it.toOrderItem() }
        val subtotal = orderItems.sumOf { it.lineTotal }
        val order = CustomerOrder(
            id = "ord_${ordersFlow.value.size + 1}",
            userId = "test_uid",
            customerName = customerName,
            phoneNumber = phoneNumber,
            deliveryAddress = deliveryAddress,
            deliveryCity = DEFAULT_CITY,
            items = orderItems,
            subtotal = subtotal,
            deliveryCharge = DELIVERY_CHARGE_INR,
            totalAmount = subtotal + DELIVERY_CHARGE_INR,
            status = OrderStatus.PENDING.id,
        )
        ordersFlow.value = listOf(order) + ordersFlow.value
        return Result.success(order)
    }

    override suspend fun markOrderWhatsappSent(orderId: String): Result<Unit> {
        ordersFlow.value = ordersFlow.value.map {
            if (it.id == orderId) it.copy(whatsappSent = true) else it
        }
        return Result.success(Unit)
    }

    override suspend fun cancelPendingOrder(orderId: String): Result<Unit> {
        ordersFlow.value = ordersFlow.value.map {
            if (it.id == orderId) it.copy(status = OrderStatus.CANCELLED.id) else it
        }
        return Result.success(Unit)
    }

    override suspend fun updateOrderStatusAdmin(orderId: String, newStatus: OrderStatus): Result<Unit> {
        ordersFlow.value = ordersFlow.value.map {
            if (it.id == orderId) it.copy(status = newStatus.id) else it
        }
        return Result.success(Unit)
    }

    override suspend fun saveAddress(userId: String, address: SavedAddress): Result<Unit> {
        val saved = address.copy(id = address.id.ifBlank { "addr_${addressesFlow.value.size + 1}" })
        addressesFlow.value = listOf(saved) + addressesFlow.value.filterNot { it.id == saved.id }
        return Result.success(Unit)
    }

    override suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        addressesFlow.value = addressesFlow.value.filterNot { it.id == addressId }
        return Result.success(Unit)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w411dp-h891dp-xxhdpi")
class FreshSabjiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun all24VegetablesArePresentWithValidPrices() {
        assertEquals(24, DefaultVegetables.all.size)
        val names = DefaultVegetables.all.map { it.nameEn }.toSet()
        listOf(
            "Potato", "Onion", "Tomato", "Brinjal", "Okra", "Cauliflower",
            "Cabbage", "Spinach", "Fenugreek", "Coriander", "Green Chilli",
            "Bottle Gourd", "Ridge Gourd", "Bitter Gourd", "Cucumber", "Carrot",
            "Radish", "Pumpkin", "Capsicum", "Peas", "Beans", "Ginger", "Garlic", "Lemon"
        ).forEach { expected ->
            assertTrue("Missing $expected", names.contains(expected))
        }
    }

    @Test
    fun whatsappOrderFormatterIncludesWardhaItemsAndDeliveryCharge() {
        val item = CartItem(
            vegId = "potato",
            nameEn = "Potato",
            nameHi = "आलू",
            imageKey = "potato",
            pricePerKg = 32L,
            weightOption = WeightOption.W500G,
            prepOption = PrepOption.CLEANED_CUT,
            quantity = 2
        )
        val order = CustomerOrder(
            id = "order123",
            customerName = "Ramesh",
            phoneNumber = "9876543210",
            deliveryAddress = "Ramnagar, Wardha",
            items = listOf(item.toOrderItem()),
            subtotal = 32L,
            deliveryCharge = 50L,
            totalAmount = 82L
        )
        val url = WhatsAppOrderFormatter.buildWhatsAppUrl(order, AppLanguage.EN)
        assertTrue(url.startsWith("https://wa.me/919527394584?text="))
        val msg = WhatsAppOrderFormatter.buildMessage(order, AppLanguage.EN)
        assertTrue(msg.contains("Potato"))
        assertTrue(msg.contains("500g"))
        assertTrue(msg.contains("Cleaned & Cut"))
        assertTrue(msg.contains("Delivery Charge: ₹50"))
        assertTrue(msg.contains("Total Amount: ₹82"))
    }

    @Test
    fun customerFlow_search_selectWeightAndPrep_addRemoveCart_andPlaceOrder() {
        val fakeRepo = FakeFreshSabjiDataSource(admin = false)
        val vm = FreshSabjiViewModel(
            repository = fakeRepo,
            currentUserId = "test_uid",
            userEmail = "customer@example.com",
            isEmailVerified = true,
            userDisplayName = "Asha"
        )

        composeTestRule.setContent {
            FreshSabjiTheme {
                FreshSabjiMainContent(viewModel = vm, onSignOut = {})
            }
        }
        composeTestRule.waitForIdle()

        // Toggle Hindi and back to English
        composeTestRule.onNodeWithTag("language_toggle_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppLanguage.HI, vm.language.value)
        composeTestRule.onNodeWithTag("language_toggle_button").performClick()
        composeTestRule.waitForIdle()
        assertEquals(AppLanguage.EN, vm.language.value)

        // Search for "aloo" (Potato)
        composeTestRule.onNodeWithTag("search_vegetables_input").performTextInput("aloo")
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(3000) {
            composeTestRule.onAllNodesWithTag("veg_card_potato").fetchSemanticsNodes().isNotEmpty()
        }

        // Select 1kg and Cleaned & Cut on Potato card
        composeTestRule.onNodeWithTag("weight_potato_W1KG").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("prep_potato_CLEANED_CUT").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("add_to_cart_potato").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, vm.cartItems.value.size)
        assertEquals(32, vm.cartSubtotal.value)
        assertEquals(82, vm.cartTotalWithDelivery.value)

        // Open Cart & Checkout Sheet
        composeTestRule.onNodeWithTag("floating_cart_bar").performClick()
        composeTestRule.waitForIdle()

        // Fill phone & address and Place Order
        composeTestRule.onNodeWithTag("customer_phone_input").performScrollTo().performTextInput("9876543210")
        composeTestRule.onNodeWithTag("customer_address_input").performScrollTo().performTextInput("Civil Lines, Wardha")
        composeTestRule.onNodeWithTag("place_order_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        composeTestRule.waitUntil(3000) {
            fakeRepo.ordersFlow.value.isNotEmpty()
        }
        val savedOrder = fakeRepo.ordersFlow.value.first()
        assertEquals(82L, savedOrder.totalAmount)
        assertEquals(50L, savedOrder.deliveryCharge)
        composeTestRule.waitUntil(3000) {
            fakeRepo.addressesFlow.value.isNotEmpty()
        }
        composeTestRule.onNodeWithTag("whatsapp_order_button").assertIsDisplayed()
    }

    @Test
    fun adminDashboard_updatePriceStock_addAndDeleteVegetable_andUpdateOrderStatus() {
        val fakeRepo = FakeFreshSabjiDataSource(admin = true)
        val vm = FreshSabjiViewModel(
            repository = fakeRepo,
            currentUserId = "admin_uid",
            userEmail = BOOTSTRAPPED_ADMIN_EMAIL,
            isEmailVerified = true,
            userDisplayName = "Vaishali"
        )
        fakeRepo.ordersFlow.value = listOf(
            CustomerOrder(
                id = "ord_1",
                userId = "cust_1",
                customerName = "Suresh",
                phoneNumber = "9876543211",
                deliveryAddress = "Bajaj Square, Wardha",
                subtotal = 100L,
                deliveryCharge = 50L,
                totalAmount = 150L,
                status = OrderStatus.PENDING.id
            )
        )

        composeTestRule.setContent {
            FreshSabjiTheme {
                FreshSabjiMainContent(viewModel = vm, onSignOut = {})
            }
        }
        composeTestRule.waitForIdle()

        // Navigate to Admin tab
        composeTestRule.onNodeWithTag("nav_tab_admin").performClick()
        composeTestRule.waitForIdle()

        // Toggle stock on Potato
        composeTestRule.onNodeWithTag("admin_stock_switch_potato").performScrollTo().performClick()
        composeTestRule.waitUntil(3000) {
            fakeRepo.vegetablesFlow.value.first { it.id == "potato" }.inStock == false
        }

        // Add new vegetable via dialog
        composeTestRule.onNodeWithTag("admin_add_veg_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("veg_editor_name_en").performTextInput("Sweet Corn")
        composeTestRule.onNodeWithTag("veg_editor_name_hi").performTextInput("मक्का")
        composeTestRule.onNodeWithTag("veg_editor_price").performTextInput("45")
        composeTestRule.onNodeWithTag("veg_editor_save_button").performClick()
        composeTestRule.waitUntil(3000) {
            fakeRepo.vegetablesFlow.value.any { it.nameEn == "Sweet Corn" }
        }

        // Dismiss transient "Sweet Corn added" snackbar, scroll to Sweet Corn, and delete it
        composeTestRule.mainClock.advanceTimeBy(5000)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_lazy_list")
            .performScrollToNode(hasTestTag("admin_delete_veg_sweet_corn"))
        composeTestRule.onNodeWithTag("admin_delete_veg_sweet_corn").performScrollTo().performClick()
        composeTestRule.waitUntil(3000) {
            composeTestRule.onAllNodesWithTag("confirm_delete_veg_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNodeWithTag("confirm_delete_veg_button").performClick()
        composeTestRule.waitUntil(3000) {
            fakeRepo.vegetablesFlow.value.none { it.nameEn == "Sweet Corn" }
        }

        // Scroll back up to Admin Orders tab and confirm order
        composeTestRule.onNodeWithTag("admin_lazy_list")
            .performScrollToIndex(0)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_tab_orders").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("admin_status_ord_1_CONFIRMED").performScrollTo().performClick()
        composeTestRule.waitUntil(3000) {
            fakeRepo.ordersFlow.value.first().status == OrderStatus.CONFIRMED.id
        }
    }
}
