package com.nestcat.app.ui.editor

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateRotation
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.nestcat.app.NestcatApp
import com.nestcat.app.R
import com.nestcat.app.data.AppSettings
import com.nestcat.app.data.CustomStickerEntity
import com.nestcat.app.data.EntryEntity
import com.nestcat.app.data.SyncTombstoneEntity
import com.nestcat.app.ui.theme.CardCream
import com.nestcat.app.ui.theme.Cream
import com.nestcat.app.ui.theme.InkBrown
import com.nestcat.app.ui.theme.InkSoft
import com.nestcat.app.ui.theme.LineSand
import com.nestcat.app.ui.theme.MintDeep
import com.nestcat.app.ui.theme.MintGreen
import com.nestcat.app.ui.theme.PeachDeep
import com.nestcat.app.ui.theme.PeachOrange
import com.nestcat.app.ui.theme.WenKai
import com.nestcat.app.util.DateUtils
import com.nestcat.app.util.Fonts
import com.nestcat.app.util.ImageUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private enum class Tool { BRUSH, SHAPE, ERASER, TEXT, STICKER, PHOTO, TAG, PAPER }

private data class TextEditTarget(
    val sticker: StickerLayer?,
    val initialText: String,
    val colorCode: Int
)

private val brushPalette = listOf(
    0xFF4B3B2A.toInt(), // 墨棕
    0xFFB95D4E.toInt(), // 柿红
    0xFFE39A52.toInt(), // 蜜橘
    0xFF67A988.toInt(), // 薄荷
    0xFF7FA8C9.toInt(), // 雾蓝
    0xFFD98AA6.toInt(), // 樱粉
    0xFF9187C9.toInt(), // 雾紫
    0xFF8C6D4F.toInt()  // 奶咖
)

private val brushSizes = listOf(4f to "小", 8f to "中", 14f to "大")

@Suppress("unused")
private fun unusedBrushSizesMarker() = brushSizes

