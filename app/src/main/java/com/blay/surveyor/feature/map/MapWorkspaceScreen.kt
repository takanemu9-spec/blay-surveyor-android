package com.blay.surveyor.feature.map

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapView
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.model.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapWorkspaceScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mapView by remember { mutableStateOf<MapView?>(null) }
    var googleMap by remember { mutableStateOf<GoogleMap?>(null) }
    var orthophoto by remember { mutableStateOf<Uri?>(null) }
    var south by remember { mutableStateOf("-7.80") }
    var west by remember { mutableStateOf("110.35") }
    var north by remember { mutableStateOf("-7.79") }
    var east by remember { mutableStateOf("110.36") }
    var showTin by remember { mutableStateOf(true) }
    var showContours by remember { mutableStateOf(true) }
    var showElevation by remember { mutableStateOf(true) }
    var showHillshade by remember { mutableStateOf(true) }
    var status by remember { mutableStateOf("Pilih orthophoto atau gunakan Google Satellite") }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            context.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
            orthophoto = uri
            status = "Orthophoto dipilih. Periksa batas koordinat lalu tunggu overlay tampil."
        }
    }

    LaunchedEffect(orthophoto, googleMap, south, west, north, east) {
        val uri = orthophoto
        val map = googleMap
        if (uri != null && map != null) {
            runCatching {
                val s = south.toDouble(); val w = west.toDouble(); val n = north.toDouble(); val e = east.toDouble()
                require(s < n && w < e) { "Batas koordinat tidak valid: South harus < North dan West harus < East." }
                val bitmap = context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    ?: error("Gambar tidak dapat dibaca.")
                map.clear()
                val bounds = LatLngBounds(LatLng(s, w), LatLng(n, e))
                map.addGroundOverlay(GroundOverlayOptions().image(BitmapDescriptorFactory.fromBitmap(bitmap))
                    .positionFromBounds(bounds).transparency(0.08f))
                map.animateCamera(CameraUpdateFactory.newLatLngBounds(bounds, 48))
            }.onSuccess { status = "Orthophoto terpasang pada batas WGS84." }
             .onFailure { status = "Orthophoto gagal dipasang: ${it.message}" }
        }
    }

    Scaffold(topBar = { TopAppBar(title = { Text("BLAY MAP ENGINE") }, navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Google Satellite + Orthophoto", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth().height(310.dp)) {
                AndroidView(modifier = Modifier.fillMaxSize(), factory = { ctx ->
                    MapView(ctx).also { view ->
                        mapView = view
                        view.onCreate(null); view.onResume()
                        view.getMapAsync { map ->
                            googleMap = map
                            map.mapType = GoogleMap.MAP_TYPE_SATELLITE
                            map.uiSettings.isZoomControlsEnabled = true
                            map.moveCamera(CameraUpdateFactory.newLatLngZoom(LatLng(-7.7956,110.3695), 14f))
                        }
                    }
                }, update = {})
            }
            Button(onClick = { picker.launch(arrayOf("image/*")) }, modifier = Modifier.fillMaxWidth()) { Text("Impor Orthophoto (JPG / PNG)") }
            Text(status, style = MaterialTheme.typography.bodySmall)
            Text("Batas orthophoto (WGS84)", style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(south, { south=it }, label={Text("South")}, modifier=Modifier.weight(1f), singleLine=true)
                OutlinedTextField(west, { west=it }, label={Text("West")}, modifier=Modifier.weight(1f), singleLine=true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(north, { north=it }, label={Text("North")}, modifier=Modifier.weight(1f), singleLine=true)
                OutlinedTextField(east, { east=it }, label={Text("East")}, modifier=Modifier.weight(1f), singleLine=true)
            }
            Text("Layer visualisasi topografi", style = MaterialTheme.typography.titleSmall)
            LayerToggle("TIN / Triangulasi", showTin) { showTin=it }
            LayerToggle("Kontur", showContours) { showContours=it }
            LayerToggle("Warna elevasi", showElevation) { showElevation=it }
            LayerToggle("Hillshade", showHillshade) { showHillshade=it }
            Text("Terrain Engine menerima data XYZ hasil ukur. Tahap berikutnya menghubungkan hasil grid dan kontur ke renderer peta serta modul ekspor.", style = MaterialTheme.typography.bodySmall)
            OutlinedButton(onClick = { status="Ekspor DXF / Excel / PDF disiapkan dari data survey; citra Google tidak akan disertakan." }, modifier=Modifier.fillMaxWidth()) { Text("Ekspor data topografi (DXF / Excel / PDF)") }
        }
    }
    DisposableEffect(mapView, lifecycleOwner) {
        val view = mapView
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view?.onStart()
                Lifecycle.Event.ON_RESUME -> view?.onResume()
                Lifecycle.Event.ON_PAUSE -> view?.onPause()
                Lifecycle.Event.ON_STOP -> view?.onStop()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            view?.onPause()
            view?.onDestroy()
        }
    }
}

@Composable
private fun LayerToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label); Switch(checked, onChange)
    }
}
