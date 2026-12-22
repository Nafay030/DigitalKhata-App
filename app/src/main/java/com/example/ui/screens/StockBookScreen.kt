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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BusinessEntity
import com.example.data.StockItemEntity
import com.example.data.StockMoveType
import com.example.data.StockMovementEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DualBottomActionButtons
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InitialAvatar
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataPillFab
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.DividerLight
import com.example.ui.theme.KhataAmber
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.KhataRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import kotlinx.coroutines.flow.Flow

@Composable
fun StockBookScreen(
    activeBusiness: BusinessEntity?,
    items: List<StockItemEntity>,
    movements: List<StockMovementEntity>,
    onBack: () -> Unit,
    onItemClick: (Long) -> Unit,
    onAddItem: (name: String, unit: String, qty: Double, purchasePrice: Double, salePrice: Double, lowStock: Double) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = All Items, 1 = Low Stock
    var searchQuery by remember { mutableStateOf("") }
    var sortHighFirst by remember { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showValuationDialog by remember { mutableStateOf(false) }

    val baseItems = remember(items, selectedTab) {
        if (selectedTab == 1) items.filter { it.quantity <= it.lowStockThreshold } else items
    }

    val filtered = remember(baseItems, searchQuery, sortHighFirst) {
        var res = if (searchQuery.isBlank()) baseItems
        else baseItems.filter {
            it.name.lowercase().contains(searchQuery.trim().lowercase()) ||
                it.unit.lowercase().contains(searchQuery.trim().lowercase())
        }
        if (sortHighFirst) res = res.sortedByDescending { it.quantity }
        res
    }

    val stockValue = items.sumOf { it.quantity * it.purchasePrice }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            KhataGradientHeader(
                title = "Stock Book",
                onBack = onBack,
                bottomPadding = 34.dp,
                subContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        listOf("All Items", "Low Stock").forEachIndexed { idx, label ->
                            val selected = selectedTab == idx
                            Column(
                                modifier = Modifier
                                    .clickable { selectedTab = idx }
                                    .padding(top = 4.dp)
                                    .testTag("stock_tab_$idx"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = if (selected) Color.White else Color.White.copy(alpha = 0.72f),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Box(
                                    modifier = Modifier
                                        .width(72.dp)
                                        .height(3.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (selected) Color.White else Color.Transparent)
                                )
                            }
                        }
                    }
                }
            )

            OverlapSummaryCard(modifier = Modifier.offset(y = (-22).dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showValuationDialog = true }
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Total Items: ${items.size}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier.weight(1f)
                    )
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(DividerLight))
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Stock valuation",
                        tint = KhataRed
                    )
                }
            }

            // Side-by-side Stock IN Report / Stock OUT Report buttons matching Screenshot 21
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .offset(y = (-10).dp)
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val inMoves = movements.filter { it.type == StockMoveType.IN }
                            val nameMap = items.associate { it.id to it.name }
                            ShareAndPdfHelper.shareTablePdf(
                                context = context,
                                fileName = "stock_in_report",
                                businessName = activeBusiness?.name ?: "Digital Khata",
                                reportTitle = "Stock IN Report",
                                summaryLine = "Total IN Movements: ${inMoves.size}",
                                headers = listOf("Date", "Item", "Qty", "Note"),
                                rows = inMoves.map {
                                    listOf(Formatters.formatDateOnly(it.timestamp), nameMap[it.itemId] ?: "Item", Formatters.formatQty(it.quantity), it.note.ifBlank { "-" })
                                }
                            )
                        }
                        .testTag("stock_in_report_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Stock IN Report", style = MaterialTheme.typography.labelLarge.copy(color = KhataGreen, fontWeight = FontWeight.Bold))
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .shadow(2.dp, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            val outMoves = movements.filter { it.type == StockMoveType.OUT }
                            val nameMap = items.associate { it.id to it.name }
                            ShareAndPdfHelper.shareTablePdf(
                                context = context,
                                fileName = "stock_out_report",
                                businessName = activeBusiness?.name ?: "Digital Khata",
                                reportTitle = "Stock OUT Report",
                                summaryLine = "Total OUT Movements: ${outMoves.size}",
                                headers = listOf("Date", "Item", "Qty", "Note"),
                                rows = outMoves.map {
                                    listOf(Formatters.formatDateOnly(it.timestamp), nameMap[it.itemId] ?: "Item", Formatters.formatQty(it.quantity), it.note.ifBlank { "-" })
                                }
                            )
                        }
                        .testTag("stock_out_report_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Stock OUT Report", style = MaterialTheme.typography.labelLarge.copy(color = KhataRed, fontWeight = FontWeight.Bold))
                    }
                }
            }

            SearchFilterPdfRow(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search",
                onFilterClick = { sortHighFirst = !sortHighFirst },
                filterActive = sortHighFirst,
                onPdfClick = {
                    ShareAndPdfHelper.shareTablePdf(
                        context = context,
                        fileName = "stock_inventory_report",
                        businessName = activeBusiness?.name ?: "Digital Khata",
                        reportTitle = "Stock Inventory Report",
                        summaryLine = "Total Items: ${filtered.size}  |  Valuation: ${Formatters.formatRs(stockValue)}",
                        headers = listOf("Item", "Qty", "Unit", "Sale Price"),
                        rows = filtered.map {
                            listOf(it.name, Formatters.formatQty(it.quantity), it.unit, Formatters.formatRs(it.salePrice))
                        }
                    )
                }
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.Inventory2,
                    title = if (selectedTab == 1) "No low stock items" else "No inventory items yet",
                    subtitle = if (selectedTab == 1) "All stocked products are above their low-stock threshold."
                    else "Tap + ADD ITEM to track quantities, purchase/sale prices, and low-stock alerts.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(bottom = 96.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val qtyColor = when {
                            item.quantity <= 0 -> KhataRed
                            item.quantity <= item.lowStockThreshold -> KhataAmber
                            else -> KhataGreen
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onItemClick(item.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            InitialAvatar(
                                name = item.name,
                                bgColor = MaterialTheme.colorScheme.surfaceVariant,
                                textColor = TextSecondary,
                                size = 44.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.name,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    Formatters.formatDateTime(item.updatedAt),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    Formatters.formatQty(item.quantity),
                                    style = MaterialTheme.typography.titleMedium.copy(color = qtyColor, fontWeight = FontWeight.Bold)
                                )
                                Text(item.unit, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                        HorizontalDivider(color = DividerLight, modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                    }
                }
            }
        }

        KhataPillFab(
            text = "ADD ITEM",
            icon = Icons.Filled.AddBox,
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 16.dp, bottom = 16.dp),
            tag = "add_stock_item_fab"
        )
    }

    if (showAddDialog) {
        StockItemFormDialog(
            title = "Add Stock Item",
            onDismiss = { showAddDialog = false },
            onSave = { name, unit, qty, pPrice, sPrice, low ->
                showAddDialog = false
                onAddItem(name, unit, qty, pPrice, sPrice, low)
            }
        )
    }

    if (showValuationDialog) {
        val lowCount = items.count { it.quantity <= it.lowStockThreshold }
        AlertDialog(
            onDismissRequest = { showValuationDialog = false },
            title = { Text("Inventory Summary", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total Items: ${items.size}")
                    Text("Low Stock Items: $lowCount", color = if (lowCount > 0) KhataAmber else KhataGreen)
                    Text("Estimated Cost Value: ${Formatters.formatRs(stockValue)}", fontWeight = FontWeight.Bold)
                }
            },
            confirmButton = {
                TextButton(onClick = { showValuationDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
fun StockDetailScreen(
    item: StockItemEntity?,
    movementsFlow: Flow<List<StockMovementEntity>>,
    onBack: () -> Unit,
    onRecordMovement: (StockItemEntity, String, Double, Double, String) -> Unit,
    onUpdateItem: (StockItemEntity) -> Unit,
    onDeleteItem: (Long) -> Unit
) {
    BackHandler { onBack() }
    if (item == null) {
        Column(Modifier.fillMaxSize()) {
            KhataGradientHeader(title = "Stock Item", onBack = onBack)
            EmptyStateView(Icons.Filled.Inventory2, "Item not found", "This item may have been deleted.")
        }
        return
    }

    val movements by movementsFlow.collectAsState(initial = emptyList())
    var moveDialogType by remember { mutableStateOf<String?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = item.name,
            onBack = onBack,
            actions = {
                IconButton(onClick = { showEditDialog = true }) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit item", tint = Color.White)
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete item", tint = Color.White)
                }
            }
        )

        OverlapSummaryCard(modifier = Modifier.offset(y = (-28).dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Available Stock", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    Text(
                        "${Formatters.formatQty(item.quantity)} ${item.unit}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = if (item.quantity <= item.lowStockThreshold) KhataRed else KhataGreen,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Purchase: ${Formatters.formatRs(item.purchasePrice)}", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Text("Sale: ${Formatters.formatRs(item.salePrice)}", style = MaterialTheme.typography.labelMedium.copy(color = BrandOrange, fontWeight = FontWeight.SemiBold))
                }
            }
        }

        Text(
            "STOCK MOVEMENTS",
            style = MaterialTheme.typography.labelMedium.copy(color = TextMuted, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-12).dp)
        )

        if (movements.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.Inventory2,
                title = "No stock history yet",
                subtitle = "Use STOCK OUT or STOCK IN below to update inventory levels.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(movements, key = { it.id }) { mv ->
                    val isIn = mv.type == StockMoveType.IN
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mv.note.ifBlank { if (isIn) "Stock IN" else "Stock OUT" }, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(Formatters.formatDateTime(mv.timestamp), style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                        Text(
                            text = "${if (isIn) "+" else "-"}${Formatters.formatQty(mv.quantity)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = if (isIn) KhataGreen else KhataRed,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    HorizontalDivider(color = DividerLight)
                }
            }
        }

        DualBottomActionButtons(
            leftText = "STOCK OUT",
            rightText = "STOCK IN",
            onLeftClick = { moveDialogType = StockMoveType.OUT },
            onRightClick = { moveDialogType = StockMoveType.IN }
        )
    }

    moveDialogType?.let { type ->
        val isIn = type == StockMoveType.IN
        var qtyText by remember { mutableStateOf("") }
        var noteText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { moveDialogType = null },
            title = { Text(if (isIn) "Stock IN" else "Stock OUT", color = if (isIn) KhataGreen else KhataRed, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Quantity (${item.unit})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val qty = qtyText.toDoubleOrNull() ?: 0.0
                        if (qty > 0) {
                            onRecordMovement(item, type, qty, if (isIn) item.purchasePrice else item.salePrice, noteText)
                            moveDialogType = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = if (isIn) KhataGreen else KhataRed)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { moveDialogType = null }) { Text("Cancel") } }
        )
    }

    if (showEditDialog) {
        StockItemFormDialog(
            title = "Edit Stock Item",
            existing = item,
            onDismiss = { showEditDialog = false },
            onSave = { name, unit, qty, pPrice, sPrice, low ->
                onUpdateItem(item.copy(name = name, unit = unit, quantity = qty, purchasePrice = pPrice, salePrice = sPrice, lowStockThreshold = low))
                showEditDialog = false
            }
        )
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "Move Item to Bin?",
            message = "\"${item.name}\" will be moved to the Recycle Bin.",
            onDismiss = { showDeleteConfirm = false },
            onConfirm = {
                showDeleteConfirm = false
                onDeleteItem(item.id)
            }
        )
    }
}

