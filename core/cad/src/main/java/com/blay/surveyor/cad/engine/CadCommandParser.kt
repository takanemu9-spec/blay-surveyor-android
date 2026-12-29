package com.blay.surveyor.cad.engine

import com.blay.surveyor.cad.model.CadPoint

sealed interface CadCommand {
    data class CreateLine(val start: CadPoint, val end: CadPoint) : CadCommand
    data class CreatePoint(val point: CadPoint) : CadCommand
    data class CreateCircle(val center: CadPoint, val radius: Double) : CadCommand
    data class Move(val dx: Double, val dy: Double) : CadCommand
    data class Rotate(val degrees: Double) : CadCommand
    data class Scale(val factor: Double) : CadCommand
    data class Layer(val name: String) : CadCommand
    data class Osnap(val enabled: Boolean) : CadCommand
    data object ZoomExtents : CadCommand
    data object Undo : CadCommand
    data object Redo : CadCommand
    data object Save : CadCommand
    data object Open : CadCommand
    data object Help : CadCommand
}

sealed interface CadCommandParseResult {
    data class Parsed(val command: CadCommand) : CadCommandParseResult
    data class Invalid(val message: String) : CadCommandParseResult
}

/** Small, deterministic command-line parser. Coordinates are entered as x,y in drawing units. */
object CadCommandParser {
    fun parse(input: String): CadCommandParseResult {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return CadCommandParseResult.Invalid("Command is empty")
        val parts = trimmed.split(Regex("\\s+"))
        val name = parts.first().uppercase()
        fun number(token: String): Double? = token.toDoubleOrNull()?.takeIf { it.isFinite() }
        fun point(token: String): CadPoint? {
            val values = token.split(',')
            if (values.size != 2) return null
            val x = number(values[0]) ?: return null
            val y = number(values[1]) ?: return null
            return CadPoint(x, y)
        }
        fun exact(count: Int): Boolean = parts.size == count + 1
        return when (name) {
            "HELP", "?" -> CadCommandParseResult.Parsed(CadCommand.Help)
            "UNDO" -> if (exact(0)) CadCommandParseResult.Parsed(CadCommand.Undo) else CadCommandParseResult.Invalid("Usage: UNDO")
            "REDO" -> if (exact(0)) CadCommandParseResult.Parsed(CadCommand.Redo) else CadCommandParseResult.Invalid("Usage: REDO")
            "SAVE" -> if (exact(0)) CadCommandParseResult.Parsed(CadCommand.Save) else CadCommandParseResult.Invalid("Usage: SAVE")
            "OPEN" -> if (exact(0)) CadCommandParseResult.Parsed(CadCommand.Open) else CadCommandParseResult.Invalid("Usage: OPEN")
            "ZOOM" -> if (parts.getOrNull(1)?.uppercase() == "EXTENTS" && exact(1))
                CadCommandParseResult.Parsed(CadCommand.ZoomExtents)
                else CadCommandParseResult.Invalid("Usage: ZOOM EXTENTS")
            "LINE" -> {
                val a = parts.getOrNull(1)?.let(::point)
                val b = parts.getOrNull(2)?.let(::point)
                if (exact(2) && a != null && b != null && a != b) CadCommandParseResult.Parsed(CadCommand.CreateLine(a, b))
                else CadCommandParseResult.Invalid("Usage: LINE x1,y1 x2,y2")
            }
            "POINT" -> {
                val p = parts.getOrNull(1)?.let(::point)
                if (exact(1) && p != null) CadCommandParseResult.Parsed(CadCommand.CreatePoint(p))
                else CadCommandParseResult.Invalid("Usage: POINT x,y")
            }
            "CIRCLE" -> {
                val center = parts.getOrNull(1)?.let(::point)
                val radius = parts.getOrNull(2)?.let(::number)
                if (exact(2) && center != null && radius != null && radius > 0.0)
                    CadCommandParseResult.Parsed(CadCommand.CreateCircle(center, radius))
                else CadCommandParseResult.Invalid("Usage: CIRCLE centerX,centerY radius")
            }
            "MOVE" -> {
                val dx = parts.getOrNull(1)?.let(::number); val dy = parts.getOrNull(2)?.let(::number)
                if (exact(2) && dx != null && dy != null) CadCommandParseResult.Parsed(CadCommand.Move(dx, dy))
                else CadCommandParseResult.Invalid("Usage: MOVE dx dy")
            }
            "ROTATE" -> {
                val angle = parts.getOrNull(1)?.let(::number)
                if (exact(1) && angle != null) CadCommandParseResult.Parsed(CadCommand.Rotate(angle))
                else CadCommandParseResult.Invalid("Usage: ROTATE degrees")
            }
            "SCALE" -> {
                val factor = parts.getOrNull(1)?.let(::number)
                if (exact(1) && factor != null && factor > 0.0) CadCommandParseResult.Parsed(CadCommand.Scale(factor))
                else CadCommandParseResult.Invalid("Usage: SCALE factor (> 0)")
            }
            "LAYER" -> {
                val layer = parts.drop(1).joinToString(" ").trim()
                if (layer.isNotBlank()) CadCommandParseResult.Parsed(CadCommand.Layer(layer))
                else CadCommandParseResult.Invalid("Usage: LAYER layer name")
            }
            "OSNAP" -> when (parts.getOrNull(1)?.uppercase()) {
                "ON" -> if (exact(1)) CadCommandParseResult.Parsed(CadCommand.Osnap(true)) else CadCommandParseResult.Invalid("Usage: OSNAP ON")
                "OFF" -> if (exact(1)) CadCommandParseResult.Parsed(CadCommand.Osnap(false)) else CadCommandParseResult.Invalid("Usage: OSNAP OFF")
                else -> CadCommandParseResult.Invalid("Usage: OSNAP ON|OFF")
            }
            else -> CadCommandParseResult.Invalid("Unknown command '$name'. Type HELP.")
        }
    }
}
