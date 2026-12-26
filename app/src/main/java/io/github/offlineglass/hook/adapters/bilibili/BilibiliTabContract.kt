package io.github.offlineglass.hook.adapters.bilibili

import java.lang.reflect.Constructor
import java.lang.reflect.Method
import java.lang.reflect.Modifier

internal class BilibiliTabContract private constructor(
    val constructor: Constructor<*>, val invoke: Method,
) {
    fun selection(args: Array<out Any?>): Int? {
        if (args.size != 4 || (args[0] as? List<*>)?.size != 5 || args[3] == null) return null
        return (args[2] as? Int)?.takeIf { it in 0..4 && it != 2 }
    }

    companion object {
        fun resolve(type: Class<*>): BilibiliTabContract? {
            val constructor = type.declaredConstructors.singleOrNull {
                val p = it.parameterTypes
                p.size == 4 && p[0] == List::class.java && p[1].simpleName == "a9l" &&
                    p[2] == Integer.TYPE && p[3].simpleName == "BottomTabComponent"
            } ?: return null
            val methods = type.declaredMethods.filter {
                it.name == "invoke" && it.parameterCount == 1 && !Modifier.isStatic(it.modifiers)
            }
            val invoke = methods.singleOrNull { it.parameterTypes[0] == Integer.TYPE }
                ?: methods.singleOrNull { it.parameterTypes[0] == Int::class.javaObjectType }
                ?: methods.singleOrNull { it.parameterTypes[0] == Any::class.java }
                ?: return null
            invoke.isAccessible = true
            return BilibiliTabContract(constructor, invoke)
        }
    }
}
