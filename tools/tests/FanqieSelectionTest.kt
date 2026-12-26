package io.github.offlineglass.hook.adapters.fanqie

/** Run with FanqieSelection.kt on the JVM. No Android or app classes required. */
fun main() {
    val row = FanqieSelection()
    check(row.resolve(null, 0) == null)
    check(row.resolve(0, 1) == 0)
    row.clicked(3, 10)
    check(row.resolve(0, 20) == 3)
    check(row.resolve(null, 30) == 3)
    check(row.resolve(3, 40) == 3)
    // Native confirmation releases the guard, e.g. for an immediate Back action.
    check(row.resolve(0, 50) == 0)
    check(row.resolve(null, 60) == 0)

    row.clicked(3, 100)
    row.clicked(1, 200)
    check(row.resolve(3, 100 + FanqieSelection.CONFIRM_MS) == 1)
    check(row.resolve(1, 610) == 1)

    // A listener can handle a click without switching pages.
    row.clicked(3, 700)
    check(row.resolve(1, 700 + FanqieSelection.CONFIRM_MS) == 1)
    check(FanqieSelection().resolve(null, 1300) == null)
    println("PASS Fanqie selection handoff")
}
