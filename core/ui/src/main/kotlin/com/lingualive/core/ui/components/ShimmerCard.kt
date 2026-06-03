package com.lingualive.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.lingualive.core.ui.theme.GlassBorder
import com.valentinilk.shimmer.shimmer

@Composable
fun ShimmerCard(
    modifier: Modifier = Modifier,
    lines: Int = 3
) {
    GlassCard(modifier = modifier.shimmer()) {
        Column {
            val widths = listOf(0.7f, 0.9f, 0.5f, 0.8f, 0.6f)
            repeat(lines) { index ->
                if (index > 0) Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(widths[index % widths.size])
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(GlassBorder)
                )
            }
        }
    }
}
