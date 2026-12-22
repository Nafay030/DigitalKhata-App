package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.BillPaymentMode
import com.example.data.BusinessEntity
import com.example.data.PartyEntity
import com.example.data.PartyType
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.DividerLight
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.KhataNavy
import com.example.ui.theme.KhataRed
import com.example.ui.theme.KhataSlate
import com.example.ui.theme.KhataTeal
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import kotlinx.coroutines.flow.Flow

private val invoiceAccentColors = listOf(BrandOrange, KhataSlate, KhataTeal, KhataNavy)

private data class DraftLineItem(
    val description: String = "",
    val qty: String = "1",
    val price: String = ""
)

@Composable
fun BillEditorScreen(
    existingBill: BillEntity?,
    parties: List<PartyEntity>,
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
        syncToCashOrParty: Boolean
    ) -> Unit
) {
    BackHandler { onBack() }

    val customers = remember(parties) { parties.filter { it.type != PartyType.BANK } }
    var selectedPartyId by remember { mutableStateOf(existingBill?.partyId) }
    var customerName by remember { mutableStateOf(existingBill?.customerName ?: "") }
    var showCustomerMenu by remember { mutableStateOf(false) }

    var taxText by remember { mutableStateOf(existingBill?.let { if (it.taxPercent > 0) Formatters.formatQty(it.taxPercent) else "" } ?: "") }
    var discountText by remember { mutableStateOf(existingBill?.let { if (it.discountPercent > 0) Formatters.formatQty(it.discountPercent) else "" } ?: "") }
    var paymentMode by remember { mutableStateOf(existingBill?.paymentMode ?: BillPaymentMode.CASH_IN) }
    var notes by remember { mutableStateOf(existingBill?.notes ?: "") }
    var terms by remember { mutableStateOf(existingBill?.terms ?: "Thank you for your business!") }
    var colorIndex by remember { mutableIntStateOf(existingBill?.colorIndex ?: 0) }
    var syncLedger by remember { mutableStateOf(existingBill == null) }
    var validationError by remember { mutableStateOf<String?>(null) }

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
            title = if (existingBill == null) "Create Digital Bill" else "Edit Bill #${existingBill.billNumber}",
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
                                label = { Text("Customer Name (or pick below)") },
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
                                            text = { Text(p.name) },
                                            onClick = {
                                                customerName = p.name
                                                selectedPartyId = p.id
                                                showCustomerMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(BillPaymentMode.CASH_IN to "Cash In (Paid)", BillPaymentMode.CREDIT to "Credit (Ledger)").forEach { (mode, label) ->
                                val active = paymentMode == mode
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) (if (mode == BillPaymentMode.CASH_IN) KhataGreen else BrandOrange) else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.weight(1f).height(42.dp).clip(RoundedCornerShape(12.dp)).clickable { paymentMode = mode }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = if (active) Color.White else TextSecondary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        if (existingBill == null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { syncLedger = !syncLedger }
                            ) {
                                Checkbox(checked = syncLedger, onCheckedChange = { syncLedger = it })
                                Text(
                                    text = if (paymentMode == BillPaymentMode.CASH_IN) "Also add to Cash Book automatically"
                                    else "Also add to selected party ledger",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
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
                                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove item", tint = KhataRed)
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
                                if (idx < lines.lastIndex) HorizontalDivider(color = DividerLight)
                            }
                        }
                    }
                }
            }

            item {
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Totals & Invoice Style", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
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
                        OutlinedTextField(value = terms, onValueChange = { terms = it }, label = { Text("Terms & Conditions") }, modifier = Modifier.fillMaxWidth())

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("Colour", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            invoiceAccentColors.forEachIndexed { idx, col ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(if (colorIndex == idx) 3.dp else 0.dp, Color.Black.copy(alpha = 0.25f), CircleShape)
                                        .clickable { colorIndex = idx }
                                )
                            }
                        }

                        HorizontalDivider(color = DividerLight)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Sub-total", color = TextSecondary)
                            Text(Formatters.formatRs(subtotal), fontWeight = FontWeight.Medium)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Grand Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                            Text(Formatters.formatRs(grandTotal), style = MaterialTheme.typography.titleLarge.copy(color = BrandOrange, fontWeight = FontWeight.Bold))
                        }
                    }
                }
            }

            if (validationError != null) {
                item {
                    Text(validationError!!, color = KhataRed, style = MaterialTheme.typography.bodySmall)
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
                                terms,
                                colorIndex,
                                existingBill?.timestamp ?: System.currentTimeMillis(),
                                syncLedger
                            )
                        }
                    },
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_bill_button")
                ) {
                    Text("Save & Preview Invoice", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }
    }
}

