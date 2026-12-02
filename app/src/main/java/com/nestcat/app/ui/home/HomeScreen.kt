package com.nestcat.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import coil.compose.AsyncImage
import com.nestcat.app.R
import com.nestcat.app.ui.theme.BlushPink
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.MintGreen
import com.nestcat.app.ui.theme.PeachDeep
import com.nestcat.app.ui.theme.PeachOrange
import com.nestcat.app.util.DateUtils
import java.io.File

@Composable
fun HomeScreen(navController: NavHostController) {
    val vm: HomeViewModel = viewModel()
    val state by vm.state.collectAsState()
    val todayKey = DateUtils.todayKey()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        // 顶部标题
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "芝麻与小窝",
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "记录今天的小瞬间",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSoft
                )
            }
            Text(text = "✨", fontSize = 26.sp)
        }

        Spacer(modifier = Modifier.height(18.dp))

        when {
            state.loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(280.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MintDeep)
                }
            }

            state.entries.isEmpty() -> EmptyCard(todayKey)
            else -> ContentCard(state)
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

/** 今天 / 去年的今天 / 第一篇 内容卡片 */
@Composable
private fun ContentCard(state: HomeState) {
    val (chipBg, chipFg, chipText) = when (state.mode) {
        HomeMode.TODAY -> Triple(MintGreen, MintDeep, "今天的记录")
        HomeMode.LAST_YEAR -> Triple(BlushPink, PeachDeep, "去年的今天")
        HomeMode.FIRST -> Triple(PeachOrange, PeachDeep, "第一篇手账")
    }

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = CardCream),
        border = BorderStroke(1.dp, LineSand),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(chipBg)
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(text = chipText, fontSize = 12.sp, color = chipFg)
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = DateUtils.displayDate(state.dateKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            state.entries.forEachIndexed { index, entry ->
                if (index > 0) Spacer(modifier = Modifier.height(12.dp))
                AsyncImage(
                    model = File(entry.previewPath ?: entry.imagePath ?: ""),
                    contentDescription = "手账内容",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(CardCream)
                )
            }
        }
    }
}

/** 空状态:还没有任何手账 */
@Composable
private fun EmptyCard(todayKey: String) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = CardCream),
        border = BorderStroke(1.dp, LineSand),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            androidx.compose.foundation.Image(
                painter = androidx.compose.ui.res.painterResource(R.drawable.cat_default),
                contentDescription = "芝麻",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(150.dp)
                    .clip(CircleShape)
            )
            Spacer(modifier = Modifier.height(18.dp))
            Text(
                text = "今天的手账,\n从写下第一句话开始。",
                textAlign = TextAlign.Center,
                lineHeight = 28.sp,
                style = MaterialTheme.typography.bodyLarge,
                color = InkBrown
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "点右下角的 ➕ 开始记录",
                style = MaterialTheme.typography.bodySmall,
                color = InkSoft
            )
        }
    }
}
