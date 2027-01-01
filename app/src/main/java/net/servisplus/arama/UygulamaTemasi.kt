package net.servisplus.arama

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.Color

/** Açılır pencereler, seçim kutuları ve yazı alanları uygulamanın kendi renklerini alsın. */
@Composable
fun UygulamaTemasi(icerik: @Composable () -> Unit) {
    val koyu = androidx.compose.foundation.isSystemInDarkTheme()
    if (Mod.koyu != koyu) Mod.koyu = koyu
    val renkler = if (koyu) darkColorScheme(
        primary = R2.mavi, onPrimary = Color.White,
        secondary = R2.turuncu, background = Color(0xFF000000),
        surface = R2.kart, onSurface = R2.yazi, onSurfaceVariant = R2.alt,
        surfaceVariant = Color(0xFF2C2C2E), surfaceContainerHigh = R2.kart, surfaceContainer = R2.kart,
        surfaceContainerHighest = Color(0xFF2C2C2E), surfaceContainerLow = R2.kart,
        outline = Color(0xFF48484A), outlineVariant = Color(0xFF3A3A3C)
    ) else lightColorScheme(
        primary = R2.mavi, onPrimary = Color.White,
        secondary = R2.turuncu, background = Color(0xFFF2F2F7),
        surface = Color.White, onSurface = R2.yazi, onSurfaceVariant = R2.alt,
        surfaceContainerHigh = Color.White, surfaceContainer = Color.White, surfaceContainerLow = Color.White,
        outline = Color(0xFFB8BFCC)
    )
    MaterialTheme(colorScheme = renkler) {
        // 1.21: dokununca sert dalga yerine hafif gri iz (iPhone gibi)
        if (Gorunum.yeni) androidx.compose.runtime.CompositionLocalProvider(androidx.compose.foundation.LocalIndication provides YumusakIz, content = icerik)
        else icerik()
    }
}

/** Basılıyken hafif koyulaşan/açılan zemin; bırakınca yavaşça söner. */
object YumusakIz : androidx.compose.foundation.Indication {
    @Composable
    override fun rememberUpdatedInstance(interactionSource: androidx.compose.foundation.interaction.InteractionSource): androidx.compose.foundation.IndicationInstance {
        val basili = interactionSource.collectIsPressedAsState()
        val alfa = androidx.compose.animation.core.animateFloatAsState(if (basili.value) 1f else 0f, androidx.compose.animation.core.tween(if (basili.value) 60 else 260), label = "iz")
        val renk = if (Mod.koyu) Color.White.copy(alpha = 0.10f) else Color.Black.copy(alpha = 0.07f)
        return androidx.compose.runtime.remember(interactionSource, renk) {
            object : androidx.compose.foundation.IndicationInstance {
                override fun androidx.compose.ui.graphics.drawscope.ContentDrawScope.drawIndication() {
                    drawContent()
                    val a = alfa.value
                    if (a > 0f) drawRect(renk.copy(alpha = renk.alpha * a))
                }
            }
        }
    }
}
