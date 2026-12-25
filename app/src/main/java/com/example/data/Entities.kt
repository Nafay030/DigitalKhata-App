package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

object PartyType {
    const val CUSTOMER = "CUSTOMER"
    const val SUPPLIER = "SUPPLIER"
    const val BANK = "BANK"
}

object PartyTxType {
    const val GAVE = "GAVE" // You Gave / Bank Out
    const val GOT = "GOT"   // You Got / Bank In
}

object CashTxType {
    const val IN = "IN"
    const val OUT = "OUT"
}

object StockMoveType {
    const val IN = "IN"
    const val OUT = "OUT"
}

object AttendanceStatus {
    const val PRESENT = "P"
    const val ABSENT = "A"
    const val LEAVE = "L"
}

object BillPaymentMode {
    const val CASH_IN = "CASH_IN"
    const val CREDIT = "CREDIT"
    const val PARTIAL = "PARTIAL"
    const val PAYMENT_REQUEST = "PAYMENT_REQUEST"
    const val PURCHASE = "PURCHASE"
}

@Entity(tableName = "businesses")
data class BusinessEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val ownerName: String = "",
    val phone: String = "",
    val address: String = "",
    val category: String = "Retailer",
    val cardTemplate: Int = 0, // 0 = Mandala, 1 = Gold Wave, 2 = Navy Geo, 3 = Custom Background
    val cardBgPath: String = "",
    val cardHeaderOffsetX: Float = 0f,
    val cardHeaderOffsetY: Float = 0f,
    val cardFooterOffsetX: Float = 0f,
    val cardFooterOffsetY: Float = 0f,
    val cardLightText: Boolean = true,
    val cardExtraTextsJson: String = "[]",
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class BusinessCardTextItem(
    val id: String,
    val text: String,
    val x: Float = 0.50f,
    val y: Float = 0.72f,
    val fontSize: Float = 26f,
    val isBold: Boolean = false
)

object BusinessCardTextCodec {
    fun decode(json: String): List<BusinessCardTextItem> {
        if (json.isBlank() || json == "[]") return emptyList()
        return try {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "")
                    if (text.isBlank()) continue
                    add(
                        BusinessCardTextItem(
                            id = obj.optString("id", "txt_$i"),
                            text = text,
                            x = obj.optDouble("x", 0.50).toFloat().coerceIn(0.08f, 0.92f),
                            y = obj.optDouble("y", 0.72).toFloat().coerceIn(0.08f, 0.92f),
                            fontSize = obj.optDouble("fontSize", 26.0).toFloat().coerceIn(14f, 64f),
                            isBold = obj.optBoolean("isBold", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encode(items: List<BusinessCardTextItem>): String {
        return try {
            val arr = org.json.JSONArray()
            items.forEach { item ->
                if (item.text.isNotBlank()) {
                    arr.put(
                        org.json.JSONObject().apply {
                            put("id", item.id)
                            put("text", item.text)
                            put("x", item.x.toDouble())
                            put("y", item.y.toDouble())
                            put("fontSize", item.fontSize.toDouble())
                            put("isBold", item.isBold)
                        }
                    )
                }
            }
            arr.toString()
        } catch (_: Exception) {
            "[]"
        }
    }
}

@Entity(tableName = "parties")
data class PartyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val name: String,
    val phone: String = "",
    val accountNumber: String = "", // Used for Banks
    val type: String = PartyType.CUSTOMER,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(tableName = "party_transactions")
data class PartyTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val partyId: Long,
    val amount: Double,
    val type: String, // GAVE or GOT
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(tableName = "cash_entries")
data class CashEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val amount: Double,
    val type: String, // IN or OUT
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val partyTransactionId: Long? = null
)

@Entity(tableName = "stock_items")
data class StockItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val name: String,
    val unit: String = "Pieces (pcs)",
    val quantity: Double = 0.0,
    val purchasePrice: Double = 0.0,
    val salePrice: Double = 0.0,
    val lowStockThreshold: Double = 5.0,
    val category: String = "",
    val barcode: String = "",
    val photoPath: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(tableName = "custom_units")
data class CustomUnitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val label: String,
    val createdAt: Long = System.currentTimeMillis()
)

object StockDefaults {
    val units = listOf(
        "Pieces (pcs)", "Bags (bags)", "Bundle (bdl)",
        "Kilogram (kg)", "Gram (gm)", "Milligram (mg)",
        "Litre (ltr)", "Meter (m)", "Tola (tola)",
        "Foot (ft)", "Box (box)", "Packet (pkt)",
        "Carton (ctn)", "Dozen (dzn)", "Rim (rim)",
        "Bottles (btl)", "Pound (lbs)", "Roll (roll)",
        "Gallon (gln)", "Quarter (qtr)", "Can (can)",
        "Than (than)", "Mann (mann)", "Ton (ton)",
        "Crate (crt)", "Yards (yd)", "Hours (hrs)",
        "Quintal (qtl)"
    )

    val categories = listOf(
        "General", "Groceries", "Electronics", "Clothing",
        "Beverages", "Cosmetics", "Hardware", "Medicines",
        "Stationery", "Spare Parts", "Dairy", "Bakery", "Other"
    )
}

@Entity(tableName = "stock_movements")
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val itemId: Long,
    val type: String, // IN or OUT
    val quantity: Double,
    val unitPrice: Double = 0.0,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "item_ingredients")
data class ItemIngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val parentItemId: Long,
    val ingredientItemId: Long,
    val quantityRequired: Double
)

