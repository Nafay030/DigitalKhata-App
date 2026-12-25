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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.BusinessEntity
import com.example.data.ExpenseEntity
import com.example.ui.components.EmptyStateView
import com.example.ui.components.KhataGradientHeader
import com.example.ui.components.KhataPillFab
import com.example.ui.components.OverlapSummaryCard
import com.example.ui.components.SearchFilterPdfRow
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.util.ShareAndPdfHelper

private val expenseCategories = listOf("All", "Rent", "Utilities", "Salary", "Transport", "Supplies", "Food", "Other")

@Composable
fun ExpenseBookScreen(
    activeBusiness: BusinessEntity?,
    expenses: List<ExpenseEntity>,
    onBack: () -> Unit,
    onAddExpense: (title: String, category: String, amount: Double, mode: String, note: String) -> Unit,
    onUpdateExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (Long) -> Unit
) {
    BackHandler { onBack() }
    val context = LocalContext.current

    var selectedCategory by remember { mutableStateOf("All") }
    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val monthTotal = expenses.filter { Formatters.isSameMonth(it.timestamp) }.sumOf { it.amount }
    val todayTotal = expenses.filter { it.timestamp >= Formatters.startOfDay(System.currentTimeMillis()) }.sumOf { it.amount }

    val filtered = remember(expenses, selectedCategory, searchQuery) {
        expenses.filter { exp ->
            val matchCat = selectedCategory == "All" || exp.category == selectedCategory
            val matchQuery = searchQuery.isBlank() ||
                exp.title.lowercase().contains(searchQuery.trim().lowercase()) ||
                exp.category.lowercase().contains(searchQuery.trim().lowercase()) ||
                exp.note.lowercase().contains(searchQuery.trim().lowercase())
            matchCat && matchQuery
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            KhataGradientHeader(title = "Expense Book", onBack = onBack)

            OverlapSummaryCard(modifier = Modifier.offset(y = (-28).dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(Formatters.formatRs(monthTotal), style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold))
                        Text("${Formatters.formatMonthName()} Total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
                    }
                    Box(modifier = Modifier.width(1.dp).height(34.dp).background(MaterialTheme.khataColors.divider))
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(Formatters.formatRs(todayTotal), style = MaterialTheme.typography.titleLarge.copy(color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold))
                        Text("Today", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
                    }
                }
            }

            LazyRow(
                modifier = Modifier.offset(y = (-14).dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(expenseCategories) { cat ->
                    val selected = selectedCategory == cat
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surface,
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                        modifier = Modifier.height(36.dp).clip(RoundedCornerShape(18.dp)).clickable { selectedCategory = cat }
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                            Text(
                                cat,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) Color.White else MaterialTheme.khataColors.textSecondary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }
            }

            SearchFilterPdfRow(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Search expenses",
                onPdfClick = {
                    ShareAndPdfHelper.shareTablePdf(
                        context = context,
                        fileName = "expense_report",
                        businessName = activeBusiness?.name ?: "Digital Khata",
                        reportTitle = "Expense Book Report",
                        summaryLine = "Total Listed: ${Formatters.formatRs(filtered.sumOf { it.amount })}",
                        headers = listOf("Date", "Title", "Category", "Amount"),
                        rows = filtered.map {
                            listOf(Formatters.formatDateOnly(it.timestamp), it.title, it.category, Formatters.formatRs(it.amount))
                        }
                    )
                },
                modifier = Modifier.padding(top = 2.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Filled.Payments,
                    title = "No expenses logged",
                    subtitle = "Track rent, bills, transport, salaries, and daily operating costs offline.",
                    modifier = Modifier.weight(1f)
                )
            } else {
                LazyColumn(modifier = Modifier.weight(1f), contentPadding = PaddingValues(bottom = 96.dp)) {
                    items(filtered, key = { it.id }) { exp ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .clickable { editingExpense = exp }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(12.dp)).background(MaterialTheme.khataColors.brandTint),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Filled.Payments, contentDescription = null, tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(20.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(exp.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text("${exp.category} · ${exp.paymentMode} · ${Formatters.formatDateOnly(exp.timestamp)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textMuted)
                            }
                            Text(Formatters.formatRs(exp.amount), style = MaterialTheme.typography.titleMedium.copy(color = MaterialTheme.khataColors.negative, fontWeight = FontWeight.Bold))
                        }
                        HorizontalDivider(color = MaterialTheme.khataColors.divider, modifier = Modifier.padding(start = 70.dp))
                    }
                }
            }
        }

        KhataPillFab(
            text = "ADD EXPENSE",
            icon = Icons.Filled.Add,
            onClick = { showAddDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(end = 16.dp, bottom = 16.dp),
            tag = "add_expense_fab"
        )
    }

    if (showAddDialog) {
        ExpenseFormDialog(
            title = "Add Expense",
            onDismiss = { showAddDialog = false },
            onSave = { title, cat, amt, mode, note ->
                onAddExpense(title, cat, amt, mode, note)
                showAddDialog = false
            }
        )
    }

    editingExpense?.let { exp ->
        ExpenseFormDialog(
            title = "Edit Expense",
            existing = exp,
            onDismiss = { editingExpense = null },
            onSave = { title, cat, amt, mode, note ->
                onUpdateExpense(exp.copy(title = title, category = cat, amount = amt, paymentMode = mode, note = note))
                editingExpense = null
            },
            onDelete = {
                onDeleteExpense(exp.id)
                editingExpense = null
            }
        )
    }
}

@Composable
private fun ExpenseFormDialog(
    title: String,
    existing: ExpenseEntity? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, Double, String, String) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    var expTitle by remember { mutableStateOf(existing?.title ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Utilities") }
    var amount by remember { mutableStateOf(existing?.let { Formatters.formatAmount(it.amount).replace(",", "") } ?: "") }
    var mode by remember { mutableStateOf(existing?.paymentMode ?: "Cash") }
    var note by remember { mutableStateOf(existing?.note ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = expTitle, onValueChange = { expTitle = it }, label = { Text("Expense Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (Rs)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(expenseCategories.drop(1)) { cat ->
                        val active = category == cat
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { category = cat }
                        ) {
                            Text(cat, style = MaterialTheme.typography.labelSmall.copy(color = if (active) Color.White else MaterialTheme.khataColors.textSecondary), modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Cash", "Bank").forEach { m ->
                        val active = mode == m
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) MaterialTheme.khataColors.brandFill else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.weight(1f).height(34.dp).clip(RoundedCornerShape(12.dp)).clickable { mode = m }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(m, style = MaterialTheme.typography.labelSmall.copy(color = if (active) Color.White else MaterialTheme.khataColors.textSecondary, fontWeight = FontWeight.SemiBold))
                            }
                        }
                    }
                }
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (expTitle.isNotBlank() && amt > 0) {
                        onSave(expTitle.trim(), category, amt, mode, note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.khataColors.brandFill, contentColor = Color.White)
            ) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.khataColors.negative) }
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        }
    )
}
