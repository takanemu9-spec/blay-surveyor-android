package com.blay.surveyor.cad.engine

import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadPoint
import kotlin.math.cos
import kotlin.math.sin

/** Immutable CAD edit operations. All distances use the drawing's native units. */
object CadEditEngine {
    data class Result(val drawing: CadDrawing, val affectedIndices: List<Int>)

    fun move(drawing: CadDrawing, indices: Set<Int>, dx: Double, dy: Double): Result =
        transform(drawing, indices) { p -> CadPoint(p.x + dx, p.y + dy) }

    fun copy(drawing: CadDrawing, indices: Set<Int>, dx: Double, dy: Double): Result {
        requireValid(indices, drawing)
        val copies = indices.sorted().map { translate(drawing.entities[it], dx, dy) }
        val updated = drawing.copy(entities = drawing.entities + copies)
        val start = drawing.entities.size
        return Result(updated, copies.indices.map { start + it })
    }

    fun rotate(drawing: CadDrawing, indices: Set<Int>, base: CadPoint, angleDegrees: Double): Result {
        require(angleDegrees.isFinite()) { "Rotation angle must be finite" }
        val radians = Math.toRadians(angleDegrees)
        val c = cos(radians)
        val s = sin(radians)
        return transform(drawing, indices) { p ->
            val x = p.x - base.x
            val y = p.y - base.y
            CadPoint(base.x + x * c - y * s, base.y + x * s + y * c)
        }
    }

    fun scale(drawing: CadDrawing, indices: Set<Int>, base: CadPoint, factor: Double): Result {
        require(factor.isFinite() && factor > 0.0) { "Scale factor must be greater than zero" }
        return transform(drawing, indices) { p ->
            CadPoint(base.x + (p.x - base.x) * factor, base.y + (p.y - base.y) * factor)
        }
    }

    /** Reflects selected entities across an infinite line defined by two distinct points. */
    fun mirror(drawing: CadDrawing, indices: Set<Int>, lineStart: CadPoint, lineEnd: CadPoint): Result {
        val dx = lineEnd.x - lineStart.x
        val dy = lineEnd.y - lineStart.y
        val lengthSquared = dx * dx + dy * dy
        require(lengthSquared > 1e-20 && lengthSquared.isFinite()) { "Mirror axis must have non-zero length" }
        return transform(drawing, indices) { p ->
            val t = ((p.x - lineStart.x) * dx + (p.y - lineStart.y) * dy) / lengthSquared
            val projection = CadPoint(lineStart.x + t * dx, lineStart.y + t * dy)
            CadPoint(2.0 * projection.x - p.x, 2.0 * projection.y - p.y)
        }
    }

    fun delete(drawing: CadDrawing, indices: Set<Int>): Result {
        requireValid(indices, drawing)
        val kept = drawing.entities.filterIndexed { index, _ -> index !in indices }
        return Result(drawing.copy(entities = kept), emptyList())
    }

    private fun transform(
        drawing: CadDrawing,
        indices: Set<Int>,
        pointTransform: (CadPoint) -> CadPoint
    ): Result {
        requireValid(indices, drawing)
        val entities = drawing.entities.toMutableList()
        indices.sorted().forEach { index ->
            entities[index] = mapPoints(entities[index], pointTransform)
        }
        return Result(drawing.copy(entities = entities), indices.sorted())
    }

    private fun mapPoints(entity: CadEntity, f: (CadPoint) -> CadPoint): CadEntity = when (entity) {
        is CadEntity.Point -> entity.copy(position = f(entity.position))
        is CadEntity.Line -> entity.copy(start = f(entity.start), end = f(entity.end))
        is CadEntity.Circle -> {
            val center = f(entity.center)
            val edge = f(CadPoint(entity.center.x + entity.radius, entity.center.y))
            entity.copy(center = center, radius = kotlin.math.hypot(edge.x - center.x, edge.y - center.y))
        }
        is CadEntity.Polyline -> entity.copy(points = entity.points.map(f))
    }

    private fun translate(entity: CadEntity, dx: Double, dy: Double): CadEntity =
        mapPoints(entity) { CadPoint(it.x + dx, it.y + dy) }

    private fun requireValid(indices: Set<Int>, drawing: CadDrawing) {
        require(indices.isNotEmpty()) { "Select at least one entity" }
        require(indices.all { it in drawing.entities.indices }) { "Selection contains an invalid entity index" }
    }
}
