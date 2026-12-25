package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContactPage
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.BillPaymentMode
import com.example.data.BillPaymentStatusHelper
import com.example.data.CashTxType
import com.example.data.PartyType
import com.example.ui.components.KhataHeaderBrush
import com.example.ui.components.ManagePaymentAccountsSheet
import com.example.ui.screens.AddItemScreen
import com.example.ui.screens.BillBookScreen
import com.example.ui.screens.BillEditorScreen
import com.example.ui.screens.BillPreviewScreen
import com.example.ui.screens.BusinessCardScreen
import com.example.ui.screens.BusinessFormDialog
import com.example.ui.screens.CashBookScreen
import com.example.ui.screens.ExpenseBookScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PartiesScreen
import com.example.ui.screens.PartyDetailScreen
import com.example.ui.screens.RecycleBinScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.StaffBookScreen
import com.example.ui.screens.StockBookScreen
import com.example.ui.screens.StockDetailScreen
import com.example.ui.theme.DigitalKhataTheme
import com.example.ui.theme.KhataGreenBright
import com.example.ui.theme.khataColors
import com.example.util.Formatters
import com.example.viewmodel.DigitalKhataViewModel
import com.example.viewmodel.Screen
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: DigitalKhataViewModel = viewModel()
            val isDarkMode by vm.isDarkMode.collectAsStateWithLifecycle()
            DigitalKhataTheme(darkTheme = isDarkMode) {
                DigitalKhataApp(viewModel = vm, isDarkMode = isDarkMode)
            }
        }
    }
}

