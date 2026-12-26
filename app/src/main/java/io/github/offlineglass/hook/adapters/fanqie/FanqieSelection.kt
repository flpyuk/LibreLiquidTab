package io.github.offlineglass.hook.adapters.fanqie

/** One native row owns this state. A rebuilt row starts with no inferred selection. */
internal class FanqieSelection {
    private var current: Int? = null
    private var pendingUntil = 0L

    fun clicked(index: Int, now: Long) {
        current = index
        pendingUntil = now + CONFIRM_MS
    }

    fun resolve(native: Int?, now: Long): Int? {
        // A hidden row can briefly mark zero or several titles during a page switch.
        // Neither state should hand the indicator back to a generic child-view guess.
        if (native != null && (native == current || now >= pendingUntil)) {
            current = native
            pendingUntil = 0L
        }
        return current
    }

    companion object {
        const val CONFIRM_MS = 500L
    }
}
