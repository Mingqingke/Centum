package com.centum.app.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [Expense::class, LimitRule::class, ReleaseLog::class],
    version = 1,
    exportSchema = false,
)
abstract class CentumDb : RoomDatabase() {
    abstract fun expenseDao(): ExpenseDao
    abstract fun limitDao(): LimitDao
    abstract fun releaseDao(): ReleaseDao
}
