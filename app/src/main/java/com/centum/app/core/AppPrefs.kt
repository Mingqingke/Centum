package com.centum.app.core

import android.content.Context
import android.content.SharedPreferences

object AppPrefs {
    private var sp: SharedPreferences? = null

    fun init(context: Context) {
        if (sp == null) sp = context.applicationContext.getSharedPreferences("centum", Context.MODE_PRIVATE)
    }

    private val p: SharedPreferences get() = sp!!

    // ---- 时钟锚点与防篡改 ----
    var anchorWall: Long
        get() = p.getLong("anchorWall", 0L)
        set(v) { p.edit().putLong("anchorWall", v).apply() }

    var anchorElapsed: Long
        get() = p.getLong("anchorElapsed", 0L)
        set(v) { p.edit().putLong("anchorElapsed", v).apply() }

    var highWaterMonth: Int
        get() = p.getInt("highWaterMonth", 0)
        set(v) { p.edit().putInt("highWaterMonth", v).apply() }

    var lastSkew: Long
        get() = p.getLong("lastSkew", 0L)
        set(v) { p.edit().putLong("lastSkew", v).apply() }

    var tamperCount: Int
        get() = p.getInt("tamperCount", 0)
        set(v) { p.edit().putInt("tamperCount", v).apply() }

    var tamperAt: Long
        get() = p.getLong("tamperAt", 0L)
        set(v) { p.edit().putLong("tamperAt", v).apply() }

    var tamperNote: String
        get() = p.getString("tamperNote", "").orEmpty()
        set(v) { p.edit().putString("tamperNote", v).apply() }

    // ---- 提醒阈值（每自然月各一次） ----
    var alert80Month: Int
        get() = p.getInt("alert80Month", 0)
        set(v) { p.edit().putInt("alert80Month", v).apply() }

    var alert90Month: Int
        get() = p.getInt("alert90Month", 0)
        set(v) { p.edit().putInt("alert90Month", v).apply() }

    // ---- 紧急放行 ----
    var releaseUntil: Long
        get() = p.getLong("releaseUntil", 0L)
        set(v) { p.edit().putLong("releaseUntil", v).apply() }

    var releaseReason: String
        get() = p.getString("releaseReason", "").orEmpty()
        set(v) { p.edit().putString("releaseReason", v).apply() }

    var releaseLogId: Long
        get() = p.getLong("releaseLogId", 0L)
        set(v) { p.edit().putLong("releaseLogId", v).apply() }

    // ---- 开关与引导 ----
    var onboarded: Boolean
        get() = p.getBoolean("onboarded", false)
        set(v) { p.edit().putBoolean("onboarded", v).apply() }

    var guardEnabled: Boolean
        get() = p.getBoolean("guardEnabled", true)
        set(v) { p.edit().putBoolean("guardEnabled", v).apply() }

    var autoBookEnabled: Boolean
        get() = p.getBoolean("autoBookEnabled", true)
        set(v) { p.edit().putBoolean("autoBookEnabled", v).apply() }

    // ---- 改限额验证密码 ----
    var pinHash: String
        get() = p.getString("pinHash", "").orEmpty()
        set(v) { p.edit().putString("pinHash", v).apply() }

    var pinSalt: String
        get() = p.getString("pinSalt", "").orEmpty()
        set(v) { p.edit().putString("pinSalt", v).apply() }

    // ---- 运行轨迹 ----
    var installMonth: Int
        get() = p.getInt("installMonth", 0)
        set(v) { p.edit().putInt("installMonth", v).apply() }

    var lastRunAt: Long
        get() = p.getLong("lastRunAt", 0L)
        set(v) { p.edit().putLong("lastRunAt", v).apply() }

    // ---- 拦截计数 ----
    var blockMonth: Int
        get() = p.getInt("blockMonth", 0)
        set(v) { p.edit().putInt("blockMonth", v).apply() }

    var blockCount: Int
        get() = p.getInt("blockCount", 0)
        set(v) { p.edit().putInt("blockCount", v).apply() }

    // ---- 自检日志 ----
    var lastDetectAt: Long
        get() = p.getLong("lastDetectAt", 0L)
        set(v) { p.edit().putLong("lastDetectAt", v).apply() }

    var lastDetectRule: String
        get() = p.getString("lastDetectRule", "").orEmpty()
        set(v) { p.edit().putString("lastDetectRule", v).apply() }

    var lastDetectText: String
        get() = p.getString("lastDetectText", "").orEmpty()
        set(v) { p.edit().putString("lastDetectText", v).apply() }

    var lastNotifyAt: Long
        get() = p.getLong("lastNotifyAt", 0L)
        set(v) { p.edit().putLong("lastNotifyAt", v).apply() }

    var lastNotifyText: String
        get() = p.getString("lastNotifyText", "").orEmpty()
        set(v) { p.edit().putString("lastNotifyText", v).apply() }
}
