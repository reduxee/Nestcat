package com.nestcat.app.data

import android.content.Context
import android.content.SharedPreferences

/** 轻量设置存取:头像、昵称、默认稿纸、云同步配置 */
object AppSettings {

    private lateinit var sp: SharedPreferences

    const val DEFAULT_NICKNAME = "芝麻"
    const val DEFAULT_WEBDAV_SERVER = "https://dav.jianguoyun.com/dav/"

    fun init(context: Context) {
        if (!::sp.isInitialized) {
            sp = context.applicationContext
                .getSharedPreferences("nestcat_settings", Context.MODE_PRIVATE)
        }
    }

    var avatarPath: String?
        get() = sp.getString(KEY_AVATAR, null)
        set(value) = sp.edit().putString(KEY_AVATAR, value).apply()

    var nickname: String
        get() = sp.getString(KEY_NICKNAME, DEFAULT_NICKNAME) ?: DEFAULT_NICKNAME
        set(value) = sp.edit().putString(KEY_NICKNAME, value).apply()

    var defaultPaper: String
        get() = sp.getString(KEY_PAPER, "blank") ?: "blank"
        set(value) = sp.edit().putString(KEY_PAPER, value).apply()

    // ---- 云同步 ----

    var syncEnabled: Boolean
        get() = sp.getBoolean(KEY_SYNC_ENABLED, false)
        set(value) = sp.edit().putBoolean(KEY_SYNC_ENABLED, value).apply()

    var syncServer: String
        get() = sp.getString(KEY_SYNC_SERVER, DEFAULT_WEBDAV_SERVER) ?: DEFAULT_WEBDAV_SERVER
        set(value) = sp.edit().putString(KEY_SYNC_SERVER, value).apply()

    var syncAccount: String
        get() = sp.getString(KEY_SYNC_ACCOUNT, "") ?: ""
        set(value) = sp.edit().putString(KEY_SYNC_ACCOUNT, value).apply()

    /** 坚果云「应用密码」,不是登录密码 */
    var syncPassword: String
        get() = sp.getString(KEY_SYNC_PASSWORD, "") ?: ""
        set(value) = sp.edit().putString(KEY_SYNC_PASSWORD, value).apply()

    /** 仅 Wi-Fi 下自动同步 */
    var syncWifiOnly: Boolean
        get() = sp.getBoolean(KEY_SYNC_WIFI_ONLY, true)
        set(value) = sp.edit().putBoolean(KEY_SYNC_WIFI_ONLY, value).apply()

    /** 设置内容(昵称/默认稿纸/头像)最后修改时间,同步时新旧对决 */
    var settingsUpdatedAt: Long
        get() = sp.getLong(KEY_SETTINGS_UPDATED_AT, 0L)
        set(value) = sp.edit().putLong(KEY_SETTINGS_UPDATED_AT, value).apply()

    var lastSyncAt: Long
        get() = sp.getLong(KEY_LAST_SYNC_AT, 0L)
        set(value) = sp.edit().putLong(KEY_LAST_SYNC_AT, value).apply()

    var lastSyncError: String?
        get() = sp.getString(KEY_LAST_SYNC_ERROR, null)
        set(value) = sp.edit().putString(KEY_LAST_SYNC_ERROR, value).apply()

    private const val KEY_AVATAR = "avatar_path"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_PAPER = "default_paper"
    private const val KEY_SYNC_ENABLED = "sync_enabled"
    private const val KEY_SYNC_SERVER = "sync_server"
    private const val KEY_SYNC_ACCOUNT = "sync_account"
    private const val KEY_SYNC_PASSWORD = "sync_password"
    private const val KEY_SYNC_WIFI_ONLY = "sync_wifi_only"
    private const val KEY_SETTINGS_UPDATED_AT = "settings_updated_at"
    private const val KEY_LAST_SYNC_AT = "last_sync_at"
    private const val KEY_LAST_SYNC_ERROR = "last_sync_error"
}
