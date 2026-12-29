package com.blay.surveyor.cad.io

import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadLayer

object DxfAsciiWriter {
    fun write(drawing: CadDrawing): String = buildString {
        appendLine("0"); appendLine("SECTION"); appendLine("2"); appendLine("HEADER")
        appendLine("9"); appendLine("$" + "INSUNITS"); appendLine("70"); appendLine("0")
        appendLine("0"); appendLine("ENDSEC")
        appendLine("0"); appendLine("SECTION"); appendLine("2"); appendLine("TABLES")
        appendLine("0"); appendLine("TABLE"); appendLine("2"); appendLine("LAYER")
        val exportLayers = drawing.layers + drawing.entities.map { it.layer }
            .distinct().filter { name -> drawing.layers.none { it.name == name } }
            .map { CadLayer(it) }
        appendLine("70"); appendLine(exportLayers.size.toString())
        exportLayers.forEach { layer ->
            appendLine("0"); appendLine("LAYER")
            appendLine("2"); appendLine(layer.name)
            appendLine("70"); appendLine(if (layer.visible) "0" else "1")
            appendLine("62"); appendLine("7")
            appendLine("6"); appendLine("CONTINUOUS")
        }
        appendLine("0"); appendLine("ENDTAB")
        appendLine("0"); appendLine("ENDSEC")
        appendLine("0"); appendLine("SECTION"); appendLine("2"); appendLine("ENTITIES")
        drawing.entities.forEach { entity ->
            when (entity) {
                is CadEntity.Line -> {
                    appendLine("0"); appendLine("LINE")
                    appendLine("8"); appendLine(entity.layer)
                    appendLine("10"); appendLine(entity.start.x.toString())
                    appendLine("20"); appendLine(entity.start.y.toString())
                    appendLine("30"); appendLine("0.0")
                    appendLine("11"); appendLine(entity.end.x.toString())
                    appendLine("21"); appendLine(entity.end.y.toString())
                    appendLine("31"); appendLine("0.0")
                }
                is CadEntity.Point -> {
                    appendLine("0"); appendLine("POINT"); appendLine("8"); appendLine(entity.layer)
                    appendLine("10"); appendLine(entity.position.x.toString())
                    appendLine("20"); appendLine(entity.position.y.toString())
                    appendLine("30"); appendLine("0.0")
                }
                is CadEntity.Circle -> {
                    appendLine("0"); appendLine("CIRCLE"); appendLine("8"); appendLine(entity.layer)
                    appendLine("10"); appendLine(entity.center.x.toString())
                    appendLine("20"); appendLine(entity.center.y.toString())
                    appendLine("40"); appendLine(entity.radius.toString())
                }
                is CadEntity.Polyline -> {
                    appendLine("0"); appendLine("LWPOLYLINE"); appendLine("8"); appendLine(entity.layer)
                    appendLine("90"); appendLine(entity.points.size.toString())
                    appendLine("70"); appendLine(if (entity.closed) "1" else "0")
                    entity.points.forEach { point ->
                        appendLine("10"); appendLine(point.x.toString())
                        appendLine("20"); appendLine(point.y.toString())
                    }
                }
            }
        }
        appendLine("0"); appendLine("ENDSEC"); appendLine("0"); appendLine("EOF")
    }
}
