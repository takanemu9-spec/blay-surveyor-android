package com.blay.surveyor.gis

import kotlin.math.*

/** WGS84 longitude/latitude in decimal degrees. */
data class GeoPoint(val longitude: Double, val latitude: Double) {
    init {
        require(longitude.isFinite() && longitude in -180.0..180.0)
        require(latitude.isFinite() && latitude in -80.0..84.0) {
            "UTM is defined between 80°S and 84°N"
        }
    }
}

/** UTM grid coordinate in metres. Zone is 1..60; northing includes false northing in the south. */
data class UtmCoordinate(
    val easting: Double,
    val northing: Double,
    val zone: Int,
    val northernHemisphere: Boolean
) {
    init {
        require(easting.isFinite() && northing.isFinite())
        require(zone in 1..60)
    }
}

/**
 * WGS84 <-> UTM Transverse Mercator conversion.
 * The caller should keep a consistent zone for an entire survey project.
 */
object Wgs84UtmProjection {
    private const val A = 6378137.0
    private const val ECC_SQUARED = 0.00669437999014
    private const val K0 = 0.9996
    private const val FALSE_EASTING = 500000.0
    private const val FALSE_NORTHING = 10000000.0

    fun toUtm(point: GeoPoint, zoneOverride: Int? = null): UtmCoordinate {
        val zone = zoneOverride ?: ((floor((point.longitude + 180.0) / 6.0).toInt() + 1).coerceIn(1, 60))
        require(zone in 1..60)
        val lat = Math.toRadians(point.latitude)
        val lon = Math.toRadians(point.longitude)
        val lonOrigin = Math.toRadians((zone - 1) * 6 - 180 + 3.0)
        val eccPrimeSquared = ECC_SQUARED / (1.0 - ECC_SQUARED)
        val n = A / sqrt(1.0 - ECC_SQUARED * sin(lat).pow(2))
        val t = tan(lat).pow(2)
        val c = eccPrimeSquared * cos(lat).pow(2)
        val aa = cos(lat) * (lon - lonOrigin)
        val m = meridionalArc(lat)
        val easting = K0 * n * (aa + (1.0 - t + c) * aa.pow(3) / 6.0 +
            (5.0 - 18.0 * t + t.pow(2) + 72.0 * c - 58.0 * eccPrimeSquared) * aa.pow(5) / 120.0) + FALSE_EASTING
        var northing = K0 * (m + n * tan(lat) * (aa.pow(2) / 2.0 +
            (5.0 - t + 9.0 * c + 4.0 * c.pow(2)) * aa.pow(4) / 24.0 +
            (61.0 - 58.0 * t + t.pow(2) + 600.0 * c - 330.0 * eccPrimeSquared) * aa.pow(6) / 720.0))
        val northern = point.latitude >= 0.0
        if (!northern) northing += FALSE_NORTHING
        return UtmCoordinate(easting, northing, zone, northern)
    }

    fun fromUtm(coordinate: UtmCoordinate): GeoPoint {
        val eccPrimeSquared = ECC_SQUARED / (1.0 - ECC_SQUARED)
        val x = coordinate.easting - FALSE_EASTING
        val y = if (coordinate.northernHemisphere) coordinate.northing
            else coordinate.northing - FALSE_NORTHING
        val m = y / K0
        val mu = m / (A * (1.0 - ECC_SQUARED / 4.0 -
            3.0 * ECC_SQUARED.pow(2) / 64.0 - 5.0 * ECC_SQUARED.pow(3) / 256.0))
        val e1 = (1.0 - sqrt(1.0 - ECC_SQUARED)) / (1.0 + sqrt(1.0 - ECC_SQUARED))
        val phi1 = mu + (3.0 * e1 / 2.0 - 27.0 * e1.pow(3) / 32.0) * sin(2.0 * mu) +
            (21.0 * e1.pow(2) / 16.0 - 55.0 * e1.pow(4) / 32.0) * sin(4.0 * mu) +
            (151.0 * e1.pow(3) / 96.0) * sin(6.0 * mu) +
            (1097.0 * e1.pow(4) / 512.0) * sin(8.0 * mu)
        val n1 = A / sqrt(1.0 - ECC_SQUARED * sin(phi1).pow(2))
        val t1 = tan(phi1).pow(2)
        val c1 = eccPrimeSquared * cos(phi1).pow(2)
        val r1 = A * (1.0 - ECC_SQUARED) /
            (1.0 - ECC_SQUARED * sin(phi1).pow(2)).pow(1.5)
        val d = x / (n1 * K0)
        val lat = phi1 - (n1 * tan(phi1) / r1) * (d.pow(2) / 2.0 -
            (5.0 + 3.0 * t1 + 10.0 * c1 - 4.0 * c1.pow(2) - 9.0 * eccPrimeSquared) * d.pow(4) / 24.0 +
            (61.0 + 90.0 * t1 + 298.0 * c1 + 45.0 * t1.pow(2) - 252.0 * eccPrimeSquared - 3.0 * c1.pow(2)) * d.pow(6) / 720.0)
        val lonOrigin = Math.toRadians((coordinate.zone - 1) * 6 - 180 + 3.0)
        val lon = lonOrigin + (d - (1.0 + 2.0 * t1 + c1) * d.pow(3) / 6.0 +
            (5.0 - 2.0 * c1 + 28.0 * t1 - 3.0 * c1.pow(2) + 8.0 * eccPrimeSquared + 24.0 * t1.pow(2)) * d.pow(5) / 120.0) / cos(phi1)
        return GeoPoint(Math.toDegrees(lon).coerceIn(-180.0, 180.0), Math.toDegrees(lat).coerceIn(-80.0, 84.0))
    }

    private fun meridionalArc(lat: Double): Double {
        val e2 = ECC_SQUARED
        return A * ((1.0 - e2 / 4.0 - 3.0 * e2.pow(2) / 64.0 - 5.0 * e2.pow(3) / 256.0) * lat -
            (3.0 * e2 / 8.0 + 3.0 * e2.pow(2) / 32.0 + 45.0 * e2.pow(3) / 1024.0) * sin(2.0 * lat) +
            (15.0 * e2.pow(2) / 256.0 + 45.0 * e2.pow(3) / 1024.0) * sin(4.0 * lat) -
            (35.0 * e2.pow(3) / 3072.0) * sin(6.0 * lat))
    }
}
