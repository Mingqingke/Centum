package com.centum.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ExpenseDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(e: Expense): Long

    @Query("SELECT * FROM expense ORDER BY at DESC, id DESC")
    fun allFlow(): Flow<List<Expense>>

    @Query("SELECT * FROM expense ORDER BY at DESC, id DESC")
    suspend fun all(): List<Expense>

    @Query("SELECT * FROM expense WHERE at >= :from AND at < :to ORDER BY at DESC, id DESC")
    suspend fun range(from: Long, to: Long): List<Expense>

    @Query("SELECT COALESCE(SUM(amountFen), 0) FROM expense WHERE voided = 0 AND at >= :from AND at < :to")
    suspend fun spentBetween(from: Long, to: Long): Int

    @Query("UPDATE expense SET voided = 1, voidReason = :reason WHERE id = :id AND voided = 0")
    suspend fun voidExpense(id: Long, reason: String): Int

    @Query("SELECT * FROM expense WHERE id = :id")
    suspend fun byId(id: Long): Expense?
}

@Dao
interface LimitDao {
    @Query("SELECT * FROM limit_rule ORDER BY monthKey ASC")
    fun allFlow(): Flow<List<LimitRule>>

    @Query("SELECT limitFen FROM limit_rule WHERE monthKey <= :monthKey ORDER BY monthKey DESC LIMIT 1")
    suspend fun limitFor(monthKey: Int): Int?

    @Query("SELECT limitFen FROM limit_rule WHERE monthKey = :monthKey LIMIT 1")
    suspend fun exact(monthKey: Int): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(rule: LimitRule)
}

@Dao
interface ReleaseDao {
    @Query("SELECT * FROM release_log ORDER BY at DESC")
    fun allFlow(): Flow<List<ReleaseLog>>

    @Query("SELECT * FROM release_log ORDER BY at DESC")
    suspend fun all(): List<ReleaseLog>

    @Query("SELECT * FROM release_log WHERE monthKey = :monthKey ORDER BY at DESC LIMIT 1")
    suspend fun latestFor(monthKey: Int): ReleaseLog?

    @Query("SELECT COUNT(*) FROM release_log WHERE monthKey = :monthKey")
    suspend fun countFor(monthKey: Int): Int

    @Insert
    suspend fun insert(r: ReleaseLog): Long

    @Query("UPDATE release_log SET expenseId = :expenseId WHERE id = :id")
    suspend fun attach(id: Long, expenseId: Long)
}
