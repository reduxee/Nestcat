package com.nestcat.app.data

import android.content.Context
import android.content.SharedPreferences

/** 轻量设置存取:头像、昵称、默认稿纸 */
object AppSettings {

    private lateinit var sp: SharedPreferences

    const val DEFAULT_NICKNAME = "芝麻"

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
        get() = sp.getString(KEY_PAPER, "lined") ?: "lined"
        set(value) = sp.edit().putString(KEY_PAPER, value).apply()

    private const val KEY_AVATAR = "avatar_path"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_PAPER = "default_paper"
}
