package com.nestcat.app.ui.profile

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nestcat.app.ui.components.SettingsCard
import com.nestcat.app.ui.components.SettingsRow
import com.nestcat.app.ui.components.SubPageScaffold
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft

/** 关于二级页 */
@Composable
fun AboutPage(onBack: () -> Unit) {
    val context = LocalContext.current
    val version = runCatching {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName
    }.getOrDefault("0.2.0")

    SubPageScaffold(title = "关于芝麻与小窝", onBack = onBack) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            SettingsCard {
                SettingsRow(
                    title = "版本",
                    value = "v$version",
                    showChevron = false,
                    divider = true
                )
                SettingsRow(
                    title = "手账数据",
                    value = "保存在本机,只有开了云同步才会上传到你自己的坚果云",
                    showChevron = false,
                    divider = true
                )
                SettingsRow(
                    title = "素材版权",
                    value = "表情和稿纸来自你自己的相册,请放心使用",
                    showChevron = false
                )
            }
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "芝麻与小窝 🐱\n记录每一个小瞬间 ✨",
                style = MaterialTheme.typography.bodyLarge,
                color = InkBrown,
                lineHeight = 24.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "遇到问题随时告诉小窝的主人哦 🏡",
                fontSize = 12.sp,
                color = InkSoft,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}