@Composable
fun BillPreviewScreen(
    bill: BillEntity?,
    activeBusiness: BusinessEntity?,
    itemsFlow: Flow<List<BillItemEntity>>,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onColorChange: (BillEntity, Int) -> Unit,
    onDelete: (Long) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    if (bill == null) {
        Column(Modifier.fillMaxSize()) {
            KhataGradientHeader(title = "Invoice Preview", onBack = onBack)
            EmptyStateView(Icons.Filled.Print, "Bill not found", "This bill may have been moved to the Recycle Bin.")
        }
        return
    }

    val items by itemsFlow.collectAsState(initial = emptyList())
    val accent = invoiceAccentColors.getOrElse(bill.colorIndex) { BrandOrange }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = "Invoice #${bill.billNumber}",
            onBack = onBack,
            bottomPadding = 16.dp,
            actions = {
                IconButton(onClick = { onEdit(bill.id) }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit bill", tint = Color.White)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete bill", tint = Color.White)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Exact Invoice Paper Card matching Screenshot 7!
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth().shadow(6.dp, RoundedCornerShape(14.dp))
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Box(modifier = Modifier.fillMaxWidth().height(10.dp).background(accent))
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column {
                                    Text(
                                        text = "INVOICE",
                                        style = MaterialTheme.typography.displaySmall.copy(
                                            color = accent,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 1.sp
                                        )
                                    )
                                    Text(
                                        text = activeBusiness?.name ?: "My Business",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = Color(0xFF1F2937))
                                    )
                                    if (!activeBusiness?.phone.isNullOrBlank()) {
                                        Text(activeBusiness?.phone ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    if (!activeBusiness?.address.isNullOrBlank()) {
                                        Text(activeBusiness?.address ?: "", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Receipt No: #${bill.billNumber}", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold, color = Color(0xFF1F2937)))
                                    Text("Date: ${Formatters.formatDateOnly(bill.timestamp)}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (bill.paymentMode == BillPaymentMode.CASH_IN) KhataGreen else accent
                                    ) {
                                        Text(
                                            bill.paymentMode.replace("_", " "),
                                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White, fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))
                            Text("BILL TO", style = MaterialTheme.typography.labelSmall.copy(color = TextMuted, fontWeight = FontWeight.Bold))
                            Text(bill.customerName.ifBlank { "Walk-in Customer" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold, color = Color(0xFF1F2937)))

                            Spacer(modifier = Modifier.height(14.dp))
                            // Colored Table Header
                            Row(
                                modifier = Modifier.fillMaxWidth().background(accent, RoundedCornerShape(4.dp)).padding(horizontal = 10.dp, vertical = 8.dp)
                            ) {
                                Text("ITEM", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(2f))
                                Text("QTY", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                                Text("COST", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                Text("TOTAL", color = Color.White, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                            }
                            items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(item.description, style = MaterialTheme.typography.bodySmall.copy(color = Color(0xFF1F2937)), modifier = Modifier.weight(2f))
                                    Text(Formatters.formatQty(item.quantity), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.weight(0.7f))
                                    Text(Formatters.formatAmount(item.unitPrice), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                    Text(Formatters.formatAmount(item.total), style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold, color = Color(0xFF1F2937)), textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                                }
                                HorizontalDivider(color = DividerLight)
                            }

                            Spacer(modifier = Modifier.height(14.dp))
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    if (bill.notes.isNotBlank()) {
                                        Text("Notes", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(bill.notes, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        Spacer(modifier = Modifier.height(6.dp))
                                    }
                                    if (bill.terms.isNotBlank()) {
                                        Text("Terms & Conditions", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
                                        Text(bill.terms, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    InvoiceSummaryRow("Sub-total", Formatters.formatRs(bill.subtotal))
                                    InvoiceSummaryRow("Tax (${Formatters.formatQty(bill.taxPercent)}%)", Formatters.formatRs(bill.subtotal * bill.taxPercent / 100.0))
                                    InvoiceSummaryRow("Discount (${Formatters.formatQty(bill.discountPercent)}%)", "-${Formatters.formatRs(bill.subtotal * bill.discountPercent / 100.0)}")
                                    HorizontalDivider(color = accent, thickness = 1.5.dp)
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("Grand Total", style = MaterialTheme.typography.labelLarge.copy(color = accent, fontWeight = FontWeight.Bold))
                                        Text(Formatters.formatRs(bill.grandTotal), style = MaterialTheme.typography.labelLarge.copy(color = accent, fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Color Customization & Share Toolbar matching Screenshot 7
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().shadow(3.dp, RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("Colour", style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary))
                            invoiceAccentColors.forEachIndexed { idx, col ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(if (bill.colorIndex == idx) 3.dp else 0.dp, Color.Black.copy(alpha = 0.28f), CircleShape)
                                        .clickable { onColorChange(bill, idx) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val text = "Invoice #${bill.billNumber} from ${activeBusiness?.name ?: "Digital Khata"}\nCustomer: ${bill.customerName.ifBlank { "Walk-in" }}\nTotal: ${Formatters.formatRs(bill.grandTotal)}"
                                    ShareAndPdfHelper.shareText(context, "Share Invoice Text", text)
                                },
                                border = BorderStroke(1.dp, DividerLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.Email, contentDescription = "Share text", tint = TextSecondary, modifier = Modifier.size(20.dp))
                            }
                            OutlinedButton(
                                onClick = {
                                    ShareAndPdfHelper.shareInvoicePdf(context, activeBusiness ?: BusinessEntity(name = "Digital Khata"), bill, items)
                                },
                                border = BorderStroke(1.dp, BrandOrange.copy(alpha = 0.4f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = "Export PDF", tint = BrandOrange, modifier = Modifier.size(20.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(KhataHorizontalBrush)
                                    .clickable {
                                        ShareAndPdfHelper.shareInvoicePdf(context, activeBusiness ?: BusinessEntity(name = "Digital Khata"), bill, items)
                                    }
                                    .testTag("share_invoice_button"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Share, contentDescription = "Share Invoice", tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Share", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "Move Bill to Bin?",
            message = "Bill #${bill.billNumber} will be moved to the Recycle Bin.",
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
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium, color = Color(0xFF1F2937)))
    }
}
