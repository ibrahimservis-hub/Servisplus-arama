package net.servisplus.arama

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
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
    MaterialTheme(colorScheme = renkler, content = icerik)
}
