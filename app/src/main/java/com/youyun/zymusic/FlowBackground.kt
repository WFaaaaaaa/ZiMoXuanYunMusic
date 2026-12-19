package com.youyun.zymusic

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

internal data class FlowPalette(
    val base: Color,
    val orb0: Color,
    val orb1: Color,
    val orb2: Color,
    val vibrant: Color = base
)

private val DefaultPalette = FlowPalette(
    base = Color(0xFF1A1D24),
    orb0 = Color(0xFF6B7280),
    orb1 = Color(0xFF565D6B),
    orb2 = Color(0xFF7A808C),
    vibrant = Color(0xFF3A4152)
)

@Composable
internal fun rememberCoverPalette(coverUrl: String): FlowPalette {
    val context = LocalContext.current
    var palette by remember(coverUrl) { mutableStateOf(DefaultPalette) }
    LaunchedEffect(coverUrl) {
        palette = DefaultPalette
        if (coverUrl.isBlank()) return@LaunchedEffect
        val bmp = ImageCache.cached(coverUrl)
            ?: withContext(Dispatchers.IO) { ImageCache.load(context.applicationContext, coverUrl) }
        if (bmp == null) {
            palette = DefaultPalette
            return@LaunchedEffect
        }
        val extracted = withContext(Dispatchers.Default) { extractPalette(bmp) }
        palette = extracted ?: DefaultPalette
    }
    return palette
}

@Composable
fun FlowCoverBackground(
    coverUrl: String,
    playing: Boolean,
    active: Boolean,
    lightTone: Boolean = true,
    modifier: Modifier = Modifier
) {
    val rawPalette = rememberCoverPalette(coverUrl)
    val palette = tonedFlowPalette(rawPalette, lightTone)
    val spec = tween<Color>(1000)
    val base by animateColorAsState(palette.base, spec, label = "flow-base")
    val orb0 by animateColorAsState(palette.orb0, spec, label = "flow-orb0")
    val orb1 by animateColorAsState(palette.orb1, spec, label = "flow-orb1")
    val orb2 by animateColorAsState(palette.orb2, spec, label = "flow-orb2")

    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing, active) {
        if (!active) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val delta = ((now - last) / 1e9f).coerceAtMost(0.05f)
            last = now
            val speed = if (playing) 1f else 0.25f
            phase = (phase + delta * speed * (2 * PI / 12).toFloat()) % (2 * PI).toFloat()
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        drawFlowCover(
            FlowPalette(base = base, orb0 = orb0, orb1 = orb1, orb2 = orb2, vibrant = palette.vibrant),
            lightTone,
            phase
        )
    }
}

internal fun tonedFlowPalette(rawPalette: FlowPalette, lightTone: Boolean): FlowPalette =
    if (lightTone) FlowPalette(
        base = lighten(rawPalette.base, 0.42f),
        orb0 = lighten(rawPalette.orb0, 0.30f),
        orb1 = lighten(rawPalette.orb1, 0.30f),
        orb2 = lighten(rawPalette.orb2, 0.30f),
        vibrant = rawPalette.vibrant
    ) else rawPalette

