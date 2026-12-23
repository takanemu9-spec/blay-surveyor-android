package com.blay.surveyor.feature.cad

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blay.surveyor.cad.engine.CadViewport
import com.blay.surveyor.cad.io.CadFileAdapter
import com.blay.surveyor.cad.io.DxfAsciiReader
import com.blay.surveyor.cad.io.DxfAsciiWriter
import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadPoint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadWorkspaceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var drawing by remember { mutableStateOf(CadDrawing()) }
    var viewport by remember { mutableStateOf(CadViewport()) }
    var activeTool by remember { mutableStateOf("PAN") }
    var pendingPoint by remember { mutableStateOf<CadPoint?>(null) }
    var message by remember { mutableStateOf("Siap. Buka DXF atau pilih LINE untuk menggambar.") }

    val saveDxf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/dxf")) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { output ->
                    output.write(DxfAsciiWriter.write(drawing).toByteArray(Charsets.UTF_8))
                } ?: error("Tidak dapat menyimpan file.")
                message = "DXF berhasil disimpan."
            } catch (e: Exception) {
                message = "Gagal menyimpan DXF: ${e.message}"
            }
        }
    }

    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                    ?.use { cursor ->
                        if (cursor.moveToFirst()) cursor.getString(0) else null
                    } ?: (uri.lastPathSegment ?: "drawing.dxf")
                val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                    ?: error("File tidak dapat dibaca.")
                if (name.endsWith(".dwg", true)) {
                    val result = CadFileAdapter.importDwg(bytes, name)
                    message = when (result) {
                        is com.blay.surveyor.cad.io.CadImportResult.Unsupported -> result.message
                        is com.blay.surveyor.cad.io.CadImportResult.Success -> {
                            drawing = result.drawing
                            "DWG berhasil dibuka."
                        }
                    }
                } else {
                    val content = bytes.toString(Charsets.UTF_8)
                    drawing = DxfAsciiReader.read(content, name)
                    message = "${drawing.entities.size} objek berhasil dibaca dari DXF."
                    viewport = CadViewport()
                }
            } catch (e: Exception) {
                message = "Gagal membuka file: ${e.message ?: "format tidak dikenali"}"
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("BLAY CAD") },
                navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } },
                actions = {
                    TextButton(onClick = { openFile.launch(arrayOf("*/*")) }) { Text("Buka") }
                }
            )
        },
        bottomBar = {
            Column(Modifier.fillMaxWidth().background(Color(0xFF18232D)).padding(8.dp)) {
                Text(message, color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("PAN", "LINE", "POINT").forEach { tool ->
                        FilterChip(
                            selected = activeTool == tool,
                            onClick = { activeTool = tool; pendingPoint = null },
                            label = { Text(tool) }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = {
                        drawing = drawing.copy(entities = emptyList())
                        pendingPoint = null
                        message = "Gambar baru."
                    }) { Text("Baru") }
                }
            }
        }
    ) { padding ->
        Canvas(
            Modifier.fillMaxSize().padding(padding).background(Color(0xFF101820))
                .pointerInput(activeTool, viewport, drawing) {
                    detectTapGestures { position ->
                        if (activeTool != "PAN") {
                            val world = viewport.screenToWorld(
                                position.x, position.y, size.width.toFloat(), size.height.toFloat()
                            )
                            if (activeTool == "LINE") {
                                val first = pendingPoint
                                if (first == null) {
                                    pendingPoint = world
                                    message = "Titik awal tersimpan. Tap titik akhir."
                                } else {
                                    drawing = drawing.copy(entities = drawing.entities + CadEntity.Line(first, world))
                                    pendingPoint = null
                                    message = "LINE dibuat."
                                }
                            } else {
                                drawing = drawing.copy(entities = drawing.entities + CadEntity.Point(world))
                                message = "Titik ditambahkan."
                            }
                        }
                    }
                }
        ) {
            val gridStep = (40f * viewport.scale.coerceAtLeast(0.15f)).coerceIn(12f, 100f)
            var x = (size.width / 2f + viewport.offsetX) % gridStep
            while (x < size.width) {
                drawLine(Color(0xFF243441), Offset(x, 0f), Offset(x, size.height), 1f)
                x += gridStep
            }
            var y = (size.height / 2f + viewport.offsetY) % gridStep
            while (y < size.height) {
                drawLine(Color(0xFF243441), Offset(0f, y), Offset(size.width, y), 1f)
                y += gridStep
            }
            val origin = Offset(size.width / 2f + viewport.offsetX, size.height / 2f + viewport.offsetY)
            drawLine(Color(0xFF526B7D), Offset(origin.x, 0f), Offset(origin.x, size.height), 2f)
            drawLine(Color(0xFF526B7D), Offset(0f, origin.y), Offset(size.width, origin.y), 2f)

            fun screen(point: CadPoint) = Offset(
                origin.x + point.x.toFloat() * viewport.scale,
                origin.y - point.y.toFloat() * viewport.scale
            )
            drawing.entities.forEach { entity ->
                when (entity) {
                    is CadEntity.Line -> drawLine(Color(0xFFB7F34A), screen(entity.start), screen(entity.end), 2f)
                    is CadEntity.Polyline -> {
                        entity.points.zipWithNext().forEach { (a, b) ->
                            drawLine(Color(0xFFB7F34A), screen(a), screen(b), 2f)
                        }
                        if (entity.closed && entity.points.size > 2)
                            drawLine(Color(0xFFB7F34A), screen(entity.points.last()), screen(entity.points.first()), 2f)
                    }
                    is CadEntity.Point -> drawCircle(Color(0xFFFFC857), 4f, screen(entity.position))
                    is CadEntity.Circle -> drawCircle(Color(0xFFB7F34A), entity.radius.toFloat() * viewport.scale, screen(entity.center), style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                }
            }
            pendingPoint?.let { drawCircle(Color.Red, 6f, screen(it)) }
        }
    }
}
