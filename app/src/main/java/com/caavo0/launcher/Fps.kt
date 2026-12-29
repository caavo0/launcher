package com.caavo0.launcher

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Son bir saniyenin ortalama FPS degeri. */
@Composable
fun FpsCounter(modifier: Modifier = Modifier) {
    var fps by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        var start = withFrameNanos { it }
        var last = start
        var frames = 0
        while (true) {
            val now = withFrameNanos { it }
            // Uygulama arka plandayken gecen sureyi ortalamaya katma.
            if (now - last > 1_000_000_000L) {
                start = now
                frames = 0
            } else {
                frames++
            }
            last = now
            if (now - start >= 1_000_000_000L) {
                fps = (frames * 1e9 / (now - start)).roundToInt()
                start = now
                frames = 0
            }
        }
    }
    Text("$fps FPS", modifier = modifier, color = Color.Gray, fontSize = 10.sp)
}
