package com.example.data

import com.example.util.Formatters
import kotlinx.coroutines.flow.Flow

class KhataRepository(private val db: AppDatabase) {
    private val businessDao = db.businessDao()
    private val partyDao = db.partyDao()
    private val cashDao = db.cashDao()
    private val stockDao = db.stockDao()
    private val billDao = db.billDao()
    private val paymentAccountDao = db.paymentAccountDao()
    private val staffDao = db.staffDao()
    private val expenseDao = db.expenseDao()

    // Businesses
    val businesses: Flow<List<BusinessEntity>> = businessDao.getAllBusinesses()

    suspend fun ensureDefaultBusiness(): Long {
        val existing = businessDao.getAllBusinessesOnce()
        if (existing.isEmpty()) {
            return businessDao.insert(
                BusinessEntity(
                    name = "My Business",
                    ownerName = "",
                    phone = "",
                    address = "",
                    category = "Retailer",
                    cardTemplate = 0,
                    isActive = true
                )
            )
        }
        val active = existing.firstOrNull { it.isActive } ?: existing.first()
        if (!active.isActive) {
            businessDao.clearActive()
            businessDao.setActive(active.id)
        }
        return active.id
    }

    suspend fun addBusiness(business: BusinessEntity): Long {
        businessDao.clearActive()
        return businessDao.insert(business.copy(isActive = true))
    }

    suspend fun updateBusiness(business: BusinessEntity) = businessDao.update(business)

    suspend fun deleteBusiness(business: BusinessEntity) {
        businessDao.delete(business)
        val remaining = businessDao.getAllBusinessesOnce()
        if (remaining.isEmpty()) {
            ensureDefaultBusiness()
        } else if (remaining.none { it.isActive }) {
            businessDao.setActive(remaining.first().id)
        }
    }

    suspend fun switchBusiness(id: Long) {
        businessDao.clearActive()
        businessDao.setActive(id)
    }

    // Parties
    fun getParties(businessId: Long): Flow<List<PartyEntity>> = partyDao.getParties(businessId)
    fun getDeletedParties(businessId: Long): Flow<List<PartyEntity>> = partyDao.getDeletedParties(businessId)
    fun getAllPartyTransactions(businessId: Long): Flow<List<PartyTransactionEntity>> = partyDao.getAllTransactions(businessId)
    fun getTransactionsForParty(partyId: Long): Flow<List<PartyTransactionEntity>> = partyDao.getTransactionsForParty(partyId)
    fun getDeletedPartyTransactions(businessId: Long): Flow<List<PartyTransactionEntity>> = partyDao.getDeletedTransactions(businessId)

    suspend fun addParty(party: PartyEntity, paymentAccounts: List<PaymentAccountEntity> = emptyList()): Long {
        val partyId = partyDao.insert(party)
        if (paymentAccounts.isNotEmpty()) {
            paymentAccountDao.insertAll(
                paymentAccounts.map { it.copy(id = 0, businessId = party.businessId, partyId = partyId) }
            )
        }
        return partyId
    }
    suspend fun updateParty(party: PartyEntity) = partyDao.update(party.copy(updatedAt = System.currentTimeMillis()))
    suspend fun softDeleteParty(id: Long) = partyDao.softDelete(id)
    suspend fun restoreParty(id: Long) = partyDao.restore(id)
    suspend fun deletePartyForever(id: Long) {
        paymentAccountDao.deleteForParty(id)
        cashDao.deleteByPartyId(id)
        partyDao.deleteTransactionsByParty(id)
        partyDao.deleteForever(id)
    }

    // Payment Accounts (partyId == null means business's own receiving accounts)
    fun getAllPaymentAccounts(businessId: Long): Flow<List<PaymentAccountEntity>> =
        paymentAccountDao.getAllAccounts(businessId)

    fun getOwnPaymentAccounts(businessId: Long): Flow<List<PaymentAccountEntity>> =
        paymentAccountDao.getOwnAccounts(businessId)

    fun getPaymentAccountsForParty(partyId: Long): Flow<List<PaymentAccountEntity>> =
        paymentAccountDao.getAccountsForParty(partyId)

    suspend fun addPaymentAccount(account: PaymentAccountEntity): Long =
        paymentAccountDao.insert(account)

    suspend fun updatePaymentAccount(account: PaymentAccountEntity) =
        paymentAccountDao.update(account)

    suspend fun deletePaymentAccount(account: PaymentAccountEntity) =
        paymentAccountDao.delete(account)

    private suspend fun syncCashEntryForPartyTransaction(tx: PartyTransactionEntity, txId: Long) {
        val party = partyDao.getPartyById(tx.partyId)
        val cashMapping: Pair<String, String>? = when {
            party == null || tx.amount <= 0.0 -> null
            party.type == PartyType.CUSTOMER && tx.type == PartyTxType.GOT ->
                CashTxType.IN to ("Received from ${party.name}" + if (tx.note.isNotBlank()) " - ${tx.note}" else "")
            party.type == PartyType.SUPPLIER && tx.type == PartyTxType.GAVE ->
                CashTxType.OUT to ("Paid to ${party.name}" + if (tx.note.isNotBlank()) " - ${tx.note}" else "")
            else -> null
        }
        val existingCash = cashDao.getByPartyTransactionId(txId)
        if (cashMapping != null) {
            val (cashType, cashNote) = cashMapping
            if (existingCash != null) {
                cashDao.update(
                    existingCash.copy(
                        amount = tx.amount,
                        type = cashType,
                        note = cashNote,
                        timestamp = tx.timestamp,
                        isDeleted = tx.isDeleted,
                        deletedAt = tx.deletedAt
                    )
                )
            } else {
                cashDao.insert(
                    CashEntryEntity(
                        businessId = tx.businessId,
                        amount = tx.amount,
                        type = cashType,
                        note = cashNote,
                        timestamp = tx.timestamp,
                        isDeleted = tx.isDeleted,
                        deletedAt = tx.deletedAt,
                        partyTransactionId = txId
                    )
                )
            }
        } else if (existingCash != null) {
            cashDao.deleteByPartyTransactionId(txId)
        }
    }

