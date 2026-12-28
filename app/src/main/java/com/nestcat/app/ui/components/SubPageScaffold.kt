package com.nestcat.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.Cream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep

/**
 * 二级设置页脚手架:圆形返回按钮 + 居中标题 + 右侧动作位,
 * 内容区为垂直滚动的白卡片组。
 */
@Composable
fun SubPageScaffold(
    title: String,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Cream)
    ) {
        Spacer(modifier = Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            // 返回按钮
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CardCream)
                    .border(1.dp, LineSand, CircleShape)
                    .noRippleClickable(onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = InkBrown,
                    modifier = Modifier.size(20.dp)
                )
            }
            // 居中标题
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = InkBrown,
                modifier = Modifier.align(Alignment.Center)
            )
            trailing?.let {
                Box(modifier = Modifier.align(Alignment.CenterEnd)) { it() }
            }
        }
        Spacer(modifier = Modifier.height(10.dp))
        content()
    }
}

/** 设置卡片:一组白色圆角卡片,内部是若干行 */
@Composable
fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CardCream),
        border = BorderStroke(1.dp, LineSand),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(content = content)
    }
}

/** 设置卡片里的一行:标题 + 右侧值/控件,整行无涟漪可点 */
@Composable
fun SettingsRow(
    title: String,
    onClick: (() -> Unit)? = null,
    value: String? = null,
    valueColor: Color = InkSoft,
    showChevron: Boolean = onClick != null,
    trailing: (@Composable () -> Unit)? = null,
    divider: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.noRippleClickable(onClick) else Modifier)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyLarge, color = InkBrown)
            if (value != null) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(text = value, fontSize = 12.sp, color = valueColor)
            }
        }
        if (trailing != null) {
            trailing()
        } else if (showChevron) {
            Spacer(modifier = Modifier.width(8.dp))
            androidx.compose.material3.Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = InkSoft,
                modifier = Modifier.size(18.dp)
            )
        }
    }
    if (divider) {
        Box(modifier = Modifier.padding(start = 18.dp, end = 18.dp)) {
            HorizontalDivider(color = LineSand, thickness = 1.dp)
        }
    }
}
