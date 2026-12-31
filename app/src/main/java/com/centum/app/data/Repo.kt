package com.centum.app.data

import android.content.Context
import android.os.SystemClock
import androidx.room.Room
import com.centum.app.core.AppPrefs
import com.centum.app.core.LimitMath
import com.centum.app.core.Money
import com.centum.app.core.MonthClock
import com.centum.app.core.Notifier
import com.centum.app.core.TimeX
import com.centum.app.widget.WidgetUpdater
import kotlinx.coroutines.flow.Flow

data class GuardSnapshot(
    val monthKey: Int,
    val spentFen: Int,
    val limitFen: Int,
    val atElapsed: Long,
) {
    val over: Boolean get() = LimitMath.isOver(spentFen, limitFen)
    val leftFen: Int get() = LimitMath.kept(limitFen, spentFen)
    val level: Int get() = LimitMath.level(spentFen, limitFen)
}

data class LimitInfo(
    val monthKey: Int,
    val currentFen: Int,
    val nextMonthKey: Int,
    val pendingFen: Int,
    val hasPending: Boolean,
)

object Repo {
    const val RELEASE_WINDOW_MS = 3 * 60 * 1000L

    private lateinit var app: Context
    private lateinit var expenseDao: ExpenseDao
    private lateinit var limitDao: LimitDao
    private lateinit var releaseDao: ReleaseDao

    fun init(context: Context) {
        app = context.applicationContext
        val db = Room.databaseBuilder(app, CentumDb::class.java, "centum.db").build()
        expenseDao = db.expenseDao()
        limitDao = db.limitDao()
        releaseDao = db.releaseDao()
    }

    private fun bump() {
        WidgetUpdater.update(app)
    }

    fun expensesFlow(): Flow<List<Expense>> = expenseDao.allFlow()
    fun limitsFlow(): Flow<List<LimitRule>> = limitDao.allFlow()
    fun releasesFlow(): Flow<List<ReleaseLog>> = releaseDao.allFlow()

    suspend fun guardNow(): GuardSnapshot {
        val st = MonthClock.tick()
        val limit = limitDao.limitFor(st.monthKey) ?: LimitMath.DEFAULT_LIMIT_FEN
        val spent = expenseDao.spentBetween(TimeX.startOf(st.monthKey), TimeX.endOf(st.monthKey))
        return GuardSnapshot(st.monthKey, spent, limit, SystemClock.elapsedRealtime())
    }

    /** 返回 -1 表示重复通知被忽略 */
    suspend fun addExpense(amountFen: Int, note: String, source: String, dedupeKey: String? = null): Long {
        if (amountFen <= 0) return -1L
        val now = MonthClock.trustedNow()
        val relId = AppPrefs.releaseLogId
        val inWindow = relId > 0L && System.currentTimeMillis() <= AppPrefs.releaseUntil
        val e = Expense(
            amountFen = amountFen,
            at = now,
            note = note.trim().take(40),
            source = source,
            dedupeKey = dedupeKey ?: "m-$now-${System.nanoTime()}",
            emergency = inWindow,
            emergencyReason = if (inWindow) AppPrefs.releaseReason else "",
            createdAt = System.currentTimeMillis(),
        )
        val id = expenseDao.insert(e)
        if (id < 0L) return -1L
        if (inWindow) {
            releaseDao.attach(relId, id)
            AppPrefs.releaseUntil = 0L
            AppPrefs.releaseLogId = 0L
        }
        bump()
        afterAdd()
        return id
    }

    private suspend fun afterAdd() {
        val s = guardNow()
        val limit = s.limitFen
        if (limit <= 0) return
        val pct = s.spentFen * 100.0 / limit
        if (pct >= 80.0 && AppPrefs.alert80Month != s.monthKey) {
            AppPrefs.alert80Month = s.monthKey
            Notifier.alert(
                app,
                "本月已花到 80%",
                "已花 ${Money.symbol(s.spentFen)} 还剩 ${Money.symbol(s.leftFen)}",
            )
        }
        if (pct >= 90.0 && AppPrefs.alert90Month != s.monthKey) {
            AppPrefs.alert90Month = s.monthKey
            Notifier.alert(
                app,
                "本月已花到 90%",
                "已花 ${Money.symbol(s.spentFen)} 还剩 ${Money.symbol(s.leftFen)}",
            )
        }
    }

    suspend fun voidExpense(id: Long, reason: String): Boolean {
        val n = expenseDao.voidExpense(id, reason.trim().ifBlank { "未填理由" })
        if (n > 0) bump()
        return n > 0
    }

    suspend fun limitInfo(): LimitInfo {
        val m = MonthClock.tick().monthKey
        val cur = limitDao.limitFor(m) ?: LimitMath.DEFAULT_LIMIT_FEN
        val nextKey = TimeX.nextMonthKey(m)
        val exactNext = limitDao.exact(nextKey)
        return LimitInfo(
            monthKey = m,
            currentFen = cur,
            nextMonthKey = nextKey,
            pendingFen = exactNext ?: cur,
            hasPending = exactNext != null && exactNext != cur,
        )
    }

    /** 改限额只写「下个月」那一行，下月 1 号起生效 */
    suspend fun setNextMonthLimit(fen: Int): Int {
        val m = MonthClock.tick().monthKey
        val target = TimeX.nextMonthKey(m)
        limitDao.put(LimitRule(target, fen, System.currentTimeMillis()))
        bump()
        return target
    }

    /** 该月是否已经用过紧急放行 */
    suspend fun releaseUsed(monthKey: Int): Boolean = releaseDao.countFor(monthKey) > 0

    suspend fun grantRelease(reason: String): Boolean {
        val m = MonthClock.tick().monthKey
        if (releaseDao.countFor(m) > 0) return false
        val text = reason.trim().ifBlank { "未填理由" }
        val now = System.currentTimeMillis()
        val id = releaseDao.insert(ReleaseLog(monthKey = m, reason = text, at = now))
        AppPrefs.releaseLogId = id
        AppPrefs.releaseReason = text
        AppPrefs.releaseUntil = now + RELEASE_WINDOW_MS
        return true
    }

    /** 放行有效期（只对紧接着的一笔支出生效） */
    fun releaseActive(): Boolean =
        AppPrefs.releaseLogId > 0L && System.currentTimeMillis() <= AppPrefs.releaseUntil

    suspend fun expensesInMonth(monthKey: Int): List<Expense> =
        expenseDao.range(TimeX.startOf(monthKey), TimeX.endOf(monthKey))

    suspend fun allExpenses(): List<Expense> = expenseDao.all()

    suspend fun allReleases(): List<ReleaseLog> = releaseDao.all()

    suspend fun releaseForMonth(monthKey: Int): ReleaseLog? = releaseDao.latestFor(monthKey)
}
