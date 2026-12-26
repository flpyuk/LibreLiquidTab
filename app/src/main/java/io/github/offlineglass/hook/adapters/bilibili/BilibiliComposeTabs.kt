package io.github.offlineglass.hook.adapters.bilibili

import android.os.Looper
import android.view.View
import android.view.ViewGroup
import io.github.offlineglass.hook.adapters.AdapterNavigationSearch
import io.github.offlineglass.hook.compat.XC_MethodHook
import io.github.offlineglass.hook.compat.XposedBridge
import java.lang.ref.WeakReference
import java.lang.reflect.Method
import java.util.WeakHashMap

/** 9.24.0 draws the tabs in Compose. Its page callback and selected index
 * come from the same composition, unlike the pager inside the Home tab. */
internal object BilibiliComposeTabs {
    private const val ROW = "tv.danmaku.bili.home.components.bottomtab.WindowAwareComposeView"
    private val rows = WeakHashMap<ViewGroup, Binding?>()
    private class Binding(callback: Any, val invoke: Method, val selected: Int) {
        val action = WeakReference(callback)
    }

    private val lifecycle = object : View.OnAttachStateChangeListener {
        override fun onViewAttachedToWindow(v: View) = Unit
        override fun onViewDetachedFromWindow(v: View) {
            if (v is ViewGroup) rows[v] = null
        }
    }

    fun install(loader: ClassLoader) {
        // Never bind by the short obfuscated name alone. On other builds the
        // normal TabHost / touch dispatch path must continue to work.
        val type = runCatching { loader.loadClass("w8l") }.getOrNull() ?: return
        val contract = BilibiliTabContract.resolve(type) ?: return
        val host = loader.loadClass(ROW)
        XposedBridge.hookAllConstructors(host, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                val row = param.thisObject as? ViewGroup ?: return
                if (param.hasThrowable() || Looper.myLooper() !== Looper.getMainLooper() || rows.containsKey(row)) return
                rows[row] = null
                row.addOnAttachStateChangeListener(lifecycle)
            }
        })
        XposedBridge.hookMethod(contract.constructor, object : XC_MethodHook() {
            override fun afterHookedMethod(param: MethodHookParam) {
                if (param.hasThrowable() || Looper.myLooper() !== Looper.getMainLooper()) return
                val row = rows.keys.singleOrNull {
                    it.isAttachedToWindow && AdapterNavigationSearch.resourceEntryName(it) == "tab_host"
                } ?: return
                val selected = contract.selection(param.args)
                rows[row] = if (selected == null) null else Binding(param.thisObject, contract.invoke, selected)
            }
        })
    }

    fun selected(row: ViewGroup): Int? = rows[row]?.takeIf { it.action.get() != null }?.selected

    /** Null means no native action was attempted. Never dispatch a second tap on failure. */
    fun click(row: ViewGroup, index: Int): Boolean? {
        val binding = rows[row] ?: return null
        val action = binding.action.get() ?: return null
        return runCatching {
            binding.invoke.invoke(action, index)
            true
        }.onFailure {
            if (rows[row] === binding) rows[row] = null
            XposedBridge.log("LiquidTab Bilibili: Compose tab callback rejected: ${it.javaClass.simpleName}")
        }.getOrDefault(false)
    }
}