@Composable
private fun StockItemFormDialog(
    title: String,
    existing: StockItemEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, Double, Double, Double) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var unit by remember { mutableStateOf(existing?.unit ?: "Pieces (pcs)") }
    var qty by remember { mutableStateOf(existing?.let { Formatters.formatQty(it.quantity).replace(",", "") } ?: "") }
    var purchase by remember { mutableStateOf(existing?.let { Formatters.formatAmount(it.purchasePrice).replace(",", "") } ?: "") }
    var sale by remember { mutableStateOf(existing?.let { Formatters.formatAmount(it.salePrice).replace(",", "") } ?: "") }
    var lowStock by remember { mutableStateOf(existing?.let { Formatters.formatQty(it.lowStockThreshold).replace(",", "") } ?: "5") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Item Name") }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("stock_name_input"))
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (e.g. Pieces (pcs), Bottles)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = qty, onValueChange = { qty = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = lowStock, onValueChange = { lowStock = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Low Alert") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = purchase, onValueChange = { purchase = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Buy Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = sale, onValueChange = { sale = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Sale Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f))
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            name.trim(),
                            unit.trim().ifBlank { "Pieces (pcs)" },
                            qty.toDoubleOrNull() ?: 0.0,
                            purchase.toDoubleOrNull() ?: 0.0,
                            sale.toDoubleOrNull() ?: 0.0,
                            lowStock.toDoubleOrNull() ?: 5.0
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
                modifier = Modifier.testTag("save_stock_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
