package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.BillPaymentMode
import com.example.data.BusinessEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataPillFab
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.KhataRed
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillBookScreen(
    activeBusiness: BusinessEntity?,
    bills: List<BillEntity>,
    onBack: () -> Unit,
    onCreateBill: () -> Unit,
    onOpenBill: (Long) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var startDate by remember { mutableStateOf<Long?>(null) }
    var endDate by remember { mutableStateOf<Long?>(null) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    var paymentFilter by remember { mutableStateOf("ALL") } // ALL, CASH_IN, CREDIT
    var showFilterDialog by remember { mutableStateOf(false) }

    val filtered = remember(bills, searchQuery, startDate, endDate, paymentFilter) {
        bills.filter { bill ->
            val matchQuery = searchQuery.isBlank() ||
                "bill# ${bill.billNumber}".contains(searchQuery.trim().lowercase()) ||
                bill.customerName.lowercase().contains(searchQuery.trim().lowercase()) ||
                bill.notes.lowercase().contains(searchQuery.trim().lowercase())
            val matchStart = startDate == null || bill.timestamp >= Formatters.startOfDay(startDate!!)
            val matchEnd = endDate == null || bill.timestamp <= Formatters.startOfDay(endDate!!) + 86_399_999L
            val matchPay = paymentFilter == "ALL" || bill.paymentMode == paymentFilter
            matchQuery && matchStart && matchEnd && matchPay
        }
    }

    val totalSale = filtered
        .filter {
            it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                it.paymentMode != BillPaymentMode.PURCHASE
        }
        .sumOf { it.grandTotal }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            KhataGradientHeader(title = "Bill Book", onBack = onBack)

            OverlapSummaryCard(modifier = Modifier.offset(y = (-28).dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (startDate != null || endDate != null) "Total filtered sales" else "Total sale for ${Formatters.formatMonthName()}",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                    Text(
                        text = Formatters.formatRs(totalSale),
                        style = MaterialTheme.typography.titleLarge.copy(color = KhataRed, fontWeight = FontWeight.Bold)
                    )
                }
            }

            // Start Date / End Date pill bar matching Screenshot 16
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-14).dp)
                    .padding(horizontal = 16.dp)
                    .shadow(2.dp, RoundedCornerShape(14.dp))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { showStartPicker = true },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Start date", tint = BrandOrange, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = startDate?.let { Formatters.formatDateOnly(it) } ?: "Start Date",
                            style = MaterialTheme.typography.labelLarge.copy(color = KhataRed, fontWeight = FontWeight.SemiBold)
                        )
                    }
                    Box(modifier = Modifier.width(1.dp).height(26.dp).background(MaterialTheme.khataColors.divider))
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable { showEndPicker = true },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "End date", tint = BrandOrange, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = endDate?.let { Formatters.formatDateOnly(it) } ?: "End Date",
                            style = MaterialTheme.typography.labelLarge.copy(color = KhataRed, fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }

            if (startDate != null || endDate != null) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        "Clear Dates",
                        style = MaterialTheme.typography.labelSmall.copy(color = BrandOrange, fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.clickable {
                            startDate = null
                            endDate = null
                        }.padding(bottom = 4.dp)
                    )
                }
            }

            SearchFilterPdfRow(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search",
                onFilterClick = { showFilterDialog = true },
                filterActive = paymentFilter != "ALL",
                onPdfClick = {
                    ShareAndPdfHelper.shareTablePdf(
                        context = context,
                        fileName = "bill_book_sales",
                        businessName = activeBusiness?.name ?: "Digital Khata",
                        reportTitle = "Bill Book Sales Report",
                        summaryLine = "Total Bills: ${filtered.size}  |  Total Sales: ${Formatters.formatRs(totalSale)}",
                        headers = listOf("Bill #", "Date", "Customer", "Amount"),
                        rows = filtered.map {
                            listOf("Bill# ${it.billNumber}", Formatters.formatDateOnly(it.timestamp), it.customerName.ifBlank { "Walk-in" }, Formatters.formatRs(it.grandTotal))
                        }
                    )
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.ReceiptLong,
                    title = "No bills yet",
                    subtitle = "Create professional digital invoices offline, share PDFs, and optionally auto-post to Cash Book or Party ledger.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { bill ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onOpenBill(bill.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Bill# ${bill.billNumber}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = Formatters.formatDateTime(bill.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textMuted
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (bill.customerName.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color.Transparent,
                                            border = BorderStroke(1.dp, KhataRed.copy(alpha = 0.6f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Filled.Person, contentDescription = null, tint = KhataRed, modifier = Modifier.size(12.dp))
                                                Spacer(modifier = Modifier.width(3.dp))
                                                Text(bill.customerName, style = MaterialTheme.typography.labelSmall.copy(color = KhataRed))
                                            }
                                        }
                                    }
                                    if (bill.paymentMode == BillPaymentMode.CASH_IN) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = KhataGreen
                                        ) {
                                            Text(
                                                "Cash In",
                                                style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (bill.paymentMode == BillPaymentMode.CREDIT) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = BrandOrange.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                "Credit",
                                                style = MaterialTheme.typography.labelSmall.copy(color = BrandOrange, fontWeight = FontWeight.SemiBold),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = KhataRed.copy(alpha = 0.12f)
                                        ) {
                                            Text(
                                                "Payment Due",
                                                style = MaterialTheme.typography.labelSmall.copy(color = KhataRed, fontWeight = FontWeight.SemiBold),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                    } else if (bill.paymentMode == BillPaymentMode.PURCHASE) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = KhataGreen.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                "Purchase",
                                                style = MaterialTheme.typography.labelSmall.copy(color = KhataGreen, fontWeight = FontWeight.SemiBold),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = Formatters.formatRs(bill.grandTotal),
                                style = MaterialTheme.typography.titleMedium.copy(color = KhataRed, fontWeight = FontWeight.Bold)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.khataColors.divider)
                    }
                }
            }
        }

        KhataPillFab(
            text = "NEW BILL",
            icon = Icons.Filled.NoteAdd,
            onClick = onCreateBill,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 16.dp, bottom = 16.dp),
            tag = "new_bill_fab"
        )
    }

    if (showStartPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = startDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showStartPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startDate = state.selectedDateMillis
                    showStartPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showStartPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showEndPicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = endDate ?: System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showEndPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endDate = state.selectedDateMillis
                    showEndPicker = false
                }) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showEndPicker = false }) { Text("Cancel") } }
        ) { DatePicker(state = state) }
    }

    if (showFilterDialog) {
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter Bills", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    listOf(
                        "ALL" to "All bills",
                        BillPaymentMode.CASH_IN to "Cash In",
                        BillPaymentMode.CREDIT to "Credit",
                        BillPaymentMode.PURCHASE to "Purchase",
                        BillPaymentMode.PAYMENT_REQUEST to "Payment Due"
                    ).forEach { (k, label) ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable { paymentFilter = k; showFilterDialog = false }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = paymentFilter == k, onClick = { paymentFilter = k; showFilterDialog = false })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showFilterDialog = false }) { Text("Close") } }
        )
    }
}
