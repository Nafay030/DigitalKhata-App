package com.example.ui.screens

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.ItemIngredientEntity
import com.example.data.StockDefaults
import com.example.data.StockItemEntity
import com.example.ui.components.InitialAvatar
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import java.io.File
import java.io.FileOutputStream

private fun copyPhotoToInternal(context: Context, uri: Uri): String? {
    return try {
        val dir = File(context.filesDir, "item_photos")
        if (!dir.exists()) dir.mkdirs()
        val file = File(dir, "item_${System.currentTimeMillis()}.jpg")
        context.contentResolver.openInputStream(uri)?.use { input ->
            FileOutputStream(file).use { output ->
                input.copyTo(output)
            }
        }
        file.absolutePath
    } catch (_: Exception) {
        null
    }
}

@Composable
fun ItemThumbnail(
    name: String,
    photoPath: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val bitmap = remember(photoPath) {
        if (photoPath.isNotBlank() && File(photoPath).exists()) {
            try {
                BitmapFactory.decodeFile(photoPath)
            } catch (_: Exception) {
                null
            }
        } else null
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(CircleShape)
                .border(1.dp, MaterialTheme.khataColors.divider, CircleShape)
        )
    } else {
        InitialAvatar(
            name = name,
            bgColor = MaterialTheme.colorScheme.surfaceVariant,
            textColor = MaterialTheme.khataColors.textSecondary,
            size = size,
            modifier = modifier
        )
    }
}

