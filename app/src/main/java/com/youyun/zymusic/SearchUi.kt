package com.youyun.zymusic

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
internal fun SearchCapsuleBar(
    query: String,
    onQueryChange: (String) -> Unit,
    platform: String,
    onPlatformChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    var menuOpen by remember { mutableStateOf(false) }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(ChipBg)
            .padding(start = 6.dp, end = 4.dp)
    ) {
        Box {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { menuOpen = true }
                    .padding(horizontal = 8.dp, vertical = 8.dp)
            ) {
                if (platform == "all") {
                    Box(
                        modifier = Modifier.size(18.dp).clip(RoundedCornerShape(9.dp))
                            .background(VinylOrange),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("全", color = androidx.compose.ui.graphics.Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    PlatformIcon(platform, size = 18.dp)
                }
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = "切换搜索平台",
                    tint = Muted,
                    modifier = Modifier.size(14.dp)
                )
            }
            ZyDropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                offset = DpOffset(0.dp, 6.dp)
            ) {
                searchPlatformOptions.forEach { option ->
                    ZyDropdownMenuItem(
                        text = {
                            Text(
                                if (option == "all") "全部 · 综合" else platformLabel(option),
                                color = if (IsDarkTheme) Ink else androidx.compose.ui.graphics.Color.Black,
                                fontSize = 13.sp,
                                fontWeight = if (option == platform) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = {
                            if (option == "all") {
                                Box(
                                    modifier = Modifier.size(18.dp).clip(RoundedCornerShape(9.dp))
                                        .background(VinylOrange),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("全", color = androidx.compose.ui.graphics.Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                PlatformIcon(option, size = 18.dp)
                            }
                        },
                        trailingIcon = {
                            if (option == platform) {
                                Icon(Icons.Filled.Check, contentDescription = "已选", tint = VinylOrange, modifier = Modifier.size(16.dp))
                            }
                        },
                        onClick = {
                            menuOpen = false
                            onPlatformChange(option)
                        }
                    )
                }
            }
        }
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = TextStyle(color = Ink, fontSize = 14.sp),
            cursorBrush = SolidColor(VinylOrange),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(
                onSearch = { onSearch() },
                onDone = { onSearch() }
            ),
            modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
            decorationBox = { inner ->
                Box(contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            "搜索歌曲、歌手、专辑...",
                            color = Muted,
                            fontSize = 14.sp,
                            maxLines = 1
                        )
                    }
                    inner()
                }
            }
        )
        if (query.isNotEmpty()) {
            Box(
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(16.dp))
                    .clickable { onQueryChange("") },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Close, contentDescription = "清除", tint = Muted, modifier = Modifier.size(17.dp))
            }
        }
        Box(
            modifier = Modifier.width(1.dp).height(20.dp)
                .background(OutlineSoft.copy(alpha = 0.8f))
        )
        Text(
            "搜索",
            color = VinylOrange,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .clickable { onSearch() }
                .padding(horizontal = 12.dp, vertical = 10.dp)
        )
    }
}
