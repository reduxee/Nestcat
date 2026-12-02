package com.nestcat.app.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sqrt

/** 撤销/重做的原子操作 */
sealed interface EditCommand {
    data class AddStroke(val stroke: StrokeLayer) : EditCommand
    data class EraseStrokes(val strokes: List<StrokeLayer>) : EditCommand
    data class AddSticker(val sticker: StickerLayer) : EditCommand
    data class TransformSticker(val before: StickerLayer, val after: StickerLayer) : EditCommand
    data class RemoveSticker(val sticker: StickerLayer) : EditCommand
}

/**
 * 编辑器核心状态:图层、相机、撤销重做、自动扩纸。
 * 逻辑坐标 = 纸的原始像素(不随屏幕缩放变化),屏幕坐标 -> 逻辑坐标由 camera 换算。
 */
class EditorEngine(
    initialPaperId: String,
    val viewportWidth: Float,
    val viewportHeight: Float,
    val densityPxPerDp: Float,
    layers: EntryLayers?
) {
    /** 相机:缩放 + 平移(屏幕像素) */
    var camScale by mutableFloatStateOf(1f)
    var camTx by mutableFloatStateOf(0f)
    var camTy by mutableFloatStateOf(0f)

    var paperId by mutableStateOf(initialPaperId)

    /** 纸的逻辑高度:初始 4 倍屏高,随内容自动增长 */
    var paperHeight by mutableFloatStateOf(
        maxOf(
            viewportHeight * INITIAL_SCREEN_COUNT,
            layers?.paperHeight?.takeIf { it > 0 } ?: 0f
        )
    )
    val paperWidth: Float = viewportWidth

    /** 老数据背景图 */
    var legacyImagePath by mutableStateOf(layers?.legacyImagePath)
    var legacyImageHeight by mutableFloatStateOf(layers?.legacyImageHeight ?: 0f)

    /** 是否有未保存的编辑 */
    val hasEdits: Boolean
        get() = undoStack.isNotEmpty() || redoStack.isNotEmpty()

    val strokes = mutableStateListOf<StrokeLayer>()
    val stickers = mutableStateListOf<StickerLayer>()

    /** 正在画的一条笔迹(实时预览) */
    var pendingStroke by mutableStateOf<StrokeLayer?>(null)

    /** 正在擦除时橡皮走过的点(屏幕逻辑坐标,用于预览圆点连线) */
    var eraserTrail by mutableStateOf<List<Offset>>(emptyList())

    var selectedStickerId by mutableStateOf<Long?>(null)

    private val undoStack = ArrayDeque<EditCommand>()
    private val redoStack = ArrayDeque<EditCommand>()
    private var nextId = System.currentTimeMillis()

    init {
        // 关键:把持久化的图层装回来(漏了这步会导致重开后画布空白)
        layers?.let {
            strokes.addAll(it.strokes)
            stickers.addAll(it.stickers)
        }
        if (legacyImageHeight > paperHeight) paperHeight = legacyImageHeight
    }

    fun newId(): Long = ++nextId

    // ---------- 相机 ----------
    fun toLogical(screen: Offset): Offset =
        Offset((screen.x - camTx) / camScale, (screen.y - camTy) / camScale)

    fun toScreen(logical: Offset): Offset =
        Offset(logical.x * camScale + camTx, logical.y * camScale + camTy)

    /** 双指变化:以变化前的质心为锚点缩放,再叠加质心平移;带单帧限幅防抖 */
    fun applyCameraGesture(zoomChange: Float, pan: Offset, centroid: Offset) {
        val safeZoom = zoomChange.coerceIn(0.85f, 1.18f)
        val newScale = (camScale * safeZoom).coerceIn(1f, MAX_SCALE)
        val ratio = newScale / camScale
        // 锚点:让质心下的内容点跟随质心移动
        val nx = (camTx - centroid.x) * ratio + centroid.x + pan.x
        val ny = (camTy - centroid.y) * ratio + centroid.y + pan.y
        camScale = newScale
        clampCamera(nx, ny)
    }

    fun clampCamera(tx: Float = camTx, ty: Float = camTy) {
        // 不留任何纸外空白:水平方向贴满,垂直方向在整张纸范围内拖动
        val minX = viewportWidth - paperWidth * camScale
        val maxX = 0f
        val minY = viewportHeight - paperHeight * camScale
        val maxY = 0f
        camTx = tx.coerceIn(min(minX, maxX), maxX)
        camTy = ty.coerceIn(min(minY, maxY), maxY)
    }

    // ---------- 撤销 / 重做 ----------
    fun push(command: EditCommand) {
        applyCommand(command)
        record(command)
    }

    /** 只记录不应用(手势过程中已实时改过状态时用) */
    fun record(command: EditCommand) {
        undoStack.addLast(command)
        if (undoStack.size > MAX_UNDO) undoStack.removeFirst()
        redoStack.clear()
    }

    fun undo(): Boolean {
        val command = undoStack.removeLastOrNull() ?: return false
        revertCommand(command)
        redoStack.addLast(command)
        return true
    }

    fun redo(): Boolean {
        val command = redoStack.removeLastOrNull() ?: return false
        applyCommand(command)
        undoStack.addLast(command)
        return true
    }

    private fun applyCommand(command: EditCommand) {
        when (command) {
            is EditCommand.AddStroke -> strokes.add(command.stroke)
            is EditCommand.EraseStrokes -> strokes.removeAll { s -> command.strokes.any { it.id == s.id } }
            is EditCommand.AddSticker -> stickers.add(command.sticker)
            is EditCommand.TransformSticker -> replaceSticker(command.after)
            is EditCommand.RemoveSticker -> stickers.removeAll { it.id == command.sticker.id }
        }
    }

    private fun revertCommand(command: EditCommand) {
        when (command) {
            is EditCommand.AddStroke -> strokes.removeAll { it.id == command.stroke.id }
            is EditCommand.EraseStrokes -> strokes.addAll(command.strokes)
            is EditCommand.AddSticker -> stickers.removeAll { it.id == command.sticker.id }
            is EditCommand.TransformSticker -> replaceSticker(command.before)
            is EditCommand.RemoveSticker -> stickers.add(command.sticker)
        }
    }

    private fun replaceSticker(sticker: StickerLayer) {
        val index = stickers.indexOfFirst { it.id == sticker.id }
        if (index >= 0) stickers[index] = sticker
    }

    // ---------- 橡皮 ----------
    /** 删掉与橡皮路径(逻辑坐标)距离小于阈值的笔迹,返回被擦掉的笔迹 */
    fun eraseAlong(trail: List<Offset>, eraserRadius: Float, recordUndo: Boolean): List<StrokeLayer> {
        if (trail.isEmpty()) return emptyList()
        val erased = strokes.filter { stroke -> strokeHit(stroke, trail, eraserRadius) }
        if (erased.isNotEmpty()) {
            strokes.removeAll { s -> erased.any { it.id == s.id } }
            if (recordUndo) record(EditCommand.EraseStrokes(erased))
        }
        return erased
    }

    fun eraseStrokeById(id: Long): StrokeLayer? {
        val stroke = strokes.firstOrNull { it.id == id } ?: return null
        strokes.removeAll { it.id == id }
        return stroke
    }

    fun addStrokeBack(stroke: StrokeLayer) {
        strokes.add(stroke)
    }

    // ---------- 贴纸手势 ----------
    private val gestureStarts = mutableMapOf<Long, StickerLayer>()

    fun beginStickerGesture(id: Long) {
        stickers.firstOrNull { it.id == id }?.let { gestureStarts[id] = it }
    }

    fun dragSticker(id: Long, dx: Float, dy: Float) {
        val index = stickers.indexOfFirst { it.id == id }
        if (index < 0) return
        val s = stickers[index]
        stickers[index] = s.copy(x = s.x + dx, y = s.y + dy)
    }

    fun transformSticker(id: Long, zoom: Float, rotationDelta: Float) {
        val index = stickers.indexOfFirst { it.id == id }
        if (index < 0) return
        val s = stickers[index]
        stickers[index] = s.copy(
            scale = (s.scale * zoom).coerceIn(0.3f, 5f),
            rotation = s.rotation + rotationDelta
        )
    }

    fun endStickerGesture(id: Long) {
        val before = gestureStarts.remove(id) ?: return
        val after = stickers.firstOrNull { it.id == id } ?: return
        if (before != after) record(EditCommand.TransformSticker(before, after))
    }

    fun updateSticker(sticker: StickerLayer) {
        val index = stickers.indexOfFirst { it.id == sticker.id }
        if (index >= 0) stickers[index] = sticker
    }

    private fun strokeHit(stroke: StrokeLayer, trail: List<Offset>, radius: Float): Boolean {
        val threshold = radius + stroke.width / 2f
        val thresholdSq = threshold * threshold
        // 笔迹采样点与橡皮轨迹点做近距离判定
        for (i in stroke.xs.indices) {
            val px = stroke.xs[i]
            val py = stroke.ys[i]
            for (t in trail) {
                val dx = px - t.x
                val dy = py - t.y
                if (dx * dx + dy * dy < thresholdSq) return true
            }
            // 笔迹线段与橡皮轨迹线段的粗略判定:取线段中点也参与
            if (i > 0) {
                val mx = (stroke.xs[i - 1] + px) / 2f
                val my = (stroke.ys[i - 1] + py) / 2f
                for (t in trail) {
                    val dx = mx - t.x
                    val dy = my - t.y
                    if (dx * dx + dy * dy < thresholdSq) return true
                }
            }
        }
        return false
    }

    // ---------- 导出 ----------
    fun toEntryLayers(): EntryLayers = EntryLayers(
        paperId = paperId,
        paperWidth = paperWidth,
        paperHeight = paperHeight,
        strokes = strokes.toList(),
        stickers = stickers.toList(),
        legacyImagePath = legacyImagePath,
        legacyImageHeight = legacyImageHeight
    )

    companion object {
        const val MAX_SCALE = 6f
        const val MAX_UNDO = 60

        /** 初始纸高 = 4 倍屏高(固定,不扩纸) */
        const val INITIAL_SCREEN_COUNT = 4

        /** 点到线段的最近距离 */
        fun pointSegmentDistance(p: Offset, a: Offset, b: Offset): Float {
            val abx = b.x - a.x
            val aby = b.y - a.y
            val apx = p.x - a.x
            val apy = p.y - a.y
            val abLenSq = abx * abx + aby * aby
            val t = if (abLenSq == 0f) 0f else ((apx * abx + apy * aby) / abLenSq).coerceIn(0f, 1f)
            val cx = a.x + abx * t
            val cy = a.y + aby * t
            return sqrt((p.x - cx) * (p.x - cx) + (p.y - cy) * (p.y - cy))
        }

        fun pointsMoved(a: Offset, b: Offset): Boolean =
            abs(a.x - b.x) > 1.5f || abs(a.y - b.y) > 1.5f
    }
}
