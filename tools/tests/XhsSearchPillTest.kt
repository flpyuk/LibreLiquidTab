package io.github.offlineglass.hook.adapters.xhs

fun main() {
    with(XhsSearchPill) {
        for (text in listOf(" 搜索 ", "搜尋", "搜一搜", "Search", "SEARCH")) check(searchLabel(text))
        for (text in listOf(null, "", "搜索设置", "热门搜索", "Search history", "扫一扫", "发布")) check(!searchLabel(text))
        check(aligned(6, -4, 66, 32, 360, 1f))
        check(aligned(-12, 27, 180, 90, 1080, 3f))
        check(!aligned(-90, -4, 66, 32, 360, 1f))
        check(!aligned(6, 90, 66, 32, 360, 1f))
        check(!aligned(6, 0, 8, 8, 360, 1f))
        check(!aligned(6, 0, 350, 32, 360, 1f))
        check(!aligned(6, 0, 66, 0, 360, 1f))
    }
}
