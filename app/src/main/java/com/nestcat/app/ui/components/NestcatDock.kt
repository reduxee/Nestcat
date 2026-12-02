package com.nestcat.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.PeachDeep

private data class DockEntry(
    val route: String,
    val label: String,
    val icon: ImageVector
)

private val dockEntries = listOf(
    DockEntry("home", "首页", Icons.Rounded.Home),
    DockEntry("journal", "手账", Icons.AutoMirrored.Rounded.MenuBook),
    DockEntry("calendar", "日历", Icons.Rounded.CalendarMonth),
    DockEntry("profile", "我的", Icons.Rounded.Person)
)

private val DockHeight = 62.dp
private val DockInset = 4.dp
private val DockGap = 4.dp
private val DockCircleSize = DockHeight - DockInset * 2
private val DockWidth =
    DockCircleSize * dockEntries.size + DockGap * (dockEntries.size - 1) + DockInset * 2

/** 悬浮 Dock:玻璃圆球滑动高亮 + 右侧加号入口(移植自 Treasure) */
@Composable
fun NestcatBottomBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit,
    onAdd: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 24.dp, top = 8.dp, end = 42.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .width(DockWidth)
                .height(DockHeight)
                .offset(x = 26.dp)
                .shadow(
                    elevation = 14.dp,
                    shape = RoundedCornerShape(50),
                    clip = false
                ),
            shape = RoundedCornerShape(50),
            color = Color(0xFFF2ECDF).copy(alpha = 0.96f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.90f))
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                val activeIndex = dockEntries
                    .indexOfFirst { it.route == currentRoute }
                    .coerceAtLeast(0)
                val circleOffset by animateDpAsState(
                    targetValue = (DockCircleSize + DockGap) * activeIndex,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "dockCircleOffset"
                )

                LiquidGlassCapsule(
                    modifier = Modifier
                        .offset(x = DockInset + circleOffset, y = DockInset)
                        .size(DockCircleSize)
                )

                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = DockInset),
                    horizontalArrangement = Arrangement.spacedBy(DockGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dockEntries.forEach { entry ->
                        DockItem(
                            entry = entry,
                            active = currentRoute == entry.route,
                            onClick = { onNavigate(entry.route) },
                            modifier = Modifier
                                .width(DockCircleSize)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }

        AddButton(onClick = onAdd)
    }
}

@Composable
private fun LiquidGlassCapsule(
    modifier: Modifier = Modifier
) {
    val shape = CircleShape

    Box(
        modifier = modifier
            .shadow(
                elevation = 5.dp,
                shape = shape,
                clip = false
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.White, Color.White.copy(alpha = 0.66f))
                )
            )
            .border(1.dp, Color.White, shape)
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(0.52f)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.95f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.72f)
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.55f))
        )
    }
}

@Composable
private fun DockItem(
    entry: DockEntry,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tint = if (active) MintDeep else InkSoft
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1.06f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dockIconScale"
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(50))
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = entry.icon,
            contentDescription = entry.label,
            tint = tint,
            modifier = Modifier
                .size(20.dp)
                .graphicsLayer {
                    scaleX = iconScale
                    scaleY = iconScale
                }
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = entry.label,
            color = tint,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Visible
        )
    }
}

@Composable
private fun AddButton(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "addScale"
    )

    Box(
        modifier = Modifier
            .size(62.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = 16.dp,
                shape = CircleShape,
                clip = false
            )
            .clip(CircleShape)
            .background(PeachDeep)
            .border(
                1.dp,
                PeachDeep.copy(alpha = 0.65f),
                CircleShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = "写今天的手账",
            tint = Color.White,
            modifier = Modifier.size(26.dp)
        )
    }
}
