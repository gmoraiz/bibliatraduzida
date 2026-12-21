package com.bibliatraduzida.reader

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.bibliatraduzida.R
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

private const val MIN_ZOOM = .7f
private const val MAX_ZOOM = 4f

@Composable
internal fun PageDialog(dismiss: () -> Unit, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    Dialog(onDismissRequest = dismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        val background = MaterialTheme.colorScheme.background
        SideEffect {
            val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = background.luminance() > .5f
            controller.isAppearanceLightNavigationBars = background.luminance() > .5f
        }
        Surface(Modifier.fillMaxSize(), color = background) {
            Box(Modifier.safeDrawingPadding()) {
                CompositionLocalProvider(LocalDensity provides density) { content() }
            }
        }
    }
}

// Posição do centro da janela em frações da folha. Ao girar ou redimensionar,
// limitar o deslocamento para não deixar a folha escapar pelas bordas.
internal fun pageCenter(center: Float, extent: Float, window: Int): Float {
    if (extent <= window) return .5f
    val half = window / (2f * extent)
    return center.coerceIn(half, 1f - half)
}

internal fun pageFocus(
    center: Float, extent: Float, window: Int, focus: Float, pan: Float, factor: Float,
): Float {
    val before = pageCenter(center, extent, window)
    val offset = focus - window / 2f
    val next = before + offset / extent - (offset + pan) / (extent * factor)
    return pageCenter(next, extent * factor, window)
}

@Composable
internal fun ZoomablePage(
    bitmap: Bitmap, description: String, tag: String, modifier: Modifier = Modifier,
    onWidthChanged: (Int) -> Unit = {},
) {
    val colors = MaterialTheme.colorScheme
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    var zoom by rememberSaveable { mutableFloatStateOf(1f) }
    var x by rememberSaveable { mutableFloatStateOf(.5f) }
    var y by rememberSaveable { mutableFloatStateOf(0f) }
    val ratio = image.height.toFloat() / image.width
    val latestRatio by rememberUpdatedState(ratio)
    val request by rememberUpdatedState(onWidthChanged)
    LaunchedEffect(size.width, zoom) {
        // Durante a pinça, desenhar a imagem atual. Refinar só ao estabilizar.
        if (size.width > 0) {
            delay(180)
            request((size.width * zoom).roundToInt())
        }
    }
    fun transform(scale: Float, focus: Offset, pan: Offset = Offset.Zero) {
        if (size.width == 0) return
        val next = scale.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val width = size.width * zoom
        x = pageFocus(x, width, size.width, focus.x, pan.x, next / zoom)
        y = pageFocus(y, width * latestRatio, size.height, focus.y, pan.y, next / zoom)
        zoom = next
    }
    fun step(delta: Float) = transform(zoom + delta, Offset(size.width / 2f, size.height / 2f))
    fun reset() {
        zoom = 1f
        x = .5f
        y = 0f
    }
    val label = stringResource(R.string.page_percent, (zoom * 100).roundToInt())
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f).clipToBounds().testTag("$tag-image")
            .semantics { contentDescription = description; stateDescription = label }
            .onSizeChanged { size = it }
            .pointerInput(Unit) {
                detectTapGestures(onDoubleTap = { if (zoom > 1f) reset() else transform(2f, it) })
            }
            .pointerInput(Unit) {
                detectTransformGestures { focus, pan, change, _ -> transform(zoom * change, focus, pan) }
            }) {
            val width = this.size.width * zoom
            val height = width * ratio
            if (width > 0) {
                val left = this.size.width / 2f - width * pageCenter(x, width, this.size.width.roundToInt())
                val top = this.size.height / 2f - height * pageCenter(y, height, this.size.height.roundToInt())
                drawImage(image, dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                    dstSize = IntSize(width.roundToInt(), height.roundToInt()))
            }
        }
        HorizontalDivider(color = colors.outlineVariant)
        Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically) {
            IconButton({ step(-.25f) }, Modifier.testTag("$tag-zoom-out"), enabled = zoom > MIN_ZOOM) {
                Icon(painterResource(R.drawable.ic_minus), stringResource(R.string.page_less))
            }
            TextButton(::reset, Modifier.testTag("$tag-percent").heightIn(min = 48.dp)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
            }
            IconButton({ step(.25f) }, Modifier.testTag("$tag-zoom-in"), enabled = zoom < MAX_ZOOM) {
                Icon(painterResource(R.drawable.ic_plus), stringResource(R.string.page_more))
            }
            VerticalDivider(Modifier.padding(horizontal = 10.dp).height(22.dp), color = colors.outline)
            IconButton(::reset, Modifier.testTag("$tag-fit")) {
                Icon(painterResource(R.drawable.ic_fit), stringResource(R.string.page_fit), tint = colors.primary)
            }
        }
    }
}
