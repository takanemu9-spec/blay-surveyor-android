package com.blay.surveyor.cad.engine

import com.blay.surveyor.cad.model.*
import org.junit.Assert.*
import org.junit.Test

class CadEditEngineTest {
    private fun drawing() = CadDrawing(entities = listOf(
        CadEntity.Line(CadPoint(0.0, 0.0), CadPoint(10.0, 0.0), "ROAD"),
        CadEntity.Circle(CadPoint(5.0, 5.0), 2.0, "CONTROL"),
        CadEntity.Point(CadPoint(1.0, 1.0), "0")
    ))

    @Test fun movePreservesEntityTypeAndLayer() {
        val result = CadEditEngine.move(drawing(), setOf(0), 3.0, -2.0)
        val line = result.drawing.entities[0] as CadEntity.Line
        assertEquals(CadPoint(3.0, -2.0), line.start)
        assertEquals(CadPoint(13.0, -2.0), line.end)
        assertEquals("ROAD", line.layer)
    }

    @Test fun copyAppendsSelectedEntitiesAndReturnsNewIndices() {
        val result = CadEditEngine.copy(drawing(), setOf(0, 2), 0.0, 4.0)
        assertEquals(5, result.drawing.entities.size)
        assertEquals(listOf(3, 4), result.affectedIndices)
        assertEquals(CadPoint(0.0, 4.0), (result.drawing.entities[3] as CadEntity.Line).start)
    }

    @Test fun rotateAroundBasePoint() {
        val result = CadEditEngine.rotate(drawing(), setOf(0), CadPoint(0.0, 0.0), 90.0)
        val line = result.drawing.entities[0] as CadEntity.Line
        assertEquals(0.0, line.start.x, 1e-9)
        assertEquals(10.0, line.end.y, 1e-9)
    }

    @Test fun scaleCircleChangesRadiusAndCenter() {
        val result = CadEditEngine.scale(drawing(), setOf(1), CadPoint(0.0, 0.0), 2.0)
        val circle = result.drawing.entities[1] as CadEntity.Circle
        assertEquals(CadPoint(10.0, 10.0), circle.center)
        assertEquals(4.0, circle.radius, 1e-9)
    }

    @Test fun mirrorAcrossVerticalAxis() {
        val result = CadEditEngine.mirror(drawing(), setOf(0), CadPoint(2.0, 0.0), CadPoint(2.0, 1.0))
        val line = result.drawing.entities[0] as CadEntity.Line
        assertEquals(CadPoint(4.0, 0.0), line.start)
        assertEquals(CadPoint(-6.0, 0.0), line.end)
    }

    @Test fun deleteLeavesUnselectedEntities() {
        val result = CadEditEngine.delete(drawing(), setOf(1))
        assertEquals(2, result.drawing.entities.size)
        assertTrue(result.drawing.entities.none { it is CadEntity.Circle })
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsEmptySelection() {
        CadEditEngine.move(drawing(), emptySet(), 1.0, 1.0)
    }
}
