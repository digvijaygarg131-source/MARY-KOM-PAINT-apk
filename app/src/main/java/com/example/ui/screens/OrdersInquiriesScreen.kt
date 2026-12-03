package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.InquiryStatus
import com.example.data.model.OrderStatus
import com.example.data.model.PaintInquiry
import com.example.data.model.PaintOrder
import com.example.data.model.StoreOwnerConfig
import com.example.data.model.UiState
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.OnAmberContainer
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.util.OwnerDispatchHelper
import kotlinx.coroutines.flow.StateFlow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val orderDateFormatter = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
}

@Composable
fun OrdersInquiriesScreen(
    ordersStateFlow: StateFlow<UiState<List<PaintOrder>>>,
    inquiriesStateFlow: StateFlow<UiState<List<PaintInquiry>>>,
    ownerConfig: StoreOwnerConfig,
    isVerifiedAdmin: Boolean,
    ownerModeEnabled: Boolean,
    onToggleOwnerMode: (Boolean) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus) -> Unit,
    onUpdateInquiryStatus: (String, InquiryStatus) -> Unit,
    onUpdateOwnerConfig: (String, String, (Result<Unit>) -> Unit) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val ordersState by ordersStateFlow.collectAsStateWithLifecycle()
    val inquiriesState by inquiriesStateFlow.collectAsStateWithLifecycle()
    val currentOrders = ordersState
    val currentInquiries = inquiriesState
    var selectedTab by remember { mutableIntStateOf(0) }
    var showEditOwnerDialog by remember { mutableStateOf(false) }

    val ordersCount = (currentOrders as? UiState.Success)?.data?.size ?: 0
    val inquiriesCount = (currentInquiries as? UiState.Success)?.data?.size ?: 0

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Owner / Papa Direct Contact Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "OWNER / ORDER RECEIVER",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                text = "${ownerConfig.ownerName} • +91 ${ownerConfig.ownerPhone}",
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White
                            )
                            Text(
                                text = "${ownerConfig.shopName}, ${ownerConfig.shopLocation}",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.82f)
                            )
                        }
                        IconButton(
                            onClick = { showEditOwnerDialog = true },
                            modifier = Modifier.testTag("edit_owner_contact_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit Owner Contact",
                                tint = Color.White
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { OwnerDispatchHelper.dialOwner(context, ownerConfig.ownerPhone) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Call")
                        }
                        Button(
                            onClick = {
                                OwnerDispatchHelper.openWhatsApp(
                                    context,
                                    ownerConfig.ownerPhone,
                                    "Namaste ${ownerConfig.ownerName} ji, Mary Kom Paint se order inquiry karni hai."
                                )
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SuccessGreen,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }
        }

        // Verified Admin Owner Dashboard Toggle
        if (isVerifiedAdmin) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = AmberContainer)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = null,
                                tint = OnAmberContainer
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Owner Mode (All Shop Orders)",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = OnAmberContainer
                                )
                                Text(
                                    text = "View & manage all customer orders across India",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnAmberContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                        Switch(
                            checked = ownerModeEnabled,
                            onCheckedChange = onToggleOwnerMode,
                            modifier = Modifier.testTag("owner_mode_switch")
                        )
                    }
                }
            }
        }

        // Orders / Inquiries Segmented Switch
        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    modifier = Modifier.testTag("tab_orders_segment")
                ) {
                    Text("Orders ($ordersCount)")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    modifier = Modifier.testTag("tab_inquiries_segment")
                ) {
                    Text("Inquiries ($inquiriesCount)")
                }
            }
        }

        if (selectedTab == 0) {
            when (currentOrders) {
                is UiState.Loading -> {
                    item {
                        BoxLoadingCard("Loading orders...")
                    }
                }
                is UiState.Error -> {
                    item {
                        ErrorInfoCard(currentOrders.message)
                    }
                }
                is UiState.Success -> {
                    if (currentOrders.data.isEmpty()) {
                        item {
                            EmptyOrdersCard(
                                title = "No orders placed yet",
                                subtitle = "Orders you place from the Shop or Cart appear here and can be sent directly to ${ownerConfig.ownerName} (${ownerConfig.ownerPhone})."
                            )
                        }
                    } else {
                        items(currentOrders.data, key = { it.id }, contentType = { "order_card" }) { order ->
                            OrderHistoryCard(
                                order = order,
                                ownerConfig = ownerConfig,
                                isAdminView = isVerifiedAdmin && ownerModeEnabled,
                                onUpdateStatus = { status -> onUpdateOrderStatus(order.id, status) }
                            )
                        }
                    }
                }
            }
        } else {
            when (currentInquiries) {
                is UiState.Loading -> {
                    item {
                        BoxLoadingCard("Loading inquiries...")
                    }
                }
                is UiState.Error -> {
                    item {
                        ErrorInfoCard(currentInquiries.message)
                    }
                }
                is UiState.Success -> {
                    if (currentInquiries.data.isEmpty()) {
                        item {
                            EmptyOrdersCard(
                                title = "No inquiries sent yet",
                                subtitle = "Use the Inquiry tab to request bulk Drum/Bucket pricing or Pan-India transport rates."
                            )
                        }
                    } else {
                        items(currentInquiries.data, key = { it.id }, contentType = { "inquiry_card" }) { inquiry ->
                            InquiryHistoryCard(
                                inquiry = inquiry,
                                ownerConfig = ownerConfig,
                                isAdminView = isVerifiedAdmin && ownerModeEnabled,
                                onUpdateStatus = { status -> onUpdateInquiryStatus(inquiry.id, status) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditOwnerDialog) {
        EditOwnerContactDialog(
            currentName = ownerConfig.ownerName,
            currentPhone = ownerConfig.ownerPhone,
            onDismiss = { showEditOwnerDialog = false },
            onSave = { name, phone, onResult ->
                onUpdateOwnerConfig(name, phone) { res ->
                    onResult(res)
                    if (res.isSuccess) showEditOwnerDialog = false
                }
            }
        )
    }
}

@Composable
private fun OrderHistoryCard(
    order: PaintOrder,
    ownerConfig: StoreOwnerConfig,
    isAdminView: Boolean,
    onUpdateStatus: (OrderStatus) -> Unit
) {
    val context = LocalContext.current
    val status = OrderStatus.fromWire(order.status)
    val dispatchText = remember(order.id, order.status, ownerConfig) {
        OwnerDispatchHelper.buildOrderDispatchText(order, ownerConfig)
    }
    val dateLabel = remember(order.createdAt) {
        val date = order.createdAt?.toDate() ?: Date()
        orderDateFormatter.get()?.format(date) ?: ""
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("order_card_${order.orderNumber}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = order.orderNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(statusText = status.wireValue)
            }

            Text(
                text = "$dateLabel • Payment: ${order.paymentMethod}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "${order.customerName} (${order.customerPhone})",
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                text = "${order.addressLine}, ${order.city}, ${order.state} - ${order.pincode}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Items: ${order.itemsSummary}",
                style = MaterialTheme.typography.bodyMedium
            )
            if (!order.notes.isNullOrBlank()) {
                Text(
                    text = "Note: ${order.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${order.totalLitres.toInt()} Litres",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Text(
                    text = OwnerDispatchHelper.formatInr(order.totalAmount),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        OwnerDispatchHelper.openWhatsApp(context, ownerConfig.ownerPhone, dispatchText)
                    },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SuccessGreen,
                        contentColor = Color.White
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("WhatsApp Owner", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = {
                        OwnerDispatchHelper.openSms(context, ownerConfig.ownerPhone, dispatchText)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("SMS Owner", style = MaterialTheme.typography.labelMedium)
                }
            }

            if (isAdminView) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text("Update Order Status:", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OrderStatus.entries) { candidate ->
                        FilterChip(
                            selected = status == candidate,
                            onClick = { onUpdateStatus(candidate) },
                            label = { Text(candidate.wireValue) }
                        )
                    }
                }
            } else if (status == OrderStatus.PENDING) {
                TextButton(
                    onClick = { onUpdateStatus(OrderStatus.CANCELLED) },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Cancel Pending Order")
                }
            }
        }
    }
}

@Composable
private fun InquiryHistoryCard(
    inquiry: PaintInquiry,
    ownerConfig: StoreOwnerConfig,
    isAdminView: Boolean,
    onUpdateStatus: (InquiryStatus) -> Unit
) {
    val context = LocalContext.current
    val status = InquiryStatus.fromWire(inquiry.status)
    val dispatchText = remember(inquiry.id, inquiry.status, ownerConfig) {
        OwnerDispatchHelper.buildInquiryDispatchText(inquiry, ownerConfig)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = inquiry.inquiryNumber,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(statusText = status.wireValue)
            }

            Text(
                text = "${inquiry.productInterest} • Qty: ${inquiry.estimatedQuantity}",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${inquiry.customerName} (${inquiry.customerPhone}) — ${inquiry.city}, ${inquiry.state}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = inquiry.message,
                style = MaterialTheme.typography.bodyMedium
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        OwnerDispatchHelper.openWhatsApp(context, ownerConfig.ownerPhone, dispatchText)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Send via WhatsApp")
                }
                OutlinedButton(
                    onClick = {
                        OwnerDispatchHelper.openSms(context, ownerConfig.ownerPhone, dispatchText)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Send via SMS")
                }
            }

            if (isAdminView) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(InquiryStatus.entries) { candidate ->
                        FilterChip(
                            selected = status == candidate,
                            onClick = { onUpdateStatus(candidate) },
                            label = { Text(candidate.wireValue) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(statusText: String) {
    val (bg, fg) = when (statusText) {
        "Delivered", "Closed" -> SuccessContainer to SuccessGreen
        "Cancelled" -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
        "Confirmed", "Dispatched", "Contacted" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else -> AmberContainer to OnAmberContainer
    }
    Surface(color = bg, shape = RoundedCornerShape(100.dp)) {
        Text(
            text = statusText,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun BoxLoadingCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
            Spacer(modifier = Modifier.width(12.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ErrorInfoCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Text(
            text = message,
            color = MaterialTheme.colorScheme.onErrorContainer,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun EmptyOrdersCard(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditOwnerContactDialog(
    currentName: String,
    currentPhone: String,
    onDismiss: () -> Unit,
    onSave: (String, String, (Result<Unit>) -> Unit) -> Unit
) {
    var name by remember { mutableStateOf(currentName) }
    var phone by remember { mutableStateOf(currentPhone) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Owner Contact Number") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Owner Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                    label = { Text("10-Digit Mobile / WhatsApp / Paytm") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorText != null) {
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(name, phone) { res ->
                    res.onFailure { errorText = it.localizedMessage ?: "Invalid number" }
                }
            }) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
