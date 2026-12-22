package com.youyun.zymusic

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer

@RequiresApi(33)
@Composable
internal fun rememberLiquidGlassModifier(
    enabled: Boolean,
    lensX: Float,
    lensY: Float,
    lensHalfX: Float,
    lensHalfY: Float,
    amount: Float,
    chroma: Float,
    highlight: Float
): Modifier {
    val shader = remember {
        runCatching { RuntimeShader(LIQUID_GLASS_AGSL) }.getOrNull()
    }
    if (!enabled || shader == null) return Modifier
    return Modifier.graphicsLayer {
        runCatching {
            shader.setFloatUniform("lens", lensX, lensY)
            shader.setFloatUniform("lensHalf", lensHalfX, lensHalfY)
            shader.setFloatUniform("amount", amount)
            shader.setFloatUniform("chroma", chroma)
            shader.setFloatUniform("highlight", highlight)
            renderEffect = RenderEffect
                .createRuntimeShaderEffect(shader, "content")
                .asComposeRenderEffect()
        }
    }
}
