package com.nestcat.app.ui.journal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.nestcat.app.data.EntryEntity
import com.nestcat.app.ui.EditorRoute
import com.nestcat.app.ui.common.EntryCard
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.MintGreen
import com.nestcat.app.ui.theme.PeachDeep
import com.nestcat.app.util.DateUtils

@Composable
fun JournalScreen(navController: NavHostController) {
    val vm: JournalViewModel = viewModel()
    val entries by vm.entries.collectAsState()
    var toDelete by remember { mutableStateOf<EntryEntity?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 顶部标题
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .align(Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "手账",
                    fontSize = 24.sp,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Medium,
                    color = InkBrown,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MintGreen)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(text = "共 ${entries.size} 篇", fontSize = 12.sp, color = MintDeep)
                }
            }

            if (entries.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(text = "📔", fontSize = 44.sp)
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(text = "还没有手账", fontSize = 16.sp, color = InkBrown)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "从今天的第一句话开始吧",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSoft
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    entries.forEachIndexed { index, entry ->
                        if (index == 0 || entries[index - 1].dateKey != entry.dateKey) {
                            item(key = "header_${entry.dateKey}") {
                                DateHeader(entry.dateKey)
                            }
                        }
                        item(key = "entry_${entry.id}") {
                            EntryCard(
                                imagePath = entry.previewPath ?: entry.imagePath ?: "",
                                timeText = DateUtils.timeText(entry.createdAt),
                                onClick = {
                                    navController.navigate(EditorRoute.create(entry.dateKey, entry.id))
                                },
                                onLongClick = { toDelete = entry }
                            )
                        }
                    }
                }
            }
        }
    }

    // 删除确认
    toDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            containerColor = CardCream,
            title = { Text(text = "删掉这一篇?") },
            text = { Text(text = "删除后就找不回来啦,确定吗?", color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    vm.delete(entry)
                    toDelete = null
                }) {
                    Text(text = "删除", color = PeachDeep)
                }
            },
            dismissButton = {
                TextButton(onClick = { toDelete = null }) {
                    Text(text = "先留着", color = InkSoft)
                }
            }
        )
    }
}

@Composable
private fun DateHeader(dateKey: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = DateUtils.displayDate(dateKey),
            style = MaterialTheme.typography.titleMedium,
            color = InkBrown,
            modifier = Modifier.weight(1f)
        )
        if (dateKey == DateUtils.todayKey()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MintGreen)
                    .padding(horizontal = 10.dp, vertical = 3.dp)
            ) {
                Text(text = "今天", fontSize = 11.sp, color = MintDeep)
            }
        }
    }
}
