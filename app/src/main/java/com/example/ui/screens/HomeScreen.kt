package com.example.ui.screens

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
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.BusinessCenter
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.BusinessEntity
import com.example.data.PartyType
import com.example.data.StockItemEntity
import com.example.ui.theme.BrandOrange
import com.example.ui.theme.BrandOrangeDeep
import com.example.ui.theme.KhataAmber
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.KhataRed
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.viewmodel.PartyWithBalance
import com.example.viewmodel.Screen

@Composable
fun HomeScreen(
    activeBusiness: BusinessEntity?,
    parties: List<PartyWithBalance>,
    cashInHand: Double,
    stockItems: List<StockItemEntity>,
    monthSales: Double,
    monthExpense: Double,
    recycleCount: Int,
    isDarkMode: Boolean,
    onToggleDarkMode: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenBusinessSwitcher: () -> Unit,
    onNavigate: (Screen) -> Unit
) {
    var showAlertsDialog by remember { mutableStateOf(false) }

    val totalReceive = parties
        .filter { it.party.type != PartyType.BANK && it.ledgerNet > 0 }
        .sumOf { it.ledgerNet }
    val totalGive = parties
        .filter { it.party.type != PartyType.BANK && it.ledgerNet < 0 }
        .sumOf { -it.ledgerNet }
    val lowStockItems = stockItems.filter { it.quantity <= it.lowStockThreshold }
    val alertCount = lowStockItems.size + parties.count { it.party.type == PartyType.CUSTOMER && it.ledgerNet > 0 }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top pill bar matching DigiKhata Home screenshot
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .shadow(2.dp, RoundedCornerShape(24.dp), ambientColor = Color.Black.copy(alpha = 0.05f))
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenBusinessSwitcher)
                        .testTag("home_business_selector"),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(end = 14.dp)
                    ) {
                        IconButton(
                            onClick = onOpenDrawer,
                            modifier = Modifier.testTag("home_menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Menu,
                                contentDescription = "Open menu",
                                tint = BrandOrangeDeep
                            )
                        }
                        Text(
                            text = activeBusiness?.name ?: "My Business",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Filled.KeyboardArrowDown,
                            contentDescription = "Switch business",
                            tint = MaterialTheme.khataColors.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .shadow(2.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.05f))
                            .clip(CircleShape)
                            .clickable(onClick = onToggleDarkMode)
                            .testTag("home_theme_toggle"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = if (isDarkMode) "Switch to light mode" else "Switch to dark mode",
                                tint = BrandOrange,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }

                    Box {
                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .shadow(2.dp, CircleShape, ambientColor = Color.Black.copy(alpha = 0.05f))
                                .clip(CircleShape)
                                .clickable { showAlertsDialog = true }
                                .testTag("home_alerts_button"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.Notifications,
                                    contentDescription = "Reminders and alerts",
                                    tint = KhataAmber,
                                    modifier = Modifier.size(23.dp)
                                )
                            }
                        }
                        if (alertCount > 0) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 6.dp, end = 6.dp)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(KhataRed)
                            )
                        }
                    }
                }
            }
        }

        // Hero Banner Card ("Manage Your Parties")
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(152.dp)
                    .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = BrandOrange.copy(alpha = 0.25f))
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onNavigate(Screen.Parties(0)) }
                    .testTag("home_hero_banner")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_parties),
                    contentDescription = "Manage Your Parties banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color.Transparent,
                                0.36f to BrandOrange.copy(alpha = 0.65f),
                                0.65f to BrandOrangeDeep.copy(alpha = 0.94f),
                                1.0f to BrandOrangeDeep
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxWidth(0.62f)
                        .padding(end = 18.dp, top = 16.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "Manage Your Parties",
                        style = MaterialTheme.typography.titleLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Customers, Suppliers or Bank",
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 12.sp
                        )
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onNavigate(Screen.Parties(0)) }
                            .testTag("home_view_parties_button")
                    ) {
                        Text(
                            text = "View Parties",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = BrandOrangeDeep,
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }

        // KHATA Section Header + 3x2 Grid Card
        item {
            Text(
                text = "KHATA",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.khataColors.textMuted,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.padding(start = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(3.dp, RoundedCornerShape(22.dp), ambientColor = Color.Black.copy(alpha = 0.05f)),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KhataGridTile(
                            label = "Party",
                            icon = Icons.Filled.Group,
                            onClick = { onNavigate(Screen.Parties(0)) },
                            modifier = Modifier.weight(1f),
                            tag = "tile_party"
                        )
                        KhataGridTile(
                            label = "Cash",
                            icon = Icons.Filled.AccountBalanceWallet,
                            onClick = { onNavigate(Screen.CashBook) },
                            modifier = Modifier.weight(1f),
                            tag = "tile_cash"
                        )
                        KhataGridTile(
                            label = "Stock",
                            icon = Icons.Filled.Inventory2,
                            onClick = { onNavigate(Screen.StockBook) },
                            modifier = Modifier.weight(1f),
                            tag = "tile_stock"
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        KhataGridTile(
                            label = "Bills",
                            icon = Icons.Filled.ReceiptLong,
                            onClick = { onNavigate(Screen.BillBook) },
                            modifier = Modifier.weight(1f),
                            tag = "tile_bills"
                        )
                        KhataGridTile(
                            label = "Staff",
                            icon = Icons.Filled.Badge,
                            onClick = { onNavigate(Screen.StaffBook) },
                            modifier = Modifier.weight(1f),
                            tag = "tile_staff"
                        )
                        KhataGridTile(
                            label = "Expense",
                            icon = Icons.Filled.Payments,
                            onClick = { onNavigate(Screen.ExpenseBook) },
                            modifier = Modifier.weight(1f),
                            tag = "tile_expense"
                        )
                    }
                }
            }
        }

        // Snapshot Strip showing live offline balances
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(2.dp, RoundedCornerShape(18.dp), ambientColor = Color.Black.copy(alpha = 0.04f))
                    .clip(RoundedCornerShape(18.dp))
                    .clickable { onNavigate(Screen.Reports) },
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SnapshotStat("You'll Get", Formatters.formatCompactRs(totalReceive), KhataRed, Modifier.weight(1f))
                    Box(modifier = Modifier.width(1.dp).height(34.dp).background(MaterialTheme.colorScheme.outline))
                    SnapshotStat("You'll Give", Formatters.formatCompactRs(totalGive), KhataGreen, Modifier.weight(1f))
                    Box(modifier = Modifier.width(1.dp).height(34.dp).background(MaterialTheme.colorScheme.outline))
                    SnapshotStat("Cash", Formatters.formatCompactRs(cashInHand), if (cashInHand >= 0) KhataGreen else KhataRed, Modifier.weight(1f))
                }
            }
        }

        // BUSINESS TOOLS dual colorful cards matching screenshot 2 bottom section
        item {
            Text(
                text = "BUSINESS TOOLS",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = MaterialTheme.khataColors.textMuted,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                modifier = Modifier.padding(start = 4.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ToolGradientCard(
                    title = "Business Card",
                    subtitle = "Create & share card",
                    icon = Icons.Filled.ContactPage,
                    brush = Brush.linearGradient(listOf(Color(0xFF6B5CE7), Color(0xFF4F46E5))),
                    onClick = { onNavigate(Screen.BusinessCard) },
                    modifier = Modifier.weight(1f),
                    tag = "tool_business_card"
                )
                ToolGradientCard(
                    title = "Recycle Bin",
                    subtitle = if (recycleCount > 0) "$recycleCount deleted items" else "Restore entries",
                    icon = Icons.Filled.DeleteOutline,
                    brush = Brush.linearGradient(listOf(Color(0xFFFF5C6A), Color(0xFFE13A4C))),
                    onClick = { onNavigate(Screen.RecycleBin) },
                    modifier = Modifier.weight(1f),
                    tag = "tool_recycle_bin"
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactToolRow(
                    title = "Reports & PDF",
                    subtitle = "Sales ${Formatters.formatCompactRs(monthSales)} · Exp ${Formatters.formatCompactRs(monthExpense)}",
                    icon = Icons.Filled.Analytics,
                    iconTint = BrandOrange,
                    onClick = { onNavigate(Screen.Reports) },
                    modifier = Modifier.weight(1f),
                    tag = "tool_reports"
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CompactToolRow(
                    title = "Manage Businesses",
                    subtitle = "Switch, add or edit offline books",
                    icon = Icons.Filled.Storefront,
                    iconTint = KhataGreen,
                    onClick = onOpenBusinessSwitcher,
                    modifier = Modifier.weight(1f),
                    tag = "tool_manage_business"
                )
            }
        }

        item {
            Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars))
        }
    }

    if (showAlertsDialog) {
        val pendingParties = parties.filter { it.party.type == PartyType.CUSTOMER && it.ledgerNet > 0 }
        AlertDialog(
            onDismissRequest = { showAlertsDialog = false },
            title = { Text("Reminders & Alerts", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (pendingParties.isEmpty() && lowStockItems.isEmpty()) {
                        Text("You're all caught up! No pending customer dues or low stock items.", color = MaterialTheme.khataColors.textSecondary)
                    } else {
                        if (pendingParties.isNotEmpty()) {
                            Text(
                                "Pending Collections (${pendingParties.size})",
                                style = MaterialTheme.typography.titleSmall.copy(color = KhataRed, fontWeight = FontWeight.Bold)
                            )
                            pendingParties.take(4).forEach {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(it.party.name, style = MaterialTheme.typography.bodyMedium)
                                    Text(Formatters.formatRs(it.ledgerNet), color = KhataRed, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                        if (lowStockItems.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Low Stock Items (${lowStockItems.size})",
                                style = MaterialTheme.typography.titleSmall.copy(color = KhataAmber, fontWeight = FontWeight.Bold)
                            )
                            lowStockItems.take(4).forEach {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(it.name, style = MaterialTheme.typography.bodyMedium)
                                    Text("${Formatters.formatQty(it.quantity)} left", color = KhataAmber, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAlertsDialog = false }) { Text("Close") }
            }
        )
    }
}

@Composable
private fun KhataGridTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    Surface(
        modifier = modifier
            .height(92.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.khataColors.peachSoft
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = BrandOrange,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SnapshotStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontWeight = FontWeight.Bold,
                color = color
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.khataColors.textSecondary
        )
    }
}

@Composable
private fun ToolGradientCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    brush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    Box(
        modifier = modifier
            .height(112.dp)
            .shadow(4.dp, RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(brush)
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag(tag)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = Color.White.copy(alpha = 0.85f)
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun CompactToolRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tag: String
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(2.dp, RoundedCornerShape(16.dp), ambientColor = Color.Black.copy(alpha = 0.04f))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = title, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.khataColors.textMuted
            )
        }
    }
}