    private suspend fun findLinkedTransactionForBill(
        bill: BillEntity,
        includeDeleted: Boolean
    ): PartyTransactionEntity? {
        if (bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST) return null
        if (bill.paymentMode == BillPaymentMode.CASH_IN) return null
        bill.partyTransactionId?.let { txId ->
            val direct = partyDao.getTransactionByIdOnce(txId)
            if (direct != null && (includeDeleted || !direct.isDeleted)) return direct
        }
        val partyId = bill.partyId ?: return null
        val candidates = if (includeDeleted) {
            partyDao.getTransactionsForPartyAllOnce(partyId)
        } else {
            partyDao.getTransactionsForPartyOnce(partyId)
        }
        val expectedType = if (bill.paymentMode == BillPaymentMode.PURCHASE) PartyTxType.GOT else PartyTxType.GAVE
        val typed = candidates.filter { it.type == expectedType }
        val billNumRegex = Regex("^Bill\\s*#${bill.billNumber}\\b", RegexOption.IGNORE_CASE)
        return typed.firstOrNull {
            it.timestamp == bill.timestamp && kotlin.math.abs(it.amount - bill.grandTotal) < 0.01
        } ?: typed.firstOrNull {
            billNumRegex.containsMatchIn(it.note.trim())
        } ?: typed.firstOrNull {
            kotlin.math.abs(it.amount - bill.grandTotal) < 0.01 &&
                kotlin.math.abs(it.timestamp - bill.timestamp) <= 60_000L
        } ?: typed.firstOrNull {
            it.timestamp == bill.timestamp
        }
    }

    private suspend fun findLinkedBillForTransaction(
        tx: PartyTransactionEntity,
        includeDeleted: Boolean
    ): BillEntity? {
        billDao.getBillByPartyTransactionIdOnce(tx.id)?.let { direct ->
            if (direct.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                (includeDeleted || !direct.isDeleted)
            ) return direct
        }
        val candidates = (if (includeDeleted) {
            billDao.getBillsForPartyAllOnce(tx.businessId, tx.partyId)
        } else {
            billDao.getBillsForPartyOnce(tx.businessId, tx.partyId)
        }).filter {
            it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                it.paymentMode != BillPaymentMode.CASH_IN &&
                (tx.type == PartyTxType.GOT && it.paymentMode == BillPaymentMode.PURCHASE ||
                    tx.type == PartyTxType.GAVE && it.paymentMode != BillPaymentMode.PURCHASE)
        }
        return candidates.firstOrNull {
            it.timestamp == tx.timestamp && kotlin.math.abs(it.grandTotal - tx.amount) < 0.01
        } ?: candidates.firstOrNull {
            val billNumRegex = Regex("^Bill\\s*#${it.billNumber}\\b", RegexOption.IGNORE_CASE)
            billNumRegex.containsMatchIn(tx.note.trim())
        } ?: candidates.firstOrNull {
            kotlin.math.abs(it.grandTotal - tx.amount) < 0.01 &&
                kotlin.math.abs(it.timestamp - tx.timestamp) <= 60_000L
        }
    }

    suspend fun addPartyTransaction(tx: PartyTransactionEntity): Long {
        val id = partyDao.insertTransaction(tx)
        partyDao.touch(tx.partyId, tx.timestamp)
        syncCashEntryForPartyTransaction(tx, id)
        return id
    }

    suspend fun updatePartyTransaction(tx: PartyTransactionEntity) {
        partyDao.updateTransaction(tx)
        partyDao.touch(tx.partyId)
        syncCashEntryForPartyTransaction(tx, tx.id)
        val linkedBill = findLinkedBillForTransaction(tx, includeDeleted = false)
        if (linkedBill != null) {
            val amountChanged = kotlin.math.abs(linkedBill.grandTotal - tx.amount) > 0.01
            val factor = 1.0 + linkedBill.taxPercent / 100.0 - linkedBill.discountPercent / 100.0
            val newSubtotal = if (amountChanged) {
                if (factor > 0.0001) tx.amount / factor else tx.amount
            } else {
                linkedBill.subtotal
            }
            billDao.updateBill(
                linkedBill.copy(
                    partyId = tx.partyId,
                    partyTransactionId = tx.id,
                    subtotal = newSubtotal,
                    grandTotal = if (amountChanged) tx.amount else linkedBill.grandTotal,
                    timestamp = tx.timestamp
                )
            )
            if (amountChanged) {
                val items = billDao.getItemsForBillOnce(linkedBill.id)
                if (items.size == 1) {
                    val only = items.first()
                    val newRate = if (only.quantity > 0.0) newSubtotal / only.quantity else newSubtotal
                    billDao.deleteItemsForBill(linkedBill.id)
                    billDao.insertBillItems(listOf(only.copy(id = 0, unitPrice = newRate, total = newSubtotal)))
                }
            }
        }
    }

    suspend fun softDeletePartyTransaction(id: Long) {
        val now = System.currentTimeMillis()
        val tx = partyDao.getTransactionByIdOnce(id)
        partyDao.softDeleteTransaction(id, now)
        cashDao.softDeleteByPartyTransactionId(id, now)
        if (tx != null) {
            val linkedBill = findLinkedBillForTransaction(tx, includeDeleted = false)
            if (linkedBill != null) {
                if (linkedBill.partyTransactionId == null) {
                    billDao.setPartyTransactionId(linkedBill.id, tx.id)
                }
                billDao.softDelete(linkedBill.id, now)
            }
        }
    }

