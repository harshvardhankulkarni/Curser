package app.curser.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import app.curser.ui.theme.CurserTheme

/**
 * Liquid-glass surface: a translucent fill and a rim that is brightest along the top edge, like light
 * catching the edge of a glass pane. No backdrop blur; the fills are tuned for the solid and gradient
 * backgrounds this app draws behind them.
 */
fun Modifier.glass(shape: Shape, fill: Color, rim: Color, edge: Color): Modifier = this
    .clip(shape)
    .background(fill, shape)
    .border(1.dp, Brush.verticalGradient(listOf(rim, edge, rim.copy(alpha = rim.alpha * 0.4f))), shape)

@Composable
fun Modifier.glass(shape: Shape): Modifier {
    val c = CurserTheme.colors
    return glass(shape, c.glassFill, c.glassRim, c.glassEdge)
}

/** Soft brand-colour light behind the top of a page, which gives the glass something to sit on. */
@Composable
fun Modifier.ambientWash(): Modifier {
    val c = CurserTheme.colors
    return drawBehind {
        val r = size.width * 0.9f
        drawCircle(
            Brush.radialGradient(listOf(c.wash, Color.Transparent), Offset(size.width * 0.15f, 0f), r),
            r, Offset(size.width * 0.15f, 0f),
        )
        drawCircle(
            Brush.radialGradient(listOf(c.indigo.copy(alpha = c.wash.alpha * 0.8f), Color.Transparent), Offset(size.width, size.width * 0.15f), r * 0.8f),
            r * 0.8f, Offset(size.width, size.width * 0.15f),
        )
    }
}
