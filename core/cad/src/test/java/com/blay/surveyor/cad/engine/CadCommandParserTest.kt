package com.blay.surveyor.cad.engine

import com.blay.surveyor.cad.model.CadPoint
import org.junit.Assert.*
import org.junit.Test

class CadCommandParserTest {
    @Test fun parsesLineWithCoordinatePairs() {
        val result = CadCommandParser.parse("line 100.25,200.5 110.25,210.5")
        assertTrue(result is CadCommandParseResult.Parsed)
        val command = (result as CadCommandParseResult.Parsed).command as CadCommand.CreateLine
        assertEquals(CadPoint(100.25, 200.5), command.start)
        assertEquals(CadPoint(110.25, 210.5), command.end)
    }

    @Test fun parsesCircleAndScale() {
        assertTrue(CadCommandParser.parse("CIRCLE 0,0 12.5") is CadCommandParseResult.Parsed)
        val scale = CadCommandParser.parse("scale 0.5") as CadCommandParseResult.Parsed
        assertEquals(0.5, (scale.command as CadCommand.Scale).factor, 1e-9)
    }

    @Test fun parsesLayerNamesWithSpaces() {
        val result = CadCommandParser.parse("LAYER Existing Ground Points") as CadCommandParseResult.Parsed
        assertEquals("Existing Ground Points", (result.command as CadCommand.Layer).name)
    }

    @Test fun rejectsInvalidCoordinatesAndNonPositiveCircleRadius() {
        assertTrue(CadCommandParser.parse("LINE 1,x 2,3") is CadCommandParseResult.Invalid)
        assertTrue(CadCommandParser.parse("CIRCLE 0,0 0") is CadCommandParseResult.Invalid)
    }

    @Test fun parsesOsnapAndZoomExtents() {
        assertEquals(CadCommand.Osnap(true), (CadCommandParser.parse("OSNAP ON") as CadCommandParseResult.Parsed).command)
        assertEquals(CadCommand.ZoomExtents, (CadCommandParser.parse("ZOOM EXTENTS") as CadCommandParseResult.Parsed).command)
    }
}
