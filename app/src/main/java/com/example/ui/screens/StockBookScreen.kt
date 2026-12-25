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
import com.example.data.ItemIngredientEntity
import com.example.data.StockItemEntity
import com.example.data.StockMoveType
import com.example.data.StockMovementEntity
import com.example.data.StockRecipeHelper
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.DualBottomActionButtons
import com.example.ui.components.EmptyStateView
import com.example.ui.components.InitialAvatar
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataPillFab
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.KhataRed
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper
import kotlinx.coroutines.flow.Flow

@Composable
fun StockBookScreen(
    activeBusiness: BusinessEntity?,
    items: List<StockItemEntity>,
    allIngredients: List<ItemIngredientEntity> = emptyList(),
    movements: List<StockMovementEntity>,
    onBack: () -> Unit,
    onItemClick: (Long) -> Unit,
    onAddItemClick: () -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = All Items, 1 = Low Stock
    var searchQuery by remember { mutableStateOf("") }
    var sortHighFirst by remember { mutableStateOf(false) }
    var showValuationDialog by remember { mutableStateOf(false) }

    val itemsById = remember(items) { items.associateBy { it.id } }
    val ingredientsByParent = remember(allIngredients) {
        allIngredients.groupBy { it.parentItemId }
    }

    val effectiveQty: (StockItemEntity) -> Double = remember(itemsById, ingredientsByParent) {
        { item -> StockRecipeHelper.canMakeUnits(item.id, itemsById, ingredientsByParent) ?: item.quantity }
    }

    val baseItems = remember(items, selectedTab, effectiveQty) {
        if (selectedTab == 1) items.filter { effectiveQty(it) <= it.lowStockThreshold } else items
    }

    val filtered = remember(baseItems, searchQuery, sortHighFirst, effectiveQty) {
        var res = if (searchQuery.isBlank()) baseItems
        else baseItems.filter {
            it.name.lowercase().contains(searchQuery.trim().lowercase()) ||
                it.unit.lowercase().contains(searchQuery.trim().lowercase())
        }
        if (sortHighFirst) res = res.sortedByDescending { effectiveQty(it) }
        res
    }

    val stockValue = remember(items, ingredientsByParent) {
        items.filter { ingredientsByParent[it.id].isNullOrEmpty() }
            .sumOf { it.quantity * it.purchasePrice }
    }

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
                    Box(modifier = Modifier.width(1.dp).height(24.dp).background(MaterialTheme.khataColors.divider))
                    Spacer(modifier = Modifier.width(12.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Stock valuation",
                        tint = MaterialTheme.khataColors.negative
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
                        Text("Stock IN Report", style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.khataColors.positive, fontWeight = FontWeight.Bold))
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
                        Text("Stock OUT Report", style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold))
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
                            val canMake = StockRecipeHelper.canMakeUnits(it.id, itemsById, ingredientsByParent)
                            val qtyStr = if (canMake != null) "Make ${Formatters.formatQty(canMake)}" else Formatters.formatQty(it.quantity)
                            listOf(it.name, qtyStr, it.unit, Formatters.formatRs(it.salePrice))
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
                        val recipe = ingredientsByParent[item.id].orEmpty()
                        val canMake = remember(item.id, itemsById, ingredientsByParent) {
                            StockRecipeHelper.canMakeUnits(item.id, itemsById, ingredientsByParent)
                        }
                        val displayQty = canMake ?: item.quantity
                        val qtyColor = when {
                            displayQty <= 0 -> MaterialTheme.khataColors.negative
                            displayQty <= item.lowStockThreshold -> MaterialTheme.khataColors.warning
                            else -> MaterialTheme.khataColors.positive
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { onItemClick(item.id) }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ItemThumbnail(
                                name = item.name,
                                photoPath = item.photoPath,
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
                                    buildString {
                                        if (recipe.isNotEmpty()) append("Assembled (${recipe.size}) · ")
                                        if (item.category.isNotBlank()) append("${item.category} · ")
                                        append(Formatters.formatDateTime(item.updatedAt))
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (recipe.isNotEmpty()) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.textMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (canMake != null) "Make ${Formatters.formatQty(canMake)}" else Formatters.formatQty(item.quantity),
                                    style = MaterialTheme.typography.titleMedium.copy(color = qtyColor, fontWeight = FontWeight.Bold)
                                )
                                Text(item.unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.khataColors.divider, modifier = Modifier.padding(start = 72.dp, end = 16.dp))
                    }
                }
            }
        }

        KhataPillFab(
            text = "ADD ITEM",
            icon = Icons.Filled.AddBox,
            onClick = onAddItemClick,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 16.dp, bottom = 16.dp),
            tag = "add_stock_item_fab"
        )
    }

    if (showValuationDialog) {
        val lowCount = items.count { effectiveQty(it) <= it.lowStockThreshold }
        AlertDialog(
            onDismissRequest = { showValuationDialog = false },
            title = { Text("Inventory Summary", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Total Items: ${items.size}")
                    Text("Low Stock Items: $lowCount", color = if (lowCount > 0) MaterialTheme.khataColors.warning else MaterialTheme.khataColors.positive)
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
    allItems: List<StockItemEntity>,
    allIngredients: List<ItemIngredientEntity>,
    movementsFlow: Flow<List<StockMovementEntity>>,
    onBack: () -> Unit,
    onEditClick: (Long) -> Unit,
    onOpenIngredient: (Long) -> Unit,
    onRecordMovement: (StockItemEntity, String, Double, Double, String) -> Unit,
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
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val itemsById = remember(allItems) { allItems.associateBy { it.id } }
    val ingredientsByParent = remember(allIngredients) { allIngredients.groupBy { it.parentItemId } }
    val recipe = remember(ingredientsByParent, item.id) { ingredientsByParent[item.id].orEmpty() }
    val canMake = remember(item.id, itemsById, ingredientsByParent) {
        StockRecipeHelper.canMakeUnits(item.id, itemsById, ingredientsByParent)
    }
    val displayQty = canMake ?: item.quantity

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = item.name,
            onBack = onBack,
            actions = {
                IconButton(onClick = { onEditClick(item.id) }) {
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
                    Text(
                        if (canMake != null) "Available to Make" else "Available Stock",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                    Text(
                        "${Formatters.formatQty(displayQty)} ${item.unit}",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            color = if (displayQty <= item.lowStockThreshold) MaterialTheme.khataColors.negative else MaterialTheme.khataColors.positive,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Purchase: ${Formatters.formatRs(item.purchasePrice)}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.khataColors.textSecondary)
                    Text("Sale: ${Formatters.formatRs(item.salePrice)}", style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.SemiBold))
                }
            }
        }

        if (recipe.isNotEmpty()) {
            Text(
                "ITEMS PER 1 ${item.unit.substringAfter("(", "").substringBefore(")").ifBlank { item.unit }.uppercase()}",
                style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.textMuted, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-12).dp)
            )
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .offset(y = (-6).dp)
            ) {
                Column {
                    recipe.forEachIndexed { idx, ing ->
                        val ingItem = itemsById[ing.ingredientItemId]
                        if (ingItem != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenIngredient(ingItem.id) }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        ingItem.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                    Text(
                                        "In stock: ${Formatters.formatQty(ingItem.quantity)} ${ingItem.unit}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.khataColors.textMuted
                                    )
                                }
                                Text(
                                    "${Formatters.formatQty(ing.quantityRequired)} ${ingItem.unit.substringAfter("(", "").substringBefore(")").ifBlank { ingItem.unit }}",
                                    style = MaterialTheme.typography.labelLarge.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                                )
                            }
                            if (idx < recipe.lastIndex) HorizontalDivider(color = MaterialTheme.khataColors.divider)
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
        }

        Text(
            "STOCK MOVEMENTS",
            style = MaterialTheme.typography.labelMedium.copy(color = MaterialTheme.khataColors.textMuted, fontWeight = FontWeight.SemiBold),
            modifier = Modifier.padding(horizontal = 16.dp).offset(y = (-12).dp)
        )

        if (movements.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.Inventory2,
                title = if (recipe.isNotEmpty()) "Tracked via included items" else "No stock history yet",
                subtitle = if (recipe.isNotEmpty()) "Selling or taking this item out automatically deducts its included items."
                else "Use STOCK OUT or STOCK IN below to update inventory levels.",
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
                            Text(Formatters.formatDateTime(mv.timestamp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textMuted)
                        }
                        Text(
                            text = "${if (isIn) "+" else "-"}${Formatters.formatQty(mv.quantity)}",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = if (isIn) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.khataColors.divider)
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
            title = { Text(if (isIn) "Stock IN" else "Stock OUT", color = if (isIn) MaterialTheme.khataColors.positive else MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold) },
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
                    colors = ButtonDefaults.buttonColors(containerColor = if (isIn) KhataGreen else KhataRed, contentColor = Color.White)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { moveDialogType = null }) { Text("Cancel") } }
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
