package com.blay.surveyor.survey

import org.junit.Assert.assertEquals
import org.junit.Test

class SurveyComputationEngineTest {
    @Test fun computesPolarCoordinatesFromGridNorth() {
        val station = SurveyCoordinate("ST", 500000.0, 9140000.0)
        val results = SurveyComputationEngine.computePolar(station, listOf(
            PolarObservation("N", 0.0, 10.0),
            PolarObservation("E", 90.0, 10.0),
            PolarObservation("S", 180.0, 10.0),
            PolarObservation("W", 270.0, 10.0)
        ))
        assertEquals(500000.0, results[0].easting, 1e-8)
        assertEquals(9140010.0, results[0].northing, 1e-8)
        assertEquals(500010.0, results[1].easting, 1e-8)
        assertEquals(9140000.0, results[1].northing, 1e-8)
    }

    @Test fun computesPolygonAreaDistanceAndAzimuth() {
        val points = listOf(
            SurveyCoordinate("A", 0.0, 0.0),
            SurveyCoordinate("B", 4.0, 0.0),
            SurveyCoordinate("C", 4.0, 3.0),
            SurveyCoordinate("D", 0.0, 3.0)
        )
        assertEquals(12.0, SurveyComputationEngine.polygonArea(points), 1e-9)
        assertEquals(5.0, SurveyComputationEngine.distance(points[0], points[2]), 1e-9)
        assertEquals(53.13010235415598, SurveyComputationEngine.azimuth(points[0], points[2]), 1e-8)
    }

    @Test fun reducesLevelsUsingHeightOfInstrumentMethod() {
        val levels = SurveyComputationEngine.reduceLevels(
            100.0, listOf(LevelObservation(1.5, 1.2), LevelObservation(1.1, 1.4))
        )
        assertEquals(listOf(100.3, 100.0), levels.map { kotlin.math.round(it * 10.0) / 10.0 })
    }
}
