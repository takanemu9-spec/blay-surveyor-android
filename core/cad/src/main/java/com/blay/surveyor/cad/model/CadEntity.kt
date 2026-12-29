package com.blay.surveyor.cad.model

data class CadPoint(val x: Double, val y: Double)

data class CadLayer(
    val name: String,
    val colorArgb: Long = 0xFFFFFFFF,
    val visible: Boolean = true
)

sealed interface CadEntity {
    val layer: String
    data class Line(val start: CadPoint, val end: CadPoint, override val layer: String = "0") : CadEntity
    data class Polyline(val points: List<CadPoint>, val closed: Boolean = false, override val layer: String = "0") : CadEntity
    data class Circle(val center: CadPoint, val radius: Double, override val layer: String = "0") : CadEntity
    data class Point(val position: CadPoint, override val layer: String = "0") : CadEntity
}

data class CadDrawing(
    val entities: List<CadEntity> = emptyList(),
    val layers: List<CadLayer> = listOf(CadLayer("0")),
    val sourceName: String = "Untitled",
    val units: String = "Drawing units"
)
