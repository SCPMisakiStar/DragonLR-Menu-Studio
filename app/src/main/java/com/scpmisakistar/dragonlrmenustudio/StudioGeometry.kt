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
    val y: Float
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
        points.drop(1).forEach { path.lineTo(it.x * size.width, it.y * size.height) }
        path.close()
        return Outline.Generic(path)
    }
}
