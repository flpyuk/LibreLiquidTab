package io.github.offlineglass.hook.adapters.netease

/** The old customizable row has stable roles, while 9.6.x's five titles follow native positions. */
internal class NeteaseTabModel private constructor(
    val roles: List<Int>,
    val nativeLabels: List<String>? = null,
) {
    val slotCount get() = nativeLabels?.size ?: NETEASE_LABELS.size

    // Only the old search/notes model supports the native visibility settings.
    fun hiddenMask(following: Boolean): Int? {
        if (nativeLabels != null) return null
        return (if (1 in roles) 0 else 2) or (if (SOCIAL in roles && !following) 0 else 4)
    }

    companion object {
        const val SOCIAL = 2
        private val codes = listOf("main", "search", "social", "mine")
        private val titleSets = setOf(
            setOf("首页", "搜索", "小宝", "笔记", "我的"),
            setOf("推荐", "发现", "漫游", "笔记", "我的"),
        )
        private val titles = titleSets.flatten().toSet()

        fun knownTitle(text: CharSequence?): String? =
            if (text?.length == 2) text.toString().takeIf { it in titles } else null

        fun read(nativeCodes: List<String>, titleAt: (Int) -> String?): NeteaseTabModel? {
            if (nativeCodes.size == 5) {
                if (nativeCodes.any { it.isBlank() } || nativeCodes.distinct().size != nativeCodes.size) return null
                val labels = nativeCodes.indices.map { titleAt(it) ?: return null }
                if (labels.toSet() !in titleSets) return null
                return NeteaseTabModel(nativeCodes.indices.toList(), labels)
            }
            if (nativeCodes.size !in 2..4) return null
            val roles = nativeCodes.map { if (it == "follow") SOCIAL else codes.indexOf(it) }
            if (-1 in roles || 0 !in roles || 3 !in roles || roles.distinct().size != roles.size) return null
            return NeteaseTabModel(roles)
        }
    }
}
