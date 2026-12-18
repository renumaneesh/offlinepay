package com.offlinepay.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.unit.dp
import com.offlinepay.ui.theme.ScrimColor
import com.offlinepay.ui.theme.ViewfinderBorder

@Composable
fun ViewfinderOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val side = minOf(size.minDimension * .78f, 320.dp.toPx())
        val frame = Rect(center, side / 2)
        val radius = minOf(14.dp.toPx(), side / 8)
        val cutout = Path().apply { addRoundRect(RoundRect(frame, CornerRadius(radius))) }
        clipPath(cutout, ClipOp.Difference) { drawRect(ScrimColor) }
        val length = side * .14f
        for (x in listOf(-1, 1)) for (y in listOf(-1, 1)) {
            val corner = center + Offset(x * side / 2, y * side / 2)
            val bracket = Path().apply {
                moveTo(corner.x - x * length, corner.y)
                lineTo(corner.x - x * radius, corner.y)
                quadraticTo(corner.x, corner.y, corner.x, corner.y - y * radius)
                lineTo(corner.x, corner.y - y * length)
            }
            drawPath(bracket, ViewfinderBorder, style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
