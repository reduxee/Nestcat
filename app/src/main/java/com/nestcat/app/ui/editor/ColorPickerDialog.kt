package com.nestcat.app.ui.editor

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep

/** 简易 HSV 取色器:色相条 + 饱和度/明度面板 */
@Composable
fun ColorPickerDialog(
    initialColor: Int,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    val initialHsv = remember { FloatArray(3).also { AndroidColor.colorToHSV(initialColor, it) } }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2]) }
    val current = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
    val pureHue = AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardCream,
        title = { Text(text = "🎨 自定义颜色") },
        text = {
            Column {
                // 饱和度 / 明度 面板
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(Color.White, Color(pureHue))))
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        .pointerInput(hue) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { change ->
                                        if (change.pressed) {
                                            sat = (change.position.x / size.width).coerceIn(0f, 1f)
                                            value = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                                        }
                                        change.consume()
                                    }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = maxWidth * sat - 9.dp, y = maxHeight * (1f - value) - 9.dp)
                            .size(18.dp)
                            .background(Color(current), CircleShape)
                            .border(2.dp, Color.White, CircleShape)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 色相条
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(26.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xFFFF0000), Color(0xFFFFFF00), Color(0xFF00FF00),
                                    Color(0xFF00FFFF), Color(0xFF0000FF), Color(0xFFFF00FF),
                                    Color(0xFFFF0000)
                                )
                            )
                        )
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    event.changes.forEach { change ->
                                        if (change.pressed) {
                                            hue = ((change.position.x / size.width) * 360f)
                                                .coerceIn(0f, 360f)
                                        }
                                        change.consume()
                                    }
                                    if (event.changes.none { it.pressed }) break
                                }
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .offset(x = maxWidth * (hue / 360f) - 9.dp)
                            .size(width = 18.dp, height = 26.dp)
                            .border(2.dp, Color.White, RoundedCornerShape(6.dp))
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(current))
                            .border(1.dp, LineSand, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "#%06X".format(current and 0xFFFFFF),
                        fontSize = 13.sp,
                        color = InkSoft
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(current) }) {
                Text(text = "就用这个", color = MintDeep)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "取消", color = InkSoft) }
        }
    )
}
