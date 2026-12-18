package com.offlinepay.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.offlinepay.data.local.dao.PayeeDao
import com.offlinepay.data.local.dao.TransactionDao
import com.offlinepay.data.local.entity.PayeeEntity
import com.offlinepay.data.local.entity.TransactionEntity

@Database(
    entities = [
        TransactionEntity::class,
        PayeeEntity::class
    ],
    version = 4,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun payeeDao(): PayeeDao

    companion object {
        val migration3To4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE transactions ADD COLUMN confirmedAt INTEGER")
                db.execSQL("ALTER TABLE transactions ADD COLUMN deferred INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN pending INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE transactions ADD COLUMN trustOnConfirmation INTEGER NOT NULL DEFAULT 0")
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "offlinepay.db"
                ).addMigrations(migration3To4).fallbackToDestructiveMigrationFrom(1, 2).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
