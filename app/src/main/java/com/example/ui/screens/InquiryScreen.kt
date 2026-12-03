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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.RequestQuote
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.PaintInquiry
import com.example.data.model.ProductCatalog
import com.example.data.model.StoreOwnerConfig
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.viewmodel.InquiryFormState
import com.example.util.OwnerDispatchHelper

@Composable
fun InquiryScreen(
    formState: InquiryFormState,
    ownerConfig: StoreOwnerConfig,
    lastSubmittedInquiry: PaintInquiry?,
    onUpdateForm: ((InquiryFormState) -> InquiryFormState) -> Unit,
    onSubmitInquiry: () -> Unit,
    onDismissDialog: () -> Unit,
    onViewInquiries: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val productChoices = listOf("Bulk Mixed Order") + ProductCatalog.products.map { it.name }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.RequestQuote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Direct Bulk & Rate Inquiry",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "Need Drum rates, dealer pricing, or Pan-India transport quote? Ask ${ownerConfig.ownerName} (${ownerConfig.ownerPhone}) directly.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.86f)
                        )
                    }
                }
            }
        }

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
                    Text("Select Product", style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(productChoices) { productName ->
                            FilterChip(
                                selected = formState.productInterest == productName,
                                onClick = { onUpdateForm { it.copy(productInterest = productName) } },
                                label = { Text(productName) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = formState.customerName,
                        onValueChange = { v -> onUpdateForm { it.copy(customerName = v) } },
                        label = { Text("Your Name / Business Name *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inquiry_name_input")
                    )

                    OutlinedTextField(
                        value = formState.customerPhone,
                        onValueChange = { v ->
                            val clean = v.filter { ch -> ch.isDigit() }.take(10)
                            onUpdateForm { it.copy(customerPhone = clean) }
                        },
                        label = { Text("Mobile Number *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inquiry_phone_input")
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
                                .testTag("inquiry_city_input")
                        )
                        OutlinedTextField(
                            value = formState.state,
                            onValueChange = { v -> onUpdateForm { it.copy(state = v) } },
                            label = { Text("State *") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("inquiry_state_input")
                        )
                    }

                    OutlinedTextField(
                        value = formState.estimatedQuantity,
                        onValueChange = { v -> onUpdateForm { it.copy(estimatedQuantity = v) } },
                        label = { Text("Estimated Quantity (e.g. 5 Buckets / 2 Drums) *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inquiry_qty_input")
                    )

                    OutlinedTextField(
                        value = formState.message,
                        onValueChange = { v -> onUpdateForm { it.copy(message = v) } },
                        label = { Text("Inquiry / Order Message *") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inquiry_message_input")
                    )

                    if (formState.errorMessage != null) {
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

                    Spacer(modifier = Modifier.height(4.dp))

                    Button(
                        onClick = onSubmitInquiry,
                        enabled = !formState.isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_inquiry_button"),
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
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Send Inquiry to ${ownerConfig.ownerName}")
                        }
                    }

                    OutlinedButton(
                        onClick = { OwnerDispatchHelper.dialOwner(context, ownerConfig.ownerPhone) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("inquiry_call_owner_button")
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Call ${ownerConfig.ownerName} Directly (${ownerConfig.ownerPhone})")
                    }
                }
            }
        }
    }

    lastSubmittedInquiry?.let { inquiry ->
        val dispatchText = OwnerDispatchHelper.buildInquiryDispatchText(inquiry, ownerConfig)
        AlertDialog(
            onDismissRequest = onDismissDialog,
            icon = {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SuccessContainer,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Inquiry Sent",
                        tint = SuccessGreen,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            },
            title = { Text("Inquiry Saved! (${inquiry.inquiryNumber})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your inquiry for ${inquiry.productInterest} (${inquiry.estimatedQuantity}) has been recorded.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = {
                            OwnerDispatchHelper.openWhatsApp(context, ownerConfig.ownerPhone, dispatchText)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SuccessGreen,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Send on WhatsApp (${ownerConfig.ownerPhone})")
                    }
                    OutlinedButton(
                        onClick = {
                            OwnerDispatchHelper.openSms(context, ownerConfig.ownerPhone, dispatchText)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Send via SMS")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onDismissDialog()
                    onViewInquiries()
                }) {
                    Text("View Inquiries")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDialog) {
                    Text("Close")
                }
            }
        )
    }
}
