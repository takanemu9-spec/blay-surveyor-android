package com.blay.surveyor.cad.io

import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadLayer
import com.blay.surveyor.cad.model.CadPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DxfAsciiRoundTripTest {
    @Test fun writerOutputWithTrailingNewlineCanBeReadBack() {
        val original = CadDrawing(
            entities = listOf(
                CadEntity.Line(CadPoint(1.0, 2.0), CadPoint(3.0, 4.0), "ROAD"),
                CadEntity.Circle(CadPoint(5.0, 6.0), 2.0, "CONTROL"),
                CadEntity.Polyline(listOf(CadPoint(0.0, 0.0), CadPoint(1.0, 0.0), CadPoint(1.0, 1.0)), true)
            ),
            layers = listOf(CadLayer("0"), CadLayer("ROAD", visible = false))
        )
        val parsed = DxfAsciiReader.read(DxfAsciiWriter.write(original))
        assertEquals(original.entities, parsed.entities)
        assertTrue(parsed.layers.any { it.name == "CONTROL" })
        assertEquals(false, parsed.layers.first { it.name == "ROAD" }.visible)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsMalformedGroupCodeInsteadOfSilentlyDroppingIt() {
        DxfAsciiReader.read("0\nSECTION\nBAD\nENTITIES\n")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsIncompleteGroupCodeValuePair() {
        DxfAsciiReader.read("0\nSECTION\n2\n")
    }
}
