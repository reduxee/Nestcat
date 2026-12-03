package com.nestcat.app.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** 撤销/重做的原子操作 */
sealed interface EditCommand {
    data class AddStroke(val stroke: StrokeLayer) : EditCommand
    data class EraseStrokes(val strokes: List<StrokeLayer>) : EditCommand
    /** 整表替换笔迹(用于"分割擦除":一条笔迹被擦成多段) */
    data class ReplaceStrokes(val before: List<StrokeLayer>, val after: List<StrokeLayer>) : EditCommand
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
    viewportWidth: Float,
    viewportHeight: Float,
    val densityPxPerDp: Float,
    layers: EntryLayers?
) {
    /** 视口(工具条伸缩会让它变化,只更新数值,不重建引擎) */
    var viewportWidth = viewportWidth
        private set
    var viewportHeight = viewportHeight
        private set

    /** 相机:缩放 + 平移(屏幕像素) */
    var camScale by mutableFloatStateOf(1f)
    var camTx by mutableFloatStateOf(0f)
    var camTy by mutableFloatStateOf(0f)

    var paperId by mutableStateOf(initialPaperId)

    /** 纸宽 = 屏幕 2 倍(旧数据更大时保留原尺寸,内容不丢) */
    val paperWidth: Float = maxOf(
        viewportWidth * PAPER_SCALE,
        layers?.paperWidth ?: 0f
    )

    /** 纸高 = 屏幕 2 倍(旧数据更大时保留原尺寸,内容不丢) */
    var paperHeight by mutableFloatStateOf(
        maxOf(
            viewportHeight * PAPER_SCALE,
            layers?.paperHeight ?: 0f,
            layers?.legacyImageHeight ?: 0f
        )
    )

    /** 老数据背景图 */
    var legacyImagePath by mutableStateOf(layers?.legacyImagePath)
    var legacyImageWidth by mutableFloatStateOf(layers?.legacyImageWidth ?: 0f)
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
        val newScale = (camScale * safeZoom).coerceIn(MIN_SCALE, MAX_SCALE)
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

    /** 工具条伸缩导致画布尺寸变化时调用:更新边界,不清空图层 */
    fun updateViewport(w: Float, h: Float) {
        if (w <= 0f || h <= 0f) return
        viewportWidth = w
        viewportHeight = h
        clampCamera()
    }

    /** 打开时把视野对准内容中心;空纸则对准纸中心 */
    fun centerCameraOnContent() {
        var left = Float.MAX_VALUE
        var top = Float.MAX_VALUE
        var right = -Float.MAX_VALUE
        var bottom = -Float.MAX_VALUE
        var has = false

        if (legacyImageHeight > 0f) {
            has = true
            left = 0f
            top = 0f
            right = legacyImageWidth.takeIf { it > 0f } ?: paperWidth
            bottom = legacyImageHeight
        }
        strokes.forEach { s ->
            if (s.xs.isNotEmpty()) {
                has = true
                left = min(left, s.xs.min())
                right = max(right, s.xs.max())
                top = min(top, s.ys.min())
                bottom = max(bottom, s.ys.max())
            }
        }
        stickers.forEach { s ->
            has = true
            val half = 80f * s.scale
            left = min(left, s.x - half)
            right = max(right, s.x + half)
            top = min(top, s.y - half)
            bottom = max(bottom, s.y + half)
        }

        if (!has) {
            camTx = (viewportWidth - paperWidth) / 2f
            camTy = (viewportHeight - paperHeight) / 2f
        } else {
            camTx = viewportWidth / 2f - (left + right) / 2f * camScale
            camTy = viewportHeight / 2f - (top + bottom) / 2f * camScale
            clampCamera()
        }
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
            is EditCommand.ReplaceStrokes -> {
                strokes.clear()
                strokes.addAll(command.after)
            }
            is EditCommand.AddSticker -> stickers.add(command.sticker)
            is EditCommand.TransformSticker -> replaceSticker(command.after)
            is EditCommand.RemoveSticker -> stickers.removeAll { it.id == command.sticker.id }
        }
    }

    private fun revertCommand(command: EditCommand) {
        when (command) {
            is EditCommand.AddStroke -> strokes.removeAll { it.id == command.stroke.id }
            is EditCommand.EraseStrokes -> strokes.addAll(command.strokes)
            is EditCommand.ReplaceStrokes -> {
                strokes.clear()
                strokes.addAll(command.before)
            }
            is EditCommand.AddSticker -> stickers.removeAll { it.id == command.sticker.id }
            is EditCommand.TransformSticker -> replaceSticker(command.before)
            is EditCommand.RemoveSticker -> stickers.add(command.sticker)
        }
    }

    private fun replaceSticker(sticker: StickerLayer) {
        val index = stickers.indexOfFirst { it.id == sticker.id }
        if (index >= 0) stickers[index] = sticker
    }

    // ---------- 橡皮:滑到哪里擦哪里(把经过的部分分割掉) ----------
    private var eraseSnapshot: List<StrokeLayer>? = null

    fun beginErase() {
        eraseSnapshot = strokes.toList()
    }

    /** 用最新的橡皮段做增量分割:只擦橡皮经过的部分,笔迹其余部分保留 */
    fun eraseIncrementally(newPoints: List<Offset>, eraserRadius: Float) {
        if (newPoints.isEmpty() || strokes.isEmpty()) return
        val rebuilt = mutableListOf<StrokeLayer>()
        for (stroke in strokes) {
            rebuilt.addAll(splitStrokeByEraser(stroke, newPoints, eraserRadius))
        }
        strokes.clear()
        strokes.addAll(rebuilt)
    }

    fun endErase() {
        val before = eraseSnapshot ?: return
        eraseSnapshot = null
        if (strokes.toList() != before) {
            record(EditCommand.ReplaceStrokes(before, strokes.toList()))
        }
    }

    private fun splitStrokeByEraser(
        stroke: StrokeLayer,
        trail: List<Offset>,
        eraserRadius: Float
    ): List<StrokeLayer> {
        val threshold = eraserRadius + stroke.width / 2f
        val xs = stroke.xs
        val ys = stroke.ys
        if (xs.isEmpty()) return emptyList()
        if (xs.size == 1) {
            val erased = distanceToTrail(Offset(xs[0], ys[0]), trail) < threshold
            return if (erased) emptyList() else listOf(stroke)
        }
        val keepSegment = BooleanArray(xs.size - 1)
        for (i in 0 until keepSegment.size) {
            val a = Offset(xs[i], ys[i])
            val b = Offset(xs[i + 1], ys[i + 1])
            keepSegment[i] = !segmentInEraser(a, b, trail, threshold)
        }
        val runs = mutableListOf<StrokeLayer>()
        var runStart = -1
        for (i in keepSegment.indices) {
            if (keepSegment[i]) {
                if (runStart == -1) runStart = i
            } else if (runStart != -1) {
                emitRun(stroke, runStart, i + 1, runs)
                runStart = -1
            }
        }
        if (runStart != -1) emitRun(stroke, runStart, xs.size, runs)
        return runs
    }

    private fun emitRun(
        stroke: StrokeLayer,
        startIdx: Int,
        endIdxExclusive: Int,
        runs: MutableList<StrokeLayer>
    ) {
        val count = endIdxExclusive - startIdx
        if (count < 2) return // 只剩一个孤点,丢弃
        runs.add(
            stroke.copy(
                id = newId(),
                xs = stroke.xs.subList(startIdx, endIdxExclusive),
                ys = stroke.ys.subList(startIdx, endIdxExclusive)
            )
        )
    }

    private fun segmentInEraser(
        a: Offset,
        b: Offset,
        trail: List<Offset>,
        threshold: Float
    ): Boolean {
        val steps = (EditorEngine.dist(a, b) / (threshold / 2f))
            .toInt().coerceIn(1, 24)
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val p = Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)
            if (distanceToTrail(p, trail) < threshold) return true
        }
        return false
    }

    private fun distanceToTrail(p: Offset, trail: List<Offset>): Float {
        var bestSq = Float.MAX_VALUE
        for (t in trail) {
            val dx = p.x - t.x
            val dy = p.y - t.y
            val d2 = dx * dx + dy * dy
            if (d2 < bestSq) bestSq = d2
        }
        return sqrt(bestSq)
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

    /**
     * 选中贴纸后的双指手势:贴纸跟随手指平移、原地缩放旋转(画布任何位置都生效)。
     * 手势的 pan/zoom 是屏幕坐标,贴纸存的是纸面逻辑坐标,平移量要除以相机缩放换算;
     * 缩放绕贴纸自身中心而不是手势质心——否则手指离贴纸越远,贴纸被拽得越远(乱飘)。
     */
    fun transformStickerByGesture(
        id: Long,
        zoom: Float,
        pan: Offset,
        rotationDelta: Float
    ) {
        val index = stickers.indexOfFirst { it.id == id }
        if (index < 0) return
        val s = stickers[index]
        val safeZoom = zoom.coerceIn(0.85f, 1.18f) // 单帧限幅,和相机手势一致,防抖
        stickers[index] = s.copy(
            x = s.x + pan.x / camScale,
            y = s.y + pan.y / camScale,
            scale = (s.scale * safeZoom).coerceIn(0.3f, 5f),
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

        /** 缩放下限:纸是屏幕 2 倍,0.5 倍时整幅画布正好铺满一屏 */
        const val MIN_SCALE = 0.5f

        const val MAX_UNDO = 60

        /** 纸宽高都是屏幕的几倍 */
        const val PAPER_SCALE = 2

        /** 两点距离 */
        fun dist(a: Offset, b: Offset): Float = sqrt((a.x - b.x) * (a.x - b.x) + (a.y - b.y) * (a.y - b.y))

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
