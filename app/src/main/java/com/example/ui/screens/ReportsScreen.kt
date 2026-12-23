package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.BillPaymentMode
import com.example.data.BusinessEntity
import com.example.data.CashEntryEntity
import com.example.data.CashTxType
import com.example.data.ExpenseEntity
import com.example.data.PartyType
import com.example.data.StaffEntity
import com.example.data.StockItemEntity
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.KhataNavy
import com.example.ui.theme.KhataRed
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import com.example.viewmodel.PartyWithBalance

@Composable
fun ReportsScreen(
    activeBusiness: BusinessEntity?,
    parties: List<PartyWithBalance>,
    cashEntries: List<CashEntryEntity>,
    stockItems: List<StockItemEntity>,
    bills: List<BillEntity>,
    staffList: List<StaffEntity>,
    expenses: List<ExpenseEntity>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val bizName = activeBusiness?.name ?: "Digital Khata"

    val totalGet = parties.filter { it.party.type != PartyType.BANK && it.ledgerNet > 0 }.sumOf { it.ledgerNet }
    val totalGive = parties.filter { it.party.type != PartyType.BANK && it.ledgerNet < 0 }.sumOf { -it.ledgerNet }
    val totalBank = parties.filter { it.party.type == PartyType.BANK }.sumOf { it.bankBalance }

    val cashIn = cashEntries.filter { it.type == CashTxType.IN }.sumOf { it.amount }
    val cashOut = cashEntries.filter { it.type == CashTxType.OUT }.sumOf { it.amount }
    val cashHand = cashIn - cashOut

    val totalSales = bills.filter {
        it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
            it.paymentMode != BillPaymentMode.PURCHASE
    }.sumOf { it.grandTotal }
    val totalExpense = expenses.sumOf { it.amount }
    val netProfit = totalSales - totalExpense
    val stockCost = stockItems.sumOf { it.quantity * it.purchasePrice }
    val totalPayroll = staffList.sumOf { it.monthlySalary }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(title = "Reports & PDF Export", onBack = onBack)

        OverlapSummaryCard(modifier = Modifier.offset(y = (-28).dp)) {
            Row(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Formatters.formatRs(netProfit), style = MaterialTheme.typography.titleLarge.copy(color = if (netProfit >= 0) KhataGreen else KhataRed, fontWeight = FontWeight.Bold))
                    Text("Sales - Expenses", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
                }
                Box(modifier = Modifier.width(1.dp).height(34.dp).background(MaterialTheme.colorScheme.outline))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Formatters.formatRs(cashHand + totalBank), style = MaterialTheme.typography.titleLarge.copy(color = BrandOrange, fontWeight = FontWeight.Bold))
                    Text("Liquid Cash + Bank", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                ReportPdfCard(
                    title = "Party Ledger Report",
                    metrics = "You'll Get: ${Formatters.formatRs(totalGet)}  ·  You'll Give: ${Formatters.formatRs(totalGive)}",
                    icon = Icons.Filled.Group,
                    tint = BrandOrange,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "all_parties_report", bizName, "All Parties Summary",
                            "Receivables: ${Formatters.formatRs(totalGet)} | Payables: ${Formatters.formatRs(totalGive)}",
                            listOf("Party", "Type", "Contact", "Balance"),
                            parties.map {
                                val bal = if (it.party.type == PartyType.BANK) Formatters.formatRs(it.bankBalance)
                                else if (it.ledgerNet > 0) "Get ${Formatters.formatRs(it.ledgerNet)}"
                                else if (it.ledgerNet < 0) "Give ${Formatters.formatRs(-it.ledgerNet)}" else "0"
                                listOf(it.party.name, it.party.type, it.party.phone.ifBlank { it.party.accountNumber }, bal)
                            }
                        )
                    }
                )
            }
            item {
                ReportPdfCard(
                    title = "Cash Book Statement",
                    metrics = "In: ${Formatters.formatRs(cashIn)}  ·  Out: ${Formatters.formatRs(cashOut)}",
                    icon = Icons.Filled.AccountBalanceWallet,
                    tint = KhataGreen,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "cash_statement", bizName, "Cash Book Statement",
                            "Cash in Hand: ${Formatters.formatRs(cashHand)}",
                            listOf("Date", "Type", "Note", "Amount"),
                            cashEntries.map { listOf(Formatters.formatDateOnly(it.timestamp), it.type, it.note.ifBlank { "-" }, Formatters.formatRs(it.amount)) }
                        )
                    }
                )
            }
            item {
                ReportPdfCard(
                    title = "Stock Valuation Report",
                    metrics = "${stockItems.size} items  ·  Cost Value: ${Formatters.formatRs(stockCost)}",
                    icon = Icons.Filled.Inventory2,
                    tint = Color(0xFFD97706),
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "stock_valuation", bizName, "Stock Inventory Report",
                            "Total Items: ${stockItems.size} | Value: ${Formatters.formatRs(stockCost)}",
                            listOf("Item", "Qty", "Buy Price", "Sale Price"),
                            stockItems.map { listOf(it.name, Formatters.formatQty(it.quantity), Formatters.formatRs(it.purchasePrice), Formatters.formatRs(it.salePrice)) }
                        )
                    }
                )
            }
            item {
                ReportPdfCard(
                    title = "Sales & Bills Report",
                    metrics = "${bills.size} bills  ·  Total: ${Formatters.formatRs(totalSales)}",
                    icon = Icons.Filled.ReceiptLong,
                    tint = Color(0xFF4F46E5),
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "sales_bills_report", bizName, "Digital Bills Report",
                            "Total Bills: ${bills.size} | Total Sales: ${Formatters.formatRs(totalSales)}",
                            listOf("Bill#", "Date", "Customer", "Total"),
                            bills.map { listOf("#${it.billNumber}", Formatters.formatDateOnly(it.timestamp), it.customerName.ifBlank { "Walk-in" }, Formatters.formatRs(it.grandTotal)) }
                        )
                    }
                )
            }
            item {
                ReportPdfCard(
                    title = "Expense Report",
                    metrics = "${expenses.size} entries  ·  Total: ${Formatters.formatRs(totalExpense)}",
                    icon = Icons.Filled.Payments,
                    tint = KhataRed,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "expenses_report", bizName, "Expense Report",
                            "Total Expenses: ${Formatters.formatRs(totalExpense)}",
                            listOf("Date", "Title", "Category", "Amount"),
                            expenses.map { listOf(Formatters.formatDateOnly(it.timestamp), it.title, it.category, Formatters.formatRs(it.amount)) }
                        )
                    }
                )
            }
            item {
                ReportPdfCard(
                    title = "Staff Payroll Report",
                    metrics = "${staffList.size} staff  ·  Monthly Payroll: ${Formatters.formatRs(totalPayroll)}",
                    icon = Icons.Filled.Badge,
                    tint = if (MaterialTheme.khataColors.isDark) Color(0xFF94A3B8) else KhataNavy,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "staff_payroll_report", bizName, "Staff & Payroll Report",
                            "Total Staff: ${staffList.size} | Monthly Payroll: ${Formatters.formatRs(totalPayroll)}",
                            listOf("Name", "Role", "Salary", "Paid"),
                            staffList.map { listOf(it.name, it.role, Formatters.formatRs(it.monthlySalary), Formatters.formatRs(it.paidThisMonth)) }
                        )
                    }
                )
            }
            item { Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) }
        }
    }
}

@Composable
private fun ReportPdfCard(
    title: String,
    metrics: String,
    icon: ImageVector,
    tint: Color,
    onExport: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onExport)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp)).background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                Text(metrics, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
            }
            Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export PDF", tint = KhataRed, modifier = Modifier.size(24.dp))
        }
    }
}