private val allStickers: List<String> = stickerGroups.flatMap { it.second }

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorScreen(navController: NavHostController, dateKey: String, entryId: Long) {
    val context = LocalContext.current
    val app = context.applicationContext as NestcatApp
    val dao = remember { app.database.entryDao() }
    val scope = rememberCoroutineScope()
    val customStickers by remember { app.database.customStickerDao().all() }
        .collectAsState(initial = emptyList())
    val customPapers by remember { app.database.customPaperDao().all() }
        .collectAsState(initial = emptyList())
    val densityPx = LocalDensity.current.density
    val isNew = entryId <= 0L

    var existingEntry by remember { mutableStateOf<EntryEntity?>(null) }
    var entryTitle by remember { mutableStateOf<String?>(null) }
    var effectiveDateKey by remember { mutableStateOf(dateKey) }
    var showDatePicker by remember { mutableStateOf(false) }
    var justSaved by remember { mutableStateOf(false) }

    var activeTool by remember { mutableStateOf<Tool?>(null) }
    var showBrushSheet by remember { mutableStateOf(false) }
    var showShapeSheet by remember { mutableStateOf(false) }
    var showStickerSheet by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var showPaperSheet by remember { mutableStateOf(false) }
    var showEraserBar by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    var showTitleEditor by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showBackConfirm by remember { mutableStateOf(false) }
    var pendingNewText by remember { mutableStateOf(false) }
    var textEditSticker by remember { mutableStateOf<StickerLayer?>(null) }
    var customStickerDelete by remember { mutableStateOf<CustomStickerEntity?>(null) }
    var customPaperDelete by remember { mutableStateOf<String?>(null) }
    var showCustomPaperEditor by remember { mutableStateOf(false) }

    var brushColor by remember { mutableIntStateOf(0xFF4B3B2A.toInt()) }
    var brushSize by remember { mutableFloatStateOf(8f) }
    var eraserSize by remember { mutableFloatStateOf(24f) }
    var shapeType by remember { mutableStateOf("line") }

    // ---- 数据载入 ----
    var loadedLayers by remember { mutableStateOf<EntryLayers?>(null) }
    var legacyAspect by remember { mutableStateOf<Float?>(null) }
    LaunchedEffect(entryId) {
        if (!isNew) {
            val entry = dao.byId(entryId)
            if (entry != null) {
                existingEntry = entry
                entryTitle = entry.title
                effectiveDateKey = entry.dateKey
                loadedLayers = entry.layersJson?.let { LayerCodec.decode(it) }
                if (loadedLayers == null && entry.imagePath != null) {
                    // 旧版压平数据:整张图作为背景层
                    val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(entry.imagePath, opts)
                    if (opts.outWidth > 0 && opts.outHeight > 0) {
                        legacyAspect = opts.outHeight.toFloat() / opts.outWidth.toFloat()
                        loadedLayers = EntryLayers(
                            paperId = AppSettings.defaultPaper,
                            paperWidth = 0f,
                            paperHeight = 0f,
                            legacyImagePath = entry.imagePath
                        )
                    }
                }
            }
        }
    }

    // ---- 视口与引擎:引擎只创建一次,尺寸变化走 updateViewport,避免图层被清空 ----
    var firstViewport by remember { mutableStateOf<IntSize?>(null) }
    val engine = remember(firstViewport, loadedLayers, legacyAspect, entryId) {
        val vp = firstViewport ?: return@remember null
        val layers = loadedLayers
        when {
            layers == null ->
                EditorEngine(AppSettings.defaultPaper, vp.width.toFloat(), vp.height.toFloat(), densityPx, null)

            layers.paperWidth > 0f ->
                EditorEngine(layers.paperId, vp.width.toFloat(), vp.height.toFloat(), densityPx, layers)

            else -> {
                // 旧版压平数据:重建 legacy 尺寸(旧纸宽 = 一屏宽)
                val aspect = legacyAspect ?: 1.4f
                val full = layers.copy(
                    legacyImageWidth = vp.width.toFloat(),
                    legacyImageHeight = vp.width.toFloat() * aspect
                )
                EditorEngine(layers.paperId, vp.width.toFloat(), vp.height.toFloat(), densityPx, full)
            }
        }.apply { centerCameraOnContent() }
    }

    // 旧背景位图
    var legacyBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(engine?.legacyImagePath) {
        val path = engine?.legacyImagePath ?: return@LaunchedEffect
        legacyBitmap = withContext(Dispatchers.IO) {
            ImageUtils.decodeScaledBitmapFromFile(path, 1600)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val e = engine ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            scope.launch {
                val stickersDir = File(context.filesDir, "stickers").apply { mkdirs() }
                val file = File(stickersDir, "img_${System.currentTimeMillis()}.jpg")
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        file.outputStream().use { output -> input.copyTo(output) }
                    }
                }
                if (file.exists() && file.length() > 0) {
                    val center = e.toLogical(Offset(e.viewportWidth / 2f, e.viewportHeight / 2f))
                    e.push(
                        EditCommand.AddSticker(
                            StickerLayer(e.newId(), StickerKind.IMAGE, file.absolutePath, center.x, center.y)
                        )
                    )
                }
            }
        }
    }

    fun closeSheets() {
        showBrushSheet = false
        showShapeSheet = false
        showStickerSheet = false
        showTagSheet = false
        showPaperSheet = false
        showEraserBar = false
    }

    fun onToolClick(tool: Tool) {
        if (activeTool == tool && (tool == Tool.BRUSH || tool == Tool.ERASER)) {
            activeTool = null
            closeSheets()
            return
        }
        closeSheets()
        activeTool = tool
        when (tool) {
            Tool.BRUSH -> showBrushSheet = true
            Tool.SHAPE -> showShapeSheet = true // 再点一次也总是打开选择弹层
            Tool.ERASER -> showEraserBar = true
            Tool.TEXT -> pendingNewText = true
            Tool.STICKER -> showStickerSheet = true
            Tool.PHOTO -> photoPicker.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
            Tool.TAG -> showTagSheet = true
            Tool.PAPER -> showPaperSheet = true
        }
    }

    fun requestBack() {
        val dirty = engine?.hasEdits == true
        if (justSaved || !dirty) navController.popBackStack() else showBackConfirm = true
    }

    BackHandler { requestBack() }

    val finishSaving: () -> Unit = finishSaving@{
        val e = engine ?: return@finishSaving
        val layers = e.toEntryLayers()
        val json = LayerCodec.encode(layers)
        scope.launch {
            val preview = withContext(Dispatchers.IO) {
                PreviewRenderer.render(context, layers, 480)
            }
            val previewFile = File(
                File(context.filesDir, "previews").apply { mkdirs() },
                "p_${System.currentTimeMillis()}.jpg"
            )
            withContext(Dispatchers.IO) {
                previewFile.outputStream().use { out ->
                    preview.compress(Bitmap.CompressFormat.JPEG, 80, out)
                }
                preview.recycle()
            }
            val now = System.currentTimeMillis()
            val newSyncId = UUID.randomUUID().toString().replace("-", "")
            if (isNew) {
                dao.insert(
                    EntryEntity(
                        syncId = newSyncId,
                        dateKey = effectiveDateKey,
                        title = entryTitle,
                        imagePath = layers.legacyImagePath,
                        layersJson = json,
                        previewPath = previewFile.absolutePath,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            } else {
                existingEntry?.let { old ->
                    dao.update(
                        old.copy(
                            syncId = old.syncId.ifBlank { newSyncId },
                            dateKey = effectiveDateKey,
                            title = entryTitle,
                            layersJson = json,
                            previewPath = previewFile.absolutePath,
                            updatedAt = now
                        )
                    )
                }
            }
            justSaved = true
            Toast.makeText(context, "已收进小窝 🐾", Toast.LENGTH_SHORT).show()
            app.syncEngine.syncNow()
            navController.popBackStack()
        }
        Unit
    }

    val titleText = entryTitle ?: DateUtils.displayDate(effectiveDateKey)
    val subtitleText = DateUtils.displayDate(effectiveDateKey)

    Column(modifier = Modifier.fillMaxSize().background(Cream)) {
        // 顶栏
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(CardCream)
                    .border(1.dp, LineSand, CircleShape)
                    .clickable { requestBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "返回",
                    tint = InkBrown,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkBrown,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "修改标题",
                        tint = InkSoft,
                        modifier = Modifier
                            .size(16.dp)
                            .clickable { showTitleEditor = true }
                    )
                }
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSoft,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { showDatePicker = true }
                        .padding(horizontal = 6.dp, vertical = 1.dp)
                )
            }
            if (!isNew) {
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "删除这一篇",
                        tint = InkSoft
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Button(
                onClick = finishSaving,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = PeachDeep,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(text = "完成", fontSize = 15.sp)
            }
        }

        // 画布
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(22.dp))
                .border(1.dp, LineSand, RoundedCornerShape(22.dp))
                .onSizeChanged { size ->
                    // 引擎只创建一次;之后工具条伸缩带来的尺寸变化只更新边界
                    if (firstViewport == null) firstViewport = size
                    engine?.updateViewport(size.width.toFloat(), size.height.toFloat())
                }
                .pointerInput(engine) {
                    // 双指手势:有选中贴纸时作用于贴纸(缩放/旋转/移动),
                    // 没有选中时作用于画布相机。Initial 阶段拦截,防误触画笔。
                    val eng = engine ?: return@pointerInput
                    awaitEachGesture {
                        awaitFirstDown(
                            requireUnconsumed = false,
                            pass = PointerEventPass.Initial
                        )
                        var cameraMode = false
                        var stickerId = 0L
                        while (true) {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            val pressed = event.changes.count { it.pressed }
                            if (pressed >= 2) {
                                if (!cameraMode) {
                                    // 手指数量刚变化:只重置基线,不应用,防抖动
                                    cameraMode = true
                                    eng.pendingStroke = null
                                    eng.eraserTrail = emptyList()
                                    eng.selectedStickerId?.let { sel ->
                                        stickerId = sel
                                        eng.beginStickerGesture(sel)
                                    }
                                } else {
                                    val zoom = event.calculateZoom()
                                    val pan = event.calculatePan()
                                    val rotation = event.calculateRotation()
                                    val selId = eng.selectedStickerId
                                    if (!zoom.isNaN() && (zoom != 1f || pan != Offset.Zero || rotation != 0f)) {
                                        if (selId != null) {
                                            eng.transformStickerByGesture(selId, zoom, pan, rotation)
                                        } else {
                                            val centroid = event.calculateCentroid(useCurrent = false)
                                            eng.applyCameraGesture(zoom, pan, centroid)
                                            eng.clampCamera()
                                        }
                                    }
                                }
                                event.changes.forEach { if (it.pressed) it.consume() }
                            } else if (cameraMode) {
                                if (stickerId != 0L) {
                                    eng.endStickerGesture(stickerId)
                                    stickerId = 0L
                                }
                                eng.clampCamera()
                                cameraMode = false
                            }
                            if (event.changes.none { it.pressed }) break
                        }
                    }
                }
        ) {
            val e = engine
            if (e == null) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("准备纸张中…", color = InkSoft, fontSize = 13.sp)
                }
            } else {
                val active = activeTool

                // 纸 + 笔迹(单指绘制也在这层;双指手势在外层容器统一处理)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(e, active) {
                            // 单指 = 编辑:画笔 / 橡皮(双指会被上层拦截)
                            awaitEachGesture {
                                val down = awaitFirstDown(
                                    requireUnconsumed = false,
                                    pass = PointerEventPass.Main
                                )
                                if (down.isConsumed) return@awaitEachGesture
                                if (active != Tool.BRUSH && active != Tool.ERASER && active != Tool.SHAPE) {
                                    // 非绘制工具:点空白处取消贴纸选中
                                    var consumed = down.isConsumed
                                    while (!consumed) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        if (event.changes.any { it.isConsumed }) {
                                            consumed = true
                                            break
                                        }
                                        if (event.changes.none { it.pressed }) break
                                    }
                                    if (!consumed) e.selectedStickerId = null
                                    return@awaitEachGesture
                                }
                                down.consume()
                                e.selectedStickerId = null
                                if (active == Tool.SHAPE) {
                                    // 图形:按下定起点,拖动跟手预览,松手成型
                                    val start = e.toLogical(down.position)
                                    val strokeId = e.newId()
                                    fun updateShape(end: Offset) {
                                        e.pendingStroke = StrokeLayer(
                                            strokeId,
                                            listOf(start.x, end.x),
                                            listOf(start.y, end.y),
                                            brushColor,
                                            brushSize * densityPx,
                                            shape = shapeType
                                        )
                                    }
                                    updateShape(start)
                                    var last = start
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.isConsumed) break
                                        if (change.pressed) {
                                            val np = e.toLogical(change.position)
                                            if (EditorEngine.pointsMoved(last, np)) {
                                                last = np
                                                updateShape(np)
                                            }
                                            change.consume()
                                        } else {
                                            change.consume()
                                            break
                                        }
                                    }
                                    e.pendingStroke?.let { stroke ->
                                        val dx = stroke.xs[1] - stroke.xs[0]
                                        val dy = stroke.ys[1] - stroke.ys[0]
                                        if (dx * dx + dy * dy > 64f) {
                                            e.push(EditCommand.AddStroke(stroke))
                                        }
                                    }
                                    e.pendingStroke = null
                                    return@awaitEachGesture
                                }
                                if (active == Tool.BRUSH) {
                                    val p = e.toLogical(down.position)
                                    e.pendingStroke = StrokeLayer(
                                        e.newId(), listOf(p.x), listOf(p.y),
                                        brushColor, brushSize * densityPx
                                    )
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.isConsumed) break
                                        if (change.pressed) {
                                            val np = e.toLogical(change.position)
                                            val cur = e.pendingStroke ?: break
                                            val lastX = cur.xs.lastOrNull() ?: np.x
                                            val lastY = cur.ys.lastOrNull() ?: np.y
                                            if (EditorEngine.pointsMoved(Offset(lastX, lastY), np)) {
                                                e.pendingStroke = cur.copy(
                                                    xs = cur.xs + np.x,
                                                    ys = cur.ys + np.y
                                                )
                                            }
                                            change.consume()
                                        } else {
                                            change.consume()
                                            break
                                        }
                                    }
                                    e.pendingStroke?.let { stroke ->
                                        e.push(EditCommand.AddStroke(stroke))
                                    }
                                    e.pendingStroke = null
                                } else {
                                    // 橡皮:滑到哪里擦哪里(把笔迹沿橡皮路径分割)
                                    e.beginErase()
                                    val radius = eraserSize * densityPx / 2f
                                    val trail = mutableListOf(e.toLogical(down.position))
                                    e.eraserTrail = trail.toList()
                                    e.eraseIncrementally(trail, radius) // 落笔即擦(点一下也能擦)
                                    while (true) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                        if (change.isConsumed) break
                                        if (change.pressed) {
                                            val np = e.toLogical(change.position)
                                            val last = trail.last()
                                            if (EditorEngine.pointsMoved(last, np)) {
                                                trail.add(np)
                                                e.eraseIncrementally(listOf(last, np), radius)
                                                e.eraserTrail = trail.toList()
                                            }
                                            change.consume()
                                        } else {
                                            change.consume()
                                            break
                                        }
                                    }
                                    e.endErase()
                                    e.eraserTrail = emptyList()
                                }
                            }
                        }
                ) {
                    PaperPainter.withCamera(this, e.camScale, e.camTx, e.camTy) {
                        val inv = 1f / e.camScale
                        val visible = androidx.compose.ui.geometry.Rect(
                            -e.camTx * inv,
                            -e.camTy * inv,
                            (-e.camTx + size.width) * inv,
                            (-e.camTy + size.height) * inv
                        )
                        val customPaper = PaperRegistry.byId(e.paperId)
                        if (customPaper != null) {
                            CustomPaperPainter.draw(
                                this,
                                customPaper,
                                e.paperWidth,
                                e.paperHeight,
                                visible,
                                e.densityPxPerDp
                            )
                        } else {
                            PaperPainter.draw(
                                this,
                                PaperType.from(e.paperId),
                                e.paperWidth,
                                e.paperHeight,
                                visible,
                                e.densityPxPerDp
                            )
                        }
                        legacyBitmap?.asImageBitmap()?.let { image ->
                            drawImage(
                                image,
                                dstOffset = androidx.compose.ui.unit.IntOffset.Zero,
                                dstSize = androidx.compose.ui.unit.IntSize(
                                    e.legacyImageWidth.roundToInt(),
                                    e.legacyImageHeight.roundToInt()
                                )
                            )
                        }
                        e.strokes.forEach { stroke ->
                            PaperPainter.drawStroke(this, stroke)
                        }
                        e.pendingStroke?.let { stroke ->
                            PaperPainter.drawStroke(this, stroke)
                        }
                        if (active == Tool.ERASER && e.eraserTrail.isNotEmpty()) {
                            val r = eraserSize * densityPx / 2f
                            e.eraserTrail.forEach { point ->
                                drawCircle(Color(0x2E4B3B2A.toInt()), r, point)
                            }
                        }
                    }
                }

                // 贴纸层(跟随相机变换)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = e.camScale
                            scaleY = e.camScale
                            translationX = e.camTx
                            translationY = e.camTy
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                ) {
                    e.stickers.forEach { sticker ->
                        key(sticker.id) {
                            StickerView(
                                engine = e,
                                sticker = sticker,
                                selected = e.selectedStickerId == sticker.id,
                                onSelect = { e.selectedStickerId = sticker.id },
                                onEditText = { textEditSticker = it },
                                onDelete = { s ->
                                    e.push(EditCommand.RemoveSticker(s))
                                    e.selectedStickerId = null
                                }
                            )
                        }
                    }
                }

                // 点空白处取消选中:已并入画布手势逻辑
            }
        }

        // 选中贴纸的操作条(删除挪到这里,避免误触)
        val selectedSticker = engine?.stickers?.firstOrNull { it.id == engine.selectedStickerId }
        if (selectedSticker != null) {
            SelectionBar(engine = engine, sticker = selectedSticker)
        }

        // 工具栏
        Surface(color = CardCream, tonalElevation = 4.dp) {
            Column {
                HorizontalDivider(color = LineSand, thickness = 1.dp)

                if (activeTool == Tool.ERASER && showEraserBar) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(text = "🧽", fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "橡皮粗细", fontSize = 13.sp, color = InkSoft)
                        Spacer(modifier = Modifier.width(10.dp))
                        Slider(
                            value = eraserSize,
                            onValueChange = { eraserSize = it },
                            valueRange = 6f..48f,
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp),
                            thumb = {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .shadow(2.dp, CircleShape)
                                        .background(InkSoft, CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                )
                            },
                            track = { sliderState ->
                                val range = sliderState.valueRange
                                val fraction = ((sliderState.value - range.start) /
                                    (range.endInclusive - range.start)).coerceIn(0f, 1f)
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(LineSand)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction)
                                                .height(5.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(PeachOrange)
                                        )
                                    }
                                }
                            }
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((eraserSize / 2.4f).dp.coerceIn(6.dp, 18.dp))
                                    .background(InkSoft, CircleShape)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ToolButton(Icons.Rounded.Brush, "画笔", activeTool == Tool.BRUSH) {
                        onToolClick(Tool.BRUSH)
                    }
                    ToolButton(Icons.Rounded.Category, "图形", activeTool == Tool.SHAPE) {
                        onToolClick(Tool.SHAPE)
                    }
                    ToolButton(Icons.Rounded.TextFields, "文字", false) { onToolClick(Tool.TEXT) }
                    ToolButton(Icons.Rounded.EmojiEmotions, "贴纸", false) { onToolClick(Tool.STICKER) }
                    ToolButton(Icons.Rounded.PhotoLibrary, "照片", false) { onToolClick(Tool.PHOTO) }
                    ToolButton(Icons.AutoMirrored.Rounded.Label, "标签", false) { onToolClick(Tool.TAG) }
                    ToolButton(Icons.Rounded.CleaningServices, "橡皮", activeTool == Tool.ERASER) {
                        onToolClick(Tool.ERASER)
                    }
                    ToolButton(Icons.Rounded.Layers, "稿纸", false) { onToolClick(Tool.PAPER) }
                    ToolButton(Icons.AutoMirrored.Rounded.Undo, "撤销", false) { engine?.undo() }
                    ToolButton(Icons.AutoMirrored.Rounded.Redo, "重做", false) { engine?.redo() }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }
    }

    // ---- 画笔参数 ----
    if (showBrushSheet) {
        ModalBottomSheet(
            onDismissRequest = { showBrushSheet = false },
            containerColor = CardCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "🎨 画笔",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    brushPalette.forEach { color ->
                        val selected = brushColor == color
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(color))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) InkBrown else LineSand,
                                    shape = CircleShape
                                )
                                .clickable { brushColor = color },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    val isCustom = brushColor !in brushPalette
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                            .border(
                                width = if (isCustom) 3.dp else 1.dp,
                                color = if (isCustom) InkBrown else LineSand,
                                shape = CircleShape
                            )
                            .clickable { showColorPicker = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.Palette,
                            contentDescription = "自定义颜色",
                            tint = InkSoft,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(32.dp)
                ) {
                    Text(text = "细", fontSize = 12.sp, color = InkSoft)
                    Slider(
                        value = brushSize,
                        onValueChange = { brushSize = it },
                        valueRange = 2f..40f,
                        modifier = Modifier
                            .weight(1f)
                            .height(32.dp)
                            .padding(horizontal = 8.dp),
                        thumb = {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .shadow(2.dp, CircleShape)
                                    .background(Color(brushColor), CircleShape)
                                    .border(2.dp, Color.White, CircleShape)
                            )
                        },
                        track = { sliderState ->
                            val range = sliderState.valueRange
                            val fraction = ((sliderState.value - range.start) /
                                (range.endInclusive - range.start)).coerceIn(0f, 1f)
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(LineSand)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(fraction)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(PeachOrange)
                                    )
                                }
                            }
                        }
                    )
                    Text(text = "粗", fontSize = 12.sp, color = InkSoft)
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(30.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size((brushSize * 0.85f).dp.coerceIn(5.dp, 24.dp))
                                .background(Color(brushColor), CircleShape)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "当前粗细 ${brushSize.roundToInt()}",
                        fontSize = 12.sp,
                        color = InkSoft
                    )
                }
            }
        }
    }

    // ---- 图形类型选择 ----
    if (showShapeSheet) {
        ModalBottomSheet(
            onDismissRequest = { showShapeSheet = false },
            containerColor = CardCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "⬡ 图形 · 选一个,然后在纸上画",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(16.dp))
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "line" to "直线",
                        "arrow" to "箭头",
                        "rect" to "矩形",
                        "oval" to "椭圆"
                    ).forEach { (id, label) ->
                        ShapeOption(
                            shapeId = id,
                            label = label,
                            selected = shapeType == id,
                            onClick = {
                                shapeType = id
                                showShapeSheet = false
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (activeTool == Tool.SHAPE) {
                    Spacer(modifier = Modifier.height(16.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .border(1.dp, LineSand, RoundedCornerShape(50))
                            .clickable {
                                activeTool = Tool.BRUSH
                                showShapeSheet = false
                                showBrushSheet = false
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "不用图形了,改回自由画笔 ✏️", fontSize = 13.sp, color = InkSoft)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Text(text = "按下定起点,拖到终点松手 ✍️", fontSize = 13.sp, color = InkSoft)
            }
        }
    }

    // ---- 自定义取色 ----
    if (showColorPicker) {
        ColorPickerDialog(
            initialColor = brushColor,
            onDismiss = { showColorPicker = false },
            onConfirm = { color ->
                brushColor = color
                showColorPicker = false
            }
        )
    }

    // ---- 贴纸 ----
    if (showStickerSheet) {
        ModalBottomSheet(
            onDismissRequest = { showStickerSheet = false },
            containerColor = CardCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "🐾 贴纸 · 点一下就贴上",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(12.dp))

                // 我的表情(相册收进来的)
                if (customStickers.isNotEmpty()) {
                    Text(
                        text = "我的表情 · ${customStickers.size}",
                        fontSize = 13.sp,
                        color = InkSoft
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp)
                    ) {
                        items(
                            customStickers,
                            key = { it.id }
                        ) { sticker ->
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Cream)
                                    .border(1.dp, LineSand, RoundedCornerShape(14.dp))
                                    .clickable {
                                        val e = engine ?: return@clickable
                                        val center = e.toLogical(
                                            Offset(e.viewportWidth / 2f, e.viewportHeight / 2f)
                                        )
                                        e.push(
                                            EditCommand.AddSticker(
                                                StickerLayer(
                                                    e.newId(), StickerKind.IMAGE,
                                                    sticker.filePath, center.x, center.y
                                                )
                                            )
                                        )
                                        showStickerSheet = false
                                    }
                                    .pointerInput(sticker.id) {
                                        detectTapGestures(
                                            onLongPress = { customStickerDelete = sticker }
                                        )
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                coil.compose.AsyncImage(
                                    model = java.io.File(sticker.filePath),
                                    contentDescription = sticker.name.ifEmpty { "我的表情" },
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(6.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "长按可以删除我的表情", fontSize = 11.sp, color = InkSoft)
                    Spacer(modifier = Modifier.height(10.dp))
                }

                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Cream)
                                .clickable {
                                    val e = engine ?: return@clickable
                                    val center = e.toLogical(
                                        Offset(e.viewportWidth / 2f, e.viewportHeight / 2f)
                                    )
                                    e.push(
                                        EditCommand.AddSticker(
                                            StickerLayer(e.newId(), StickerKind.IMAGE,
                                                "cat", center.x, center.y)
                                        )
                                    )
                                    showStickerSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.foundation.Image(
                                painter = painterResource(R.drawable.cat_default),
                                contentDescription = "芝麻贴纸",
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                    }
                    items(allStickers.size) { index ->
                        val emoji = allStickers[index]
                        Box(
                            modifier = Modifier
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Cream)
                                .clickable {
                                    val e = engine ?: return@clickable
                                    val center = e.toLogical(
                                        Offset(e.viewportWidth / 2f, e.viewportHeight / 2f)
                                    )
                                    e.push(
                                        EditCommand.AddSticker(
                                            StickerLayer(e.newId(), StickerKind.EMOJI,
                                                emoji, center.x, center.y)
                                        )
                                    )
                                    showStickerSheet = false
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 34.sp)
                        }
                    }
                }
            }
        }
    }

    // ---- 心情/天气标签 ----
    if (showTagSheet) {
        ModalBottomSheet(
            onDismissRequest = { showTagSheet = false },
            containerColor = CardCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "🏷 标签 · 心情和天气",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    journalTags.forEach { preset ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Color(preset.bg))
                                .clickable {
                                    val e = engine ?: return@clickable
                                    val center = e.toLogical(
                                        Offset(e.viewportWidth / 2f, e.viewportHeight / 2f)
                                    )
                                    val data = "${preset.emoji}|${preset.label}|${preset.bg}"
                                    e.push(
                                        EditCommand.AddSticker(
                                            StickerLayer(e.newId(), StickerKind.TAG,
                                                data, center.x, center.y)
                                        )
                                    )
                                    showTagSheet = false
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = preset.emoji, fontSize = 15.sp)
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(text = preset.label, fontSize = 14.sp, color = InkBrown)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(text = "贴上去之后可以拖动、双指缩放旋转 ✨", fontSize = 13.sp, color = InkSoft)
            }
        }
    }

    // ---- 换稿纸(笔迹保留) ----
    if (showPaperSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPaperSheet = false },
            containerColor = CardCream
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp)
            ) {
                Text(
                    text = "📄 换一张稿纸",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkBrown
                )
                Spacer(modifier = Modifier.height(16.dp))

                // 我的稿纸
                if (customPapers.isNotEmpty()) {
                    Text(text = "我的稿纸 · ${customPapers.size}", fontSize = 13.sp, color = InkSoft)
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        customPapers.forEach { paper ->
                            val selected = engine?.paperId == paper.id
                            val mini = remember(paper.id, paper.updatedAt) {
                                runCatching { renderPaperThumbnail(context, paper.id, 108, 150) }.getOrNull()
                            }
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clickable {
                                        engine?.paperId = paper.id
                                        showPaperSheet = false
                                    }
                                    .pointerInput(paper.id) {
                                        detectTapGestures(
                                            onLongPress = { customPaperDelete = paper.id }
                                        )
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) MintDeep else LineSand,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                ) {
                                    if (mini != null) {
                                        androidx.compose.foundation.Image(
                                            bitmap = mini.asImageBitmap(),
                                            contentDescription = paper.label,
                                            modifier = Modifier.size(width = 72.dp, height = 100.dp)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 72.dp, height = 100.dp)
                                                .background(Cream)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = paper.label,
                                    fontSize = 12.sp,
                                    color = if (selected) MintDeep else InkSoft
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "长按可以删除我的稿纸", fontSize = 11.sp, color = InkSoft)
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // 内置稿纸
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    PaperType.entries.forEach { paper ->
                        val selected = engine?.paperId == paper.id
                        val mini = remember(paper) { renderPaper(context, paper, 108, 150) }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable {
                                engine?.paperId = paper.id
                                showPaperSheet = false
                            }
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) MintDeep else LineSand,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                            ) {
                                androidx.compose.foundation.Image(
                                    bitmap = mini.asImageBitmap(),
                                    contentDescription = paper.label,
                                    modifier = Modifier.size(width = 72.dp, height = 100.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = paper.label,
                                fontSize = 12.sp,
                                color = if (selected) MintDeep else InkSoft
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .background(MintGreen.copy(alpha = 0.4f))
                        .border(1.dp, MintDeep, RoundedCornerShape(50))
                        .clickable {
                            showCustomPaperEditor = true
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "＋ 做一张新稿纸", fontSize = 14.sp, color = Color(0xFF274434))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(text = "笔迹会保留,放心换 🐾", fontSize = 13.sp, color = InkSoft)
            }
        }
    }

    // ---- 新建自定义稿纸 ----
    if (showCustomPaperEditor) {
        CustomPaperEditor(
            onDismiss = { showCustomPaperEditor = false },
            onConfirm = { paper ->
                showCustomPaperEditor = false
                scope.launch {
                    PaperRegistry.upsert(app.database, paper)
                    engine?.paperId = paper.id
                    Toast.makeText(context, "新稿纸做好啦 📄", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }

    // ---- 删除我的稿纸确认 ----
    customPaperDelete?.let { paperId ->
        val paper = customPapers.firstOrNull { it.id == paperId }
        AlertDialog(
            onDismissRequest = { customPaperDelete = null },
            containerColor = CardCream,
            title = { Text(text = "删掉这张稿纸?") },
            text = { Text(text = "删了就找不回来啦。", color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    customPaperDelete = null
                    paper ?: return@TextButton
                    scope.launch {
                        if (AppSettings.defaultPaper == paper.id) {
                            AppSettings.defaultPaper = "blank"
                        }
                        PaperRegistry.delete(app.database, paper)
                        app.syncEngine.recordTombstone(SyncTombstoneEntity.KIND_PAPER, paper.id)
                    }
                }) { Text(text = "删除", color = PeachDeep) }
            },
            dismissButton = {
                TextButton(onClick = { customPaperDelete = null }) {
                    Text(text = "先留着", color = InkSoft)
                }
            }
        )
    }

    // ---- 删除我的表情确认 ----
    customStickerDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { customStickerDelete = null },
            containerColor = CardCream,
            title = { Text(text = "删掉这个表情?") },
            text = { Text(text = "删了就找不回来啦;已贴到纸上的不受影响。", color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    customStickerDelete = null
                    scope.launch {
                        app.database.customStickerDao().deleteById(target.id)
                        java.io.File(target.filePath).delete()
                        app.syncEngine.recordTombstone(SyncTombstoneEntity.KIND_STICKER, target.id)
                    }
                }) { Text(text = "删除", color = PeachDeep) }
            },
            dismissButton = {
                TextButton(onClick = { customStickerDelete = null }) {
                    Text(text = "先留着", color = InkSoft)
                }
            }
        )
    }

    // ---- 修改日期 ----
    if (showDatePicker) {
        val datePickerState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = DateUtils.keyToMillis(effectiveDateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        effectiveDateKey = DateUtils.millisToKey(millis)
                    }
                    showDatePicker = false
                }) { Text(text = "就这天", color = MintDeep) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = "取消", color = InkSoft)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    // ---- 修改标题 ----
    if (showTitleEditor) {
        var titleInput by remember { mutableStateOf(entryTitle ?: DateUtils.displayDate(effectiveDateKey)) }
        AlertDialog(
            onDismissRequest = { showTitleEditor = false },
            containerColor = CardCream,
            title = { Text(text = "改个标题") },
            text = {
                TextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    singleLine = true,
                    placeholder = { Text(text = "默认就是今天的日期") },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    entryTitle = titleInput.trim().takeIf { it.isNotEmpty() }
                    showTitleEditor = false
                }) { Text(text = "用好啦", color = MintDeep) }
            },
            dismissButton = {
                TextButton(onClick = { showTitleEditor = false }) {
                    Text(text = "取消", color = InkSoft)
                }
            }
        )
    }

    // ---- 新建文字 ----
    if (pendingNewText) {
        TextEditDialog(
            initial = "",
            onDismiss = { pendingNewText = false },
            onConfirm = { text ->
                pendingNewText = false
                val e = engine ?: return@TextEditDialog
                val center = e.toLogical(Offset(e.viewportWidth / 2f, e.viewportHeight / 2f))
                e.push(
                    EditCommand.AddSticker(
                        StickerLayer(e.newId(), StickerKind.TEXT, text, center.x, center.y)
                    )
                )
            }
        )
    }

    // ---- 编辑已有文字 ----
    textEditSticker?.let { target ->
        TextEditDialog(
            initial = target.data,
            onDismiss = { textEditSticker = null },
            onConfirm = { text ->
                val e = engine
                if (e != null) {
                    e.updateSticker(target.copy(data = text))
                    e.record(EditCommand.TransformSticker(target, target.copy(data = text)))
                }
                textEditSticker = null
            }
        )
    }

    // ---- 删除确认 ----
    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CardCream,
            title = { Text(text = "删掉这一篇?") },
            text = { Text(text = "删除后就找不回来啦,确定吗?", color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    scope.launch {
                        existingEntry?.let { old ->
                            dao.deleteById(old.id)
                            old.imagePath?.let { path -> File(path).delete() }
                            old.previewPath?.let { path -> File(path).delete() }
                            app.syncEngine.recordTombstone(
                                SyncTombstoneEntity.KIND_ENTRY,
                                old.syncId
                            )
                        }
                        navController.popBackStack()
                    }
                }) { Text(text = "删除", color = PeachDeep) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(text = "先留着", color = InkSoft)
                }
            }
        )
    }

    // ---- 未保存退出 ----
    if (showBackConfirm) {
        AlertDialog(
            onDismissRequest = { showBackConfirm = false },
            containerColor = CardCream,
            title = { Text(text = "还没保存哦") },
            text = { Text(text = "现在退出的话,这一篇就不会留下来啦。", color = InkSoft) },
            confirmButton = {
                TextButton(onClick = {
                    showBackConfirm = false
                    navController.popBackStack()
                }) { Text(text = "不保存了", color = PeachDeep) }
            },
            dismissButton = {
                TextButton(onClick = { showBackConfirm = false }) {
                    Text(text = "继续写", color = MintDeep)
                }
            }
        )
    }
}

