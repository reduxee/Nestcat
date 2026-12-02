package com.nestcat.app.ui.profile

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.nestcat.app.ui.editor.PaperType
import com.nestcat.app.ui.editor.renderPaper
import com.nestcat.app.ui.editor.stickerGroups
import com.nestcat.app.ui.theme.BlushPink
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.MintGreen
import com.nestcat.app.ui.theme.PeachDeep
import com.nestcat.app.util.ImageUtils
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ProfileScreen() {
    val vm: ProfileViewModel = viewModel()
    val nickname by vm.nickname.collectAsState()
    val avatarPath by vm.avatarPath.collectAsState()
    val defaultPaper by vm.defaultPaper.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showRename by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var materialExpanded by remember { mutableStateOf(false) }
    var showStickerManager by remember { mutableStateOf(false) }
    var showPaperManager by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = ImageUtils.decodeScaledBitmap(context, uri, maxDim = 640)
                    ?: return@launch
                val file = File(context.filesDir, "avatar.jpg")
                file.outputStream().use { out -> bmp.compress(Bitmap.CompressFormat.JPEG, 92, out) }
                vm.setAvatar(file.absolutePath)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(modifier = Modifier.height(20.dp))

        // 顶部头像卡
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
                    .padding(vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(modifier = Modifier.size(104.dp)) {
                    AsyncImage(
                        model = avatarPath?.let { File(it) } ?: com.nestcat.app.R.drawable.cat_default,
                        contentDescription = "头像",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .border(3.dp, MintGreen, CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            }
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(PeachDeep)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                    )
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "换头像",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = nickname,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBrown
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "改昵称",
                        tint = InkSoft,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { showRename = true }
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "小窝的主人 🏡", fontSize = 13.sp, color = InkSoft)
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "🐾 设置",
            style = MaterialTheme.typography.titleMedium,
            color = InkBrown
        )
        Spacer(modifier = Modifier.height(10.dp))

        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = CardCream),
            border = BorderStroke(1.dp, LineSand),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                // 素材:展开后是 管理贴纸 / 管理稿纸
                val chevronRotation by animateFloatAsState(
                    targetValue = if (materialExpanded) 180f else 0f,
                    label = "materialChevron"
                )
                SettingRow(
                    icon = Icons.Rounded.Widgets,
                    iconBg = MintGreen,
                    title = "素材",
                    value = "贴纸 · 稿纸",
                    onClick = { materialExpanded = !materialExpanded }
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = InkSoft,
                        modifier = Modifier
                            .size(18.dp)
                            .rotate(chevronRotation)
                    )
                }

                AnimatedVisibility(visible = materialExpanded) {
                    Column {
                        Box(modifier = Modifier.padding(start = 58.dp)) {
                            HorizontalDivider(color = LineSand, thickness = 1.dp)
                        }
                        SubSettingRow(
                            title = "管理贴纸",
                            value = "${stickerGroups.sumOf { it.second.size }} 个小可爱"
                        ) { showStickerManager = true }
                        Box(modifier = Modifier.padding(start = 58.dp)) {
                            HorizontalDivider(color = LineSand, thickness = 1.dp)
                        }
                        SubSettingRow(
                            title = "管理稿纸",
                            value = "当前默认:${PaperType.from(defaultPaper).label}"
                        ) { showPaperManager = true }
                    }
                }

                HorizontalDivider(color = LineSand, thickness = 1.dp)

                SettingRow(
                    icon = Icons.Rounded.Backup,
                    iconBg = BlushPink,
                    title = "数据备份",
                    value = "敬请期待",
                    onClick = {
                        Toast.makeText(context, "备份功能正在路上 🐾", Toast.LENGTH_SHORT).show()
                    }
                )

                HorizontalDivider(color = LineSand, thickness = 1.dp)

                SettingRow(
                    icon = Icons.AutoMirrored.Rounded.Label,
                    iconBg = MintGreen,
                    title = "手账数据",
                    value = "保存在本机,仅自己可见",
                    onClick = { }
                )

                HorizontalDivider(color = LineSand, thickness = 1.dp)

                SettingRow(
                    icon = Icons.Rounded.Info,
                    iconBg = BlushPink,
                    title = "关于芝麻与小窝",
                    value = "v0.1.0",
                    onClick = { showAbout = true }
                )
            }
        }

        Spacer(modifier = Modifier.height(40.dp))
    }

    if (showRename) {
        var nameText by remember { mutableStateOf(nickname) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            containerColor = CardCream,
            title = { Text(text = "怎么称呼你?") },
            text = {
                TextField(
                    value = nameText,
                    onValueChange = { nameText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    vm.setNickname(nameText)
                    showRename = false
                }) { Text(text = "就叫这个", color = MintDeep) }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text(text = "取消", color = InkSoft) }
            }
        )
    }

    // ---- 素材:管理贴纸 ----
    if (showStickerManager) {
        ModalBottomSheet(
            onDismissRequest = { showStickerManager = false },
            containerColor = CardCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "🧸 管理贴纸",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    stickerGroups.forEach { (groupName, emojis) ->
                        Text(
                            text = "· $groupName · ${emojis.size} 个",
                            fontSize = 13.sp,
                            color = InkSoft
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            emojis.forEach { emoji ->
                                Text(text = emoji, fontSize = 24.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }
                Text(
                    text = "自定义贴纸正在准备中 🐾",
                    fontSize = 12.sp,
                    color = InkSoft
                )
            }
        }
    }

    // ---- 素材:管理稿纸(点一下设为默认) ----
    if (showPaperManager) {
        ModalBottomSheet(
            onDismissRequest = { showPaperManager = false },
            containerColor = CardCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "📄 管理稿纸",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(14.dp))
                PaperType.entries.forEach { paper ->
                    val isDefault = defaultPaper == paper.id
                    val mini = remember(paper) { renderPaper(context, paper, 72, 96) }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { vm.setDefaultPaper(paper.id) }
                            .padding(horizontal = 4.dp, vertical = 8.dp)
                    ) {
                        Image(
                            bitmap = mini.asImageBitmap(),
                            contentDescription = paper.label,
                            modifier = Modifier
                                .size(width = 54.dp, height = 72.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(
                                    width = if (isDefault) 2.dp else 1.dp,
                                    color = if (isDefault) MintDeep else LineSand,
                                    shape = RoundedCornerShape(10.dp)
                                )
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = paper.label,
                                style = MaterialTheme.typography.bodyLarge,
                                color = InkBrown
                            )
                            if (isDefault) {
                                Text(text = "当前默认", fontSize = 11.sp, color = MintDeep)
                            }
                        }
                        RadioButton(
                            selected = isDefault,
                            onClick = { vm.setDefaultPaper(paper.id) }
                        )
                    }
                }
                Text(
                    text = "点一下即可设为写新手账时的默认稿纸 🐾",
                    fontSize = 12.sp,
                    color = InkSoft
                )
            }
        }
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = CardCream,
            title = { Text(text = "芝麻与小窝 🐱") },
            text = {
                Column {
                    Text(text = "记录每一个小瞬间 ✨", color = InkBrown)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "v0.1.0", color = InkSoft, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "所有手账都保存在你的手机里 🏡", color = InkSoft, fontSize = 13.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) { Text(text = "好哒", color = MintDeep) }
            }
        )
    }
}

@Composable
private fun SettingRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    value: String,
    onClick: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = InkBrown, modifier = Modifier.size(19.dp))
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = InkBrown)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, fontSize = 12.sp, color = InkSoft)
        }
        if (trailing != null) {
            trailing()
        } else {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkSoft,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/** 素材分组里的子条目 */
@Composable
private fun SubSettingRow(
    title: String,
    value: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = 58.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = InkBrown)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = value, fontSize = 11.sp, color = InkSoft)
        }
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = InkSoft,
            modifier = Modifier.size(16.dp)
        )
    }
}
