package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.BillPaymentMode
import com.example.data.BusinessEntity
import com.example.data.ItemIngredientEntity
import com.example.data.PartyEntity
import com.example.data.PartyTransactionEntity
import com.example.data.PartyTxType
import com.example.data.PartyType
import com.example.data.PaymentAccountEntity
import com.example.data.StockItemEntity
import com.example.ui.components.AmountNoteDialog
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DualBottomActionButtons
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.ManagePaymentAccountsSheet
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import kotlinx.coroutines.flow.Flow

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PartyDetailScreen(
    party: PartyEntity?,
    activeBusiness: BusinessEntity?,
    stockItems: List<StockItemEntity>,
    allIngredients: List<ItemIngredientEntity>,
    partyPaymentAccounts: List<PaymentAccountEntity> = emptyList(),
    ownPaymentAccounts: List<PaymentAccountEntity> = emptyList(),
    bills: List<BillEntity>,
    paidBillIds: Set<Long> = emptySet(),
    reopenYouGaveSheet: Boolean,
    onConsumedReopenSheet: () -> Unit,
    transactionsFlow: Flow<List<PartyTransactionEntity>>,
    onBack: () -> Unit,
    onOpenBill: (Long) -> Unit,
    onCreateNewItem: () -> Unit,
    onAddItemizedSale: (
        customerName: String,
        totalAmount: Double,
        note: String,
        deductions: List<Triple<StockItemEntity, Double, Double>>,
        deductFromStock: Boolean,
        billItems: List<BillItemEntity>,
        createBill: Boolean,
        paymentAccount: PaymentAccountEntity?
    ) -> Unit,
    onAddItemizedPurchase: (
        supplierName: String,
        totalAmount: Double,
        note: String,
        additions: List<Triple<StockItemEntity, Double, Double>>,
        addToStock: Boolean,
        billItems: List<BillItemEntity>,
        createBill: Boolean
    ) -> Unit,
    onAddPaymentAccount: (partyId: Long?, bankName: String, holderName: String, accountNumber: String) -> Unit = { _, _, _, _ -> },
    onUpdatePaymentAccount: (PaymentAccountEntity) -> Unit = {},
    onDeletePaymentAccount: (PaymentAccountEntity) -> Unit = {},
    onShowMessage: (String) -> Unit = {},
    onAddTransaction: (amount: Double, type: String, note: String) -> Unit,
    onUpdateTransaction: (PartyTransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    onUpdateParty: (PartyEntity) -> Unit,
    onDeleteParty: (Long) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    if (party == null) {
        Column(modifier = Modifier.fillMaxSize()) {
            KhataGradientHeader(title = "Party Ledger", onBack = onBack)
            EmptyStateView(Icons.Filled.ReceiptLong, "Party not found", "This party may have been moved to the Recycle Bin.")
        }
        return
    }

    val isBank = party.type == PartyType.BANK
    val isSupplier = party.type == PartyType.SUPPLIER
    val txs by transactionsFlow.collectAsState(initial = emptyList())

    var searchQuery by remember { mutableStateOf("") }
    var activeTxDialogType by remember { mutableStateOf<String?>(null) }
    var showYouGaveItemsSheet by remember { mutableStateOf(false) }
    var editingTx by remember { mutableStateOf<PartyTransactionEntity?>(null) }
    var showEditPartyDialog by remember { mutableStateOf(false) }
    var showDeletePartyConfirm by remember { mutableStateOf(false) }
    var showPaymentAccountsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(reopenYouGaveSheet) {
        if (reopenYouGaveSheet && !isBank) {
            showYouGaveItemsSheet = true
            onConsumedReopenSheet()
        }
    }

    // Compute running balance chronologically
    val rowsWithRunning = remember(txs, isBank) {
        var running = 0.0
        txs.map { tx ->
            running += if (isBank) {
                if (tx.type == PartyTxType.GOT) tx.amount else -tx.amount
            } else {
                if (tx.type == PartyTxType.GAVE) tx.amount else -tx.amount
            }
            tx to running
        }.reversed()
    }

    val saleBills = remember(bills) {
        bills.filter { it.paymentMode != BillPaymentMode.PAYMENT_REQUEST }
    }
    val partyBills = remember(saleBills, party.id) {
        saleBills.filter { it.partyId == party.id }
    }
    val billIdByTxId = remember(txs, partyBills, saleBills, party.id) {
        txs.mapNotNull { tx ->
            val matched = findLinkedBill(tx, partyBills, saleBills, party.id)
            matched?.id?.let { tx.id to it }
        }.toMap()
    }

    val filteredRows = remember(rowsWithRunning, searchQuery) {
        if (searchQuery.isBlank()) rowsWithRunning
        else rowsWithRunning.filter { (tx, _) ->
            tx.note.lowercase().contains(searchQuery.trim().lowercase()) ||
                tx.amount.toString().contains(searchQuery.trim())
        }
    }

    val totalGave = txs.filter { it.type == PartyTxType.GAVE }.sumOf { it.amount }
    val totalGot = txs.filter { it.type == PartyTxType.GOT }.sumOf { it.amount }
    val net = if (isBank) totalGot - totalGave else totalGave - totalGot

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = if (isBank && party.accountNumber.isNotBlank()) "${party.name} (${party.accountNumber})" else party.name,
            onBack = onBack,
            actions = {
                if (!isBank) {
                    IconButton(
                        onClick = { showPaymentAccountsSheet = true },
                        modifier = Modifier.testTag("party_payment_accounts_button")
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = "Payment accounts", tint = Color.White)
                    }
                }
                IconButton(onClick = {
                    val statement = buildString {
                        append("${activeBusiness?.name ?: "Digital Khata"} - Ledger Statement\n")
                        append("Party: ${party.name}\n")
                        append("Total ${if (isBank) "Out" else "Gave"}: ${Formatters.formatRs(totalGave)}\n")
                        append("Total ${if (isBank) "In" else "Got"}: ${Formatters.formatRs(totalGot)}\n")
                        val label = when {
                            isBank -> "Current Balance"
                            net > 0 -> "You'll Get"
                            net < 0 -> "You'll Give"
                            else -> "Settled"
                        }
                        append("$label: ${Formatters.formatRs(kotlin.math.abs(net))}")
                    }
                    ShareAndPdfHelper.shareText(context, "Share Statement", statement)
                }) {
                    Icon(Icons.Filled.Share, contentDescription = "Share statement", tint = Color.White)
                }
                IconButton(onClick = { showEditPartyDialog = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit party", tint = Color.White)
                }
                IconButton(onClick = { showDeletePartyConfirm = true }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete party", tint = Color.White)
                }
            }
        )

        OverlapSummaryCard(modifier = Modifier.offset(y = (-28).dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            isBank -> if (net >= 0) "Bank Balance" else "Overdrawn"
                            net > 0 -> "You'll Get"
                            net < 0 -> "You'll Give"
                            else -> "Settled"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = Formatters.formatRs(kotlin.math.abs(net)),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isBank -> if (net >= 0) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative
                                net > 0 -> MaterialTheme.khataColors.negative
                                net < 0 -> MaterialTheme.khataColors.positive
                                else -> MaterialTheme.khataColors.textSecondary
                            }
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "${if (isBank) "In" else "Got"}: ${Formatters.formatRs(totalGot)}",
                        style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.positive, fontWeight = FontWeight.SemiBold)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${if (isBank) "Out" else "Gave"}: ${Formatters.formatRs(totalGave)}",
                        style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.SemiBold)
                    )
                }
            }
        }

        SearchFilterPdfRow(
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            placeholder = "Search entries",
            onPdfClick = {
                val pdfRows = rowsWithRunning.map { (tx, runBal) ->
                    listOf(
                        Formatters.formatDateOnly(tx.timestamp),
                        tx.note.ifBlank { "-" },
                        if (tx.type == PartyTxType.GAVE) Formatters.formatRs(tx.amount) else "-",
                        if (tx.type == PartyTxType.GOT) Formatters.formatRs(tx.amount) else "-",
                        Formatters.formatRs(runBal)
                    )
                }
                ShareAndPdfHelper.shareTablePdf(
                    context = context,
                    fileName = "statement_${party.name.replace(" ", "_").lowercase()}",
                    businessName = activeBusiness?.name ?: "Digital Khata",
                    reportTitle = "Statement: ${party.name}",
                    summaryLine = "Net Balance: ${Formatters.formatRs(kotlin.math.abs(net))}",
                    headers = listOf("Date", "Note", if (isBank) "Out" else "Gave", if (isBank) "In" else "Got", "Balance"),
                    rows = pdfRows
                )
            },
            modifier = Modifier.offset(y = (-14).dp)
        )

        // Ledger column headers
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("ENTRIES", style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.khataColors.textMuted, fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1.7f))
            Text(
                if (isBank) "OUT" else "YOU GAVE",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (isBank) "IN" else "YOU GOT",
                style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.khataColors.positive, fontWeight = FontWeight.Bold),
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }

        if (filteredRows.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.ReceiptLong,
                title = "No entries recorded",
                subtitle = if (isBank) "Tap MONEY OUT or MONEY IN below to record your first bank entry."
                else "Tap YOU GAVE or YOU GOT below to record your first transaction.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filteredRows, key = { it.first.id }) { (tx, runBal) ->
                    val isGave = tx.type == PartyTxType.GAVE
                    val linkedBillId = billIdByTxId[tx.id]
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .combinedClickable(
                                onClick = {
                                    if (linkedBillId != null) {
                                        onOpenBill(linkedBillId)
                                    } else {
                                        editingTx = tx
                                    }
                                },
                                onLongClick = if (linkedBillId != null) {
                                    { editingTx = tx }
                                } else null
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .testTag("party_entry_row_${tx.id}"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1.7f)) {
                            Text(
                                text = Formatters.formatDateTime(tx.timestamp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.khataColors.textMuted
                            )
                            val displayNote = tx.note
                                .replace(Regex("^Bill\\s*#\\d+\\s*[·\\-]?\\s*", RegexOption.IGNORE_CASE), "")
                                .trim()
                            if (displayNote.isNotBlank()) {
                                Text(
                                    text = displayNote,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "Bal: ${Formatters.formatRs(kotlin.math.abs(runBal))}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.khataColors.textSecondary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                if (linkedBillId != null) {
                                    val isBillPaid = linkedBillId in paidBillIds
                                    Icon(
                                        imageVector = Icons.Filled.ReceiptLong,
                                        contentDescription = "Bill attached",
                                        tint = if (isBillPaid) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.brandAccent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isBillPaid) MaterialTheme.khataColors.greenSoft else MaterialTheme.khataColors.redSoft
                                    ) {
                                        Text(
                                            text = if (isBillPaid) "Paid" else "Pending",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isBillPaid) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative
                                            ),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (isGave) MaterialTheme.khataColors.redSoft else Color.Transparent, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = if (isGave) Formatters.formatAmount(tx.amount) else "",
                                style = MaterialTheme.typography.titleSmall.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .background(if (!isGave) MaterialTheme.khataColors.greenSoft else Color.Transparent, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 8.dp),
                            contentAlignment = Alignment.CenterEnd
                        ) {
                            Text(
                                text = if (!isGave) Formatters.formatAmount(tx.amount) else "",
                                style = MaterialTheme.typography.titleSmall.copy(color = MaterialTheme.khataColors.positive, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.khataColors.divider)
                }
            }
        }

        DualBottomActionButtons(
            leftText = if (isBank) "MONEY OUT" else "YOU GAVE Rs",
            rightText = if (isBank) "MONEY IN" else "YOU GOT Rs",
            onLeftClick = {
                if (isBank || isSupplier) activeTxDialogType = PartyTxType.GAVE
                else showYouGaveItemsSheet = true
            },
            onRightClick = {
                if (isSupplier) showYouGaveItemsSheet = true
                else activeTxDialogType = PartyTxType.GOT
            },
            leftTag = "party_gave_button",
            rightTag = "party_got_button"
        )
    }

    if (showYouGaveItemsSheet && !isBank) {
        YouGaveItemsBottomSheet(
            partyName = party.name,
            stockItems = stockItems,
            allIngredients = allIngredients,
            isSupplierPurchase = isSupplier,
            ownPaymentAccounts = ownPaymentAccounts,
            onAddOwnPaymentAccount = { bank, holder, number ->
                onAddPaymentAccount(null, bank, holder, number)
            },
            onCreateNewItem = {
                showYouGaveItemsSheet = false
                onCreateNewItem()
            },
            onSaveItemizedSale = { total, note, itemsSelected, updateStock, paymentAccount ->
                val billItems = itemsSelected.map { (item, qty, rate) ->
                    val unitShort = item.unit.substringAfter("(", "").substringBefore(")").ifBlank { item.unit }
                    BillItemEntity(
                        billId = 0,
                        description = "${item.name} ($unitShort)",
                        quantity = qty,
                        unitPrice = rate,
                        total = qty * rate
                    )
                }
                if (isSupplier) {
                    onAddItemizedPurchase(party.name, total, note, itemsSelected, updateStock, billItems, true)
                } else {
                    onAddItemizedSale(party.name, total, note, itemsSelected, updateStock, billItems, true, paymentAccount)
                }
                showYouGaveItemsSheet = false
            },
            onSaveManualAmount = { amt, note, paymentAccount ->
                val billItem = BillItemEntity(
                    billId = 0,
                    description = note.trim().ifBlank { if (isSupplier) "Purchase / Goods" else "Sale / Goods" },
                    quantity = 1.0,
                    unitPrice = amt,
                    total = amt
                )
                if (isSupplier) {
                    onAddItemizedPurchase(party.name, amt, note, emptyList(), false, listOf(billItem), true)
                } else {
                    onAddItemizedSale(party.name, amt, note, emptyList(), false, listOf(billItem), true, paymentAccount)
                }
                showYouGaveItemsSheet = false
            },
            onDismiss = { showYouGaveItemsSheet = false }
        )
    }

    if (showPaymentAccountsSheet && !isBank) {
        ManagePaymentAccountsSheet(
            title = "${party.name}'s Accounts",
            subtitle = "Tap Copy on any account number to send payment",
            accounts = partyPaymentAccounts,
            allowEditDelete = true,
            onAddAccount = { bank, holder, number ->
                onAddPaymentAccount(party.id, bank, holder, number)
            },
            onUpdateAccount = onUpdatePaymentAccount,
            onDeleteAccount = onDeletePaymentAccount,
            onCopied = onShowMessage,
            onDismiss = { showPaymentAccountsSheet = false }
        )
    }

    activeTxDialogType?.let { type ->
        val isGave = type == PartyTxType.GAVE
        AmountNoteDialog(
            title = if (isBank) (if (isGave) "Money Out" else "Money In")
            else (if (isGave) "You Gave Rs" else "You Got Rs"),
            accentColor = if (isGave) MaterialTheme.khataColors.negative else MaterialTheme.khataColors.positive,
            onDismiss = { activeTxDialogType = null },
            onConfirm = { amt, note ->
                onAddTransaction(amt, type, note)
                activeTxDialogType = null
            }
        )
    }

    editingTx?.let { tx ->
        val isGave = tx.type == PartyTxType.GAVE
        AmountNoteDialog(
            title = "Edit Entry",
            accentColor = if (isGave) MaterialTheme.khataColors.negative else MaterialTheme.khataColors.positive,
            initialAmount = Formatters.formatAmount(tx.amount).replace(",", ""),
            initialNote = tx.note,
            confirmText = "Update",
            onDismiss = { editingTx = null },
            onConfirm = { amt, note ->
                onUpdateTransaction(tx.copy(amount = amt, note = note.trim()))
                editingTx = null
            },
            onDelete = {
                onDeleteTransaction(tx.id)
                editingTx = null
            }
        )
    }

    if (showEditPartyDialog) {
        var name by remember { mutableStateOf(party.name) }
        var phone by remember { mutableStateOf(party.phone) }
        var acc by remember { mutableStateOf(party.accountNumber) }
        AlertDialog(
            onDismissRequest = { showEditPartyDialog = false },
            title = { Text("Edit Party", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    if (isBank) {
                        OutlinedTextField(value = acc, onValueChange = { acc = it }, label = { Text("Account Number") }, singleLine = true)
                    } else {
                        OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                        OutlinedButton(
                            onClick = {
                                showEditPartyDialog = false
                                showPaymentAccountsSheet = true
                            },
                            border = BorderStroke(1.dp, MaterialTheme.khataColors.brandAccent),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Filled.AccountBalance, contentDescription = null, tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "Payment Accounts (${partyPaymentAccounts.size})",
                                color = MaterialTheme.khataColors.brandAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (name.isNotBlank()) {
                            onUpdateParty(party.copy(name = name.trim(), phone = phone.trim(), accountNumber = acc.trim()))
                            showEditPartyDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditPartyDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeletePartyConfirm) {
        ConfirmDeleteDialog(
            title = "Move Party to Bin?",
            message = "\"${party.name}\" will be moved to the Recycle Bin. You can restore it anytime.",
            onDismiss = { showDeletePartyConfirm = false },
            onConfirm = {
                showDeletePartyConfirm = false
                onDeleteParty(party.id)
            }
        )
    }
}

private val legacyBillNumberRegex = Regex("^Bill\\s*#(\\d+)", RegexOption.IGNORE_CASE)

private fun findLinkedBill(
    tx: PartyTransactionEntity,
    partyBills: List<BillEntity>,
    allBills: List<BillEntity>,
    partyId: Long
): BillEntity? {
    // 1. Exact timestamp + amount match for this party (new You Gave & Credit Bills)
    partyBills.firstOrNull {
        it.timestamp == tx.timestamp && kotlin.math.abs(it.grandTotal - tx.amount) < 0.01
    }?.let { return it }

    // 2. Exact timestamp match for this party (handles bills whose total was edited later)
    partyBills.firstOrNull { it.timestamp == tx.timestamp }?.let { return it }

    // 3. Legacy "Bill #N" prefix stored in older transaction notes
    val legacyNum = legacyBillNumberRegex.find(tx.note.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()
    if (legacyNum != null) {
        allBills.firstOrNull {
            it.billNumber == legacyNum && (it.partyId == null || it.partyId == partyId)
        }?.let { return it }
    }

    // 4. Close timestamp + matching amount for GAVE (sales) or GOT (supplier purchases)
    if (tx.type == PartyTxType.GAVE || tx.type == PartyTxType.GOT) {
        partyBills.firstOrNull {
            kotlin.math.abs(it.grandTotal - tx.amount) < 0.01 &&
                kotlin.math.abs(it.timestamp - tx.timestamp) <= 60_000L
        }?.let { return it }
    }

    return null
}
