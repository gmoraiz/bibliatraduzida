package com.bibliatraduzida.reader

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bibliatraduzida.R
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val invitationRadius = 18.dp

private fun Modifier.invitationBorder(color: Color, progress: () -> Float) = drawWithCache {
    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
    val inset = stroke.width / 2
    val right = size.width - inset
    val bottom = size.height - inset
    val diameter = 2 * (invitationRadius.toPx() - inset)
    // A partir do centro do topo, medir o contorno inteiro para manter a velocidade nas curvas.
    val outline = Path().apply {
        moveTo(size.width / 2, inset)
        arcTo(Rect(right - diameter, inset, right, inset + diameter), -90f, 90f, false)
        arcTo(Rect(right - diameter, bottom - diameter, right, bottom), 0f, 90f, false)
        arcTo(Rect(inset, bottom - diameter, inset + diameter, bottom), 90f, 90f, false)
        arcTo(Rect(inset, inset, inset + diameter, inset + diameter), 180f, 90f, false)
        close()
    }
    val measure = PathMeasure().apply { setPath(outline, true) }
    val segment = Path()
    onDrawWithContent {
        drawContent()
        segment.reset()
        measure.getSegment(0f, measure.length * progress(), segment, true)
        drawPath(segment, color, style = stroke)
    }
}

// Fora da lista para não alterar a posição da passagem quando o aviso desaparecer.
@Composable
internal fun LiturgyInvitation(
    date: String, calendar: LiturgyCalendar, open: () -> Unit, dismiss: (Boolean) -> Unit,
) {
    val accessibility = LocalAccessibilityManager.current
    var title by rememberSaveable(date) { mutableStateOf<String?>(null) }
    var started by rememberSaveable(date) { mutableLongStateOf(0L) }
    var visible by remember(date) { mutableStateOf(false) }
    var progress by remember(date) { mutableFloatStateOf(0f) }
    LaunchedEffect(date) {
        if (title == null) {
            try {
                title = withContext(Dispatchers.IO) { calendar.title(date) }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                dismiss(false)
                return@LaunchedEffect
            }
            started = SystemClock.elapsedRealtime()
        }
        val timeout = accessibility?.calculateRecommendedTimeoutMillis(
            8_000L, containsIcons = true, containsText = true, containsControls = true,
        ) ?: 8_000L
        val remaining = timeout - (SystemClock.elapsedRealtime() - started)
        if (remaining > 0 && date == liturgyToday()) {
            visible = true
            val animate = coroutineContext[MotionDurationScale]?.scaleFactor != 0f && timeout != Long.MAX_VALUE
            val border = if (animate) launch {
                while (true) {
                    progress = ((SystemClock.elapsedRealtime() - started).toFloat() / timeout).coerceIn(0f, 1f)
                    delay(16)
                }
            } else null
            delay(remaining)
            border?.cancel()
            progress = 1f
            visible = false
            delay(200)
        }
        dismiss(false)
    }
    if (visible) PanelView("convite", "leitura")
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    Box(Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.BottomEnd) {
        AnimatedVisibility(visible, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut()) {
            Surface(Modifier.widthIn(max = 398.dp).fillMaxWidth()
                .invitationBorder(colors.primary.copy(alpha = 0.38f)) { progress },
                shape = RoundedCornerShape(invitationRadius), color = colors.surface,
                border = BorderStroke(1.dp, colors.outlineVariant), shadowElevation = 5.dp) {
                Row(Modifier.padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Row(Modifier.weight(1f).testTag("liturgy-invitation")
                        .semantics { liveRegion = LiveRegionMode.Polite }
                        .clickable(role = Role.Button, onClickLabel = stringResource(R.string.liturgy_open)) {
                            Usage.navigate("liturgia", "abrir", "convite")
                            open()
                        }
                        .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = colors.primaryContainer, shape = RoundedCornerShape(12.dp)) {
                            Icon(painterResource(R.drawable.ic_calendar), null, Modifier.padding(9.dp), colors.primary)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(stringResource(R.string.liturgy_today), style = type.labelLarge, color = colors.primary)
                            Text(title.orEmpty(), style = type.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    IconButton({
                        Usage.action("convite", "dispensar", "liturgia")
                        dismiss(true)
                    }, Modifier.testTag("liturgy-dismiss")) {
                        Icon(painterResource(R.drawable.ic_close), stringResource(R.string.liturgy_close),
                            tint = colors.secondary)
                    }
                }
            }
        }
    }
}
