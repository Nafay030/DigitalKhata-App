package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGradientHeader
import com.example.ui.theme.KhataRed
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.viewmodel.RecycleItem
import com.example.viewmodel.RecycleItemType

@Composable
fun RecycleBinScreen(
    items: List<RecycleItem>,
    onBack: () -> Unit,
    onRestore: (RecycleItem) -> Unit,
    onDeleteForever: (RecycleItem) -> Unit,
    onEmptyBin: (List<RecycleItem>) -> Unit
) {
    BackHandler { onBack() }

    var selectedType by remember { mutableStateOf<RecycleItemType?>(null) }
    var confirmPermanentItem by remember { mutableStateOf<RecycleItem?>(null) }
    var showConfirmEmptyBin by remember { mutableStateOf(false) }

    val filtered = remember(items, selectedType) {
        if (selectedType == null) items else items.filter { it.type == selectedType }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        KhataGradientHeader(
            title = "Recycle Bin",
            onBack = onBack,
            bottomPadding = 16.dp,
            actions = {
                if (filtered.isNotEmpty()) {
                    TextButton(
                        onClick = { showConfirmEmptyBin = true },
                        modifier = Modifier.testTag("empty_recycle_bin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Empty Recycle Bin",
                            tint = Color.White
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (selectedType == null) "Empty" else "Clear",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                val active = selectedType == null
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (active) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surface,
                    border = if (active) null else BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                    modifier = Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).clickable { selectedType = null }
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text("All (${items.size})", style = MaterialTheme.typography.labelMedium.copy(color = if (active) Color.White else MaterialTheme.khataColors.textSecondary, fontWeight = FontWeight.SemiBold))
                    }
                }
            }
            items(RecycleItemType.entries) { type ->
                val active = selectedType == type
                val count = items.count { it.type == type }
                if (count > 0 || active) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (active) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surface,
                        border = if (active) null else BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                        modifier = Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).clickable { selectedType = type }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text("${type.label} ($count)", style = MaterialTheme.typography.labelMedium.copy(color = if (active) Color.White else MaterialTheme.khataColors.textSecondary, fontWeight = FontWeight.SemiBold))
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Filled.DeleteOutline,
                title = "Recycle Bin is empty",
                subtitle = "Deleted parties, cash entries, stock items, bills, staff, and expenses appear here so you can restore them anytime.",
                modifier = Modifier.weight(1f)
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { "${it.type.name}_${it.id}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.khataColors.brandTint) {
                                    Text(
                                        item.type.label,
                                        style = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    "Deleted ${Formatters.formatDateOnly(item.deletedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.khataColors.textMuted
                                )
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
                                }
                                if (item.amountText.isNotBlank()) {
                                    Text(item.amountText, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                OutlinedButton(
                                    onClick = { onRestore(item) },
                                    border = BorderStroke(1.dp, MaterialTheme.khataColors.positive),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Filled.Restore, contentDescription = null, tint = MaterialTheme.khataColors.positive)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Restore", color = MaterialTheme.khataColors.positive, fontWeight = FontWeight.SemiBold)
                                }
                                Button(
                                    onClick = { confirmPermanentItem = item },
                                    colors = ButtonDefaults.buttonColors(containerColor = KhataRed, contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) }
            }
        }
    }

    confirmPermanentItem?.let { item ->
        ConfirmDeleteDialog(
            title = "Delete Permanently?",
            message = "\"${item.title}\" will be erased permanently from this device.",
            confirmText = "Delete Forever",
            onDismiss = { confirmPermanentItem = null },
            onConfirm = {
                onDeleteForever(item)
                confirmPermanentItem = null
            }
        )
    }

    if (showConfirmEmptyBin && filtered.isNotEmpty()) {
        val label = selectedType?.label
        ConfirmDeleteDialog(
            title = if (label == null) "Empty Recycle Bin?" else "Clear All $label?",
            message = if (label == null) {
                "All ${filtered.size} deleted item(s) will be erased permanently from this device. This cannot be undone."
            } else {
                "All ${filtered.size} deleted $label item(s) will be erased permanently from this device. This cannot be undone."
            },
            confirmText = if (label == null) "Empty Bin" else "Clear All",
            onDismiss = { showConfirmEmptyBin = false },
            onConfirm = {
                onEmptyBin(filtered.toList())
                showConfirmEmptyBin = false
            }
        )
    }
}
