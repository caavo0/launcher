package com.caavo0.launcher

import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlin.math.roundToInt

val accents = listOf(
    Color(0xFFB99CFF), Color(0xFF7FE7B0), Color(0xFF7CC8FF), Color(0xFFFF9EC4), Color(0xFFFFC978)
)

val Ink = Color(0xFF120B22)
val Mist = Color(0xB3FFFFFF)

class GlassStyle(val mode: GlassMode, val accent: Color, val wallpapers: Wallpapers?)

val LocalGlass = compositionLocalOf { GlassStyle(GlassMode.GLASS, accents[0], null) }

/**
 * Cam yuzey: arkasindaki duvar kagidinin bulanik kopyasini kendi konumuna hizali cizer,
 * ustune renk, isik yansimasi ve ince kenar ekler.
 */
@Composable
fun Modifier.glass(radius: Dp, strength: Float = 1f, color: Color? = null): Modifier {
    val style = LocalGlass.current
    var position by remember { mutableStateOf(Offset.Zero) }
    val shape = RoundedCornerShape(radius)
    val edge = Brush.linearGradient(
        listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.26f))
    )
    return this
        .onGloballyPositioned { position = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            val wallpapers = style.wallpapers
            if (wallpapers != null) {
                val clear = style.mode == GlassMode.GLASS
                val image = if (clear) wallpapers.soft else wallpapers.blurred
                // Seffaf camda hafif buyutme, mercek hissi verir.
                scale(if (clear) 1.08f else 1f) {
                    drawImage(
                        image,
                        dstOffset = IntOffset(-position.x.roundToInt(), -position.y.roundToInt()),
                        dstSize = IntSize(wallpapers.sharp.width, wallpapers.sharp.height)
                    )
                }
            } else {
                drawRect(Ink.copy(alpha = 0.55f))
            }
            when (style.mode) {
                GlassMode.GLASS -> drawRect(Color.White.copy(alpha = 0.07f * strength))
                GlassMode.BLUR -> drawRect(Color.White.copy(alpha = 0.14f * strength))
                GlassMode.TINT -> {
                    drawRect(Color.Black.copy(alpha = 0.42f))
                    drawRect(style.accent.copy(alpha = 0.16f * strength))
                }
            }
            if (color != null) drawRect(color.copy(alpha = 0.30f))
            drawRect(
                Brush.linearGradient(
                    0f to Color.White.copy(alpha = 0.20f),
                    0.42f to Color.Transparent,
                    1f to Color.White.copy(alpha = 0.05f),
                    start = Offset.Zero,
                    end = Offset(size.width, size.height)
                )
            )
        }
        .border(1.dp, edge, shape)
}
