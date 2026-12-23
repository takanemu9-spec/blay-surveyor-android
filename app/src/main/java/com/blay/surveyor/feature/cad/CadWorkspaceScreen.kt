package com.blay.surveyor.feature.cad

import android.content.Intent
import android.graphics.BitmapFactory
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.blay.surveyor.cad.engine.CadViewport
import com.blay.surveyor.cad.io.CadFileAdapter
import com.blay.surveyor.cad.io.DxfAsciiReader
import com.blay.surveyor.cad.io.DxfAsciiWriter
import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadPoint
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadWorkspaceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var drawing by remember { mutableStateOf(CadDrawing()) }
    var viewport by remember { mutableStateOf(CadViewport()) }
    var activeTool by remember { mutableStateOf("PAN") }
    var pendingPoint by remember { mutableStateOf<CadPoint?>(null) }
    var referenceImage by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var message by remember { mutableStateOf("Geser untuk PAN • Cubit untuk zoom • Pilih LINE untuk menggambar") }

    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/dxf")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.use { it.write(DxfAsciiWriter.write(drawing).toByteArray()) }
                ?: error("Tidak dapat menyimpan file")
        }.onSuccess { message = "DXF berhasil disimpan" }.onFailure { message = "Gagal simpan: ${it.message}" }
    }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else "drawing.dxf" } ?: "drawing.dxf"
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: error("File tidak dapat dibaca")
            if (name.endsWith(".dwg", true)) {
                val result = CadFileAdapter.importDwg(bytes, name)
                if (result is com.blay.surveyor.cad.io.CadImportResult.Unsupported) error(result.message)
            }
            DxfAsciiReader.read(bytes.toString(Charsets.UTF_8), name)
        }.onSuccess { drawing = it; viewport = CadViewport(); message = "${it.entities.size} objek dimuat" }
            .onFailure { message = "Gagal membuka file: ${it.message}" }
    }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: error("Gambar tidak dapat dibaca")
        }.onSuccess { referenceImage = it; message = "Gambar referensi berhasil dimuat sebagai latar" }
            .onFailure { message = "Gagal impor gambar: ${it.message}" }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("BLAY CAD") }, navigationIcon = {
                TextButton(onClick = onBack) { Text("Kembali") }
            }, actions = {
                IconButton(onClick = { open.launch(arrayOf("*/*")) }) { Icon(Icons.Default.OpenInBrowser, "Buka DXF") }
                IconButton(onClick = { imagePicker.launch(arrayOf("image/jpeg", "image/png")) }) { Icon(Icons.Default.Image, "Impor gambar") }
                IconButton(onClick = { save.launch("blay-drawing.dxf") }) { Icon(Icons.Default.Save, "Simpan DXF") }
            })
        },
        bottomBar = {
            Surface(color = Color(0xFF18232D)) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(8.dp)) {
                    Text(message, color = Color.LightGray, style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item { listOf("PAN", "LINE", "POINT").forEach { t ->
                            FilterChip(selected = activeTool == t, onClick = { activeTool = t; pendingPoint = null }, label = { Text(t) })
                        } }
                        item { IconButton(onClick = { viewport = viewport.zoom(1.25f) }) { Icon(Icons.Default.ZoomIn, "Zoom in", tint = Color.White) } }
                        item { IconButton(onClick = { viewport = viewport.zoom(0.8f) }) { Icon(Icons.Default.ZoomOut, "Zoom out", tint = Color.White) } }
                        item { TextButton(onClick = { viewport = CadViewport() }) { Text("Reset view") } }
                        item { TextButton(onClick = { drawing = CadDrawing(); pendingPoint = null; referenceImage = null; message = "Gambar baru" }) { Text("Baru") } }
                    }
                }
            }
        }
    ) { padding ->
        Canvas(
            Modifier.fillMaxSize().padding(padding).background(Color(0xFF101820))
                .pointerInput(activeTool, viewport, drawing) {
                    detectTapGestures { p ->
                        if (activeTool != "PAN") {
                            val w = viewport.screenToWorld(p.x, p.y, size.width.toFloat(), size.height.toFloat())
                            if (activeTool == "LINE") {
                                val first = pendingPoint
                                if (first == null) { pendingPoint = w; message = "Titik awal tersimpan, tap titik akhir" }
                                else { drawing = drawing.copy(entities = drawing.entities + CadEntity.Line(first, w)); pendingPoint = null; message = "LINE dibuat" }
                            } else { drawing = drawing.copy(entities = drawing.entities + CadEntity.Point(w)); message = "POINT dibuat" }
                        }
                    }
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        viewport = viewport.pan(pan.x, pan.y).zoom(zoom)
                    }
                }
        ) {
            referenceImage?.let { bmp ->
                drawImage(bmp.asImageBitmap(), dstOffset = IntOffset.Zero,
                    dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()), alpha = 0.4f)
            }
            val step = (40f * viewport.scale.coerceAtLeast(0.15f)).coerceIn(12f, 100f)
            var x = (size.width / 2f + viewport.offsetX) % step
            while (x < size.width) { drawLine(Color(0xFF243441), Offset(x, 0f), Offset(x, size.height)); x += step }
            var y = (size.height / 2f + viewport.offsetY) % step
            while (y < size.height) { drawLine(Color(0xFF243441), Offset(0f, y), Offset(size.width, y)); y += step }
            val origin = Offset(size.width / 2f + viewport.offsetX, size.height / 2f + viewport.offsetY)
            fun screen(p: CadPoint) = Offset(origin.x + p.x.toFloat() * viewport.scale, origin.y - p.y.toFloat() * viewport.scale)
            drawing.entities.forEach { e ->
                when (e) {
                    is CadEntity.Line -> drawLine(Color(0xFFB7F34A), screen(e.start), screen(e.end), 2.5f)
                    is CadEntity.Polyline -> {
                        e.points.zipWithNext().forEach { (a,b) -> drawLine(Color(0xFFB7F34A), screen(a), screen(b), 2.5f) }
                        if (e.closed && e.points.size > 2) drawLine(Color(0xFFB7F34A), screen(e.points.last()), screen(e.points.first()), 2.5f)
                    }
                    is CadEntity.Point -> drawCircle(Color(0xFFFFC857), 5f, screen(e.position))
                    is CadEntity.Circle -> drawCircle(Color(0xFFB7F34A), (e.radius.toFloat() * viewport.scale).coerceAtLeast(1f), screen(e.center), style = Stroke(2f))
                }
            }
            pendingPoint?.let { drawCircle(Color.Red, 7f, screen(it)) }
        }
    }
}
