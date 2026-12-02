package com.nestcat.app.ui.calendar

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nestcat.app.NestcatApp
import com.nestcat.app.data.EntryEntity
import com.nestcat.app.util.DateUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.MutableStateFlow
import java.time.YearMonth

@OptIn(ExperimentalCoroutinesApi::class)
class CalendarViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = (app as NestcatApp).database.entryDao()

    private val _selected = MutableStateFlow(DateUtils.todayKey())
    /** 选中日期,格式 yyyy-MM-dd(直接用字符串,避免反复转换) */
    val selected: StateFlow<String> = _selected

    private val _month = MutableStateFlow(YearMonth.now())
    val month: StateFlow<YearMonth> = _month

    /** 有手账的日期(用于小圆点) */
    val entryDays: StateFlow<Set<String>> = dao.allEntries()
        .map { list -> list.map { it.dateKey }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    /** 选中日期的手账列表 */
    val dayEntries: StateFlow<List<EntryEntity>> = _selected
        .flatMapLatest { dateKey -> dao.entriesForDate(dateKey) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun select(dateKey: String) {
        _selected.value = dateKey
        _month.value = YearMonth.from(DateUtils.parseKey(dateKey))
    }

    fun shiftMonth(delta: Int) {
        val newMonth = _month.value.plusMonths(delta.toLong())
        _month.value = newMonth
        val selDate = DateUtils.parseKey(_selected.value)
        val day = selDate.dayOfMonth.coerceAtMost(newMonth.lengthOfMonth())
        _selected.value = DateUtils.keyOf(newMonth.atDay(day))
    }

    fun backToToday() = select(DateUtils.todayKey())
}
