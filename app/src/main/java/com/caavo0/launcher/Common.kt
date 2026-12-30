package com.caavo0.launcher

import android.graphics.Rect
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val labelStyle = TextStyle(
    color = Color.White,
    fontSize = 12.sp,
    shadow = Shadow(Color(0x80000000), Offset(0f, 1f), 4f)
)

fun androidx.compose.ui.geometry.Rect.toAndroid() =
    Rect(left.toInt(), top.toInt(), right.toInt(), bottom.toInt())

/** Basinca yumusakca kuculur. Konumu, acilis animasyonu ve menu icin bildirir. */
@Composable
fun Modifier.press(
    onClick: (Rect?) -> Unit,
    onLongClick: ((Rect?) -> Unit)? = null
): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val bounds = remember { arrayOfNulls<Rect>(1) }
    val click by rememberUpdatedState(onClick)
    val long by rememberUpdatedState(onLongClick)
    val haptics = LocalHapticFeedback.current
    val scale by animateFloatAsState(if (pressed) 0.9f else 1f, spring(0.6f, 600f), label = "press")
    return this
        .onGloballyPositioned { bounds[0] = it.boundsInRoot().toAndroid() }
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .pointerInput(onLongClick != null) {
            detectTapGestures(
                onPress = {
                    pressed = true
                    tryAwaitRelease()
                    pressed = false
                },
                onLongPress = if (onLongClick != null) {
                    { _ ->
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        long?.invoke(bounds[0])
                    }
                } else null,
                onTap = { click(bounds[0]) }
            )
        }
}

@Composable
fun AppIcon(app: App, settings: Settings, size: Float = settings.iconSize, modifier: Modifier = Modifier) {
    val radius = (size * settings.corner).dp
    val tinted = settings.glass == GlassMode.TINT
    if (settings.glassIcons || tinted) {
        Box(modifier.size(size.dp).glass(radius), contentAlignment = Alignment.Center) {
            val mono = app.mono
            if (mono != null) {
                Image(
                    mono, app.label, Modifier.size(size.dp),
                    colorFilter = ColorFilter.tint(if (tinted) LocalGlass.current.accent else Color.White)
                )
            } else {
                Image(app.icon, app.label, Modifier.size((size * 0.68f).dp).clip(RoundedCornerShape((size * 0.68f * settings.corner).dp)))
            }
        }
    } else {
        Image(app.icon, app.label, modifier.size(size.dp).clip(RoundedCornerShape(radius)))
    }
}

@Composable
fun AppCell(app: App, settings: Settings, showLabel: Boolean, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        AppIcon(app, settings)
        if (showLabel) {
            Text(
                app.label, style = labelStyle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
            )
        }
    }
}
