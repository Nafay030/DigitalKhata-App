package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.BillPaymentMode
import com.example.data.BusinessEntity
import com.example.data.PartyEntity
import com.example.data.PartyType
import com.example.data.PaymentAccountEntity
import com.example.data.displayCode
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGreenButtonBrush
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.components.ManagePaymentAccountsSheet
import com.example.ui.components.SelectReceivingAccountSheet
import com.example.ui.components.SelectedReceivingAccountRow
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val BillInk = Color(0xFF111827)
private val BillInkSecondary = Color(0xFF475569)
private val BillMuted = Color(0xFF64748B)
private val BillRule = Color(0xFFE2E8F0)
private val BillHeaderBg = Color(0xFFF1F5F9)

private data class DraftLineItem(
    val description: String = "",
    val qty: String = "1",
    val price: String = ""
)

@Composable
fun BillEditorScreen(
    existingBill: BillEntity?,
    parties: List<PartyEntity>,
    ownPaymentAccounts: List<PaymentAccountEntity> = emptyList(),
    onAddOwnPaymentAccount: (bankName: String, holderName: String, accountNumber: String) -> Unit = { _, _, _ -> },
    loadItems: suspend (Long) -> List<BillItemEntity>,
    onBack: () -> Unit,
    onSave: (
        existingBill: BillEntity?,
        partyId: Long?,
        customerName: String,
        lineItems: List<BillItemEntity>,
        taxPercent: Double,
        discountPercent: Double,
        paymentMode: String,
        notes: String,
        terms: String,
        colorIndex: Int,
        timestamp: Long,
        syncToCashOrParty: Boolean,
        paymentAccount: PaymentAccountEntity?
    ) -> Unit
) {
    BackHandler { onBack() }

    val customers = remember(parties) { parties.filter { it.type != PartyType.BANK } }
    var selectedPartyId by remember { mutableStateOf(existingBill?.partyId) }
    var customerName by remember { mutableStateOf(existingBill?.customerName ?: "") }
    var showCustomerMenu by remember { mutableStateOf(false) }

    var taxText by remember { mutableStateOf(existingBill?.let { if (it.taxPercent > 0) Formatters.formatQty(it.taxPercent) else "" } ?: "") }
    var discountText by remember { mutableStateOf(existingBill?.let { if (it.discountPercent > 0) Formatters.formatQty(it.discountPercent) else "" } ?: "") }
    var paymentMode by remember {
        mutableStateOf(
            existingBill?.paymentMode?.takeUnless { it == BillPaymentMode.CASH_IN }
                ?: BillPaymentMode.CREDIT
        )
    }
    var notes by remember { mutableStateOf(existingBill?.notes ?: "") }
    var syncLedger by remember { mutableStateOf(existingBill == null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    var userClearedAccount by remember(existingBill?.id) {
        mutableStateOf(
            existingBill != null &&
                existingBill.paymentAccountNumber.isBlank() &&
                existingBill.paymentBankName.isBlank()
        )
    }
    var selectedAccountId by remember(existingBill?.id) {
        mutableStateOf(
            if (existingBill != null) {
                if (existingBill.paymentAccountNumber.isBlank() && existingBill.paymentBankName.isBlank()) null
                else ownPaymentAccounts.firstOrNull {
                    it.accountNumber == existingBill.paymentAccountNumber && it.bankName == existingBill.paymentBankName
                }?.id
            } else {
                ownPaymentAccounts.firstOrNull()?.id
            }
        )
    }
    LaunchedEffect(existingBill?.id, ownPaymentAccounts) {
        if (!userClearedAccount && selectedAccountId == null) {
            selectedAccountId = if (existingBill != null) {
                ownPaymentAccounts.firstOrNull {
                    it.accountNumber == existingBill.paymentAccountNumber && it.bankName == existingBill.paymentBankName
                }?.id
            } else {
                ownPaymentAccounts.firstOrNull()?.id
            }
        }
    }
    var showAccountPicker by remember { mutableStateOf(false) }
    val selectedPaymentAccount = remember(ownPaymentAccounts, selectedAccountId, userClearedAccount) {
        if (userClearedAccount) null
        else ownPaymentAccounts.firstOrNull { it.id == selectedAccountId }
            ?: if (existingBill == null) ownPaymentAccounts.firstOrNull() else null
    }

    val lines = remember { mutableStateListOf(DraftLineItem()) }

    LaunchedEffect(existingBill?.id) {
        if (existingBill != null) {
            val loaded = loadItems(existingBill.id)
            if (loaded.isNotEmpty()) {
                lines.clear()
                loaded.forEach {
                    lines.add(DraftLineItem(it.description, Formatters.formatQty(it.quantity).replace(",", ""), Formatters.formatAmount(it.unitPrice).replace(",", "")))
                }
            }
        }
    }

    val subtotal = lines.sumOf { (it.qty.toDoubleOrNull() ?: 0.0) * (it.price.toDoubleOrNull() ?: 0.0) }
    val taxPct = taxText.toDoubleOrNull() ?: 0.0
    val discPct = discountText.toDoubleOrNull() ?: 0.0
    val grandTotal = (subtotal + subtotal * taxPct / 100.0 - subtotal * discPct / 100.0).coerceAtLeast(0.0)

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = if (existingBill == null) "Create Digital Bill" else "Edit ${existingBill.displayCode()}",
            onBack = onBack,
            bottomPadding = 16.dp
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Customer Details", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Box {
                            OutlinedTextField(
                                value = customerName,
                                onValueChange = {
                                    customerName = it
                                    selectedPartyId = null
                                },
                                label = { Text("Customer / Supplier Name (or pick)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (customers.isNotEmpty()) {
                                TextButton(
                                    onClick = { showCustomerMenu = true },
                                    modifier = Modifier.align(Alignment.CenterEnd).padding(top = 6.dp)
                                ) { Text("Pick") }
                                DropdownMenu(expanded = showCustomerMenu, onDismissRequest = { showCustomerMenu = false }) {
                                    customers.forEach { p ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    if (p.type == PartyType.SUPPLIER) "${p.name} (Supplier)" else p.name
                                                )
                                            },
                                            onClick = {
                                                customerName = p.name
                                                selectedPartyId = p.id
                                                if (existingBill == null || existingBill.paymentMode != BillPaymentMode.PAYMENT_REQUEST) {
                                                    paymentMode = if (p.type == PartyType.SUPPLIER) {
                                                        BillPaymentMode.PURCHASE
                                                    } else {
                                                        BillPaymentMode.CREDIT
                                                    }
                                                }
                                                showCustomerMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        if (existingBill == null && selectedPartyId != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { syncLedger = !syncLedger }
                            ) {
                                Checkbox(checked = syncLedger, onCheckedChange = { syncLedger = it })
                                Text(
                                    text = "Also add to selected party ledger",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textSecondary
                                )
                            }
                        }

                        if (paymentMode != BillPaymentMode.PURCHASE) {
                            SelectedReceivingAccountRow(
                                selectedAccount = selectedPaymentAccount,
                                fallbackBankName = if (!userClearedAccount) existingBill?.paymentBankName.orEmpty() else "",
                                fallbackAccountNumber = if (!userClearedAccount) existingBill?.paymentAccountNumber.orEmpty() else "",
                                onClick = { showAccountPicker = true }
                            )
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Items / Services", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            TextButton(onClick = { lines.add(DraftLineItem()) }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Row")
                            }
                        }

                        lines.forEachIndexed { idx, line ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = line.description,
                                        onValueChange = { lines[idx] = line.copy(description = it); validationError = null },
                                        label = { Text("Item #${idx + 1} name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    if (lines.size > 1) {
                                        IconButton(onClick = { lines.removeAt(idx) }) {
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove item", tint = MaterialTheme.khataColors.negative)
                                        }
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = line.qty,
                                        onValueChange = { lines[idx] = line.copy(qty = it.filter { c -> c.isDigit() || c == '.' }) },
                                        label = { Text("Qty") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    OutlinedTextField(
                                        value = line.price,
                                        onValueChange = { lines[idx] = line.copy(price = it.filter { c -> c.isDigit() || c == '.' }) },
                                        label = { Text("Rate (Rs)") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1.3f)
                                    )
                                    val rowTotal = (line.qty.toDoubleOrNull() ?: 0.0) * (line.price.toDoubleOrNull() ?: 0.0)
                                    Box(
                                        modifier = Modifier.weight(1f).height(56.dp),
                                        contentAlignment = Alignment.CenterEnd
                                    ) {
                                        Text(
                                            Formatters.formatRs(rowTotal),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                        )
                                    }
                                }
                                if (idx < lines.lastIndex) HorizontalDivider(color = MaterialTheme.khataColors.divider)
                            }
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Totals & Notes", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = taxText,
                                onValueChange = { taxText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Tax %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = discountText,
                                onValueChange = { discountText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Discount %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, modifier = Modifier.fillMaxWidth())

                        HorizontalDivider(color = MaterialTheme.khataColors.divider)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sub-total", color = MaterialTheme.khataColors.textSecondary)
                            Text(Formatters.formatRs(subtotal), fontWeight = FontWeight.Medium)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Grand Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(Formatters.formatRs(grandTotal), style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    Text(validationError!!, color = MaterialTheme.khataColors.negative, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Surface(shadowElevation = 8.dp, color = MaterialTheme.colorScheme.surface) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(16.dp)
            ) {
                Button(
                    onClick = {
                        val validItems = lines.mapNotNull {
                            val qty = it.qty.toDoubleOrNull() ?: 0.0
                            val price = it.price.toDoubleOrNull() ?: 0.0
                            if (it.description.isNotBlank() && qty > 0 && price >= 0) {
                                BillItemEntity(
                                    billId = existingBill?.id ?: 0,
                                    description = it.description.trim(),
                                    quantity = qty,
                                    unitPrice = price,
                                    total = qty * price
                                )
                            } else null
                        }
                        if (validItems.isEmpty()) {
                            validationError = "Please add at least one item with a name and quantity."
                        } else {
                            onSave(
                                existingBill,
                                selectedPartyId,
                                customerName,
                                validItems,
                                taxPct,
                                discPct,
                                paymentMode,
                                notes,
                                "",
                                0,
                                existingBill?.timestamp ?: System.currentTimeMillis(),
                                syncLedger,
                                selectedPaymentAccount ?: if (!userClearedAccount && existingBill != null &&
                                    (existingBill.paymentAccountNumber.isNotBlank() || existingBill.paymentBankName.isNotBlank())
                                ) {
                                    PaymentAccountEntity(
                                        businessId = existingBill.businessId,
                                        bankName = existingBill.paymentBankName,
                                        accountHolderName = existingBill.paymentAccountTitle,
                                        accountNumber = existingBill.paymentAccountNumber
                                    )
                                } else null
                            )
                        }
                    },
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_bill_button")
                ) {
                    Text("Save & Preview Invoice", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }

    if (showAccountPicker) {
        SelectReceivingAccountSheet(
            accounts = ownPaymentAccounts,
            selectedAccountId = selectedPaymentAccount?.id,
            onSelect = { acct ->
                if (acct == null) {
                    userClearedAccount = true
                    selectedAccountId = null
                } else {
                    userClearedAccount = false
                    selectedAccountId = acct.id
                }
            },
            onAddOwnAccount = { bank, holder, number ->
                userClearedAccount = false
                onAddOwnPaymentAccount(bank, holder, number)
            },
            onDismiss = { showAccountPicker = false }
        )
    }
}

@Composable
fun BillPreviewScreen(
    bill: BillEntity?,
    activeBusiness: BusinessEntity?,
    itemsFlow: Flow<List<BillItemEntity>>,
    isPaid: Boolean = false,
    isSupplierParty: Boolean = false,
    pendingAmount: Double = bill?.grandTotal ?: 0.0,
    supplierPaymentAccounts: List<PaymentAccountEntity> = emptyList(),
    ownPaymentAccounts: List<PaymentAccountEntity> = emptyList(),
    onAddPaymentAccount: (partyId: Long?, bankName: String, holderName: String, accountNumber: String) -> Unit = { _, _, _, _ -> },
    onUpdatePaymentAccount: (PaymentAccountEntity) -> Unit = {},
    onDeletePaymentAccount: (PaymentAccountEntity) -> Unit = {},
    onUpdateBillPaymentAccount: (BillEntity, PaymentAccountEntity?) -> Unit = { _, _ -> },
    onMarkAsPaid: (BillEntity) -> Unit = {},
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    if (bill == null) {
        Column(Modifier.fillMaxSize()) {
            KhataGradientHeader(title = "Invoice Preview", onBack = onBack)
            EmptyStateView(Icons.Filled.Print, "Bill not found", "This bill may have been moved to the Recycle Bin.")
        }
        return
    }

    val isPurchaseBill = bill.paymentMode == BillPaymentMode.PURCHASE
    val isTotalBill = bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST
    val isSupplierBill = isPurchaseBill || (isTotalBill && isSupplierParty)
    val items by itemsFlow.collectAsState(initial = emptyList())
    val biz = activeBusiness ?: BusinessEntity(name = "Digital Khata")
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showMarkPaidConfirm by remember { mutableStateOf(false) }
    var showSupplierPaySheet by remember { mutableStateOf(false) }
    var showOwnAccountPicker by remember { mutableStateOf(false) }
    var isExporting by remember { mutableStateOf(false) }

    // Zero-permission SAF fallback for Android 7-9 (API < 29)
    val saveImageFallbackLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/png")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    val bytes = ShareAndPdfHelper.invoiceImageBytes(biz, bill, items, isPaid, isSupplierBill)
                    ShareAndPdfHelper.writeBytesToUri(context, uri, bytes)
                }
                onShowMessage(if (ok) "Bill image saved" else "Could not save bill image")
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = when {
                isTotalBill -> bill.displayCode()
                isPurchaseBill -> "Purchase #${bill.billNumber}"
                else -> "Invoice #${bill.billNumber}"
            },
            onBack = onBack,
            bottomPadding = 16.dp,
            actions = {
                if (!isSupplierBill) {
                    IconButton(
                        onClick = { showOwnAccountPicker = true },
                        modifier = Modifier.testTag("bill_preview_account_button")
                    ) {
                        Icon(Icons.Filled.AccountBalance, contentDescription = "Select receiving payment account", tint = Color.White)
                    }
                }
                IconButton(onClick = { onEdit(bill.id) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit bill", tint = Color.White)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete bill", tint = Color.White)
                }
            }
        )

        // Auto-sizing paper bill card (compact for few items, scrollable when long)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 20.dp)
                ) {
                    // Header + Bill To + Items table
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = when {
                                        isTotalBill && isSupplierBill -> "TOTAL PURCHASE"
                                        isTotalBill -> "TOTAL BILL"
                                        isPurchaseBill -> "PURCHASE BILL"
                                        else -> "INVOICE"
                                    },
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        color = BillInk,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.5.sp
                                    )
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = biz.name.ifBlank { "My Business" },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = BillInk
                                    )
                                )
                                if (biz.phone.isNotBlank()) {
                                    Text(
                                        text = biz.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BillInkSecondary
                                    )
                                }
                                if (biz.address.isNotBlank()) {
                                    Text(
                                        text = biz.address,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = BillInkSecondary
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = bill.displayCode(),
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontWeight = FontWeight.Bold,
                                        color = BillInk
                                    )
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = Formatters.formatDateOnly(bill.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BillInkSecondary
                                )
                                Text(
                                    text = Formatters.formatTimeOnly(bill.timestamp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BillMuted
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                val showPaidBadge = isPaid && bill.paymentMode != BillPaymentMode.CASH_IN
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (showPaidBadge) Color(0xFFE6F7F0) else BillHeaderBg,
                                    border = BorderStroke(1.dp, if (showPaidBadge) KhataGreen else BillRule)
                                ) {
                                    Text(
                                        text = when {
                                            showPaidBadge -> "PAID"
                                            bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST -> "PAYMENT DUE"
                                            else -> bill.paymentMode.replace("_", " ")
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = if (showPaidBadge) Color(0xFF067647) else BillInk,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))
                        HorizontalDivider(color = BillInk, thickness = 1.5.dp)
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = if (isSupplierBill) "PURCHASE FROM:" else "BILL TO:",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = BillMuted,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                )
                            )
                            Text(
                                text = bill.customerName.ifBlank { if (isSupplierBill) "Supplier" else "Walk-in Customer" },
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    color = BillInk
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Clean light-gray table header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(BillHeaderBg, RoundedCornerShape(6.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "ITEM",
                                color = BillInk,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                modifier = Modifier.weight(2.1f)
                            )
                            Text(
                                "QTY",
                                color = BillInk,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(0.7f)
                            )
                            Text(
                                "RATE",
                                color = BillInk,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "TOTAL",
                                color = BillInk,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.End,
                                modifier = Modifier.weight(1.1f)
                            )
                        }

                        if (items.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No items added",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BillMuted
                                )
                            }
                        } else {
                            items.forEach { item ->
                                val (dateTag, baseDesc) = Formatters.splitBillItemDate(item.description)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(2.1f).padding(end = 6.dp)) {
                                        Text(
                                            baseDesc,
                                            style = MaterialTheme.typography.bodyMedium.copy(color = BillInk)
                                        )
                                        if (dateTag != null) {
                                            Text(
                                                dateTag,
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = BillMuted,
                                                    fontSize = 11.sp
                                                )
                                            )
                                        }
                                    }
                                    Text(
                                        Formatters.formatQty(item.quantity),
                                        style = MaterialTheme.typography.bodySmall.copy(color = BillInkSecondary),
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.weight(0.7f)
                                    )
                                    Text(
                                        Formatters.formatAmount(item.unitPrice),
                                        style = MaterialTheme.typography.bodySmall.copy(color = BillInkSecondary),
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        Formatters.formatAmount(item.total),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                            color = BillInk
                                        ),
                                        textAlign = TextAlign.End,
                                        modifier = Modifier.weight(1.1f)
                                    )
                                }
                                HorizontalDivider(color = BillRule)
                            }
                        }
                    }

                    // Bottom half: Totals + Notes/Terms + Footer flowing directly below items
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp)
                    ) {
                        Spacer(modifier = Modifier.height(6.dp))

                        if (bill.notes.isNotBlank()) {
                            Text(
                                "Notes",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = BillInk
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                bill.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = BillInkSecondary
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                        }

                        if (!isSupplierBill && (bill.paymentAccountNumber.isNotBlank() || bill.paymentBankName.isNotBlank())) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BillHeaderBg,
                                border = BorderStroke(1.dp, BillRule),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showOwnAccountPicker = true }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = "PAYMENT DETAILS",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = BillMuted,
                                            fontWeight = FontWeight.Bold,
                                            letterSpacing = 0.8.sp
                                        )
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        if (bill.paymentBankName.isNotBlank()) {
                                            Text(
                                                text = bill.paymentBankName,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = BillInk,
                                                    fontWeight = FontWeight.Bold
                                                ),
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else {
                                            Spacer(modifier = Modifier.weight(1f))
                                        }
                                        if (bill.paymentAccountTitle.isNotBlank() || bill.paymentAccountNumber.isNotBlank()) {
                                            Column(
                                                horizontalAlignment = Alignment.End,
                                                verticalArrangement = Arrangement.spacedBy(1.dp)
                                            ) {
                                                if (bill.paymentAccountTitle.isNotBlank()) {
                                                    Text(
                                                        text = bill.paymentAccountTitle,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = BillInkSecondary,
                                                        textAlign = TextAlign.End,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                if (bill.paymentAccountNumber.isNotBlank()) {
                                                    Text(
                                                        text = bill.paymentAccountNumber,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            color = BillInk,
                                                            fontWeight = FontWeight.SemiBold
                                                        ),
                                                        textAlign = TextAlign.End,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            InvoiceSummaryRow("Sub-total", Formatters.formatRs(bill.subtotal))
                            if (bill.taxPercent > 0.0) {
                                InvoiceSummaryRow(
                                    "Tax (${Formatters.formatQty(bill.taxPercent)}%)",
                                    Formatters.formatRs(bill.subtotal * bill.taxPercent / 100.0)
                                )
                            }
                            if (bill.discountPercent > 0.0) {
                                InvoiceSummaryRow(
                                    "Discount (${Formatters.formatQty(bill.discountPercent)}%)",
                                    "-${Formatters.formatRs(bill.subtotal * bill.discountPercent / 100.0)}"
                                )
                            }
                            val alreadyPaid = if (bill.taxPercent == 0.0 && bill.discountPercent == 0.0) {
                                (bill.subtotal - bill.grandTotal).takeIf { it > 0.01 } ?: 0.0
                            } else 0.0
                            if (alreadyPaid > 0.0) {
                                InvoiceSummaryRow(
                                    "Already Paid",
                                    "-${Formatters.formatRs(alreadyPaid)}"
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            HorizontalDivider(color = BillInk, thickness = 1.5.dp)
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    when {
                                        bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST && isPaid -> "Total Paid"
                                        bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST -> "Balance Due"
                                        else -> "Grand Total"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        color = BillInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                                Text(
                                    Formatters.formatRs(bill.grandTotal),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        color = BillInk,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider(color = BillRule)
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Digital Khata",
                                style = MaterialTheme.typography.labelSmall,
                                color = BillMuted
                            )
                            Text(
                                text = Formatters.formatDateTime(bill.timestamp),
                                style = MaterialTheme.typography.labelSmall,
                                color = BillMuted
                            )
                        }
                    }
                }
            }
        }

        // Pinned bottom bar with optional Pay (for supplier purchase bills), Download, and Share buttons
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val canMarkPaid = !isPaid && bill.partyId != null && pendingAmount > 0.01
                if (isSupplierBill && canMarkPaid) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(KhataGreenButtonBrush)
                                .clickable { showSupplierPaySheet = true }
                                .testTag("pay_supplier_bill_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.AccountBalance,
                                    contentDescription = "Pay supplier",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "Pay",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.khataColors.brandFill)
                                .clickable { showMarkPaidConfirm = true }
                                .testTag("mark_bill_paid_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Mark bill as paid",
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "Mark Paid",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                } else if (isSupplierBill) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(KhataGreenButtonBrush)
                            .clickable { showSupplierPaySheet = true }
                            .testTag("pay_supplier_bill_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.AccountBalance,
                                contentDescription = "Supplier payment accounts",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Pay",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                } else if (canMarkPaid) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(KhataGreenButtonBrush)
                            .clickable { showMarkPaidConfirm = true }
                            .testTag("mark_bill_paid_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.CheckCircle,
                                contentDescription = "Mark bill as paid",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Mark as Paid (${Formatters.formatRs(pendingAmount)})",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                isExporting = true
                                val savedPath = withContext(Dispatchers.IO) {
                                    ShareAndPdfHelper.saveInvoiceImageToGallery(context, biz, bill, items, isPaid, isSupplierBill)
                                }
                                isExporting = false
                                if (savedPath != null) {
                                    onShowMessage("Saved bill image to $savedPath")
                                } else if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q) {
                                    saveImageFallbackLauncher.launch("DigitalKhata_Invoice_${bill.billNumber}.png")
                                } else {
                                    onShowMessage("Could not save bill image")
                                }
                            }
                        },
                        enabled = !isExporting,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, MaterialTheme.khataColors.brandAccent.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("download_bill_button")
                    ) {
                        Icon(
                            Icons.Filled.Download,
                            contentDescription = "Download bill image",
                            tint = MaterialTheme.khataColors.brandAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isExporting) "Saving..." else "Download",
                            color = MaterialTheme.khataColors.brandAccent,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                brush = KhataHorizontalBrush,
                                alpha = if (isExporting) 0.55f else 1f
                            )
                            .clickable(enabled = !isExporting) {
                                scope.launch {
                                    isExporting = true
                                    val file = withContext(Dispatchers.IO) {
                                        ShareAndPdfHelper.prepareInvoiceImageFile(context, biz, bill, items, isPaid, isSupplierBill)
                                    }
                                    isExporting = false
                                    ShareAndPdfHelper.sharePreparedFile(
                                        context,
                                        file,
                                        "image/png",
                                        "Share ${bill.displayCode()}"
                                    )
                                }
                            }
                            .testTag("share_invoice_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.Share,
                                contentDescription = "Share bill image",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Share",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }
    }

    if (showSupplierPaySheet && isSupplierBill) {
        ManagePaymentAccountsSheet(
            title = "Pay ${bill.customerName.ifBlank { "Supplier" }}",
            subtitle = "Copy account number to send ${Formatters.formatRs(if (pendingAmount > 0.01) pendingAmount else bill.grandTotal)}",
            accounts = supplierPaymentAccounts,
            allowEditDelete = true,
            onAddAccount = { bank, holder, number ->
                bill.partyId?.let { pid ->
                    onAddPaymentAccount(pid, bank, holder, number)
                }
            },
            onUpdateAccount = onUpdatePaymentAccount,
            onDeleteAccount = onDeletePaymentAccount,
            onCopied = onShowMessage,
            onDismiss = { showSupplierPaySheet = false }
        )
    }

    if (showOwnAccountPicker && !isSupplierBill) {
        val currentMatchId = ownPaymentAccounts.firstOrNull {
            it.accountNumber == bill.paymentAccountNumber && it.bankName == bill.paymentBankName
        }?.id
        SelectReceivingAccountSheet(
            accounts = ownPaymentAccounts,
            selectedAccountId = currentMatchId,
            onSelect = { acct ->
                onUpdateBillPaymentAccount(bill, acct)
            },
            onAddOwnAccount = { bank, holder, number ->
                onAddPaymentAccount(null, bank, holder, number)
            },
            onDismiss = { showOwnAccountPicker = false }
        )
    }

    if (showMarkPaidConfirm) {
        AlertDialog(
            onDismissRequest = { showMarkPaidConfirm = false },
            title = { Text("Mark ${if (isTotalBill) "Total" else "Bill"} as Paid?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Confirm payment of ${Formatters.formatRs(pendingAmount)} for ${bill.displayCode()}.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showMarkPaidConfirm = false
                        onMarkAsPaid(bill)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KhataGreen, contentColor = Color.White)
                ) {
                    Text("Mark Paid")
                }
            },
            dismissButton = {
                TextButton(onClick = { showMarkPaidConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "Move ${bill.displayCode()} to Bin?",
            message = "${bill.displayCode()} will be moved to the Recycle Bin.",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDelete(bill.id)
            }
        )
    }
}

@Composable
private fun InvoiceSummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = BillInkSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, color = BillInk))
    }
}
