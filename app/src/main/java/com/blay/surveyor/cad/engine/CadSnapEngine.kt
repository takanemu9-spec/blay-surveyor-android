package com.blay.surveyor.cad.engine

import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadPoint
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class CadSnapType {
    ENDPOINT, MIDPOINT, CENTER, INTERSECTION, PERPENDICULAR, NEAREST,
    NODE, QUADRANT, EXTENSION, PARALLEL, TANGENT
}

data class CadSnapResult(val point: CadPoint, val type: CadSnapType, val screenDistance: Double)

object CadSnapEngine {
    private data class Segment(val a: CadPoint, val b: CadPoint)
    private data class Candidate(val point: CadPoint, val type: CadSnapType)

    fun snap(
        cursor: CadPoint,
        drawing: CadDrawing,
        viewportScale: Double,
        tolerancePixels: Double = 18.0,
        anchor: CadPoint? = null,
        enabled: Set<CadSnapType> = CadSnapType.entries.toSet()
    ): CadSnapResult? {
        if (!viewportScale.isFinite() || viewportScale <= 0.0 ||
            !tolerancePixels.isFinite() || tolerancePixels < 0.0
        ) return null

        val segments = mutableListOf<Segment>()
        val circles = mutableListOf<CadEntity.Circle>()
        val candidates = mutableListOf<Candidate>()
        fun add(point: CadPoint, type: CadSnapType) {
            if (type in enabled && point.x.isFinite() && point.y.isFinite())
                candidates += Candidate(point, type)
        }

        drawing.entities.forEach { entity ->
            if (drawing.layers.firstOrNull { it.name == entity.layer }?.visible == false) return@forEach
            when (entity) {
                is CadEntity.Point -> {
                    add(entity.position, CadSnapType.NODE)
                    add(entity.position, CadSnapType.NEAREST)
                }
                is CadEntity.Line -> {
                    segments += Segment(entity.start, entity.end)
                    add(entity.start, CadSnapType.ENDPOINT)
                    add(entity.end, CadSnapType.ENDPOINT)
                    add(mid(entity.start, entity.end), CadSnapType.MIDPOINT)
                }
                is CadEntity.Polyline -> {
                    entity.points.forEach { add(it, CadSnapType.ENDPOINT) }
                    entity.points.zipWithNext().forEach { (a, b) ->
                        segments += Segment(a, b)
                        add(mid(a, b), CadSnapType.MIDPOINT)
                    }
                    if (entity.closed && entity.points.size > 2)
                        segments += Segment(entity.points.last(), entity.points.first())
                }
                is CadEntity.Circle -> {
                    circles += entity
                    add(entity.center, CadSnapType.CENTER)
                    listOf(
                        CadPoint(entity.center.x + entity.radius, entity.center.y),
                        CadPoint(entity.center.x - entity.radius, entity.center.y),
                        CadPoint(entity.center.x, entity.center.y + entity.radius),
                        CadPoint(entity.center.x, entity.center.y - entity.radius)
                    ).forEach { add(it, CadSnapType.QUADRANT) }
                }
            }
        }

        segments.forEach { segment ->
            val dx = segment.b.x - segment.a.x
            val dy = segment.b.y - segment.a.y
            val lengthSquared = dx * dx + dy * dy
            val t = if (lengthSquared <= 1e-20) 0.0 else
                ((cursor.x - segment.a.x) * dx + (cursor.y - segment.a.y) * dy) / lengthSquared
            if (t in 0.0..1.0) add(project(cursor, segment, true), CadSnapType.NEAREST)
            else add(project(cursor, segment, false), CadSnapType.EXTENSION)
            if (anchor != null) add(project(anchor, segment, true), CadSnapType.PERPENDICULAR)
        }

        if (anchor != null && CadSnapType.PARALLEL in enabled) {
            segments.forEach { segment ->
                val dx = segment.b.x - segment.a.x
                val dy = segment.b.y - segment.a.y
                val lengthSquared = dx * dx + dy * dy
                if (lengthSquared > 1e-20) {
                    val t = ((cursor.x - anchor.x) * dx + (cursor.y - anchor.y) * dy) / lengthSquared
                    add(CadPoint(anchor.x + t * dx, anchor.y + t * dy), CadSnapType.PARALLEL)
                }
            }
        }

        if (CadSnapType.TANGENT in enabled && anchor != null) {
            circles.forEach { circle ->
                // The anchor is the external construction point; cursor selects the nearby tangent.
                val dx = anchor.x - circle.center.x
                val dy = anchor.y - circle.center.y
                val distance = hypot(dx, dy)
                if (distance > circle.radius && circle.radius > 0.0) {
                    val baseAngle = atan2(dy, dx)
                    val offset = acos((circle.radius / distance).coerceIn(-1.0, 1.0))
                    add(
                        CadPoint(
                            circle.center.x + circle.radius * cos(baseAngle + offset),
                            circle.center.y + circle.radius * sin(baseAngle + offset)
                        ), CadSnapType.TANGENT
                    )
                    add(
                        CadPoint(
                            circle.center.x + circle.radius * cos(baseAngle - offset),
                            circle.center.y + circle.radius * sin(baseAngle - offset)
                        ), CadSnapType.TANGENT
                    )
                }
            }
        }

        val toleranceWorld = tolerancePixels / viewportScale
        val nearby = segments.filter { segment ->
            maxOf(segment.a.x, segment.b.x) >= cursor.x - toleranceWorld &&
                minOf(segment.a.x, segment.b.x) <= cursor.x + toleranceWorld &&
                maxOf(segment.a.y, segment.b.y) >= cursor.y - toleranceWorld &&
                minOf(segment.a.y, segment.b.y) <= cursor.y + toleranceWorld
        }
        for (i in nearby.indices) for (j in i + 1 until nearby.size)
            intersection(nearby[i], nearby[j])?.let { add(it, CadSnapType.INTERSECTION) }

        val priority = mapOf(
            CadSnapType.ENDPOINT to 0, CadSnapType.INTERSECTION to 1,
            CadSnapType.MIDPOINT to 2, CadSnapType.CENTER to 3,
            CadSnapType.NODE to 4, CadSnapType.QUADRANT to 5,
            CadSnapType.PERPENDICULAR to 6, CadSnapType.TANGENT to 7,
            CadSnapType.NEAREST to 8, CadSnapType.EXTENSION to 9,
            CadSnapType.PARALLEL to 10
        )
        val measured = candidates.map {
            Triple(it, hypot(it.point.x - cursor.x, it.point.y - cursor.y) * viewportScale, priority[it.type] ?: 99)
        }.filter { it.second <= tolerancePixels }
        if (measured.isEmpty()) return null
        val featureSnaps = setOf(
            CadSnapType.ENDPOINT, CadSnapType.MIDPOINT, CadSnapType.CENTER,
            CadSnapType.INTERSECTION, CadSnapType.NODE, CadSnapType.QUADRANT,
            CadSnapType.PERPENDICULAR, CadSnapType.TANGENT, CadSnapType.PARALLEL
        )
        val preciseHits = measured.filter {
            it.first.type in featureSnaps && it.second <= minOf(6.0, tolerancePixels)
        }
        val pool = if (preciseHits.isNotEmpty()) preciseHits else measured
        val best = pool.minWithOrNull(
            compareBy<Triple<Candidate, Double, Int>> { it.second }.thenBy { it.third }
        ) ?: return null
        return CadSnapResult(best.first.point, best.first.type, best.second)
    }

