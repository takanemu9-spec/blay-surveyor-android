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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.blay.surveyor.cad.engine.CadViewport
import com.blay.surveyor.cad.engine.CadCommand
import com.blay.surveyor.cad.engine.CadCommandParseResult
import com.blay.surveyor.cad.engine.CadCommandParser
import com.blay.surveyor.cad.engine.CadEditEngine
import com.blay.surveyor.cad.engine.CadSnapEngine
import com.blay.surveyor.cad.engine.CadSnapResult
import com.blay.surveyor.cad.io.CadFileAdapter
import com.blay.surveyor.cad.io.DxfAsciiReader
import com.blay.surveyor.cad.io.DxfAsciiWriter
import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadPoint
import kotlin.math.roundToInt

private val bg=Color(0xFF080D11)
private val green=Color(0xFFB7F34A)

private fun cxSafe(value:Float, fallback:Float)=if(value>0f)value else fallback/2f
private fun fitCadViewport(drawing:CadDrawing,width:Float,height:Float,current:CadViewport):CadViewport {
 val visible=drawing.entities.filter{e->drawing.layers.firstOrNull{it.name==e.layer}?.visible!=false}
 if(visible.isEmpty()||width<=0f||height<=0f)return CadViewport()
 var minX=Double.POSITIVE_INFINITY;var minY=Double.POSITIVE_INFINITY;var maxX=Double.NEGATIVE_INFINITY;var maxY=Double.NEGATIVE_INFINITY
 fun add(p:CadPoint,r:Double=0.0){minX=minOf(minX,p.x-r);maxX=maxOf(maxX,p.x+r);minY=minOf(minY,p.y-r);maxY=maxOf(maxY,p.y+r)}
 visible.forEach{e->when(e){is CadEntity.Point->add(e.position);is CadEntity.Line->{add(e.start);add(e.end)};is CadEntity.Circle->add(e.center,e.radius);is CadEntity.Polyline->e.points.forEach{add(it)}}}
 if(!minX.isFinite()||!minY.isFinite())return CadViewport()
 val spanX=(maxX-minX).coerceAtLeast(1e-6);val spanY=(maxY-minY).coerceAtLeast(1e-6)
 val scale=minOf((width*.88/spanX).toFloat(),(height*.82/spanY).toFloat()).coerceIn(.0001f,100000f)
 val centerX=(minX+maxX)/2.0;val centerY=(minY+maxY)/2.0
 return CadViewport(scale,-centerX.toFloat()*scale,centerY.toFloat()*scale)
}
private fun segmentDistance(px:Float,py:Float,ax:Float,ay:Float,bx:Float,by:Float):Float {
 val dx=bx-ax;val dy=by-ay;val length=dx*dx+dy*dy
 val t=if(length<=0f)0f else (((px-ax)*dx+(py-ay)*dy)/length).coerceIn(0f,1f)
 return kotlin.math.hypot(px-(ax+t*dx),py-(ay+t*dy))
}
private fun hitTestCad(point:Offset,drawing:CadDrawing,viewport:CadViewport,width:Float,height:Float):Int {
 fun screen(p:CadPoint)=Offset(width/2f+viewport.offsetX+p.x.toFloat()*viewport.scale,height/2f+viewport.offsetY-p.y.toFloat()*viewport.scale)
 fun dist(a:CadPoint,b:CadPoint)=segmentDistance(point.x,point.y,screen(a).x,screen(a).y,screen(b).x,screen(b).y)
 var best=-1;var bestDistance=18f
 drawing.entities.forEachIndexed{index,e->
  if(drawing.layers.firstOrNull{it.name==e.layer}?.visible==false)return@forEachIndexed
  val d=when(e){
   is CadEntity.Point->{val p=screen(e.position);kotlin.math.hypot(point.x-p.x,point.y-p.y)}
   is CadEntity.Line->dist(e.start,e.end)
   is CadEntity.Circle->{val p=screen(e.center);kotlin.math.abs(kotlin.math.hypot(point.x-p.x,point.y-p.y)-e.radius.toFloat()*viewport.scale)}
   is CadEntity.Polyline->{if(e.points.size<2)Float.POSITIVE_INFINITY else {var value=Float.POSITIVE_INFINITY;e.points.zipWithNext().forEach{(a,b)->value=minOf(value,dist(a,b))};if(e.closed&&e.points.size>2)value=minOf(value,dist(e.points.last(),e.points.first()));value}}
  }
  if(d<bestDistance){bestDistance=d;best=index}
 }
 return best
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable fun CadWorkspaceScreen(onBack:()->Unit){
 val context=LocalContext.current
 var drawing by remember{mutableStateOf(CadDrawing())}
 var viewport by remember{mutableStateOf(CadViewport())}
 var tool by remember{mutableStateOf("PAN")}
 var pending by remember{mutableStateOf<CadPoint?>(null)}
 var mirrorAxisStart by remember{mutableStateOf<CadPoint?>(null)}
 var polylinePoints by remember{mutableStateOf<List<CadPoint>>(emptyList())}
 var measureStart by remember{mutableStateOf<CadPoint?>(null)}
 var undoStack by remember{mutableStateOf<List<CadDrawing>>(emptyList())}
 var redoStack by remember{mutableStateOf<List<CadDrawing>>(emptyList())}
 var layerDialog by remember{mutableStateOf(false)}
 var newLayerName by remember{mutableStateOf("")}
 var activeLayer by remember{mutableStateOf("0")}
 var image by remember{mutableStateOf<android.graphics.Bitmap?>(null)}
 var message by remember{mutableStateOf("Command: READY • tap tool to start")}
 var cursor by remember{mutableStateOf(Offset.Zero)}
 var commandOpen by remember{mutableStateOf(false)}
 var command by remember{mutableStateOf("")}
 var coordinateDialog by remember{mutableStateOf(false)}
 var coordinateText by remember{mutableStateOf("")}
 var snapEnabled by remember{mutableStateOf(true)}
 var activeSnap by remember{mutableStateOf<CadSnapResult?>(null)}
 var selectedIndex by remember{mutableIntStateOf(-1)}
 var modifyDialog by remember{mutableStateOf(false)}
 var modifyValue by remember{mutableStateOf("1")}
 var modifyY by remember{mutableStateOf("0")}
 var canvasWidth by remember{mutableIntStateOf(0)}
 var canvasHeight by remember{mutableIntStateOf(0)}
 val save=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/dxf")){uri->
  if(uri!=null)runCatching{context.contentResolver.openOutputStream(uri)?.use{it.write(DxfAsciiWriter.write(drawing).toByteArray())}?:error("File tidak dapat disimpan")}.onSuccess{message="DXF saved"}.onFailure{message="Save error: "+it.message}
 }
 val open=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)runCatching{
   val name=context.contentResolver.query(uri,arrayOf(OpenableColumns.DISPLAY_NAME),null,null,null)?.use{c->if(c.moveToFirst())c.getString(0) else "drawing.dxf"}?:"drawing.dxf"
   val bytes=context.contentResolver.openInputStream(uri)?.use{it.readBytes()}?:error("File tidak terbaca")
   if(name.endsWith(".dwg",true)){val r=CadFileAdapter.importDwg(bytes,name);if(r is com.blay.surveyor.cad.io.CadImportResult.Unsupported)error(r.message);else (r as com.blay.surveyor.cad.io.CadImportResult.Success).drawing}
   else {require(name.endsWith(".dxf",true)){"Format belum didukung. Saat ini BLAY CAD hanya membaca DXF ASCII; DWG native belum tersedia."};DxfAsciiReader.read(bytes.toString(Charsets.UTF_8),name)}
  }.onSuccess{drawing=it;viewport=CadViewport();message=it.entities.size.toString()+" entities loaded"}.onFailure{message="Open error: "+it.message}
 }
 val pickImage=rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()){uri->
  if(uri!=null)runCatching{
   context.contentResolver.takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION)
   context.contentResolver.openInputStream(uri)?.use{BitmapFactory.decodeStream(it)}?:error("Image unreadable")
  }.onSuccess{image=it;message="Image underlay loaded"}.onFailure{message="Image import error: "+it.message}
 }
 Scaffold(containerColor=bg,topBar={TopAppBar(title={Column{Text("BLAY CAD");Text("MODEL SPACE • DXF",style=MaterialTheme.typography.labelSmall,color=green)}},
 navigationIcon={IconButton(onClick=onBack){Icon(Icons.Default.Close,"Back",tint=green)}},
 actions={
  IconButton(onClick={save.launch("blay-drawing.dxf")}){Icon(Icons.Default.Save,"Save DXF")}
  IconButton(onClick={open.launch(arrayOf("*/*"))}){Icon(Icons.Default.FolderOpen,"Open DXF")}
  IconButton(onClick={pickImage.launch(arrayOf("image/jpeg","image/png"))}){Icon(Icons.Default.Image,"Import image")}
  IconButton(onClick={commandOpen=true}){Icon(Icons.Default.Edit,"Command")}
 })},
 bottomBar={Surface(color=Color(0xFF17232B)){Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(6.dp)){
  Text(message,color=green,style=MaterialTheme.typography.labelSmall,maxLines=1)
  LazyRow(horizontalArrangement=Arrangement.spacedBy(5.dp)){
   items(listOf("PAN","SELECT","LINE","POLYLINE","RECT","POINT","CIRCLE","MEASURE","ERASE","MOVE","COPY","ROTATE","SCALE","MIRROR","OFFSET")){t->FilterChip(selected=tool==t,onClick={tool=t;pending=null;measureStart=null;if(t!="POLYLINE")polylinePoints=emptyList();message="Tool: "+t},label={Text(t)})}
  }
  Row(verticalAlignment=Alignment.CenterVertically){ Text("Layer: "+activeLayer,color=green,style=MaterialTheme.typography.labelSmall); TextButton(onClick={layerDialog=true}){Text("LAYERS")}; TextButton(onClick={if(undoStack.isNotEmpty()){drawing=undoStack.last();undoStack=undoStack.dropLast(1);message="Undo complete"}else message="Nothing to undo"}){Text("UNDO")} }
  if(tool=="POLYLINE" && polylinePoints.isNotEmpty()){
   TextButton(onClick={if(polylinePoints.size>=2){undoStack=undoStack+drawing;drawing=drawing.copy(entities=drawing.entities+CadEntity.Polyline(polylinePoints,false,activeLayer));message="Polyline created"}else message="Polyline needs at least 2 points";polylinePoints=emptyList()}){Text("FINISH POLYLINE",color=green)}
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceEvenly,verticalAlignment=Alignment.CenterVertically){
   IconButton(onClick={viewport=viewport.zoom(1.25f)}){Icon(Icons.Default.ZoomIn,"Zoom in",tint=Color.White)}
   IconButton(onClick={viewport=viewport.zoom(.8f)}){Icon(Icons.Default.ZoomOut,"Zoom out",tint=Color.White)}
   IconButton(onClick={viewport=fitCadViewport(drawing,canvasWidth.toFloat(),canvasHeight.toFloat(),viewport)}){Icon(Icons.Default.CenterFocusStrong,"Zoom extents",tint=Color.White)}
   IconButton(onClick={drawing=CadDrawing();pending=null;image=null;message="New drawing"}){Icon(Icons.Default.NoteAdd,"New",tint=Color.White)}
  }
 }}}
 ){padding->
 Box(Modifier.fillMaxSize().padding(padding).background(bg)){
  Canvas(Modifier.fillMaxSize().onSizeChanged{canvasWidth=it.width;canvasHeight=it.height}
   .pointerInput(tool,viewport,drawing,snapEnabled,pending){detectTapGestures{p->
    cursor=p
    val raw=viewport.screenToWorld(p.x,p.y,size.width.toFloat(),size.height.toFloat())
    val snap=if(snapEnabled) CadSnapEngine.snap(raw,drawing,viewport.scale.toDouble(),18.0,pending) else null
    activeSnap=snap
    val w=snap?.point ?: raw
    when(tool){
     "LINE"->{val a=pending;if(a==null){pending=w;message="LINE: pick endpoint"}else{undoStack=undoStack+drawing;drawing=drawing.copy(entities=drawing.entities+CadEntity.Line(a,w,activeLayer));pending=null;message="LINE created"}}
     "POINT"->{undoStack=undoStack+drawing;drawing=drawing.copy(entities=drawing.entities+CadEntity.Point(w,activeLayer));message="POINT created"}
     "POLYLINE"->{polylinePoints=polylinePoints+w;message="POLYLINE vertices: "+polylinePoints.size}
     "RECT"->{val a=pending;if(a==null){pending=w;message="RECT: pick opposite corner"}else{val pts=listOf(a,CadPoint(w.x,a.y),w,CadPoint(a.x,w.y));undoStack=undoStack+drawing;drawing=drawing.copy(entities=drawing.entities+CadEntity.Polyline(pts,true,activeLayer));pending=null;message="Rectangle created"}}
     "MEASURE"->{val a=measureStart;if(a==null){measureStart=w;message="MEASURE: pick second point"}else{val d=kotlin.math.hypot(w.x-a.x,w.y-a.y);message="DISTANCE: "+d+" drawing units";measureStart=null}}
     "SELECT"->{selectedIndex=hitTestCad(p,drawing,viewport,size.width.toFloat(),size.height.toFloat());message=if(selectedIndex<0)"No object within selection tolerance" else "Selected object #"+(selectedIndex+1)}
     "MOVE","COPY","ROTATE","SCALE","OFFSET"->{if(drawing.entities.getOrNull(selectedIndex)==null)message="Pilih objek dulu dengan SELECT" else {modifyValue="1";modifyY="0";modifyDialog=true}}
     "MIRROR"->{
      if(drawing.entities.getOrNull(selectedIndex)==null) message="Pilih objek dulu dengan SELECT"
      else {
       val axisStart=mirrorAxisStart
       if(axisStart==null){mirrorAxisStart=w;message="MIRROR: pick second axis point"}
       else runCatching{CadEditEngine.mirror(drawing,setOf(selectedIndex),axisStart,w)}
        .onSuccess{result->undoStack=undoStack+drawing;drawing=result.drawing;mirrorAxisStart=null;message="MIRROR applied"}
        .onFailure{message=it.message?:"Mirror failed";mirrorAxisStart=null}
      }
     }
     "CIRCLE"->{val a=pending;if(a==null){pending=w;message="CIRCLE: pick radius"}else{val r=kotlin.math.hypot(w.x-a.x,w.y-a.y);undoStack=undoStack+drawing;drawing=drawing.copy(entities=drawing.entities+CadEntity.Circle(a,r,activeLayer));pending=null;message="CIRCLE created"}}
     "ERASE"->{val i=drawing.entities.indexOfLast{e->val q=when(e){is CadEntity.Point->e.position;is CadEntity.Line->e.start;is CadEntity.Circle->e.center;is CadEntity.Polyline->e.points.firstOrNull()?:CadPoint(1e99,1e99)};kotlin.math.hypot(q.x-w.x,q.y-w.y)<10.0/viewport.scale};if(i>=0){undoStack=undoStack+drawing;drawing=drawing.copy(entities=drawing.entities.toMutableList().also{it.removeAt(i)})};message=if(i>=0)"Object erased" else "No object near cursor"}
     else->message="Drag to pan • pinch to zoom"
    }
   }}
   .pointerInput(tool,viewport,drawing,snapEnabled,pending){
    awaitPointerEventScope {
     while(true) {
      val event=awaitPointerEvent()
      val change=event.changes.firstOrNull()
      if(change?.pressed==true) {
       cursor=change.position
       val raw=viewport.screenToWorld(change.position.x,change.position.y,size.width.toFloat(),size.height.toFloat())
       activeSnap=if(snapEnabled) CadSnapEngine.snap(raw,drawing,viewport.scale.toDouble(),18.0,pending) else null
      }
     }
    }
   }
   .pointerInput(Unit){detectTransformGestures{centroid,pan,zoom,_->cursor=centroid;viewport=viewport.pan(pan.x,pan.y).zoom(zoom)}}
  ){
   image?.let{bmp->val im=bmp.asImageBitmap();val ratio=minOf(size.width/im.width,size.height/im.height);val w=(im.width*ratio).roundToInt();val h=(im.height*ratio).roundToInt();drawImage(im,dstOffset=IntOffset((size.width-w).roundToInt()/2,(size.height-h).roundToInt()/2),dstSize=IntSize(w,h),alpha=.4f)}
   val step=(40f*viewport.scale.coerceAtLeast(.15f)).coerceIn(12f,100f)
   var x=(size.width/2+viewport.offsetX)%step;while(x<size.width){drawLine(Color(0xFF1B2A32),Offset(x,0f),Offset(x,size.height));x+=step}
   var y=(size.height/2+viewport.offsetY)%step;while(y<size.height){drawLine(Color(0xFF1B2A32),Offset(0f,y),Offset(size.width,y));y+=step}
   val origin=Offset(size.width/2+viewport.offsetX,size.height/2+viewport.offsetY)
   fun s(p:CadPoint)=Offset(origin.x+p.x.toFloat()*viewport.scale,origin.y-p.y.toFloat()*viewport.scale)
   drawing.entities.forEachIndexed{index,e->if(drawing.layers.firstOrNull{it.name==e.layer}?.visible!=false){val entityColor=if(index==selectedIndex)Color(0xFFFFC857)else green;when(e){
    is CadEntity.Line->drawLine(entityColor,s(e.start),s(e.end),if(index==selectedIndex)4f else 2f)
    is CadEntity.Polyline->{e.points.zipWithNext().forEach{(a,b)->drawLine(entityColor,s(a),s(b),if(index==selectedIndex)4f else 2f)};if(e.closed&&e.points.size>2)drawLine(entityColor,s(e.points.last()),s(e.points.first()),if(index==selectedIndex)4f else 2f)}
    is CadEntity.Point->{val p=s(e.position);drawCircle(Color(0xFFFFD166),4f,p);drawLine(Color(0xFFFFD166),Offset(p.x-8,p.y),Offset(p.x+8,p.y));drawLine(Color(0xFFFFD166),Offset(p.x,p.y-8),Offset(p.x,p.y+8))}
    is CadEntity.Circle->drawCircle(entityColor,(e.radius.toFloat()*viewport.scale).coerceAtLeast(1f),s(e.center),style=Stroke(if(index==selectedIndex)4f else 2f))
   }}}
   if(polylinePoints.size>=2)polylinePoints.zipWithNext().forEach{(a,b)->drawLine(Color(0xFFFFD166),s(a),s(b),2f)}
   polylinePoints.forEach{drawCircle(Color(0xFFFFD166),4f,s(it))}
   pending?.let{drawCircle(Color.Red,7f,s(it))}
   measureStart?.let{drawCircle(Color(0xFFFFD166),6f,s(it))}
   activeSnap?.let { snap ->
    val sp=s(snap.point)
    val marker=when(snap.type.name){"ENDPOINT"->Color(0xFFFFC857);"MIDPOINT"->Color(0xFF4FC3F7);"INTERSECTION"->Color(0xFFFF6B6B);"CENTER"->Color(0xFFCE93D8);else->Color(0xFF80CBC4)}
    drawLine(marker.copy(alpha=.65f),sp,Offset(cxSafe(cursor.x,size.width),cxSafe(cursor.y,size.height)),1.5f)
    drawCircle(marker,8f,sp,style=Stroke(2f))
    drawLine(marker,Offset(sp.x-11,sp.y),Offset(sp.x+11,sp.y),2f)
    drawLine(marker,Offset(sp.x,sp.y-11),Offset(sp.x,sp.y+11),2f)
   }
   val cx=if(cursor.x>0)cursor.x else size.width/2;val cy=if(cursor.y>0)cursor.y else size.height/2
   drawLine(green.copy(alpha=.72f),Offset(cx,0f),Offset(cx,size.height),1f)
   drawLine(green.copy(alpha=.72f),Offset(0f,cy),Offset(size.width,cy),1f)
   drawRect(green,Offset(cx-5,cy-5),Size(10f,10f),style=Stroke(1f))
  }
  Column(Modifier.align(Alignment.TopCenter).fillMaxWidth()) {
   Surface(color=Color(0xF0121B22), tonalElevation=3.dp) {
    LazyRow(Modifier.fillMaxWidth().padding(horizontal=6.dp, vertical=4.dp), horizontalArrangement=Arrangement.spacedBy(4.dp), verticalAlignment=Alignment.CenterVertically) {
     item { Text("Model", Modifier.padding(horizontal=12.dp, vertical=8.dp), color=green, style=MaterialTheme.typography.labelMedium) }
     item { Text(drawing.sourceName.take(22), Modifier.padding(horizontal=12.dp, vertical=8.dp), color=Color.LightGray, style=MaterialTheme.typography.labelMedium, maxLines=1) }
     item { Text("+", Modifier.padding(horizontal=12.dp, vertical=5.dp), color=green, style=MaterialTheme.typography.titleMedium) }
    }
   }
   Surface(color=Color(0xE817232B)) {
    LazyRow(Modifier.fillMaxWidth().padding(horizontal=5.dp, vertical=5.dp), horizontalArrangement=Arrangement.spacedBy(5.dp), verticalAlignment=Alignment.CenterVertically) {
     items(listOf("SELECT","PAN","LINE","POLYLINE","POINT","CIRCLE","RECT","MEASURE","ERASE")) { name ->
      val icon = when(name) { "SELECT"->Icons.Default.NearMe; "PAN"->Icons.Default.PanTool; "LINE"->Icons.Default.ShowChart; "POLYLINE"->Icons.Default.Timeline; "POINT"->Icons.Default.AddLocationAlt; "CIRCLE"->Icons.Default.Circle; "RECT"->Icons.Default.CropSquare; "MEASURE"->Icons.Default.Straighten; else->Icons.Default.Delete }
      FilledTonalIconButton(onClick={tool=name;pending=null;measureStart=null;message="Tool: "+name}, modifier=Modifier.size(42.dp), colors=IconButtonDefaults.filledTonalIconButtonColors(containerColor=if(tool==name) green else Color(0xFF263943), contentColor=if(tool==name) Color(0xFF101820) else Color.White)) { Icon(icon, contentDescription=name) }
     }
     item { IconButton(onClick={layerDialog=true}) { Icon(Icons.Default.Layers, "Layers", tint=green) } }
     item { TextButton(onClick={coordinateDialog=true}) { Text("XYZ",color=green) } }
     item { FilterChip(selected=snapEnabled,onClick={snapEnabled=!snapEnabled},label={Text("SNAP")}) }
    }
   }
  }
  Surface(Modifier.align(Alignment.BottomStart).padding(8.dp),color=Color(0xDD17232B),shape=MaterialTheme.shapes.small) {
   Column(Modifier.padding(horizontal=9.dp, vertical=6.dp)) {
    val world=viewport.screenToWorld(cxSafe(cursor.x,canvasWidth.toFloat()),cxSafe(cursor.y,canvasHeight.toFloat()),canvasWidth.toFloat(),canvasHeight.toFloat())
    Text("MODEL SPACE", color=green, style=MaterialTheme.typography.labelSmall)
    Text("X ${"%.3f".format(world.x)}  Y ${"%.3f".format(world.y)}", color=Color.White, style=MaterialTheme.typography.labelSmall)
    Text((activeSnap?.let { "${it.type.name} • X ${"%.3f".format(it.point.x)} Y ${"%.3f".format(it.point.y)}" } ?: (drawing.entities.size.toString()+" objects • "+drawing.layers.size+" layers")), color=Color.LightGray, style=MaterialTheme.typography.labelSmall)
   }
  }
 }
 }
  if (modifyDialog) AlertDialog(
   onDismissRequest = { modifyDialog = false },
   title = { Text(tool + " object") },
   text = {
    Column {
     Text(
      when (tool) {
       "ROTATE" -> "Sudut rotasi (derajat)"
       "SCALE" -> "Faktor skala (contoh 2 atau 0.5)"
       "OFFSET" -> "Jarak offset (satuan gambar)"
       else -> "Jarak perpindahan X dan Y (satuan gambar)"
      }
     )
     OutlinedTextField(
      value = modifyValue,
      onValueChange = { modifyValue = it },
      label = {
       Text(
        when (tool) {
         "ROTATE" -> "Degrees"
         "SCALE" -> "Scale factor"
         "OFFSET" -> "Offset distance"
         else -> "Delta X"
        }
       )
      },
      singleLine = true
     )
     if (tool != "ROTATE" && tool != "OFFSET" && tool != "SCALE") {
      OutlinedTextField(
       value = modifyY,
       onValueChange = { modifyY = it },
       label = { Text("Delta Y") },
       singleLine = true
      )
     }
    }
   },
   confirmButton = {
    TextButton(onClick = {
     val value = modifyValue.toDoubleOrNull()
     val deltaY = modifyY.toDoubleOrNull() ?: 0.0
     val entity = drawing.entities.getOrNull(selectedIndex)
     if (value == null || entity == null || !value.isFinite() || !deltaY.isFinite()) {
      message = "Input tidak valid"
     } else {
      val center = when (entity) {
       is CadEntity.Point -> entity.position
       is CadEntity.Line -> CadPoint((entity.start.x + entity.end.x) / 2.0, (entity.start.y + entity.end.y) / 2.0)
       is CadEntity.Circle -> entity.center
       is CadEntity.Polyline -> if (entity.points.isNotEmpty()) CadPoint(entity.points.map { it.x }.average(), entity.points.map { it.y }.average()) else CadPoint(0.0, 0.0)
      }
      val result = when (tool) {
       "MOVE" -> CadEditEngine.move(drawing, setOf(selectedIndex), value, deltaY)
       "COPY" -> CadEditEngine.copy(drawing, setOf(selectedIndex), value, deltaY)
       "ROTATE" -> CadEditEngine.rotate(drawing, setOf(selectedIndex), center, value)
       "SCALE" -> CadEditEngine.scale(drawing, setOf(selectedIndex), center, value)
       "OFFSET" -> {
        val offsetNormal = when (entity) {
         is CadEntity.Line -> {
          val dx = entity.end.x - entity.start.x
          val dyLine = entity.end.y - entity.start.y
          val length = kotlin.math.hypot(dx, dyLine).coerceAtLeast(1e-12)
          CadPoint(-dyLine / length * value, dx / length * value)
         }
         is CadEntity.Polyline -> {
          val a = entity.points.getOrNull(0) ?: CadPoint(0.0, 0.0)
          val b = entity.points.getOrNull(1) ?: a
          val dx = b.x - a.x
          val dyLine = b.y - a.y
          val length = kotlin.math.hypot(dx, dyLine).coerceAtLeast(1e-12)
          CadPoint(-dyLine / length * value, dx / length * value)
         }
         else -> CadPoint(0.0, 0.0)
        }
        val offsetPoint: (CadPoint) -> CadPoint = { p -> CadPoint(p.x + offsetNormal.x, p.y + offsetNormal.y) }
        val updated: CadEntity = when (entity) {
         is CadEntity.Point -> entity
         is CadEntity.Line -> entity.copy(start = offsetPoint(entity.start), end = offsetPoint(entity.end))
         is CadEntity.Circle -> entity.copy(radius = (entity.radius + value).coerceAtLeast(0.0))
         is CadEntity.Polyline -> entity.copy(points = entity.points.map(offsetPoint))
        }
        CadEditEngine.copy(drawing, setOf(selectedIndex), 0.0, 0.0).let { copied ->
         copied.copy(drawing = copied.drawing.copy(entities = copied.drawing.entities.toMutableList().also { it[it.lastIndex] = updated }))
        }
       }
       else -> null
      }
      if (result != null) {
       undoStack = undoStack + drawing
       drawing = result.drawing
       if (tool == "COPY" || tool == "OFFSET") selectedIndex = result.affectedIndices.firstOrNull() ?: selectedIndex
       message = tool + " applied"
       modifyDialog = false
      } else {
       message = "Command belum tersedia"
      }
     }
    }) { Text("Apply") }
   },
   dismissButton = { TextButton(onClick = { modifyDialog = false }) { Text("Cancel") } }
  )
 if(coordinateDialog)AlertDialog(onDismissRequest={coordinateDialog=false},title={Text("Survey coordinate input")},text={Column { Text("Masukkan koordinat X,Y (satuan gambar).",style=MaterialTheme.typography.bodySmall); OutlinedTextField(coordinateText,{coordinateText=it},label={Text("Contoh: 125.500, 240.250")},singleLine=true) }},confirmButton={TextButton(onClick={val values=coordinateText.split(",").mapNotNull{it.trim().toDoubleOrNull()};if(values.size>=2){undoStack=undoStack+drawing;drawing=drawing.copy(entities=drawing.entities+CadEntity.Point(CadPoint(values[0],values[1]),activeLayer));message="Survey point added: X "+values[0]+" Y "+values[1];coordinateText="";coordinateDialog=false}else message="Koordinat tidak valid"} ){Text("ADD POINT")}},dismissButton={TextButton(onClick={coordinateDialog=false}){Text("Cancel")}})
 if(layerDialog)AlertDialog(onDismissRequest={layerDialog=false},title={Text("Layer manager")},text={Column{drawing.layers.forEach{layer->Row(verticalAlignment=Alignment.CenterVertically){RadioButton(selected=activeLayer==layer.name,onClick={activeLayer=layer.name});Text(layer.name);Checkbox(checked=layer.visible,onCheckedChange={visible->drawing=drawing.copy(layers=drawing.layers.map{if(it.name==layer.name)it.copy(visible=visible)else it})})}};OutlinedTextField(newLayerName,{newLayerName=it},label={Text("New layer name")},singleLine=true)}},confirmButton={TextButton(onClick={val n=newLayerName.trim();if(n.isNotEmpty()&&drawing.layers.none{it.name.equals(n,true)}){drawing=drawing.copy(layers=drawing.layers+com.blay.surveyor.cad.model.CadLayer(n));activeLayer=n;message="Layer created"};newLayerName="";layerDialog=false}){Text("Add layer")}},dismissButton={TextButton(onClick={layerDialog=false}){Text("Close")}})
 if(commandOpen)AlertDialog(onDismissRequest={commandOpen=false},title={Text("Command line")},text={OutlinedTextField(command,{command=it},label={Text("LINE / POINT / CIRCLE / OFFSET / PAN / ZOOM / SAVE / OPEN")},singleLine=true)},confirmButton={TextButton(onClick={
  val rawCommand = command.trim().uppercase()
  val interactiveTools = setOf("LINE","POINT","CIRCLE","OFFSET","PAN","ERASE","SELECT","POLYLINE","RECT","MEASURE","MOVE","COPY","ROTATE","SCALE","MIRROR")
  if (rawCommand in interactiveTools) {
   tool = rawCommand
   pending = null
   message = "Command: " + tool
  } else {
   when (val parsed = CadCommandParser.parse(command)) {
    is CadCommandParseResult.Invalid -> message = parsed.message
    is CadCommandParseResult.Parsed -> when (val cmd = parsed.command) {
     is CadCommand.CreateLine -> { undoStack = undoStack + drawing; drawing = drawing.copy(entities = drawing.entities + CadEntity.Line(cmd.start, cmd.end, activeLayer)); message = "LINE created" }
     is CadCommand.CreatePoint -> { undoStack = undoStack + drawing; drawing = drawing.copy(entities = drawing.entities + CadEntity.Point(cmd.point, activeLayer)); message = "POINT created" }
     is CadCommand.CreateCircle -> { undoStack = undoStack + drawing; drawing = drawing.copy(entities = drawing.entities + CadEntity.Circle(cmd.center, cmd.radius, activeLayer)); message = "CIRCLE created" }
     is CadCommand.Move, is CadCommand.Rotate, is CadCommand.Scale -> {
      if (selectedIndex !in drawing.entities.indices) message = "Select an object first"
      else runCatching {
       val entity = drawing.entities[selectedIndex]
       val center = when (entity) {
        is CadEntity.Point -> entity.position
        is CadEntity.Line -> CadPoint((entity.start.x + entity.end.x) / 2.0, (entity.start.y + entity.end.y) / 2.0)
        is CadEntity.Circle -> entity.center
        is CadEntity.Polyline -> if (entity.points.isNotEmpty()) CadPoint(entity.points.map { it.x }.average(), entity.points.map { it.y }.average()) else CadPoint(0.0, 0.0)
       }
       when (cmd) {
        is CadCommand.Move -> CadEditEngine.move(drawing, setOf(selectedIndex), cmd.dx, cmd.dy)
        is CadCommand.Rotate -> CadEditEngine.rotate(drawing, setOf(selectedIndex), center, cmd.degrees)
        is CadCommand.Scale -> CadEditEngine.scale(drawing, setOf(selectedIndex), center, cmd.factor)
        else -> error("Unsupported transform")
       }
      }.onSuccess { result -> undoStack = undoStack + drawing; drawing = result.drawing; message = "Command applied" }
       .onFailure { message = it.message ?: "Command failed" }
     }
     is CadCommand.Layer -> {
      val existing = drawing.layers.firstOrNull { it.name.equals(cmd.name, true) }
      if (existing != null) { activeLayer = existing.name; message = "Active layer: " + existing.name }
      else { undoStack = undoStack + drawing; drawing = drawing.copy(layers = drawing.layers + com.blay.surveyor.cad.model.CadLayer(cmd.name)); activeLayer = cmd.name; message = "Layer created: " + cmd.name }
     }
     is CadCommand.Osnap -> { snapEnabled = cmd.enabled; message = if (cmd.enabled) "OSNAP enabled" else "OSNAP disabled" }
     CadCommand.ZoomExtents -> { viewport = fitCadViewport(drawing, canvasWidth.toFloat(), canvasHeight.toFloat(), viewport); message = "Zoom extents" }
     CadCommand.Undo -> if (undoStack.isNotEmpty()) { redoStack = redoStack + drawing; drawing = undoStack.last(); undoStack = undoStack.dropLast(1); message = "Undo complete" } else message = "Nothing to undo"
     CadCommand.Redo -> if (redoStack.isNotEmpty()) { undoStack = undoStack + drawing; drawing = redoStack.last(); redoStack = redoStack.dropLast(1); message = "Redo complete" } else message = "Nothing to redo"
     CadCommand.Save -> save.launch("blay-drawing.dxf")
     CadCommand.Open -> open.launch(arrayOf("*/*"))
     CadCommand.Help -> message = "LINE x1,y1 x2,y2 • POINT x,y • CIRCLE x,y radius • MOVE dx dy • ROTATE degrees • SCALE factor • LAYER name • OSNAP ON/OFF • ZOOM EXTENTS • UNDO • REDO"
    }
   }
  }
  command="";commandOpen=false
 }){Text("Run")}},dismissButton={TextButton(onClick={commandOpen=false}){Text("Cancel")}})
}
