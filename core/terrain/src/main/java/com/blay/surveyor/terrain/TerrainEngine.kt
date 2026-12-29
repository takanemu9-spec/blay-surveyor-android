package com.blay.surveyor.terrain

import kotlin.math.*

data class SurveyPoint(val x: Double, val y: Double, val z: Double)
data class GridCell(val x: Double, val y: Double, val z: Double)
data class ContourSegment(val x1: Double, val y1: Double, val x2: Double, val y2: Double, val elevation: Double)

data class TerrainGrid(
    val minX: Double, val minY: Double, val step: Double,
    val columns: Int, val rows: Int, val values: DoubleArray
) {
    operator fun get(col: Int, row: Int): Double = values[row * columns + col]
}

/** Survey-derived terrain processing. Never derives elevations from Google imagery. */
object TerrainEngine {
    fun interpolateIdw(points: List<SurveyPoint>, cellSize: Double, power: Double = 2.0): TerrainGrid {
        require(points.size >= 3) { "Minimal 3 titik XYZ diperlukan" }
        require(cellSize > 0.0 && power > 0.0)
        val minX = points.minOf { it.x }; val maxX = points.maxOf { it.x }
        val minY = points.minOf { it.y }; val maxY = points.maxOf { it.y }
        val cols = floor((maxX - minX) / cellSize).toInt() + 1
        val rows = floor((maxY - minY) / cellSize).toInt() + 1
        require(cols * rows <= 1_000_000) { "Grid terlalu besar; perbesar ukuran cell" }
        val values = DoubleArray(cols * rows)
        for (r in 0 until rows) for (c in 0 until cols) {
            val x = minX + c * cellSize; val y = minY + r * cellSize
            val exact = points.firstOrNull { hypot(it.x - x, it.y - y) < 1e-9 }
            values[r * cols + c] = exact?.z ?: run {
                var numerator = 0.0; var denominator = 0.0
                points.forEach { p ->
                    val d2 = (p.x - x).pow(2) + (p.y - y).pow(2)
                    val w = 1.0 / d2.pow(power / 2.0)
                    numerator += p.z * w; denominator += w
                }
                numerator / denominator
            }
        }
        return TerrainGrid(minX, minY, cellSize, cols, rows, values)
    }

    /** Marching-squares contour segments; neighboring segments can be stitched by the renderer. */
    fun contours(grid: TerrainGrid, interval: Double): List<ContourSegment> {
        require(interval > 0.0)
        val out = mutableListOf<ContourSegment>()
        if (grid.columns < 2 || grid.rows < 2) return out
        val minZ = grid.values.minOrNull() ?: return out
        val maxZ = grid.values.maxOrNull() ?: return out
        var level = ceil(minZ / interval) * interval
        while (level <= maxZ) {
            for (r in 0 until grid.rows - 1) for (c in 0 until grid.columns - 1) {
                val x = grid.minX + c * grid.step; val y = grid.minY + r * grid.step
                val v = listOf(grid[c,r], grid[c+1,r], grid[c+1,r+1], grid[c,r+1])
                val edges = mutableListOf<Pair<Double,Double>>()
                fun cross(a: Int, b: Int, ax: Double, ay: Double, bx: Double, by: Double) {
                    val va=v[a]; val vb=v[b]
                    if ((va < level && vb >= level) || (vb < level && va >= level)) {
                        val t=(level-va)/(vb-va); edges += (ax+(bx-ax)*t) to (ay+(by-ay)*t)
                    }
                }
                cross(0,1,x,y,x+grid.step,y); cross(1,2,x+grid.step,y,x+grid.step,y+grid.step)
                cross(2,3,x+grid.step,y+grid.step,x,y+grid.step); cross(3,0,x,y+grid.step,x,y)
                if (edges.size >= 2) for (i in 0 until edges.size-1 step 2)
                    out += ContourSegment(edges[i].first,edges[i].second,edges[i+1].first,edges[i+1].second,level)
            }
            level += interval
        }
        return out
    }

    fun hillshade(grid: TerrainGrid, azimuthDeg: Double = 315.0, altitudeDeg: Double = 45.0): IntArray {
        val az = Math.toRadians(360.0 - azimuthDeg + 90.0); val alt = Math.toRadians(altitudeDeg)
        return IntArray(grid.values.size) { index ->
            val c=index%grid.columns; val r=index/grid.columns
            if (c==0 || r==0 || c==grid.columns-1 || r==grid.rows-1) 128 else {
                val dzdx=(grid[c+1,r]-grid[c-1,r])/(2*grid.step)
                val dzdy=(grid[c,r+1]-grid[c,r-1])/(2*grid.step)
                val slope=atan(hypot(dzdx,dzdy)); val aspect=atan2(dzdy,-dzdx)
                val intensity=(255.0*(cos(PI/2-alt)*cos(slope)+sin(PI/2-alt)*sin(slope)*cos(az-aspect))).coerceIn(0.0,255.0)
                intensity.roundToInt()
            }
        }
    }
}
