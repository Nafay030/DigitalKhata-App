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
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.data.StockDefaults
import com.example.data.StockItemEntity
import com.example.ui.components.InitialAvatar
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeDeep
import com.example.ui.theme.KhataRed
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
    customUnits: List<String>,
    onAddCustomUnit: (String) -> Unit,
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
        photoPath: String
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
    var barcode by remember { mutableStateOf(existingItem?.barcode ?: "") }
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
        focusedBorderColor = BrandOrange,
        unfocusedBorderColor = MaterialTheme.khataColors.divider,
        focusedLabelColor = BrandOrange,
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
                                            tint = KhataRed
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
                                            tint = BrandOrange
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

                            // Sale Price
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
                                    .fillMaxWidth()
                                    .testTag("add_item_sale_price_input")
                            )

                            // Barcode
                            OutlinedTextField(
                                value = barcode,
                                onValueChange = { barcode = it },
                                label = { Text("Barcode") },
                                placeholder = { Text("Barcode", color = MaterialTheme.khataColors.textMuted) },
                                singleLine = true,
                                shape = fieldShape,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("add_item_barcode_input")
                            )

                            // Purchase Price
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
                                    .fillMaxWidth()
                                    .testTag("add_item_purchase_price_input")
                            )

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
                                    value = openingQty,
                                    onValueChange = { openingQty = it.filter { c -> c.isDigit() || c == '.' } },
                                    label = { Text(if (existingItem == null) "Opening Stock" else "Stock Qty") },
                                    placeholder = { Text("0", color = MaterialTheme.khataColors.textMuted) },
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
                                        .background(MaterialTheme.khataColors.peachTint),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Inventory2,
                                        contentDescription = "Add item photo",
                                        tint = BrandOrange,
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
                                .background(BrandOrange)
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
                        .shadow(4.dp, RoundedCornerShape(26.dp), ambientColor = BrandOrange.copy(alpha = 0.28f))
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
                                    barcode.trim(),
                                    purchasePrice.toDoubleOrNull() ?: 0.0,
                                    lowStockLimit.toDoubleOrNull() ?: 5.0,
                                    openingQty.toDoubleOrNull() ?: 0.0,
                                    photoPath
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
            onDismiss = { showUnitSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectUnitBottomSheet(
    selectedUnit: String,
    customUnits: List<String>,
    onSelect: (String) -> Unit,
    onAddCustomUnit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showNewUnitDialog by remember { mutableStateOf(false) }

    val allUnits = remember(customUnits) {
        (StockDefaults.units + customUnits).distinct()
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
                    .padding(bottom = 16.dp),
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
                Box(
                    modifier = Modifier
                        .height(42.dp)
                        .clip(RoundedCornerShape(21.dp))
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
                            text = "ADD NEW UNIT",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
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
                        color = if (isSelected) MaterialTheme.khataColors.peachTint else MaterialTheme.khataColors.chipBg,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) BrandOrange else MaterialTheme.khataColors.chipBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onSelect(unitLabel) }
                            .testTag("unit_chip_${unitLabel.lowercase().replace(" ", "_")}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = unitLabel,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) {
                                        if (MaterialTheme.khataColors.isDark) BrandOrange else BrandOrangeDeep
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    }
                                ),
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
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
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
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
