package com.bibliatraduzida.reader

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sin

@Stable
internal class PageTurn(private val scope: CoroutineScope, private val screen: String, val onTurn: (Int) -> Unit) {
    val motionEnabled get() = scope.coroutineContext[MotionDurationScale]?.scaleFactor != 0f
    // O SelectionContainer ganha foco ao selecionar uma palavra. As alças de
    // seleção têm janela própria. O próximo toque na página encerra a seleção.
    var textSelected = false
    // +1 avança e -1 volta. Somente o término da animação confirma a nova passagem.
    var direction by mutableIntStateOf(0)
    var progress by mutableFloatStateOf(0f)
    var settling by mutableStateOf(false)
        private set

    fun finish(commit: Boolean, source: String = "gesto") {
        if (direction == 0 || settling) return
        settling = true
        scope.launch {
            val target = if (commit) 1f else 0f
            val duration = (135 + 215 * abs(target - progress)).toInt()
            if (motionEnabled) {
                animate(progress, target, animationSpec = tween(duration, easing = FastOutSlowInEasing)) { value, _ ->
                    progress = value
                }
            }
            if (commit) {
                Usage.navigate(screen, if (direction > 0) "proximo" else "anterior", source)
                onTurn(direction)
            } else {
                progress = 0f
                direction = 0
                settling = false
            }
        }
    }

    fun step(delta: Int, source: String = "atalho") {
        if (direction != 0) return
        direction = delta
        finish(true, source)
    }
}

internal fun Modifier.pageGestures(
    turn: PageTurn, focus: FocusManager, hasPrevious: Boolean, hasNext: Boolean, onTap: () -> Unit,
): Modifier =
    pointerInput(turn, focus, hasPrevious, hasNext, onTap) {
        val edge = 28.dp.toPx()
        val minFling = 56.dp.toPx()
        val fast = 580.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            if (turn.settling) {
                down.consume()
                return@awaitEachGesture
            }
            if (turn.textSelected) {
                turn.textSelected = false
                focus.clearFocus()
                return@awaitEachGesture
            }
            if (down.position.x < edge || down.position.x > size.width - edge) return@awaitEachGesture
            // Respeitar controles, links, seleção por toque longo e a rolagem vertical.
            if (awaitPointerEvent(PointerEventPass.Final).changes.any { it.isConsumed }) return@awaitEachGesture
            val tracker = VelocityTracker()
            tracker.addPosition(down.uptimeMillis, down.position)
            var furthest = 0f
            while (true) {
                val event = awaitPointerEvent()
                val pointer = event.changes.singleOrNull()
                if (pointer == null || pointer.id != down.id || pointer.isConsumed) {
                    turn.finish(false)
                    break
                }
                val delta = pointer.position - down.position
                tracker.addPosition(pointer.uptimeMillis, pointer.position)
                if (turn.direction == 0) {
                    if (pointer.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis) break
                    if (!pointer.pressed) {
                        if (delta.getDistance() < viewConfiguration.touchSlop) onTap()
                        break
                    }
                    if (max(abs(delta.x), abs(delta.y)) < viewConfiguration.touchSlop) continue
                    if (abs(delta.x) < 1.5f * abs(delta.y)) break
                    val direction = if (delta.x < 0) 1 else -1
                    if ((direction == 1 && !hasNext) || (direction == -1 && !hasPrevious)) break
                    turn.direction = direction
                }
                pointer.consume()
                val distance = -turn.direction * delta.x
                furthest = max(furthest, distance)
                turn.progress = (distance / size.width).coerceIn(0f, 1f)
                if (!pointer.pressed) {
                    val speed = -turn.direction * tracker.calculateVelocity().x
                    // Um recuo deliberado também cancela quando o dedo para antes de soltar.
                    val reversed = furthest - distance >= minFling && speed < fast
                    turn.finish(!reversed && speed > -fast && (turn.progress >= .3f || (distance >= minFling && speed >= fast)))
                    break
                }
            }
        }
    }

// A folha de cima desliza sobre a seguinte. A de baixo acompanha uma fração do
// deslocamento. A luz na borda e a sombra variam com a curvatura aparente.
internal fun Modifier.pageLayer(turn: PageTurn, preview: Boolean, shade: Color): Modifier {
    if (turn.direction == 0 || !turn.motionEnabled) return this
    val front = if (turn.direction > 0) !preview else preview
    fun travel() = if (turn.direction > 0) turn.progress else 1f - turn.progress
    return zIndex(if (front) 1f else 0f)
        .graphicsLayer {
            translationX = size.width * if (front) -travel() else .14f * (1f - travel())
        }
        .drawWithContent {
            drawContent()
            val t = travel()
            val strength = sin(t * Math.PI).toFloat().coerceAtLeast(0f)
            if (t <= 0f || t >= 1f) return@drawWithContent
            if (front) {
                val width = 50.dp.toPx() * strength
                val edge = size.width - width
                val brush = Brush.horizontalGradient(
                    0f to Color.Transparent,
                    .48f to shade.copy(alpha = .065f * strength),
                    .87f to Color.White.copy(alpha = .16f * strength),
                    1f to shade.copy(alpha = .15f * strength),
                    startX = edge, endX = size.width,
                )
                drawRect(brush, Offset(edge, 0f), Size(width, size.height))
            } else {
                val edge = size.width * (1f - t) * .86f
                val width = 36.dp.toPx()
                drawRect(shade.copy(alpha = .095f * (1f - t)))
                drawRect(
                    Brush.horizontalGradient(
                        listOf(shade.copy(alpha = .24f * strength), Color.Transparent),
                        startX = edge, endX = edge + width,
                    ),
                    Offset(edge, 0f), Size(width, size.height),
                )
            }
        }
}