object StockRecipeHelper {
    /**
     * Returns the maximum whole units of [itemId] that can be made from current ingredient stock,
     * or null if [itemId] has no recipe (is a regular stock item).
     */
    fun canMakeUnits(
        itemId: Long,
        itemsById: Map<Long, StockItemEntity>,
        ingredientsByParent: Map<Long, List<ItemIngredientEntity>>,
        visited: Set<Long> = emptySet()
    ): Double? {
        if (itemId in visited) return null
        val recipe = ingredientsByParent[itemId].orEmpty().filter { it.quantityRequired > 0.0 }
        if (recipe.isEmpty()) return null
        val nextVisited = visited + itemId
        return recipe.minOfOrNull { ing ->
            val avail = canMakeUnits(ing.ingredientItemId, itemsById, ingredientsByParent, nextVisited)
                ?: itemsById[ing.ingredientItemId]?.quantity
                ?: 0.0
            kotlin.math.floor((avail / ing.quantityRequired).coerceAtLeast(0.0) + 1e-9)
        } ?: 0.0
    }
}

@Entity(tableName = "bills")
data class BillEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val billNumber: Int,
    val partyId: Long? = null,
    val partyTransactionId: Long? = null,
    val customerName: String = "",
    val subtotal: Double = 0.0,
    val taxPercent: Double = 0.0,
    val discountPercent: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paymentMode: String = BillPaymentMode.CASH_IN,
    val notes: String = "",
    val terms: String = "",
    val colorIndex: Int = 0, // Invoice accent color preset
    val paymentBankName: String = "",
    val paymentAccountTitle: String = "",
    val paymentAccountNumber: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

fun BillEntity.displayCode(withSpace: Boolean = false): String {
    val prefix = if (paymentMode == BillPaymentMode.PAYMENT_REQUEST) "Total" else "Bill"
    return if (withSpace) "$prefix #$billNumber" else "$prefix#$billNumber"
}

object BillPaymentStatusHelper {
    private val legacyBillNumRegex = Regex("^Bill\\s*#(\\d+)", RegexOption.IGNORE_CASE)

