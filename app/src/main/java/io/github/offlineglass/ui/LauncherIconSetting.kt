package io.github.offlineglass.ui

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** Only the launcher alias changes. LSPosed always targets MainActivity directly. */
@Composable
internal fun LauncherIconSetting(content: @Composable (Boolean, (Boolean) -> Unit) -> Unit) {
    val context = LocalContext.current
    val pm = context.packageManager
    val alias = remember(context) { ComponentName(context, context.packageName + ".Launcher") }
    var hidden by remember(alias) {
        mutableStateOf(pm.getComponentEnabledSetting(alias) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
    }
    content(hidden) { hide ->
        val state = if (hide) PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        pm.setComponentEnabledSetting(alias, state, PackageManager.DONT_KILL_APP)
        hidden = hide
    }
}
