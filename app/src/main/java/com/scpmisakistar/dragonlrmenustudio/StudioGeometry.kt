package com.scpmisakistar.dragonlrmenustudio

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.geometry.Size

internal data class MaskPoint(
    val x: Float,
    val y: Float,
    val inX: Float = x,
    val inY: Float = y,
    val outX: Float = x,
    val outY: Float = y
)

internal data class StudioHitbox(
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float
)

internal class PolygonMaskShape(
    private val points: List<MaskPoint>,
    private val inverted: Boolean = false
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        if (points.size < 3) return Outline.Rectangle(Rect(0f, 0f, size.width, size.height))
        val path = Path()
        if (inverted) {
            path.fillType = PathFillType.EvenOdd
            path.addRect(Rect(0f, 0f, size.width, size.height))
        }
        path.moveTo(points.first().x * size.width, points.first().y * size.height)
        points.indices.forEach { index ->
            val current = points[index]
            val next = points[(index + 1) % points.size]
            path.cubicTo(
                current.outX * size.width, current.outY * size.height,
                next.inX * size.width, next.inY * size.height,
                next.x * size.width, next.y * size.height
            )
        }
        path.close()
        return Outline.Generic(path)
    }
}
