package com.blay.surveyor.cad.engine

import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadLayer
import com.blay.surveyor.cad.model.CadPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CadSnapEngineTest {
    @Test fun snapsToLineEndpointAndMidpoint() {
        val drawing = CadDrawing(entities = listOf(
            CadEntity.Line(CadPoint(0.0, 0.0), CadPoint(10.0, 0.0))
        ))
        val endpoint = CadSnapEngine.snap(CadPoint(0.2, 0.0), drawing, 10.0)
        assertNotNull(endpoint)
        assertEquals(CadSnapType.ENDPOINT, endpoint!!.type)
        assertEquals(0.0, endpoint.point.x, 1e-9)

        val midpoint = CadSnapEngine.snap(
            CadPoint(5.0, 0.2), drawing, 10.0,
            enabled = setOf(CadSnapType.MIDPOINT)
        )
        assertNotNull(midpoint)
        assertEquals(CadSnapType.MIDPOINT, midpoint!!.type)
        assertEquals(5.0, midpoint.point.x, 1e-9)
    }

    @Test fun snapsToIntersection() {
        val drawing = CadDrawing(entities = listOf(
            CadEntity.Line(CadPoint(-5.0, 0.0), CadPoint(5.0, 0.0)),
            CadEntity.Line(CadPoint(0.0, -5.0), CadPoint(0.0, 5.0))
        ))
        val result = CadSnapEngine.snap(
            CadPoint(0.1, 0.1), drawing, 10.0,
            enabled = setOf(CadSnapType.INTERSECTION)
        )
        assertNotNull(result)
        assertEquals(CadSnapType.INTERSECTION, result!!.type)
        assertEquals(0.0, result.point.x, 1e-9)
        assertEquals(0.0, result.point.y, 1e-9)
    }

    @Test fun snapsToCircleTangent() {
        val drawing = CadDrawing(entities = listOf(
            CadEntity.Circle(CadPoint(0.0, 0.0), 5.0)
        ))
        val tangent = CadPoint(2.5, kotlin.math.sqrt(18.75))
        val result = CadSnapEngine.snap(
            tangent, drawing, 10.0,
            anchor = CadPoint(10.0, 0.0),
            enabled = setOf(CadSnapType.TANGENT)
        )
        assertNotNull(result)
        assertEquals(CadSnapType.TANGENT, result!!.type)
        assertEquals(5.0, kotlin.math.hypot(result.point.x, result.point.y), 1e-8)
    }

    @Test fun ignoresHiddenLayerAndInvalidViewport() {
        val drawing = CadDrawing(
            entities = listOf(CadEntity.Point(CadPoint(1.0, 1.0), "HIDDEN")),
            layers = listOf(CadLayer("0"), CadLayer("HIDDEN", visible = false))
        )
        assertNull(CadSnapEngine.snap(CadPoint(1.0, 1.0), drawing, 1.0))
        assertNull(CadSnapEngine.snap(CadPoint(1.0, 1.0), drawing, 0.0))
    }
}
