package com.nestcat.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nestcat.app.NestcatApp
import com.nestcat.app.data.EntryEntity
import com.nestcat.app.util.DateUtils
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/** 首页展示模式:今天 / 去年的今天 / 第一篇手账 */
enum class HomeMode { TODAY, LAST_YEAR, FIRST }

private data class Resolved(
    val mode: HomeMode,
    val entries: List<EntryEntity>,
    val dateKey: String
)

data class HomeState(
    val loading: Boolean = true,
    val mode: HomeMode = HomeMode.TODAY,
    val entries: List<EntryEntity> = emptyList(),
    val dateKey: String = DateUtils.todayKey(),
    val total: Int = 0,
    val hasToday: Boolean = false
)

class HomeViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = (app as NestcatApp).database.entryDao()

    val state: StateFlow<HomeState> = dao.allEntries().map { all ->
        val today = DateUtils.todayKey()
        val lastYear = DateUtils.lastYearKey(today)
        val todays = all.filter { it.dateKey == today }

        val resolved = when {
            todays.isNotEmpty() -> Resolved(HomeMode.TODAY, todays, today)
            else -> {
                val lastYearList = all.filter { it.dateKey == lastYear }
                if (lastYearList.isNotEmpty()) {
                    Resolved(HomeMode.LAST_YEAR, lastYearList, lastYear)
                } else {
                    val first = all.minByOrNull { it.createdAt }
                    if (first != null) {
                        Resolved(HomeMode.FIRST, listOf(first), first.dateKey)
                    } else {
                        Resolved(HomeMode.TODAY, emptyList(), today)
                    }
                }
            }
        }

        HomeState(
            loading = false,
            mode = resolved.mode,
            entries = resolved.entries,
            dateKey = resolved.dateKey,
            total = all.size,
            hasToday = todays.isNotEmpty()
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeState())
}
