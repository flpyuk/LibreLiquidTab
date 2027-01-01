package io.github.offlineglass.hook.adapters.qq

import android.content.Context
import io.github.offlineglass.hook.GlassHostLayout
import io.github.offlineglass.hook.adapters.AppNavigationState
import android.view.View
import android.view.ViewGroup
import io.github.offlineglass.hook.NavigationCandidate
import io.github.offlineglass.hook.adapters.AdapterNavigationSearch
import io.github.offlineglass.hook.adapters.TargetAdapter
import io.github.offlineglass.targets.AdapterSource
import io.github.offlineglass.targets.TargetSpec

private const val ROW = "com.tencent.mobileqq.widget.QQTabLayout"

internal val targetSpec = TargetSpec(
    "qq", "com.tencent.mobileqq", "QQ", AdapterSource.DEDICATED,
    activityHints = setOf("com.tencent.mobileqq.activity.SplashActivity"),
    classHints = setOf(ROW), preferredSlots = 3..4,
    defaultAccentColor = 0xFF0099FF.toInt(),
)

/** QQ also uses horizontal scrollers for feeds. Bind only the native home tabs. */
internal object QqAdapter : TargetAdapter {
    override val key = "qq"
    override val nativeSelectionReliable = true
    override val ownsNavigationFinding = true
    override val recheckNavigationBindingOnLayout = true

    // A Material TabView changes selection on both taps and native Back.
    // Read the tab itself, not its animated children or unread badge.
    override fun createNavigationState(context: Context) = object : AppNavigationState {
        private var lastSelection = -1

        override fun resolveSelectedIndex(source: ViewGroup?, slotCount: Int): Int? {
            val strip = source?.getChildAt(0) as? ViewGroup ?: return null
            if (strip.childCount != slotCount) return null
            return (0 until slotCount).singleOrNull { strip.getChildAt(it).isSelected }
        }

        override fun onHostFrame(host: View) {
            val glass = host as? GlassHostLayout ?: return
            val index = resolveSelectedIndex(glass.adapterNavigationSource, glass.adapterSlotCount) ?: return
            if (index == lastSelection) return
            lastSelection = index
            if (glass.adapterSelectedIndex != index) glass.snapToNavigationIndex(index)
            glass.invalidateNavigationSnapshot()
            glass.scheduleNavigationSnapshotRefresh(longArrayOf(80L, 300L))
        }
    }

    private fun slots(view: ViewGroup): Int? {
        if (view.javaClass.name != ROW || view.childCount != 1) return null
        val strip = view.getChildAt(0) as? ViewGroup ?: return null
        if (strip.childCount !in 3..4) return null
        for (i in 0 until strip.childCount) {
            val tab = strip.getChildAt(i)
            if (tab.javaClass.name != "com.google.android.material.tabs.TabLayout\$TabView" ||
                tab.visibility != View.VISIBLE || tab.width <= 0 || tab.height <= 0) return null
        }
        return strip.childCount
    }

    override fun findNavigation(root: View, spec: TargetSpec): NavigationCandidate? {
        val row = AdapterNavigationSearch.findFirst(root) {
            slots(it) != null && it.isAttachedToWindow && it.isShown &&
                it.width >= root.width * .6f && it.yInRoot(root) >= root.height * .6f
        } ?: return null
        return NavigationCandidate(row, slots(row) ?: return null, 1000)
    }

    private fun View.yInRoot(root: View): Int {
        val position = IntArray(2)
        getLocationInWindow(position)
        val y = position[1]
        root.getLocationInWindow(position)
        return y - position[1]
    }

    override fun estimateSlotCount(group: ViewGroup, spec: TargetSpec) = slots(group) ?: 0
    override fun acceptsNavigationSource(navigation: ViewGroup) = slots(navigation) != null
}
