package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CartItem
import com.example.data.model.PackUnit
import com.example.data.model.PaintOrder
import com.example.data.model.PaymentMethod
import com.example.data.model.StoreOwnerConfig
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.CheckoutFormState
import com.example.util.OwnerDispatchHelper
import com.example.util.rememberAsyncDrawableBitmap

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    totalAmount: Int,
    totalLitres: Int,
    formState: CheckoutFormState,
    ownerConfig: StoreOwnerConfig,
    lastPlacedOrder: PaintOrder?,
    onUpdateQuantity: (String, Int) -> Unit,
    onUpdateUnit: (String, PackUnit) -> Unit,
    onRemoveItem: (String) -> Unit,
    onUpdateForm: ((CheckoutFormState) -> CheckoutFormState) -> Unit,
    onPlaceOrder: () -> Unit,
    onDismissOrderDialog: () -> Unit,
    onBrowseCatalog: () -> Unit,
    onGoToOrders: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (cartItems.isEmpty() && lastPlacedOrder == null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(88.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.ShoppingCart,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(22.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "Your Mary Kom Paint Cart is Empty",
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Add P U Sealer, Epoxy Thinner, or Melamine coatings in Litre, Bucket, or Drum packs.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(18.dp))
            Button(
                onClick = onBrowseCatalog,
                modifier = Modifier.testTag("empty_cart_browse_button")
            ) {
                Text("Browse Products")
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Shopping Cart & Checkout", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        text = "${cartItems.size} product line(s) • $totalLitres Litres total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = OwnerDispatchHelper.formatInr(totalAmount),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        items(cartItems, key = { it.lineKey }) { item ->
            CartItemCard(
                item = item,
                onUpdateQuantity = { newQty -> onUpdateQuantity(item.lineKey, newQty) },
                onUpdateUnit = { newUnit -> onUpdateUnit(item.lineKey, newUnit) },
                onRemove = { onRemoveItem(item.lineKey) }
            )
        }

        // Delivery Address (All Over India)
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = "Delivery Details (All Over India)",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "No GPS needed — enter full address, city, state & pincode",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = formState.customerName,
                        onValueChange = { v -> onUpdateForm { it.copy(customerName = v) } },
                        label = { Text("Customer Full Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_name_input")
                    )

                    OutlinedTextField(
                        value = formState.customerPhone,
                        onValueChange = { v ->
                            val filtered = v.filter { ch -> ch.isDigit() }.take(10)
                            onUpdateForm { it.copy(customerPhone = filtered) }
                        },
                        label = { Text("10-Digit Mobile Number *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_phone_input")
                    )

                    OutlinedTextField(
                        value = formState.addressLine,
                        onValueChange = { v -> onUpdateForm { it.copy(addressLine = v) } },
                        label = { Text("House / Shop / Street Address *") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_address_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = formState.city,
                            onValueChange = { v -> onUpdateForm { it.copy(city = v) } },
                            label = { Text("City *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("checkout_city_input")
                        )
                        OutlinedTextField(
                            value = formState.state,
                            onValueChange = { v -> onUpdateForm { it.copy(state = v) } },
                            label = { Text("State *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("checkout_state_input")
                        )
                    }

                    OutlinedTextField(
                        value = formState.pincode,
                        onValueChange = { v ->
                            val filtered = v.filter { ch -> ch.isDigit() }.take(6)
                            onUpdateForm { it.copy(pincode = filtered) }
                        },
                        label = { Text("6-Digit Pincode (Pan-India) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_pincode_input")
                    )

                    OutlinedTextField(
                        value = formState.notes,
                        onValueChange = { v -> onUpdateForm { it.copy(notes = v) } },
                        label = { Text("Order / Transport Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("checkout_notes_input")
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            onUpdateForm { it.copy(saveAddress = !it.saveAddress) }
                        }
                    ) {
                        Checkbox(
                            checked = formState.saveAddress,
                            onCheckedChange = { checked ->
                                onUpdateForm { it.copy(saveAddress = checked) }
                            }
                        )
                        Text(
                            text = "Save delivery address for future orders",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }

        // Payment Options: COD or Paytm
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Payment Option",
                        style = MaterialTheme.typography.titleMedium
                    )

                    PaymentMethod.entries.forEach { method ->
                        val isSelected = formState.paymentMethod == method
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateForm { it.copy(paymentMethod = method) } }
                                .testTag("payment_option_${method.wireValue}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            },
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = { onUpdateForm { it.copy(paymentMethod = method) } }
                                )
                                Icon(
                                    imageVector = if (method == PaymentMethod.COD) {
                                        Icons.Filled.Payments
                                    } else {
                                        Icons.Filled.AccountBalanceWallet
                                    },
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = method.displayTitle,
                                        style = MaterialTheme.typography.titleSmall
                                    )
                                    Text(
                                        text = if (method == PaymentMethod.PAYTM) {
                                            "Paytm / UPI to ${ownerConfig.ownerName} (${ownerConfig.ownerPhone})"
                                        } else {
                                            method.subtitle
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    if (formState.paymentMethod == PaymentMethod.PAYTM && totalAmount > 0) {
                        OutlinedButton(
                            onClick = {
                                OwnerDispatchHelper.launchPaytmOrUpi(
                                    context = context,
                                    owner = ownerConfig,
                                    amount = totalAmount.toDouble(),
                                    orderRef = "Advance Payment"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("paytm_launch_button")
                        ) {
                            Text("Open Paytm / UPI App (${ownerConfig.ownerPhone})")
                        }
                    }
                }
            }
        }

        // Order Total & Place Order CTA
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Volume", style = MaterialTheme.typography.bodyMedium)
                        Text("$totalLitres Litres", style = MaterialTheme.typography.titleSmall)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Payable", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = OwnerDispatchHelper.formatInr(totalAmount),
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Order will be saved in Orders tab and ready to send directly to ${ownerConfig.ownerName} (${ownerConfig.ownerPhone}).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (formState.errorMessage != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = formState.errorMessage,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = onPlaceOrder,
                        enabled = !formState.isSubmitting && cartItems.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("place_order_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = Color.White
                        )
                    ) {
                        if (formState.isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Text(
                                text = "Place Order • ${OwnerDispatchHelper.formatInr(totalAmount)}",
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                    }
                }
            }
        }
    }

    lastPlacedOrder?.let { order ->
        val dispatchText = OwnerDispatchHelper.buildOrderDispatchText(order, ownerConfig)
        AlertDialog(
            onDismissRequest = onDismissOrderDialog,
            icon = {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuccessContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Order Placed",
                        tint = SuccessGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            },
            title = {
                Text("Order Placed! (${order.orderNumber})")
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your order of ${OwnerDispatchHelper.formatInr(order.totalAmount)} (${order.paymentMethod}) has been saved.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Send this order slip directly to ${ownerConfig.ownerName} (${ownerConfig.ownerPhone}) on WhatsApp or SMS:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            OwnerDispatchHelper.openWhatsApp(context, ownerConfig.ownerPhone, dispatchText)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_whatsapp_order_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send on WhatsApp (${ownerConfig.ownerPhone})")
                    }
                    OutlinedButton(
                        onClick = {
                            OwnerDispatchHelper.openSms(context, ownerConfig.ownerPhone, dispatchText)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("dialog_sms_order_button")
                    ) {
                        Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Send via SMS to ${ownerConfig.ownerPhone}")
                    }
                    if (order.paymentMethod == PaymentMethod.PAYTM.wireValue) {
                        OutlinedButton(
                            onClick = {
                                OwnerDispatchHelper.launchPaytmOrUpi(
                                    context = context,
                                    owner = ownerConfig,
                                    amount = order.totalAmount,
                                    orderRef = order.orderNumber
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Pay Now via Paytm / UPI")
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onDismissOrderDialog()
                    onGoToOrders()
                }) {
                    Text("View Orders")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissOrderDialog) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun CartItemCard(
    item: CartItem,
    onUpdateQuantity: (Int) -> Unit,
    onUpdateUnit: (PackUnit) -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cart_item_${item.lineKey}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val itemBitmap = rememberAsyncDrawableBitmap(item.product.imageRes)
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    if (itemBitmap != null) {
                        Image(
                            bitmap = itemBitmap,
                            contentDescription = item.product.name,
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.product.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "₹${item.product.pricePerLitre}/L • ${item.totalLitres} Litres total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = OwnerDispatchHelper.formatInr(item.totalPrice),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Remove ${item.product.name}",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PackUnit.entries.forEach { unit ->
                        val selected = item.unit == unit
                        Surface(
                            modifier = Modifier.clickable { onUpdateUnit(unit) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = unit.shortLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { onUpdateQuantity(item.quantity - 1) }) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrease")
                    }
                    Text(
                        text = "${item.quantity}",
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                    IconButton(onClick = { onUpdateQuantity(item.quantity + 1) }) {
                        Icon(Icons.Filled.Add, contentDescription = "Increase")
                    }
                }
            }
        }
    }
}