@Composable
fun DigitalKhataApp(
    viewModel: DigitalKhataViewModel = viewModel(),
    isDarkMode: Boolean = false
) {
    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val view = LocalView.current
    val hasOrangeHeader = currentScreen !is Screen.Home
    DisposableEffect(isDarkMode, hasOrangeHeader) {
        val window = (view.context as? ComponentActivity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = if (hasOrangeHeader) false else !isDarkMode
            controller.isAppearanceLightNavigationBars = !isDarkMode
        }
        onDispose {}
    }
    val businesses by viewModel.businesses.collectAsStateWithLifecycle()
    val activeBusiness by viewModel.activeBusiness.collectAsStateWithLifecycle()
    val partiesWithBalance by viewModel.partiesWithBalance.collectAsStateWithLifecycle()
    val partiesRaw by viewModel.partiesRaw.collectAsStateWithLifecycle()
    val allPartyTransactions by viewModel.allPartyTransactions.collectAsStateWithLifecycle()
    val allPaymentAccounts by viewModel.allPaymentAccounts.collectAsStateWithLifecycle()
    val ownPaymentAccounts by viewModel.ownPaymentAccounts.collectAsStateWithLifecycle()
    val hideBalance by viewModel.hideBalance.collectAsStateWithLifecycle()
    val cashEntries by viewModel.cashEntries.collectAsStateWithLifecycle()
    val stockItems by viewModel.stockItems.collectAsStateWithLifecycle()
    val allIngredients by viewModel.allIngredients.collectAsStateWithLifecycle()
    val stockMovements by viewModel.stockMovements.collectAsStateWithLifecycle()
    val customUnits by viewModel.customUnits.collectAsStateWithLifecycle()
    val pendingYouGavePartyId by viewModel.pendingYouGavePartyId.collectAsStateWithLifecycle()
    val bills by viewModel.bills.collectAsStateWithLifecycle()
    val paidBillIds by viewModel.paidBillIds.collectAsStateWithLifecycle()
    val staffList by viewModel.staffList.collectAsStateWithLifecycle()
    val allAttendance by viewModel.allAttendance.collectAsStateWithLifecycle()
    val salaryPayments by viewModel.salaryPayments.collectAsStateWithLifecycle()
    val expenses by viewModel.expenses.collectAsStateWithLifecycle()
    val recycleItems by viewModel.recycleItems.collectAsStateWithLifecycle()

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showBusinessSwitcher by remember { mutableStateOf(false) }
    var showAddBusinessDialog by remember { mutableStateOf(false) }
    var showOwnAccountsSheet by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val cashInHand = remember(cashEntries) {
        cashEntries.filter { it.type == CashTxType.IN }.sumOf { it.amount } -
            cashEntries.filter { it.type == CashTxType.OUT }.sumOf { it.amount }
    }
    val monthSales = remember(bills) {
        bills.filter {
            it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                it.paymentMode != BillPaymentMode.PURCHASE &&
                Formatters.isSameMonth(it.timestamp)
        }.sumOf { it.grandTotal }
    }
    val monthExpense = remember(expenses) {
        expenses.filter { Formatters.isSameMonth(it.timestamp) }.sumOf { it.amount }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentScreen is Screen.Home || currentScreen is Screen.Parties,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(292.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(KhataHeaderBrush)
                        .padding(horizontal = 20.dp, vertical = 28.dp)
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White)
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.img_app_icon_fg),
                                    contentDescription = "Digital Khata logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = activeBusiness?.name ?: "My Business",
                                    style = MaterialTheme.typography.titleMedium.copy(color = Color.White, fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = "Digital Khata · Offline",
                                    style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.85f))
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                DrawerNavRow("Home Hub", Icons.Filled.Home, currentScreen is Screen.Home) {
                    scope.launch { drawerState.close() }
                    viewModel.goHome()
                }
                DrawerNavRow("Party Ledger", Icons.Filled.Group, currentScreen is Screen.Parties) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.Parties(0))
                }
                DrawerNavRow("Cash Book", Icons.Filled.AccountBalanceWallet, currentScreen is Screen.CashBook) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.CashBook)
                }
                DrawerNavRow("Stock Book", Icons.Filled.Inventory2, currentScreen is Screen.StockBook) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.StockBook)
                }
                DrawerNavRow("Bill Book", Icons.Filled.ReceiptLong, currentScreen is Screen.BillBook) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.BillBook)
                }
                DrawerNavRow("Staff Book", Icons.Filled.Badge, currentScreen is Screen.StaffBook) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.StaffBook)
                }
                DrawerNavRow("Expense Book", Icons.Filled.Payments, currentScreen is Screen.ExpenseBook) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.ExpenseBook)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                DrawerNavRow("Business Card", Icons.Filled.ContactPage, currentScreen is Screen.BusinessCard) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.BusinessCard)
                }
                DrawerNavRow("My Payment Accounts", Icons.Filled.AccountBalance, false) {
                    scope.launch { drawerState.close() }
                    showOwnAccountsSheet = true
                }
                DrawerNavRow("Reports & PDF", Icons.Filled.Analytics, currentScreen is Screen.Reports) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.Reports)
                }
                DrawerNavRow("Recycle Bin (${recycleItems.size})", Icons.Filled.DeleteOutline, currentScreen is Screen.RecycleBin) {
                    scope.launch { drawerState.close() }
                    viewModel.navigate(Screen.RecycleBin)
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.khataColors.divider)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 6.dp)
                        .clickable { viewModel.toggleDarkMode() }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isDarkMode) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = "Dark mode",
                        tint = if (isDarkMode) MaterialTheme.khataColors.brandAccent else MaterialTheme.khataColors.textSecondary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Dark Mode",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = isDarkMode,
                        onCheckedChange = { viewModel.toggleDarkMode() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = MaterialTheme.khataColors.brandFill
                        )
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    ) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = {
                        (slideInHorizontally { it / 6 } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it / 6 } + fadeOut())
                    },
                    label = "screen_transition"
                ) { screen ->
                    when (screen) {
                        is Screen.Home -> HomeScreen(
                            activeBusiness = activeBusiness,
                            parties = partiesWithBalance,
                            cashInHand = cashInHand,
                            stockItems = stockItems,
                            monthSales = monthSales,
                            monthExpense = monthExpense,
                            ownAccountsCount = ownPaymentAccounts.size,
                            isDarkMode = isDarkMode,
                            onToggleDarkMode = viewModel::toggleDarkMode,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenBusinessSwitcher = { showBusinessSwitcher = true },
                            onOpenMyPaymentAccounts = { showOwnAccountsSheet = true },
                            onNavigate = viewModel::navigate
                        )
                        is Screen.Parties -> PartiesScreen(
                            initialTab = screen.initialTab,
                            activeBusiness = activeBusiness,
                            parties = partiesWithBalance,
                            hideBalance = hideBalance,
                            onToggleHideBalance = viewModel::toggleHideBalance,
                            onOpenDrawer = { scope.launch { drawerState.open() } },
                            onOpenBusinessSwitcher = { showBusinessSwitcher = true },
                            onNavigate = viewModel::navigate,
                            onAddParty = viewModel::addParty,
                            onRequestPayment = viewModel::requestCombinedPaymentBill,
                            onBack = viewModel::popBack
                        )
                        is Screen.PartyDetail -> {
                            val party = partiesRaw.firstOrNull { it.id == screen.partyId }
                            val partyAccounts = remember(allPaymentAccounts, screen.partyId) {
                                allPaymentAccounts.filter { it.partyId == screen.partyId }
                            }
                            PartyDetailScreen(
                                party = party,
                                activeBusiness = activeBusiness,
                                stockItems = stockItems,
                                allIngredients = allIngredients,
                                partyPaymentAccounts = partyAccounts,
                                ownPaymentAccounts = ownPaymentAccounts,
                                bills = bills,
                                paidBillIds = paidBillIds,
                                reopenYouGaveSheet = pendingYouGavePartyId == screen.partyId,
                                onConsumedReopenSheet = viewModel::consumePendingYouGaveParty,
                                transactionsFlow = viewModel.transactionsForParty(screen.partyId),
                                onBack = viewModel::popBack,
                                onOpenBill = { billId -> viewModel.navigate(Screen.BillPreview(billId)) },
                                onCreateNewItem = {
                                    viewModel.navigate(Screen.AddItem(itemId = null, returnToYouGavePartyId = screen.partyId))
                                },
                                onAddItemizedSale = { customerName, total, note, deductions, deduct, billItems, createBill, paymentAccount ->
                                    viewModel.addItemizedGaveTransaction(
                                        partyId = screen.partyId,
                                        customerName = customerName,
                                        totalAmount = total,
                                        note = note,
                                        deductions = deductions,
                                        deductFromStock = deduct,
                                        billItems = billItems,
                                        createBill = createBill,
                                        paymentAccount = paymentAccount
                                    )
                                },
                                onAddItemizedPurchase = { supplierName, total, note, additions, addToStock, billItems, createBill ->
                                    viewModel.addSupplierPurchaseTransaction(
                                        partyId = screen.partyId,
                                        supplierName = supplierName,
                                        totalAmount = total,
                                        note = note,
                                        additions = additions,
                                        addToStock = addToStock,
                                        billItems = billItems,
                                        createBill = createBill
                                    )
                                },
                                onAddPaymentAccount = viewModel::addPaymentAccount,
                                onUpdatePaymentAccount = viewModel::updatePaymentAccount,
                                onDeletePaymentAccount = viewModel::deletePaymentAccount,
                                onShowMessage = viewModel::showMessage,
                                onAddTransaction = { amt, type, note ->
                                    viewModel.addPartyTransaction(screen.partyId, amt, type, note)
                                },
                                onUpdateTransaction = viewModel::updatePartyTransaction,
                                onDeleteTransaction = viewModel::deletePartyTransaction,
                                onUpdateParty = viewModel::updateParty,
                                onDeleteParty = viewModel::deleteParty
                            )
                        }
                        is Screen.CashBook -> CashBookScreen(
                            activeBusiness = activeBusiness,
                            entries = cashEntries,
                            onBack = viewModel::popBack,
                            onAddEntry = viewModel::addCashEntry,
                            onUpdateEntry = viewModel::updateCashEntry,
                            onDeleteEntry = viewModel::deleteCashEntry
                        )
                        is Screen.StockBook -> StockBookScreen(
                            activeBusiness = activeBusiness,
                            items = stockItems,
                            allIngredients = allIngredients,
                            movements = stockMovements,
                            onBack = viewModel::popBack,
                            onItemClick = { id -> viewModel.navigate(Screen.StockDetail(id)) },
                            onAddItemClick = { viewModel.navigate(Screen.AddItem(itemId = null)) }
                        )
                        is Screen.StockDetail -> {
                            val item = stockItems.firstOrNull { it.id == screen.itemId }
                            StockDetailScreen(
                                item = item,
                                allItems = stockItems,
                                allIngredients = allIngredients,
                                movementsFlow = viewModel.movementsForStockItem(screen.itemId),
                                onBack = viewModel::popBack,
                                onEditClick = { id -> viewModel.navigate(Screen.AddItem(itemId = id)) },
                                onOpenIngredient = { id -> viewModel.navigate(Screen.StockDetail(id)) },
                                onRecordMovement = viewModel::recordStockMovement,
                                onDeleteItem = viewModel::deleteStockItem
                            )
                        }
                        is Screen.AddItem -> {
                            val existing = screen.itemId?.let { id -> stockItems.firstOrNull { it.id == id } }
                            val existingIngredients = remember(existing?.id, allIngredients) {
                                existing?.let { e -> allIngredients.filter { it.parentItemId == e.id } }.orEmpty()
                            }
                            AddItemScreen(
                                existingItem = existing,
                                allStockItems = stockItems,
                                existingIngredients = existingIngredients,
                                customUnits = customUnits,
                                onAddCustomUnit = viewModel::addCustomUnit,
                                onRenameUnit = viewModel::renameUnit,
                                onDeleteUnit = viewModel::deleteUnit,
                                onBack = viewModel::popBack,
                                onSave = { name, category, unit, salePrice, barcode, purchasePrice, lowStock, openingQty, photoPath, ingredients ->
                                    if (existing == null) {
                                        viewModel.addStockItem(
                                            name = name,
                                            unit = unit,
                                            qty = openingQty,
                                            purchasePrice = purchasePrice,
                                            salePrice = salePrice,
                                            lowStock = lowStock,
                                            category = category,
                                            barcode = barcode,
                                            photoPath = photoPath,
                                            ingredients = ingredients,
                                            reopenYouGavePartyId = screen.returnToYouGavePartyId
                                        )
                                    } else {
                                        viewModel.updateStockItem(
                                            existing.copy(
                                                name = name,
                                                category = category,
                                                unit = unit,
                                                salePrice = salePrice,
                                                barcode = barcode,
                                                purchasePrice = purchasePrice,
                                                lowStockThreshold = lowStock,
                                                quantity = if (ingredients.isNotEmpty()) 0.0 else openingQty,
                                                photoPath = photoPath
                                            ),
                                            ingredients = ingredients,
                                            popAfterSave = true
                                        )
                                    }
                                }
                            )
                        }
                        is Screen.BillBook -> BillBookScreen(
                            activeBusiness = activeBusiness,
                            bills = bills,
                            paidBillIds = paidBillIds,
                            onBack = viewModel::popBack,
                            onCreateBill = { viewModel.navigate(Screen.BillEditor(null)) },
                            onOpenBill = { id -> viewModel.navigate(Screen.BillPreview(id)) }
                        )
                        is Screen.BillEditor -> {
                            val existing = screen.billId?.let { id -> bills.firstOrNull { it.id == id } }
                            BillEditorScreen(
                                existingBill = existing,
                                parties = partiesRaw,
                                ownPaymentAccounts = ownPaymentAccounts,
                                onAddOwnPaymentAccount = { bank, holder, number ->
                                    viewModel.addPaymentAccount(null, bank, holder, number)
                                },
                                loadItems = viewModel::loadBillItemsOnce,
                                onBack = viewModel::popBack,
                                onSave = viewModel::saveBill
                            )
                        }
                        is Screen.BillPreview -> {
                            val bill = bills.firstOrNull { it.id == screen.billId }
                            val supplierAccounts = remember(allPaymentAccounts, bill?.partyId) {
                                bill?.partyId?.let { pid -> allPaymentAccounts.filter { it.partyId == pid } }.orEmpty()
                            }
                            val pendingBillAmount = remember(bill, partiesRaw, allPartyTransactions, bills) {
                                if (bill == null || bill.partyId == null) 0.0
                                else {
                                    val party = partiesRaw.firstOrNull { it.id == bill.partyId }
                                    val partyTxs = allPartyTransactions.filter { it.partyId == bill.partyId }
                                    val partyBills = bills.filter { it.partyId == bill.partyId }
                                    BillPaymentStatusHelper.computePendingAmountForBill(bill, party, partyTxs, partyBills)
                                }
                            }
                            val isSupplierParty = remember(bill, partiesRaw) {
                                bill?.partyId?.let { pid -> partiesRaw.firstOrNull { it.id == pid }?.type == PartyType.SUPPLIER } ?: false
                            }
                            BillPreviewScreen(
                                bill = bill,
                                activeBusiness = activeBusiness,
                                itemsFlow = viewModel.itemsForBill(screen.billId),
                                isPaid = screen.billId in paidBillIds,
                                isSupplierParty = isSupplierParty,
                                pendingAmount = pendingBillAmount,
                                supplierPaymentAccounts = supplierAccounts,
                                ownPaymentAccounts = ownPaymentAccounts,
                                onAddPaymentAccount = viewModel::addPaymentAccount,
                                onUpdatePaymentAccount = viewModel::updatePaymentAccount,
                                onDeletePaymentAccount = viewModel::deletePaymentAccount,
                                onUpdateBillPaymentAccount = viewModel::updateBillPaymentAccount,
                                onMarkAsPaid = viewModel::markBillAsPaid,
                                onBack = viewModel::popBack,
                                onEdit = { id -> viewModel.navigate(Screen.BillEditor(id)) },
                                onDelete = viewModel::deleteBill,
                                onShowMessage = viewModel::showMessage
                            )
                        }
                        is Screen.StaffBook -> StaffBookScreen(
                            staffList = staffList,
                            allAttendance = allAttendance,
                            salaryPayments = salaryPayments,
                            onBack = viewModel::popBack,
                            onAddStaff = viewModel::addStaff,
                            onUpdateStaff = viewModel::updateStaff,
                            onMarkAttendance = viewModel::markAttendance,
                            onClearAttendance = viewModel::clearAttendance,
                            onPaySalary = viewModel::paySalary,
                            onDeleteStaff = viewModel::deleteStaff
                        )
                        is Screen.ExpenseBook -> ExpenseBookScreen(
                            activeBusiness = activeBusiness,
                            expenses = expenses,
                            onBack = viewModel::popBack,
                            onAddExpense = viewModel::addExpense,
                            onUpdateExpense = viewModel::updateExpense,
                            onDeleteExpense = viewModel::deleteExpense
                        )
                        is Screen.BusinessCard -> BusinessCardScreen(
                            businesses = businesses,
                            activeBusiness = activeBusiness,
                            onBack = viewModel::popBack,
                            onSwitchBusiness = viewModel::switchBusiness,
                            onAddBusiness = viewModel::addBusiness,
                            onUpdateBusiness = viewModel::updateBusiness,
                            onDeleteBusiness = viewModel::deleteBusiness
                        )
                        is Screen.RecycleBin -> RecycleBinScreen(
                            items = recycleItems,
                            onBack = viewModel::popBack,
                            onRestore = viewModel::restoreRecycleItem,
                            onDeleteForever = viewModel::deleteRecycleItemForever,
                            onEmptyBin = viewModel::emptyRecycleBin
                        )
                        is Screen.Reports -> ReportsScreen(
                            activeBusiness = activeBusiness,
                            parties = partiesWithBalance,
                            cashEntries = cashEntries,
                            stockItems = stockItems,
                            bills = bills,
                            paidBillIds = paidBillIds,
                            staffList = staffList,
                            allAttendance = allAttendance,
                            expenses = expenses,
                            onBack = viewModel::popBack
                        )
                    }
                }
            }
        }
    }

    if (showBusinessSwitcher) {
        AlertDialog(
            onDismissRequest = { showBusinessSwitcher = false },
            title = { Text("Switch Business", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    businesses.forEach { biz ->
                        val active = biz.id == activeBusiness?.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) MaterialTheme.khataColors.brandTint else Color.Transparent)
                                .clickable {
                                    viewModel.switchBusiness(biz.id)
                                    showBusinessSwitcher = false
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Storefront, contentDescription = null, tint = MaterialTheme.khataColors.brandAccent)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(biz.name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(biz.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.khataColors.textSecondary)
                            }
                            if (active) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Active", tint = KhataGreenBright)
                            }
                        }
                    }
                    HorizontalDivider()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                showBusinessSwitcher = false
                                showAddBusinessDialog = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, tint = MaterialTheme.khataColors.brandAccent)
                        Spacer(Modifier.width(10.dp))
                        Text("Create New Business", color = MaterialTheme.khataColors.brandAccent, fontWeight = FontWeight.Bold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showBusinessSwitcher = false
                    viewModel.navigate(Screen.BusinessCard)
                }) { Text("Business Cards") }
            },
            dismissButton = {
                TextButton(onClick = { showBusinessSwitcher = false }) { Text("Close") }
            }
        )
    }

    if (showAddBusinessDialog) {
        BusinessFormDialog(
            title = "New Business",
            onDismiss = { showAddBusinessDialog = false },
            onSave = { name, owner, phone, addr, cat ->
                viewModel.addBusiness(name, owner, phone, addr, cat)
                showAddBusinessDialog = false
            }
        )
    }

    if (showOwnAccountsSheet) {
        ManagePaymentAccountsSheet(
            title = "My Payment Accounts",
            subtitle = "Choose from these accounts on customer bills",
            accounts = ownPaymentAccounts,
            allowEditDelete = true,
            onAddAccount = { bank, holder, number ->
                viewModel.addPaymentAccount(null, bank, holder, number)
            },
            onUpdateAccount = viewModel::updatePaymentAccount,
            onDeleteAccount = viewModel::deletePaymentAccount,
            onCopied = viewModel::showMessage,
            onDismiss = { showOwnAccountsSheet = false }
        )
    }
}

@Composable
private fun DrawerNavRow(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    NavigationDrawerItem(
        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
        icon = { Icon(icon, contentDescription = null) },
        selected = selected,
        onClick = onClick,
        colors = NavigationDrawerItemDefaults.colors(
            selectedContainerColor = MaterialTheme.khataColors.brandTint,
            selectedIconColor = MaterialTheme.khataColors.brandAccent,
            selectedTextColor = MaterialTheme.khataColors.brandAccent
        ),
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp)
    )
}
