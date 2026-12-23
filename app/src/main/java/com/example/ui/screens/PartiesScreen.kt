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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BusinessEntity
import com.example.data.PartyType
import com.example.data.PaymentAccountEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InitialAvatar
import com.example.ui.components.KhataHeaderBrush
import com.example.ui.components.KhataPillFab
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.PaymentAccountDraft
import com.example.ui.components.PaymentAccountFormDialog
import com.example.ui.components.QuickBooksStrip
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandTabAmber
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.KhataRed
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import com.example.viewmodel.PartyWithBalance
import com.example.viewmodel.Screen

@Composable
fun PartiesScreen(
    initialTab: Int,
    activeBusiness: BusinessEntity?,
    parties: List<PartyWithBalance>,
    hideBalance: Boolean,
    onToggleHideBalance: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenBusinessSwitcher: () -> Unit,
    onNavigate: (Screen) -> Unit,
    onAddParty: (
        name: String,
        phone: String,
        accountNumber: String,
        type: String,
        paymentAccounts: List<PaymentAccountEntity>
    ) -> Unit,
    onRequestPayment: (partyId: Long, partyName: String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") } // ALL, GET, GIVE, HIGHEST
    var showFilterDialog by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }

    val tabLabels = listOf("Customers", "Suppliers", "Banks", "All")

    val tabParties = remember(parties, selectedTab) {
        when (selectedTab) {
            0 -> parties.filter { it.party.type == PartyType.CUSTOMER }
            1 -> parties.filter { it.party.type == PartyType.SUPPLIER }
            2 -> parties.filter { it.party.type == PartyType.BANK }
            else -> parties
        }
    }

    val filteredParties = remember(tabParties, searchQuery, filterMode) {
        var result = tabParties
        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim().lowercase()
            result = result.filter {
                it.party.name.lowercase().contains(q) ||
                    it.party.phone.lowercase().contains(q) ||
                    it.party.accountNumber.lowercase().contains(q)
            }
        }
        when (filterMode) {
            "GET" -> result.filter { it.party.type != PartyType.BANK && it.ledgerNet > 0 }
            "GIVE" -> result.filter { it.party.type != PartyType.BANK && it.ledgerNet < 0 }
            "HIGHEST" -> result.sortedByDescending {
                if (it.party.type == PartyType.BANK) kotlin.math.abs(it.bankBalance) else kotlin.math.abs(it.ledgerNet)
            }
            else -> result
        }
    }

    val isBanksTab = selectedTab == 2
    val leftSummaryValue = if (isBanksTab) {
        tabParties.sumOf { it.totalInThisMonth }
    } else {
        tabParties.filter { it.party.type != PartyType.BANK && it.ledgerNet < 0 }.sumOf { -it.ledgerNet }
    }
    val rightSummaryValue = if (isBanksTab) {
        tabParties.sumOf { it.bankBalance }
    } else {
        tabParties.filter { it.party.type != PartyType.BANK && it.ledgerNet > 0 }.sumOf { it.ledgerNet }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Gradient Header with Business Dropdown + Bulk Reminder + Tabs
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KhataHeaderBrush)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onOpenDrawer, modifier = Modifier.testTag("parties_menu_button")) {
                        Icon(Icons.Filled.Menu, contentDescription = "Menu", tint = Color.White)
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenBusinessSwitcher)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = activeBusiness?.name ?: "My Business",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Switch business",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    // Bulk Reminder pill button (offline shareable summary)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFD6E9F8),
                        border = BorderStroke(1.dp, Color(0xFF9AC5E8)),
                        modifier = Modifier
                            .padding(end = 10.dp)
                            .height(40.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                val dueList = parties.filter { it.party.type == PartyType.CUSTOMER && it.ledgerNet > 0 }
                                if (dueList.isEmpty()) {
                                    ShareAndPdfHelper.shareText(
                                        context,
                                        "Payment Reminders",
                                        "No pending customer receivables in ${activeBusiness?.name ?: "Digital Khata"}."
                                    )
                                } else {
                                    val sb = StringBuilder("Payment Reminders - ${activeBusiness?.name ?: "Digital Khata"}\n\n")
                                    dueList.forEach {
                                        sb.append("• ${it.party.name}: ${Formatters.formatRs(it.ledgerNet)} pending\n")
                                    }
                                    ShareAndPdfHelper.shareText(context, "Bulk Payment Reminder", sb.toString())
                                }
                            }
                            .testTag("bulk_reminder_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Bulk Reminder",
                                tint = Color(0xFF1B4F72),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "REMINDER",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF1B4F72)
                                )
                            )
                        }
                    }
                }

                // Horizontal Tabs with amber underline indicator
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp)
                ) {
                    tabLabels.forEachIndexed { index, label ->
                        val selected = selectedTab == index
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable {
                                    selectedTab = index
                                    filterMode = "ALL"
                                }
                                .testTag("party_tab_${label.lowercase()}"),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.78f)
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.85f)
                                    .height(3.5.dp)
                                    .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp))
                                    .background(if (selected) BrandTabAmber else Color.Transparent)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(34.dp))
            }

            // Overlapping Summary Card
            OverlapSummaryCard(modifier = Modifier.offset(y = (-24).dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = if (hideBalance) "Show Balance" else "Hide Balance",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KhataRed,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onToggleHideBalance)
                            .padding(vertical = 2.dp, horizontal = 2.dp)
                            .testTag("toggle_hide_balance")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate(Screen.Reports) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (hideBalance) "••••••" else Formatters.formatRs(leftSummaryValue),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = KhataGreen,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (isBanksTab) "Total in for ${Formatters.formatMonthName().take(3)}" else "You'll Give",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.khataColors.textSecondary
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(38.dp)
                                .background(MaterialTheme.khataColors.divider)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (hideBalance) "••••••" else Formatters.formatRs(rightSummaryValue),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = if (isBanksTab && rightSummaryValue >= 0) KhataGreen else KhataRed,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Text(
                                text = if (isBanksTab) "Bank Balance" else "You'll Get",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.khataColors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Open reports",
                            tint = KhataRed
                        )
                    }
                }
            }

            // Quick Books Strip (Cash, Stock, Bill, Staff, Recycle Bin)
            QuickBooksStrip(
                onCashBook = { onNavigate(Screen.CashBook) },
                onStockBook = { onNavigate(Screen.StockBook) },
                onBillBook = { onNavigate(Screen.BillBook) },
                onStaffBook = { onNavigate(Screen.StaffBook) },
                onRecycleBin = { onNavigate(Screen.RecycleBin) },
                modifier = Modifier.offset(y = (-12).dp)
            )

            // Search + Filter + PDF
            val noun = when (selectedTab) {
                0 -> "Customers"
                1 -> "Suppliers"
                2 -> "Banks"
                else -> "Parties"
            }
            SearchFilterPdfRow(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "${tabParties.size} $noun",
                onFilterClick = { showFilterDialog = true },
                filterActive = filterMode != "ALL",
                onPdfClick = {
                    val rows = filteredParties.map { item ->
                        val status = if (item.party.type == PartyType.BANK) {
                            "Balance ${Formatters.formatRs(item.bankBalance)}"
                        } else if (item.ledgerNet > 0) {
                            "You'll Get ${Formatters.formatRs(item.ledgerNet)}"
                        } else if (item.ledgerNet < 0) {
                            "You'll Give ${Formatters.formatRs(-item.ledgerNet)}"
                        } else {
                            "Settled"
                        }
                        listOf(item.party.name, item.party.type, item.party.phone.ifBlank { item.party.accountNumber }, status)
                    }
                    ShareAndPdfHelper.shareTablePdf(
                        context = context,
                        fileName = "parties_${noun.lowercase()}",
                        businessName = activeBusiness?.name ?: "Digital Khata",
                        reportTitle = "$noun Ledger Report",
                        summaryLine = "Total Records: ${filteredParties.size}",
                        headers = listOf("Name", "Type", "Phone/Acc", "Balance"),
                        rows = rows
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Party List
            if (filteredParties.isEmpty()) {
                EmptyStateView(
                    icon = if (isBanksTab) Icons.Filled.AccountBalance else Icons.Filled.Group,
                    title = "No $noun yet",
                    subtitle = "Tap the button below to add your first ${noun.dropLast(1).lowercase()} and start tracking balances offline.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                val pendingParties = remember(filteredParties) {
                    filteredParties.filter {
                        it.party.type != PartyType.BANK && kotlin.math.abs(it.ledgerNet) > 0.01
                    }
                }
                val paidParties = remember(filteredParties) {
                    filteredParties.filter {
                        it.party.type != PartyType.BANK && kotlin.math.abs(it.ledgerNet) <= 0.01
                    }
                }
                val bankParties = remember(filteredParties) {
                    filteredParties.filter { it.party.type == PartyType.BANK }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    if (isBanksTab) {
                        items(filteredParties, key = { it.party.id }) { item ->
                            PartyListRow(
                                item = item,
                                hideBalance = hideBalance,
                                onClick = { onNavigate(Screen.PartyDetail(item.party.id)) },
                                onActionClick = {}
                            )
                            HorizontalDivider(
                                color = MaterialTheme.khataColors.divider,
                                modifier = Modifier.padding(start = 74.dp, end = 16.dp)
                            )
                        }
                    } else {
                        if (pendingParties.isNotEmpty()) {
                            item(key = "section_pending") {
                                PartySectionHeader(
                                    title = "Pending",
                                    count = pendingParties.size,
                                    accentColor = KhataRed,
                                    bgColor = MaterialTheme.khataColors.redSoft,
                                    isPending = true
                                )
                            }
                            items(pendingParties, key = { it.party.id }) { item ->
                                PartyListRow(
                                    item = item,
                                    hideBalance = hideBalance,
                                    onClick = { onNavigate(Screen.PartyDetail(item.party.id)) },
                                    onActionClick = {
                                        val isCustomerDue = item.party.type == PartyType.CUSTOMER && item.ledgerNet > 0.01
                                        val isSupplierDue = item.party.type == PartyType.SUPPLIER && item.ledgerNet < -0.01
                                        if (isCustomerDue || isSupplierDue) {
                                            onRequestPayment(item.party.id, item.party.name)
                                        } else {
                                            val balText = "Update from ${activeBusiness?.name ?: "Digital Khata"}: Rs ${Formatters.formatAmount(kotlin.math.abs(item.ledgerNet))} balance on your account."
                                            ShareAndPdfHelper.shareText(context, "Ledger Update - ${item.party.name}", balText)
                                        }
                                    }
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.khataColors.divider,
                                    modifier = Modifier.padding(start = 74.dp, end = 16.dp)
                                )
                            }
                        }

                        if (paidParties.isNotEmpty()) {
                            if (pendingParties.isNotEmpty()) {
                                item(key = "spacer_paid") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }
                            item(key = "section_paid") {
                                PartySectionHeader(
                                    title = "Paid",
                                    count = paidParties.size,
                                    accentColor = KhataGreen,
                                    bgColor = MaterialTheme.khataColors.greenSoft,
                                    isPending = false
                                )
                            }
                            items(paidParties, key = { it.party.id }) { item ->
                                PartyListRow(
                                    item = item,
                                    hideBalance = hideBalance,
                                    onClick = { onNavigate(Screen.PartyDetail(item.party.id)) },
                                    onActionClick = {}
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.khataColors.divider,
                                    modifier = Modifier.padding(start = 74.dp, end = 16.dp)
                                )
                            }
                        }

                        if (bankParties.isNotEmpty()) {
                            if (pendingParties.isNotEmpty() || paidParties.isNotEmpty()) {
                                item(key = "spacer_banks") {
                                    Spacer(modifier = Modifier.height(10.dp))
                                }
                            }
                            item(key = "section_banks") {
                                PartySectionHeader(
                                    title = "Banks",
                                    count = bankParties.size,
                                    accentColor = BrandOrange,
                                    bgColor = MaterialTheme.khataColors.peachTint,
                                    isBank = true
                                )
                            }
                            items(bankParties, key = { it.party.id }) { item ->
                                PartyListRow(
                                    item = item,
                                    hideBalance = hideBalance,
                                    onClick = { onNavigate(Screen.PartyDetail(item.party.id)) },
                                    onActionClick = {}
                                )
                                HorizontalDivider(
                                    color = MaterialTheme.khataColors.divider,
                                    modifier = Modifier.padding(start = 74.dp, end = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom-right pill FAB
        val fabText = when (selectedTab) {
            0 -> "ADD CUSTOMER"
            1 -> "ADD SUPPLIER"
            2 -> "ADD BANK"
            else -> "ADD PARTY"
        }
        KhataPillFab(
            text = fabText,
            icon = if (isBanksTab) Icons.Filled.AccountBalance else Icons.Filled.PersonAdd,
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 16.dp, bottom = 16.dp),
            tag = "add_party_fab"
        )
    }

    if (showAddDialog) {
        AddPartyDialog(
            defaultType = when (selectedTab) {
                1 -> PartyType.SUPPLIER
                2 -> PartyType.BANK
                else -> PartyType.CUSTOMER
            },
            onDismiss = { showAddDialog = false },
            onSave = { name, phone, accNo, type, accounts ->
                showAddDialog = false
                onAddParty(name, phone, accNo, type, accounts)
            }
        )
    }

    if (showFilterDialog) {
        val options = listOf(
            "ALL" to "All entries",
            "GET" to "You'll Get (Receivables)",
            "GIVE" to "You'll Give (Payables)",
            "HIGHEST" to "Highest balance first"
        )
        AlertDialog(
            onDismissRequest = { showFilterDialog = false },
            title = { Text("Filter Parties", fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    options.forEach { (key, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    filterMode = key
                                    showFilterDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = filterMode == key, onClick = {
                                filterMode = key
                                showFilterDialog = false
                            })
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFilterDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun PartySectionHeader(
    title: String,
    count: Int,
    accentColor: Color,
    bgColor: Color,
    isPending: Boolean = false,
    isBank: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("party_section_${title.lowercase()}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = when {
                isBank -> Icons.Filled.AccountBalance
                isPending -> Icons.Filled.Schedule
                else -> Icons.Filled.CheckCircle
            },
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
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
private fun PartyListRow(
    item: PartyWithBalance,
    hideBalance: Boolean,
    onClick: () -> Unit,
    onActionClick: () -> Unit
) {
    val isBank = item.party.type == PartyType.BANK
    val displayAmount = if (isBank) item.bankBalance else kotlin.math.abs(item.ledgerNet)
    val isPositiveRed = if (isBank) item.bankBalance < 0 else item.ledgerNet > 0
    val amountColor = when {
        isBank -> if (item.bankBalance >= 0) KhataGreen else KhataRed
        item.ledgerNet > 0.01 -> KhataRed
        item.ledgerNet < -0.01 -> KhataGreen
        else -> KhataGreen
    }
    val subStatus = when {
        isBank -> "Balance"
        item.ledgerNet > 0.01 -> "You'll Get"
        item.ledgerNet < -0.01 -> "You'll Give"
        else -> "Paid"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .testTag("party_row_${item.party.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InitialAvatar(
            name = item.party.name,
            bgColor = if (isBank) MaterialTheme.khataColors.avatarCool else MaterialTheme.khataColors.avatarWarm,
            textColor = if (isBank) Color(0xFF42A5F5) else KhataRed,
            size = 46.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isBank && item.party.accountNumber.isNotBlank()) {
                    "${item.party.name} - ${item.party.accountNumber}"
                } else {
                    item.party.name
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = Formatters.formatRelativeDateTime(item.lastTxTime),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.khataColors.textMuted
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = if (hideBalance) "••••" else Formatters.formatRs(displayAmount),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = amountColor,
                    fontWeight = FontWeight.Bold
                )
            )
            if (!isBank && kotlin.math.abs(item.ledgerNet) > 0.01) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.dp, if (isPositiveRed) KhataRed else KhataGreen),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onActionClick)
                ) {
                    Text(
                        text = if (isPositiveRed) "Request" else "Send",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isPositiveRed) KhataRed else KhataGreen,
                            fontWeight = FontWeight.SemiBold
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            } else if (!isBank) {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.khataColors.greenSoft
                ) {
                    Text(
                        text = "Paid",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KhataGreen,
                            fontWeight = FontWeight.Bold
                        ),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
            } else {
                Text(
                    text = subStatus,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.khataColors.textSecondary
                )
            }
        }
    }
}

@Composable
fun AddPartyDialog(
    defaultType: String,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        phone: String,
        accountNumber: String,
        type: String,
        paymentAccounts: List<PaymentAccountEntity>
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(defaultType) }
    var error by remember { mutableStateOf<String?>(null) }

    val draftAccounts = remember { mutableStateListOf<PaymentAccountDraft>() }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var editingAccountIdx by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = when (type) {
                    PartyType.SUPPLIER -> "Add Supplier"
                    PartyType.BANK -> "Add Bank Account"
                    else -> "Add Customer"
                },
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        PartyType.CUSTOMER to "Customer",
                        PartyType.SUPPLIER to "Supplier",
                        PartyType.BANK to "Bank"
                    ).forEach { (key, label) ->
                        val active = type == key
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (active) BrandOrange else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { type = key }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (active) Color.White else MaterialTheme.khataColors.textSecondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = { Text(if (type == PartyType.BANK) "Bank Name" else "Party Name") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth().testTag("party_name_input")
                )
                if (type == PartyType.BANK) {
                    OutlinedTextField(
                        value = accountNumber,
                        onValueChange = { accountNumber = it },
                        label = { Text("Account Number / Tag") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone Number (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    HorizontalDivider(color = MaterialTheme.khataColors.divider)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Payment Details (${draftAccounts.size})",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    draftAccounts.forEachIndexed { idx, acct ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.khataColors.subtle,
                            border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, top = 6.dp, bottom = 6.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = acct.bankName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (acct.accountHolderName.isNotBlank()) {
                                        Text(
                                            text = acct.accountHolderName,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.khataColors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = acct.accountNumber,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.khataColors.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                IconButton(
                                    onClick = { editingAccountIdx = idx },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit payment detail",
                                        tint = BrandOrange,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { draftAccounts.removeAt(idx) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove payment detail",
                                        tint = KhataRed,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showAddAccountDialog = true },
                        border = BorderStroke(1.dp, BrandOrange),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_party_payment_detail_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (draftAccounts.isEmpty()) "Add Payment Detail" else "Add Another Account",
                            color = BrandOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "Name is required"
                    } else {
                        val accountsToSave = if (type == PartyType.BANK) emptyList() else {
                            draftAccounts.map {
                                PaymentAccountEntity(
                                    businessId = 0,
                                    partyId = null,
                                    bankName = it.bankName,
                                    accountHolderName = it.accountHolderName,
                                    accountNumber = it.accountNumber
                                )
                            }
                        }
                        onSave(name, phone, accountNumber, type, accountsToSave)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                modifier = Modifier.testTag("save_party_button")
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showAddAccountDialog) {
        PaymentAccountFormDialog(
            title = "Add Payment Detail",
            onDismiss = { showAddAccountDialog = false },
            onSave = { bank, holder, number ->
                draftAccounts.add(PaymentAccountDraft(bank, holder, number))
                showAddAccountDialog = false
            }
        )
    }

    editingAccountIdx?.let { idx ->
        if (idx in draftAccounts.indices) {
            val current = draftAccounts[idx]
            PaymentAccountFormDialog(
                title = "Edit Payment Detail",
                initialBankName = current.bankName,
                initialHolderName = current.accountHolderName,
                initialAccountNumber = current.accountNumber,
                confirmLabel = "Update",
                onDismiss = { editingAccountIdx = null },
                onSave = { bank, holder, number ->
                    draftAccounts[idx] = PaymentAccountDraft(bank, holder, number)
                    editingAccountIdx = null
                }
            )
        }
    }
}
