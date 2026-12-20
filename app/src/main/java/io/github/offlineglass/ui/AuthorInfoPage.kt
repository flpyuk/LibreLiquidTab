package io.github.offlineglass.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import io.github.offlineglass.ui.ManagerMaterialText as Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import io.github.offlineglass.R

@Composable
internal fun AuthorInfoPage(padding: PaddingValues) {
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(
        start = 16.dp, end = 16.dp, top = padding.calculateTopPadding() + 12.dp,
        bottom = padding.calculateBottomPadding() + 20.dp)) {
        item { AuthorInfoContent() }
    }
}

@Composable
internal fun AuthorInfoContent(miuix: Boolean = false) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val uriHandler = LocalUriHandler.current
        InfoLinkCard(miuix, "LibreLiquidTab ${io.github.offlineglass.BuildConfig.VERSION_NAME}",
            "由 flpyuk 维护 · GNU GPL v3\n$PROJECT_GITHUB_URL",
            { uriHandler.openUri(PROJECT_GITHUB_URL) })
        InfoLinkCard(miuix, "问题反馈", "查看已知问题或提交复现步骤",
            { uriHandler.openUri("$PROJECT_GITHUB_URL/issues") })
        InfoLinkCard(miuix, "上游项目 · LiquidTab", "github.com/big-dictator/LiquidTab",
            { uriHandler.openUri("https://github.com/big-dictator/LiquidTab") })
        ProfileInfoCard("bigdictator", "LiquidTab 原作者，点击访问酷安主页。",
            R.drawable.module_author, AUTHOR_COOLAPK_URL, miuix)
    }
}

internal const val PROJECT_GITHUB_URL = "https://github.com/flpyuk/LibreLiquidTab"

/** Use the same preference layout and trailing arrow as the other home cards. */
@Composable
internal fun InfoLinkCard(
    miuix: Boolean,
    title: String,
    summary: String,
    onClick: () -> Unit,
    leading: (@Composable () -> Unit)? = null,
) {
    if (miuix) {
        ManagerStyleCard(Modifier.fillMaxWidth()) {
            ManagerArrowPreference(title = title, summary = summary,
                startAction = leading, onClick = onClick)
        }
    } else {
        ManagerMaterialCard(modifier = Modifier.fillMaxWidth(), onClick = onClick,
            shape = MaterialTheme.shapes.extraLarge) {
            androidx.compose.material3.ListItem(
                headlineContent = { Text(title) },
                supportingContent = { Text(summary) },
                leadingContent = leading,
                trailingContent = {
                    androidx.compose.material3.Icon(
                        androidx.compose.material.icons.Icons.Filled.ChevronRight, null)
                },
            )
        }
    }
}
