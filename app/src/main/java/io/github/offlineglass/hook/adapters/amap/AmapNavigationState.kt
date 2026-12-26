package io.github.offlineglass.hook.adapters.amap

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.BlendModeColorFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.ViewOutlineProvider
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import io.github.offlineglass.hook.GlassHostLayout
import io.github.offlineglass.hook.glassHostBottomMarginPx
import io.github.offlineglass.hook.glassHostHeightPx
import io.github.offlineglass.hook.symmetricGlassHostWidthPx
import io.github.offlineglass.hook.compat.XposedBridge
import io.github.offlineglass.hook.adapters.AdapterNavigationFrame
import io.github.offlineglass.hook.adapters.AppNavigationState
import io.github.offlineglass.hook.adapters.localizeNavigationLabel
import kotlin.math.max

/** Amap's native LiteTabBar assets and AI-chat page gate, scoped to one glass host. */
internal class AmapNavigationState(private val context: Context) : AppNavigationState {
    private val icons = arrayOfNulls<Bitmap>(8)
    private val labels = arrayOfNulls<String>(8)
    private var populated = false
    private var bound = emptyList<ViewGroup>()
    private var names = emptyList<String>()
    private var retryAt = 0L
    private var retries = 0
    private var artworkVersion = 0L
    private val titleId by lazy { context.resources.getIdentifier("tab_name_v2", "id", context.packageName) }
    private val imageId by lazy { context.resources.getIdentifier("tab_img", "id", context.packageName) }
    private fun title(cell: ViewGroup) = if (titleId == 0) null else cell.findViewById<TextView>(titleId)
    override val glasmioTabLabels get() = names
    override fun glasmioArtworkKey(): Any = artworkVersion
    private var aiChatCacheAt = 0L
    private var aiChatCached = false
    private var aiChatRoot: View? = null
    private var aiChatLayoutDirty = true
    private val aiChatLayoutListener = android.view.ViewTreeObserver.OnGlobalLayoutListener {
        aiChatLayoutDirty = true
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        textAlign = Paint.Align.CENTER
    }

    override val readyForDrawing: Boolean get() = populated

    // Replaying a SurfaceView ancestor inside the lens also replays its HWUI
    // position callback, moving the actual map surface to the lens coordinates.
    // Only record the native UI siblings above the map, in their original order.
    override val allowsSoftwareBackdropCapture = false
    override val backdropSceneViewsAreDescendants = true
    private val mapContainerId by lazy {
        context.resources.getIdentifier("map_container", "id", context.packageName)
    }
    private var mapContainer: ViewGroup? = null
    private var nextMapProbe = 0L
    private val overlays = ArrayList<View>(16)

    override fun backdropSceneViews(content: ViewGroup, hostIndex: Int): List<View> {
        overlays.clear()
        if (mapContainerId == 0) return overlays
        var map = mapContainer
        if (map == null || !map.isAttachedToWindow || map.rootView !== content.rootView) {
            mapContainer = null
            val now = SystemClock.uptimeMillis()
            if (now < nextMapProbe) return overlays
            nextMapProbe = now + 250L
            map = content.findViewById<View>(mapContainerId) as? ViewGroup ?: return overlays
            mapContainer = map
        }
        val owner = map.parent as? ViewGroup ?: return overlays
        var branch: View = owner
        var depth = 0
        while (branch.parent !== content && depth++ < 8) {
            branch = branch.parent as? View ?: return overlays
        }
        if (content.indexOfChild(branch) !in 0 until hostIndex) return overlays
        val start = owner.indexOfChild(map)
        if (start < 0 || owner.childCount > 64) return overlays
        for (i in start + 1 until owner.childCount) {
            val child = owner.getChildAt(i)
            if (child.visibility == View.VISIBLE && child !is android.view.SurfaceView)
                overlays.add(child)
        }
        return overlays
    }



    private fun cellIcon(cell: ViewGroup): Drawable? {
        val tabImgId = runCatching {
            context.resources.getIdentifier("tab_img", "id", context.packageName)
        }.getOrDefault(0)
        if (tabImgId != 0) {
            (cell.findViewById<View>(tabImgId) as? ImageView)?.drawable?.let { return it }
        }
        var best: ImageView? = null
        var bestArea = 0
        val stack = ArrayDeque<Pair<View, Int>>()
        stack += cell to 0
        while (stack.isNotEmpty()) {
            val (view, depth) = stack.removeLast()
            if (view is ImageView && depth <= 4) {
                val area = view.width * view.height
                if (area > bestArea && view.id != 0) {
                    bestArea = area
                    best = view
                }
            }
            if (view is ViewGroup && depth < 5) {
                for (i in 0 until view.childCount) stack += view.getChildAt(i) to (depth + 1)
            }
        }
        return best?.drawable?.takeIf { it.intrinsicWidth > 0 && it.intrinsicHeight > 0 }
            ?: best?.drawable
    }