    suspend fun restorePartyTransaction(id: Long) {
        val tx = partyDao.getTransactionByIdOnce(id)
        partyDao.restoreTransaction(id)
        cashDao.restoreByPartyTransactionId(id)
        if (tx != null) {
            val linkedBill = findLinkedBillForTransaction(tx, includeDeleted = true)
            if (linkedBill != null) {
                billDao.restore(linkedBill.id)
            }
        }
    }

    suspend fun deletePartyTransactionForever(id: Long) {
        val tx = partyDao.getTransactionByIdOnce(id)
        val linkedBill = tx?.let { findLinkedBillForTransaction(it, includeDeleted = true) }
        partyDao.deleteTransactionForever(id)
        cashDao.deleteByPartyTransactionId(id)
        if (linkedBill != null) {
            billDao.deleteItemsForBill(linkedBill.id)
            billDao.deleteForever(linkedBill.id)
        }
    }

    // Cash Book
    fun getCashEntries(businessId: Long): Flow<List<CashEntryEntity>> = cashDao.getCashEntries(businessId)
    fun getDeletedCashEntries(businessId: Long): Flow<List<CashEntryEntity>> = cashDao.getDeletedCashEntries(businessId)
    suspend fun addCashEntry(entry: CashEntryEntity): Long = cashDao.insert(entry)
    suspend fun updateCashEntry(entry: CashEntryEntity) = cashDao.update(entry)
    suspend fun softDeleteCashEntry(id: Long) = cashDao.softDelete(id)
    suspend fun restoreCashEntry(id: Long) = cashDao.restore(id)
    suspend fun deleteCashEntryForever(id: Long) = cashDao.deleteForever(id)

    // Stock Book
    fun getStockItems(businessId: Long): Flow<List<StockItemEntity>> = stockDao.getItems(businessId)
    fun getDeletedStockItems(businessId: Long): Flow<List<StockItemEntity>> = stockDao.getDeletedItems(businessId)
    fun getStockMovements(businessId: Long): Flow<List<StockMovementEntity>> = stockDao.getMovements(businessId)
    fun getStockMovementsForItem(itemId: Long): Flow<List<StockMovementEntity>> = stockDao.getMovementsForItem(itemId)
    fun getAllIngredients(businessId: Long): Flow<List<ItemIngredientEntity>> = stockDao.getAllIngredients(businessId)

    suspend fun addStockItem(
        item: StockItemEntity,
        ingredients: List<Pair<Long, Double>> = emptyList()
    ): Long {
        val id = stockDao.insertItem(item)
        if (ingredients.isNotEmpty()) {
            stockDao.insertIngredients(
                ingredients
                    .filter { (ingId, qty) -> ingId != id && qty > 0.0 }
                    .map { (ingId, qty) ->
                        ItemIngredientEntity(
                            businessId = item.businessId,
                            parentItemId = id,
                            ingredientItemId = ingId,
                            quantityRequired = qty
                        )
                    }
            )
        } else if (item.quantity > 0) {
            stockDao.insertMovement(
                StockMovementEntity(
                    businessId = item.businessId,
                    itemId = id,
                    type = StockMoveType.IN,
                    quantity = item.quantity,
                    unitPrice = item.purchasePrice,
                    note = "Opening Stock"
                )
            )
        }
        return id
    }

    suspend fun updateStockItem(
        item: StockItemEntity,
        ingredients: List<Pair<Long, Double>>? = null
    ) {
        stockDao.updateItem(item.copy(updatedAt = System.currentTimeMillis()))
        if (ingredients != null) {
            stockDao.deleteIngredientsForItem(item.id)
            val valid = ingredients
                .filter { (ingId, qty) -> ingId != item.id && qty > 0.0 }
                .map { (ingId, qty) ->
                    ItemIngredientEntity(
                        businessId = item.businessId,
                        parentItemId = item.id,
                        ingredientItemId = ingId,
                        quantityRequired = qty
                    )
                }
            if (valid.isNotEmpty()) {
                stockDao.insertIngredients(valid)
            }
        }
    }

    /**
     * Recursively deducts ingredient quantities when a composite item is sold or moved out.
     * Uses an in-memory map of live quantities so shared ingredients across multiple items
     * in the same sale are accurately accumulated and never overwrite each other.
     */
    private suspend fun deductStockRecursively(
        businessId: Long,
        itemId: Long,
        qtyToDeduct: Double,
        unitPriceForLeaf: Double?,
        note: String,
        timestamp: Long,
        ingredientsByParent: Map<Long, List<ItemIngredientEntity>>,
        liveItemCache: MutableMap<Long, StockItemEntity>,
        visited: Set<Long> = emptySet()
    ) {
        if (qtyToDeduct <= 0.0 || itemId in visited) return
        val current = liveItemCache[itemId] ?: stockDao.getItemByIdOnce(itemId)?.also { liveItemCache[itemId] = it } ?: return
        val recipe = ingredientsByParent[itemId].orEmpty().filter { it.quantityRequired > 0.0 && it.ingredientItemId !in visited }

        if (recipe.isNotEmpty()) {
            val nextVisited = visited + itemId
            val reason = "Used for ${formatCompactQty(qtyToDeduct)} ${current.name}"
            recipe.forEach { ing ->
                val need = qtyToDeduct * ing.quantityRequired
                deductStockRecursively(
                    businessId = businessId,
                    itemId = ing.ingredientItemId,
                    qtyToDeduct = need,
                    unitPriceForLeaf = null,
                    note = reason,
                    timestamp = timestamp,
                    ingredientsByParent = ingredientsByParent,
                    liveItemCache = liveItemCache,
                    visited = nextVisited
                )
            }
        } else {
            val updatedQty = (current.quantity - qtyToDeduct).coerceAtLeast(0.0)
            val updatedItem = current.copy(quantity = updatedQty, updatedAt = timestamp)
            liveItemCache[itemId] = updatedItem
            stockDao.updateItem(updatedItem)
            stockDao.insertMovement(
                StockMovementEntity(
                    businessId = businessId,
                    itemId = itemId,
                    type = StockMoveType.OUT,
                    quantity = qtyToDeduct,
                    unitPrice = unitPriceForLeaf ?: current.purchasePrice,
                    note = note,
                    timestamp = timestamp
                )
            )
        }
    }

