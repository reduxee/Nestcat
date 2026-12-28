package com.nestcat.app.ui.profile

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.nestcat.app.NestcatApp
import com.nestcat.app.data.AppSettings
import com.nestcat.app.data.sync.ExportImport
import com.nestcat.app.data.sync.WebDavClient
import com.nestcat.app.ui.components.SettingsCard
import com.nestcat.app.ui.components.SettingsRow
import com.nestcat.app.ui.components.SubPageScaffold
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.PeachDeep
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 备份与恢复二级页:
 * 自动同步开关 / 同步状态与手动同步 / WebDAV 配置 / 仅 Wi-Fi / 数据库导出导入
 */
@Composable
fun BackupPage(vm: ProfileViewModel, onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as NestcatApp
    val scope = rememberCoroutineScope()

    val syncEnabled by vm.syncEnabled.collectAsState()
    val syncWifiOnly by vm.syncWifiOnly.collectAsState()
    val syncState by app.syncEngine.state.collectAsState()

    var editField by remember { mutableStateOf<String?>(null) } // "server" / "account" / "password"
    var fieldText by remember { mutableStateOf("") }
    var importUri by remember { mutableStateOf<Uri?>(null) }
    var testing by remember { mutableStateOf(false) }

    val server = remember { AppSettings.syncServer }
    val account = remember { AppSettings.syncAccount }
    val password = remember { AppSettings.syncPassword }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    ExportImport.exportTo(context, app.database, uri)
                }.onSuccess { result ->
                    Toast.makeText(
                        context,
                        "导出成功:${result.entryCount} 篇手账、${result.fileCount} 个文件 📦",
                        Toast.LENGTH_LONG
                    ).show()
                }.onFailure { e ->
                    Toast.makeText(context, "导出失败:${e.message}", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) importUri = uri
    }

    SubPageScaffold(title = "备份与恢复", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // ---- 云同步 ----
            SettingsCard {
                SettingsRow(
                    title = "自动同步",
                    value = if (syncEnabled) "改完和打开时都会自动同步" else "开了以后,写完和打开时自动同步",
                    showChevron = false,
                    divider = true,
                    trailing = {
                        Switch(
                            checked = syncEnabled,
                            onCheckedChange = { vm.setSyncEnabled(it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MintDeep,
                                checkedThumbColor = androidx.compose.ui.graphics.Color.White
                            )
                        )
                    }
                )
                SettingsRow(
                    title = "同步状态",
                    value = when {
                        syncState.syncing -> "正在同步…"
                        !syncEnabled -> "自动同步未开启"
                        syncState.error != null -> "出错:${syncState.error}"
                        syncState.note != null -> syncState.note
                        syncState.lastSyncAt > 0 ->
                            "上次同步 · ${relativeTime(syncState.lastSyncAt)}"
                        else -> "还没同步过"
                    },
                    showChevron = false,
                    divider = true,
                    trailing = {
                        if (syncState.syncing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                                color = MintDeep
                            )
                        }
                    }
                )
                SettingsRow(
                    title = "立即同步",
                    value = "手动备份 + 从云端找回,双向同步",
                    onClick = {
                        scope.launch {
                            app.syncEngine.syncNow(manual = true)
                        }
                        Toast.makeText(context, "开始同步 🐾", Toast.LENGTH_SHORT).show()
                    },
                    divider = true
                )
                SettingsRow(
                    title = "仅 Wi-Fi 下自动同步",
                    value = "流量网络下点「立即同步」仍然有效",
                    showChevron = false,
                    trailing = {
                        Switch(
                            checked = syncWifiOnly,
                            onCheckedChange = { vm.setSyncWifiOnly(it) },
                            colors = SwitchDefaults.colors(
                                checkedTrackColor = MintDeep,
                                checkedThumbColor = androidx.compose.ui.graphics.Color.White
                            )
                        )
                    }
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            // ---- WebDAV 配置 ----
            SettingsCard {
                SettingsRow(
                    title = "WebDAV 服务器",
                    value = server,
                    onClick = {
                        fieldText = server
                        editField = "server"
                    },
                    divider = true
                )
                SettingsRow(
                    title = "账号",
                    value = account.ifBlank { "还没填" },
                    onClick = {
                        fieldText = account
                        editField = "account"
                    },
                    divider = true
                )
                SettingsRow(
                    title = "应用密码",
                    value = if (password.isBlank()) "还没填" else "••••••••",
                    onClick = {
                        fieldText = password
                        editField = "password"
                    },
                    divider = true
                )
                SettingsRow(
                    title = "测试连接",
                    value = if (testing) "正在连接…" else "填好后先试一下通不通",
                    onClick = {
                        if (testing) return@SettingsRow
                        testing = true
                        scope.launch {
                            val ok = runCatching {
                                WebDavClient(
                                    AppSettings.syncServer,
                                    AppSettings.syncAccount,
                                    AppSettings.syncPassword
                                ).testConnection()
                            }.getOrDefault(false)
                            testing = false
                            Toast.makeText(
                                context,
                                if (ok) "连接成功,可以开同步啦 ☁️" else "连不上,检查一下地址和密码",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "坚果云应用密码:登录网页版 → 账户信息 → 安全选项 → 添加应用密码(不是登录密码哦)",
                fontSize = 12.sp,
                color = InkSoft,
                lineHeight = 18.sp,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))

            // ---- 本地数据库导出/导入 ----
            SettingsCard {
                SettingsRow(
                    title = "导出数据库",
                    value = "打包成 zip 存到任意位置",
                    onClick = {
                        val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
                        exportLauncher.launch("芝麻与小窝备份_$stamp.zip")
                    },
                    divider = true
                )
                SettingsRow(
                    title = "导入数据库",
                    value = "从备份 zip 恢复,会覆盖现有内容",
                    onClick = { importLauncher.launch(arrayOf("application/zip", "application/octet-stream")) }
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            SettingsCard {
                SettingsRow(
                    title = "手账数据",
                    value = "保存在本机,只有开了云同步才会上传到你自己的坚果云",
                    showChevron = false
                )
            }
            Spacer(modifier = Modifier.height(40.dp))
        }
    }

    // ---- 编辑字段弹窗 ----
    editField?.let { field ->
        AlertDialog(
            onDismissRequest = { editField = null },
            containerColor = CardCream,
            title = {
                Text(
                    text = when (field) {
                        "server" -> "WebDAV 服务器地址"
                        "account" -> "坚果云账号"
                        else -> "应用密码"
                    }
                )
            },
            text = {
                TextField(
                    value = fieldText,
                    onValueChange = { fieldText = it },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    visualTransformation = if (field == "password") {
                        PasswordVisualTransformation()
                    } else {
                        VisualTransformation.None
                    },
                    placeholder = {
                        Text(
                            text = when (field) {
                                "server" -> "https://dav.jianguoyun.com/dav/"
                                "account" -> "you@example.com"
                                else -> "应用密码 abcdefgh"
                            },
                            fontSize = 13.sp
                        )
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val v = fieldText.trim()
                    when (field) {
                        "server" -> AppSettings.syncServer = v.ifBlank { AppSettings.DEFAULT_WEBDAV_SERVER }
                        "account" -> AppSettings.syncAccount = v
                        else -> AppSettings.syncPassword = v
                    }
                    editField = null
                }) { Text(text = "保存", color = MintDeep) }
            },
            dismissButton = {
                TextButton(onClick = { editField = null }) {
                    Text(text = "取消", color = InkSoft)
                }
            }
        )
    }

    // ---- 导入确认 ----
    importUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { importUri = null },
            containerColor = CardCream,
            title = { Text(text = "导入会覆盖现有内容") },
            text = {
                Text(
                    text = "导入之后,现在手机上的手账、表情和稿纸都会被备份包里的内容替换。\n确定继续吗?",
                    color = InkSoft
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    importUri = null
                    scope.launch {
                        runCatching {
                            ExportImport.importFrom(context, app.database, uri)
                        }.onSuccess { result ->
                            Toast.makeText(
                                context,
                                "导入成功:${result.entryCount} 篇手账、${result.stickerCount} 个表情、${result.paperCount} 张稿纸 🏡",
                                Toast.LENGTH_LONG
                            ).show()
                        }.onFailure { e ->
                            Toast.makeText(context, "导入失败:${e.message}", Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text(text = "导入", color = PeachDeep) }
            },
            dismissButton = {
                TextButton(onClick = { importUri = null }) {
                    Text(text = "算了", color = InkSoft)
                }
            }
        )
    }
}
