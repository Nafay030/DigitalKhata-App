package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BusinessDao {
    @Query("SELECT * FROM businesses ORDER BY createdAt ASC")
    fun getAllBusinesses(): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses ORDER BY createdAt ASC")
    suspend fun getAllBusinessesOnce(): List<BusinessEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(business: BusinessEntity): Long

    @Update
    suspend fun update(business: BusinessEntity)

    @Delete
    suspend fun delete(business: BusinessEntity)

    @Query("UPDATE businesses SET isActive = 0")
    suspend fun clearActive()

    @Query("UPDATE businesses SET isActive = 1 WHERE id = :id")
    suspend fun setActive(id: Long)
}

@Dao
interface PartyDao {
    @Query("SELECT * FROM parties WHERE businessId = :businessId AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getParties(businessId: Long): Flow<List<PartyEntity>>

    @Query("SELECT * FROM parties WHERE businessId = :businessId AND isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeletedParties(businessId: Long): Flow<List<PartyEntity>>

    @Query("SELECT * FROM parties WHERE id = :id LIMIT 1")
    suspend fun getPartyById(id: Long): PartyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(party: PartyEntity): Long

    @Update
    suspend fun update(party: PartyEntity)

    @Query("UPDATE parties SET updatedAt = :time WHERE id = :partyId")
    suspend fun touch(partyId: Long, time: Long = System.currentTimeMillis())

    @Query("UPDATE parties SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE parties SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM parties WHERE id = :id")
    suspend fun deleteForever(id: Long)

    @Query("SELECT * FROM party_transactions WHERE businessId = :businessId AND isDeleted = 0 ORDER BY timestamp DESC")
    fun getAllTransactions(businessId: Long): Flow<List<PartyTransactionEntity>>

    @Query("SELECT * FROM party_transactions WHERE partyId = :partyId AND isDeleted = 0 ORDER BY timestamp ASC")
    fun getTransactionsForParty(partyId: Long): Flow<List<PartyTransactionEntity>>

    @Query("SELECT * FROM party_transactions WHERE partyId = :partyId AND isDeleted = 0 ORDER BY timestamp ASC")
    suspend fun getTransactionsForPartyOnce(partyId: Long): List<PartyTransactionEntity>

    @Query("SELECT * FROM party_transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionByIdOnce(id: Long): PartyTransactionEntity?

    @Query("SELECT * FROM party_transactions WHERE partyId = :partyId ORDER BY timestamp ASC")
    suspend fun getTransactionsForPartyAllOnce(partyId: Long): List<PartyTransactionEntity>

    @Query("SELECT * FROM party_transactions WHERE businessId = :businessId AND isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeletedTransactions(businessId: Long): Flow<List<PartyTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(tx: PartyTransactionEntity): Long

    @Update
    suspend fun updateTransaction(tx: PartyTransactionEntity)

    @Query("UPDATE party_transactions SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDeleteTransaction(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE party_transactions SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restoreTransaction(id: Long)

    @Query("DELETE FROM party_transactions WHERE id = :id")
    suspend fun deleteTransactionForever(id: Long)

    @Query("DELETE FROM party_transactions WHERE partyId = :partyId")
    suspend fun deleteTransactionsByParty(partyId: Long)
}

@Dao
interface CashDao {
    @Query("SELECT * FROM cash_entries WHERE businessId = :businessId AND isDeleted = 0 ORDER BY timestamp DESC")
    fun getCashEntries(businessId: Long): Flow<List<CashEntryEntity>>

    @Query("SELECT * FROM cash_entries WHERE businessId = :businessId AND isDeleted = 1 AND partyTransactionId IS NULL ORDER BY deletedAt DESC")
    fun getDeletedCashEntries(businessId: Long): Flow<List<CashEntryEntity>>

    @Query("SELECT * FROM cash_entries WHERE partyTransactionId = :txId LIMIT 1")
    suspend fun getByPartyTransactionId(txId: Long): CashEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: CashEntryEntity): Long

    @Update
    suspend fun update(entry: CashEntryEntity)

    @Query("UPDATE cash_entries SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cash_entries SET isDeleted = 1, deletedAt = :deletedAt WHERE partyTransactionId = :txId")
    suspend fun softDeleteByPartyTransactionId(txId: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE cash_entries SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("UPDATE cash_entries SET isDeleted = 0, deletedAt = NULL WHERE partyTransactionId = :txId")
    suspend fun restoreByPartyTransactionId(txId: Long)

    @Query("DELETE FROM cash_entries WHERE id = :id")
    suspend fun deleteForever(id: Long)

    @Query("DELETE FROM cash_entries WHERE partyTransactionId = :txId")
    suspend fun deleteByPartyTransactionId(txId: Long)

    @Query("DELETE FROM cash_entries WHERE partyTransactionId IN (SELECT id FROM party_transactions WHERE partyId = :partyId)")
    suspend fun deleteByPartyId(partyId: Long)
}

@Dao
interface StockDao {
    @Query("SELECT * FROM stock_items WHERE businessId = :businessId AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getItems(businessId: Long): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_items WHERE businessId = :businessId AND isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeletedItems(businessId: Long): Flow<List<StockItemEntity>>

    @Query("SELECT * FROM stock_movements WHERE businessId = :businessId ORDER BY timestamp DESC")
    fun getMovements(businessId: Long): Flow<List<StockMovementEntity>>

    @Query("SELECT * FROM stock_movements WHERE itemId = :itemId ORDER BY timestamp DESC")
    fun getMovementsForItem(itemId: Long): Flow<List<StockMovementEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: StockItemEntity): Long

    @Update
    suspend fun updateItem(item: StockItemEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMovement(movement: StockMovementEntity): Long

    @Query("UPDATE stock_items SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE stock_items SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM stock_items WHERE id = :id")
    suspend fun deleteForever(id: Long)

    @Query("DELETE FROM stock_movements WHERE itemId = :itemId")
    suspend fun deleteMovementsForItem(itemId: Long)

    @Query("SELECT * FROM custom_units WHERE businessId = :businessId ORDER BY createdAt ASC")
    fun getCustomUnits(businessId: Long): Flow<List<CustomUnitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomUnit(unit: CustomUnitEntity): Long

    @Update
    suspend fun updateCustomUnit(unit: CustomUnitEntity)

    @Delete
    suspend fun deleteCustomUnit(unit: CustomUnitEntity)

    @Query("UPDATE stock_items SET unit = :newUnit WHERE businessId = :businessId AND unit = :oldUnit")
    suspend fun renameUnitInStockItems(businessId: Long, oldUnit: String, newUnit: String)

    @Query("SELECT * FROM stock_items WHERE id = :id LIMIT 1")
    suspend fun getItemByIdOnce(id: Long): StockItemEntity?

    @Query("SELECT * FROM item_ingredients WHERE businessId = :businessId ORDER BY id ASC")
    fun getAllIngredients(businessId: Long): Flow<List<ItemIngredientEntity>>

    @Query("SELECT * FROM item_ingredients WHERE businessId = :businessId ORDER BY id ASC")
    suspend fun getAllIngredientsOnce(businessId: Long): List<ItemIngredientEntity>

    @Query("SELECT * FROM item_ingredients WHERE parentItemId = :parentItemId ORDER BY id ASC")
    suspend fun getIngredientsForItemOnce(parentItemId: Long): List<ItemIngredientEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<ItemIngredientEntity>)

    @Query("DELETE FROM item_ingredients WHERE parentItemId = :parentItemId")
    suspend fun deleteIngredientsForItem(parentItemId: Long)

    @Query("DELETE FROM item_ingredients WHERE parentItemId = :itemId OR ingredientItemId = :itemId")
    suspend fun deleteIngredientReferences(itemId: Long)
}

@Dao
interface BillDao {
    @Query("SELECT * FROM bills WHERE businessId = :businessId AND isDeleted = 0 ORDER BY timestamp DESC")
    fun getBills(businessId: Long): Flow<List<BillEntity>>

    @Query("SELECT * FROM bills WHERE id = :id LIMIT 1")
    suspend fun getBillByIdOnce(id: Long): BillEntity?

    @Query("SELECT * FROM bills WHERE partyTransactionId = :txId LIMIT 1")
    suspend fun getBillByPartyTransactionIdOnce(txId: Long): BillEntity?

    @Query("SELECT * FROM bills WHERE businessId = :businessId AND partyId = :partyId ORDER BY timestamp ASC")
    suspend fun getBillsForPartyAllOnce(businessId: Long, partyId: Long): List<BillEntity>

    @Query("SELECT * FROM bills WHERE businessId = :businessId AND partyId = :partyId AND isDeleted = 0 ORDER BY timestamp ASC")
    suspend fun getBillsForPartyOnce(businessId: Long, partyId: Long): List<BillEntity>

    @Query("UPDATE bills SET partyTransactionId = :txId WHERE id = :billId")
    suspend fun setPartyTransactionId(billId: Long, txId: Long)

    @Query("SELECT * FROM bills WHERE businessId = :businessId AND isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeletedBills(businessId: Long): Flow<List<BillEntity>>

    @Query("SELECT COALESCE(MAX(billNumber), 0) FROM bills WHERE businessId = :businessId AND paymentMode != 'PAYMENT_REQUEST'")
    suspend fun getMaxRegularBillNumber(businessId: Long): Int

    @Query("SELECT COALESCE(MAX(billNumber), 0) FROM bills WHERE businessId = :businessId AND paymentMode = 'PAYMENT_REQUEST'")
    suspend fun getMaxTotalBillNumber(businessId: Long): Int

    @Query("SELECT * FROM bill_items WHERE billId = :billId ORDER BY id ASC")
    fun getItemsForBill(billId: Long): Flow<List<BillItemEntity>>

    @Query("SELECT * FROM bill_items WHERE billId = :billId ORDER BY id ASC")
    suspend fun getItemsForBillOnce(billId: Long): List<BillItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillEntity): Long

    @Update
    suspend fun updateBill(bill: BillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBillItems(items: List<BillItemEntity>)

    @Query("DELETE FROM bill_items WHERE billId = :billId")
    suspend fun deleteItemsForBill(billId: Long)

    @Query("UPDATE bills SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE bills SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM bills WHERE id = :id")
    suspend fun deleteForever(id: Long)
}

@Dao
interface StaffDao {
    @Query("SELECT * FROM staff WHERE businessId = :businessId AND isDeleted = 0 ORDER BY name ASC")
    fun getStaff(businessId: Long): Flow<List<StaffEntity>>

    @Query("SELECT * FROM staff WHERE businessId = :businessId AND isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeletedStaff(businessId: Long): Flow<List<StaffEntity>>

    @Query("SELECT * FROM attendance WHERE businessId = :businessId AND dateKey = :dateKey")
    fun getAttendanceForDate(businessId: Long, dateKey: String): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE businessId = :businessId AND staffId = :staffId AND dateKey = :dateKey LIMIT 1")
    suspend fun getAttendanceRecord(businessId: Long, staffId: Long, dateKey: String): AttendanceEntity?

    @Query("SELECT * FROM attendance WHERE businessId = :businessId")
    fun getAllAttendance(businessId: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM salary_payments WHERE businessId = :businessId ORDER BY timestamp DESC")
    fun getSalaryPayments(businessId: Long): Flow<List<SalaryPaymentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStaff(staff: StaffEntity): Long

    @Update
    suspend fun updateStaff(staff: StaffEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttendance(attendance: AttendanceEntity): Long

    @Update
    suspend fun updateAttendance(attendance: AttendanceEntity)

    @Query("DELETE FROM attendance WHERE businessId = :businessId AND staffId = :staffId AND dateKey = :dateKey")
    suspend fun deleteAttendanceRecord(businessId: Long, staffId: Long, dateKey: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSalaryPayment(payment: SalaryPaymentEntity): Long

    @Query("UPDATE staff SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE staff SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM staff WHERE id = :id")
    suspend fun deleteForever(id: Long)
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses WHERE businessId = :businessId AND isDeleted = 0 ORDER BY timestamp DESC")
    fun getExpenses(businessId: Long): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses WHERE businessId = :businessId AND isDeleted = 1 ORDER BY deletedAt DESC")
    fun getDeletedExpenses(businessId: Long): Flow<List<ExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(expense: ExpenseEntity): Long

    @Update
    suspend fun update(expense: ExpenseEntity)

    @Query("UPDATE expenses SET isDeleted = 1, deletedAt = :deletedAt WHERE id = :id")
    suspend fun softDelete(id: Long, deletedAt: Long = System.currentTimeMillis())

    @Query("UPDATE expenses SET isDeleted = 0, deletedAt = NULL WHERE id = :id")
    suspend fun restore(id: Long)

    @Query("DELETE FROM expenses WHERE id = :id")
    suspend fun deleteForever(id: Long)
}

@Dao
interface PaymentAccountDao {
    @Query("SELECT * FROM payment_accounts WHERE businessId = :businessId ORDER BY createdAt ASC, id ASC")
    fun getAllAccounts(businessId: Long): Flow<List<PaymentAccountEntity>>

    @Query("SELECT * FROM payment_accounts WHERE businessId = :businessId AND partyId IS NULL ORDER BY createdAt ASC, id ASC")
    fun getOwnAccounts(businessId: Long): Flow<List<PaymentAccountEntity>>

    @Query("SELECT * FROM payment_accounts WHERE businessId = :businessId AND partyId IS NULL ORDER BY createdAt ASC, id ASC")
    suspend fun getOwnAccountsOnce(businessId: Long): List<PaymentAccountEntity>

    @Query("SELECT * FROM payment_accounts WHERE partyId = :partyId ORDER BY createdAt ASC, id ASC")
    fun getAccountsForParty(partyId: Long): Flow<List<PaymentAccountEntity>>

    @Query("SELECT * FROM payment_accounts WHERE partyId = :partyId ORDER BY createdAt ASC, id ASC")
    suspend fun getAccountsForPartyOnce(partyId: Long): List<PaymentAccountEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: PaymentAccountEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(accounts: List<PaymentAccountEntity>)

    @Update
    suspend fun update(account: PaymentAccountEntity)

    @Delete
    suspend fun delete(account: PaymentAccountEntity)

    @Query("DELETE FROM payment_accounts WHERE partyId = :partyId")
    suspend fun deleteForParty(partyId: Long)
}

