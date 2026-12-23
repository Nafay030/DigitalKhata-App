package com.example.data

import kotlinx.coroutines.flow.Flow

class KhataRepository(private val db: AppDatabase) {
    private val businessDao = db.businessDao()
    private val partyDao = db.partyDao()
    private val cashDao = db.cashDao()
    private val stockDao = db.stockDao()
    private val billDao = db.billDao()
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

    suspend fun addParty(party: PartyEntity): Long = partyDao.insert(party)
    suspend fun updateParty(party: PartyEntity) = partyDao.update(party.copy(updatedAt = System.currentTimeMillis()))
    suspend fun softDeleteParty(id: Long) = partyDao.softDelete(id)
    suspend fun restoreParty(id: Long) = partyDao.restore(id)
    suspend fun deletePartyForever(id: Long) {
        partyDao.deleteTransactionsByParty(id)
        partyDao.deleteForever(id)
    }

    suspend fun addPartyTransaction(tx: PartyTransactionEntity): Long {
        val id = partyDao.insertTransaction(tx)
        partyDao.touch(tx.partyId, tx.timestamp)
        return id
    }

    suspend fun updatePartyTransaction(tx: PartyTransactionEntity) {
        partyDao.updateTransaction(tx)
        partyDao.touch(tx.partyId)
    }

    suspend fun softDeletePartyTransaction(id: Long) = partyDao.softDeleteTransaction(id)
    suspend fun restorePartyTransaction(id: Long) = partyDao.restoreTransaction(id)
    suspend fun deletePartyTransactionForever(id: Long) = partyDao.deleteTransactionForever(id)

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

