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
    val isActive: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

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
    val deletedAt: Long? = null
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
    val customerName: String = "",
    val subtotal: Double = 0.0,
    val taxPercent: Double = 0.0,
    val discountPercent: Double = 0.0,
    val grandTotal: Double = 0.0,
    val paymentMode: String = BillPaymentMode.CASH_IN,
    val notes: String = "",
    val terms: String = "",
    val colorIndex: Int = 0, // Invoice accent color preset
    val timestamp: Long = System.currentTimeMillis(),
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null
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
