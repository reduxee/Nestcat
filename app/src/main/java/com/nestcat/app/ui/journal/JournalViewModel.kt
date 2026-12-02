package com.nestcat.app.ui.journal

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nestcat.app.NestcatApp
import com.nestcat.app.data.EntryEntity
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File

class JournalViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = (app as NestcatApp).database.entryDao()

    /** 按日期倒序,同一天内按创建时间正序 */
    val entries: StateFlow<List<EntryEntity>> = dao.allEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun delete(entry: EntryEntity) {
        viewModelScope.launch {
            dao.deleteById(entry.id)
            entry.imagePath?.let { path -> File(path).delete() }
            entry.previewPath?.let { path -> File(path).delete() }
        }
    }
}
