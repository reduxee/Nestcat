package com.nestcat.app.ui.profile

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.nestcat.app.NestcatApp
import com.nestcat.app.data.CustomStickerEntity
import com.nestcat.app.data.SyncTombstoneEntity
import com.nestcat.app.ui.components.SegmentTabs
import com.nestcat.app.ui.components.SettingsCard
import com.nestcat.app.ui.components.SubPageScaffold
import com.nestcat.app.ui.editor.PaperRegistry
import com.nestcat.app.ui.editor.PaperType
import com.nestcat.app.ui.editor.CustomPaperEditor
import com.nestcat.app.ui.editor.renderPaper
import com.nestcat.app.ui.editor.renderPaperThumbnail
import com.nestcat.app.ui.editor.stickerGroups
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.Cream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.WenKai
import kotlinx.coroutines.launch
import java.io.File

/**
 * 素材二级页:顶部胶囊 tab 切换「表情 / 稿纸」,
 * 右上角 + 号按当前 tab 添加表情或新建稿纸。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MaterialsPage(vm: ProfileViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as NestcatApp
    val scope = rememberCoroutineScope()

    var tab by remember { mutableIntStateOf(0) }
    var showPaperEditor by remember { mutableStateOf(false) }
    var stickerToDelete by remember { mutableStateOf<CustomStickerEntity?>(null) }
    var paperToDelete by remember { mutableStateOf<String?>(null) }

    val stickers by remember { app.database.customStickerDao().all() }.collectAsState(initial = emptyList())
    val papers by remember { app.database.customPaperDao().all() }.collectAsState(initial = emptyList())
    val defaultPaper by vm.defaultPaper.collectAsState()

    val stickerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val entity = com.nestcat.app.util.AssetStore.saveStickerFromUri(context, uri)
                if (entity != null) {
                    app.database.customStickerDao().upsert(entity)
                    Toast.makeText(context, "收进表情库啦 🧸", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "这张图读不出来,换一张试试", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    SubPageScaffold(
        title = "素材",
        onBack = onBack,
        trailing = {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(CardCream)
                    .border(1.dp, LineSand, androidx.compose.foundation.shape.CircleShape)
                    .pointerInput(tab) {
                        detectTapGestures {
                            if (tab == 0) {
                                stickerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            } else {
                                showPaperEditor = true
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Add,
                    contentDescription = if (tab == 0) "添加表情" else "新建稿纸",
                    tint = InkBrown,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            SegmentTabs(
                tabs = listOf("表情", "稿纸"),
                selected = tab,
                onSelect = { tab = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 40.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (tab == 0) {
                // ---------- 表情 ----------
                SettingsCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = "我的表情 · ${stickers.size}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = InkBrown
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (stickers.isEmpty()) {
                            Text(
                                text = "还没有自己的表情\n点右上角 + 从相册选一张收进来 🧸",
                                fontSize = 13.sp,
                                color = InkSoft,
                                lineHeight = 20.sp
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(5),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                userScrollEnabled = false
                            ) {
                                items(stickers, key = { it.id }) { sticker ->
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Cream)
                                            .border(1.dp, LineSand, RoundedCornerShape(14.dp))
                                            .pointerInput(sticker.id) {
                                                detectTapGestures(
                                                    onLongPress = { stickerToDelete = sticker }
                                                )
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AsyncImage(
                                            model = File(sticker.filePath),
                                            contentDescription = sticker.name.ifEmpty { "自定义表情" },
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().padding(6.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "长按表情可以删除;写手账时在贴纸面板最上面",
                                fontSize = 12.sp,
                                color = InkSoft
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                SettingsCard {
                    Column(modifier = Modifier.padding(14.dp)) {
                        stickerGroups.forEach { (groupName, emojis) ->
                            Text(
                                text = "· $groupName · ${emojis.size} 个",
                                fontSize = 13.sp,
                                color = InkSoft,
                                fontFamily = WenKai,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                emojis.forEach { emoji ->
                                    Text(text = emoji, fontSize = 24.sp)
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                        }
                    }
                }

            } else {
                // ---------- 稿纸 ----------
                if (papers.isNotEmpty()) {
                    SettingsCard {
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                                Text(
                                    text = "我的稿纸 · ${papers.size}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = InkBrown
                                )
                            }
                            papers.forEach { paper ->
                                PaperRow(
                                    label = paper.label,
                                    paperId = paper.id,
                                    isDefault = defaultPaper == paper.id,
                                    onClick = {
                                        vm.setDefaultPaper(paper.id)
                                        Toast.makeText(context, "默认稿纸换好啦 📄", Toast.LENGTH_SHORT).show()
                                    },
                                    onLongPress = { paperToDelete = paper.id }
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "点一下设为默认,长按删除;写手账时随时可换",
                                fontSize = 12.sp,
                                color = InkSoft,
                                modifier = Modifier.padding(horizontal = 18.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
                SettingsCard {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        Row(modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)) {
                            Text(
                                text = "内置稿纸",
                                style = MaterialTheme.typography.bodyLarge,
                                color = InkBrown
                            )
                        }
                        PaperType.entries.forEach { paper ->
                            PaperRow(
                                label = paper.label,
                                paperId = paper.id,
                                isDefault = defaultPaper == paper.id,
                                onClick = {
                                    vm.setDefaultPaper(paper.id)
                                    Toast.makeText(context, "默认稿纸换好啦 📄", Toast.LENGTH_SHORT).show()
                                },
                                onLongPress = null
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "点右上角 + 就能做一张自己的稿纸 🎨",
                    fontSize = 12.sp,
                    color = InkSoft,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // ---- 新建稿纸 ----
    if (showPaperEditor) {
        CustomPaperEditor(
            onDismiss = { showPaperEditor = false },
            onConfirm = { paper ->
                showPaperEditor = false
                scope.launch {
                    PaperRegistry.upsert(app.database, paper)
                    Toast.makeText(context, "新稿纸做好啦 📄", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // ---- 删除表情确认 ----
    stickerToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { stickerToDelete = null },
            containerColor = CardCream,
            title = { Text(text = "删掉这个表情?") },
            text = { Text(text = "删了就找不回来啦,正在写的手账里已经贴上的不受影响。", color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    stickerToDelete = null
                    scope.launch {
                        app.database.customStickerDao().deleteById(target.id)
                        File(target.filePath).delete()
                        app.syncEngine.recordTombstone(SyncTombstoneEntity.KIND_STICKER, target.id)
                    }
                }) { Text(text = "删除", color = com.nestcat.app.ui.theme.PeachDeep) }
            },
            dismissButton = {
                TextButton(onClick = { stickerToDelete = null }) {
                    Text(text = "先留着", color = InkSoft)
                }
            }
        )
    }

    // ---- 删除稿纸确认 ----
    paperToDelete?.let { paperId ->
        val paper = papers.firstOrNull { it.id == paperId }
        AlertDialog(
            onDismissRequest = { paperToDelete = null },
            containerColor = CardCream,
            title = { Text(text = "删掉这张稿纸?") },
            text = {
                Text(
                    text = "删了就找不回来啦;正在用它的手账会换回横线纸显示。",
                    color = InkSoft
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    paperToDelete = null
                    paper ?: return@TextButton
                    scope.launch {
                        if (defaultPaper == paper.id) vm.setDefaultPaper("blank")
                        PaperRegistry.delete(app.database, paper)
                        app.syncEngine.recordTombstone(SyncTombstoneEntity.KIND_PAPER, paper.id)
                    }
                }) { Text(text = "删除", color = com.nestcat.app.ui.theme.PeachDeep) }
            },
            dismissButton = {
                TextButton(onClick = { paperToDelete = null }) {
                    Text(text = "先留着", color = InkSoft)
                }
            }
        )
    }
}

/** 稿纸行:缩略图 + 名称 + 默认标记,点一下设默认,长按删除(自定义) */
@Composable
private fun PaperRow(
    label: String,
    paperId: String,
    isDefault: Boolean,
    onClick: () -> Unit,
    onLongPress: (() -> Unit)?
) {
    val context = LocalContext.current
    val mini = remember(paperId) {
        runCatching { renderPaperThumbnail(context, paperId, 72, 96) }.getOrNull()
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(paperId) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongPress?.invoke() }
                )
            }
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        mini?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = label,
                modifier = Modifier
                    .size(width = 54.dp, height = 72.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(
                        width = if (isDefault) 2.dp else 1.dp,
                        color = if (isDefault) MintDeep else LineSand,
                        shape = RoundedCornerShape(10.dp)
                    )
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.bodyLarge, color = InkBrown)
            if (isDefault) {
                Text(text = "当前默认", fontSize = 11.sp, color = MintDeep)
            }
        }
        RadioButton(selected = isDefault, onClick = onClick)
    }
}