    private fun mid(a: CadPoint, b: CadPoint) =
        CadPoint((a.x + b.x) / 2.0, (a.y + b.y) / 2.0)

    private fun project(point: CadPoint, segment: Segment, clamp: Boolean): CadPoint {
        val dx = segment.b.x - segment.a.x
        val dy = segment.b.y - segment.a.y
        val denominator = dx * dx + dy * dy
        if (denominator <= 1e-20) return segment.a
        var t = ((point.x - segment.a.x) * dx + (point.y - segment.a.y) * dy) / denominator
        if (clamp) t = t.coerceIn(0.0, 1.0)
        return CadPoint(segment.a.x + t * dx, segment.a.y + t * dy)
    }

    private fun intersection(a: Segment, b: Segment): CadPoint? {
        val x1 = a.a.x; val y1 = a.a.y; val x2 = a.b.x; val y2 = a.b.y
        val x3 = b.a.x; val y3 = b.a.y; val x4 = b.b.x; val y4 = b.b.y
        val denominator = (x1 - x2) * (y3 - y4) - (y1 - y2) * (x3 - x4)
        if (abs(denominator) < 1e-12) return null
        val t = ((x1 - x3) * (y3 - y4) - (y1 - y3) * (x3 - x4)) / denominator
        val u = -((x1 - x2) * (y1 - y3) - (y1 - y2) * (x1 - x3)) / denominator
        if (t !in 0.0..1.0 || u !in 0.0..1.0) return null
        return CadPoint(x1 + t * (x2 - x1), y1 + t * (y2 - y1))
    }
}
