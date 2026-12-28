package com.nestcat.app.ui.profile

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.nestcat.app.NestcatApp
import com.nestcat.app.data.AppSettings
import com.nestcat.app.data.sync.SyncEngine
import com.nestcat.app.ui.components.SettingsCard
import com.nestcat.app.ui.components.SettingsRow
import com.nestcat.app.ui.components.noRippleClickable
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

/** 设置内部导航的一级/二级页 */
private enum class ProfilePage(val title: String) {
    Home(""),
    Materials("素材"),
    Backup("备份与恢复"),
    About("关于")
}

@Composable
fun ProfileScreen(onSubPageActiveChange: (Boolean) -> Unit = {}) {
    val vm: ProfileViewModel = viewModel()
    val context = LocalContext.current

    var page by remember { mutableStateOf(ProfilePage.Home) }
    BackHandler(enabled = page != ProfilePage.Home) { page = ProfilePage.Home }

    // 通知根导航:二级页激活时隐藏底部 Dock,返回时恢复
    androidx.compose.runtime.LaunchedEffect(page) {
        onSubPageActiveChange(page != ProfilePage.Home)
    }

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            val pushing = targetState.ordinal > initialState.ordinal
            val springSpec = spring<IntOffset>(
                dampingRatio = 0.9f,
                stiffness = Spring.StiffnessMediumLow
            )
            if (pushing) {
                // 二级页从右滑入,一级页向左让出一点
                slideInHorizontally(springSpec) { it } togetherWith
                    slideOutHorizontally(springSpec) { -it / 4 }
            } else {
                // 返回:二级页向右滑出,一级页从左边回来
                slideInHorizontally(springSpec) { -it / 4 } togetherWith
                    slideOutHorizontally(springSpec) { it }
            }
        },
        label = "profileNav"
    ) { current ->
        when (current) {
            ProfilePage.Home -> ProfileHomePage(vm = vm, onOpen = { page = it })
            ProfilePage.Materials -> MaterialsPage(vm = vm, onBack = { page = ProfilePage.Home })
            ProfilePage.Backup -> BackupPage(vm = vm, onBack = { page = ProfilePage.Home })
            ProfilePage.About -> AboutPage(onBack = { page = ProfilePage.Home })
        }
    }
}

// ---------- 一级页 ----------

@Composable
private fun ProfileHomePage(vm: ProfileViewModel, onOpen: (ProfilePage) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val nickname by vm.nickname.collectAsState()
    val avatarPath by vm.avatarPath.collectAsState()
    val syncState by (context.applicationContext as NestcatApp).syncEngine.state.collectAsState()
    val syncEnabled by vm.syncEnabled.collectAsState()

    var showRename by remember { mutableStateOf(false) }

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
            .background(com.nestcat.app.ui.theme.Cream)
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
                            .noRippleClickable {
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
                            .noRippleClickable {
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
                            .noRippleClickable { showRename = true }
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

        SettingsCard {
            SettingsRow(
                title = "素材",
                value = "表情 · 稿纸",
                divider = true,
                onClick = { onOpen(ProfilePage.Materials) },
                trailing = {
                    IconBox(Icons.Rounded.Widgets, MintGreen)
                }
            )
            SettingsRow(
                title = "备份与恢复",
                value = syncSummary(syncState, syncEnabled),
                divider = true,
                onClick = { onOpen(ProfilePage.Backup) },
                trailing = {
                    IconBox(Icons.Rounded.CloudSync, BlushPink)
                }
            )
            SettingsRow(
                title = "关于芝麻与小窝",
                value = "v${appVersion(context)}",
                onClick = { onOpen(ProfilePage.About) },
                trailing = {
                    IconBox(Icons.Rounded.Info, MintGreen)
                }
            )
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
}

@Composable
private fun IconBox(icon: androidx.compose.ui.graphics.vector.ImageVector, bg: Color) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bg),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = InkBrown, modifier = Modifier.size(19.dp))
    }
}

private fun appVersion(context: android.content.Context): String = runCatching {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName
}.getOrDefault("0.2.0")

private fun syncSummary(
    state: com.nestcat.app.data.sync.SyncUiState,
    enabled: Boolean
): String = when {
    state.syncing -> "正在同步…"
    !enabled -> "未开启"
    state.error != null -> "同步出错:${state.error.take(16)}"
    state.lastSyncAt > 0 -> "已开启 · ${relativeTime(state.lastSyncAt)}"
    else -> "已开启 · 还没同步过"
}

internal fun relativeTime(at: Long): String {
    if (at <= 0) return "还没有"
    val diff = System.currentTimeMillis() - at
    val minutes = diff / 60000
    return when {
        minutes < 1 -> "刚刚"
        minutes < 60 -> "$minutes 分钟前"
        minutes < 60 * 24 -> "${minutes / 60} 小时前"
        else -> "${minutes / 60 / 24} 天前"
    }
}