    /**
     * Computes IDs of all bills that are fully paid based on actual party ledger transactions
     * using FIFO allocation (oldest unpaid bills get paid first).
     */
    fun computePaidBillIds(
        parties: List<PartyEntity>,
        allTransactions: List<PartyTransactionEntity>,
        bills: List<BillEntity>
    ): Set<Long> {
        val paidIds = mutableSetOf<Long>()
        val partiesById = parties.associateBy { it.id }
        val txsByParty = allTransactions.filter { !it.isDeleted }.groupBy { it.partyId }
        val billsByParty = bills.filter { !it.isDeleted && it.partyId != null }.groupBy { it.partyId!! }

        // Direct cash bills are always paid immediately.
        bills.filter { !it.isDeleted && it.paymentMode == BillPaymentMode.CASH_IN }
            .forEach { paidIds.add(it.id) }

        for ((partyId, partyBills) in billsByParty) {
            val party = partiesById[partyId] ?: continue
            val txs = txsByParty[partyId].orEmpty().sortedBy { it.timestamp }

            if (party.type == PartyType.CUSTOMER) {
                val chargeTxs = txs.filter { it.type == PartyTxType.GAVE }
                val totalCharged = chargeTxs.sumOf { it.amount }
                val totalPaid = txs.filter { it.type == PartyTxType.GOT }.sumOf { it.amount }
                val netDue = totalCharged - totalPaid

                val customerBills = partyBills.filter { it.paymentMode != BillPaymentMode.PURCHASE }
                if (totalCharged > 0.0 && netDue <= 0.01) {
                    customerBills.forEach { paidIds.add(it.id) }
                    continue
                }

                val saleBills = customerBills.filter {
                    it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                        it.paymentMode != BillPaymentMode.CASH_IN
                }
                var remainingPaid = totalPaid
                val matchedBillIds = mutableSetOf<Long>()
                for (tx in chargeTxs) {
                    if (remainingPaid >= tx.amount - 0.01) {
                        remainingPaid = (remainingPaid - tx.amount).coerceAtLeast(0.0)
                        val matched = matchBillToTx(tx, saleBills, matchedBillIds)
                        if (matched != null) {
                            matchedBillIds.add(matched.id)
                            paidIds.add(matched.id)
                        }
                    } else {
                        break
                    }
                }
            } else if (party.type == PartyType.SUPPLIER) {
                val chargeTxs = txs.filter { it.type == PartyTxType.GOT }
                val totalCharged = chargeTxs.sumOf { it.amount }
                val totalPaid = txs.filter { it.type == PartyTxType.GAVE }.sumOf { it.amount }
                val netDue = totalCharged - totalPaid

                val supplierBills = partyBills.filter {
                    it.paymentMode == BillPaymentMode.PURCHASE ||
                        it.paymentMode == BillPaymentMode.PAYMENT_REQUEST
                }
                if (totalCharged > 0.0 && netDue <= 0.01) {
                    supplierBills.forEach { paidIds.add(it.id) }
                    continue
                }

                val purchaseBills = supplierBills.filter { it.paymentMode == BillPaymentMode.PURCHASE }
                var remainingPaid = totalPaid
                val matchedBillIds = mutableSetOf<Long>()
                for (tx in chargeTxs) {
                    if (remainingPaid >= tx.amount - 0.01) {
                        remainingPaid = (remainingPaid - tx.amount).coerceAtLeast(0.0)
                        val matched = matchBillToTx(tx, purchaseBills, matchedBillIds)
                        if (matched != null) {
                            matchedBillIds.add(matched.id)
                            paidIds.add(matched.id)
                        }
                    } else {
                        break
                    }
                }
            }
        }
        return paidIds
    }