    private fun cellLabel(cell: ViewGroup): String? {
        for (name in listOf("tab_name_v2", "tab_name")) {
            val id = runCatching {
                context.resources.getIdentifier(name, "id", context.packageName)
            }.getOrDefault(0)
            if (id != 0) {
                (cell.findViewById<View>(id) as? TextView)?.text?.toString()
                    ?.takeIf { it.isNotBlank() }?.let { return it }
            }
        }
        val stack = ArrayDeque<Pair<View, Int>>()
        stack += cell to 0
        while (stack.isNotEmpty()) {
            val (view, depth) = stack.removeLast()
            if (view is TextView && depth <= 4) {
                view.text?.toString()?.trim()?.takeIf { it.length in 1..6 }?.let { return it }
            }
            if (view is ViewGroup && depth < 5) {
                for (i in 0 until view.childCount) stack += view.getChildAt(i) to (depth + 1)
            }
        }
        return null
    }

    private fun iconBitmap(drawable: Drawable): Bitmap? {
        val w = drawable.intrinsicWidth
        val h = drawable.intrinsicHeight
        if (w <= 0 || h <= 0) return null
        return runCatching {
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val original = drawable.copyBounds()
            try {
                drawable.setBounds(0, 0, w, h)
                drawable.draw(canvas)
            } finally { drawable.bounds = original }
            bitmap
        }.onFailure { XposedBridge.log("[OfflineGlass][Amap] icon bitmap: $it") }.getOrNull()
    }

    private fun cellIconBitmap(cell: ViewGroup): Bitmap? {
        val iconContainerId = context.resources.getIdentifier("icon_img", "id", context.packageName)
        val iconContainer = if (iconContainerId != 0) cell.findViewById<View>(iconContainerId) else null
        if (iconContainer != null && iconContainer.width > 0 && iconContainer.height > 0 &&
            iconContainer.isShown && iconContainer.width <= cell.width && iconContainer.height <= cell.height) {
            runCatching {
                Bitmap.createBitmap(iconContainer.width, iconContainer.height, Bitmap.Config.ARGB_8888).also {
                    iconContainer.draw(Canvas(it))
                }
            }.getOrNull()?.let { bitmap ->
                val pixels = IntArray(bitmap.width * bitmap.height)
                bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
                if (pixels.any { it ushr 24 != 0 }) return bitmap
                bitmap.recycle()
            }
        }
        return cellIcon(cell)?.let(::iconBitmap)
    }

    private fun matches(row: List<ViewGroup>): Boolean =
        populated && row.size == bound.size && row.indices.all { i ->
            row[i] === bound[i] && (title(row[i])?.text?.toString()?.trim() ?: cellLabel(row[i])) == names[i]
        }

    private fun sync(source: ViewGroup, host: io.github.offlineglass.hook.GlassHostLayout?) {
        if (!source.isAttachedToWindow || !source.isShown || source.width <= 0) return
        val parent = bound.firstOrNull()?.parent as? ViewGroup
        if (parent != null && parent.childCount == bound.size && parent.isAttachedToWindow &&
            (parent === source || parent.parent === source) && matches(bound) &&
            bound.indices.all { i -> val cell = bound[i]
                cell.parent === parent && cell.isShown && cell.width > 0 &&
                    (i == 0 || bound[i-1].right <= cell.left) }) {
            host?.updateAdapterSlotCount(bound.size, host.adapterSelectedIndex)
            return
        }
        val now = SystemClock.uptimeMillis()
        if (now < retryAt) return
        val row = AmapAdapter.cells(source)
        if (row.isEmpty()) return
        if (matches(row)) {
            host?.updateAdapterSlotCount(row.size, host.adapterSelectedIndex)
            return
        }
        retryAt = now + 120L
        if (retries < 5) {
            retries++
            source.postInvalidateDelayed(130L)
        }
        val nextNames = row.map { cellLabel(it)?.trim()?.takeIf(String::isNotEmpty) ?: return }
        if (nextNames.distinct().size != row.size) return
        val images = row.map { cellIconBitmap(it) ?: return }
        val previous = names.getOrNull(host?.adapterSelectedIndex ?: 0)
        bound = row
        names = nextNames
        icons.fill(null)
        labels.fill(null)
        row.indices.forEach { icons[it] = images[it]; labels[it] = names[it] }
        populated = true
        retries = 0
        artworkVersion++
        retryAt = 0L
        AmapChrome.suppress(source)
        source.alpha = 0f
        val selected = nativeSelection() ?: names.indexOf(previous).coerceAtLeast(0)
        host?.updateAdapterSlotCount(row.size, selected)
        (host ?: source.rootView).postInvalidateOnAnimation()
    }

