package com.blay.surveyor.survey

import kotlin.math.*

/** Local-grid survey calculations. Coordinates use Easting (X), Northing (Y), metres. */
data class SurveyCoordinate(val pointId: String, val easting: Double, val northing: Double, val elevation: Double? = null) {
    init {
        require(pointId.isNotBlank()) { "Point ID must not be blank" }
        require(easting.isFinite() && northing.isFinite()) { "Coordinates must be finite" }
        require(elevation == null || elevation.isFinite()) { "Elevation must be finite" }
    }
}

data class PolarObservation(val pointId: String, val azimuthDegrees: Double, val horizontalDistance: Double, val elevation: Double? = null) {
    init {
        require(pointId.isNotBlank())
        require(azimuthDegrees.isFinite())
        require(horizontalDistance.isFinite() && horizontalDistance >= 0.0) { "Distance must be >= 0" }
        require(elevation == null || elevation.isFinite())
    }
}

data class LevelObservation(val backsight: Double, val foresight: Double) {
    init { require(backsight.isFinite() && foresight.isFinite()) }
}

object SurveyComputationEngine {
    /** Azimuth is clockwise from grid north, in degrees. */
    fun computePolar(station: SurveyCoordinate, observations: List<PolarObservation>): List<SurveyCoordinate> =
        observations.map { obs ->
            val azimuth = Math.toRadians(((obs.azimuthDegrees % 360.0) + 360.0) % 360.0)
            SurveyCoordinate(
                pointId = obs.pointId,
                easting = station.easting + obs.horizontalDistance * sin(azimuth),
                northing = station.northing + obs.horizontalDistance * cos(azimuth),
                elevation = obs.elevation
            )
        }

    /** Shoelace area in square metres. Polygon must contain at least three distinct vertices. */
    fun polygonArea(coordinates: List<SurveyCoordinate>): Double {
        require(coordinates.size >= 3) { "Polygon needs at least 3 points" }
        val twiceArea = coordinates.indices.sumOf { i ->
            val a = coordinates[i]
            val b = coordinates[(i + 1) % coordinates.size]
            a.easting * b.northing - b.easting * a.northing
        }
        return abs(twiceArea) / 2.0
    }

    /** Height of instrument method. Returns RL at each change point/foresight. */
    fun reduceLevels(startingRl: Double, observations: List<LevelObservation>): List<Double> {
        require(startingRl.isFinite())
        var rl = startingRl
        return observations.mapIndexed { index, observation ->
            rl += observation.backsight - observation.foresight
            require(rl.isFinite()) { "Invalid RL at observation ${index + 1}" }
            rl
        }
    }

    fun distance(a: SurveyCoordinate, b: SurveyCoordinate): Double =
        hypot(b.easting - a.easting, b.northing - a.northing)

    /** Returns azimuth clockwise from north in [0, 360). */
    fun azimuth(a: SurveyCoordinate, b: SurveyCoordinate): Double {
        val degrees = Math.toDegrees(atan2(b.easting - a.easting, b.northing - a.northing))
        return (degrees + 360.0) % 360.0
    }
}
