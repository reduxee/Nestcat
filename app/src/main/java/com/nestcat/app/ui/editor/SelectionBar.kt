package com.nestcat.app.ui.editor

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nestcat.app.ui.theme.BlushPink
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintGreen
import com.nestcat.app.ui.theme.WenKai

/** 糖果色圆钮的底色(和奶油色系搭配的柔和马卡龙色) */
private val CandySky = Color(0xFFCFE0F2)      // 天空蓝
private val CandyLemon = Color(0xFFF7E6AE)    // 柠檬黄
private val CandyLavender = Color(0xFFDACFEA) // 香芋紫
private val CandyCoral = Color(0xFFF6C0B5)    // 珊瑚粉

/**
 * 选中贴纸的底部操作条:糖果色圆钮 + 弹性按压反馈。
 * 完成退出选中;复制/旋转/放大缩小一步到位;删除在这里,不误触贴纸本体。
 */
@Composable
fun SelectionBar(engine: EditorEngine, sticker: StickerLayer) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
            .shadow(5.dp, RoundedCornerShape(28.dp))
            .clip(RoundedCornerShape(28.dp))
            .background(CardCream)
            .border(1.dp, LineSand, RoundedCornerShape(28.dp))
            .padding(horizontal = 4.dp, vertical = 9.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        CandyAction(IconDone, "完成", MintGreen) {
            engine.selectedStickerId = null
        }
        CandyAction(IconCopy, "复制", BlushPink) {
            val copy = sticker.copy(id = engine.newId(), x = sticker.x + 60f, y = sticker.y + 60f)
            engine.push(EditCommand.AddSticker(copy))
            engine.selectedStickerId = copy.id
        }
        CandyAction(IconRotate, "旋转", CandySky) {
            engine.push(
                EditCommand.TransformSticker(sticker, sticker.copy(rotation = sticker.rotation + 45f))
            )
        }
        CandyAction(IconZoomIn, "放大", CandyLemon) {
            engine.push(
                EditCommand.TransformSticker(
                    sticker,
                    sticker.copy(scale = (sticker.scale * 1.25f).coerceIn(0.3f, 5f))
                )
            )
        }
        CandyAction(IconZoomOut, "缩小", CandyLavender) {
            engine.push(
                EditCommand.TransformSticker(
                    sticker,
                    sticker.copy(scale = (sticker.scale / 1.25f).coerceIn(0.3f, 5f))
                )
            )
        }
        CandyAction(IconTrash, "删除", CandyCoral, danger = true) {
            engine.push(EditCommand.RemoveSticker(sticker))
            engine.selectedStickerId = null
        }
    }
}

/** 糖果圆钮:马卡龙底色 + 白描边 + 小阴影,圆头线条图标,按下去 Q 弹缩小 */
@Composable
private fun CandyAction(
    icon: ImageVector,
    label: String,
    bg: Color,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val ink = if (danger) Color(0xFFB95D4E) else InkBrown
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.84f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "candyBounce"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(52.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .shadow(3.dp, CircleShape)
                .clip(CircleShape)
                .background(bg)
                .border(2.dp, Color.White, CircleShape)
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = ink,
                modifier = Modifier.size(21.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontFamily = WenKai,
            fontWeight = FontWeight.Medium,
            color = if (danger) Color(0xFFB95D4E) else InkSoft
        )
    }
}
