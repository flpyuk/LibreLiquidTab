package io.github.offlineglass.hook.adapters.amap

/** Run on the JVM with AmapPane.kt. Coordinates from LiquidTab issue #38. */
fun main() {
    val outer = 520 / 160f
    val inner = 442 / 160f
    check(amapCardLeft(1140, 0, 0, 1140, outer) == null)
    val left = checkNotNull(amapCardLeft(2248, 0, 33, 978, inner))
    check(left == 33 && left + 978 == 1011)
    check(amapCardLeft(2248, 90, 123, 978, inner) == left)
    check(amapCardLeft(1140, 0, 65, 1010, outer) == null)
    // Centered narrow bars, transient empty layouts and translated-offscreen rows.
    check(amapCardLeft(2248, 0, 635, 978, inner) == null)
    check(amapCardLeft(2248, 0, 33, 0, inner) == null)
    check(amapCardLeft(2248, 90, 33, 978, inner) == null)
    check(amapCardLeft(2248, 0, 1800, 978, inner) == null)
}
