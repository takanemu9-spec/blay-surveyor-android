package com.blay.surveyor.feature.map

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp

private class BlayMapBridge(private val view: WebView, private val onStatus: (String)->Unit) {
    @JavascriptInterface fun ready() { onStatus("OpenStreetMap siap. Pilih layer dasar atau impor orthophoto.") }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MapWorkspaceScreen(onBack: () -> Unit) {
    val context= LocalContext.current
    var web by remember { mutableStateOf<WebView?>(null) }
    var south by remember { mutableStateOf("-7.80") }; var west by remember { mutableStateOf("110.35") }
    var north by remember { mutableStateOf("-7.79") }; var east by remember { mutableStateOf("110.36") }
    var status by remember { mutableStateOf("Memuat OpenStreetMap…") }
    var base by remember { mutableStateOf("osm") }
    var selected by remember { mutableStateOf<Uri?>(null) }
    val picker= rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
        if(uri!=null){selected=uri;status="Orthophoto dipilih. Tekan Pasang overlay setelah batas koordinat benar."}
    }
    fun js(script:String){web?.evaluateJavascript(script,null)}
    Scaffold(topBar={TopAppBar(title={Text("BLAY MAP ENGINE")},navigationIcon={TextButton(onClick=onBack){Text("Kembali")}})}){padding->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            Text("OpenStreetMap • Satellite opsional",style=MaterialTheme.typography.titleMedium)
            AndroidView(modifier=Modifier.fillMaxWidth().height(360.dp),factory={ctx->
                WebView(ctx).apply{
                    settings.javaScriptEnabled=true;settings.domStorageEnabled=true
                    webChromeClient=WebChromeClient();webViewClient=WebViewClient()
                    addJavascriptInterface(BlayMapBridge(this){status=it},"Blay")
                    loadDataWithBaseURL("https://localhost/",html,"text/html","UTF-8",null)
                    web=this
                }
            },update={web=it})
            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){
                Button(onClick={base="osm";js("setBase('osm')")},modifier=Modifier.weight(1f)){Text("Street / OSM")}
                OutlinedButton(onClick={base="sat";js("setBase('sat')")},modifier=Modifier.weight(1f)){Text("Satellite")}
            }
            Button(onClick={picker.launch(arrayOf("image/*"))},modifier=Modifier.fillMaxWidth()){Text("Impor Orthophoto (JPG / PNG)")}
            Text(status,style=MaterialTheme.typography.bodySmall)
            Text("Batas citra WGS84",style=MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(south,{south=it},label={Text("South")},modifier=Modifier.weight(1f),singleLine=true);OutlinedTextField(west,{west=it},label={Text("West")},modifier=Modifier.weight(1f),singleLine=true)}
            Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(north,{north=it},label={Text("North")},modifier=Modifier.weight(1f),singleLine=true);OutlinedTextField(east,{east=it},label={Text("East")},modifier=Modifier.weight(1f),singleLine=true)}
            Button(onClick={
                runCatching{
                    val s=south.toDouble();val w=west.toDouble();val n=north.toDouble();val e=east.toDouble()
                    require(s<n&&w<e){"Batas koordinat tidak valid"}
                    val uri=selected?:error("Pilih file orthophoto dahulu")
                    val bytes=context.contentResolver.openInputStream(uri)?.use{it.readBytes()}?:error("File tidak terbaca")
                    val mime=context.contentResolver.getType(uri)?: "image/jpeg"
                    val encoded=Base64.encodeToString(bytes,Base64.NO_WRAP)
                    js("addOverlay('data:$mime;base64,$encoded',$s,$w,$n,$e)")
                    status="Overlay orthophoto dikirim ke peta."
                }.onFailure{status="Gagal: ${it.message}"}
            },modifier=Modifier.fillMaxWidth()){Text("Pasang orthophoto pada peta")}
            OutlinedButton(onClick={js("clearOverlay()");status="Overlay dihapus"},modifier=Modifier.fillMaxWidth()){Text("Hapus overlay")}
            Text("Catatan: basemap OSM memerlukan koneksi internet. Overlay JPG/PNG memakai batas koordinat WGS84 yang diinput. Untuk GeoTIFF/CRS lain dibutuhkan reproyeksi khusus.")
        }
    }
}
private val html="""<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"><link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css"><style>html,body,#map{height:100%;margin:0;background:#e9e5dc}</style><script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script></head><body><div id="map"></div><script>
var map=L.map('map').setView([-7.7956,110.3695],14),layer,overlay;
function setBase(b){if(layer)map.removeLayer(layer);layer=b==='sat'?L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}',{maxZoom:19,attribution:'Tiles © Esri'}):L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'© OpenStreetMap contributors'});layer.addTo(map)}
function addOverlay(url,s,w,n,e){if(overlay)map.removeLayer(overlay);overlay=L.imageOverlay(url,[[s,w],[n,e]],{opacity:.85}).addTo(map);map.fitBounds([[s,w],[n,e]])}
function clearOverlay(){if(overlay)map.removeLayer(overlay);overlay=null}
setBase('osm');if(window.Blay)Blay.ready();
</script></body></html>"""
