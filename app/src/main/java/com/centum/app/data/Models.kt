package com.centum.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "expense", indices = [Index(value = ["dedupeKey"], unique = true)])
data class Expense(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amountFen: Int,
    /** 交易时间（可信时钟） */
    val at: Long,
    val note: String = "",
    /** MANUAL 手动 / WECHAT 通知自动 */
    val source: String = "MANUAL",
    val dedupeKey: String = "",
    /** 作废标记：记录永不删除 */
    val voided: Boolean = false,
    val voidReason: String = "",
    /** 紧急放行产生的支出 */
    val emergency: Boolean = false,
    val emergencyReason: String = "",
    val createdAt: Long = 0,
)

@Entity(tableName = "limit_rule")
data class LimitRule(
    @PrimaryKey val monthKey: Int,
    val limitFen: Int,
    val createdAt: Long,
)

@Entity(tableName = "release_log")
data class ReleaseLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthKey: Int,
    val reason: String,
    val at: Long,
    val expenseId: Long = 0,
)
