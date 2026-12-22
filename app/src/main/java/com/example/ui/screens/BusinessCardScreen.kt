package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BusinessEntity
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataHorizontalBrush
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandPeachTint
import com.example.ui.theme.DividerLight
import com.example.ui.theme.KhataGreenBright
import com.example.ui.theme.KhataRed
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.ShareAndPdfHelper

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

    val currentBiz = activeBusiness ?: businesses.firstOrNull()
    val pagerState = rememberPagerState(
        initialPage = (currentBiz?.cardTemplate ?: 0).coerceIn(0, 2),
        pageCount = { 3 }
    )

    var showAddDialog by remember { mutableStateOf(false) }
    var editingBiz by remember { mutableStateOf<BusinessEntity?>(null) }

    LaunchedEffect(pagerState.currentPage, currentBiz?.id) {
        if (currentBiz != null && currentBiz.cardTemplate != pagerState.currentPage) {
            onUpdateBusiness(currentBiz.copy(cardTemplate = pagerState.currentPage))
        }
    }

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
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    BusinessCardPreview(
                        business = currentBiz ?: BusinessEntity(name = "My Business"),
                        templateIndex = page
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    repeat(3) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (active) 20.dp else 6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (active) BrandOrange else DividerLight)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                // Glowing Orange Share Pill Button matching Screenshot 5
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .height(50.dp)
                        .shadow(6.dp, RoundedCornerShape(14.dp), ambientColor = BrandOrange.copy(alpha = 0.3f))
                        .clip(RoundedCornerShape(14.dp))
                        .background(KhataHorizontalBrush)
                        .clickable {
                            currentBiz?.let {
                                ShareAndPdfHelper.shareBusinessCardImage(context, it.copy(cardTemplate = pagerState.currentPage))
                            }
                        }
                        .testTag("share_business_card_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Send, contentDescription = "Share", tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Share", style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold))
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Business", style = MaterialTheme.typography.titleSmall.copy(color = TextSecondary, fontWeight = FontWeight.SemiBold))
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
                            .background(BrandPeachTint),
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
                                color = TextMuted,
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
                            Icon(Icons.Filled.MoreVert, contentDescription = "More options", tint = TextSecondary)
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
                HorizontalDivider(color = DividerLight, modifier = Modifier.padding(start = 76.dp))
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
    templateIndex: Int
) {
    val bgRes = when (templateIndex) {
        1 -> R.drawable.img_card_gold_wave
        2 -> R.drawable.img_card_navy_geo
        else -> R.drawable.img_card_mandala
    }
    val isDark = templateIndex == 2
    val primaryColor = when (templateIndex) {
        1 -> Color(0xFF8C5A16)
        2 -> Color(0xFFF5D08A)
        else -> Color(0xFFC83E1D)
    }
    val textColor = if (isDark) Color.White else Color(0xFF1F2937)
    val subColor = if (isDark) Color(0xFFCBD5E1) else Color(0xFF64748B)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(190.dp)
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
    ) {
        Image(
            painter = painterResource(id = bgRes),
            contentDescription = "Business card background",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(if (templateIndex == 0) 56.dp else 28.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = business.name,
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = primaryColor,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = business.category.ifBlank { "Retailer / Business" },
                    style = MaterialTheme.typography.bodySmall.copy(color = subColor),
                    textAlign = TextAlign.Center
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = business.ownerName.ifBlank { "Tap menu to add owner" },
                        style = MaterialTheme.typography.labelMedium.copy(color = textColor, fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = business.phone.ifBlank { "Add phone number" },
                        style = MaterialTheme.typography.bodySmall.copy(color = subColor),
                        maxLines = 1
                    )
                }
                if (business.address.isNotBlank()) {
                    Text(
                        text = business.address,
                        style = MaterialTheme.typography.bodySmall.copy(color = subColor),
                        textAlign = TextAlign.End,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(start = 8.dp)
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
