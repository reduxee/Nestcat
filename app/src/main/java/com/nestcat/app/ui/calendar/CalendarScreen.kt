package com.nestcat.app.ui.calendar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import com.nestcat.app.ui.EditorRoute
import com.nestcat.app.ui.common.EntryCard
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.PeachDeep
import com.nestcat.app.util.DateUtils
import java.time.YearMonth

private val weekdays = listOf("一", "二", "三", "四", "五", "六", "日")

/** 一个月里的一个格子:参数全是稳定类型,内容不变就不会重组 */
private data class CalendarCell(
    val day: Int,
    val key: String,
    val hasEntry: Boolean
)

@Composable
fun CalendarScreen(navController: NavHostController) {
    val vm: CalendarViewModel = viewModel()
    val month by vm.month.collectAsState()
    val selected by vm.selected.collectAsState()
    val entryDays by vm.entryDays.collectAsState()
    val dayEntries by vm.dayEntries.collectAsState()
    val todayKey = remember { DateUtils.todayKey() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "日历",
                fontSize = 24.sp,
                fontWeight = FontWeight.Medium,
                color = InkBrown,
                modifier = Modifier.weight(1f)
            )
            if (selected != todayKey) {
                TextButton(onClick = { vm.backToToday() }) {
                    Text(text = "回到今天", fontSize = 13.sp, color = MintDeep)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // 月份切换
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { vm.shiftMonth(-1) }) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "上个月",
                    tint = InkSoft
                )
            }
            Text(
                text = "${month.year}年${month.monthValue}月",
                style = MaterialTheme.typography.titleLarge,
                color = InkBrown,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = { vm.shiftMonth(1) }) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "下个月",
                    tint = InkSoft
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 日历卡片
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CardCream),
            border = BorderStroke(1.dp, LineSand),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    weekdays.forEach { w ->
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                            Text(text = w, fontSize = 12.sp, color = InkSoft)
                        }
                    }
                }

                // 一个月的格子提前算好;点击或切月时只有内容变化的格子会重组
                val cells = remember(month, entryDays) { buildMonthCells(month, entryDays) }

                cells.chunked(7).forEach { week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        week.forEach { cell ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(0.92f),
                                contentAlignment = Alignment.Center
                            ) {
                                if (cell != null) {
                                    DayCell(
                                        day = cell.day,
                                        isSelected = cell.key == selected,
                                        isToday = cell.key == todayKey,
                                        hasEntry = cell.hasEntry,
                                        onClick = { vm.select(cell.key) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 当天标题行
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = DateUtils.displayDate(selected),
                style = MaterialTheme.typography.titleMedium,
                color = InkBrown,
                modifier = Modifier.weight(1f)
            )
            Text(text = "共 ${dayEntries.size} 篇", fontSize = 12.sp, color = InkSoft)
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(onClick = {
                navController.navigate(EditorRoute.create(selected))
            }) {
                Text(text = "＋ 写一篇", fontSize = 13.sp, color = PeachDeep)
            }
        }

        if (dayEntries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "这一天还没有手账 🌙", fontSize = 14.sp, color = InkSoft)
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(top = 6.dp, bottom = 110.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                dayEntries.forEach { entry ->
                    item(key = "cal_${entry.id}") {
                        EntryCard(
                            imagePath = entry.previewPath ?: entry.imagePath ?: "",
                            timeText = DateUtils.timeText(entry.createdAt),
                            onClick = {
                                navController.navigate(EditorRoute.create(entry.dateKey, entry.id))
                            }
                        )
                    }
                }
            }
        }
    }
}

/** 计算一个月的格子布局(周一起始,前后补 null 占位) */
private fun buildMonthCells(month: YearMonth, entryDays: Set<String>): List<CalendarCell?> {
    val offset = month.atDay(1).dayOfWeek.value - 1
    val daysInMonth = month.lengthOfMonth()
    val cells = ArrayList<CalendarCell?>(offset + daysInMonth)
    repeat(offset) { cells.add(null) }
    for (day in 1..daysInMonth) {
        val date = month.atDay(day)
        val key = DateUtils.keyOf(date)
        cells.add(CalendarCell(day = day, key = key, hasEntry = key in entryDays))
    }
    while (cells.size % 7 != 0) cells.add(null)
    return cells
}

@Composable
private fun DayCell(
    day: Int,
    isSelected: Boolean,
    isToday: Boolean,
    hasEntry: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .padding(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .then(
                    when {
                        isSelected -> Modifier.background(MintDeep, CircleShape)
                        isToday -> Modifier.border(1.5.dp, MintDeep, CircleShape)
                        else -> Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$day",
                fontSize = 14.sp,
                color = if (isSelected) Color.White else InkBrown
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .size(4.dp)
                .background(if (hasEntry) PeachDeep else Color.Transparent, CircleShape)
        )
    }
}
