package com.youyun.zymusic

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.exponentialDecay
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

internal val GuaziSpringDamping = 0.78f
internal val GuaziSpringStiffness = 232f

@Composable
internal fun Modifier.pressScaleClickable(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.96f else 1f,
        animationSpec = tween(150),
        label = "press-scale"
    )
    return this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(interactionSource = interaction, indication = null, enabled = enabled) { onClick() }
}

@Composable
internal fun OverscrollBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(modifier = modifier.iosOverscroll()) {
        content()
    }
}

internal fun Modifier.iosOverscroll(): Modifier = composed {
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var containerHeight by remember { mutableIntStateOf(0) }
    val easing = remember { CubicBezierEasing(0.5f, 0.5f, 1f, 0.25f) }
    fun translation(): Float {
        val size = containerHeight.toFloat()
        if (size <= 0f || offset.value == 0f) return 0f
        val fraction = (abs(offset.value) / (size * 1.5f)).coerceIn(0f, 1f)
        val damped = easing.transform(fraction) * size
        return if (offset.value > 0f) damped else -damped
    }
    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (offset.value == 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                val current = offset.value
                val next = current + available.y
                return if ((current > 0f && next <= 0f) || (current < 0f && next >= 0f)) {
                    scope.launch { offset.snapTo(0f) }
                    Offset(0f, -current)
                } else {
                    scope.launch { offset.snapTo(next) }
                    Offset(0f, available.y)
                }
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (available.y == 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                scope.launch { offset.snapTo(offset.value + available.y) }
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (offset.value != 0f) {
                    offset.animateTo(
                        0f,
                        spring(dampingRatio = 1f, stiffness = 200f),
                        initialVelocity = available.y
                    )
                    return available
                }
                return Velocity.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (offset.value != 0f) {
                    offset.animateDecay(available.y, exponentialDecay())
                    offset.animateTo(0f, spring(dampingRatio = 1f, stiffness = 200f))
                    return available
                }
                return Velocity.Zero
            }
        }
    }
    this
        .onSizeChanged { containerHeight = it.height }
        .nestedScroll(connection)
        .graphicsLayer { translationY = translation() }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ZySpringSheet(
    onDismissRequest: () -> Unit,
    containerColor: Color = CardBg,
    shape: Shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
    dragHandle: (@Composable () -> Unit)? = { ZySheetHandle() },
    content: @Composable ColumnScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = containerColor,
        shape = shape,
        dragHandle = dragHandle
    ) {
        Column(modifier = Modifier.navigationBarsPadding()) {
            content()
        }
    }
}

@Composable
internal fun ZySheetHandle() {
    Box(
        modifier = Modifier.padding(vertical = 10.dp)
            .size(width = 38.dp, height = 5.dp)
            .clip(CircleShape)
            .background(Muted.copy(alpha = 0.45f))
    )
}

private class AnchoredMenuPositionProvider(
    private val offset: DpOffset,
    private val density: androidx.compose.ui.unit.Density
) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val offsetX = with(density) { offset.x.roundToPx() }
        val offsetY = with(density) { offset.y.roundToPx() }
        var x = anchorBounds.left + offsetX
        if (x + popupContentSize.width > windowSize.width) {
            x = (windowSize.width - popupContentSize.width).coerceAtLeast(0)
        }
        var y = anchorBounds.bottom + offsetY
        if (y + popupContentSize.height > windowSize.height) {
            val above = anchorBounds.top - popupContentSize.height - offsetY
            y = if (above >= 0) above else (windowSize.height - popupContentSize.height).coerceAtLeast(0)
        }
        return IntOffset(x.coerceAtLeast(0), y.coerceAtLeast(0))
    }
}

@Composable
internal fun ZyDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    offset: DpOffset = DpOffset(0.dp, 4.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val density = LocalDensity.current
    var rendered by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }
    LaunchedEffect(expanded) {
        if (expanded) {
            rendered = true
            progress.animateTo(1f, tween(200, easing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)))
        } else if (rendered) {
            progress.animateTo(0f, tween(150, easing = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)))
            rendered = false
        }
    }
    if (!rendered) return
    Popup(
        popupPositionProvider = remember(offset, density) { AnchoredMenuPositionProvider(offset, density) },
        onDismissRequest = onDismissRequest,
        properties = PopupProperties(focusable = true)
    ) {
        val menuShape = RoundedCornerShape(16.dp)
        Surface(
            color = if (IsDarkTheme) Color(0xFF2C2C2E) else Color.White,
            shape = menuShape,
            shadowElevation = 12.dp,
            modifier = Modifier
                .padding(8.dp)
                .widthIn(min = 118.dp, max = 220.dp)
                .graphicsLayer {
                    alpha = progress.value
                    val scale = 0.88f + 0.12f * progress.value
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0.5f, 0f)
                }
        ) {
            Column(
                modifier = Modifier
                    .heightIn(max = 420.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
internal fun ZyDropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null
) {
    DropdownMenuItem(
        text = text,
        onClick = onClick,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        modifier = Modifier.padding(horizontal = 2.dp, vertical = 0.dp).heightIn(min = 44.dp),
        colors = MenuDefaults.itemColors(
            textColor = if (IsDarkTheme) Ink else Color.Black,
            leadingIconColor = if (IsDarkTheme) Ink else Color.Black,
            trailingIconColor = VinylOrange
        ),
        contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp)
    )
}
