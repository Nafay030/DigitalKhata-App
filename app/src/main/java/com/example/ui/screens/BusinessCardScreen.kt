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
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.example.R
import com.example.data.BusinessEntity
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.KhataGreenBright
import com.example.ui.theme.KhataRed
import com.example.ui.theme.khataColors
import com.example.util.BusinessCardLayout
import com.example.util.ShareAndPdfHelper
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class CardTextTarget { HEADER, FOOTER }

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
    var selectedTarget by remember { mutableStateOf(CardTextTarget.HEADER) }
    var isSharing by remember { mutableStateOf(false) }
    var isSavingBg by remember { mutableStateOf(false) }

    // Keep live local offsets for smooth 60fps dragging before committing to Room on drag end
    var headerOffsetX by remember(currentBiz?.id, currentBiz?.cardHeaderOffsetX) {
        mutableFloatStateOf(currentBiz?.cardHeaderOffsetX ?: 0f)
    }
    var headerOffsetY by remember(currentBiz?.id, currentBiz?.cardHeaderOffsetY) {
        mutableFloatStateOf(currentBiz?.cardHeaderOffsetY ?: 0f)
    }
    var footerOffsetX by remember(currentBiz?.id, currentBiz?.cardFooterOffsetX) {
        mutableFloatStateOf(currentBiz?.cardFooterOffsetX ?: 0f)
    }
    var footerOffsetY by remember(currentBiz?.id, currentBiz?.cardFooterOffsetY) {
        mutableFloatStateOf(currentBiz?.cardFooterOffsetY ?: 0f)
    }

    val liveBusiness = remember(currentBiz, headerOffsetX, headerOffsetY, footerOffsetX, footerOffsetY) {
        (currentBiz ?: BusinessEntity(name = "My Business")).copy(
            cardHeaderOffsetX = headerOffsetX,
            cardHeaderOffsetY = headerOffsetY,
            cardFooterOffsetX = footerOffsetX,
            cardFooterOffsetY = footerOffsetY
        )
    }

    // Zero-permission Android Photo Picker for custom background texture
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

    // Track last active business id & custom bg path so switching business/uploading scrolls pager cleanly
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
            if (pagerState.currentPage != target) {
                pagerState.animateScrollToPage(target)
            }
        }
    }

    // Persist template when user swipes to a new page
    LaunchedEffect(pagerState.settledPage) {
        val biz = currentBiz ?: return@LaunchedEffect
        if (biz.cardTemplate != pagerState.settledPage &&
            biz.id == lastSyncedBizId &&
            biz.cardBgPath == lastSyncedBgPath
        ) {
            onUpdateBusiness(biz.copy(cardTemplate = pagerState.settledPage))
        }
    }

    fun applyOffsets(
        newHeaderX: Float = headerOffsetX,
        newHeaderY: Float = headerOffsetY,
        newFooterX: Float = footerOffsetX,
        newFooterY: Float = footerOffsetY
    ) {
        headerOffsetX = newHeaderX
        headerOffsetY = newHeaderY
        footerOffsetX = newFooterX
        footerOffsetY = newFooterY
        currentBiz?.let { biz ->
            onUpdateBusiness(
                biz.copy(
                    cardTemplate = pagerState.currentPage,
                    cardHeaderOffsetX = newHeaderX,
                    cardHeaderOffsetY = newHeaderY,
                    cardFooterOffsetX = newFooterX,
                    cardFooterOffsetY = newFooterY
                )
            )
        }
    }

    val isCustomPage = hasCustomBg && pagerState.currentPage == 3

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
                        templateIndex = page,
                        isAdjustingText = isAdjustingText && page == pagerState.currentPage,
                        selectedTarget = selectedTarget,
                        onSelectTarget = { selectedTarget = it },
                        onHeaderDrag = { dxFrac, dyFrac ->
                            val baseX = BusinessCardLayout.baseHeaderX(page)
                            val baseY = BusinessCardLayout.baseHeaderY(page)
                            headerOffsetX = (headerOffsetX + dxFrac).coerceIn(0.18f - baseX, 0.82f - baseX)
                            headerOffsetY = (headerOffsetY + dyFrac).coerceIn(0.12f - baseY, 0.88f - baseY)
                        },
                        onFooterDrag = { dxFrac, dyFrac ->
                            footerOffsetX = (footerOffsetX + dxFrac).coerceIn(-0.32f, 0.32f)
                            val baseY = BusinessCardLayout.BASE_FOOTER_CENTER_Y
                            footerOffsetY = (footerOffsetY + dyFrac).coerceIn(0.14f - baseY, 0.89f - baseY)
                        },
                        onDragEnd = {
                            applyOffsets()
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
                                .background(if (active) BrandOrange else MaterialTheme.khataColors.divider)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick customize controls: Adjust Text Position & Upload Background Image
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (isAdjustingText) {
                        Button(
                            onClick = { isAdjustingText = false },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandOrange),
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
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Done", fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { isAdjustingText = true },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("adjust_text_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.OpenWith,
                                contentDescription = "Adjust text position",
                                tint = BrandOrange,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Text Position", color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("upload_card_bg_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = "Upload background image",
                            tint = BrandOrange,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSavingBg) "Saving..." else "Upload",
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Custom background text color + remove bar
                AnimatedVisibility(visible = isCustomPage && currentBiz != null) {
                    val biz = currentBiz ?: return@AnimatedVisibility
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 10.dp),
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
                                selectedContainerColor = MaterialTheme.khataColors.peachTint,
                                selectedLabelColor = BrandOrange,
                                selectedLeadingIconColor = BrandOrange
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
                                selectedContainerColor = MaterialTheme.khataColors.peachTint,
                                selectedLabelColor = BrandOrange,
                                selectedLeadingIconColor = BrandOrange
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
                                tint = KhataRed
                            )
                        }
                    }
                }

                // Minimal drag hint + reset row while moving text directly on the card
                AnimatedVisibility(visible = isAdjustingText) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Drag text directly on the card to move",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.khataColors.textSecondary,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { applyOffsets(0f, 0f, 0f, 0f) },
                            modifier = Modifier.testTag("reset_text_pos_button")
                        ) {
                            Icon(
                                Icons.Filled.RestartAlt,
                                contentDescription = "Reset text positions",
                                tint = BrandOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Reset", color = BrandOrange, fontWeight = FontWeight.Bold)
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
                        .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = BrandOrange.copy(alpha = 0.3f))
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

                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Business", style = MaterialTheme.typography.titleSmall.copy(color = MaterialTheme.khataColors.textSecondary, fontWeight = FontWeight.SemiBold))
                    TextButton(onClick = { showAddDialog = true }) {
                        Text("+ Add New", color = BrandOrange, fontWeight = FontWeight.Bold)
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
                            .background(MaterialTheme.khataColors.peachTint),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = BrandOrange, modifier = Modifier.size(22.dp))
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
                                text = { Text("Edit Card Info") },
                                onClick = {
                                    menuOpen = false
                                    editingBiz = biz
                                }
                            )
                            if (businesses.size > 1) {
                                DropdownMenuItem(
                                    text = { Text("Delete Business", color = KhataRed) },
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
            title = "Edit Business Card",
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
    templateIndex: Int,
    isAdjustingText: Boolean,
    selectedTarget: CardTextTarget,
    onSelectTarget: (CardTextTarget) -> Unit,
    onHeaderDrag: (dxFrac: Float, dyFrac: Float) -> Unit,
    onFooterDrag: (dxFrac: Float, dyFrac: Float) -> Unit,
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
    val latestFooterDrag by rememberUpdatedState(onFooterDrag)
    val latestDragEnd by rememberUpdatedState(onDragEnd)
    val latestSelect by rememberUpdatedState(onSelectTarget)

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
        val cardW = maxWidth

        // Scale text proportionally to match 1080x620 exported PNG 1:1
        val nameFontSize = with(density) { (cardHpx * (48f / 620f)).toSp() }
        val catFontSize = with(density) { (cardHpx * (26f / 620f)).toSp() }
        val ownerFontSize = with(density) { (cardHpx * (28f / 620f)).toSp() }
        val infoFontSize = with(density) { (cardHpx * (24f / 620f)).toSp() }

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

        // Movable Header Block: Business Name + Category
        var headerSize by remember { mutableStateOf(IntSize.Zero) }
        val hx = BusinessCardLayout.headerCenterX(business, templateIndex)
        val hy = BusinessCardLayout.headerCenterY(business, templateIndex)
        val headerSelected = isAdjustingText && selectedTarget == CardTextTarget.HEADER

        Column(
            modifier = Modifier
                .offset {
                    IntOffset(
                        x = (hx * cardWpx - headerSize.width / 2f).roundToInt(),
                        y = (hy * cardHpx - headerSize.height / 2f).roundToInt()
                    )
                }
                .onSizeChanged { headerSize = it }
                .then(
                    if (isAdjustingText) {
                        Modifier
                            .border(
                                width = if (headerSelected) 1.5.dp else 1.dp,
                                color = if (headerSelected) BrandOrange else Color.White.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .background(
                                if (headerSelected) BrandOrange.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                                RoundedCornerShape(6.dp)
                            )
                            .pointerInput(templateIndex, cardWpx, cardHpx) {
                                detectTapGestures { latestSelect(CardTextTarget.HEADER) }
                            }
                            .pointerInput(templateIndex, cardWpx, cardHpx) {
                                detectDragGestures(
                                    onDragStart = { latestSelect(CardTextTarget.HEADER) },
                                    onDragEnd = { latestDragEnd() },
                                    onDragCancel = { latestDragEnd() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        latestHeaderDrag(dragAmount.x / cardWpx, dragAmount.y / cardHpx)
                                    }
                                )
                            }
                    } else Modifier
                )
                .padding(horizontal = 8.dp, vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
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
            Text(
                text = business.category.ifBlank { "Retailer / Business" },
                style = MaterialTheme.typography.bodySmall.copy(
                    color = subColor,
                    fontSize = catFontSize,
                    lineHeight = catFontSize * 1.15f
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Movable Footer Block: Owner, Phone, Address
        var footerSize by remember { mutableStateOf(IntSize.Zero) }
        val fy = BusinessCardLayout.footerCenterY(business)
        val footerSelected = isAdjustingText && selectedTarget == CardTextTarget.FOOTER
        val isSplit = BusinessCardLayout.isSplitFooter(business)
        val dragFooterModifier = if (isAdjustingText) {
            Modifier
                .border(
                    width = if (footerSelected) 1.5.dp else 1.dp,
                    color = if (footerSelected) BrandOrange else Color.White.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(6.dp)
                )
                .background(
                    if (footerSelected) BrandOrange.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f),
                    RoundedCornerShape(6.dp)
                )
                .pointerInput(templateIndex, cardWpx, cardHpx) {
                    detectTapGestures { latestSelect(CardTextTarget.FOOTER) }
                }
                .pointerInput(templateIndex, cardWpx, cardHpx) {
                    detectDragGestures(
                        onDragStart = { latestSelect(CardTextTarget.FOOTER) },
                        onDragEnd = { latestDragEnd() },
                        onDragCancel = { latestDragEnd() },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            latestFooterDrag(dragAmount.x / cardWpx, dragAmount.y / cardHpx)
                        }
                    )
                }
        } else Modifier

        if (isSplit) {
            val leftFrac = BusinessCardLayout.baseFooterLeft(templateIndex)
            val rightFrac = BusinessCardLayout.BASE_FOOTER_RIGHT
            Row(
                modifier = Modifier
                    .width(cardW * (rightFrac - leftFrac))
                    .offset {
                        IntOffset(
                            x = (leftFrac * cardWpx).roundToInt(),
                            y = (fy * cardHpx - footerSize.height / 2f).roundToInt()
                        )
                    }
                    .onSizeChanged { footerSize = it }
                    .then(dragFooterModifier),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = business.ownerName.ifBlank { "Owner" },
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = textColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = ownerFontSize,
                            lineHeight = ownerFontSize * 1.15f
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = business.phone.ifBlank { "Add phone number" },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = subColor,
                            fontSize = infoFontSize,
                            lineHeight = infoFontSize * 1.15f
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (business.address.isNotBlank()) {
                    Text(
                        text = business.address,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = subColor,
                            fontSize = infoFontSize,
                            lineHeight = infoFontSize * 1.15f
                        ),
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
                    )
                }
            }
        } else {
            val fxFrac = BusinessCardLayout.footerCenterX(business)
            val horizAlign = when {
                fxFrac < 0.36f -> Alignment.Start
                fxFrac > 0.64f -> Alignment.End
                else -> Alignment.CenterHorizontally
            }
            val textAlign = when {
                fxFrac < 0.36f -> TextAlign.Start
                fxFrac > 0.64f -> TextAlign.End
                else -> TextAlign.Center
            }
            val minEdgePx = (44f / BusinessCardLayout.CARD_WIDTH) * cardWpx
            Column(
                modifier = Modifier
                    .onSizeChanged { footerSize = it }
                    .offset {
                        val desiredX = when {
                            fxFrac < 0.36f -> (fxFrac * cardWpx - cardWpx * 0.16f).coerceAtLeast(minEdgePx)
                            fxFrac > 0.64f -> (fxFrac * cardWpx + cardWpx * 0.16f - footerSize.width).coerceAtMost(cardWpx - minEdgePx - footerSize.width)
                            else -> fxFrac * cardWpx - footerSize.width / 2f
                        }
                        IntOffset(
                            x = desiredX.roundToInt(),
                            y = (fy * cardHpx - footerSize.height / 2f).roundToInt()
                        )
                    }
                    .then(dragFooterModifier)
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                horizontalAlignment = horizAlign
            ) {
                Text(
                    text = business.ownerName.ifBlank { "Owner" },
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = textColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = ownerFontSize,
                        lineHeight = ownerFontSize * 1.15f
                    ),
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = business.phone.ifBlank { "Add phone number" },
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = subColor,
                        fontSize = infoFontSize,
                        lineHeight = infoFontSize * 1.15f
                    ),
                    textAlign = textAlign,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (business.address.isNotBlank()) {
                    Text(
                        text = business.address,
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = subColor,
                            fontSize = infoFontSize,
                            lineHeight = infoFontSize * 1.15f
                        ),
                        textAlign = textAlign,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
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
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (e.g. Retailer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
