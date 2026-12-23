package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.model.ExpenseEntity
import com.example.data.model.ManualDueEntity
import com.example.data.model.OrderEntity
import com.example.data.model.PaymentRecordEntity
import com.example.data.model.ShopSettingsEntity

@Database(
    entities = [
        OrderEntity::class,
        ExpenseEntity::class,
        ManualDueEntity::class,
        PaymentRecordEntity::class,
        ShopSettingsEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class SmartHisabDatabase : RoomDatabase() {
    abstract fun dao(): SmartHisabDao

    companion object {
        @Volatile
        private var INSTANCE: SmartHisabDatabase? = null

        fun getInstance(context: Context): SmartHisabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SmartHisabDatabase::class.java,
                    "smart_hisab_db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