    private fun formatCompactQty(qty: Double): String {
        return if (qty % 1.0 == 0.0) qty.toLong().toString()
        else String.format(java.util.Locale.US, "%.2f", qty).trimEnd('0').trimEnd('.')
    }

    suspend fun recordStockMovement(item: StockItemEntity, type: String, qty: Double, unitPrice: Double, note: String) {
        val now = System.currentTimeMillis()
        if (type == StockMoveType.OUT) {
            val ingredientsByParent = stockDao.getAllIngredientsOnce(item.businessId).groupBy { it.parentItemId }
            if (ingredientsByParent[item.id].orEmpty().isNotEmpty()) {
                val cache = mutableMapOf(item.id to item)
                deductStockRecursively(
                    businessId = item.businessId,
                    itemId = item.id,
                    qtyToDeduct = qty,
                    unitPriceForLeaf = null,
                    note = note.ifBlank { "Stock OUT" },
                    timestamp = now,
                    ingredientsByParent = ingredientsByParent,
                    liveItemCache = cache
                )
                return
            }
        }
        val delta = if (type == StockMoveType.IN) qty else -qty
        val updatedQty = (item.quantity + delta).coerceAtLeast(0.0)
        stockDao.updateItem(item.copy(quantity = updatedQty, updatedAt = now))
        stockDao.insertMovement(
            StockMovementEntity(
                businessId = item.businessId,
                itemId = item.id,
                type = type,
                quantity = qty,
                unitPrice = unitPrice,
                note = note,
                timestamp = now
            )
        )
    }

    suspend fun softDeleteStockItem(id: Long) = stockDao.softDelete(id)
    suspend fun restoreStockItem(id: Long) = stockDao.restore(id)
    suspend fun deleteStockItemForever(id: Long) {
        stockDao.deleteIngredientReferences(id)
        stockDao.deleteMovementsForItem(id)
        stockDao.deleteForever(id)
    }

    fun getCustomUnits(businessId: Long): Flow<List<CustomUnitEntity>> = stockDao.getCustomUnits(businessId)
    suspend fun addCustomUnit(businessId: Long, label: String): Long =
        stockDao.insertCustomUnit(CustomUnitEntity(businessId = businessId, label = label.trim()))

    suspend fun updateCustomUnit(unit: CustomUnitEntity, oldLabel: String) {
        stockDao.updateCustomUnit(unit)
        stockDao.renameUnitInStockItems(unit.businessId, oldLabel, unit.label)
    }

    suspend fun deleteCustomUnit(unit: CustomUnitEntity) = stockDao.deleteCustomUnit(unit)

    suspend fun renameUnitInStockItems(businessId: Long, oldUnit: String, newUnit: String) =
        stockDao.renameUnitInStockItems(businessId, oldUnit, newUnit)

    suspend fun recordItemizedGaveTransaction(
        businessId: Long,
        partyId: Long,
        customerName: String,
        totalAmount: Double,
        note: String,
        deductions: List<Triple<StockItemEntity, Double, Double>>, // item, qty sold, unit rate used
        deductFromStock: Boolean,
        billItems: List<BillItemEntity>,
        createBill: Boolean,
        paymentAccount: PaymentAccountEntity? = null,
        timestamp: Long = System.currentTimeMillis()
    ): Long? {
        val ledgerNote = note.trim()
        val txId = partyDao.insertTransaction(
            PartyTransactionEntity(
                businessId = businessId,
                partyId = partyId,
                amount = totalAmount,
                type = PartyTxType.GAVE,
                note = ledgerNote,
                timestamp = timestamp
            )
        )
        partyDao.touch(partyId, timestamp)

        val createdBill = if (createBill && billItems.isNotEmpty() && totalAmount > 0.0) {
            val nextNum = billDao.getMaxRegularBillNumber(businessId) + 1
            val id = billDao.insertBill(
                BillEntity(
                    businessId = businessId,
                    billNumber = nextNum,
                    partyId = partyId,
                    partyTransactionId = txId,
                    customerName = customerName.trim(),
                    subtotal = totalAmount,
                    taxPercent = 0.0,
                    discountPercent = 0.0,
                    grandTotal = totalAmount,
                    paymentMode = BillPaymentMode.CREDIT,
                    notes = "",
                    terms = "",
                    colorIndex = 0,
                    paymentBankName = paymentAccount?.bankName.orEmpty(),
                    paymentAccountTitle = paymentAccount?.accountHolderName.orEmpty(),
                    paymentAccountNumber = paymentAccount?.accountNumber.orEmpty(),
                    timestamp = timestamp
                )
            )
            billDao.insertBillItems(billItems.map { it.copy(id = 0, billId = id) })
            id to nextNum
        } else null

        if (deductFromStock) {
            val moveNote = "Sold via You Gave"
            val ingredientsByParent = stockDao.getAllIngredientsOnce(businessId).groupBy { it.parentItemId }
            val liveCache = mutableMapOf<Long, StockItemEntity>()
            deductions.forEach { (item, qty, unitRate) ->
                if (qty > 0) {
                    liveCache.putIfAbsent(item.id, item)
                    deductStockRecursively(
                        businessId = businessId,
                        itemId = item.id,
                        qtyToDeduct = qty,
                        unitPriceForLeaf = unitRate,
                        note = moveNote,
                        timestamp = timestamp,
                        ingredientsByParent = ingredientsByParent,
                        liveItemCache = liveCache
                    )
                }
            }
        }
        return createdBill?.first
    }

