package app.curser.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import app.curser.ui.theme.CurserTheme
import app.curser.ui.theme.CurserType
import app.curser.ui.theme.Motion
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private val ActionWidth = 96.dp

/**
 * iOS swipe action. Drag the row left to reveal a red button behind it; a drag past 60 % of the
 * width fires the action at once. [open] is hoisted so only one row in a list is open at a time.
 * The swipe is not reachable with TalkBack: give the row a custom accessibility action as well.
 */
@Composable
fun SwipeRow(
    actionLabel: String,
    open: Boolean,
    onOpenChange: (Boolean) -> Unit,
    onAction: () -> Unit,
    content: @Composable () -> Unit,
) {
    val colors = CurserTheme.colors
    val revealPx = with(LocalDensity.current) { ActionWidth.toPx() }
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val action by rememberUpdatedState(onAction)
    val openChange by rememberUpdatedState(onOpenChange)

    LaunchedEffect(open) { offset.animateTo(if (open) -revealPx else 0f, Motion.snappy()) }

    BoxWithConstraints(Modifier.fillMaxWidth().clipToBounds()) {
        val widthPx = constraints.maxWidth.toFloat()
        Box(
            Modifier
                .matchParentSize()
                .background(colors.red)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { action() },
                ),
            contentAlignment = Alignment.CenterEnd,
        ) {
            Text(
                actionLabel,
                style = CurserType.Headline,
                color = Color.White,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(ActionWidth),
            )
        }
        Box(
            Modifier
                .offset { IntOffset(offset.value.roundToInt(), 0) }
                .background(colors.cell)
                .pointerInput(widthPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val v = offset.value
                                if (v < -widthPx * 0.6f) {
                                    offset.animateTo(-widthPx, Motion.snappy())
                                    action()
                                } else {
                                    val reveal = v < -revealPx / 2
                                    openChange(reveal)
                                    offset.animateTo(if (reveal) -revealPx else 0f, Motion.snappy())
                                }
                            }
                        },
                        onHorizontalDrag = { change, dx ->
                            change.consume()
                            scope.launch { offset.snapTo((offset.value + dx).coerceIn(-widthPx, 0f)) }
                        },
                    )
                },
        ) {
            content()
        }
    }
}
