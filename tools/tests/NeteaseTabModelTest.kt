package io.github.offlineglass.hook.adapters.netease

/** Run with NeteaseTabModel.kt and NeteaseConstants.kt on the JVM. */
fun main() {
    fun legacy(vararg codes: String) = NeteaseTabModel.read(codes.toList()) { error("legacy title lookup") }
    val minimal = checkNotNull(legacy("main", "mine"))
    check(minimal.slotCount == 4 && minimal.roles == listOf(0, 3) && minimal.hiddenMask(false) == 6)
    val follow = checkNotNull(legacy("main", "follow", "mine"))
    check(follow.roles == listOf(0, 2, 3) && follow.hiddenMask(true) == 6)
    val full = checkNotNull(legacy("main", "search", "social", "mine"))
    check(full.slotCount == 4 && full.hiddenMask(false) == 0 && full.hiddenMask(true) == 4)
    check(legacy("main", "social", "follow", "mine") == null)
    check(legacy("main", "unknown", "mine") == null)

    val codes = listOf("main", "opaque1", "opaque2", "social", "mine")
    val titles = listOf("推荐", "发现", "漫游", "笔记", "我的")
    fun read(labels: List<String?>, keys: List<String> = codes) =
        NeteaseTabModel.read(keys) { NeteaseTabModel.knownTitle(labels.getOrNull(it)) }
    val five = checkNotNull(read(titles))
    check(five.slotCount == 5 && five.nativeLabels == titles && five.roles == listOf(0, 1, 2, 3, 4))
    check(five.hiddenMask(true) == null && five.hiddenMask(false) == null)
    check(read(titles.reversed(), codes.reversed())?.nativeLabels == titles.reversed())
    check(read(titles.dropLast(1)) == null)
    check(read(titles.dropLast(1) + "推荐") == null)
    check(read(titles.dropLast(1) + "其他") == null)
    check(read(titles, codes.dropLast(1) + "main") == null)
    check(read(titles, codes.dropLast(1) + "") == null)
    check(read(titles, codes + "extra") == null)
    val xiaobao = listOf("首页", "搜索", "小宝", "笔记", "我的")
    val xiaobaoCodes = listOf("main", "search", "opaque3", "social", "mine")
    val actual = checkNotNull(read(xiaobao, xiaobaoCodes))
    check(actual.nativeLabels == xiaobao && actual.hiddenMask(false) == null)
    check(actual.roles == listOf(0, 1, 2, 3, 4) && actual.slotCount == 5)
    check(read(xiaobao.reversed(), xiaobaoCodes.reversed())?.nativeLabels == xiaobao.reversed())
    check(read(listOf("首页", "搜索", "漫游", "笔记", "我的"), xiaobaoCodes) == null)
    check(read(listOf("推荐", "发现", "小宝", "笔记", "我的"), codes) == null)
    println("PASS NetEase legacy roles and native five-tab order")
}
