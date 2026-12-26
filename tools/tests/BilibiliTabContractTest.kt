package io.github.offlineglass.hook.adapters.bilibili

private class a9l
private class BottomTabComponent
private class NativeTabs(val cells: List<String>, val model: a9l, val position: Int, val owner: BottomTabComponent) {
    var clicked = -1
    operator fun invoke(index: Int) { clicked = index }
}
private class OtherTabs(val cells: List<String>, val model: a9l, val position: Int, val owner: Any) {
    operator fun invoke(index: Int) = index
}
private class BoxedTabs(val cells: List<String>, val model: a9l, val position: Int, val owner: BottomTabComponent) {
    operator fun invoke(index: Int?) = index
}
private class ErasedTabs(val cells: List<String>, val model: a9l, val position: Int, val owner: BottomTabComponent) {
    operator fun invoke(index: Any) = index as Int
}

fun main() {
    check(BilibiliTabContract.resolve(OtherTabs::class.java) == null)
    val binding = checkNotNull(BilibiliTabContract.resolve(NativeTabs::class.java))
    val cells = listOf("首页", "动态", "发布", "会员购", "我的")
    val owner = BottomTabComponent()
    val model = a9l()
    val native = NativeTabs(cells, model, 0, owner)
    for (i in listOf(0, 1, 3, 4, 0)) {
        check(binding.selection(arrayOf(cells, model, i, owner)) == i)
        binding.invoke.invoke(native, i)
        check(native.clicked == i)
    }
    for (i in listOf(-1, 2, 5)) check(binding.selection(arrayOf(cells, model, i, owner)) == null)
    check(binding.selection(arrayOf(cells.drop(1), model, 0, owner)) == null)
    for (callback in listOf(BoxedTabs(cells, model, 0, owner), ErasedTabs(cells, model, 0, owner))) {
        val resolved = checkNotNull(BilibiliTabContract.resolve(callback.javaClass))
        check(resolved.invoke.invoke(callback, 4) == 4)
    }
}
