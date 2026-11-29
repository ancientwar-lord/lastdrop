package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.data.model.CreditTransactionEntity
import com.example.data.model.CycleEntity
import com.example.data.model.PlanEntity
import com.example.data.model.ProviderEntity
import com.example.data.model.QuotaEntity
import com.example.data.model.ServiceEntity

@Database(
    entities = [
        ProviderEntity::class,
        PlanEntity::class,
        ServiceEntity::class,
        QuotaEntity::class,
        CycleEntity::class,
        CreditTransactionEntity::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun subscriptionDao(): SubscriptionDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "subscription_tracker_database"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