@Composable
private fun StickerView(
    engine: EditorEngine,
    sticker: StickerLayer,
    selected: Boolean,
    onSelect: () -> Unit,
    onEditText: (StickerLayer) -> Unit,
    onDelete: (StickerLayer) -> Unit
) {
    var sizePx by remember { mutableStateOf(IntSize.Zero) }

    Box(
        modifier = Modifier
            .graphicsLayer {
                translationX = sticker.x - sizePx.width / 2f
                translationY = sticker.y - sizePx.height / 2f
                scaleX = sticker.scale
                scaleY = sticker.scale
                rotationZ = sticker.rotation
            }
            .onSizeChanged { sizePx = it }
            .pointerInput(engine, sticker.id) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    engine.beginStickerGesture(sticker.id)
                    engine.selectedStickerId = sticker.id
                    var moved = false
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        // 相机/选中双指手势(上层)接管了,本次贴纸手势结束
                        if (event.changes.any { it.isConsumed }) break
                        val pressed = event.changes.filter { it.pressed }
                        if (pressed.isEmpty()) break
                        val change = pressed.first()
                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            engine.dragSticker(sticker.id, delta.x, delta.y)
                            moved = true
                        }
                        change.consume()
                    }
                    engine.endStickerGesture(sticker.id)
                    if (!moved && sticker.kind == StickerKind.TEXT) {
                        onEditText(sticker)
                    } else if (!moved) {
                        onSelect()
                    }
                }
            }
    ) {
        when (sticker.kind) {
            StickerKind.EMOJI -> {
                Text(
                    text = sticker.data,
                    fontSize = 34.sp,
                    modifier = Modifier.padding(2.dp)
                )
            }

            StickerKind.TEXT -> {
                Text(
                    text = sticker.data,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontFamily = WenKai,
                    fontWeight = FontWeight.Normal,
                    color = InkBrown,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(4.dp)
                        .then(
                            if (selected) Modifier.border(
                                1.dp, MintDeep, RoundedCornerShape(8.dp)
                            ) else Modifier
                        )
                )
            }

            StickerKind.IMAGE -> {
                val bitmap = remember(sticker.data) {
                    ImageUtils.decodeScaledBitmapFromFile(sticker.data, 720)
                }
                if (sticker.data == "cat") {
                    androidx.compose.foundation.Image(
                        painter = painterResource(R.drawable.cat_default),
                        contentDescription = "芝麻贴纸",
                        modifier = Modifier
                            .size(120.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                } else if (bitmap != null) {
                    androidx.compose.foundation.Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = "照片贴纸",
                        modifier = Modifier.width(200.dp)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(80.dp)
                            .background(CardCream, RoundedCornerShape(12.dp))
                    )
                }
            }

            StickerKind.TAG -> {
                val parts = sticker.data.split("|")
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            Color(parts.getOrNull(2)?.toLongOrNull() ?: 0xFFF9E2B8)
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(text = parts.getOrNull(0) ?: "✨", fontSize = 15.sp)
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = parts.getOrNull(1) ?: "",
                        fontSize = 14.sp,
                        color = InkBrown
                    )
                }
            }
        }
    }
}

