package io.github.offlineglass.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Icon
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import io.github.offlineglass.R

internal const val AUTHOR_COOLAPK_URL = "https://www.coolapk.com/u/24915298"

// KernelSU HomeMiuix status palette; used only for the manager home card.
internal val ManagerStatusIconGreen = Color(0xFF36D167)

@Composable
internal fun managerStatusCardColor(): Color =
    if (LocalIosDark.current) Color(0xFF1A3825) else Color(0xFFDFFAE4)

/** iOS-style semantic system colors, with brighter variants on dark surfaces. */
internal enum class HomeIconTone(val light: Color, val dark: Color) {
    BLUE(Color(0xFF0088FF), Color(0xFF0091FF)),
    ORANGE(Color(0xFFFF9500), Color(0xFFFF9F0A)),
    PINK(Color(0xFFFF2D55), Color(0xFFFF375F)),
    PURPLE(Color(0xFFAF52DE), Color(0xFFBF5AF2)),
    TEAL(Color(0xFF00AFA8), Color(0xFF40C8E0)),
}

@Composable
internal fun ManagerHomeLeadingIcon(image: ImageVector, modifier: Modifier = Modifier, tone: HomeIconTone = HomeIconTone.BLUE) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .size(30.dp)
            .background(if (LocalIosDark.current) tone.dark else tone.light, CircleShape),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        Icon(
            imageVector = image,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.5.dp),
        )
    }
}

internal fun LazyListScope.donationCards(miuix: Boolean) {
    item { DonationCard(miuix, "LibreLiquidTab · iruanp.com", R.drawable.libre_donation_qr) }
    item { DonationCard(miuix, "LiquidTab · bigdictator", R.drawable.donation_qr) }
}

@Composable
private fun DonationCard(miuix: Boolean, recipient: String, image: Int) {
    val content: @Composable () -> Unit = {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (miuix) ManagerMiuixText(recipient, style = MiuixTheme.textStyles.body1)
            else ManagerMaterialText(recipient, style = MaterialTheme.typography.titleMedium)
            Image(
                painter = painterResource(image),
                contentDescription = "$recipient · ${managerText("作者赞赏码")}",
                modifier = Modifier.padding(top = 12.dp).widthIn(max = 360.dp)
                    .fillMaxWidth().aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp)).background(Color.White),
                contentScale = ContentScale.Fit,
            )
        }
    }
    if (miuix) ManagerStyleCard(Modifier.fillMaxWidth(), allowTilt = false) { content() }
    else ManagerMaterialCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge) { content() }
}
