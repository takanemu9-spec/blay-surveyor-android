package com.blay.surveyor.feature.tools

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.util.Locale
import kotlin.math.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SurveyToolsScreen(module: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var easting by remember { mutableStateOf("500000") }
    var northing by remember { mutableStateOf("9140000") }
    var distance by remember { mutableStateOf("100") }
    var azimuth by remember { mutableStateOf("45") }
    var startX by remember { mutableStateOf("500000") }
    var startY by remember { mutableStateOf("9140000") }
    var backsight by remember { mutableStateOf("100") }
    var foresight by remember { mutableStateOf("1.250") }
    var instrumentHeight by remember { mutableStateOf("1.500") }
    var targetHeight by remember { mutableStateOf("1.800") }
    var station by remember { mutableStateOf("STA 0+000") }
    var radius by remember { mutableStateOf("250") }
    var speed by remember { mutableStateOf("40") }
    var result by remember { mutableStateOf("") }
    var rows by remember { mutableStateOf(listOf<String>()) }
    fun number(s: String) = s.replace(",", ".").toDouble()
    fun fmt(v: Double) = String.format(Locale.US, "%.3f", v)
    Scaffold(topBar = { TopAppBar(title = { Text(module) }, navigationIcon = { TextButton(onClick = onBack) { Text("Kembali") } }) }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                when (module) {
                    "Coordinate Calculator" -> {
                        Text("KALKULATOR KOORDINAT", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(easting,{easting=it},label={Text("Easting / X awal")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(northing,{northing=it},label={Text("Northing / Y awal")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(distance,{distance=it},label={Text("Jarak (m)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(azimuth,{azimuth=it},label={Text("Azimuth (derajat, dari utara)")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={runCatching{val x=number(easting);val y=number(northing);val d=number(distance);val a=Math.toRadians(number(azimuth));"X akhir = ${fmt(x+d*sin(a))}\nY akhir = ${fmt(y+d*cos(a))}\nJarak = ${fmt(d)} m\nAzimuth = ${fmt(number(azimuth))}°"}.onSuccess{result=it}.onFailure{result="Input tidak valid: ${it.message}"}}){Text("Hitung koordinat maju")}
                        OutlinedTextField(startX,{startX=it},label={Text("X titik 1")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(startY,{startY=it},label={Text("Y titik 1")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(backsight,{backsight=it},label={Text("X titik 2 (untuk inversi) / koordinat")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={runCatching{val dx=number(backsight)-number(startX);val dy=number(northing)-number(startY);val d=hypot(dx,dy);var a=Math.toDegrees(atan2(dx,dy));if(a<0)a+=360;"Jarak = ${fmt(d)} m\nAzimuth = ${fmt(a)}°"}.onSuccess{result=it}.onFailure{result="Input tidak valid: ${it.message}"}}){Text("Hitung inversi (X2 dari kolom X titik 2, Y2 dari Northing)")}
                    }
                    "Total Station Data" -> {
                        Text("INPUT DATA TOTAL STATION",style=MaterialTheme.typography.titleMedium)
                        OutlinedTextField(station,{station=it},label={Text("Nama titik")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(easting,{easting=it},label={Text("Easting / X station")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(northing,{northing=it},label={Text("Northing / Y station")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(azimuth,{azimuth=it},label={Text("Azimuth (°)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(distance,{distance=it},label={Text("Horizontal distance (m)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(instrumentHeight,{instrumentHeight=it},label={Text("Instrument height (m)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(targetHeight,{targetHeight=it},label={Text("Prism height (m)")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={runCatching{val x=number(easting);val y=number(northing);val d=number(distance);val a=Math.toRadians(number(azimuth));val xx=x+d*sin(a);val yy=y+d*cos(a);"$station, X=${fmt(xx)}, Y=${fmt(yy)}, HI=${fmt(number(instrumentHeight))}, HT=${fmt(number(targetHeight))}"}.onSuccess{rows=rows+it;result=it}.onFailure{result="Input tidak valid: ${it.message}"}}){Text("Hitung & tambah titik")}
                        Text("Data titik: ${rows.size}")
                        rows.forEach { Text(it,style=MaterialTheme.typography.bodySmall) }
                    }
                    "Traverse & Leveling" -> {
                        Text("HITUNG LEVELING",style=MaterialTheme.typography.titleMedium)
                        OutlinedTextField(easting,{easting=it},label={Text("Elevasi / RL awal")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(backsight,{backsight=it},label={Text("Bacaan backsight (BS)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(foresight,{foresight=it},label={Text("Bacaan foresight (FS)")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={runCatching{val rl=number(easting)+number(backsight)-number(foresight);"RL akhir = ${fmt(rl)} m\nΔH = ${fmt(number(backsight)-number(foresight))} m"}.onSuccess{result=it}.onFailure{result="Input tidak valid: ${it.message}"}}){Text("Hitung RL (HI method)")}
                        Text("TRAVERSE KOORDINAT",style=MaterialTheme.typography.titleMedium)
                        OutlinedTextField(startX,{startX=it},label={Text("X awal")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(startY,{startY=it},label={Text("Y awal")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(distance,{distance=it},label={Text("Jarak")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(azimuth,{azimuth=it},label={Text("Azimuth")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={runCatching{val d=number(distance);val a=Math.toRadians(number(azimuth));"ΔX = ${fmt(d*sin(a))}\nΔY = ${fmt(d*cos(a))}\nX akhir = ${fmt(number(startX)+d*sin(a))}\nY akhir = ${fmt(number(startY)+d*cos(a))}"}.onSuccess{result=it}.onFailure{result="Input tidak valid: ${it.message}"}}){Text("Hitung satu sisi traverse")}
                    }
                    "Road Engineering" -> {
                        Text("GEOMETRI JALAN – KURVA SEDERHANA",style=MaterialTheme.typography.titleMedium)
                        OutlinedTextField(radius,{radius=it},label={Text("Radius (m)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(speed,{speed=it},label={Text("Kecepatan rencana (km/jam)")},modifier=Modifier.fillMaxWidth())
                        OutlinedTextField(azimuth,{azimuth=it},label={Text("Sudut defleksi Δ (derajat)")},modifier=Modifier.fillMaxWidth())
                        Button(onClick={runCatching{val r=number(radius);val v=number(speed);val d=number(azimuth);require(r>0&&v>0&&d>0&&d<180);val rad=Math.toRadians(d);val t=r*tan(rad/2);val l=Math.PI*r*d/180;val e=r*(1/cos(rad/2)-1);val f=v*v/(127*r);"Tangent (T) = ${fmt(t)} m\nPanjang busur (L) = ${fmt(l)} m\nExternal (E) = ${fmt(e)} m\nSuperelevasi teoritis e+f (faktor gesek diabaikan) = ${fmt(f)}"}.onSuccess{result=it}.onFailure{result="Input tidak valid: ${it.message}"}}){Text("Hitung kurva horizontal")}
                    }
                    "Reports" -> {
                        Text("LAPORAN PENGUKURAN",style=MaterialTheme.typography.titleMedium)
                        Text("Kumpulan hasil hitungan sesi ini dapat diekspor sebagai CSV.")
                        Text("Jumlah catatan: ${rows.size}")
                        Button(onClick={val text=rows.joinToString("\n");val intent=Intent(Intent.ACTION_SEND).setType("text/csv").putExtra(Intent.EXTRA_SUBJECT,"BLAY Survey Report").putExtra(Intent.EXTRA_TEXT,"BLAY SURVEYOR REPORT\n"+text);context.startActivity(Intent.createChooser(intent,"Bagikan laporan"))}){Text("Bagikan laporan CSV")}
                    }
                    else -> Text("Modul")
                }
            }
            if (result.isNotBlank()) item { ElevatedCard(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text("HASIL",style=MaterialTheme.typography.titleMedium); Text(result) } } }
            if (module != "Reports" && rows.isNotEmpty()) item { Text("CATATAN SESI",style=MaterialTheme.typography.titleMedium); rows.forEach { Text(it,style=MaterialTheme.typography.bodySmall) } }
            item { OutlinedButton(onClick={result="";rows=emptyList()},modifier=Modifier.fillMaxWidth()){Text("Bersihkan sesi")} }
        }
    }
}