internal fun DrawScope.drawFlowCover(palette: FlowPalette, lightTone: Boolean, phase: Float) {
    drawRect(palette.base)
    val radius = max(size.width * 0.85f, size.height * 0.55f)
    val centers = listOf(
        Offset(size.width * (0.22f + 0.25f * sin(phase)), size.height * (0.25f + 0.18f * cos(phase))),
        Offset(size.width * (0.78f + 0.20f * cos(phase)), size.height * (0.50f + 0.30f * sin(phase))),
        Offset(size.width * (0.38f + 0.28f * cos(phase)), size.height * (0.85f + 0.18f * sin(phase)))
    )
    val orbs = listOf(palette.orb0, palette.orb1, palette.orb2)
    centers.forEachIndexed { index, center ->
        val orb = orbs[index]
        drawCircle(
            brush = Brush.radialGradient(
                0f to orb.copy(alpha = 0.72f),
                0.35f to orb.copy(alpha = 0.50f),
                0.70f to orb.copy(alpha = 0.16f),
                1f to Color.Transparent,
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
    }
    drawRect(
        brush = Brush.verticalGradient(
            if (lightTone) listOf(Color.White.copy(alpha = 0.10f), Color.Transparent, Color.Black.copy(alpha = 0.10f))
            else listOf(Color.Black.copy(alpha = 0.18f), Color.Transparent, Color.Black.copy(alpha = 0.28f))
        )
    )
}

internal fun renderFlowCoverBitmap(
    palette: FlowPalette,
    lightTone: Boolean,
    width: Int,
    height: Int,
    phase: Float = 0.9f
): Bitmap {
    val image = ImageBitmap(width, height)
    CanvasDrawScope().draw(
        Density(1f),
        LayoutDirection.Ltr,
        Canvas(image),
        Size(width.toFloat(), height.toFloat())
    ) {
        drawFlowCover(tonedFlowPalette(palette, lightTone), lightTone, phase)
    }
    return image.asAndroidBitmap()
}

private fun extractPalette(bitmap: Bitmap): FlowPalette? {
    val small = runCatching { Bitmap.createScaledBitmap(bitmap, 48, 48, true) }.getOrNull() ?: return null
    val buckets = HashMap<Int, FloatArray>()
    var totalR = 0f
    var totalG = 0f
    var totalB = 0f
    var count = 0
    val hsv = FloatArray(3)
    for (y in 0 until small.height) {
        for (x in 0 until small.width) {
            val pixel = small.getPixel(x, y)
            val r = android.graphics.Color.red(pixel)
            val g = android.graphics.Color.green(pixel)
            val b = android.graphics.Color.blue(pixel)
            totalR += r
            totalG += g
            totalB += b
            count++
            android.graphics.Color.RGBToHSV(r, g, b, hsv)
            if (hsv[2] < 0.05f) continue
            val bucket = (hsv[0] / 10f).toInt() % 36
            val weight = (0.12f + hsv[1]) * (0.35f + hsv[2])
            val entry = buckets.getOrPut(bucket) { floatArrayOf(0f, 0f, 0f, 0f) }
            entry[0] += weight
            entry[1] += r * weight
            entry[2] += g * weight
            entry[3] += b * weight
        }
    }
    if (small !== bitmap) small.recycle()
    if (count == 0) return null
    val avg = Color(
        (totalR / count / 255f).coerceIn(0f, 1f),
        (totalG / count / 255f).coerceIn(0f, 1f),
        (totalB / count / 255f).coerceIn(0f, 1f)
    )
    val sorted = buckets.entries.sortedByDescending { it.value[0] }
    val picked = mutableListOf<Color>()
    for ((bucket, entry) in sorted) {
        if (picked.size >= 3) break
        val color = Color(
            (entry[1] / entry[0] / 255f).coerceIn(0f, 1f),
            (entry[2] / entry[0] / 255f).coerceIn(0f, 1f),
            (entry[3] / entry[0] / 255f).coerceIn(0f, 1f)
        )
        val hue = hueOf(color)
        if (picked.all { hueDistance(hueOf(it), hue) > 18f }) {
            picked.add(preserveTone(color))
        }
        @Suppress("UNUSED_EXPRESSION")
        bucket
    }
    while (picked.size < 3) {
        val seed = if (picked.isEmpty()) avg else picked[0]
        picked.add(variantTone(seed, picked.size))
    }
    var vibrant = picked[0]
    var bestScore = -1f
    for ((_, entry) in buckets) {
        val c = Color(
            (entry[1] / entry[0] / 255f).coerceIn(0f, 1f),
            (entry[2] / entry[0] / 255f).coerceIn(0f, 1f),
            (entry[3] / entry[0] / 255f).coerceIn(0f, 1f)
        )
        val hsv = hsvOf(c)
        val score = hsv[1] * hsv[1] * (0.35f + hsv[2]) * kotlin.math.sqrt(entry[0])
        if (score > bestScore) { bestScore = score; vibrant = c }
    }
    return FlowPalette(
        base = baseTone(avg),
        orb0 = picked[0],
        orb1 = picked[1],
        orb2 = picked[2],
        vibrant = vibrantTone(vibrant)
    )
}

private fun hueOf(color: Color): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt(), hsv
    )
    return hsv[0]
}

private fun hueDistance(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

private fun hsvOf(color: Color): FloatArray {
    val hsv = FloatArray(3)
    android.graphics.Color.RGBToHSV(
        (color.red * 255).toInt(), (color.green * 255).toInt(), (color.blue * 255).toInt(), hsv
    )
    return hsv
}

private fun preserveTone(color: Color): Color {
    val hsv = hsvOf(color)
    hsv[1] = hsv[1].coerceAtMost(0.92f)
    hsv[2] = 0.34f + hsv[2].coerceIn(0f, 1f) * 0.42f
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun variantTone(color: Color, index: Int): Color {
    val hsv = hsvOf(color)
    hsv[2] = (hsv[2] * if (index == 1) 0.78f else 1.18f).coerceIn(0.22f, 0.80f)
    hsv[1] = (hsv[1] * if (index == 1) 0.85f else 1.05f).coerceAtMost(0.92f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun baseTone(color: Color): Color {
    val hsv = hsvOf(color)
    hsv[2] = (hsv[2] * 0.32f).coerceIn(0.06f, 0.24f)
    hsv[1] = (hsv[1] * 0.85f).coerceAtMost(0.85f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun vibrantTone(color: Color): Color {
    val hsv = hsvOf(color)
    hsv[1] = (hsv[1] * 1.25f).coerceIn(0.45f, 0.95f)
    hsv[2] = hsv[2].coerceIn(0.30f, 0.52f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

private fun lighten(color: Color, amount: Float): Color {
    val hsv = hsvOf(color)
    hsv[1] = (hsv[1] * 1.08f).coerceAtMost(0.95f)
    hsv[2] = (hsv[2] + (1f - hsv[2]) * amount).coerceIn(0f, 0.92f)
    return Color(android.graphics.Color.HSVToColor(hsv))
}
