package com.example.ui.screens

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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ItemIngredientEntity
import com.example.data.PaymentAccountEntity
import com.example.data.StockItemEntity
import com.example.data.StockRecipeHelper
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGreenButtonBrush
import com.example.ui.components.KhataRedButtonBrush
import com.example.ui.components.SelectReceivingAccountSheet
import com.example.ui.components.SelectedReceivingAccountRow
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.khataColors
import com.example.util.Formatters

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouGaveItemsBottomSheet(
    partyName: String,
    stockItems: List<StockItemEntity>,
    allIngredients: List<ItemIngredientEntity> = emptyList(),
    isSupplierPurchase: Boolean = false,
    ownPaymentAccounts: List<PaymentAccountEntity> = emptyList(),
    onAddOwnPaymentAccount: (bankName: String, holderName: String, accountNumber: String) -> Unit = { _, _, _ -> },
    onCreateNewItem: () -> Unit,
    onSaveItemizedSale: (
        totalAmount: Double,
        note: String,
        deductions: List<Triple<StockItemEntity, Double, Double>>,
        deductFromStock: Boolean,
        paymentAccount: PaymentAccountEntity?
    ) -> Unit,
    onSaveManualAmount: (amount: Double, note: String, paymentAccount: PaymentAccountEntity?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var modeTab by remember { mutableIntStateOf(0) } // 0 = Select Items, 1 = Manual Amount
    var searchQuery by remember { mutableStateOf("") }
    var updateStock by remember { mutableStateOf(true) }

    var selectedAccountId by remember { mutableStateOf(ownPaymentAccounts.firstOrNull()?.id) }
    var userClearedAccount by remember { mutableStateOf(false) }
    LaunchedEffect(ownPaymentAccounts) {
        if (!userClearedAccount && selectedAccountId == null) {
            selectedAccountId = ownPaymentAccounts.firstOrNull()?.id
        }
    }
    var showAccountPicker by remember { mutableStateOf(false) }
    val selectedPaymentAccount = remember(ownPaymentAccounts, selectedAccountId, userClearedAccount) {
        if (userClearedAccount) null
        else ownPaymentAccounts.firstOrNull { it.id == selectedAccountId } ?: ownPaymentAccounts.firstOrNull()
    }

    val accentColor = if (isSupplierPurchase) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative
    val accentSoftBg = if (isSupplierPurchase) MaterialTheme.khataColors.greenSoft else MaterialTheme.khataColors.redSoft
    val buttonBrush = if (isSupplierPurchase) KhataGreenButtonBrush else KhataRedButtonBrush
    val defaultRateFor: (StockItemEntity) -> Double = { item ->
        if (isSupplierPurchase) item.purchasePrice else item.salePrice
    }

    // Map of itemId -> qty selected and optional overridden sale price
    val selectedQty = remember { mutableStateMapOf<Long, Double>() }
    val customRates = remember { mutableStateMapOf<Long, Double>() }

    var editingQtyItem by remember { mutableStateOf<StockItemEntity?>(null) }
    var editingRateItem by remember { mutableStateOf<StockItemEntity?>(null) }

    // Manual tab state
    var manualAmountText by remember { mutableStateOf("") }
    var manualNoteText by remember { mutableStateOf("") }
    var manualError by remember { mutableStateOf<String?>(null) }

    val itemsById = remember(stockItems) { stockItems.associateBy { it.id } }
    val ingredientsByParent = remember(allIngredients) { allIngredients.groupBy { it.parentItemId } }

    val filteredItems = remember(stockItems, searchQuery) {
        if (searchQuery.isBlank()) stockItems
        else {
            val q = searchQuery.trim().lowercase()
            stockItems.filter {
                it.name.lowercase().contains(q) ||
                    it.category.lowercase().contains(q) ||
                    it.unit.lowercase().contains(q)
            }
        }
    }

    val chosenPairs = remember(stockItems, selectedQty.toMap(), customRates.toMap(), isSupplierPurchase) {
        stockItems.mapNotNull { item ->
            val qty = selectedQty[item.id] ?: 0.0
            if (qty > 0.0) {
                val rate = customRates[item.id] ?: defaultRateFor(item)
                Triple(item, qty, rate)
            } else null
        }
    }
    val totalWorth = chosenPairs.sumOf { (_, qty, rate) -> qty * rate }
    val autoNote = remember(chosenPairs) {
        chosenPairs.joinToString(", ") { (item, qty, rate) ->
            val unitShort = item.unit.substringAfter("(", "").substringBefore(")").ifBlank { item.unit }
            "${Formatters.formatQty(qty)} $unitShort ${item.name} @ ${Formatters.formatAmount(rate)}"
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .imePadding()
                .padding(bottom = 10.dp)
        ) {
            // Sheet header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSupplierPurchase) "You Got from $partyName" else "You Gave to $partyName",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isSupplierPurchase) "Select bought items to auto-calculate total cost"
                        else "Select sold items to auto-calculate total worth",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.khataColors.textSecondary)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Mode toggle: Select Items | Manual Amount
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.khataColors.chipBg)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Select Items", "Manual Amount").forEachIndexed { idx, label ->
                    val selected = modeTab == idx
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
                        shadowElevation = if (selected) 2.dp else 0.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { modeTab = idx }
                            .testTag("you_gave_mode_$idx")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = if (selected) accentColor else MaterialTheme.khataColors.textSecondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (modeTab == 0) {
                // Search + Create New Item button row
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.khataColors.subtle,
                        border = BorderStroke(1.dp, MaterialTheme.khataColors.divider)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Search, contentDescription = "Search", tint = MaterialTheme.khataColors.textMuted, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text("Search saved items...", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textMuted)
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurface),
                                    cursorBrush = SolidColor(MaterialTheme.khataColors.brandAccent),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.khataColors.brandTint,
                        border = BorderStroke(1.dp, MaterialTheme.khataColors.brandAccent.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(onClick = onCreateNewItem)
                            .testTag("you_gave_create_item_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Create item", tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "New Item",
                                style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (filteredItems.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Filled.Inventory2,
                        title = if (stockItems.isEmpty()) "No saved items yet" else "No matching items",
                        subtitle = if (isSupplierPurchase) "Create items once with their purchase price and unit, then quick-select them every time you buy."
                        else "Create items once with their sale price and unit, then quick-select them every time you sell.",
                        actionLabel = "+ Add Item",
                        onAction = onCreateNewItem,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredItems, key = { it.id }) { item ->
                            val qty = selectedQty[item.id] ?: 0.0
                            val rate = customRates[item.id] ?: defaultRateFor(item)
                            val active = qty > 0.0
                            var qtyInput by remember(item.id) {
                                mutableStateOf(if (qty > 0.0) Formatters.formatQty(qty).replace(",", "") else "")
                            }

                            // Keep inline text synced if qty changes via + / - / dialog
                            LaunchedEffect(qty) {
                                val parsed = qtyInput.toDoubleOrNull() ?: 0.0
                                if (kotlin.math.abs(parsed - qty) > 0.0001) {
                                    qtyInput = if (qty > 0.0) Formatters.formatQty(qty).replace(",", "") else ""
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) accentSoftBg else MaterialTheme.khataColors.subtle,
                                border = BorderStroke(
                                    width = if (active) 1.5.dp else 1.dp,
                                    color = if (active) accentColor.copy(alpha = 0.65f) else MaterialTheme.khataColors.divider
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        ItemThumbnail(name = item.name, photoPath = item.photoPath, size = 40.dp)
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.name,
                                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            val recipeCount = ingredientsByParent[item.id]?.size ?: 0
                                            val canMake = StockRecipeHelper.canMakeUnits(item.id, itemsById, ingredientsByParent)
                                            Text(
                                                text = buildString {
                                                    if (item.category.isNotBlank()) append("${item.category} · ")
                                                    append(item.unit)
                                                    if (recipeCount > 0 && canMake != null) {
                                                        append(" · Assembled ($recipeCount) · Make: ${Formatters.formatQty(canMake)}")
                                                    } else {
                                                        append(" · Stock: ${Formatters.formatQty(item.quantity)}")
                                                    }
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.khataColors.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (active) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = Formatters.formatRs(qty * rate),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    color = accentColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            )
                                        }
                                    }

                                    // Rate (tappable) + always-visible [ - | type qty | + ] stepper row
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { editingRateItem = item }
                                        ) {
                                            Text(
                                                text = "${Formatters.formatRs(rate)} / ${item.unit.substringAfter("(", "").substringBefore(")").ifBlank { item.unit }}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = MaterialTheme.khataColors.brandAccent,
                                                    fontWeight = FontWeight.SemiBold
                                                ),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (active) MaterialTheme.colorScheme.surface
                                                        else MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                                                    )
                                                    .clickable(enabled = active) {
                                                        val next = (qty - 1.0).coerceAtLeast(0.0)
                                                        if (next <= 0.0) {
                                                            selectedQty.remove(item.id)
                                                            qtyInput = ""
                                                        } else {
                                                            selectedQty[item.id] = next
                                                            qtyInput = Formatters.formatQty(next).replace(",", "")
                                                        }
                                                    }
                                                    .testTag("qty_minus_${item.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Filled.Remove,
                                                    contentDescription = "Decrease qty",
                                                    tint = if (active) accentColor else MaterialTheme.khataColors.textMuted.copy(alpha = 0.5f),
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }

                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (active) accentColor.copy(alpha = 0.7f) else MaterialTheme.khataColors.divider
                                                ),
                                                modifier = Modifier
                                                    .widthIn(min = 56.dp, max = 78.dp)
                                                    .height(36.dp)
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 6.dp)
                                                ) {
                                                    if (qtyInput.isEmpty()) {
                                                        Text(
                                                            text = "0",
                                                            style = MaterialTheme.typography.titleSmall.copy(
                                                                color = MaterialTheme.khataColors.textMuted,
                                                                fontWeight = FontWeight.Medium
                                                            ),
                                                            textAlign = TextAlign.Center
                                                        )
                                                    }
                                                    BasicTextField(
                                                        value = qtyInput,
                                                        onValueChange = { raw ->
                                                            val filtered = buildString {
                                                                var dotSeen = false
                                                                for (c in raw) {
                                                                    if (c.isDigit()) append(c)
                                                                    else if (c == '.' && !dotSeen) {
                                                                        append(c)
                                                                        dotSeen = true
                                                                    }
                                                                }
                                                            }
                                                            qtyInput = filtered
                                                            val parsed = filtered.toDoubleOrNull()
                                                            if (parsed == null || parsed <= 0.0) {
                                                                selectedQty.remove(item.id)
                                                            } else {
                                                                selectedQty[item.id] = parsed
                                                            }
                                                        },
                                                        singleLine = true,
                                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                                        textStyle = MaterialTheme.typography.titleSmall.copy(
                                                            color = if (active) accentColor else MaterialTheme.colorScheme.onSurface,
                                                            fontWeight = FontWeight.Bold,
                                                            textAlign = TextAlign.Center
                                                        ),
                                                        cursorBrush = SolidColor(MaterialTheme.khataColors.brandAccent),
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .testTag("qty_input_${item.id}")
                                                    )
                                                }
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .minimumInteractiveComponentSize()
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .background(if (active) accentColor else MaterialTheme.khataColors.brandFill)
                                                    .clickable {
                                                        val next = qty + 1.0
                                                        selectedQty[item.id] = next
                                                        qtyInput = Formatters.formatQty(next).replace(",", "")
                                                    }
                                                    .testTag("qty_plus_${item.id}"),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    Icons.Filled.Add,
                                                    contentDescription = "Increase qty",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.khataColors.divider)

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (chosenPairs.isNotEmpty()) {
                        Text(
                            text = autoNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.khataColors.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (!isSupplierPurchase) {
                        SelectedReceivingAccountRow(
                            selectedAccount = selectedPaymentAccount,
                            onClick = { showAccountPicker = true }
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { updateStock = !updateStock },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = updateStock,
                            onCheckedChange = { updateStock = it },
                            colors = CheckboxDefaults.colors(checkedColor = if (isSupplierPurchase) KhataGreen else MaterialTheme.khataColors.brandFill)
                        )
                        Text(
                            text = if (isSupplierPurchase) "Also add purchased items to Stock Book"
                            else "Also deduct sold items from Stock Book",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .shadow(if (chosenPairs.isNotEmpty() && totalWorth > 0) 4.dp else 0.dp, RoundedCornerShape(25.dp))
                            .clip(RoundedCornerShape(25.dp))
                            .background(
                                brush = buttonBrush,
                                alpha = if (chosenPairs.isNotEmpty() && totalWorth > 0) 1f else 0.4f
                            )
                            .clickable(enabled = chosenPairs.isNotEmpty() && totalWorth > 0) {
                                onSaveItemizedSale(
                                    totalWorth,
                                    autoNote,
                                    chosenPairs,
                                    updateStock,
                                    if (isSupplierPurchase) null else selectedPaymentAccount
                                )
                            }
                            .testTag("save_you_gave_items_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (chosenPairs.isEmpty()) {
                                "SELECT ITEMS TO CONTINUE"
                            } else {
                                "SAVE & CREATE BILL · ${Formatters.formatRs(totalWorth)}"
                            },
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        )
                    }
                }
            } else {
                // Manual Amount fallback tab
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = manualAmountText,
                        onValueChange = {
                            manualAmountText = it.filter { c -> c.isDigit() || c == '.' }
                            manualError = null
                        },
                        label = { Text("Amount (Rs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        isError = manualError != null,
                        supportingText = manualError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth().testTag("amount_input")
                    )
                    OutlinedTextField(
                        value = manualNoteText,
                        onValueChange = { manualNoteText = it },
                        label = { Text("Details / Note (optional)") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("note_input")
                    )
                    if (!isSupplierPurchase) {
                        SelectedReceivingAccountRow(
                            selectedAccount = selectedPaymentAccount,
                            onClick = { showAccountPicker = true }
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clip(RoundedCornerShape(25.dp))
                            .background(buttonBrush)
                            .clickable {
                                val amt = manualAmountText.toDoubleOrNull()
                                if (amt == null || amt <= 0.0) {
                                    manualError = "Enter a valid amount"
                                } else {
                                    onSaveManualAmount(amt, manualNoteText, if (isSupplierPurchase) null else selectedPaymentAccount)
                                }
                            }
                            .testTag("dialog_save_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "SAVE & CREATE BILL",
                            style = MaterialTheme.typography.labelLarge.copy(color = Color.White, fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }

    editingQtyItem?.let { item ->
        var text by remember { mutableStateOf(Formatters.formatQty(selectedQty[item.id] ?: 0.0).replace(",", "")) }
        AlertDialog(
            onDismissRequest = { editingQtyItem = null },
            title = { Text("Quantity — ${item.name}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Enter quantity (${item.unit})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val v = text.toDoubleOrNull() ?: 0.0
                        if (v <= 0.0) selectedQty.remove(item.id) else selectedQty[item.id] = v
                        editingQtyItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White)
                ) { Text("Set") }
            },
            dismissButton = { TextButton(onClick = { editingQtyItem = null }) { Text("Cancel") } }
        )
    }

    editingRateItem?.let { item ->
        var text by remember { mutableStateOf(Formatters.formatAmount(customRates[item.id] ?: defaultRateFor(item)).replace(",", "")) }
        AlertDialog(
            onDismissRequest = { editingRateItem = null },
            title = { Text("Unit Rate — ${item.name}", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                    label = {
                        Text(
                            if (isSupplierPurchase) "Purchase Price per ${item.unit} (Rs)"
                            else "Sale Price per ${item.unit} (Rs)"
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val v = text.toDoubleOrNull()
                        if (v != null && v >= 0.0) customRates[item.id] = v
                        editingRateItem = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = KhataGreen, contentColor = Color.White)
                ) { Text("Apply") }
            },
            dismissButton = { TextButton(onClick = { editingRateItem = null }) { Text("Cancel") } }
        )
    }

    if (showAccountPicker && !isSupplierPurchase) {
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
