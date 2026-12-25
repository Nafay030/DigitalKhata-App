package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PaymentAccountEntity
import com.example.ui.theme.KhataGreen
import com.example.ui.theme.khataColors

data class PaymentAccountDraft(
    val bankName: String,
    val accountHolderName: String,
    val accountNumber: String
)

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
}

@Composable
fun PaymentAccountFormDialog(
    title: String = "Add Payment Account",
    initialBankName: String = "",
    initialHolderName: String = "",
    initialAccountNumber: String = "",
    confirmLabel: String = "Save",
    onDismiss: () -> Unit,
    onSave: (bankName: String, holderName: String, accountNumber: String) -> Unit
) {
    var bankName by remember { mutableStateOf(initialBankName) }
    var holderName by remember { mutableStateOf(initialHolderName) }
    var accountNumber by remember { mutableStateOf(initialAccountNumber) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it; error = null },
                    label = { Text("Bank Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("payment_bank_name_input")
                )
                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it; error = null },
                    label = { Text("Account Holder Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("payment_holder_name_input")
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it; error = null },
                    label = { Text("Account Number / IBAN") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = error?.let { { Text(it) } },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("payment_account_number_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (bankName.isBlank() || accountNumber.isBlank()) {
                        error = "Bank name and account number are required"
                    } else {
                        onSave(bankName.trim(), holderName.trim(), accountNumber.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.khataColors.brandFill,
                    contentColor = Color.White
                ),
                modifier = Modifier.testTag("save_payment_account_button")
            ) {
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManagePaymentAccountsSheet(
    title: String,
    subtitle: String,
    accounts: List<PaymentAccountEntity>,
    allowEditDelete: Boolean = true,
    onAddAccount: (bankName: String, holderName: String, accountNumber: String) -> Unit,
    onUpdateAccount: (PaymentAccountEntity) -> Unit = {},
    onDeleteAccount: (PaymentAccountEntity) -> Unit = {},
    onCopied: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAddDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<PaymentAccountEntity?>(null) }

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
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.khataColors.textSecondary)
                }
            }

            if (accounts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.khataColors.subtle,
                    border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 24.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Filled.AccountBalance,
                            contentDescription = null,
                            tint = MaterialTheme.khataColors.textMuted,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = "No payment accounts added yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Add bank name, account holder, and account number to keep details ready to copy.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.khataColors.textMuted
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(accounts, key = { it.id }) { acct ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.khataColors.subtle,
                            border = BorderStroke(1.dp, MaterialTheme.khataColors.divider),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.khataColors.greenSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Filled.AccountBalance,
                                            contentDescription = null,
                                            tint = MaterialTheme.khataColors.positive,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = acct.bankName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (acct.accountHolderName.isNotBlank()) {
                                            Text(
                                                text = acct.accountHolderName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.khataColors.textSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                    if (allowEditDelete) {
                                        IconButton(
                                            onClick = { editingAccount = acct },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = "Edit account",
                                                tint = MaterialTheme.khataColors.brandAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteAccount(acct) },
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete account",
                                                tint = MaterialTheme.khataColors.negative,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.khataColors.divider)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Account Number",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.khataColors.textMuted
                                        )
                                        Text(
                                            text = acct.accountNumber,
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            copyToClipboard(context, "Account Number", acct.accountNumber)
                                            onCopied("Account number copied")
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = KhataGreen, contentColor = Color.White),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("copy_account_number_${acct.id}")
                                    ) {
                                        Icon(
                                            Icons.Filled.ContentCopy,
                                            contentDescription = "Copy account number",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Copy", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showAddDialog = true },
                border = BorderStroke(1.dp, MaterialTheme.khataColors.brandAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_payment_account_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add Payment Account", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddDialog) {
        PaymentAccountFormDialog(
            title = "Add Payment Account",
            onDismiss = { showAddDialog = false },
            onSave = { bank, holder, number ->
                onAddAccount(bank, holder, number)
                showAddDialog = false
            }
        )
    }

    editingAccount?.let { acct ->
        PaymentAccountFormDialog(
            title = "Edit Payment Account",
            initialBankName = acct.bankName,
            initialHolderName = acct.accountHolderName,
            initialAccountNumber = acct.accountNumber,
            confirmLabel = "Update",
            onDismiss = { editingAccount = null },
            onSave = { bank, holder, number ->
                onUpdateAccount(
                    acct.copy(
                        bankName = bank,
                        accountHolderName = holder,
                        accountNumber = number
                    )
                )
                editingAccount = null
            }
        )
    }
}

@Composable
fun SelectedReceivingAccountRow(
    selectedAccount: PaymentAccountEntity?,
    fallbackBankName: String = "",
    fallbackAccountNumber: String = "",
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val hasSelection = selectedAccount != null || fallbackAccountNumber.isNotBlank() || fallbackBankName.isNotBlank()
    val displayTitle = when {
        selectedAccount != null -> selectedAccount.bankName
        fallbackBankName.isNotBlank() -> fallbackBankName
        else -> "No Account"
    }
    val displaySub = when {
        selectedAccount != null -> buildString {
            if (selectedAccount.accountHolderName.isNotBlank()) append("${selectedAccount.accountHolderName} · ")
            append(selectedAccount.accountNumber)
        }
        fallbackAccountNumber.isNotBlank() -> fallbackAccountNumber
        else -> "Tap to select an account for this bill"
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (hasSelection) MaterialTheme.khataColors.brandTint.copy(alpha = 0.55f) else MaterialTheme.khataColors.chipBg,
        border = BorderStroke(
            1.dp,
            if (hasSelection) MaterialTheme.khataColors.brandAccent.copy(alpha = 0.65f) else MaterialTheme.khataColors.chipBorder
        ),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("select_receiving_account_row")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.AccountBalance,
                contentDescription = "Payment account",
                tint = if (hasSelection) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.textMuted,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayTitle,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = displaySub,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.khataColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Filled.KeyboardArrowDown,
                contentDescription = "Change account",
                tint = MaterialTheme.khataColors.brandAccent
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelectReceivingAccountSheet(
    accounts: List<PaymentAccountEntity>,
    selectedAccountId: Long?,
    onSelect: (PaymentAccountEntity?) -> Unit,
    onAddOwnAccount: (bankName: String, holderName: String, accountNumber: String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showAddDialog by remember { mutableStateOf(false) }
    var accountIdsBeforeAdd by remember { mutableStateOf<Set<Long>?>(null) }

    LaunchedEffect(accounts, accountIdsBeforeAdd) {
        val beforeIds = accountIdsBeforeAdd ?: return@LaunchedEffect
        val newlyAdded = accounts.firstOrNull { it.id !in beforeIds }
        if (newlyAdded != null) {
            accountIdsBeforeAdd = null
            onSelect(newlyAdded)
        }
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
                .padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Your Payment Accounts",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Choose an account for this bill, or select No Account",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.khataColors.textSecondary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", tint = MaterialTheme.khataColors.textSecondary)
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item(key = "no_account") {
                    val noneSelected = selectedAccountId == null
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (noneSelected) MaterialTheme.khataColors.brandTint else MaterialTheme.khataColors.subtle,
                        border = BorderStroke(1.dp, if (noneSelected) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(null)
                                onDismiss()
                            }
                            .testTag("select_no_account_option")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Block,
                                contentDescription = "No account",
                                tint = if (noneSelected) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.textMuted,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "No Account",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Don't show payment details on this bill",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textSecondary
                                )
                            }
                            if (noneSelected) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Selected", tint = MaterialTheme.khataColors.brandAccent)
                            }
                        }
                    }
                }

                items(accounts, key = { it.id }) { acct ->
                    val isSelected = selectedAccountId == acct.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.khataColors.brandTint else MaterialTheme.khataColors.subtle,
                        border = BorderStroke(1.dp, if (isSelected) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.divider),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelect(acct)
                                onDismiss()
                            }
                            .testTag("select_account_option_${acct.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Filled.AccountBalance,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.positive,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = acct.bankName,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        if (acct.accountHolderName.isNotBlank()) append("${acct.accountHolderName} · ")
                                        append(acct.accountNumber)
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.khataColors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = "Selected",
                                    tint = MaterialTheme.khataColors.brandAccent
                                )
                            }
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showAddDialog = true },
                border = BorderStroke(1.dp, MaterialTheme.khataColors.brandAccent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("add_own_payment_account_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.khataColors.brandAccent, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add My Account", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showAddDialog) {
        PaymentAccountFormDialog(
            title = "Add My Payment Account",
            onDismiss = { showAddDialog = false },
            onSave = { bank, holder, number ->
                accountIdsBeforeAdd = accounts.map { it.id }.toSet()
                onAddOwnAccount(bank, holder, number)
                showAddDialog = false
            }
        )
    }
}
