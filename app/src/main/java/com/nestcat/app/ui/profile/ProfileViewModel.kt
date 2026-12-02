package com.nestcat.app.ui.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.nestcat.app.data.AppSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class ProfileViewModel(app: Application) : AndroidViewModel(app) {

    private val settings = AppSettings

    private val _nickname = MutableStateFlow(settings.nickname)
    val nickname: StateFlow<String> = _nickname

    private val _avatarPath = MutableStateFlow(settings.avatarPath)
    val avatarPath: StateFlow<String?> = _avatarPath

    private val _defaultPaper = MutableStateFlow(settings.defaultPaper)
    val defaultPaper: StateFlow<String> = _defaultPaper

    fun setNickname(value: String) {
        val v = value.trim().ifEmpty { AppSettings.DEFAULT_NICKNAME }
        settings.nickname = v
        _nickname.value = v
    }

    fun setAvatar(path: String) {
        settings.avatarPath = path
        _avatarPath.value = path
    }

    fun setDefaultPaper(paperId: String) {
        settings.defaultPaper = paperId
        _defaultPaper.value = paperId
    }
}
