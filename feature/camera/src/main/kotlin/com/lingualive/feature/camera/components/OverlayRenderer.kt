package com.lingualive.feature.camera.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lingualive.core.ui.theme.GradientStart
import com.lingualive.core.ui.theme.TextPrimary
import com.lingualive.feature.camera.TranslatedRegion

@Composable
fun OverlayRenderer(
    regions: List<TranslatedRegion>,
    viewWidth: Int,
    viewHeight: Int,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            regions.forEach { region ->
                if (region.boundingBox.size >= 8) {
                    val box = region.boundingBox
                    val x = box[0] * size.width / viewWidth
                    val y = box[1] * size.height / viewHeight
                    val w = (box[4] - box[0]) * size.width / viewWidth
                    val h = (box[5] - box[1]) * size.height / viewHeight

                    drawRect(
                        color = GradientStart.copy(alpha = 0.4f),
                        topLeft = Offset(x, y),
                        size = Size(w, h),
                        style = Stroke(width = 2f)
                    )
                }
            }
        }

        regions.forEach { region ->
            if (region.boundingBox.size >= 8 && region.translatedText.isNotBlank()) {
                val box = region.boundingBox
                val density = LocalDensity.current
                val xDp = with(density) { (box[0] * 1f).toDp() }
                val yDp = with(density) { (box[1] * 1f).toDp() }

                Box(
                    modifier = Modifier
                        .offset { IntOffset(box[0].toInt(), box[1].toInt()) }
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.Black.copy(alpha = 0.7f))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = region.translatedText,
                        color = TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 2
                    )
                }
            }
        }
    }
}
