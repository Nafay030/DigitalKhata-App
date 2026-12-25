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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AttendanceEntity
import com.example.data.AttendanceStatus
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
import com.example.ui.theme.KhataAmberBright
import com.example.ui.theme.KhataGreenBright
import com.example.ui.theme.KhataNavy
import com.example.ui.theme.KhataRedBright
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import com.example.viewmodel.PartyWithBalance
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val IndigoAccent = Color(0xFF4F46E5)

@Composable
fun ReportsScreen(
    activeBusiness: BusinessEntity?,
    parties: List<PartyWithBalance>,
    cashEntries: List<CashEntryEntity>,
    stockItems: List<StockItemEntity>,
    bills: List<BillEntity>,
    paidBillIds: Set<Long> = emptySet(),
    staffList: List<StaffEntity>,
    allAttendance: List<AttendanceEntity> = emptyList(),
    expenses: List<ExpenseEntity>,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val bizName = activeBusiness?.name ?: "Digital Khata"

    var rangeTab by remember { mutableIntStateOf(0) } // 0 = Lifetime, 1 = This Month, 2 = Last 7 Days
    val now = remember { System.currentTimeMillis() }
    val sevenDaysAgo = remember(now) { Formatters.startOfDay(now) - 6L * 86_400_000L }

    val rangeLabel = when (rangeTab) {
        1 -> "This Month"
        2 -> "Last 7 Days"
        else -> "Lifetime"
    }

    val filteredBills = remember(bills, rangeTab, now, sevenDaysAgo) {
        when (rangeTab) {
            1 -> bills.filter { Formatters.isSameMonth(it.timestamp, now) }
            2 -> bills.filter { it.timestamp >= sevenDaysAgo }
            else -> bills
        }
    }
    val filteredExpenses = remember(expenses, rangeTab, now, sevenDaysAgo) {
        when (rangeTab) {
            1 -> expenses.filter { Formatters.isSameMonth(it.timestamp, now) }
            2 -> expenses.filter { it.timestamp >= sevenDaysAgo }
            else -> expenses
        }
    }
    val filteredCash = remember(cashEntries, rangeTab, now, sevenDaysAgo) {
        when (rangeTab) {
            1 -> cashEntries.filter { Formatters.isSameMonth(it.timestamp, now) }
            2 -> cashEntries.filter { it.timestamp >= sevenDaysAgo }
            else -> cashEntries
        }
    }

    // Core KPIs
    val visibleParties = remember(parties) { parties.filter { it.party.type != PartyType.BANK } }
    val totalGet = visibleParties.filter { it.ledgerNet > 0 }.sumOf { it.ledgerNet }
    val totalGive = visibleParties.filter { it.ledgerNet < 0 }.sumOf { -it.ledgerNet }

    val cashInAll = cashEntries.filter { it.type == CashTxType.IN }.sumOf { it.amount }
    val cashOutAll = cashEntries.filter { it.type == CashTxType.OUT }.sumOf { it.amount }
    val cashHand = cashInAll - cashOutAll

    val cashInFiltered = filteredCash.filter { it.type == CashTxType.IN }.sumOf { it.amount }
    val cashOutFiltered = filteredCash.filter { it.type == CashTxType.OUT }.sumOf { it.amount }

    val salesBills = remember(filteredBills) {
        filteredBills.filter {
            it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                it.paymentMode != BillPaymentMode.PURCHASE
        }
    }
    val totalSales = salesBills.sumOf { it.grandTotal }
    val paidSalesBills = salesBills.filter { it.id in paidBillIds }
    val creditSalesBills = salesBills.filter { it.id !in paidBillIds }
    val paidSalesTotal = paidSalesBills.sumOf { it.grandTotal }
    val paidSalesCount = paidSalesBills.size
    val creditSalesTotal = creditSalesBills.sumOf { it.grandTotal }
    val creditSalesCount = creditSalesBills.size

    val totalExpense = filteredExpenses.sumOf { it.amount }
    val netProfit = totalSales - totalExpense
    val marginPct = if (totalSales > 0.0) ((netProfit / totalSales) * 100.0).toInt() else 0

    // Stock metrics
    val stockCost = stockItems.sumOf { (it.quantity.coerceAtLeast(0.0)) * it.purchasePrice }
    val stockSaleValue = stockItems.sumOf { (it.quantity.coerceAtLeast(0.0)) * it.salePrice }
    val estStockProfit = (stockSaleValue - stockCost).coerceAtLeast(0.0)
    val lowStockCount = stockItems.count { it.quantity <= it.lowStockThreshold }

    // Staff & attendance metrics scoped to the selected range (Lifetime / This Month / Last 7 Days)
    val totalPayroll = staffList.sumOf { it.monthlySalary }
    val totalPaidSalary = staffList.sumOf { it.paidThisMonth }
    val totalDueSalary = (totalPayroll - totalPaidSalary).coerceAtLeast(0.0)
    val currentMonthPrefix = remember(now) {
        SimpleDateFormat("yyyy-MM-", Locale.US).format(Date(now))
    }
    val sevenDaysAgoKey = remember(sevenDaysAgo) {
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(sevenDaysAgo))
    }
    val activeStaffIds = remember(staffList) { staffList.map { it.id }.toSet() }
    val rangeAttendance = remember(allAttendance, rangeTab, currentMonthPrefix, sevenDaysAgoKey, activeStaffIds) {
        allAttendance.filter { att ->
            att.staffId in activeStaffIds && when (rangeTab) {
                1 -> att.dateKey.startsWith(currentMonthPrefix)
                2 -> att.dateKey >= sevenDaysAgoKey
                else -> true
            }
        }
    }
    val monthPresent = rangeAttendance.count { it.status == AttendanceStatus.PRESENT }
    val monthAbsent = rangeAttendance.count { it.status == AttendanceStatus.ABSENT }
    val monthLeave = rangeAttendance.count { it.status == AttendanceStatus.LEAVE }

    // Expense breakdown by category
    val expenseByCategory = remember(filteredExpenses) {
        filteredExpenses
            .groupBy { it.category.ifBlank { "General" } }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
    }

    // Trend chart data (Sales vs Expenses)
    val trendResult = remember(bills, expenses, rangeTab, now) {
        val allSalesBills = bills.filter {
            it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                it.paymentMode != BillPaymentMode.PURCHASE
        }
        when (rangeTab) {
            2 -> {
                val dayFmt = SimpleDateFormat("EEE", Locale.US)
                val todayStart = Formatters.startOfDay(now)
                val pts = (6 downTo 0).map { daysAgo ->
                    val start = todayStart - daysAgo * 86_400_000L
                    val end = start + 86_400_000L
                    val s = allSalesBills.filter { it.timestamp in start until end }.sumOf { it.grandTotal }
                    val e = expenses.filter { it.timestamp in start until end }.sumOf { it.amount }
                    DualBarPoint(dayFmt.format(Date(start)), s, e)
                }
                pts to "Daily (last 7 days)"
            }
            1 -> {
                val cal = Calendar.getInstance()
                val monthBills = allSalesBills.filter { Formatters.isSameMonth(it.timestamp, now) }
                val monthExp = expenses.filter { Formatters.isSameMonth(it.timestamp, now) }
                val pts = listOf(1..7 to "Wk 1", 8..14 to "Wk 2", 15..21 to "Wk 3", 22..31 to "Wk 4").map { (days, label) ->
                    val s = monthBills.filter {
                        cal.timeInMillis = it.timestamp
                        cal.get(Calendar.DAY_OF_MONTH) in days
                    }.sumOf { it.grandTotal }
                    val e = monthExp.filter {
                        cal.timeInMillis = it.timestamp
                        cal.get(Calendar.DAY_OF_MONTH) in days
                    }.sumOf { it.amount }
                    DualBarPoint(label, s, e)
                }
                pts to "Weekly (this month)"
            }
            else -> {
                val years = (allSalesBills.map { it.timestamp } + expenses.map { it.timestamp })
                    .map { ts -> Calendar.getInstance().apply { timeInMillis = ts }.get(Calendar.YEAR) }
                    .distinct()
                    .sorted()
                if (years.size > 1) {
                    val displayYears = years.takeLast(6)
                    val pts = displayYears.map { yr ->
                        val s = allSalesBills.filter {
                            Calendar.getInstance().apply { timeInMillis = it.timestamp }.get(Calendar.YEAR) == yr
                        }.sumOf { it.grandTotal }
                        val e = expenses.filter {
                            Calendar.getInstance().apply { timeInMillis = it.timestamp }.get(Calendar.YEAR) == yr
                        }.sumOf { it.amount }
                        DualBarPoint(yr.toString(), s, e)
                    }
                    pts to "Yearly (lifetime)"
                } else {
                    val mFmt = SimpleDateFormat("MMM", Locale.US)
                    val pts = (5 downTo 0).map { monthsAgo ->
                        val cal = Calendar.getInstance().apply {
                            timeInMillis = now
                            set(Calendar.DAY_OF_MONTH, 1)
                            add(Calendar.MONTH, -monthsAgo)
                        }
                        val targetY = cal.get(Calendar.YEAR)
                        val targetM = cal.get(Calendar.MONTH)
                        val s = allSalesBills.filter {
                            val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                            c.get(Calendar.YEAR) == targetY && c.get(Calendar.MONTH) == targetM
                        }.sumOf { it.grandTotal }
                        val e = expenses.filter {
                            val c = Calendar.getInstance().apply { timeInMillis = it.timestamp }
                            c.get(Calendar.YEAR) == targetY && c.get(Calendar.MONTH) == targetM
                        }.sumOf { it.amount }
                        DualBarPoint(mFmt.format(cal.time), s, e)
                    }
                    pts to "Monthly (lifetime)"
                }
            }
        }
    }
    val trendPoints = trendResult.first
    val trendSubtitle = trendResult.second

    val topPendingCustomers = remember(parties) {
        parties
            .filter { it.party.type != PartyType.BANK && it.ledgerNet > 0 }
            .sortedByDescending { it.ledgerNet }
            .take(3)
    }

    val exportFullSummaryPdf: () -> Unit = {
        ShareAndPdfHelper.shareTablePdf(
            context = context,
            fileName = "dashboard_summary_${rangeLabel.lowercase(Locale.US).replace(" ", "_")}",
            businessName = bizName,
            reportTitle = "Business Dashboard ($rangeLabel)",
            summaryLine = "Net Profit: ${Formatters.formatRs(netProfit)} | Cash in Hand: ${Formatters.formatRs(cashHand)}",
            headers = listOf("Metric", "Category", "Count / Note", "Amount"),
            rows = listOf(
                listOf("Total Sales", "Revenue", "${salesBills.size} bills", Formatters.formatRs(totalSales)),
                listOf("Total Expenses", "Outflow", "${filteredExpenses.size} entries", Formatters.formatRs(totalExpense)),
                listOf("Net Profit", "Summary", "Margin: $marginPct%", Formatters.formatRs(netProfit)),
                listOf("Cash in Hand", "Liquid", "All time net", Formatters.formatRs(cashHand)),
                listOf("You'll Get", "Parties", "Receivables", Formatters.formatRs(totalGet)),
                listOf("You'll Give", "Parties", "Payables", Formatters.formatRs(totalGive)),
                listOf("Stock Cost Value", "Inventory", "${stockItems.size} items", Formatters.formatRs(stockCost)),
                listOf("Stock Sale Value", "Inventory", "$lowStockCount low stock", Formatters.formatRs(stockSaleValue)),
                listOf("Monthly Payroll", "Staff", "${staffList.size} staff", Formatters.formatRs(totalPayroll))
            )
        )
    }

    val staffTint = if (MaterialTheme.khataColors.isDark) Color(0xFF94A3B8) else KhataNavy
    val categoryColors = listOf(KhataRedBright, KhataAmberBright, IndigoAccent, MaterialTheme.khataColors.brandAccent, Color(0xFF0EA5E9))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        KhataGradientHeader(
            title = "Dashboard & Reports",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = exportFullSummaryPdf,
                    modifier = Modifier.testTag("dashboard_export_all_pdf")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "Download full dashboard PDF",
                        tint = Color.White
                    )
                }
            }
        )

        OverlapSummaryCard(modifier = Modifier.offset(y = (-26).dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        Formatters.formatCompactRs(netProfit),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = if (netProfit >= 0) KhataGreenBright else KhataRedBright,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = if (totalSales > 0) "Net Profit ($marginPct%)" else "Sales - Expenses",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                }
                Box(modifier = Modifier.width(1.dp).height(34.dp).background(MaterialTheme.colorScheme.outline))
                Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        Formatters.formatCompactRs(cashHand),
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.khataColors.brandAccent,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        "Cash in Hand",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .offset(y = (-12).dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Range Filter Pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Lifetime", "This Month", "Last 7 Days").forEachIndexed { idx, label ->
                        val selected = rangeTab == idx
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (selected) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable { rangeTab = idx }
                                .testTag("dashboard_range_$idx")
                        ) {
                            Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) Color.White else MaterialTheme.khataColors.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 1. Profit Overview Donut Card
            item {
                VisualReportCard(
                    title = "Profit Overview",
                    subtitle = rangeLabel,
                    icon = Icons.Filled.TrendingUp,
                    tint = MaterialTheme.khataColors.brandAccent,
                    onExport = exportFullSummaryPdf,
                    pdfTag = "pdf_dashboard_summary",
                    pdfLabel = "Summary"
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        DonutBreakdownChart(
                            slices = listOf(
                                ChartSlice("Sales", totalSales, KhataGreenBright),
                                ChartSlice("Expenses", totalExpense, KhataRedBright)
                            ),
                            centerValue = Formatters.formatCompactRs(netProfit),
                            centerLabel = "Net",
                            size = 112.dp,
                            strokeWidth = 15.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ChartLegendItem(KhataGreenBright, "Sales", Formatters.formatCompactRs(totalSales))
                            ChartLegendItem(KhataRedBright, "Expenses", Formatters.formatCompactRs(totalExpense))
                            ChartLegendItem(
                                MaterialTheme.khataColors.brandAccent,
                                "Margin",
                                if (totalSales > 0) "$marginPct%" else "0%"
                            )
                        }
                    }
                }
            }

            // 2. Sales vs Expenses Bar Trend
            item {
                VisualReportCard(
                    title = "Sales vs Expenses Trend",
                    subtitle = trendSubtitle,
                    icon = Icons.Filled.BarChart,
                    tint = IndigoAccent,
                    onExport = null,
                    pdfTag = "pdf_trend_unused"
                ) {
                    DualBarTrendChart(
                        points = trendPoints,
                        firstColor = KhataGreenBright,
                        secondColor = KhataRedBright,
                        firstLabel = "Sales",
                        secondLabel = "Expenses"
                    )
                }
            }

            // 3. Party Ledger Report
            item {
                VisualReportCard(
                    title = "Party Ledger Report",
                    subtitle = "${visibleParties.size} saved parties",
                    icon = Icons.Filled.Group,
                    tint = MaterialTheme.khataColors.brandAccent,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "all_parties_report", bizName, "All Parties Summary",
                            "Receivables: ${Formatters.formatRs(totalGet)} | Payables: ${Formatters.formatRs(totalGive)}",
                            listOf("Party", "Type", "Contact", "Balance"),
                            visibleParties.map {
                                val bal = if (it.ledgerNet > 0) "Get ${Formatters.formatRs(it.ledgerNet)}"
                                else if (it.ledgerNet < 0) "Give ${Formatters.formatRs(-it.ledgerNet)}" else "0"
                                listOf(it.party.name, it.party.type, it.party.phone, bal)
                            }
                        )
                    },
                    pdfTag = "pdf_party_ledger"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardMiniMetric("You'll Get", Formatters.formatCompactRs(totalGet), KhataRedBright, Modifier.weight(1f))
                        DashboardMiniMetric("You'll Give", Formatters.formatCompactRs(totalGive), KhataGreenBright, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StackedSplitBar(
                        segments = listOf(
                            ChartSlice("Get", totalGet, KhataRedBright),
                            ChartSlice("Give", totalGive, KhataGreenBright)
                        )
                    )
                    if (topPendingCustomers.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "Top Pending Collections",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = MaterialTheme.khataColors.textMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        topPendingCustomers.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    p.party.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    Formatters.formatRs(p.ledgerNet),
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        color = KhataRedBright,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // 4. Cash Book Statement
            item {
                VisualReportCard(
                    title = "Cash Book Statement",
                    subtitle = "$rangeLabel cash flow",
                    icon = Icons.Filled.AccountBalanceWallet,
                    tint = KhataGreenBright,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "cash_statement", bizName, "Cash Book Statement ($rangeLabel)",
                            "Cash in Hand: ${Formatters.formatRs(cashHand)} | Period In: ${Formatters.formatRs(cashInFiltered)} | Out: ${Formatters.formatRs(cashOutFiltered)}",
                            listOf("Date", "Type", "Note", "Amount"),
                            filteredCash.map {
                                listOf(Formatters.formatDateOnly(it.timestamp), it.type, it.note.ifBlank { "-" }, Formatters.formatRs(it.amount))
                            }
                        )
                    },
                    pdfTag = "pdf_cash_statement"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardMiniMetric("Cash In", Formatters.formatCompactRs(cashInFiltered), KhataGreenBright, Modifier.weight(1f))
                        DashboardMiniMetric("Cash Out", Formatters.formatCompactRs(cashOutFiltered), KhataRedBright, Modifier.weight(1f))
                        DashboardMiniMetric("In Hand", Formatters.formatCompactRs(cashHand), if (cashHand >= 0) KhataGreenBright else KhataRedBright, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StackedSplitBar(
                        segments = listOf(
                            ChartSlice("In", cashInFiltered, KhataGreenBright),
                            ChartSlice("Out", cashOutFiltered, KhataRedBright)
                        )
                    )
                }
            }

            // 5. Stock Valuation Report
            item {
                VisualReportCard(
                    title = "Stock Valuation Report",
                    subtitle = "${stockItems.size} items · $lowStockCount low stock",
                    icon = Icons.Filled.Inventory2,
                    tint = KhataAmberBright,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "stock_valuation", bizName, "Stock Inventory Report",
                            "Total Items: ${stockItems.size} | Cost Value: ${Formatters.formatRs(stockCost)} | Sale Value: ${Formatters.formatRs(stockSaleValue)}",
                            listOf("Item", "Qty", "Buy Price", "Sale Price"),
                            stockItems.map {
                                listOf(it.name, Formatters.formatQty(it.quantity), Formatters.formatRs(it.purchasePrice), Formatters.formatRs(it.salePrice))
                            }
                        )
                    },
                    pdfTag = "pdf_stock_valuation"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardMiniMetric("Cost Value", Formatters.formatCompactRs(stockCost), KhataAmberBright, Modifier.weight(1f))
                        DashboardMiniMetric("Sale Value", Formatters.formatCompactRs(stockSaleValue), KhataGreenBright, Modifier.weight(1f))
                        DashboardMiniMetric("Low Stock", lowStockCount.toString(), if (lowStockCount > 0) KhataRedBright else KhataGreenBright, Modifier.weight(0.8f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StackedSplitBar(
                        segments = listOf(
                            ChartSlice("Cost", stockCost, KhataAmberBright),
                            ChartSlice("Est. Profit", estStockProfit, KhataGreenBright)
                        )
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        ChartLegendItem(KhataAmberBright, "Cost Basis")
                        ChartLegendItem(KhataGreenBright, "Est. Margin", Formatters.formatCompactRs(estStockProfit))
                    }
                }
            }

            // 6. Sales & Bills Report
            item {
                VisualReportCard(
                    title = "Sales & Bills Report",
                    subtitle = "${salesBills.size} bills · $rangeLabel",
                    icon = Icons.Filled.ReceiptLong,
                    tint = IndigoAccent,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "sales_bills_report", bizName, "Digital Bills Report ($rangeLabel)",
                            "Total: ${Formatters.formatRs(totalSales)} | Paid: ${Formatters.formatRs(paidSalesTotal)} ($paidSalesCount) | Credit: ${Formatters.formatRs(creditSalesTotal)} ($creditSalesCount)",
                            listOf("Bill#", "Date", "Customer", "Total"),
                            salesBills.map {
                                listOf("#${it.billNumber}", Formatters.formatDateOnly(it.timestamp), it.customerName.ifBlank { "Walk-in" }, Formatters.formatRs(it.grandTotal))
                            }
                        )
                    },
                    pdfTag = "pdf_sales_bills"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardMiniMetric("Total Sales", Formatters.formatCompactRs(totalSales), IndigoAccent, Modifier.weight(1f))
                        DashboardMiniMetric("Paid ($paidSalesCount)", Formatters.formatCompactRs(paidSalesTotal), KhataGreenBright, Modifier.weight(1f))
                        DashboardMiniMetric("Credit ($creditSalesCount)", Formatters.formatCompactRs(creditSalesTotal), KhataAmberBright, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StackedSplitBar(
                        segments = listOf(
                            ChartSlice("Paid", paidSalesTotal, KhataGreenBright),
                            ChartSlice("Credit", creditSalesTotal, KhataAmberBright)
                        )
                    )
                }
            }

            // 7. Expense Report
            item {
                VisualReportCard(
                    title = "Expense Report",
                    subtitle = "${filteredExpenses.size} entries · ${Formatters.formatCompactRs(totalExpense)}",
                    icon = Icons.Filled.Payments,
                    tint = KhataRedBright,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "expenses_report", bizName, "Expense Report ($rangeLabel)",
                            "Total Expenses: ${Formatters.formatRs(totalExpense)}",
                            listOf("Date", "Title", "Category", "Amount"),
                            filteredExpenses.map {
                                listOf(Formatters.formatDateOnly(it.timestamp), it.title, it.category, Formatters.formatRs(it.amount))
                            }
                        )
                    },
                    pdfTag = "pdf_expenses"
                ) {
                    if (expenseByCategory.isEmpty()) {
                        Text(
                            "No expenses recorded for $rangeLabel.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.khataColors.textMuted
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            expenseByCategory.forEachIndexed { idx, (cat, amt) ->
                                val frac = if (totalExpense > 0) (amt / totalExpense).toFloat() else 0f
                                val pct = if (totalExpense > 0) ((amt / totalExpense) * 100).toInt() else 0
                                CategoryProgressRow(
                                    label = cat,
                                    amountText = Formatters.formatCompactRs(amt),
                                    percent = pct,
                                    fraction = frac,
                                    color = categoryColors[idx % categoryColors.size]
                                )
                            }
                        }
                    }
                }
            }

            // 8. Staff Payroll & Attendance Report
            item {
                VisualReportCard(
                    title = "Staff Payroll & Attendance",
                    subtitle = "${staffList.size} staff · Monthly payroll",
                    icon = Icons.Filled.Badge,
                    tint = staffTint,
                    onExport = {
                        ShareAndPdfHelper.shareTablePdf(
                            context, "staff_payroll_report", bizName, "Staff & Payroll Report",
                            "Total Staff: ${staffList.size} | Monthly Payroll: ${Formatters.formatRs(totalPayroll)} | Paid: ${Formatters.formatRs(totalPaidSalary)}",
                            listOf("Name", "Role", "Salary", "Paid"),
                            staffList.map {
                                listOf(it.name, it.role, Formatters.formatRs(it.monthlySalary), Formatters.formatRs(it.paidThisMonth))
                            }
                        )
                    },
                    pdfTag = "pdf_staff_payroll"
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DashboardMiniMetric("Payroll", Formatters.formatCompactRs(totalPayroll), staffTint, Modifier.weight(1f))
                        DashboardMiniMetric("Paid", Formatters.formatCompactRs(totalPaidSalary), KhataGreenBright, Modifier.weight(1f))
                        DashboardMiniMetric("Due", Formatters.formatCompactRs(totalDueSalary), KhataAmberBright, Modifier.weight(1f))
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    StackedSplitBar(
                        segments = listOf(
                            ChartSlice("Paid", totalPaidSalary, KhataGreenBright),
                            ChartSlice("Due", totalDueSalary, KhataAmberBright)
                        )
                    )
                    if (monthPresent + monthAbsent + monthLeave > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Attendance ($rangeLabel)",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.khataColors.textMuted,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Text(
                                "${monthPresent}P · ${monthAbsent}A · ${monthLeave}L",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        StackedSplitBar(
                            height = 7.dp,
                            segments = listOf(
                                ChartSlice("P", monthPresent.toDouble(), KhataGreenBright),
                                ChartSlice("A", monthAbsent.toDouble(), KhataRedBright),
                                ChartSlice("L", monthLeave.toDouble(), KhataAmberBright)
                            )
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) }
        }
    }
}

@Composable
private fun VisualReportCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onExport: (() -> Unit)?,
    pdfTag: String,
    pdfLabel: String = "PDF",
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(tint.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(21.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                        color = MaterialTheme.khataColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (onExport != null) {
                    DashboardPdfButton(onClick = onExport, testTag = pdfTag, label = pdfLabel)
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
