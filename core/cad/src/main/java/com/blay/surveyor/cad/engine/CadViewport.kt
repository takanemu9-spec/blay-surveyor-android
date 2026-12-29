package com.blay.surveyor.cad.engine

import com.blay.surveyor.cad.model.CadPoint
import kotlin.math.max
import kotlin.math.min

data class CadViewport(
    val scale: Float = 1f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f
) {
    fun screenToWorld(x: Float, y: Float, width: Float, height: Float): CadPoint =
        CadPoint(
            ((x - width / 2f - offsetX) / scale).toDouble(),
            (-(y - height / 2f - offsetY) / scale).toDouble()
        )

    fun zoom(factor: Float): CadViewport = copy(scale = (scale * factor).coerceIn(0.0001f, 100000f))
    fun pan(dx: Float, dy: Float) = copy(offsetX = offsetX + dx, offsetY = offsetY + dy)
}
