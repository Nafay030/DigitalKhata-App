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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BusinessEntity
import com.example.data.CashEntryEntity
import com.example.data.CashTxType
import com.example.ui.components.AmountNoteDialog
import com.example.ui.components.DualBottomActionButtons
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper

@Composable
fun CashBookScreen(
    activeBusiness: BusinessEntity?,
    entries: List<CashEntryEntity>,
    onBack: () -> Unit,
    onAddEntry: (amount: Double, type: String, note: String) -> Unit,
    onUpdateEntry: (CashEntryEntity) -> Unit,
    onDeleteEntry: (Long) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var searchQuery by remember { mutableStateOf("") }
    var dialogType by remember { mutableStateOf<String?>(null) }
    var editingEntry by remember { mutableStateOf<CashEntryEntity?>(null) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val totalIn = entries.filter { it.type == CashTxType.IN }.sumOf { it.amount }
    val totalOut = entries.filter { it.type == CashTxType.OUT }.sumOf { it.amount }
    val cashInHand = totalIn - totalOut

    val todayStart = Formatters.startOfDay(System.currentTimeMillis())
    val todayEntries = entries.filter { it.timestamp >= todayStart }
    val todayBalance = todayEntries.filter { it.type == CashTxType.IN }.sumOf { it.amount } -
        todayEntries.filter { it.type == CashTxType.OUT }.sumOf { it.amount }

    val filtered = remember(entries, searchQuery) {
        if (searchQuery.isBlank()) entries
        else entries.filter {
            it.note.lowercase().contains(searchQuery.trim().lowercase()) ||
                it.amount.toString().contains(searchQuery.trim())
        }
    }

    val groupedByDay = remember(filtered) {
        filtered.groupBy { Formatters.formatDayHeader(it.timestamp) }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(title = "Cash Book", onBack = onBack)

        // Exact 3-column summary card from Screenshot 1
        OverlapSummaryCard(modifier = Modifier.offset(y = (-28).dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1.15f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = Formatters.formatRs(cashInHand),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (cashInHand >= 0) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Cash in Hand",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                }
                Box(modifier = Modifier.width(1.dp).height(36.dp).background(MaterialTheme.khataColors.divider))
                Column(
                    modifier = Modifier.weight(1.1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = Formatters.formatRs(todayBalance),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (todayBalance >= 0) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Today Balance",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                }
                Box(modifier = Modifier.width(1.dp).height(36.dp).background(MaterialTheme.khataColors.divider))
                Column(
                    modifier = Modifier
                        .weight(0.75f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showHistoryDialog = true }
                        .padding(vertical = 4.dp)
                        .testTag("cash_history_button"),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.History,
                        contentDescription = "Cash History",
                        tint = MaterialTheme.khataColors.brandAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = "History",
                        style = MaterialTheme.typography.bodySmall.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        SearchFilterPdfRow(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search",
            onPdfClick = {
                val rows = filtered.map {
                    listOf(
                        Formatters.formatDateOnly(it.timestamp),
                        it.note.ifBlank { "-" },
                        if (it.type == CashTxType.OUT) Formatters.formatRs(it.amount) else "-",
                        if (it.type == CashTxType.IN) Formatters.formatRs(it.amount) else "-"
                    )
                }
                ShareAndPdfHelper.shareTablePdf(
                    context = context,
                    fileName = "cash_book_report",
                    businessName = activeBusiness?.name ?: "Digital Khata",
                    reportTitle = "Cash Book Report",
                    summaryLine = "Cash in Hand: ${Formatters.formatRs(cashInHand)}  |  In: ${Formatters.formatRs(totalIn)}  |  Out: ${Formatters.formatRs(totalOut)}",
                    headers = listOf("Date", "Details", "Out", "In"),
                    rows = rows
                )
            },
            modifier = Modifier.offset(y = (-12).dp)
        )

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.AccountBalanceWallet,
                title = "No cash entries yet",
                subtitle = "Record daily cash sales, expenses, and cash drawer balance using CASH OUT or CASH IN below.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                groupedByDay.forEach { (dayLabel, dayEntries) ->
                    val dayOut = dayEntries.filter { it.type == CashTxType.OUT }.sumOf { it.amount }
                    val dayIn = dayEntries.filter { it.type == CashTxType.IN }.sumOf { it.amount }

                    item(key = "header_$dayLabel") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.7f)) {
                                Text(
                                    text = dayLabel,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${dayEntries.size} ${if (dayEntries.size == 1) "Entry" else "Entries"}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textSecondary
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text("Out", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.khataColors.textSecondary)
                                Text(
                                    Formatters.formatRs(dayOut),
                                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold)
                                )
                            }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.End
                            ) {
                                Text("In", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.khataColors.textSecondary)
                                Text(
                                    Formatters.formatRs(dayIn),
                                    style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.positive, fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }

                    items(dayEntries, key = { it.id }) { entry ->
                        val isOut = entry.type == CashTxType.OUT
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { editingEntry = entry }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1.7f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = Formatters.formatTimeOnly(entry.timestamp),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.khataColors.textMuted
                                    )
                                    if (entry.partyTransactionId != null) {
                                        Text(
                                            text = "Ledger",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.khataColors.brandAccent,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(MaterialTheme.khataColors.brandTint)
                                                .padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                                if (entry.note.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = entry.note,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = if (isOut) Formatters.formatAmount(entry.amount) else "",
                                style = MaterialTheme.typography.titleSmall.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = if (!isOut) Formatters.formatAmount(entry.amount) else "",
                                style = MaterialTheme.typography.titleSmall.copy(color = MaterialTheme.khataColors.positive, fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        HorizontalDivider(color = MaterialTheme.khataColors.divider)
                    }
                }
            }
        }

        DualBottomActionButtons(
            leftText = "CASH OUT",
            rightText = "CASH IN",
            onLeftClick = { dialogType = CashTxType.OUT },
            onRightClick = { dialogType = CashTxType.IN },
            leftTag = "cash_out_button",
            rightTag = "cash_in_button"
        )
    }

    dialogType?.let { type ->
        val isIn = type == CashTxType.IN
        AmountNoteDialog(
            title = if (isIn) "Cash In" else "Cash Out",
            accentColor = if (isIn) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative,
            onDismiss = { dialogType = null },
            onConfirm = { amt, note ->
                onAddEntry(amt, type, note)
                dialogType = null
            }
        )
    }

    editingEntry?.let { entry ->
        val isIn = entry.type == CashTxType.IN
        AmountNoteDialog(
            title = "Edit ${if (isIn) "Cash In" else "Cash Out"}",
            accentColor = if (isIn) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative,
            initialAmount = Formatters.formatAmount(entry.amount).replace(",", ""),
            initialNote = entry.note,
            confirmText = "Update",
            onDismiss = { editingEntry = null },
            onConfirm = { amt, note ->
                onUpdateEntry(entry.copy(amount = amt, note = note.trim()))
                editingEntry = null
            },
            onDelete = {
                onDeleteEntry(entry.id)
                editingEntry = null
            }
        )
    }

    if (showHistoryDialog) {
        val dailySummary = groupedByDay.entries.take(10).map { (day, list) ->
            val dIn = list.filter { it.type == CashTxType.IN }.sumOf { it.amount }
            val dOut = list.filter { it.type == CashTxType.OUT }.sumOf { it.amount }
            Triple(day, dIn, dOut)
        }
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = { Text("Cash Book History", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Total In: ${Formatters.formatRs(totalIn)}  ·  Total Out: ${Formatters.formatRs(totalOut)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                    HorizontalDivider(color = MaterialTheme.khataColors.divider)
                    if (dailySummary.isEmpty()) {
                        Text("No daily records yet.", color = MaterialTheme.khataColors.textMuted)
                    } else {
                        dailySummary.forEach { (day, dIn, dOut) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(day, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1.2f))
                                Text("+${Formatters.formatAmount(dIn)}", color = MaterialTheme.khataColors.positive, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("-${Formatters.formatAmount(dOut)}", color = MaterialTheme.khataColors.negative, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Close") }
            }
        )
    }
}
