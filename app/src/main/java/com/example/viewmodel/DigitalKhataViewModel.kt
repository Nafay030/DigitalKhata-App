package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.AttendanceEntity
import com.example.data.AttendanceStatus
import com.example.data.BillEntity
import com.example.data.BillItemEntity
import com.example.data.BillPaymentStatusHelper
import com.example.data.BusinessEntity
import com.example.data.displayCode
import com.example.data.CashEntryEntity
import com.example.data.CustomUnitEntity
import com.example.data.ExpenseEntity
import com.example.data.ItemIngredientEntity
import com.example.data.KhataRepository
import com.example.data.PartyEntity
import com.example.data.PartyTransactionEntity
import com.example.data.PartyTxType
import com.example.data.PartyType
import com.example.data.PaymentAccountEntity
import com.example.data.SalaryPaymentEntity
import com.example.data.StaffEntity
import com.example.data.StockDefaults
import com.example.data.StockItemEntity
import com.example.data.StockMovementEntity
import com.example.util.Formatters
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Home : Screen
    data class Parties(val initialTab: Int = 0) : Screen // 0=Customers, 1=Suppliers, 2=Banks, 3=All
    data class PartyDetail(val partyId: Long) : Screen
    data object CashBook : Screen
    data object StockBook : Screen
    data class StockDetail(val itemId: Long) : Screen
    data class AddItem(val itemId: Long? = null, val returnToYouGavePartyId: Long? = null) : Screen
    data object BillBook : Screen
    data class BillEditor(val billId: Long? = null) : Screen
    data class BillPreview(val billId: Long) : Screen
    data object StaffBook : Screen
    data object ExpenseBook : Screen
    data object BusinessCard : Screen
    data object RecycleBin : Screen
    data object Reports : Screen
}

data class PartyWithBalance(
    val party: PartyEntity,
    val totalGave: Double,
    val totalGot: Double,
    val lastTxTime: Long,
    val totalInThisMonth: Double
) {
    // Customers/Suppliers: positive = You'll Get (red), negative = You'll Give (green)
    val ledgerNet: Double get() = totalGave - totalGot
    // Banks: positive = Bank Balance (green), negative = Overdrawn (red)
    val bankBalance: Double get() = totalGot - totalGave
}

enum class RecycleItemType(val label: String) {
    PARTY("Party"),
    PARTY_TX("Ledger Entry"),
    CASH("Cash Entry"),
    STOCK("Stock Item"),
    BILL("Bill"),
    STAFF("Staff"),
    EXPENSE("Expense")
}

data class RecycleItem(
    val id: Long,
    val type: RecycleItemType,
    val title: String,
    val subtitle: String,
    val amountText: String,
    val deletedAt: Long
)

