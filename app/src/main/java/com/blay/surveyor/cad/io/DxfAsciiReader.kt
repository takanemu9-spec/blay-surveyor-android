package com.blay.surveyor.cad.io

import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadLayer
import com.blay.surveyor.cad.model.CadPoint

/**
 * ASCII DXF reader for the surveying entities currently represented by BLAY's CAD model.
 * Unsupported entities are skipped; malformed group-code/value pairs are rejected.
 * Binary DXF and advanced entities are intentionally not claimed as supported.
 */
object DxfAsciiReader {
    fun read(text: String, sourceName: String = "Imported DXF"): CadDrawing {
        val lines = text.replace("\r\n", "\n").replace('\r', '\n')
            .lines().toMutableList()
        while (lines.isNotEmpty() && lines.last().isBlank()) lines.removeAt(lines.lastIndex)
        require(lines.size >= 2) { "File DXF kosong atau tidak valid." }
        require(lines.size % 2 == 0) { "Struktur pasangan group-code DXF tidak lengkap." }

        data class PairCode(val code: Int, val value: String)
        val pairs = lines.chunked(2).map { pair ->
            val code = pair[0].trim().toIntOrNull()
                ?: throw IllegalArgumentException("Invalid DXF group code: ${pair[0]}")
            PairCode(code, pair[1].trim())
        }

        val entities = mutableListOf<CadEntity>()
        var i = 0
        while (i < pairs.size) {
            val p = pairs[i]
            if (p.code == 0 && p.value.equals("SECTION", true) &&
                pairs.getOrNull(i + 1)?.let { it.code == 2 && it.value.equals("ENTITIES", true) } == true
            ) {
                i += 2
                while (i < pairs.size && !(pairs[i].code == 0 && pairs[i].value.equals("ENDSEC", true))) {
                    if (pairs[i].code != 0) {
                        i++
                        continue
                    }
                    val type = pairs[i].value.uppercase()
                    i++
                    val data = mutableListOf<PairCode>()
                    while (i < pairs.size && pairs[i].code != 0) data += pairs[i++]
                    fun value(code: Int) = data.lastOrNull { it.code == code }?.value
                    fun number(code: Int) = value(code)?.toDoubleOrNull()
                    val layer = value(8) ?: "0"
                    when (type) {
                        "LINE" -> {
                            val x1 = number(10); val y1 = number(20)
                            val x2 = number(11); val y2 = number(21)
                            if (x1 != null && y1 != null && x2 != null && y2 != null)
                                entities += CadEntity.Line(CadPoint(x1, y1), CadPoint(x2, y2), layer)
                        }
                        "POINT" -> {
                            val x = number(10); val y = number(20)
                            if (x != null && y != null) entities += CadEntity.Point(CadPoint(x, y), layer)
                        }
                        "CIRCLE" -> {
                            val x = number(10); val y = number(20); val r = number(40)
                            if (x != null && y != null && r != null && r > 0.0)
                                entities += CadEntity.Circle(CadPoint(x, y), r, layer)
                        }
                        "LWPOLYLINE" -> {
                            val xs = data.filter { it.code == 10 }.mapNotNull { it.value.toDoubleOrNull() }
                            val ys = data.filter { it.code == 20 }.mapNotNull { it.value.toDoubleOrNull() }
                            val count = minOf(xs.size, ys.size)
                            if (count >= 2) {
                                val closed = ((number(70) ?: 0.0).toInt() and 1) == 1
                                entities += CadEntity.Polyline(
                                    (0 until count).map { CadPoint(xs[it], ys[it]) }, closed, layer
                                )
                            }
                        }
                    }
                }
            } else {
                i++
            }
        }

        val layers = mutableListOf(CadLayer("0"))
        var layerIndex = 0
        while (layerIndex < pairs.size) {
            if (pairs[layerIndex].code == 0 && pairs[layerIndex].value.equals("LAYER", true)) {
                val data = mutableListOf<PairCode>()
                layerIndex++
                while (layerIndex < pairs.size && pairs[layerIndex].code != 0)
                    data += pairs[layerIndex++]
                val name = data.lastOrNull { it.code == 2 }?.value
                val flags = data.lastOrNull { it.code == 70 }?.value?.toIntOrNull() ?: 0
                if (!name.isNullOrBlank() && layers.none { it.name.equals(name, true) })
                    layers += CadLayer(name, visible = (flags and 1) == 0)
            } else {
                layerIndex++
            }
        }
        return CadDrawing(entities = entities, layers = layers, sourceName = sourceName)
    }
}