    suspend fun recordSupplierPurchaseTransaction(
        businessId: Long,
        partyId: Long,
        supplierName: String,
        totalAmount: Double,
        note: String,
        additions: List<Triple<StockItemEntity, Double, Double>>, // item, qty bought, unit cost used
        addToStock: Boolean,
        billItems: List<BillItemEntity>,
        createBill: Boolean,
        timestamp: Long = System.currentTimeMillis()
    ): Long? {
        val txId = partyDao.insertTransaction(
            PartyTransactionEntity(
                businessId = businessId,
                partyId = partyId,
                amount = totalAmount,
                type = PartyTxType.GOT,
                note = note.trim(),
                timestamp = timestamp
            )
        )
        partyDao.touch(partyId, timestamp)

        val createdBillId = if (createBill && billItems.isNotEmpty() && totalAmount > 0.0) {
            val nextNum = billDao.getMaxRegularBillNumber(businessId) + 1
            val id = billDao.insertBill(
                BillEntity(
                    businessId = businessId,
                    billNumber = nextNum,
                    partyId = partyId,
                    partyTransactionId = txId,
                    customerName = supplierName.trim(),
                    subtotal = totalAmount,
                    taxPercent = 0.0,
                    discountPercent = 0.0,
                    grandTotal = totalAmount,
                    paymentMode = BillPaymentMode.PURCHASE,
                    notes = "",
                    terms = "",
                    colorIndex = 0,
                    timestamp = timestamp
                )
            )
            billDao.insertBillItems(billItems.map { it.copy(id = 0, billId = id) })
            id
        } else null

        if (addToStock) {
            val moveNote = "Bought from ${supplierName.trim().ifBlank { "Supplier" }}"
            val liveCache = mutableMapOf<Long, StockItemEntity>()
            additions.forEach { (item, qty, unitRate) ->
                if (qty > 0.0) {
                    val current = liveCache[item.id] ?: stockDao.getItemByIdOnce(item.id) ?: item
                    val updatedItem = current.copy(
                        quantity = current.quantity + qty,
                        purchasePrice = if (current.purchasePrice == 0.0 && unitRate > 0.0) unitRate else current.purchasePrice,
                        updatedAt = timestamp
                    )
                    liveCache[item.id] = updatedItem
                    stockDao.updateItem(updatedItem)
                    stockDao.insertMovement(
                        StockMovementEntity(
                            businessId = businessId,
                            itemId = item.id,
                            type = StockMoveType.IN,
                            quantity = qty,
                            unitPrice = unitRate,
                            note = moveNote,
                            timestamp = timestamp
                        )
                    )
                }
            }
        }
        return createdBillId
    }

    // Bill Book
    fun getBills(businessId: Long): Flow<List<BillEntity>> = billDao.getBills(businessId)
    fun getDeletedBills(businessId: Long): Flow<List<BillEntity>> = billDao.getDeletedBills(businessId)
    fun getItemsForBill(billId: Long): Flow<List<BillItemEntity>> = billDao.getItemsForBill(billId)
    suspend fun getItemsForBillOnce(billId: Long): List<BillItemEntity> = billDao.getItemsForBillOnce(billId)

