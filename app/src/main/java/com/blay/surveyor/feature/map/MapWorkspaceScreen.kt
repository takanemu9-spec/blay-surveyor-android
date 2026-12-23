package com.blay.surveyor.feature.map

import android.net.Uri
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.dp

private class MapBridge(private val report:(String)->Unit) {
 @JavascriptInterface fun ready(){report("Peta siap. Geser untuk pan, gunakan tombol +/− untuk zoom.")}
 @JavascriptInterface fun failed(message:String){report(message)}
 @JavascriptInterface fun tileStatus(message:String){report(message)}
}
@OptIn(ExperimentalMaterial3Api::class)
@Composable fun MapWorkspaceScreen(onBack:()->Unit){
 val context=LocalContext.current
 var web by remember{mutableStateOf<WebView?>(null)}
 var south by remember{mutableStateOf("-7.80")};var west by remember{mutableStateOf("110.35")}
 var north by remember{mutableStateOf("-7.79")};var east by remember{mutableStateOf("110.36")}
 var status by remember{mutableStateOf("Menyiapkan peta…")}
 var picked by remember{mutableStateOf<Uri?>(null)}
 val picker=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->if(uri!=null){picked=uri;status="Orthophoto dipilih. Isi batas WGS84 lalu pasang overlay."}}
 fun js(s:String){web?.evaluateJavascript(s,null)}
 Scaffold(containerColor=Color(0xFF0D1518),topBar={TopAppBar(title={Text("BLAY MAP ENGINE",color=Color.White)},navigationIcon={TextButton(onClick=onBack){Text("Kembali",color=Color(0xFFB7F34A))}},colors=TopAppBarDefaults.topAppBarColors(containerColor=Color(0xFF17232B)))}){p->
 Column(Modifier.fillMaxSize().padding(p).background(Color(0xFF0D1518)).verticalScroll(rememberScrollState()).padding(12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
 Text("PETA DASAR • OPENSTREETMAP",color=Color.White,style=MaterialTheme.typography.titleMedium)
 AndroidView(factory={ctx->WebView(ctx).apply{
 settings.javaScriptEnabled=true;settings.domStorageEnabled=true;settings.loadsImagesAutomatically=true;settings.blockNetworkImage=false;settings.cacheMode=android.webkit.WebSettings.LOAD_DEFAULT
 setBackgroundColor(android.graphics.Color.rgb(18,28,32));webChromeClient=WebChromeClient();webViewClient=WebViewClient()
 addJavascriptInterface(MapBridge{status=it},"Blay")
 loadDataWithBaseURL("https://localhost/",mapHtml,"text/html","UTF-8",null);web=this
 }},modifier=Modifier.fillMaxWidth().height(390.dp),update={web=it})
 Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){Button(onClick={js("setLayer('street')")},modifier=Modifier.weight(1f)){Text("Street / OSM")};OutlinedButton(onClick={js("setLayer('satellite')")},modifier=Modifier.weight(1f)){Text("Satellite")}}
 Button(onClick={picker.launch(arrayOf("image/jpeg","image/png"))},modifier=Modifier.fillMaxWidth()){Text("Impor Orthophoto (JPG / PNG)")}
 Text(status,color=Color(0xFFB7F34A),style=MaterialTheme.typography.bodySmall)
 Text("BATAS ORTHOPHOTO • WGS84",color=Color.White)
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(south,{south=it},label={Text("South")},modifier=Modifier.weight(1f),singleLine=true);OutlinedTextField(west,{west=it},label={Text("West")},modifier=Modifier.weight(1f),singleLine=true)}
 Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){OutlinedTextField(north,{north=it},label={Text("North")},modifier=Modifier.weight(1f),singleLine=true);OutlinedTextField(east,{east=it},label={Text("East")},modifier=Modifier.weight(1f),singleLine=true)}
 Button(onClick={runCatching{
  val s=south.toDouble();val w=west.toDouble();val n=north.toDouble();val e=east.toDouble()
  require(s<n&&w<e&&s>=-85&&n<=85&&w>=-180&&e<=180){"Koordinat WGS84 tidak valid"}
  val uri=picked?:error("Pilih file orthophoto terlebih dahulu")
  val bytes=context.contentResolver.openInputStream(uri)?.use{it.readBytes()}?:error("File tidak bisa dibaca")
  require(bytes.size<=20*1024*1024){"Ukuran gambar maksimal 20 MB"}
  val mime=context.contentResolver.getType(uri)?: "image/jpeg"
  val encoded=Base64.encodeToString(bytes,Base64.NO_WRAP)
  js("setImageOverlay('data:$mime;base64,$encoded',$s,$w,$n,$e)")
  status="Overlay orthophoto dipasang."
 }.onFailure{status="Gagal memasang overlay: ${it.message}"}},modifier=Modifier.fillMaxWidth()){Text("Pasang orthophoto pada peta")}
 OutlinedButton(onClick={js("clearImageOverlay()");status="Overlay dihapus"},modifier=Modifier.fillMaxWidth()){Text("Hapus overlay")}
 Text("Catatan: basemap memerlukan internet. Satellite memakai layanan Esri. Orthophoto JPG/PNG perlu batas koordinat WGS84; GeoTIFF belum didukung.",color=Color.LightGray,style=MaterialTheme.typography.bodySmall)
 }
 }
}
private val mapHtml="""<!doctype html><html><head><meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no"><style>
*{box-sizing:border-box}html,body,#map{height:100%;width:100%;margin:0;overflow:hidden;background:#18242a}#map{position:relative;touch-action:none}.tile{position:absolute;width:256px;height:256px;max-width:none}.overlay{position:absolute;opacity:.82;pointer-events:none}.controls{position:absolute;z-index:9;right:10px;top:10px;display:grid;gap:5px}.controls button{width:42px;height:42px;border:0;border-radius:7px;background:#f4f4f4;font-size:25px;color:#17232b}.credit{position:absolute;z-index:9;bottom:4px;left:6px;color:white;background:#3339;font:11px sans-serif;padding:3px}
</style></head><body><div id="map"><div class="controls"><button onclick="zoom(1)">+</button><button onclick="zoom(-1)">−</button><button onclick="home()">⌂</button></div><div class="credit" id="credit">© OpenStreetMap</div></div><script>
const root=document.getElementById('map');let lon=110.3695,lat=-7.7956,z=14,layer='street',drag=null,overlay=null,overlayBounds=null;
function project(lon,lat,z){let n=Math.pow(2,z);let x=(lon+180)/360*n*256;let r=lat*Math.PI/180;let y=(1-Math.log(Math.tan(r)+1/Math.cos(r))/Math.PI)/2*n*256;return [x,y]}
function unproject(x,y,z){let n=Math.pow(2,z),lon=x/(256*n)*360-180,lat=Math.atan(Math.sinh(Math.PI*(1-2*y/(256*n))))*180/Math.PI;return [lon,lat]}
function render(){root.querySelectorAll('.tile,.overlay').forEach(e=>e.remove());let w=root.clientWidth,h=root.clientHeight,c=project(lon,lat,z),sx=c[0]-w/2,sy=c[1]-h/2,tx=Math.floor(sx/256),ty=Math.floor(sy/256),nx=Math.ceil(w/256)+2,ny=Math.ceil(h/256)+2,n=Math.pow(2,z);
for(let iy=0;iy<ny;iy++)for(let ix=0;ix<nx;ix++){let xx=tx+ix,yy=ty+iy;if(yy<0||yy>=n)continue;let img=document.createElement('img');img.className='tile';img.draggable=false;img.onerror=()=>{if(window.Blay)Blay.tileStatus('Tile peta gagal dimuat. Periksa internet atau layanan peta.');};img.src=layer==='satellite'?'https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/'+z+'/'+yy+'/'+((xx%n+n)%n):'https://'+['a','b','c'][(xx+yy)%3]+'.tile.openstreetmap.org/'+z+'/'+((xx%n+n)%n)+'/'+yy+'.png';img.style.left=(xx*256-sx)+'px';img.style.top=(yy*256-sy)+'px';root.appendChild(img)}
if(overlay){let a=project(overlayBounds.w,overlayBounds.n,z),b=project(overlayBounds.e,overlayBounds.s,z),im=document.createElement('img');im.className='overlay';im.src=overlay;im.style.left=(a[0]-sx)+'px';im.style.top=(a[1]-sy)+'px';im.style.width=(b[0]-a[0])+'px';im.style.height=(b[1]-a[1])+'px';root.appendChild(im)}
document.getElementById('credit').textContent=layer==='satellite'?'Imagery © Esri':'© OpenStreetMap contributors'}
function setLayer(v){layer=v;render();document.getElementById('credit').textContent=v==='satellite'?'Imagery © Esri':'© OpenStreetMap contributors'}
function zoom(d){z=Math.max(2,Math.min(19,z+d));render()}
function home(){lon=110.3695;lat=-7.7956;z=14;render()}
function setImageOverlay(url,s,w,n,e){overlay=url;overlayBounds={s:s,w:w,n:n,e:e};render()}
function clearImageOverlay(){overlay=null;overlayBounds=null;render()}
root.addEventListener('pointerdown',e=>{if(e.target.closest('button'))return;drag={x:e.clientX,y:e.clientY,c:project(lon,lat,z)};root.setPointerCapture(e.pointerId)});
root.addEventListener('pointermove',e=>{if(!drag)return;let c=unproject(drag.c[0]-(e.clientX-drag.x),drag.c[1]-(e.clientY-drag.y),z);lon=c[0];lat=c[1];render()});
root.addEventListener('pointerup',()=>drag=null);root.addEventListener('pointercancel',()=>drag=null);
root.addEventListener('wheel',e=>{e.preventDefault();zoom(e.deltaY<0?1:-1)},{passive:false});
window.addEventListener('resize',render);render();if(window.Blay)Blay.ready();
</script></body></html>"""
