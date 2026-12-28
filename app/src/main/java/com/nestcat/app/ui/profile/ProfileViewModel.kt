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

    private val _syncEnabled = MutableStateFlow(settings.syncEnabled)
    val syncEnabled: StateFlow<Boolean> = _syncEnabled

    private val _syncWifiOnly = MutableStateFlow(settings.syncWifiOnly)
    val syncWifiOnly: StateFlow<Boolean> = _syncWifiOnly

    private fun touch() {
        settings.settingsUpdatedAt = System.currentTimeMillis()
    }

    fun setNickname(value: String) {
        val v = value.trim().ifEmpty { AppSettings.DEFAULT_NICKNAME }
        settings.nickname = v
        touch()
        _nickname.value = v
    }

    fun setAvatar(path: String) {
        settings.avatarPath = path
        touch()
        _avatarPath.value = path
    }

    fun setDefaultPaper(paperId: String) {
        settings.defaultPaper = paperId
        touch()
        _defaultPaper.value = paperId
    }

    fun setSyncEnabled(enabled: Boolean) {
        settings.syncEnabled = enabled
        _syncEnabled.value = enabled
    }

    fun setSyncWifiOnly(wifiOnly: Boolean) {
        settings.syncWifiOnly = wifiOnly
        _syncWifiOnly.value = wifiOnly
    }

    fun refreshSyncFlags() {
        _syncEnabled.value = settings.syncEnabled
        _syncWifiOnly.value = settings.syncWifiOnly
    }
}