@Composable
fun AddItemScreen(
    existingItem: StockItemEntity? = null,
    allStockItems: List<StockItemEntity> = emptyList(),
    existingIngredients: List<ItemIngredientEntity> = emptyList(),
    customUnits: List<String>,
    onAddCustomUnit: (String) -> Unit,
    onRenameUnit: (oldLabel: String, newLabel: String) -> Unit,
    onDeleteUnit: (String) -> Unit,
    onBack: () -> Unit,
    onSave: (
        name: String,
        category: String,
        unit: String,
        salePrice: Double,
        barcode: String,
        purchasePrice: Double,
        lowStockLimit: Double,
        openingQty: Double,
        photoPath: String,
        ingredients: List<Pair<Long, Double>>
    ) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var itemName by remember { mutableStateOf(existingItem?.name ?: "") }
    var category by remember { mutableStateOf(existingItem?.category ?: "") }
    var unit by remember { mutableStateOf(existingItem?.unit ?: "") }
    var salePrice by remember {
        mutableStateOf(
            existingItem?.let {
                if (it.salePrice == 0.0) "0" else Formatters.formatAmount(it.salePrice).replace(",", "")
            } ?: "0"
        )
    }
    var purchasePrice by remember {
        mutableStateOf(
            existingItem?.let {
                if (it.purchasePrice == 0.0) "0" else Formatters.formatAmount(it.purchasePrice).replace(",", "")
            } ?: "0"
        )
    }
    var lowStockLimit by remember {
        mutableStateOf(
            existingItem?.let { Formatters.formatQty(it.lowStockThreshold).replace(",", "") } ?: "5"
        )
    }
    var openingQty by remember {
        mutableStateOf(
            existingItem?.let { Formatters.formatQty(it.quantity).replace(",", "") } ?: "0"
        )
    }
    var photoPath by remember { mutableStateOf(existingItem?.photoPath ?: "") }

    var showCategoryMenu by remember { mutableStateOf(false) }
    var showUnitSheet by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf<String?>(null) }

    var isComposite by remember(existingItem?.id, existingIngredients) {
        mutableStateOf(existingIngredients.isNotEmpty())
    }
    val selectedIngredients = remember(existingItem?.id, existingIngredients) {
        mutableStateListOf<Pair<Long, Double>>().apply {
            existingIngredients.forEach { add(it.ingredientItemId to it.quantityRequired) }
        }
    }
    var showAddIngredientDialog by remember { mutableStateOf(false) }
    var editingIngredientIndex by remember { mutableStateOf<Int?>(null) }

    val stockItemsById = remember(allStockItems) { allStockItems.associateBy { it.id } }
    val totalIngredientCost = remember(selectedIngredients.toList(), stockItemsById) {
        selectedIngredients.sumOf { (id, qty) ->
            (stockItemsById[id]?.purchasePrice ?: 0.0) * qty
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            copyPhotoToInternal(context, uri)?.let { saved ->
                photoPath = saved
            }
        }
    }

    val fieldShape = RoundedCornerShape(14.dp)
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = MaterialTheme.khataColors.brandAccent,
        unfocusedBorderColor = MaterialTheme.khataColors.divider,
        focusedLabelColor = MaterialTheme.khataColors.brandAccent,
        unfocusedLabelColor = MaterialTheme.khataColors.textSecondary,
        focusedContainerColor = MaterialTheme.colorScheme.surface,
        unfocusedContainerColor = MaterialTheme.colorScheme.surface
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        KhataGradientHeader(
            title = if (existingItem == null) "Add Item" else "Edit Item",
            onBack = onBack,
            bottomPadding = 42.dp
        )

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .offset(y = (-28).dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card with overlapping circular photo picker (light-mode version of screenshot 1)
            item {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 40.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 54.dp, bottom = 18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Item Name
                            OutlinedTextField(
                                value = itemName,
                                onValueChange = {
                                    itemName = it
                                    nameError = null
                                },
                                label = { Text("Item Name") },
                                placeholder = { Text("Name", color = MaterialTheme.khataColors.textMuted) },
                                singleLine = true,
                                isError = nameError != null,
                                supportingText = nameError?.let { { Text(it) } },
                                shape = fieldShape,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_item_name_input")
                            )

                            // Category Dropdown
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = category,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Category") },
                                    placeholder = { Text("Choose Category", color = MaterialTheme.khataColors.textMuted) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "Choose category",
                                            tint = MaterialTheme.khataColors.negative
                                        )
                                    },
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(fieldShape)
                                        .clickable { showCategoryMenu = true }
                                        .testTag("add_item_category_field")
                                )
                                DropdownMenu(
                                    expanded = showCategoryMenu,
                                    onDismissRequest = { showCategoryMenu = false }
                                ) {
                                    StockDefaults.categories.forEach { cat ->
                                        DropdownMenuItem(
                                            text = { Text(cat) },
                                            onClick = {
                                                category = cat
                                                showCategoryMenu = false
                                            }
                                        )
                                    }
                                }
                            }

                            // Unit selector opening the 3-column Select Unit bottom sheet
                            Box(modifier = Modifier.fillMaxWidth()) {
                                OutlinedTextField(
                                    value = unit,
                                    onValueChange = {},
                                    readOnly = true,
                                    label = { Text("Unit") },
                                    placeholder = { Text("Unit", color = MaterialTheme.khataColors.textMuted) },
                                    trailingIcon = {
                                        Icon(
                                            imageVector = Icons.Filled.KeyboardArrowDown,
                                            contentDescription = "Select unit",
                                            tint = MaterialTheme.khataColors.brandAccent
                                        )
                                    },
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .clip(fieldShape)
                                        .clickable { showUnitSheet = true }
                                        .testTag("add_item_unit_field")
                                )
                            }

                            // Sale Price & Purchase Price side by side
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = salePrice,
                                    onValueChange = { salePrice = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Sale Price") },
                                    placeholder = { Text("0", color = MaterialTheme.khataColors.textMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_item_sale_price_input")
                                )
                                OutlinedTextField(
                                    value = purchasePrice,
                                    onValueChange = { purchasePrice = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Purchase Price") },
                                    placeholder = { Text("0", color = MaterialTheme.khataColors.textMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_item_purchase_price_input")
                                )
                            }

                            // Low Stock Limit & Opening Stock side by side cleanly
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = lowStockLimit,
                                    onValueChange = { lowStockLimit = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text("Low Stock Limit") },
                                    placeholder = { Text("5", color = MaterialTheme.khataColors.textMuted) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_item_low_stock_input")
                                )
                                OutlinedTextField(
                                    value = if (isComposite) "" else openingQty,
                                    onValueChange = { openingQty = it.filter { c -> c.isDigit() || c == '.' } },
                                    enabled = !isComposite,
                                    label = { Text(if (existingItem == null) "Opening Stock" else "Stock Qty") },
                                    placeholder = {
                                        Text(
                                            if (isComposite) "From items" else "0",
                                            color = MaterialTheme.khataColors.textMuted
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    shape = fieldShape,
                                    colors = fieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("add_item_qty_input")
                                )
                            }
                        }
                    }

                    // Circular item photo picker overlapping top edge with camera badge
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clickable {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("add_item_photo_picker"),
                        contentAlignment = Alignment.Center
                    ) {
                        val previewBitmap = remember(photoPath) {
                            if (photoPath.isNotBlank() && File(photoPath).exists()) {
                                try {
                                    BitmapFactory.decodeFile(photoPath)
                                } catch (_: Exception) {
                                    null
                                }
                            } else null
                        }
                        Box(
                            modifier = Modifier
                                .size(78.dp)
                                .shadow(4.dp, CircleShape)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .border(3.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap.asImageBitmap(),
                                    contentDescription = "Selected item photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(MaterialTheme.khataColors.brandTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = "Add item photo",
                                        tint = MaterialTheme.khataColors.brandAccent,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(28.dp)
                                .shadow(2.dp, CircleShape)
                                .clip(CircleShape)
                                .background(MaterialTheme.khataColors.brandFill)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = "Pick photo",
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
            }

            // Assembled Item Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.khataColors.brandTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Layers,
                                    contentDescription = "Items in assembled item",
                                    tint = MaterialTheme.khataColors.brandAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Assembled Item",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Auto-deducts included items when sold",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textSecondary
                                )
                            }
                            Switch(
                                checked = isComposite,
                                onCheckedChange = { isComposite = it },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = MaterialTheme.khataColors.brandFill
                                ),
                                modifier = Modifier.testTag("composite_item_switch")
                            )
                        }

                        if (isComposite) {
                            HorizontalDivider(color = MaterialTheme.khataColors.divider)

                            if (selectedIngredients.isEmpty()) {
                                Text(
                                    text = "Add the items needed to make 1 ${unit.ifBlank { "unit" }} of this item.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textMuted
                                )
                            } else {
                                selectedIngredients.forEachIndexed { idx, (ingId, reqQty) ->
                                    val ingItem = stockItemsById[ingId]
                                    val ingCost = (ingItem?.purchasePrice ?: 0.0) * reqQty
                                    val unitShort = ingItem?.unit?.substringAfter("(", "")?.removeSuffix(")")?.takeIf { it.isNotBlank() }
                                        ?: ingItem?.unit.orEmpty()
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.khataColors.chipBg,
                                        border = BorderStroke(1.dp, MaterialTheme.khataColors.chipBorder),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { editingIngredientIndex = idx }
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = ingItem?.name ?: "Removed Item",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${Formatters.formatQty(reqQty)} $unitShort" +
                                                        if (ingCost > 0) " · ${Formatters.formatRs(ingCost)}" else "",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.khataColors.textSecondary
                                                )
                                            }
                                            IconButton(
                                                onClick = { editingIngredientIndex = idx },
                                                modifier = Modifier.size(48.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Edit,
                                                    contentDescription = "Edit item quantity",
                                                    tint = MaterialTheme.khataColors.brandAccent,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { selectedIngredients.removeAt(idx) },
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .testTag("remove_ingredient_$idx")
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Close,
                                                    contentDescription = "Remove item",
                                                    tint = MaterialTheme.khataColors.negative,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total Cost: ${Formatters.formatRs(totalIngredientCost)}",
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    TextButton(
                                        onClick = {
                                            purchasePrice = if (totalIngredientCost == 0.0) "0"
                                            else Formatters.formatAmount(totalIngredientCost).replace(",", "")
                                        },
                                        modifier = Modifier.testTag("use_ingredient_cost_button")
                                    ) {
                                        Text("Use as Cost", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { showAddIngredientDialog = true },
                                border = BorderStroke(1.dp, MaterialTheme.khataColors.brandAccent),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("add_ingredient_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = "Add item",
                                    tint = MaterialTheme.khataColors.brandAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Item", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Bottom orange pill CONTINUE button matching Screenshot 1
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .shadow(4.dp, RoundedCornerShape(26.dp), ambientColor = MaterialTheme.khataColors.brandFill.copy(alpha = 0.28f))
                        .clip(RoundedCornerShape(26.dp))
                        .background(KhataHorizontalBrush)
                        .clickable {
                            if (itemName.isBlank()) {
                                nameError = "Item name is required"
                            } else {
                                onSave(
                                    itemName.trim(),
                                    category.trim(),
                                    unit.ifBlank { "Pieces (pcs)" },
                                    salePrice.toDoubleOrNull() ?: 0.0,
                                    existingItem?.barcode ?: "",
                                    purchasePrice.toDoubleOrNull() ?: 0.0,
                                    lowStockLimit.toDoubleOrNull() ?: 5.0,
                                    if (isComposite) 0.0 else (openingQty.toDoubleOrNull() ?: 0.0),
                                    photoPath,
                                    if (isComposite) selectedIngredients.toList() else emptyList()
                                )
                            }
                        }
                        .testTag("add_item_continue_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "CONTINUE",
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                    )
                }
            }
        }
    }

    if (showUnitSheet) {
        SelectUnitBottomSheet(
            selectedUnit = unit,
            customUnits = customUnits,
            onSelect = { chosen ->
                unit = chosen
                showUnitSheet = false
            },
            onAddCustomUnit = { newLabel ->
                onAddCustomUnit(newLabel)
                unit = newLabel
                showUnitSheet = false
            },
            onRenameUnit = { oldLabel, newLabel ->
                onRenameUnit(oldLabel, newLabel)
                if (unit == oldLabel) unit = newLabel
            },
            onDeleteUnit = { removedLabel ->
                onDeleteUnit(removedLabel)
                if (unit == removedLabel) {
                    unit = customUnits.firstOrNull { it != removedLabel } ?: ""
                }
            },
            onDismiss = { showUnitSheet = false }
        )
    }

    if (showAddIngredientDialog) {
        val existingIds = selectedIngredients.map { it.first }.toSet()
        val availableItems = remember(allStockItems, existingItem?.id, existingIds) {
            allStockItems.filter { it.id != existingItem?.id && it.id !in existingIds }
        }
        var search by remember { mutableStateOf("") }
        var pickedItem by remember { mutableStateOf<StockItemEntity?>(null) }
        var qtyText by remember { mutableStateOf("1") }
        var qtyError by remember { mutableStateOf<String?>(null) }

        val filteredChoices = remember(availableItems, search) {
            if (search.isBlank()) availableItems
            else availableItems.filter {
                it.name.lowercase().contains(search.trim().lowercase()) ||
                    it.category.lowercase().contains(search.trim().lowercase())
            }
        }

        AlertDialog(
            onDismissRequest = { showAddIngredientDialog = false },
            title = {
                Text(
                    text = if (pickedItem == null) "Select Item" else "Qty for ${pickedItem?.name}",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (pickedItem == null) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text("Search items...") },
                            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ingredient_search_input")
                        )
                        if (filteredChoices.isEmpty()) {
                            Text(
                                text = if (availableItems.isEmpty()) "No other stock items available. Add base items first." else "No matching items.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.khataColors.textMuted,
                                modifier = Modifier.padding(vertical = 12.dp)
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                items(filteredChoices.size) { i ->
                                    val candidate = filteredChoices[i]
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.khataColors.chipBg,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                pickedItem = candidate
                                                qtyText = "1"
                                                qtyError = null
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    candidate.name,
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    "Stock: ${Formatters.formatQty(candidate.quantity)} ${candidate.unit}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.khataColors.textSecondary
                                                )
                                            }
                                            if (candidate.purchasePrice > 0) {
                                                Text(
                                                    Formatters.formatRs(candidate.purchasePrice),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.khataColors.brandAccent
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Quantity needed per 1 ${unit.ifBlank { "unit" }} of ${itemName.ifBlank { "this item" }} (${pickedItem?.unit.orEmpty()}):",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.khataColors.textSecondary
                        )
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = {
                                qtyText = it.filter { c -> c.isDigit() || c == '.' }
                                qtyError = null
                            },
                            label = { Text("Quantity Required") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            isError = qtyError != null,
                            supportingText = qtyError?.let { { Text(it) } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("ingredient_qty_input")
                        )
                    }
                }
            },
            confirmButton = {
                if (pickedItem != null) {
                    Button(
                        onClick = {
                            val q = qtyText.toDoubleOrNull() ?: 0.0
                            if (q <= 0.0) {
                                qtyError = "Enter a quantity greater than 0"
                            } else {
                                selectedIngredients.add(pickedItem!!.id to q)
                                showAddIngredientDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White),
                        modifier = Modifier.testTag("confirm_add_ingredient_button")
                    ) {
                        Text("Add", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                Row {
                    if (pickedItem != null) {
                        TextButton(onClick = { pickedItem = null }) { Text("Back") }
                    }
                    TextButton(onClick = { showAddIngredientDialog = false }) { Text("Cancel") }
                }
            }
        )
    }

    editingIngredientIndex?.let { idx ->
        if (idx in selectedIngredients.indices) {
            val (ingId, currentQty) = selectedIngredients[idx]
            val ingItem = stockItemsById[ingId]
            var qtyText by remember(idx) {
                mutableStateOf(Formatters.formatQty(currentQty).replace(",", ""))
            }
            var qtyError by remember { mutableStateOf<String?>(null) }

            AlertDialog(
                onDismissRequest = { editingIngredientIndex = null },
                title = { Text("Edit Quantity", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${ingItem?.name ?: "Item"} (${ingItem?.unit.orEmpty()})",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = {
                                qtyText = it.filter { c -> c.isDigit() || c == '.' }
                                qtyError = null
                            },
                            label = { Text("Quantity Required") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            isError = qtyError != null,
                            supportingText = qtyError?.let { { Text(it) } },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("edit_ingredient_qty_input")
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val q = qtyText.toDoubleOrNull() ?: 0.0
                            if (q <= 0.0) {
                                qtyError = "Enter a quantity greater than 0"
                            } else {
                                selectedIngredients[idx] = ingId to q
                                editingIngredientIndex = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White)
                    ) {
                        Text("Save", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingIngredientIndex = null }) { Text("Cancel") }
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectUnitBottomSheet(
    selectedUnit: String,
    customUnits: List<String>,
    onSelect: (String) -> Unit,
    onAddCustomUnit: (String) -> Unit,
    onRenameUnit: (oldLabel: String, newLabel: String) -> Unit,
    onDeleteUnit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showNewUnitDialog by remember { mutableStateOf(false) }
    var isEditMode by remember { mutableStateOf(false) }
    var editingUnit by remember { mutableStateOf<String?>(null) }

    val allUnits = remember(customUnits) {
        if (customUnits.isNotEmpty()) customUnits.distinct() else StockDefaults.units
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
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp)
                .padding(bottom = 20.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (isEditMode) 6.dp else 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Select Unit",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (isEditMode) MaterialTheme.khataColors.brandTint else Color.Transparent,
                        border = BorderStroke(
                            1.dp,
                            if (isEditMode) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.divider
                        ),
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { isEditMode = !isEditMode }
                            .testTag("edit_units_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = if (isEditMode) "Done editing units" else "Edit units",
                                tint = MaterialTheme.khataColors.brandAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (isEditMode) "Done" else "Edit",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = MaterialTheme.khataColors.brandAccent,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .height(44.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(KhataHorizontalBrush)
                            .clickable { showNewUnitDialog = true }
                            .padding(horizontal = 14.dp)
                            .testTag("add_new_unit_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add new unit",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "ADD",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            if (isEditMode) {
                Text(
                    text = "Tap any unit to rename or delete",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.khataColors.textSecondary,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(460.dp)
            ) {
                items(allUnits, key = { it }) { unitLabel ->
                    val isSelected = selectedUnit == unitLabel
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = when {
                            isEditMode -> MaterialTheme.khataColors.brandTint.copy(alpha = 0.5f)
                            isSelected -> MaterialTheme.khataColors.brandTint
                            else -> MaterialTheme.khataColors.chipBg
                        },
                        border = BorderStroke(
                            width = if (isSelected || isEditMode) 1.5.dp else 1.dp,
                            color = if (isSelected || isEditMode) MaterialTheme.khataColors.brandAccent.copy(alpha = if (isEditMode) 0.7f else 1f) else MaterialTheme.khataColors.chipBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable {
                                if (isEditMode) {
                                    editingUnit = unitLabel
                                } else {
                                    onSelect(unitLabel)
                                }
                            }
                            .testTag("unit_chip_${unitLabel.lowercase().replace(" ", "_")}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = unitLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected || isEditMode) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        MaterialTheme.khataColors.brandAccentDeep
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (isEditMode) {
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit $unitLabel",
                                    tint = MaterialTheme.khataColors.brandAccent,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    editingUnit?.let { currentLabel ->
        val parsedName = currentLabel.substringBefore(" (").trim()
        val parsedCode = if (currentLabel.contains(" (") && currentLabel.endsWith(")")) {
            currentLabel.substringAfter(" (").removeSuffix(")").trim()
        } else ""
        var unitName by remember(currentLabel) { mutableStateOf(parsedName) }
        var shortCode by remember(currentLabel) { mutableStateOf(parsedCode) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { editingUnit = null },
            title = { Text("Edit Unit", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = unitName,
                        onValueChange = {
                            unitName = it
                            error = null
                        },
                        label = { Text("Unit Name") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth().testTag("edit_unit_name_input")
                    )
                    OutlinedTextField(
                        value = shortCode,
                        onValueChange = { shortCode = it },
                        label = { Text("Short Code (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_unit_code_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (unitName.isBlank()) {
                            error = "Enter a unit name"
                        } else {
                            val newLabel = if (shortCode.isNotBlank()) {
                                "${unitName.trim()} (${shortCode.trim()})"
                            } else {
                                unitName.trim()
                            }
                            onRenameUnit(currentLabel, newLabel)
                            editingUnit = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White),
                    modifier = Modifier.testTag("save_edited_unit_button")
                ) {
                    Text("Save", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                Row {
                    TextButton(
                        onClick = {
                            onDeleteUnit(currentLabel)
                            editingUnit = null
                        },
                        modifier = Modifier.testTag("delete_unit_button")
                    ) {
                        Text("Delete", color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(onClick = { editingUnit = null }) {
                        Text("Cancel")
                    }
                }
            }
        )
    }

    if (showNewUnitDialog) {
        var unitName by remember { mutableStateOf("") }
        var shortCode by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showNewUnitDialog = false },
            title = { Text("Add New Unit", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = unitName,
                        onValueChange = {
                            unitName = it
                            error = null
                        },
                        label = { Text("Unit Name (e.g. Tray)") },
                        singleLine = true,
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = shortCode,
                        onValueChange = { shortCode = it },
                        label = { Text("Short Code (e.g. try)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (unitName.isBlank()) {
                            error = "Enter a unit name"
                        } else {
                            val label = if (shortCode.isNotBlank()) {
                                "${unitName.trim()} (${shortCode.trim()})"
                            } else {
                                unitName.trim()
                            }
                            onAddCustomUnit(label)
                            showNewUnitDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White)
                ) {
                    Text("Add Unit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewUnitDialog = false }) { Text("Cancel") }
            }
        )
    }
}