    private fun nativeSelection(): Int? = bound.indices.singleOrNull { i ->
        val cell = bound[i]
        cell.isSelected || cell.isActivated || title(cell)?.isSelected == true ||
            (imageId != 0 && cell.findViewById<View>(imageId)?.isSelected == true)
    }

    override fun confirmCommittedSelection(source: ViewGroup?, slotCount: Int): Int? =
        if (slotCount == bound.size) nativeSelection() else null

    private val location = IntArray(2)
    private val pane = Rect()
    override val bottomEdgePane: Rect? get() = pane.takeUnless { it.isEmpty }
    private var parentWidth = 0
    private var lastDensity = 0f
    private val capsule = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, view.height * .5f)
        }
    }

    private fun followTabBar(host: GlassHostLayout, source: ViewGroup) {
        val parent = host.parent as? FrameLayout ?: return
        val params = host.layoutParams as? FrameLayout.LayoutParams ?: return
        // The installer can bind the pill child as the projection source.
        val tabs = when {
            source.javaClass.name == AmapAdapter.TAB_BAR -> source
            else -> (source.parent as? ViewGroup)?.takeIf { it.javaClass.name == AmapAdapter.TAB_BAR }
        } ?: return
        if (!tabs.isShown || tabs.width <= 0 || parent.width <= 0 || tabs.rootView !== host.rootView) return
        if (host.outlineProvider !== capsule) {
            host.outlineProvider = capsule
            host.clipToOutline = true
            host.clipChildren = true
        }
        val density = parent.resources.displayMetrics.density
        val resized = parent.width != parentWidth || density != lastDensity
        if (!resized && pane.isEmpty && parent.width - tabs.width < 96f * density) return
        parent.getLocationInWindow(location)
        val parentX = location[0]
        tabs.getLocationInWindow(location)
        val x = amapCardLeft(parent.width, parentX, location[0], tabs.width, density)
        parentWidth = parent.width
        lastDensity = density
        if (x == null && pane.isEmpty && !resized) return
        val slots = host.adapterSlotCount
        val left = if (x != null) x - parent.paddingLeft else 0
        val gravity = Gravity.BOTTOM or if (x != null) Gravity.LEFT else Gravity.CENTER_HORIZONTAL
        val width = if (x != null) {
            if (!resized && pane.left == x && pane.width() == tabs.width &&
                params.width == tabs.width && params.leftMargin == left && params.gravity == gravity) return
            pane.set(x, 0, x + tabs.width, parent.height)
            tabs.width
        } else {
            // Folding can change both density and window width. Recompute the
            // normal floating width instead of restoring a stale pixel size.
            pane.setEmpty()
            host.fitBottomBarWidth(parent,
                symmetricGlassHostWidthPx(parent, density, host.config, slots), slots)
        }
        val height = glassHostHeightPx(density, host.config, context.packageName, slots)
        val bottom = glassHostBottomMarginPx(parent, host.config) + host.bottomBarMarginIncrease(parent)
        if (params.width == width && params.leftMargin == left && params.gravity == gravity &&
            params.height == height && params.bottomMargin == bottom) return
        params.width = width
        params.leftMargin = left
        params.gravity = gravity
        params.height = height
        params.bottomMargin = bottom
        host.layoutParams = params
    }

    override fun onHostFrame(host: View) {
        val bar = host as? GlassHostLayout ?: return
        bar.adapterNavigationSource?.let {
            sync(it, bar)
            followTabBar(bar, it)
        }
    }

    override fun prepare(source: ViewGroup?, schedule: (Long, () -> Unit) -> Unit) {
        if (!populated && source != null) sync(source, null)
    }

    override fun draw(canvas: Canvas, frame: AdapterNavigationFrame) {
        if (!populated || frame.slotCount <= 0 || frame.width <= 0 || frame.height <= 0) return
        with(frame) {
            val horizontalPadding = 4f * density
            val unselectedColor = if (darkGlass) 0xFFE6E6E6.toInt() else 0xFF5F6672.toInt()
            val itemScale = if (glasmio) extraScale else iconScale * extraScale
            labelPaint.textSize = 11f * scaledDensity
            val fm = labelPaint.fontMetrics
            val labelHeight = fm.descent - fm.ascent
            val viewport = if (glasmio) glasmioIconPx else 31.68f * density
            val gap = 3f * density
            val groupTop = height / 2f - (viewport + gap + labelHeight) / 2f
            val iconCenterY = if (iconOnly) height / 2f else groupTop + viewport / 2f
            val labelBaseline = groupTop + viewport + gap - fm.ascent
            for ((visualIndex, index) in enabledIndices.withIndex()) {
                val selected = if (glasmio) hideSelectedForOptics else index == selectedIndex
                val centerX = horizontalPadding + (visualIndex + 0.5f) * slotWidth
                val bitmap = icons.getOrNull(index)?.takeUnless(Bitmap::isRecycled) ?: continue
                val label = labels.getOrNull(index)
                val color = if (selected) accentColor else unselectedColor
                val w = bitmap.width.toFloat().coerceAtLeast(1f)
                val h = bitmap.height.toFloat().coerceAtLeast(1f)
                val scale = (viewport / max(w, h)).coerceAtMost(1.15f)
                val dw = w * scale
                val dh = h * scale
                canvas.save()
                canvas.scale(itemScale, itemScale, centerX, iconCenterY)
                iconPaint.colorFilter = BlendModeColorFilter(color, BlendMode.SRC_IN)
                iconPaint.alpha = if (selected) 255 else 235
                canvas.drawBitmap(bitmap, null, RectF(centerX - dw / 2f, iconCenterY - dh / 2f,
                    centerX + dw / 2f, iconCenterY + dh / 2f), iconPaint)
                if (!iconOnly && label != null) {
                    labelPaint.color = color
                    labelPaint.alpha = if (selected) 255 else 235
                    canvas.drawText(frame.localizeNavigationLabel(label), centerX, labelBaseline, labelPaint)
                }
                canvas.restore()
            }
        }
        iconPaint.colorFilter = null
        iconPaint.alpha = 255
        labelPaint.alpha = 255
    }

    override fun performTap(host: View, source: ViewGroup?, index: Int, slotCount: Int): Boolean {
        source ?: return false
        val nativeCells = AmapAdapter.cells(source)
        if (nativeCells.size != slotCount || !matches(nativeCells)) return false
        val tab = nativeCells.getOrNull(index)?.takeIf { it.isAttachedToWindow } ?: return false
        return tab.performClick()
    }

    override fun pageAllowsNavigation(root: View?): Boolean = !isAiChatActive(root)

    private fun isAiChatActive(root: View?): Boolean {
        root ?: return aiChatCached
        if (root !== aiChatRoot) {
            aiChatRoot?.viewTreeObserver?.takeIf { it.isAlive }
                ?.removeOnGlobalLayoutListener(aiChatLayoutListener)
            aiChatRoot = root
            root.viewTreeObserver.addOnGlobalLayoutListener(aiChatLayoutListener)
            aiChatLayoutDirty = true
        }
        val now = SystemClock.uptimeMillis()
        val fallbackInterval = if (aiChatCached) 500L else 2_000L
        if (!aiChatLayoutDirty && now - aiChatCacheAt < fallbackInterval) return aiChatCached
        aiChatLayoutDirty = false
        aiChatCacheAt = now
        val stack = ArrayDeque<View>()
        stack += root
        var found = false
        var scanned = 0
        while (stack.isNotEmpty() && !found) {
            val view = stack.removeLast()
            val cls = view.javaClass.name
            if (cls.contains("ainative") &&
                (cls.contains("Chat") || cls.contains("AIChat") || cls.contains("AJXContainer"))) {
                found = view.isShown
            }
            if (!found && view is ViewGroup && scanned++ < 4096) {
                for (i in 0 until view.childCount) stack += view.getChildAt(i)
            }
        }
        aiChatCached = found
        return found
    }

    override fun dispose() {
        aiChatRoot?.viewTreeObserver?.takeIf { it.isAlive }
            ?.removeOnGlobalLayoutListener(aiChatLayoutListener)
        aiChatRoot = null
        mapContainer = null
        overlays.clear()
        // Submitted display lists may still reference the previous bitmaps.
        icons.fill(null)
        labels.fill(null)
        populated = false
        bound = emptyList()
        names = emptyList()
        retryAt = 0L
    }
}
