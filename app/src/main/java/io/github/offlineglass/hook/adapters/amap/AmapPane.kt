package io.github.offlineglass.hook.adapters.amap

/** A centered floating pill also leaves space on the right, but has equal side
 * insets. Only use a left card when the map actually occupies a second pane. */
internal fun amapCardLeft(
    parentWidth: Int, parentX: Int, nativeX: Int, nativeWidth: Int, density: Float,
): Int? {
    if (density <= 0f || parentWidth < 600f * density || nativeWidth < 160f * density) return null
    val left = nativeX - parentX
    val rightGap = parentWidth - left - nativeWidth
    return left.takeIf { it >= 0 && rightGap - it >= 96f * density }
}
