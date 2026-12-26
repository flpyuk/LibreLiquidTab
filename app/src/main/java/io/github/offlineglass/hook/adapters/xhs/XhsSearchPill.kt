package io.github.offlineglass.hook.adapters.xhs

/** Match only a small search control next to the right edge of HomeTabLayout. */
internal object XhsSearchPill {
    fun aligned(gap: Int, centerOffset: Int, width: Int, height: Int, headerWidth: Int, density: Float) =
        gap >= -8f * density && kotlin.math.abs(centerOffset) <= 16f * density &&
            width >= 20f * density && width <= headerWidth * .4f && height > 0 && height <= 64f * density

    fun searchLabel(value: CharSequence?): Boolean {
        val label = value?.toString()?.trim() ?: return false
        return label == "搜索" || label == "搜尋" || label == "搜一搜" || label.equals("Search", true)
    }
}