    suspend fun addStockItem(item: StockItemEntity): Long {
        val id = stockDao.insertItem(item)
        if (item.quantity > 0) {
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

    suspend fun updateStockItem(item: StockItemEntity) =
        stockDao.updateItem(item.copy(updatedAt = System.currentTimeMillis()))

    suspend fun recordStockMovement(item: StockItemEntity, type: String, qty: Double, unitPrice: Double, note: String) {
        val delta = if (type == StockMoveType.IN) qty else -qty
        val updatedQty = (item.quantity + delta).coerceAtLeast(0.0)
        stockDao.updateItem(item.copy(quantity = updatedQty, updatedAt = System.currentTimeMillis()))
        stockDao.insertMovement(
            StockMovementEntity(
                businessId = item.businessId,
                itemId = item.id,
                type = type,
                quantity = qty,
                unitPrice = unitPrice,
                note = note
            )
        )
    }

    suspend fun softDeleteStockItem(id: Long) = stockDao.softDelete(id)
    suspend fun restoreStockItem(id: Long) = stockDao.restore(id)
    suspend fun deleteStockItemForever(id: Long) {
        stockDao.deleteMovementsForItem(id)
        stockDao.deleteForever(id)
    }

    fun getCustomUnits(businessId: Long): Flow<List<CustomUnitEntity>> = stockDao.getCustomUnits(businessId)
    suspend fun addCustomUnit(businessId: Long, label: String): Long =
        stockDao.insertCustomUnit(CustomUnitEntity(businessId = businessId, label = label.trim()))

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
        timestamp: Long = System.currentTimeMillis()
    ): Long? {
        val createdBill = if (createBill && billItems.isNotEmpty() && totalAmount > 0.0) {
            val nextNum = billDao.getMaxBillNumber(businessId) + 1
            val id = billDao.insertBill(
                BillEntity(
                    businessId = businessId,
                    billNumber = nextNum,
                    partyId = partyId,
                    customerName = customerName.trim(),
                    subtotal = totalAmount,
                    taxPercent = 0.0,
                    discountPercent = 0.0,
                    grandTotal = totalAmount,
                    paymentMode = BillPaymentMode.CREDIT,
                    notes = "",
                    terms = "",
                    colorIndex = 0,
                    timestamp = timestamp
                )
            )
            billDao.insertBillItems(billItems.map { it.copy(id = 0, billId = id) })
            id to nextNum
        } else null

        val ledgerNote = note.trim()

        partyDao.insertTransaction(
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

        if (deductFromStock) {
            val moveNote = "Sold via You Gave"
            deductions.forEach { (item, qty, unitRate) ->
                if (qty > 0) {
                    val updatedQty = (item.quantity - qty).coerceAtLeast(0.0)
                    stockDao.updateItem(item.copy(quantity = updatedQty, updatedAt = timestamp))
                    stockDao.insertMovement(
                        StockMovementEntity(
                            businessId = businessId,
                            itemId = item.id,
                            type = StockMoveType.OUT,
                            quantity = qty,
                            unitPrice = unitRate,
                            note = moveNote,
                            timestamp = timestamp
                        )
                    )
                }
            }
        }
        return createdBill?.first
    }

    // Bill Book
    fun getBills(businessId: Long): Flow<List<BillEntity>> = billDao.getBills(businessId)
    fun getDeletedBills(businessId: Long): Flow<List<BillEntity>> = billDao.getDeletedBills(businessId)
    fun getItemsForBill(billId: Long): Flow<List<BillItemEntity>> = billDao.getItemsForBill(billId)
    suspend fun getItemsForBillOnce(billId: Long): List<BillItemEntity> = billDao.getItemsForBillOnce(billId)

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
        syncToCashOrParty: Boolean
    ): Long {
        val subtotal = lineItems.sumOf { it.total }
        val taxAmount = subtotal * (taxPercent / 100.0)
        val discountAmount = subtotal * (discountPercent / 100.0)
        val grandTotal = (subtotal + taxAmount - discountAmount).coerceAtLeast(0.0)

        val billId = if (existingBill == null) {
            val nextNum = billDao.getMaxBillNumber(businessId) + 1
            val id = billDao.insertBill(
                BillEntity(
                    businessId = businessId,
                    billNumber = nextNum,
                    partyId = partyId,
                    customerName = customerName,
                    subtotal = subtotal,
                    taxPercent = taxPercent,
                    discountPercent = discountPercent,
                    grandTotal = grandTotal,
                    paymentMode = paymentMode,
                    notes = notes,
                    terms = terms,
                    colorIndex = colorIndex,
                    timestamp = timestamp
                )
            )
            if (syncToCashOrParty && grandTotal > 0) {
                if (paymentMode == BillPaymentMode.CASH_IN) {
                    cashDao.insert(
                        CashEntryEntity(
                            businessId = businessId,
                            amount = grandTotal,
                            type = CashTxType.IN,
                            note = "Bill #$nextNum${if (customerName.isNotBlank()) " - $customerName" else ""}",
                            timestamp = timestamp
                        )
                    )
                } else if (partyId != null && paymentMode == BillPaymentMode.CREDIT) {
                    partyDao.insertTransaction(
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
                }
            }
            id
        } else {
            billDao.updateBill(
                existingBill.copy(
                    partyId = partyId,
                    customerName = customerName,
                    subtotal = subtotal,
                    taxPercent = taxPercent,
                    discountPercent = discountPercent,
                    grandTotal = grandTotal,
                    paymentMode = paymentMode,
                    notes = notes,
                    terms = terms,
                    colorIndex = colorIndex,
                    timestamp = timestamp
                )
            )
            billDao.deleteItemsForBill(existingBill.id)
            existingBill.id
        }

        billDao.insertBillItems(lineItems.map { it.copy(id = 0, billId = billId) })
        return billId
    }

    suspend fun updateBillColor(bill: BillEntity, colorIndex: Int) {
        billDao.updateBill(bill.copy(colorIndex = colorIndex))
    }

    suspend fun softDeleteBill(id: Long) = billDao.softDelete(id)
    suspend fun restoreBill(id: Long) = billDao.restore(id)
    suspend fun deleteBillForever(id: Long) {
        billDao.deleteItemsForBill(id)
        billDao.deleteForever(id)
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
