package com.nestcat.app.ui.editor

import android.graphics.Bitmap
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nestcat.app.data.CustomPaperEntity
import com.nestcat.app.ui.components.noRippleClickable
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.MintGreen
import com.nestcat.app.ui.theme.PeachDeep
import com.nestcat.app.util.AssetStore
import java.io.File

private val paperPalette = listOf(
    0xFFFFFDF6.toInt(), // 米白
    0xFFFDF2F4.toInt(), // 樱粉
    0xFFF1F7F1.toInt(), // 淡薄荷
    0xFFF6F1E6.toInt(), // 奶油
    0xFFF3EDDF.toInt(), // 沙色
    0xFFE8F1F7.toInt(), // 雾蓝
    0xFFF5EBF6.toInt(), // 淡紫
    0xFFFFF8EC.toInt()  // 暖黄
)

private val paperLinePalette = listOf(
    0xFFE6D9BE.toInt(),
    0xFFE5BFC8.toInt(),
    0xFFCFE3D2.toInt(),
    0xFFE7DBC2.toInt(),
    0xFFC9D8E8.toInt(),
    0xFFD9C7E4.toInt(),
    0xFFEFB8A6.toInt(),
    0xFFB9C9BD.toInt()
)

/**
 * 新建自定义稿纸:
 * - 图片稿纸:相册选图,整页或平铺
 * - 配色稿纸:横线/点阵/方格/空白 + 底色/线色/间距
 * 保存后回调 onConfirm(entity),由调用方入库。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomPaperEditor(
    onDismiss: () -> Unit,
    onConfirm: (CustomPaperEntity) -> Unit
) {
    val context = LocalContext.current
    var label by remember { mutableStateOf("我的稿纸") }
    // IMAGE / TILED / lined / dotted / grid / blank — 前 2 个是图片稿纸,后 4 个是配色稿纸
    var base by remember { mutableStateOf("grid") }
    var imagePath by remember { mutableStateOf<String?>(null) }
    var bgColor by remember { mutableIntStateOf(0xFFFFFDF6.toInt()) }
    var lineColor by remember { mutableIntStateOf(0xFFE6D9BE.toInt()) }
    var gapDp by remember { mutableFloatStateOf(24f) }
    var colorTarget by remember { mutableStateOf<String?>(null) } // "bg" / "line"

    val pickImage = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val saved = AssetStore.savePaperFromUri(context, uri)
            if (saved != null) {
                imagePath = saved.absolutePath
                if (base != CustomPaperEntity.KIND_IMAGE && base != CustomPaperEntity.KIND_TILED) {
                    base = CustomPaperEntity.KIND_IMAGE
                }
            } else {
                Toast.makeText(context, "这张图读不出来,换一张试试", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val draft = CustomPaperEntity(
        id = "draft",
        label = label,
        kind = when (base) {
            CustomPaperEntity.KIND_IMAGE -> CustomPaperEntity.KIND_IMAGE
            CustomPaperEntity.KIND_TILED -> CustomPaperEntity.KIND_TILED
            else -> CustomPaperEntity.KIND_STYLE
        },
        imagePath = imagePath,
        baseType = base,
        bgColor = bgColor.toLong(),
        lineColor = lineColor.toLong(),
        gapDp = gapDp.toInt(),
        createdAt = 0
    )
    val preview = remember(draft) {
        runCatching { renderCustomPaperBitmap(context, draft, 132, 176) }.getOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFFFFFCF4)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 30.dp)
        ) {
            Text(
                text = "🎨 做一张新稿纸",
                style = MaterialTheme.typography.titleMedium,
                color = InkBrown
            )
            Spacer(modifier = Modifier.height(14.dp))

            // 预览 + 名称
            Row(verticalAlignment = Alignment.CenterVertically) {
                preview?.let {
                    Image(
                        bitmap = it.asImageBitmap(),
                        contentDescription = "稿纸预览",
                        modifier = Modifier
                            .size(width = 66.dp, height = 88.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, LineSand, RoundedCornerShape(12.dp))
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                TextField(
                    value = label,
                    onValueChange = { label = it.take(12) },
                    singleLine = true,
                    placeholder = { Text(text = "给稿纸起个名字") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 类型选择
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    "img" to "图片",
                    "lined" to "横线",
                    "dotted" to "点阵",
                    "grid" to "方格",
                    "blank" to "空白"
                ).forEach { (id, labelTxt) ->
                    val selected = when (id) {
                        "img" -> base == CustomPaperEntity.KIND_IMAGE || base == CustomPaperEntity.KIND_TILED
                        else -> base == id
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (selected) MintGreen else Color(0xFFF4EEDF))
                            .border(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) MintDeep else LineSand,
                                shape = RoundedCornerShape(50)
                            )
                            .noRippleClickable {
                                when (id) {
                                    "img" -> pickImage.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )

                                    else -> base = id
                                }
                            }
                            .padding(horizontal = 13.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = labelTxt, fontSize = 13.sp, color = InkBrown)
                    }
                }
            }

            // 图片稿纸的铺法
            if (base == CustomPaperEntity.KIND_IMAGE || base == CustomPaperEntity.KIND_TILED) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        CustomPaperEntity.KIND_IMAGE to "整页一张(图会拉伸铺满)",
                        CustomPaperEntity.KIND_TILED to "平铺纹理(小图重复铺)"
                    ).forEach { (kindId, labelTxt) ->
                        val selected = base == kindId
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) MintGreen else Color(0xFFF4EEDF))
                                .border(
                                    width = if (selected) 1.5.dp else 1.dp,
                                    color = if (selected) MintDeep else LineSand,
                                    shape = RoundedCornerShape(50)
                                )
                                .noRippleClickable { base = kindId }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(text = labelTxt, fontSize = 12.sp, color = InkBrown)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = if (imagePath == null) "点上面「图片」从相册选一张 🖼" else "选好了,再调一下铺法 🖼",
                    fontSize = 12.sp,
                    color = InkSoft
                )
            } else {
                // 配色稿纸:底色 / 线色 / 间距
                Spacer(modifier = Modifier.height(14.dp))
                Text(text = "底色", fontSize = 13.sp, color = InkSoft)
                Spacer(modifier = Modifier.height(8.dp))
                ColorSwatchRow(
                    colors = paperPalette,
                    selected = bgColor,
                    onSelect = { bgColor = it },
                    onCustom = { colorTarget = "bg" }
                )
                if (base != "blank") {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(text = "线色", fontSize = 13.sp, color = InkSoft)
                    Spacer(modifier = Modifier.height(8.dp))
                    ColorSwatchRow(
                        colors = paperLinePalette,
                        selected = lineColor,
                        onSelect = { lineColor = it },
                        onCustom = { colorTarget = "line" }
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "间距", fontSize = 13.sp, color = InkSoft)
                        Slider(
                            value = gapDp,
                            onValueChange = { gapDp = it },
                            valueRange = 12f..64f,
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 10.dp)
                        )
                        Text(text = "${gapDp.toInt()}", fontSize = 12.sp, color = InkSoft)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 保存
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50))
                    .background(PeachDeep)
                    .noRippleClickable {
                        if ((base == CustomPaperEntity.KIND_IMAGE || base == CustomPaperEntity.KIND_TILED) &&
                            imagePath == null
                        ) {
                            Toast.makeText(context, "先从相册选一张图哦", Toast.LENGTH_SHORT).show()
                            return@noRippleClickable
                        }
                        val now = System.currentTimeMillis()
                        onConfirm(
                            draft.copy(
                                id = "c:${java.util.UUID.randomUUID().toString().replace("-", "")}",
                                imagePath = imagePath,
                                createdAt = now,
                                updatedAt = now
                            )
                        )
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(text = "保存这张稿纸 🐾", fontSize = 15.sp, color = Color.White)
            }
        }
    }

    // 取色器
    colorTarget?.let { target ->
        ColorPickerDialog(
            initialColor = if (target == "bg") bgColor else lineColor,
            onDismiss = { colorTarget = null },
            onConfirm = { color ->
                if (target == "bg") bgColor = color else lineColor = color
                colorTarget = null
            }
        )
    }
}

/** 色板行:一组圆点 + 最后一个调色盘入口 */
@Composable
private fun ColorSwatchRow(
    colors: List<Int>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onCustom: () -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        colors.forEach { color ->
            val isSelected = color == selected
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color(color))
                    .border(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) InkBrown else LineSand,
                        shape = CircleShape
                    )
                    .noRippleClickable { onSelect(color) },
                contentAlignment = Alignment.Center
            ) {
                if (isSelected) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        // 调色盘
        val isCustom = colors.none { it == selected }
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .background(Color.White)
                .border(
                    width = if (isCustom) 2.5.dp else 1.dp,
                    color = if (isCustom) InkBrown else LineSand,
                    shape = CircleShape
                )
                .noRippleClickable(onCustom),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.PhotoLibrary,
                contentDescription = "自定义颜色",
                tint = InkSoft,
                modifier = Modifier.size(15.dp)
            )
        }
    }
}
