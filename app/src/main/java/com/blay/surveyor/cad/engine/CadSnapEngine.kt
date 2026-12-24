package com.blay.surveyor.cad.engine
import com.blay.surveyor.cad.model.CadDrawing
import com.blay.surveyor.cad.model.CadEntity
import com.blay.surveyor.cad.model.CadPoint
import kotlin.math.abs
import kotlin.math.hypot
enum class CadSnapType { ENDPOINT, MIDPOINT, CENTER, INTERSECTION, PERPENDICULAR, NEAREST, NODE, QUADRANT, EXTENSION, PARALLEL }
data class CadSnapResult(val point:CadPoint,val type:CadSnapType,val screenDistance:Double)
object CadSnapEngine {
 private data class Segment(val a:CadPoint,val b:CadPoint)
 private data class Candidate(val point:CadPoint,val type:CadSnapType)
 fun snap(cursor:CadPoint,drawing:CadDrawing,viewportScale:Double,tolerancePixels:Double=18.0,anchor:CadPoint?=null,enabled:Set<CadSnapType> = CadSnapType.entries.toSet()):CadSnapResult? {
  if(viewportScale<=0.0||!viewportScale.isFinite())return null
  val segments=mutableListOf<Segment>();val candidates=mutableListOf<Candidate>()
  fun add(p:CadPoint,t:CadSnapType){if(t in enabled&&p.x.isFinite()&&p.y.isFinite())candidates+=Candidate(p,t)}
  drawing.entities.forEach{e->if(drawing.layers.firstOrNull{it.name==e.layer}?.visible==false)return@forEach;when(e){
   is CadEntity.Point->{add(e.position,CadSnapType.NODE);add(e.position,CadSnapType.NEAREST)}
   is CadEntity.Line->{segments+=Segment(e.start,e.end);add(e.start,CadSnapType.ENDPOINT);add(e.end,CadSnapType.ENDPOINT);add(mid(e.start,e.end),CadSnapType.MIDPOINT)}
   is CadEntity.Polyline->{e.points.forEach{add(it,CadSnapType.ENDPOINT)};e.points.zipWithNext().forEach{(a,b)->segments+=Segment(a,b);add(mid(a,b),CadSnapType.MIDPOINT)};if(e.closed&&e.points.size>2)segments+=Segment(e.points.last(),e.points.first())}
   is CadEntity.Circle->{add(e.center,CadSnapType.CENTER);listOf(CadPoint(e.center.x+e.radius,e.center.y),CadPoint(e.center.x-e.radius,e.center.y),CadPoint(e.center.x,e.center.y+e.radius),CadPoint(e.center.x,e.center.y-e.radius)).forEach{add(it,CadSnapType.QUADRANT)}}
  }}
  segments.forEach{q->val dx=q.b.x-q.a.x;val dy=q.b.y-q.a.y;val len=dx*dx+dy*dy;val t=if(len<=1e-20)0.0 else ((cursor.x-q.a.x)*dx+(cursor.y-q.a.y)*dy)/len;if(t in 0.0..1.0)add(project(cursor,q,true),CadSnapType.NEAREST)else add(project(cursor,q,false),CadSnapType.EXTENSION);if(anchor!=null)add(project(anchor,q,true),CadSnapType.PERPENDICULAR)}
  val tol=tolerancePixels/viewportScale
  val nearby=segments.filter{q->maxOf(q.a.x,q.b.x)>=cursor.x-tol&&minOf(q.a.x,q.b.x)<=cursor.x+tol&&maxOf(q.a.y,q.b.y)>=cursor.y-tol&&minOf(q.a.y,q.b.y)<=cursor.y+tol}
  for(i in nearby.indices)for(j in i+1 until nearby.size)intersection(nearby[i],nearby[j])?.let{add(it,CadSnapType.INTERSECTION)}
  if(anchor!=null&&CadSnapType.PARALLEL in enabled)segments.forEach{q->val dx=q.b.x-q.a.x;val dy=q.b.y-q.a.y;val len=dx*dx+dy*dy;if(len>1e-20){val t=((cursor.x-anchor.x)*dx+(cursor.y-anchor.y)*dy)/len;add(CadPoint(anchor.x+t*dx,anchor.y+t*dy),CadSnapType.PARALLEL)}}
  val pri=mapOf(CadSnapType.ENDPOINT to 0,CadSnapType.INTERSECTION to 1,CadSnapType.MIDPOINT to 2,CadSnapType.CENTER to 3,CadSnapType.NODE to 4,CadSnapType.QUADRANT to 5,CadSnapType.PERPENDICULAR to 6,CadSnapType.NEAREST to 7,CadSnapType.EXTENSION to 8,CadSnapType.PARALLEL to 9)
  val measured=candidates.map{Triple(it,hypot(it.point.x-cursor.x,it.point.y-cursor.y)*viewportScale,pri[it.type]?:99)}.filter{it.second<=tolerancePixels}
  if(measured.isEmpty())return null
  val feature=setOf(CadSnapType.ENDPOINT,CadSnapType.MIDPOINT,CadSnapType.CENTER,CadSnapType.INTERSECTION,CadSnapType.NODE,CadSnapType.QUADRANT,CadSnapType.PERPENDICULAR,CadSnapType.PARALLEL)
  val hits=measured.filter{it.first.type in feature&&it.second<=minOf(6.0,tolerancePixels)}
  val pool=if(hits.isNotEmpty())hits else measured
  val best=pool.minWithOrNull(compareBy<Triple<Candidate,Double,Int>>{it.second}.thenBy{it.third})?:return null
  return CadSnapResult(best.first.point,best.first.type,best.second)
 }
 private fun mid(a:CadPoint,b:CadPoint)=CadPoint((a.x+b.x)/2.0,(a.y+b.y)/2.0)
 private fun project(p:CadPoint,s:Segment,clamp:Boolean):CadPoint{val dx=s.b.x-s.a.x;val dy=s.b.y-s.a.y;val d=dx*dx+dy*dy;if(d<=1e-20)return s.a;var t=((p.x-s.a.x)*dx+(p.y-s.a.y)*dy)/d;if(clamp)t=t.coerceIn(0.0,1.0);return CadPoint(s.a.x+t*dx,s.a.y+t*dy)}
 private fun intersection(a:Segment,b:Segment):CadPoint?{val x1=a.a.x;val y1=a.a.y;val x2=a.b.x;val y2=a.b.y;val x3=b.a.x;val y3=b.a.y;val x4=b.b.x;val y4=b.b.y;val den=(x1-x2)*(y3-y4)-(y1-y2)*(x3-x4);if(abs(den)<1e-12)return null;val t=((x1-x3)*(y3-y4)-(y1-y3)*(x3-x4))/den;val u=-((x1-x2)*(y1-y3)-(y1-y2)*(x1-x3))/den;if(t !in 0.0..1.0||u !in 0.0..1.0)return null;return CadPoint(x1+t*(x2-x1),y1+t*(y2-y1))}
}