@OptIn(ExperimentalCoroutinesApi::class)
class DigitalKhataViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = KhataRepository(AppDatabase.getInstance(application))

    private val _backStack = MutableStateFlow<List<Screen>>(listOf(Screen.Home))
    val backStack: StateFlow<List<Screen>> = _backStack.asStateFlow()
    val currentScreen: StateFlow<Screen> = _backStack
        .map { it.lastOrNull() ?: Screen.Home }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Screen.Home)

    private val prefs = application.getSharedPreferences("digital_khata_prefs", Context.MODE_PRIVATE)

    private val _isDarkMode = MutableStateFlow(prefs.getBoolean("dark_mode", false))
    val isDarkMode: StateFlow<Boolean> = _isDarkMode.asStateFlow()

    private val _hideBalance = MutableStateFlow(false)
    val hideBalance: StateFlow<Boolean> = _hideBalance.asStateFlow()

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 1)
    val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

    private val _activeBusinessId = MutableStateFlow<Long?>(null)

    val businesses: StateFlow<List<BusinessEntity>> = repository.businesses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeBusiness: StateFlow<BusinessEntity?> = combine(businesses, _activeBusinessId) { list, id ->
        list.firstOrNull { it.id == id } ?: list.firstOrNull { it.isActive } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val bizIdFlow: Flow<Long> = _activeBusinessId.filterNotNull()

    val partiesRaw: StateFlow<List<PartyEntity>> = bizIdFlow
        .flatMapLatest { repository.getParties(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPartyTransactions: StateFlow<List<PartyTransactionEntity>> = bizIdFlow
        .flatMapLatest { repository.getAllPartyTransactions(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPaymentAccounts: StateFlow<List<PaymentAccountEntity>> = bizIdFlow
        .flatMapLatest { repository.getAllPaymentAccounts(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val ownPaymentAccounts: StateFlow<List<PaymentAccountEntity>> = allPaymentAccounts
        .map { list -> list.filter { it.partyId == null } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val partiesWithBalance: StateFlow<List<PartyWithBalance>> =
        combine(partiesRaw, allPartyTransactions) { parties, txs ->
            val byParty = txs.groupBy { it.partyId }
            parties.map { party ->
                val list = byParty[party.id].orEmpty()
                val gave = list.filter { it.type == PartyTxType.GAVE }.sumOf { it.amount }
                val got = list.filter { it.type == PartyTxType.GOT }.sumOf { it.amount }
                val inMonth = list.filter {
                    it.type == PartyTxType.GOT && Formatters.isSameMonth(it.timestamp)
                }.sumOf { it.amount }
                val latest = list.maxOfOrNull { it.timestamp } ?: party.updatedAt
                PartyWithBalance(party, gave, got, latest, inMonth)
            }.sortedByDescending { it.lastTxTime }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val cashEntries: StateFlow<List<CashEntryEntity>> = bizIdFlow
        .flatMapLatest { repository.getCashEntries(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockItems: StateFlow<List<StockItemEntity>> = bizIdFlow
        .flatMapLatest { repository.getStockItems(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val stockMovements: StateFlow<List<StockMovementEntity>> = bizIdFlow
        .flatMapLatest { repository.getStockMovements(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allIngredients: StateFlow<List<ItemIngredientEntity>> = bizIdFlow
        .flatMapLatest { repository.getAllIngredients(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val customUnitEntities: StateFlow<List<CustomUnitEntity>> = bizIdFlow
        .flatMapLatest { repository.getCustomUnits(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _hiddenDefaultUnits = MutableStateFlow(
        prefs.getStringSet("hidden_default_units", emptySet())?.toSet().orEmpty()
    )
    private val _renamedDefaultUnits = MutableStateFlow(loadRenamedDefaultUnits())

    val customUnits: StateFlow<List<String>> = combine(
        customUnitEntities,
        _hiddenDefaultUnits,
        _renamedDefaultUnits
    ) { customList, hidden, renamed ->
        val defaults = StockDefaults.units
            .filter { it !in hidden }
            .map { renamed[it] ?: it }
        (defaults + customList.map { it.label }).distinct()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StockDefaults.units)

    private fun loadRenamedDefaultUnits(): Map<String, String> {
        val raw = prefs.getString("renamed_default_units", "") ?: ""
        if (raw.isBlank()) return emptyMap()
        return raw.split("\n").mapNotNull { line ->
            val parts = line.split("\t", limit = 2)
            if (parts.size == 2 && parts[0].isNotBlank() && parts[1].isNotBlank()) {
                parts[0] to parts[1]
            } else null
        }.toMap()
    }

    private fun saveRenamedDefaultUnits(map: Map<String, String>) {
        val serialized = map.entries.joinToString("\n") { "${it.key}\t${it.value}" }
        prefs.edit().putString("renamed_default_units", serialized).apply()
        _renamedDefaultUnits.value = map
    }

    private val _pendingYouGavePartyId = MutableStateFlow<Long?>(null)
    val pendingYouGavePartyId: StateFlow<Long?> = _pendingYouGavePartyId.asStateFlow()

    fun consumePendingYouGaveParty() {
        _pendingYouGavePartyId.value = null
    }

    val bills: StateFlow<List<BillEntity>> = bizIdFlow
        .flatMapLatest { repository.getBills(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val paidBillIds: StateFlow<Set<Long>> =
        combine(partiesRaw, allPartyTransactions, bills) { parties, txs, allBills ->
            BillPaymentStatusHelper.computePaidBillIds(parties, txs, allBills)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val staffList: StateFlow<List<StaffEntity>> = bizIdFlow
        .flatMapLatest { repository.getStaff(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allAttendance: StateFlow<List<AttendanceEntity>> = bizIdFlow
        .flatMapLatest { repository.getAllAttendance(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val salaryPayments: StateFlow<List<SalaryPaymentEntity>> = bizIdFlow
        .flatMapLatest { repository.getSalaryPayments(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = bizIdFlow
        .flatMapLatest { repository.getExpenses(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Recycle Bin unified stream
    private val deletedPartiesFlow = bizIdFlow.flatMapLatest { repository.getDeletedParties(it) }
    private val deletedPartyTxsFlow = bizIdFlow.flatMapLatest { repository.getDeletedPartyTransactions(it) }
    private val deletedCashFlow = bizIdFlow.flatMapLatest { repository.getDeletedCashEntries(it) }
    private val deletedStockFlow = bizIdFlow.flatMapLatest { repository.getDeletedStockItems(it) }
    private val deletedBillsFlow = bizIdFlow.flatMapLatest { repository.getDeletedBills(it) }
    private val deletedStaffFlow = bizIdFlow.flatMapLatest { repository.getDeletedStaff(it) }
    private val deletedExpensesFlow = bizIdFlow.flatMapLatest { repository.getDeletedExpenses(it) }

    val recycleItems: StateFlow<List<RecycleItem>> = combine(
        combine(deletedPartiesFlow, deletedPartyTxsFlow, deletedCashFlow) { p, pt, c -> Triple(p, pt, c) },
        combine(deletedStockFlow, deletedBillsFlow, deletedStaffFlow, deletedExpensesFlow) { s, b, st, e ->
            listOf(s, b, st, e)
        }
    ) { (parties, partyTxs, cash), rest ->
        @Suppress("UNCHECKED_CAST")
        val stock = rest[0] as List<StockItemEntity>
        @Suppress("UNCHECKED_CAST")
        val bills = rest[1] as List<BillEntity>
        @Suppress("UNCHECKED_CAST")
        val staff = rest[2] as List<StaffEntity>
        @Suppress("UNCHECKED_CAST")
        val expenses = rest[3] as List<ExpenseEntity>

        val items = mutableListOf<RecycleItem>()
        parties.forEach {
            items.add(
                RecycleItem(
                    id = it.id,
                    type = RecycleItemType.PARTY,
                    title = it.name,
                    subtitle = it.type.lowercase().replaceFirstChar(Char::uppercase),
                    amountText = it.phone.ifBlank { it.accountNumber },
                    deletedAt = it.deletedAt ?: it.updatedAt
                )
            )
        }
        val linkedDeletedTxIds = bills.mapNotNull { it.partyTransactionId }.toSet()
        partyTxs.filterNot { it.id in linkedDeletedTxIds }.forEach {
            items.add(
                RecycleItem(
                    id = it.id,
                    type = RecycleItemType.PARTY_TX,
                    title = if (it.type == PartyTxType.GAVE) "You Gave" else "You Got",
                    subtitle = it.note.ifBlank { "Party transaction" },
                    amountText = Formatters.formatRs(it.amount),
                    deletedAt = it.deletedAt ?: it.timestamp
                )
            )
        }
        cash.forEach {
            items.add(
                RecycleItem(
                    id = it.id,
                    type = RecycleItemType.CASH,
                    title = if (it.type == "IN") "Cash In" else "Cash Out",
                    subtitle = it.note.ifBlank { "Cash Book entry" },
                    amountText = Formatters.formatRs(it.amount),
                    deletedAt = it.deletedAt ?: it.timestamp
                )
            )
        }
        stock.forEach {
            items.add(
                RecycleItem(
                    id = it.id,
                    type = RecycleItemType.STOCK,
                    title = it.name,
                    subtitle = "Stock Item (${it.unit})",
                    amountText = Formatters.formatQty(it.quantity),
                    deletedAt = it.deletedAt ?: it.updatedAt
                )
            )
        }
        bills.forEach {
            items.add(
                RecycleItem(
                    id = it.id,
                    type = RecycleItemType.BILL,
                    title = it.displayCode(),
                    subtitle = it.customerName.ifBlank { "Walk-in Customer" },
                    amountText = Formatters.formatRs(it.grandTotal),
                    deletedAt = it.deletedAt ?: it.timestamp
                )
            )
        }
        staff.forEach {
            items.add(
                RecycleItem(
                    id = it.id,
                    type = RecycleItemType.STAFF,
                    title = it.name,
                    subtitle = it.role,
                    amountText = Formatters.formatRs(it.monthlySalary),
                    deletedAt = it.deletedAt ?: it.createdAt
                )
            )
        }
        expenses.forEach {
            items.add(
                RecycleItem(
                    id = it.id,
                    type = RecycleItemType.EXPENSE,
                    title = it.title,
                    subtitle = it.category,
                    amountText = Formatters.formatRs(it.amount),
                    deletedAt = it.deletedAt ?: it.timestamp
                )
            )
        }
        items.sortedByDescending { it.deletedAt }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            val activeId = repository.ensureDefaultBusiness()
            _activeBusinessId.value = activeId
        }
    }

    // Navigation
    fun navigate(screen: Screen) {
        val current = _backStack.value
        if (current.lastOrNull() == screen) return
        _backStack.value = current + screen
    }

    fun navigateReplaceTop(screen: Screen) {
        val current = _backStack.value
        _backStack.value = if (current.size <= 1) listOf(screen) else current.dropLast(1) + screen
    }

    fun popBack() {
        val current = _backStack.value
        if (current.size > 1) {
            _backStack.value = current.dropLast(1)
        }
    }

    fun goHome() {
        _backStack.value = listOf(Screen.Home)
    }

    fun toggleHideBalance() {
        _hideBalance.value = !_hideBalance.value
    }

    fun toggleDarkMode() {
        val next = !_isDarkMode.value
        _isDarkMode.value = next
        prefs.edit().putBoolean("dark_mode", next).apply()
    }

    fun showMessage(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun toast(message: String) {
        _toastEvents.tryEmit(message)
    }

    private fun requireBizId(): Long? = _activeBusinessId.value ?: activeBusiness.value?.id

    // Business Management
    fun switchBusiness(id: Long) {
        viewModelScope.launch {
            repository.switchBusiness(id)
            _activeBusinessId.value = id
            toast("Switched business")
        }
    }

    fun addBusiness(name: String, owner: String, phone: String, address: String, category: String) {
        viewModelScope.launch {
            val id = repository.addBusiness(
                BusinessEntity(
                    name = name.trim(),
                    ownerName = owner.trim(),
                    phone = phone.trim(),
                    address = address.trim(),
                    category = category.trim().ifBlank { "Retailer" },
                    cardTemplate = 0,
                    isActive = true
                )
            )
            _activeBusinessId.value = id
            toast("Business added")
        }
    }

    fun updateBusiness(business: BusinessEntity) {
        viewModelScope.launch {
            repository.updateBusiness(business)
            toast("Business updated")
        }
    }

    fun deleteBusiness(business: BusinessEntity) {
        viewModelScope.launch {
            repository.deleteBusiness(business)
            val newId = repository.ensureDefaultBusiness()
            _activeBusinessId.value = newId
            toast("Business removed")
        }
    }

    // Parties
    fun transactionsForParty(partyId: Long): Flow<List<PartyTransactionEntity>> =
        repository.getTransactionsForParty(partyId)

    fun addParty(
        name: String,
        phone: String,
        accountNumber: String,
        type: String,
        paymentAccounts: List<PaymentAccountEntity> = emptyList()
    ) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            val partyId = repository.addParty(
                party = PartyEntity(
                    businessId = bizId,
                    name = name.trim(),
                    phone = phone.trim(),
                    accountNumber = accountNumber.trim(),
                    type = type
                ),
                paymentAccounts = paymentAccounts
            )
            toast(
                when (type) {
                    PartyType.SUPPLIER -> "Supplier added"
                    PartyType.BANK -> "Bank account added"
                    else -> "Customer added"
                }
            )
            navigate(Screen.PartyDetail(partyId))
        }
    }

    fun addPaymentAccount(
        partyId: Long?,
        bankName: String,
        accountHolderName: String,
        accountNumber: String
    ) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            repository.addPaymentAccount(
                PaymentAccountEntity(
                    businessId = bizId,
                    partyId = partyId,
                    bankName = bankName.trim(),
                    accountHolderName = accountHolderName.trim(),
                    accountNumber = accountNumber.trim()
                )
            )
            toast("Payment account saved")
        }
    }

    fun updatePaymentAccount(account: PaymentAccountEntity) {
        viewModelScope.launch {
            repository.updatePaymentAccount(account)
            toast("Payment account updated")
        }
    }

    fun deletePaymentAccount(account: PaymentAccountEntity) {
        viewModelScope.launch {
            repository.deletePaymentAccount(account)
            toast("Payment account removed")
        }
    }

    fun updateParty(party: PartyEntity) {
        viewModelScope.launch {
            repository.updateParty(party)
            toast("Party updated")
        }
    }

    fun deleteParty(partyId: Long) {
        viewModelScope.launch {
            repository.softDeleteParty(partyId)
            toast("Moved to Recycle Bin")
            if (currentScreen.value is Screen.PartyDetail) popBack()
        }
    }

    fun addPartyTransaction(partyId: Long, amount: Double, type: String, note: String, timestamp: Long = System.currentTimeMillis()) {
        val bizId = requireBizId() ?: return
        val partyType = partiesRaw.value.firstOrNull { it.id == partyId }?.type
        viewModelScope.launch {
            repository.addPartyTransaction(
                PartyTransactionEntity(
                    businessId = bizId,
                    partyId = partyId,
                    amount = amount,
                    type = type,
                    note = note.trim(),
                    timestamp = timestamp
                )
            )
            toast(
                when {
                    partyType == PartyType.CUSTOMER && type == PartyTxType.GOT -> "Payment saved & added to Cash Book"
                    partyType == PartyType.SUPPLIER && type == PartyTxType.GAVE -> "Payment saved & deducted from Cash Book"
                    else -> "Entry saved"
                }
            )
        }
    }

    fun updatePartyTransaction(tx: PartyTransactionEntity) {
        viewModelScope.launch {
            repository.updatePartyTransaction(tx)
            toast("Entry updated")
        }
    }

    fun deletePartyTransaction(txId: Long) {
        viewModelScope.launch {
            repository.softDeletePartyTransaction(txId)
            toast("Entry moved to Recycle Bin")
        }
    }

    // Cash Book
    fun addCashEntry(amount: Double, type: String, note: String, timestamp: Long = System.currentTimeMillis()) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            repository.addCashEntry(
                CashEntryEntity(
                    businessId = bizId,
                    amount = amount,
                    type = type,
                    note = note.trim(),
                    timestamp = timestamp
                )
            )
            toast(if (type == "IN") "Cash In saved" else "Cash Out saved")
        }
    }

    fun updateCashEntry(entry: CashEntryEntity) {
        viewModelScope.launch {
            repository.updateCashEntry(entry)
            toast("Cash entry updated")
        }
    }

    fun deleteCashEntry(id: Long) {
        viewModelScope.launch {
            repository.softDeleteCashEntry(id)
            toast("Moved to Recycle Bin")
        }
    }

    fun addItemizedGaveTransaction(
        partyId: Long,
        customerName: String,
        totalAmount: Double,
        note: String,
        deductions: List<Triple<StockItemEntity, Double, Double>>,
        deductFromStock: Boolean,
        billItems: List<BillItemEntity>,
        createBill: Boolean,
        paymentAccount: PaymentAccountEntity? = null
    ) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            val createdBillId = repository.recordItemizedGaveTransaction(
                businessId = bizId,
                partyId = partyId,
                customerName = customerName,
                totalAmount = totalAmount,
                note = note,
                deductions = deductions,
                deductFromStock = deductFromStock,
                billItems = billItems,
                createBill = createBill,
                paymentAccount = paymentAccount
            )
            toast(
                when {
                    createdBillId != null && deductFromStock && deductions.isNotEmpty() -> "Bill created, ledger & stock updated"
                    createdBillId != null -> "Bill created & ledger updated"
                    deductFromStock && deductions.isNotEmpty() -> "Entry saved & stock updated"
                    else -> "Entry saved"
                }
            )
            if (createdBillId != null) {
                navigate(Screen.BillPreview(createdBillId))
            }
        }
    }

    fun addSupplierPurchaseTransaction(
        partyId: Long,
        supplierName: String,
        totalAmount: Double,
        note: String,
        additions: List<Triple<StockItemEntity, Double, Double>>,
        addToStock: Boolean,
        billItems: List<BillItemEntity>,
        createBill: Boolean
    ) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            val createdBillId = repository.recordSupplierPurchaseTransaction(
                businessId = bizId,
                partyId = partyId,
                supplierName = supplierName,
                totalAmount = totalAmount,
                note = note,
                additions = additions,
                addToStock = addToStock,
                billItems = billItems,
                createBill = createBill
            )
            toast(
                when {
                    createdBillId != null && addToStock && additions.isNotEmpty() -> "Purchase bill created, ledger & stock added"
                    createdBillId != null -> "Purchase bill created & ledger updated"
                    addToStock && additions.isNotEmpty() -> "Entry saved & stock added"
                    else -> "Entry saved"
                }
            )
            if (createdBillId != null) {
                navigate(Screen.BillPreview(createdBillId))
            }
        }
    }

    fun addCustomUnit(label: String) {
        val bizId = requireBizId() ?: return
        val clean = label.trim()
        if (clean.isBlank()) return
        viewModelScope.launch {
            // If it was a previously hidden default unit, simply unhide it
            if (clean in _hiddenDefaultUnits.value) {
                val updated = _hiddenDefaultUnits.value - clean
                prefs.edit().putStringSet("hidden_default_units", updated).apply()
                _hiddenDefaultUnits.value = updated
            } else {
                repository.addCustomUnit(bizId, clean)
            }
            toast("Unit \"$clean\" added")
        }
    }

    fun renameUnit(oldLabel: String, newLabel: String) {
        val bizId = requireBizId() ?: return
        val cleanNew = newLabel.trim()
        if (cleanNew.isBlank() || cleanNew == oldLabel) return
        viewModelScope.launch {
            val customMatch = customUnitEntities.value.firstOrNull { it.label == oldLabel }
            if (customMatch != null) {
                repository.updateCustomUnit(customMatch.copy(label = cleanNew), oldLabel)
            } else {
                val renamedMap = _renamedDefaultUnits.value.toMutableMap()
                val originalKey = renamedMap.entries.firstOrNull { it.value == oldLabel }?.key
                    ?: StockDefaults.units.firstOrNull { it == oldLabel }
                if (originalKey != null) {
                    renamedMap[originalKey] = cleanNew
                    saveRenamedDefaultUnits(renamedMap)
                }
                repository.renameUnitInStockItems(bizId, oldLabel, cleanNew)
            }
            toast("Unit renamed to \"$cleanNew\"")
        }
    }

    fun deleteUnit(label: String) {
        viewModelScope.launch {
            val customMatch = customUnitEntities.value.firstOrNull { it.label == label }
            if (customMatch != null) {
                repository.deleteCustomUnit(customMatch)
            } else {
                val renamedMap = _renamedDefaultUnits.value.toMutableMap()
                val originalKey = renamedMap.entries.firstOrNull { it.value == label }?.key
                    ?: StockDefaults.units.firstOrNull { it == label }
                if (originalKey != null) {
                    val updatedHidden = _hiddenDefaultUnits.value + originalKey
                    prefs.edit().putStringSet("hidden_default_units", updatedHidden).apply()
                    _hiddenDefaultUnits.value = updatedHidden
                    if (renamedMap.remove(originalKey) != null) {
                        saveRenamedDefaultUnits(renamedMap)
                    }
                }
            }
            toast("Unit deleted")
        }
    }

    fun requestCombinedPaymentBill(partyId: Long, customerName: String) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            val billId = repository.createCombinedPaymentRequestBill(bizId, partyId, customerName)
            if (billId != null) {
                toast("Combined unpaid bill ready")
                navigate(Screen.BillPreview(billId))
            } else {
                toast("No unpaid balance found")
            }
        }
    }

    fun markBillAsPaid(bill: BillEntity) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            val paidAmt = repository.markBillAsPaid(bizId, bill)
            if (paidAmt != null) {
                toast("${bill.displayCode()} marked paid (${Formatters.formatRs(paidAmt)}) · Cash Book updated")
            } else {
                toast("This bill is already paid")
            }
        }
    }

    // Stock Book
    fun movementsForStockItem(itemId: Long): Flow<List<StockMovementEntity>> =
        repository.getStockMovementsForItem(itemId)

    fun addStockItem(
        name: String,
        unit: String,
        qty: Double,
        purchasePrice: Double,
        salePrice: Double,
        lowStock: Double,
        category: String = "",
        barcode: String = "",
        photoPath: String = "",
        ingredients: List<Pair<Long, Double>> = emptyList(),
        reopenYouGavePartyId: Long? = null
    ) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            repository.addStockItem(
                item = StockItemEntity(
                    businessId = bizId,
                    name = name.trim(),
                    unit = unit.trim().ifBlank { "Pieces (pcs)" },
                    quantity = if (ingredients.isNotEmpty()) 0.0 else qty,
                    purchasePrice = purchasePrice,
                    salePrice = salePrice,
                    lowStockThreshold = lowStock,
                    category = category.trim(),
                    barcode = barcode.trim(),
                    photoPath = photoPath
                ),
                ingredients = ingredients
            )
            toast("Item saved for quick select")
            if (reopenYouGavePartyId != null) {
                _pendingYouGavePartyId.value = reopenYouGavePartyId
            }
            if (currentScreen.value is Screen.AddItem) {
                popBack()
            }
        }
    }

    fun updateStockItem(
        item: StockItemEntity,
        ingredients: List<Pair<Long, Double>>? = null,
        popAfterSave: Boolean = false
    ) {
        viewModelScope.launch {
            repository.updateStockItem(item, ingredients)
            toast("Item updated")
            if (popAfterSave && currentScreen.value is Screen.AddItem) {
                popBack()
            }
        }
    }

    fun recordStockMovement(item: StockItemEntity, type: String, qty: Double, unitPrice: Double, note: String) {
        viewModelScope.launch {
            repository.recordStockMovement(item, type, qty, unitPrice, note.trim())
            toast(if (type == "IN") "Stock added" else "Stock removed")
        }
    }

    fun deleteStockItem(id: Long) {
        viewModelScope.launch {
            repository.softDeleteStockItem(id)
            toast("Moved to Recycle Bin")
            if (currentScreen.value is Screen.StockDetail) popBack()
        }
    }

    // Bill Book
    fun itemsForBill(billId: Long): Flow<List<BillItemEntity>> = repository.getItemsForBill(billId)

    suspend fun loadBillItemsOnce(billId: Long): List<BillItemEntity> = repository.getItemsForBillOnce(billId)

    fun saveBill(
        existingBill: BillEntity?,
        partyId: Long?,
        customerName: String,
        lineItems: List<BillItemEntity>,
        taxPercent: Double,
        discountPercent: Double,
        paymentMode: String,
        notes: String,
        terms: String,
        colorIndex: Int,
        timestamp: Long,
        syncToCashOrParty: Boolean,
        paymentAccount: PaymentAccountEntity? = null
    ) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            val savedId = repository.saveBill(
                businessId = bizId,
                existingBill = existingBill,
                partyId = partyId,
                customerName = customerName.trim(),
                lineItems = lineItems,
                taxPercent = taxPercent,
                discountPercent = discountPercent,
                paymentMode = paymentMode,
                notes = notes.trim(),
                terms = terms.trim(),
                colorIndex = colorIndex,
                timestamp = timestamp,
                syncToCashOrParty = syncToCashOrParty,
                paymentAccount = paymentAccount
            )
            toast(if (existingBill == null) "Bill created" else "Bill updated")
            navigateReplaceTop(Screen.BillPreview(savedId))
        }
    }

    fun updateBillPaymentAccount(bill: BillEntity, account: PaymentAccountEntity?) {
        viewModelScope.launch {
            repository.updateBillPaymentAccount(bill, account)
            toast(if (account == null) "Payment account removed from bill" else "Bill payment account updated")
        }
    }

    fun updateBillColor(bill: BillEntity, colorIndex: Int) {
        viewModelScope.launch {
            repository.updateBillColor(bill, colorIndex)
        }
    }

    fun deleteBill(id: Long) {
        viewModelScope.launch {
            repository.softDeleteBill(id)
            toast("Moved to Recycle Bin")
            if (currentScreen.value is Screen.BillPreview) popBack()
        }
    }

    // Staff Book
    fun addStaff(name: String, role: String, phone: String, salary: Double) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            repository.addStaff(
                StaffEntity(
                    businessId = bizId,
                    name = name.trim(),
                    role = role.trim().ifBlank { "Staff" },
                    phone = phone.trim(),
                    monthlySalary = salary
                )
            )
            toast("Staff member added")
        }
    }

    fun updateStaff(staff: StaffEntity) {
        viewModelScope.launch {
            repository.updateStaff(staff)
            toast("Staff updated")
        }
    }

    fun markAttendance(staffId: Long, status: String = AttendanceStatus.PRESENT, dateKey: String = Formatters.todayDateKey()) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            repository.markAttendance(bizId, staffId, dateKey, status)
        }
    }

    fun clearAttendance(staffId: Long, dateKey: String = Formatters.todayDateKey()) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            repository.clearAttendance(bizId, staffId, dateKey)
        }
    }

    fun paySalary(staff: StaffEntity, amount: Double, note: String, alsoLogExpense: Boolean) {
        viewModelScope.launch {
            repository.paySalary(staff, amount, note.trim(), alsoLogExpense)
            toast("Salary payment recorded")
        }
    }

    fun deleteStaff(id: Long) {
        viewModelScope.launch {
            repository.softDeleteStaff(id)
            toast("Moved to Recycle Bin")
        }
    }

    // Expense Book
    fun addExpense(title: String, category: String, amount: Double, paymentMode: String, note: String, timestamp: Long = System.currentTimeMillis()) {
        val bizId = requireBizId() ?: return
        viewModelScope.launch {
            repository.addExpense(
                ExpenseEntity(
                    businessId = bizId,
                    title = title.trim(),
                    category = category,
                    amount = amount,
                    paymentMode = paymentMode,
                    note = note.trim(),
                    timestamp = timestamp
                )
            )
            toast("Expense saved")
        }
    }

    fun updateExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.updateExpense(expense)
            toast("Expense updated")
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.softDeleteExpense(id)
            toast("Moved to Recycle Bin")
        }
    }

    // Recycle Bin
    fun restoreRecycleItem(item: RecycleItem) {
        viewModelScope.launch {
            when (item.type) {
                RecycleItemType.PARTY -> repository.restoreParty(item.id)
                RecycleItemType.PARTY_TX -> repository.restorePartyTransaction(item.id)
                RecycleItemType.CASH -> repository.restoreCashEntry(item.id)
                RecycleItemType.STOCK -> repository.restoreStockItem(item.id)
                RecycleItemType.BILL -> repository.restoreBill(item.id)
                RecycleItemType.STAFF -> repository.restoreStaff(item.id)
                RecycleItemType.EXPENSE -> repository.restoreExpense(item.id)
            }
            toast("${item.title} restored")
        }
    }

    fun deleteRecycleItemForever(item: RecycleItem) {
        viewModelScope.launch {
            deleteSingleRecycleItemForever(item)
            toast("Permanently deleted")
        }
    }

    fun emptyRecycleBin(items: List<RecycleItem>) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            items.forEach { deleteSingleRecycleItemForever(it) }
            toast(if (items.size == 1) "Deleted 1 item permanently" else "Deleted ${items.size} items permanently")
        }
    }

    private suspend fun deleteSingleRecycleItemForever(item: RecycleItem) {
        when (item.type) {
            RecycleItemType.PARTY -> repository.deletePartyForever(item.id)
            RecycleItemType.PARTY_TX -> repository.deletePartyTransactionForever(item.id)
            RecycleItemType.CASH -> repository.deleteCashEntryForever(item.id)
            RecycleItemType.STOCK -> repository.deleteStockItemForever(item.id)
            RecycleItemType.BILL -> repository.deleteBillForever(item.id)
            RecycleItemType.STAFF -> repository.deleteStaffForever(item.id)
            RecycleItemType.EXPENSE -> repository.deleteExpenseForever(item.id)
        }
    }
}
