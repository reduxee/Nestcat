package com.nestcat.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.WenKai

/** 无涟漪点击:按下去直接生效,符合设置页的干脆手感 */
fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier = composed {
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )
}

/**
 * 胶囊分段 tab:白色胶囊滑块用弹性动画滑到选中项(和底部 Dock 同一手感)
 */
@Composable
fun SegmentTabs(
    tabs: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 42.dp
) {
    BoxWithConstraints(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(CardCream)
            .border(1.dp, LineSand, RoundedCornerShape(50))
    ) {
        val slot = maxWidth / tabs.size
        val ballOffset by animateDpAsState(
            targetValue = slot * selected,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "segmentBall"
        )
        // 滑块
        Box(
            modifier = Modifier
                .offset(x = ballOffset)
                .width(slot)
                .fillMaxHeight()
                .padding(4.dp)
                .shadow(3.dp, RoundedCornerShape(50))
                .clip(RoundedCornerShape(50))
                .background(androidx.compose.ui.graphics.Color.White)
        )
        // 文案
        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEachIndexed { index, label ->
                Box(
                    modifier = Modifier
                        .width(slot)
                        .fillMaxHeight()
                        .noRippleClickable { onSelect(index) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 14.sp,
                        fontFamily = WenKai,
                        fontWeight = if (selected == index) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected == index) InkBrown else InkSoft
                    )
                }
            }
        }
    }
}
