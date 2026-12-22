package com.youyun.zymusic

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal val searchPlatformOptions = listOf(
    "all", "netease", "qq", "kugou", "kugou_concept", "kuwo", "soda",
    "bodian", "migu", "qianqian", "huawei", "bilibili", "apple", "youtube", "spotify"
)

internal fun platformIconRes(source: String): Int? = when (source) {
    "netease" -> R.drawable.platform_netease
    "qq" -> R.drawable.platform_qq
    "kugou" -> R.drawable.platform_kugou
    "kugou_concept" -> R.drawable.platform_kugou_concept
    "kuwo" -> R.drawable.platform_kuwo
    "soda" -> R.drawable.platform_soda
    "bodian" -> R.drawable.platform_bodian
    "migu" -> R.drawable.platform_migu
    "qianqian" -> R.drawable.platform_qianqian
    "huawei" -> R.drawable.platform_huawei
    "bilibili" -> R.drawable.platform_bilibili
    "apple" -> R.drawable.platform_apple
    "youtube" -> R.drawable.platform_youtube
    "spotify" -> R.drawable.platform_spotify
    else -> null
}

@Composable
internal fun PlatformIcon(
    source: String,
    size: Dp = 18.dp,
    modifier: Modifier = Modifier
) {
    if (source == "all") {
        AllPlatformIcon(size, modifier)
        return
    }
    val res = platformIconRes(source)
    if (res != null) {
        Image(
            painter = painterResource(res),
            contentDescription = platformLabel(source),
            modifier = modifier.size(size).clip(CircleShape)
        )
    } else {
        Box(
            modifier = modifier.size(size).clip(CircleShape).background(VinylOrange),
            contentAlignment = Alignment.Center
        ) {
            Text(
                platformLabel(source).take(1),
                color = Color.White,
                fontSize = (size.value * 0.55f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
internal fun PlatformIconBadge(
    source: String,
    modifier: Modifier = Modifier,
    iconSize: Dp = 16.dp
) {
    Surface(
        color = Color.White.copy(alpha = 0.92f),
        shape = CircleShape,
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        PlatformIcon(source, size = iconSize, modifier = Modifier.padding(2.dp))
    }
}

@Composable
internal fun PlatformLabelChip(source: String, modifier: Modifier = Modifier) {
    Surface(
        color = Color.White.copy(alpha = 0.9f),
        shape = RoundedCornerShape(999.dp),
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
        ) {
            Text(
                platformLabel(source),
                color = Color(0xFF1B2340),
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}


@Composable
internal fun AllPlatformIcon(size: Dp = 18.dp, modifier: Modifier = Modifier) {
    val tint = Muted
    Canvas(modifier = modifier.size(size)) {
        val unit = this.size.minDimension / 24f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        drawArc(
            color = tint,
            startAngle = -78f,
            sweepAngle = 336f,
            useCenter = false,
            topLeft = Offset(center.x - 9f * unit, center.y - 9f * unit),
            size = Size(18f * unit, 18f * unit),
            style = Stroke(width = 2f * unit, cap = StrokeCap.Butt)
        )
        drawCircle(color = tint, radius = 3f * unit, center = center)
        drawRect(
            color = tint,
            topLeft = Offset(center.x + 1f * unit, center.y - 9.6f * unit),
            size = Size(2f * unit, 9.6f * unit)
        )
    }
}