@Composable
private fun TextEditDialog(
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var text by remember { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardCream,
        title = { Text(text = "✏️ 写点什么") },
        text = {
            TextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(text = "今天的小瞬间…") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { if (text.isNotBlank()) onConfirm(text.trim()) }) {
                Text(text = "写上", color = MintDeep)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(text = "取消", color = InkSoft) }
        }
    )
}

/** 图形选择卡片:小画板里画出真实形状预览 */
@Composable
private fun ShapeOption(
    shapeId: String,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(if (selected) MintGreen.copy(alpha = 0.35f) else CardCream)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MintDeep else LineSand,
                    shape = RoundedCornerShape(14.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(width = 46.dp, height = 30.dp)) {
                val ink = Color(0xFF4B3B2A)
                val w = 4.dp.toPx()
                when (shapeId) {
                    "line" -> drawLine(
                        color = ink,
                        start = Offset(2f, size.height - 4f),
                        end = Offset(size.width - 2f, 4f),
                        strokeWidth = w,
                        cap = androidx.compose.ui.graphics.StrokeCap.Round
                    )

                    "arrow" -> {
                        val start = Offset(2f, size.height - 4f)
                        val end = Offset(size.width - 2f, 4f)
                        drawLine(ink, start, end, strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        val angle = atan2(end.y - start.y, end.x - start.x)
                        val head = 12f
                        drawLine(
                            ink, end,
                            Offset(end.x + head * cos(angle + 2.6f), end.y + head * sin(angle + 2.6f)),
                            strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                        drawLine(
                            ink, end,
                            Offset(end.x + head * cos(angle - 2.6f), end.y + head * sin(angle - 2.6f)),
                            strokeWidth = w, cap = androidx.compose.ui.graphics.StrokeCap.Round
                        )
                    }

                    "rect" -> drawRoundRect(
                        color = ink,
                        topLeft = Offset(size.width * 0.12f, size.height * 0.16f),
                        size = Size(size.width * 0.76f, size.height * 0.68f),
                        cornerRadius = CornerRadius(10f),
                        style = Stroke(width = w)
                    )

                    "oval" -> drawOval(
                        color = ink,
                        topLeft = Offset(size.width * 0.1f, size.height * 0.12f),
                        size = Size(size.width * 0.8f, size.height * 0.76f),
                        style = Stroke(width = w)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            color = if (selected) InkBrown else InkSoft
        )
    }
}

@Composable
private fun ToolButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) MintGreen else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = when {
                selected -> Color(0xFF274434)
                enabled -> InkSoft
                else -> LineSand
            },
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(text = label, fontSize = 11.sp, color = if (selected) Color(0xFF274434) else InkSoft)
    }
}

/** 选中贴纸的操作条见 SelectionBar.kt:糖果色圆钮 */