    /**
     * Computes the exact remaining unpaid amount for a single bill using FIFO allocation
     * across the linked party's ledger transactions. Returns 0.0 if already paid or unlinked.
     */
    fun computePendingAmountForBill(
        bill: BillEntity,
        party: PartyEntity?,
        partyTransactions: List<PartyTransactionEntity>,
        partyBills: List<BillEntity>
    ): Double {
        if (bill.isDeleted || bill.paymentMode == BillPaymentMode.CASH_IN || party == null) return 0.0
        val txs = partyTransactions.filter { !it.isDeleted && it.partyId == party.id }.sortedBy { it.timestamp }
        val activeBills = partyBills.filter { !it.isDeleted && it.partyId == party.id }

        if (party.type == PartyType.CUSTOMER) {
            val chargeTxs = txs.filter { it.type == PartyTxType.GAVE }
            val totalCharged = chargeTxs.sumOf { it.amount }
            val totalPaid = txs.filter { it.type == PartyTxType.GOT }.sumOf { it.amount }
            val netDue = (totalCharged - totalPaid).coerceAtLeast(0.0)
            if (bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST) return netDue
            if (totalCharged > 0.0 && netDue <= 0.01) return 0.0

            val saleBills = activeBills.filter {
                it.paymentMode != BillPaymentMode.PAYMENT_REQUEST &&
                    it.paymentMode != BillPaymentMode.CASH_IN &&
                    it.paymentMode != BillPaymentMode.PURCHASE
            }
            var remainingPaid = totalPaid
            val usedIds = mutableSetOf<Long>()
            for (tx in chargeTxs) {
                val matched = matchBillToTx(tx, saleBills, usedIds)
                if (matched != null) usedIds.add(matched.id)
                val covered = minOf(remainingPaid, tx.amount)
                if (matched?.id == bill.id) {
                    return (tx.amount - covered).coerceAtLeast(0.0)
                }
                remainingPaid = (remainingPaid - tx.amount).coerceAtLeast(0.0)
            }
            return if (bill.grandTotal > 0.0) minOf(bill.grandTotal, if (totalCharged > 0.0) netDue else bill.grandTotal) else 0.0
        } else if (party.type == PartyType.SUPPLIER) {
            val chargeTxs = txs.filter { it.type == PartyTxType.GOT }
            val totalCharged = chargeTxs.sumOf { it.amount }
            val totalPaid = txs.filter { it.type == PartyTxType.GAVE }.sumOf { it.amount }
            val netDue = (totalCharged - totalPaid).coerceAtLeast(0.0)
            if (bill.paymentMode == BillPaymentMode.PAYMENT_REQUEST) return netDue
            if (totalCharged > 0.0 && netDue <= 0.01) return 0.0

            val purchaseBills = activeBills.filter { it.paymentMode == BillPaymentMode.PURCHASE }
            var remainingPaid = totalPaid
            val usedIds = mutableSetOf<Long>()
            for (tx in chargeTxs) {
                val matched = matchBillToTx(tx, purchaseBills, usedIds)
                if (matched != null) usedIds.add(matched.id)
                val covered = minOf(remainingPaid, tx.amount)
                if (matched?.id == bill.id) {
                    return (tx.amount - covered).coerceAtLeast(0.0)
                }
                remainingPaid = (remainingPaid - tx.amount).coerceAtLeast(0.0)
            }
            return if (bill.grandTotal > 0.0) minOf(bill.grandTotal, if (totalCharged > 0.0) netDue else bill.grandTotal) else 0.0
        }
        return 0.0
    }

    private fun matchBillToTx(
        tx: PartyTransactionEntity,
        candidates: List<BillEntity>,
        usedIds: Set<Long>
    ): BillEntity? {
        return candidates.firstOrNull {
            it.id !in usedIds &&
                it.timestamp == tx.timestamp &&
                kotlin.math.abs(it.grandTotal - tx.amount) < 0.01
        } ?: candidates.firstOrNull {
            it.id !in usedIds && it.timestamp == tx.timestamp
        } ?: legacyBillNumRegex.find(tx.note.trim())?.groupValues?.getOrNull(1)?.toIntOrNull()?.let { num ->
            candidates.firstOrNull { it.id !in usedIds && it.billNumber == num }
        } ?: candidates.firstOrNull {
            it.id !in usedIds &&
                kotlin.math.abs(it.grandTotal - tx.amount) < 0.01 &&
                kotlin.math.abs(it.timestamp - tx.timestamp) <= 60_000L
        }
    }
}

@Entity(tableName = "payment_accounts")
data class PaymentAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val partyId: Long? = null, // null = user's own receiving account, non-null = customer/supplier account
    val bankName: String,
    val accountHolderName: String,
    val accountNumber: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "bill_items")
data class BillItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billId: Long,
    val description: String,
    val quantity: Double,
    val unitPrice: Double,
    val total: Double
)

@Entity(tableName = "staff")
data class StaffEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val name: String,
    val role: String = "Staff",
    val phone: String = "",
    val monthlySalary: Double = 0.0,
    val paidThisMonth: Double = 0.0,
    val createdAt: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)

@Entity(tableName = "attendance")
data class AttendanceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val staffId: Long,
    val dateKey: String, // yyyy-MM-dd
    val status: String // P, A, L
)

@Entity(tableName = "salary_payments")
data class SalaryPaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val staffId: Long,
    val amount: Double,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "expenses")
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val businessId: Long,
    val title: String,
    val category: String = "Other",
    val amount: Double,
    val paymentMode: String = "Cash",
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
)
