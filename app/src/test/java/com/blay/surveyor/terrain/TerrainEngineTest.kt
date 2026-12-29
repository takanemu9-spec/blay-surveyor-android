package com.blay.surveyor.terrain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TerrainEngineTest {
    @Test fun interpolatesGridAndPreservesKnownPointElevations() {
        val grid = TerrainEngine.interpolateIdw(
            listOf(SurveyPoint(0.0, 0.0, 10.0), SurveyPoint(1.0, 0.0, 11.0), SurveyPoint(0.0, 1.0, 12.0)),
            cellSize = 1.0
        )
        assertEquals(2, grid.columns)
        assertEquals(2, grid.rows)
        assertEquals(10.0, grid[0, 0], 1e-9)
        assertEquals(11.0, grid[1, 0], 1e-9)
        assertEquals(12.0, grid[0, 1], 1e-9)
    }

    @Test fun generatesContourSegmentsAndHillshadeArray() {
        val grid = TerrainEngine.interpolateIdw(
            listOf(SurveyPoint(0.0, 0.0, 0.0), SurveyPoint(2.0, 0.0, 2.0), SurveyPoint(0.0, 2.0, 4.0)),
            cellSize = 1.0
        )
        assertTrue(TerrainEngine.contours(grid, 0.5).isNotEmpty())
        assertEquals(grid.values.size, TerrainEngine.hillshade(grid).size)
    }
}
