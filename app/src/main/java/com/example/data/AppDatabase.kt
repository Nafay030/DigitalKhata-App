package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BusinessEntity::class,
        PartyEntity::class,
        PartyTransactionEntity::class,
        CashEntryEntity::class,
        StockItemEntity::class,
        StockMovementEntity::class,
        BillEntity::class,
        BillItemEntity::class,
        StaffEntity::class,
        AttendanceEntity::class,
        SalaryPaymentEntity::class,
        ExpenseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun businessDao(): BusinessDao
    abstract fun partyDao(): PartyDao
    abstract fun cashDao(): CashDao
    abstract fun stockDao(): StockDao
    abstract fun billDao(): BillDao
    abstract fun staffDao(): StaffDao
    abstract fun expenseDao(): ExpenseDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "digital_khata_offline.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
