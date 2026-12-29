package com.blay.surveyor.gis

import org.junit.Assert.assertEquals
import org.junit.Test

class Wgs84UtmProjectionTest {
    @Test fun jogjaCoordinateRoundTripsWithinCentimetres() {
        val source = GeoPoint(110.3695, -7.7956)
        val utm = Wgs84UtmProjection.toUtm(source)
        assertEquals(49, utm.zone)
        assertEquals(false, utm.northernHemisphere)
        val result = Wgs84UtmProjection.fromUtm(utm)
        assertEquals(source.longitude, result.longitude, 1e-6)
        assertEquals(source.latitude, result.latitude, 1e-6)
    }

    @Test fun southernHemisphereRoundTrips() {
        val source = GeoPoint(110.3695, -7.7956)
        val utm = Wgs84UtmProjection.toUtm(source)
        val result = Wgs84UtmProjection.fromUtm(utm)
        assertEquals(source.longitude, result.longitude, 1e-6)
        assertEquals(source.latitude, result.latitude, 1e-6)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsLatitudeOutsideUtmDomain() {
        GeoPoint(0.0, 85.0)
    }
}