    /**
     * Combines all unpaid goods for a customer or supplier (using FIFO allocation of payments
     * against oldest unpaid entries) into a single Total#N payment bill without duplicating
     * ledger entries or stock movements.
     */
    suspend fun createCombinedPaymentRequestBill(
        businessId: Long,
        partyId: Long,
        customerName: String
    ): Long? {
        val party = partyDao.getPartyById(partyId)
        val isSupplier = party?.type == PartyType.SUPPLIER
        val txs = partyDao.getTransactionsForPartyOnce(partyId)
        val partyBills = billDao.getBillsForPartyOnce(businessId, partyId)
        val existingRequestBill = partyBills
            .filter { it.paymentMode == BillPaymentMode.PAYMENT_REQUEST }
            .maxByOrNull { it.timestamp }
        val targetBills = if (isSupplier) {
            partyBills.filter { it.paymentMode == BillPaymentMode.PURCHASE }
        } else {
            partyBills.filter {
                it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                    it.paymentMode != BillPaymentMode.PURCHASE
            }
        }

        val chargeTxs = txs.filter {
            if (isSupplier) it.type == PartyTxType.GOT else it.type == PartyTxType.GAVE
        }
        val totalCharged = chargeTxs.sumOf { it.amount }
        val totalPaid = txs.filter {
            if (isSupplier) it.type == PartyTxType.GAVE else it.type == PartyTxType.GOT
        }.sumOf { it.amount }
        val netDue = totalCharged - totalPaid
        if (netDue <= 0.0) return null

        var remainingPaid = totalPaid
        val usedBillIds = mutableSetOf<Long>()
        data class RawTotalRow(val dateLabel: String, val desc: String, val qty: Double, val price: Double)
        val unpaidItemsRaw = mutableListOf<RawTotalRow>()
        val legacyBillNumRegex = Regex("^Bill\\s*#(\\d+)", RegexOption.IGNORE_CASE)

        for (tx in chargeTxs) {
            if (remainingPaid >= tx.amount - 0.01) {
                remainingPaid = (remainingPaid - tx.amount).coerceAtLeast(0.0)
                val paidBill = targetBills.firstOrNull {
                    it.id !in usedBillIds && (it.partyTransactionId == tx.id || it.timestamp == tx.timestamp)
                }
                if (paidBill != null) usedBillIds.add(paidBill.id)
                continue
            }

            val partialOnThisTx = remainingPaid
            remainingPaid = 0.0

            val matchedBill = targetBills.firstOrNull {
                it.id !in usedBillIds && it.partyTransactionId == tx.id
            } ?: targetBills.firstOrNull {
                it.id !in usedBillIds &&
                    it.timestamp == tx.timestamp &&
                    kotlin.math.abs(it.grandTotal - tx.amount) < 0.01
            } ?: targetBills.firstOrNull {
                it.id !in usedBillIds && it.timestamp == tx.timestamp
            } ?: legacyBillNumRegex.find(tx.note.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { num ->
                targetBills.firstOrNull { it.id !in usedBillIds && it.billNumber == num }
            } ?: targetBills.firstOrNull {
                it.id !in usedBillIds &&
                    kotlin.math.abs(it.grandTotal - tx.amount) < 0.01 &&
                    kotlin.math.abs(it.timestamp - tx.timestamp) <= 60_000L
            }

            val cleanNote = tx.note
                .replace(legacyBillNumRegex, "")
                .replace(Regex("^[·\\-\\s]+"), "")
                .trim()
            val dateLabel = Formatters.formatBillEntryDate(tx.timestamp)

            val fallbackDesc = if (isSupplier) "Goods / Purchase" else "Goods / Sale"
            if (matchedBill != null) {
                usedBillIds.add(matchedBill.id)
                val bItems = billDao.getItemsForBillOnce(matchedBill.id)
                if (bItems.isNotEmpty()) {
                    bItems.forEach { bi ->
                        unpaidItemsRaw.add(RawTotalRow(dateLabel, bi.description.trim(), bi.quantity, bi.unitPrice))
                    }
                } else {
                    val unpaidPart = (tx.amount - partialOnThisTx).coerceAtLeast(0.0)
                    if (unpaidPart > 0.0) {
                        unpaidItemsRaw.add(RawTotalRow(dateLabel, cleanNote.ifBlank { fallbackDesc }, 1.0, unpaidPart))
                    }
                }
            } else {
                val unpaidPart = (tx.amount - partialOnThisTx).coerceAtLeast(0.0)
                if (unpaidPart > 0.0) {
                    unpaidItemsRaw.add(RawTotalRow(dateLabel, cleanNote.ifBlank { fallbackDesc }, 1.0, unpaidPart))
                }
            }
        }

        // Combine identical (date + description + unitPrice) rows cleanly while keeping different days separate
        val grouped = LinkedHashMap<Triple<String, String, Double>, RawTotalRow>()
        unpaidItemsRaw.forEach { row ->
            val roundedRate = kotlin.math.round(row.price * 100.0) / 100.0
            val key = Triple(row.dateLabel, row.desc.lowercase(), roundedRate)
            val existing = grouped[key]
            if (existing == null) {
                grouped[key] = row
            } else {
                grouped[key] = existing.copy(qty = existing.qty + row.qty)
            }
        }

        val combinedItems = if (grouped.isNotEmpty()) {
            grouped.values.map { row ->
                val (_, baseDesc) = Formatters.splitBillItemDate(row.desc)
                val displayDesc = if (row.dateLabel.isNotBlank()) "${row.dateLabel} · $baseDesc" else baseDesc
                BillItemEntity(
                    billId = 0,
                    description = displayDesc,
                    quantity = row.qty,
                    unitPrice = row.price,
                    total = row.qty * row.price
                )
            }
        } else {
            listOf(
                BillItemEntity(
                    billId = 0,
                    description = "Pending Account Balance",
                    quantity = 1.0,
                    unitPrice = netDue,
                    total = netDue
                )
            )
        }

        val rawSubtotal = combinedItems.sumOf { it.total }
        val finalSubtotal = maxOf(rawSubtotal, netDue)
        val note = if (finalSubtotal - netDue > 0.01) {
            "Combined unpaid goods bill (previous payments deducted)"
        } else {
            "Combined unpaid goods bill"
        }
        val now = System.currentTimeMillis()
        val existingHasAccount = !isSupplier && existingRequestBill != null &&
            (existingRequestBill.paymentAccountNumber.isNotBlank() || existingRequestBill.paymentBankName.isNotBlank())
        val defaultOwnAccount = if (!isSupplier && !existingHasAccount) {
            paymentAccountDao.getOwnAccountsOnce(businessId).firstOrNull()
        } else null

        val billId = if (existingRequestBill != null) {
            billDao.updateBill(
                existingRequestBill.copy(
                    customerName = customerName.trim(),
                    subtotal = finalSubtotal,
                    taxPercent = 0.0,
                    discountPercent = 0.0,
                    grandTotal = netDue,
                    notes = note,
                    terms = "",
                    paymentBankName = if (isSupplier) "" else if (existingHasAccount) existingRequestBill.paymentBankName else defaultOwnAccount?.bankName.orEmpty(),
                    paymentAccountTitle = if (isSupplier) "" else if (existingHasAccount) existingRequestBill.paymentAccountTitle else defaultOwnAccount?.accountHolderName.orEmpty(),
                    paymentAccountNumber = if (isSupplier) "" else if (existingHasAccount) existingRequestBill.paymentAccountNumber else defaultOwnAccount?.accountNumber.orEmpty(),
                    timestamp = now
                )
            )
            billDao.deleteItemsForBill(existingRequestBill.id)
            existingRequestBill.id
        } else {
            val nextNum = billDao.getMaxTotalBillNumber(businessId) + 1
            billDao.insertBill(
                BillEntity(
                    businessId = businessId,
                    billNumber = nextNum,
                    partyId = partyId,
                    customerName = customerName.trim(),
                    subtotal = finalSubtotal,
                    taxPercent = 0.0,
                    discountPercent = 0.0,
                    grandTotal = netDue,
                    paymentMode = BillPaymentMode.PAYMENT_REQUEST,
                    notes = note,
                    terms = "",
                    colorIndex = 0,
                    paymentBankName = defaultOwnAccount?.bankName.orEmpty(),
                    paymentAccountTitle = defaultOwnAccount?.accountHolderName.orEmpty(),
                    paymentAccountNumber = defaultOwnAccount?.accountNumber.orEmpty(),
                    timestamp = now
                )
            )
        }
        billDao.insertBillItems(combinedItems.map { it.copy(id = 0, billId = billId) })
        return billId
    }

    /**
     * Records a normal payment ledger entry for the remaining pending amount on [bill]
     * (Customer -> You Got / Cash In; Supplier -> You Gave / Cash Out), marking the bill paid.
     */
    suspend fun markBillAsPaid(businessId: Long, bill: BillEntity): Double? {
        val partyId = bill.partyId ?: return null
        val party = partyDao.getPartyById(partyId) ?: return null
        val txs = partyDao.getTransactionsForPartyOnce(partyId)
        val partyBills = billDao.getBillsForPartyOnce(businessId, partyId)
        val pendingAmount = BillPaymentStatusHelper.computePendingAmountForBill(bill, party, txs, partyBills)
        if (pendingAmount <= 0.01) return null

        val txType = when (party.type) {
            PartyType.CUSTOMER -> PartyTxType.GOT
            PartyType.SUPPLIER -> PartyTxType.GAVE
            else -> return null
        }
        addPartyTransaction(
            PartyTransactionEntity(
                businessId = businessId,
                partyId = partyId,
                amount = pendingAmount,
                type = txType,
                note = "Paid ${bill.displayCode()}",
                timestamp = System.currentTimeMillis()
            )
        )
        return pendingAmount
    }

    suspend fun saveBill(
        businessId: Long,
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
    ): Long {
        val subtotal = lineItems.sumOf { it.total }
        val taxAmount = subtotal * (taxPercent / 100.0)
        val discountAmount = subtotal * (discountPercent / 100.0)
        val grandTotal = (subtotal + taxAmount - discountAmount).coerceAtLeast(0.0)

        val billId = if (existingBill == null) {
            val nextNum = billDao.getMaxRegularBillNumber(businessId) + 1
            val linkedTxId = if (syncToCashOrParty && grandTotal > 0 && partyId != null) {
                when (paymentMode) {
                    BillPaymentMode.CREDIT -> {
                        val txId = partyDao.insertTransaction(
                            PartyTransactionEntity(
                                businessId = businessId,
                                partyId = partyId,
                                amount = grandTotal,
                                type = PartyTxType.GAVE,
                                note = "Bill #$nextNum",
                                timestamp = timestamp
                            )
                        )
                        partyDao.touch(partyId, timestamp)
                        txId
                    }
                    BillPaymentMode.PURCHASE -> {
                        val txId = partyDao.insertTransaction(
                            PartyTransactionEntity(
                                businessId = businessId,
                                partyId = partyId,
                                amount = grandTotal,
                                type = PartyTxType.GOT,
                                note = "Bill #$nextNum",
                                timestamp = timestamp
                            )
                        )
                        partyDao.touch(partyId, timestamp)
                        txId
                    }
                    else -> null
                }
            } else null

            val id = billDao.insertBill(
                BillEntity(
                    businessId = businessId,
                    billNumber = nextNum,
                    partyId = partyId,
                    partyTransactionId = linkedTxId,
                    customerName = customerName,
                    subtotal = subtotal,
                    taxPercent = taxPercent,
                    discountPercent = discountPercent,
                    grandTotal = grandTotal,
                    paymentMode = paymentMode,
                    notes = notes,
                    terms = terms,
                    colorIndex = colorIndex,
                    paymentBankName = paymentAccount?.bankName.orEmpty(),
                    paymentAccountTitle = paymentAccount?.accountHolderName.orEmpty(),
                    paymentAccountNumber = paymentAccount?.accountNumber.orEmpty(),
                    timestamp = timestamp
                )
            )
            if (syncToCashOrParty && grandTotal > 0 && paymentMode == BillPaymentMode.CASH_IN) {
                cashDao.insert(
                    CashEntryEntity(
                        businessId = businessId,
                        amount = grandTotal,
                        type = CashTxType.IN,
                        note = "Bill #$nextNum${if (customerName.isNotBlank()) " - $customerName" else ""}",
                        timestamp = timestamp
                    )
                )
            }
            id
        } else {
            val linkedTx = findLinkedTransactionForBill(existingBill, includeDeleted = false)
            if (linkedTx != null) {
                val expectedType = if (paymentMode == BillPaymentMode.PURCHASE) PartyTxType.GOT else PartyTxType.GAVE
                val updatedTx = linkedTx.copy(
                    partyId = partyId ?: linkedTx.partyId,
                    amount = grandTotal,
                    type = expectedType,
                    timestamp = timestamp
                )
                partyDao.updateTransaction(updatedTx)
                partyDao.touch(updatedTx.partyId, timestamp)
                syncCashEntryForPartyTransaction(updatedTx, updatedTx.id)
            }
            billDao.updateBill(
                existingBill.copy(
                    partyId = partyId,
                    partyTransactionId = linkedTx?.id ?: existingBill.partyTransactionId,
                    customerName = customerName,
                    subtotal = subtotal,
                    taxPercent = taxPercent,
                    discountPercent = discountPercent,
                    grandTotal = grandTotal,
                    paymentMode = paymentMode,
                    notes = notes,
                    terms = terms,
                    colorIndex = colorIndex,
                    paymentBankName = paymentAccount?.bankName.orEmpty(),
                    paymentAccountTitle = paymentAccount?.accountHolderName.orEmpty(),
                    paymentAccountNumber = paymentAccount?.accountNumber.orEmpty(),
                    timestamp = timestamp
                )
            )
            billDao.deleteItemsForBill(existingBill.id)
            existingBill.id
        }

        billDao.insertBillItems(lineItems.map { it.copy(id = 0, billId = billId) })
        return billId
    }

    suspend fun updateBillPaymentAccount(bill: BillEntity, account: PaymentAccountEntity?) {
        billDao.updateBill(
            bill.copy(
                paymentBankName = account?.bankName.orEmpty(),
                paymentAccountTitle = account?.accountHolderName.orEmpty(),
                paymentAccountNumber = account?.accountNumber.orEmpty()
            )
        )
    }

    suspend fun updateBillColor(bill: BillEntity, colorIndex: Int) {
        billDao.updateBill(bill.copy(colorIndex = colorIndex))
    }

    suspend fun softDeleteBill(id: Long) {
        val now = System.currentTimeMillis()
        val bill = billDao.getBillByIdOnce(id)
        billDao.softDelete(id, now)
        if (bill != null && bill.paymentMode != BillPaymentMode.PAYMENT_REQUEST) {
            val linkedTx = findLinkedTransactionForBill(bill, includeDeleted = false)
            if (linkedTx != null) {
                if (bill.partyTransactionId == null) {
                    billDao.setPartyTransactionId(bill.id, linkedTx.id)
                }
                partyDao.softDeleteTransaction(linkedTx.id, now)
                cashDao.softDeleteByPartyTransactionId(linkedTx.id, now)
            }
        }
    }

    suspend fun restoreBill(id: Long) {
        val bill = billDao.getBillByIdOnce(id)
        billDao.restore(id)
        if (bill != null && bill.paymentMode != BillPaymentMode.PAYMENT_REQUEST) {
            val linkedTx = findLinkedTransactionForBill(bill, includeDeleted = true)
            if (linkedTx != null) {
                partyDao.restoreTransaction(linkedTx.id)
                cashDao.restoreByPartyTransactionId(linkedTx.id)
            }
        }
    }

    suspend fun deleteBillForever(id: Long) {
        val bill = billDao.getBillByIdOnce(id)
        val linkedTx = bill?.takeIf { it.paymentMode != BillPaymentMode.PAYMENT_REQUEST }
            ?.let { findLinkedTransactionForBill(it, includeDeleted = true) }
        billDao.deleteItemsForBill(id)
        billDao.deleteForever(id)
        if (linkedTx != null) {
            partyDao.deleteTransactionForever(linkedTx.id)
            cashDao.deleteByPartyTransactionId(linkedTx.id)
        }
    }

    // Staff Book
    fun getStaff(businessId: Long): Flow<List<StaffEntity>> = staffDao.getStaff(businessId)
    fun getDeletedStaff(businessId: Long): Flow<List<StaffEntity>> = staffDao.getDeletedStaff(businessId)
    fun getAttendanceForDate(businessId: Long, dateKey: String): Flow<List<AttendanceEntity>> =
        staffDao.getAttendanceForDate(businessId, dateKey)
    fun getAllAttendance(businessId: Long): Flow<List<AttendanceEntity>> = staffDao.getAllAttendance(businessId)
    fun getSalaryPayments(businessId: Long): Flow<List<SalaryPaymentEntity>> = staffDao.getSalaryPayments(businessId)

    suspend fun addStaff(staff: StaffEntity): Long = staffDao.insertStaff(staff)
    suspend fun updateStaff(staff: StaffEntity) = staffDao.updateStaff(staff)
    suspend fun softDeleteStaff(id: Long) = staffDao.softDelete(id)
    suspend fun restoreStaff(id: Long) = staffDao.restore(id)
    suspend fun deleteStaffForever(id: Long) = staffDao.deleteForever(id)

    suspend fun markAttendance(businessId: Long, staffId: Long, dateKey: String, status: String) {
        val existing = staffDao.getAttendanceRecord(businessId, staffId, dateKey)
        if (existing == null) {
            staffDao.insertAttendance(
                AttendanceEntity(
                    businessId = businessId,
                    staffId = staffId,
                    dateKey = dateKey,
                    status = status
                )
            )
        } else {
            staffDao.updateAttendance(existing.copy(status = status))
        }
    }

    suspend fun clearAttendance(businessId: Long, staffId: Long, dateKey: String) {
        staffDao.deleteAttendanceRecord(businessId, staffId, dateKey)
    }

    suspend fun paySalary(staff: StaffEntity, amount: Double, note: String, alsoLogExpense: Boolean) {
        staffDao.insertSalaryPayment(
            SalaryPaymentEntity(
                businessId = staff.businessId,
                staffId = staff.id,
                amount = amount,
                note = note
            )
        )
        staffDao.updateStaff(staff.copy(paidThisMonth = staff.paidThisMonth + amount))
        if (alsoLogExpense) {
            expenseDao.insert(
                ExpenseEntity(
                    businessId = staff.businessId,
                    title = "Salary - ${staff.name}",
                    category = "Salary",
                    amount = amount,
                    paymentMode = "Cash",
                    note = note
                )
            )
        }
    }

    // Expense Book
    fun getExpenses(businessId: Long): Flow<List<ExpenseEntity>> = expenseDao.getExpenses(businessId)
    fun getDeletedExpenses(businessId: Long): Flow<List<ExpenseEntity>> = expenseDao.getDeletedExpenses(businessId)
    suspend fun addExpense(expense: ExpenseEntity): Long = expenseDao.insert(expense)
    suspend fun updateExpense(expense: ExpenseEntity) = expenseDao.update(expense)
    suspend fun softDeleteExpense(id: Long) = expenseDao.softDelete(id)
    suspend fun restoreExpense(id: Long) = expenseDao.restore(id)
    suspend fun deleteExpenseForever(id: Long) = expenseDao.deleteForever(id)
}
