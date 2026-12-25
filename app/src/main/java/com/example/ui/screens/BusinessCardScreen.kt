package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BusinessCardTextCodec
import com.example.data.BusinessCardTextItem
import com.example.data.BusinessEntity
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.theme.KhataGreenBright
import com.example.ui.theme.khataColors
import com.example.util.BusinessCardLayout
import com.example.util.ShareAndPdfHelper
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val BUSINESS_NAME_TEXT_ID = "__business_name__"

@Composable
fun BusinessCardScreen(
    businesses: List<BusinessEntity>,
    activeBusiness: BusinessEntity?,
    onBack: () -> Unit,
    onSwitchBusiness: (Long) -> Unit,
    onAddBusiness: (name: String, owner: String, phone: String, address: String, category: String) -> Unit,
    onUpdateBusiness: (BusinessEntity) -> Unit,
    onDeleteBusiness: (BusinessEntity) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val currentBiz = activeBusiness ?: businesses.firstOrNull()
    val hasCustomBg = remember(currentBiz?.cardBgPath) {
        val path = currentBiz?.cardBgPath.orEmpty()
        path.isNotBlank() && File(path).exists()
    }
    val pageCount = if (hasCustomBg) 4 else 3
    val initialTemplate = (currentBiz?.cardTemplate ?: 0).coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(
        initialPage = initialTemplate,
        pageCount = { pageCount }
    )

    var showAddDialog by remember { mutableStateOf(false) }
    var editingBiz by remember { mutableStateOf<BusinessEntity?>(null) }
    var isAdjustingText by remember { mutableStateOf(false) }
    var selectedTextId by remember { mutableStateOf(BUSINESS_NAME_TEXT_ID) }
    var showAddTextDialog by remember { mutableStateOf(false) }
    var editingTextItem by remember { mutableStateOf<BusinessCardTextItem?>(null) }
    var isSharing by remember { mutableStateOf(false) }
    var isSavingBg by remember { mutableStateOf(false) }

    // Live local state for smooth 60fps dragging before committing to Room on drag end
    var headerOffsetX by remember(currentBiz?.id, currentBiz?.cardHeaderOffsetX) {
        mutableFloatStateOf(currentBiz?.cardHeaderOffsetX ?: 0f)
    }
    var headerOffsetY by remember(currentBiz?.id, currentBiz?.cardHeaderOffsetY) {
        mutableFloatStateOf(currentBiz?.cardHeaderOffsetY ?: 0f)
    }
    var extraTexts by remember(currentBiz?.id, currentBiz?.cardExtraTextsJson) {
        mutableStateOf(BusinessCardTextCodec.decode(currentBiz?.cardExtraTextsJson.orEmpty()))
    }

    val liveBusiness = remember(currentBiz, headerOffsetX, headerOffsetY, extraTexts) {
        (currentBiz ?: BusinessEntity(name = "My Business")).copy(
            cardHeaderOffsetX = headerOffsetX,
            cardHeaderOffsetY = headerOffsetY,
            cardExtraTextsJson = BusinessCardTextCodec.encode(extraTexts)
        )
    }

    val bgPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val biz = currentBiz
        if (uri != null && biz != null) {
            scope.launch {
                isSavingBg = true
                val savedPath = withContext(Dispatchers.IO) {
                    ShareAndPdfHelper.saveCardBackgroundImage(context, uri, biz.id, biz.cardBgPath)
                }
                isSavingBg = false
                if (savedPath != null) {
                    onUpdateBusiness(biz.copy(cardBgPath = savedPath, cardTemplate = 3))
                }
            }
        }
    }

    var lastSyncedBizId by remember { mutableStateOf(currentBiz?.id) }
    var lastSyncedBgPath by remember { mutableStateOf(currentBiz?.cardBgPath) }
    LaunchedEffect(currentBiz?.id, currentBiz?.cardBgPath, pageCount) {
        val biz = currentBiz ?: return@LaunchedEffect
        val switchedBiz = biz.id != lastSyncedBizId
        val bgChanged = biz.cardBgPath != lastSyncedBgPath
        if (switchedBiz || bgChanged) {
            val target = biz.cardTemplate.coerceIn(0, pageCount - 1)
            lastSyncedBizId = biz.id
            lastSyncedBgPath = biz.cardBgPath
            if (switchedBiz) {
                selectedTextId = BUSINESS_NAME_TEXT_ID
            }
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    LaunchedEffect(pagerState.settledPage) {
        val biz = currentBiz ?: return@LaunchedEffect
        if (biz.cardTemplate != pagerState.settledPage &&
            biz.id == lastSyncedBizId &&
            biz.cardBgPath == lastSyncedBgPath
        ) {
            onUpdateBusiness(biz.copy(cardTemplate = pagerState.settledPage))
        }
    }

    fun persistCardChanges(
        newHeaderX: Float = headerOffsetX,
        newHeaderY: Float = headerOffsetY,
        newExtraTexts: List<BusinessCardTextItem> = extraTexts
    ) {
        headerOffsetX = newHeaderX
        headerOffsetY = newHeaderY
        extraTexts = newExtraTexts
        currentBiz?.let { biz ->
            onUpdateBusiness(
                biz.copy(
                    cardTemplate = pagerState.currentPage,
                    cardHeaderOffsetX = newHeaderX,
                    cardHeaderOffsetY = newHeaderY,
                    cardExtraTextsJson = BusinessCardTextCodec.encode(newExtraTexts)
                )
            )
        }
    }

    val isCustomPage = hasCustomBg && pagerState.currentPage == 3
    val selectedExtraItem = extraTexts.firstOrNull { it.id == selectedTextId }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = "Select Business",
            onBack = onBack,
            bottomPadding = 20.dp,
            actions = {
                IconButton(onClick = { showAddDialog = true }, modifier = Modifier.testTag("add_business_button")) {
                    Icon(Icons.Filled.Add, contentDescription = "Add business", tint = Color.White)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 28.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalPager(
                    state = pagerState,
                    userScrollEnabled = !isAdjustingText,
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    BusinessCardPreview(
                        business = liveBusiness,
                        extraTexts = extraTexts,
                        templateIndex = page,
                        isAdjustingText = isAdjustingText && page == pagerState.currentPage,
                        selectedTextId = selectedTextId,
                        onSelectText = { id ->
                            selectedTextId = id
                            if (!isAdjustingText && page == pagerState.currentPage) {
                                isAdjustingText = true
                            }
                        },
                        onHeaderDrag = { dxFrac, dyFrac ->
                            val baseX = BusinessCardLayout.baseHeaderX(page)
                            val baseY = BusinessCardLayout.baseHeaderY(page)
                            headerOffsetX = (headerOffsetX + dxFrac).coerceIn(0.12f - baseX, 0.88f - baseX)
                            headerOffsetY = (headerOffsetY + dyFrac).coerceIn(0.10f - baseY, 0.90f - baseY)
                        },
                        onExtraTextDrag = { id, dxFrac, dyFrac ->
                            extraTexts = extraTexts.map { item ->
                                if (item.id == id) {
                                    item.copy(
                                        x = (item.x + dxFrac).coerceIn(0.08f, 0.92f),
                                        y = (item.y + dyFrac).coerceIn(0.08f, 0.92f)
                                    )
                                } else {
                                    item
                                }
                            }
                        },
                        onDragEnd = {
                            persistCardChanges()
                        }
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(pageCount) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.divider)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick customize controls: Add Text, Adjust Position / Done, Upload Background
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddTextDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("add_card_text_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TextFields,
                            contentDescription = "Add text",
                            tint = MaterialTheme.khataColors.brandAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            "Add Text",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isAdjustingText) {
                        Button(
                            onClick = { isAdjustingText = false },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("adjust_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenWith,
                                contentDescription = "Done adjusting text",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Done", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { isAdjustingText = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("adjust_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenWith,
                                contentDescription = "Adjust text position",
                                tint = MaterialTheme.khataColors.brandAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "Move",
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            bgPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isSavingBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("upload_card_bg_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Upload background image",
                            tint = MaterialTheme.khataColors.brandAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isSavingBg) "Saving..." else "Upload",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Selected text quick controls while moving/adjusting
                AnimatedVisibility(visible = isAdjustingText) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 10.dp)
                    ) {
                        if (selectedExtraItem != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = { editingTextItem = selectedExtraItem },
                                    modifier = Modifier.testTag("edit_selected_card_text_button")
                                ) {
                                    Icon(
                                        Icons.Filled.Edit,
                                        contentDescription = "Edit text",
                                        tint = MaterialTheme.khataColors.brandAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Edit", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = {
                                            val updated = extraTexts.map {
                                                if (it.id == selectedExtraItem.id) {
                                                    it.copy(fontSize = (it.fontSize - 3f).coerceAtLeast(16f))
                                                } else it
                                            }
                                            persistCardChanges(newExtraTexts = updated)
                                        },
                                        modifier = Modifier.testTag("decrease_text_size_button")
                                    ) {
                                        Text("A-", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                    }
                                    TextButton(
                                        onClick = {
                                            val updated = extraTexts.map {
                                                if (it.id == selectedExtraItem.id) {
                                                    it.copy(fontSize = (it.fontSize + 3f).coerceAtMost(56f))
                                                } else it
                                            }
                                            persistCardChanges(newExtraTexts = updated)
                                        },
                                        modifier = Modifier.testTag("increase_text_size_button")
                                    ) {
                                        Text("A+", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.Bold)
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = extraTexts.map {
                                                if (it.id == selectedExtraItem.id) it.copy(isBold = !it.isBold) else it
                                            }
                                            persistCardChanges(newExtraTexts = updated)
                                        },
                                        modifier = Modifier.testTag("toggle_bold_text_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.FormatBold,
                                            contentDescription = "Toggle bold",
                                            tint = if (selectedExtraItem.isBold) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.textSecondary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = extraTexts.filterNot { it.id == selectedExtraItem.id }
                                            selectedTextId = BUSINESS_NAME_TEXT_ID
                                            persistCardChanges(newExtraTexts = updated)
                                        },
                                        modifier = Modifier.testTag("delete_selected_card_text_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete text",
                                            tint = MaterialTheme.khataColors.negative
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Drag any text to move it separately",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = { persistCardChanges(newHeaderX = 0f, newHeaderY = 0f) },
                                    modifier = Modifier.testTag("reset_text_pos_button")
                                ) {
                                    Icon(
                                        Icons.Filled.RestartAlt,
                                        contentDescription = "Reset business name position",
                                        tint = MaterialTheme.khataColors.brandAccent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reset Name", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Custom background text color + remove bar
                AnimatedVisibility(visible = isCustomPage && currentBiz != null) {
                    val biz = currentBiz ?: return@AnimatedVisibility
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = biz.cardLightText,
                            onClick = { onUpdateBusiness(biz.copy(cardLightText = true)) },
                            label = { Text("Light Text", maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Filled.LightMode, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.khataColors.brandTint,
                                selectedLabelColor = MaterialTheme.khataColors.brandAccent,
                                selectedLeadingIconColor = MaterialTheme.khataColors.brandAccent
                            )
                        )
                        FilterChip(
                            selected = !biz.cardLightText,
                            onClick = { onUpdateBusiness(biz.copy(cardLightText = false)) },
                            label = { Text("Dark Text", maxLines = 1) },
                            leadingIcon = {
                                Icon(Icons.Filled.DarkMode, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.khataColors.brandTint,
                                selectedLabelColor = MaterialTheme.khataColors.brandAccent,
                                selectedLeadingIconColor = MaterialTheme.khataColors.brandAccent
                            )
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(
                            onClick = {
                                val oldPath = biz.cardBgPath
                                scope.launch(Dispatchers.IO) {
                                    ShareAndPdfHelper.deleteCardBackgroundImage(context, oldPath)
                                }
                                onUpdateBusiness(biz.copy(cardBgPath = "", cardTemplate = 0))
                            },
                            modifier = Modifier.testTag("remove_card_bg_button")
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = "Remove background image",
                                tint = MaterialTheme.khataColors.negative
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Glowing Orange Share Pill Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .height(50.dp)
                        .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = MaterialTheme.khataColors.brandFill.copy(alpha = 0.3f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(KhataHorizontalBrush, alpha = if (isSharing) 0.6f else 1f)
                        .clickable(enabled = !isSharing) {
                            currentBiz?.let { biz ->
                                scope.launch {
                                    isSharing = true
                                    val exportBiz = liveBusiness.copy(id = biz.id, cardTemplate = pagerState.currentPage)
                                    val file = withContext(Dispatchers.IO) {
                                        ShareAndPdfHelper.prepareBusinessCardFile(context, exportBiz)
                                    }
                                    isSharing = false
                                    ShareAndPdfHelper.sharePreparedFile(context, file, "image/png", "Share Business Card")
                                }
                            }
                        }
                        .testTag("share_business_card_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Send, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (isSharing) "Preparing..." else "Share",
                            style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                        )
                    }
                }

                // Manage Added Texts list when user has added custom text(s)
                if (extraTexts.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(18.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Card Texts (${extraTexts.size})",
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = MaterialTheme.khataColors.textSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        )
                        TextButton(onClick = { showAddTextDialog = true }) {
                            Text("+ Add Text", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                    ) {
                        Column {
                            extraTexts.forEachIndexed { idx, item ->
                                val isSel = isAdjustingText && selectedTextId == item.id
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSel) MaterialTheme.khataColors.brandTint.copy(alpha = 0.55f) else Color.Transparent)
                                        .clickable {
                                            selectedTextId = item.id
                                            editingTextItem = item
                                        }
                                        .padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Filled.TextFields,
                                        contentDescription = null,
                                        tint = MaterialTheme.khataColors.brandAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = item.text.replace("\n", " "),
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (item.isBold) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            selectedTextId = item.id
                                            isAdjustingText = true
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.OpenWith,
                                            contentDescription = "Move text",
                                            tint = MaterialTheme.khataColors.textSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            val updated = extraTexts.filterNot { it.id == item.id }
                                            if (selectedTextId == item.id) selectedTextId = BUSINESS_NAME_TEXT_ID
                                            persistCardChanges(newExtraTexts = updated)
                                        }
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete text",
                                            tint = MaterialTheme.khataColors.negative,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                if (idx < extraTexts.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.khataColors.divider)
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Business",
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = MaterialTheme.khataColors.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    TextButton(onClick = { showAddDialog = true }) {
                        Text("+ Add New", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                    }
                }
            }

            items(businesses, key = { it.id }) { biz ->
                val isSelected = biz.id == currentBiz?.id
                var menuOpen by remember { mutableStateOf(false) }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .clickable { onSwitchBusiness(biz.id) }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.khataColors.brandTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(biz.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold))
                        if (biz.category.isNotBlank() || biz.phone.isNotBlank()) {
                            Text(
                                listOf(biz.category, biz.phone).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.khataColors.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Filled.CheckBox,
                            contentDescription = "Active business",
                            tint = KhataGreenBright,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = MaterialTheme.khataColors.textSecondary)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text("Edit Business Info") },
                                onClick = {
                                    menuOpen = false
                                    editingBiz = biz
                                }
                            )
                            if (businesses.size > 1) {
                                DropdownMenuItem(
                                    text = { Text("Delete Business", color = MaterialTheme.khataColors.negative) },
                                    onClick = {
                                        menuOpen = false
                                        onDeleteBusiness(biz)
                                    }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.khataColors.divider, modifier = Modifier.padding(start = 76.dp))
            }

            item { Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) }
        }
    }

    if (showAddTextDialog) {
        CardTextFormDialog(
            title = "Add Text to Card",
            business = currentBiz,
            onDismiss = { showAddTextDialog = false },
            onSave = { text, fontSize, isBold ->
                val defaultY = (0.68f + (extraTexts.size % 3) * 0.085f).coerceAtMost(0.88f)
                val newItem = BusinessCardTextItem(
                    id = UUID.randomUUID().toString(),
                    text = text,
                    x = BusinessCardLayout.baseHeaderX(pagerState.currentPage),
                    y = defaultY,
                    fontSize = fontSize,
                    isBold = isBold
                )
                val updated = extraTexts + newItem
                selectedTextId = newItem.id
                isAdjustingText = true
                showAddTextDialog = false
                persistCardChanges(newExtraTexts = updated)
            }
        )
    }

    editingTextItem?.let { target ->
        CardTextFormDialog(
            title = "Edit Card Text",
            business = currentBiz,
            existing = target,
            onDismiss = { editingTextItem = null },
            onDelete = {
                val updated = extraTexts.filterNot { it.id == target.id }
                if (selectedTextId == target.id) selectedTextId = BUSINESS_NAME_TEXT_ID
                editingTextItem = null
                persistCardChanges(newExtraTexts = updated)
            },
            onSave = { text, fontSize, isBold ->
                val updated = extraTexts.map {
                    if (it.id == target.id) it.copy(text = text, fontSize = fontSize, isBold = isBold) else it
                }
                editingTextItem = null
                persistCardChanges(newExtraTexts = updated)
            }
        )
    }

    if (showAddDialog) {
        BusinessFormDialog(
            title = "Add Business",
            onDismiss = { showAddDialog = false },
            onSave = { name, owner, phone, addr, cat ->
                onAddBusiness(name, owner, phone, addr, cat)
                showAddDialog = false
            }
        )
    }

    editingBiz?.let { biz ->
        BusinessFormDialog(
            title = "Edit Business Info",
            existing = biz,
            onDismiss = { editingBiz = null },
            onSave = { name, owner, phone, addr, cat ->
                onUpdateBusiness(biz.copy(name = name, ownerName = owner, phone = phone, address = addr, category = cat))
                editingBiz = null
            }
        )
    }
}

@Composable
private fun BusinessCardPreview(
    business: BusinessEntity,
    extraTexts: List<BusinessCardTextItem>,
    templateIndex: Int,
    isAdjustingText: Boolean,
    selectedTextId: String,
    onSelectText: (String) -> Unit,
    onHeaderDrag: (dxFrac: Float, dyFrac: Float) -> Unit,
    onExtraTextDrag: (id: String, dxFrac: Float, dyFrac: Float) -> Unit,
    onDragEnd: () -> Unit
) {
    val isCustom = templateIndex == 3 && business.cardBgPath.isNotBlank() && File(business.cardBgPath).exists()
    val customBitmap = remember(business.cardBgPath, isCustom) {
        if (isCustom) ShareAndPdfHelper.decodeCardBackgroundBitmap(business.cardBgPath)?.asImageBitmap() else null
    }
    val bgRes = when (templateIndex) {
        1 -> R.drawable.img_card_gold_wave
        2 -> R.drawable.img_card_navy_geo
        else -> R.drawable.img_card_mandala
    }

    val isLightText = when (templateIndex) {
        2 -> true
        3 -> business.cardLightText
        else -> false
    }
    val primaryColor = when (templateIndex) {
        1 -> Color(0xFF8C5A16)
        2 -> Color(0xFFF5D08A)
        3 -> if (business.cardLightText) Color.White else Color(0xFF111827)
        else -> Color(0xFFC83E1D)
    }
    val textColor = if (isLightText) Color.White else Color(0xFF1F2937)
    val subColor = if (isLightText) Color(0xFFE2E8F0) else Color(0xFF475569)

    val latestHeaderDrag by rememberUpdatedState(onHeaderDrag)
    val latestExtraDrag by rememberUpdatedState(onExtraTextDrag)
    val latestDragEnd by rememberUpdatedState(onDragEnd)
    val latestSelect by rememberUpdatedState(onSelectText)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(BusinessCardLayout.ASPECT_RATIO)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
    ) {
        val density = LocalDensity.current
        val cardWpx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
        val cardHpx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

        // Scale font size proportionally to match 1080x620 exported PNG 1:1
        val nameFontSize = with(density) { (cardHpx * (48f / BusinessCardLayout.CARD_HEIGHT)).toSp() }

        if (isCustom && customBitmap != null) {
            Image(
                bitmap = customBitmap,
                contentDescription = "Custom business card background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (business.cardLightText) Color(0x480F172A) else Color(0x4CFFFFFF)
                    )
            )
        } else {
            Image(
                painter = painterResource(id = bgRes),
                contentDescription = "Business card background",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Default & ONLY initial text on card: Business Name (independently movable)
        var nameSize by remember { mutableStateOf(IntSize.Zero) }
        val hx = BusinessCardLayout.headerCenterX(business, templateIndex)
        val hy = BusinessCardLayout.headerCenterY(business, templateIndex)
        val nameSelected = isAdjustingText && selectedTextId == BUSINESS_NAME_TEXT_ID

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (hx * cardWpx - nameSize.width / 2f).roundToInt(),
                        y = (hy * cardHpx - nameSize.height / 2f).roundToInt()
                    )
                }
                .onSizeChanged { nameSize = it }
                .then(
                    if (isAdjustingText) {
                        Modifier
                            .border(
                                width = if (nameSelected) 1.5.dp else 1.dp,
                                color = if (nameSelected) MaterialTheme.khataColors.brandAccent else Color.White.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .background(
                                if (nameSelected) MaterialTheme.khataColors.brandAccent.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                RoundedCornerShape(6.dp)
                            )
                            .pointerInput(templateIndex, cardWpx, cardHpx) {
                                detectTapGestures { latestSelect(BUSINESS_NAME_TEXT_ID) }
                            }
                            .pointerInput(templateIndex, cardWpx, cardHpx) {
                                detectDragGestures(
                                    onDragStart = { latestSelect(BUSINESS_NAME_TEXT_ID) },
                                    onDragEnd = { latestDragEnd() },
                                    onDragCancel = { latestDragEnd() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        latestHeaderDrag(dragAmount.x / cardWpx, dragAmount.y / cardHpx)
                                    }
                                )
                            }
                    } else {
                        Modifier.pointerInput(BUSINESS_NAME_TEXT_ID) {
                            detectTapGestures { latestSelect(BUSINESS_NAME_TEXT_ID) }
                        }
                    }
                )
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = business.name,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = primaryColor,
                    fontWeight = FontWeight.Bold,
                    fontSize = nameFontSize,
                    lineHeight = nameFontSize * 1.1f
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // User-added custom texts: every text moves completely independently
        extraTexts.forEach { item ->
            key(item.id) {
                var itemSize by remember { mutableStateOf(IntSize.Zero) }
                val isSelected = isAdjustingText && selectedTextId == item.id
                val itemFontSize = with(density) {
                    (cardHpx * (item.fontSize / BusinessCardLayout.CARD_HEIGHT)).toSp()
                }
                Box(
                    modifier = Modifier
                        .offset {
                            IntOffset(
                                x = (item.x * cardWpx - itemSize.width / 2f).roundToInt(),
                                y = (item.y * cardHpx - itemSize.height / 2f).roundToInt()
                            )
                        }
                        .onSizeChanged { itemSize = it }
                        .then(
                            if (isAdjustingText) {
                                Modifier
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.khataColors.brandAccent else Color.White.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .background(
                                        if (isSelected) MaterialTheme.khataColors.brandAccent.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.08f),
                                        RoundedCornerShape(6.dp)
                                    )
                                    .pointerInput(item.id, cardWpx, cardHpx) {
                                        detectTapGestures { latestSelect(item.id) }
                                    }
                                    .pointerInput(item.id, cardWpx, cardHpx) {
                                        detectDragGestures(
                                            onDragStart = { latestSelect(item.id) },
                                            onDragEnd = { latestDragEnd() },
                                            onDragCancel = { latestDragEnd() },
                                            onDrag = { change, dragAmount ->
                                                change.consume()
                                                latestExtraDrag(item.id, dragAmount.x / cardWpx, dragAmount.y / cardHpx)
                                            }
                                        )
                                    }
                            } else {
                                Modifier.pointerInput(item.id) {
                                    detectTapGestures { latestSelect(item.id) }
                                }
                            }
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = item.text,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = if (item.isBold) textColor else subColor,
                            fontWeight = if (item.isBold) FontWeight.Bold else FontWeight.Normal,
                            fontSize = itemFontSize,
                            lineHeight = itemFontSize * 1.18f
                        ),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CardTextFormDialog(
    title: String,
    business: BusinessEntity?,
    existing: BusinessCardTextItem? = null,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSave: (text: String, fontSize: Float, isBold: Boolean) -> Unit
) {
    var text by remember { mutableStateOf(existing?.text ?: "") }
    var fontSize by remember { mutableFloatStateOf(existing?.fontSize ?: 26f) }
    var isBold by remember { mutableStateOf(existing?.isBold ?: false) }

    val quickInserts = remember(business) {
        buildList {
            business?.ownerName?.takeIf { it.isNotBlank() }?.let { add("Owner" to it) }
            business?.phone?.takeIf { it.isNotBlank() }?.let { add("Phone" to it) }
            business?.address?.takeIf { it.isNotBlank() }?.let { add("Address" to it) }
            business?.category?.takeIf { it.isNotBlank() }?.let { add("Category" to it) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Text") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_text_input")
                )

                if (existing == null && quickInserts.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        quickInserts.forEach { (label, value) ->
                            AssistChip(
                                onClick = { text = value },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }

                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Size: ${fontSize.roundToInt()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.khataColors.textSecondary
                        )
                        FilterChip(
                            selected = isBold,
                            onClick = { isBold = !isBold },
                            label = { Text("Bold") },
                            leadingIcon = {
                                Icon(Icons.Filled.FormatBold, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.khataColors.brandTint,
                                selectedLabelColor = MaterialTheme.khataColors.brandAccent,
                                selectedLeadingIconColor = MaterialTheme.khataColors.brandAccent
                            )
                        )
                    }
                    Slider(
                        value = fontSize,
                        onValueChange = { fontSize = it },
                        valueRange = 16f..56f,
                        colors = SliderDefaults.colors(
                            thumbColor = MaterialTheme.khataColors.brandAccent,
                            activeTrackColor = MaterialTheme.khataColors.brandAccent
                        )
                    )
                }

                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.align(Alignment.Start)
                    ) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = MaterialTheme.khataColors.negative, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Remove Text", color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isNotBlank()) onSave(trimmed, fontSize, isBold)
                },
                enabled = text.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White),
                modifier = Modifier.testTag("save_card_text_button")
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun BusinessFormDialog(
    title: String,
    existing: BusinessEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var owner by remember { mutableStateOf(existing?.ownerName ?: "") }
    var phone by remember { mutableStateOf(existing?.phone ?: "") }
    var address by remember { mutableStateOf(existing?.address ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Retailer") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Business Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = owner, onValueChange = { owner = it }, label = { Text("Owner Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) onSave(name.trim(), owner.trim(), phone.trim(), address.trim(), category.trim())
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
