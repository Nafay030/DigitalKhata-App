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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Schedule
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
import com.example.data.displayCode
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataPillFab
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillBookScreen(
    activeBusiness: BusinessEntity?,
    bills: List<BillEntity>,
    paidBillIds: Set<Long> = emptySet(),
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
    var paymentFilter by remember { mutableStateOf("ALL") } // ALL, PENDING, PAID, CASH_IN, CREDIT, PURCHASE, PAYMENT_REQUEST
    var showFilterDialog by remember { mutableStateOf(false) }

    val filtered = remember(bills, paidBillIds, searchQuery, startDate, endDate, paymentFilter) {
        bills.filter { bill ->
            val q = searchQuery.trim().lowercase()
            val matchQuery = q.isBlank() ||
                bill.displayCode(false).lowercase().contains(q) ||
                bill.displayCode(true).lowercase().contains(q) ||
                bill.customerName.lowercase().contains(q) ||
                bill.notes.lowercase().contains(q)
            val matchStart = startDate == null || bill.timestamp >= Formatters.startOfDay(startDate!!)
            val matchEnd = endDate == null || bill.timestamp <= Formatters.startOfDay(endDate!!) + 86_399_999L
            val matchPay = when (paymentFilter) {
                "ALL" -> true
                "PENDING" -> bill.id !in paidBillIds
                "PAID" -> bill.id in paidBillIds
                else -> bill.paymentMode == paymentFilter
            }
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
                        style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold)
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
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "Start date", tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = startDate?.let { Formatters.formatDateOnly(it) } ?: "Start Date",
                            style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.SemiBold)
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
                        Icon(Icons.Filled.CalendarMonth, contentDescription = "End date", tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = endDate?.let { Formatters.formatDateOnly(it) } ?: "End Date",
                            style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.SemiBold)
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
                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.SemiBold),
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
                            listOf(it.displayCode(), Formatters.formatDateOnly(it.timestamp), it.customerName.ifBlank { "Walk-in" }, Formatters.formatRs(it.grandTotal))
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
                val pendingBills = remember(filtered, paidBillIds) {
                    filtered.filter { it.id !in paidBillIds }
                }
                val paidBills = remember(filtered, paidBillIds) {
                    filtered.filter { it.id in paidBillIds }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (pendingBills.isNotEmpty()) {
                        item(key = "bills_section_pending") {
                            BillSectionHeader(
                                title = "Pending",
                                count = pendingBills.size,
                                accentColor = MaterialTheme.khataColors.negative,
                                bgColor = MaterialTheme.khataColors.redSoft,
                                isPending = true
                            )
                        }
                        items(pendingBills, key = { it.id }) { bill ->
                            BillListRow(bill = bill, isPaid = false, onClick = { onOpenBill(bill.id) })
                            HorizontalDivider(color = MaterialTheme.khataColors.divider)
                        }
                    }

                    if (paidBills.isNotEmpty()) {
                        if (pendingBills.isNotEmpty()) {
                            item(key = "bills_spacer_paid") {
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                        }
                        item(key = "bills_section_paid") {
                            BillSectionHeader(
                                title = "Paid",
                                count = paidBills.size,
                                accentColor = MaterialTheme.khataColors.positive,
                                bgColor = MaterialTheme.khataColors.greenSoft,
                                isPending = false
                            )
                        }
                        items(paidBills, key = { it.id }) { bill ->
                            BillListRow(bill = bill, isPaid = true, onClick = { onOpenBill(bill.id) })
                            HorizontalDivider(color = MaterialTheme.khataColors.divider)
                        }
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
                        "PENDING" to "Pending only",
                        "PAID" to "Paid only",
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

@Composable
private fun BillSectionHeader(
    title: String,
    count: Int,
    accentColor: Color,
    bgColor: Color,
    isPending: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (isPending) Icons.Filled.Schedule else Icons.Filled.CheckCircle,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                color = accentColor
            ),
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = accentColor.copy(alpha = 0.14f)
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                ),
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun BillListRow(
    bill: BillEntity,
    isPaid: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = bill.displayCode(),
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
                        border = BorderStroke(1.dp, MaterialTheme.khataColors.negative.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Person, contentDescription = null, tint = MaterialTheme.khataColors.negative, modifier = Modifier.size(12.dp))
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(bill.customerName, style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.khataColors.negative))
                        }
                    }
                }
                if (isPaid) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = KhataGreen
                    ) {
                        Text(
                            text = if (bill.paymentMode == BillPaymentMode.CASH_IN) "Cash In · Paid" else "Paid",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    val label = when (bill.paymentMode) {
                        BillPaymentMode.CREDIT -> "Credit"
                        BillPaymentMode.PAYMENT_REQUEST -> "Payment Due"
                        BillPaymentMode.PURCHASE -> "Purchase"
                        else -> "Pending"
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.khataColors.redSoft
                    ) {
                        Text(
                            text = if (label == "Pending") "Pending" else "$label · Pending",
                            style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.SemiBold),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
        Text(
            text = Formatters.formatRs(bill.grandTotal),
            style = MaterialTheme.typography.titleMedium.copy(
                color = if (isPaid) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative,
                fontWeight = FontWeight.Bold
            )
        )
    }
}
