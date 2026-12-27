package com.workhelper

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import kotlin.math.*

internal class Voyage {
    var game by mutableStateOf(IceRun())
    var running by mutableStateOf(false)
    var started by mutableStateOf(false)
}

@Composable
internal fun IceRunScreen(state:Voyage,home:()->Unit) {
    val game=state.game
    val owner=LocalView.current.findViewTreeLifecycleOwner()
    val context=LocalContext.current
    val prefs=remember { context.getSharedPreferences("ice_run",Context.MODE_PRIVATE) }
    var best by remember { mutableIntStateOf(prefs.getInt("best",0)) }
    var aspect by remember { mutableFloatStateOf(0f) }
    var score by remember(game){ mutableIntStateOf(game.score) }
    var seconds by remember(game){ mutableIntStateOf(ceil(game.remaining).toInt()) }
    var factor by remember(game){ mutableIntStateOf(game.multiplier) }
    val frame=remember { mutableIntStateOf(0) }
    val ship=ImageBitmap.imageResource(R.drawable.game_ship)
    BackHandler { if(state.running) state.running=false else home() }
    DisposableEffect(owner) {
        val observer=LifecycleEventObserver { _,event ->
            if(event==Lifecycle.Event.ON_PAUSE) state.running=false
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            state.running=false
        }
    }
    LaunchedEffect(state.running,game,aspect) {
        if(state.running && aspect>0f) {
            var last=withFrameNanos { it }
            while(state.running) {
                val now=withFrameNanos { it }
                if(!state.running) break
                game.tick((now-last)*1e-9f,aspect)
                last=now
                frame.intValue++
                score=game.score
                factor=game.multiplier
                seconds=ceil(game.remaining).toInt()
                if(score>best) {
                    best=score
                    prefs.edit().putInt("best",best).apply()
                }
                if(seconds==0) state.running=false
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically,
            horizontalArrangement=Arrangement.SpaceBetween) {
            Text("Очки $score")
            Text("×$factor",color=Color(0xFFFFDB7F))
            Text("$seconds с")
            if(state.running) TextButton(onClick={state.running=false}) { Text("Пауза") }
            else Text("Рекорд $best",modifier=Modifier.padding(vertical=12.dp))
        }
        Box(Modifier.weight(1f).fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(Color(0xff053047),Color(0xff087b90),Color(0xff062d40))))
            .onSizeChanged { aspect=it.height.toFloat()/it.width.coerceAtLeast(1) }) {
            Canvas(Modifier.fillMaxSize().pointerInput(game,state.running) {
                if(state.running) awaitEachGesture {
                    val down=awaitFirstDown(requireUnconsumed=false)
                    game.steer(down.position.x/size.width)
                    down.consume()
                    while(true) {
                        val change=awaitPointerEvent().changes.firstOrNull { it.id==down.id } ?: break
                        if(!change.pressed) break
                        game.steer(change.position.x/size.width)
                        change.consume()
                    }
                }
            }) {
                frame.intValue
                val w=size.width
                val h=size.height
                val u=min(w,h*.76f)
                repeat(100) { i ->
                    val a=Offset((i*.618f%1f)*w,((i*.273f+game.travel*(.62f+i%4*.09f))%1f)*h)
                    drawLine(Color(0x3886eaf0),a,a+Offset(u*(.012f+i%8*.004f),0f),1.2.dp.toPx())
                }
                for(f in game.floes) {
                    val r=u*f.radius
                    val at=Offset(w*f.x,h*f.y)
                    val path=Path()
                    repeat(8) { i ->
                        val angle=i*.785398f+f.x*12f
                        val len=r*(.94f+.09f*sin(i*9f+f.x))
                        val a=at.x+len*cos(angle)
                        val b=at.y+len*.84f*sin(angle)
                        if(i==0) path.moveTo(a,b) else path.lineTo(a,b)
                    }
                    path.close()
                    val opacity=if(f.missed).32f else 1f
                    path.translate(Offset(0f,r*.19f))
                    drawPath(path,if(f.gold)Color(0xffce8022) else Color(0xff65bad2),opacity)
                    path.translate(Offset(0f,-r*.19f))
                    drawPath(path,if(f.gold)Color(0xffffd260) else Color(0xffe6fbff),opacity)
                    val line=if(f.gold)Color.White else Color(0xff86cede)
                    val middle=at+Offset(r*.18f,0f)
                    drawLine(line,at-Offset(r*.44f,r*.55f),middle,r*.075f,alpha=opacity)
                    drawLine(line,middle,at+Offset(-r*.24f,r*.42f),r*.075f,alpha=opacity)
                }
                val center=Offset(w*game.x,h*.76f)
                rotate(game.bank,center) {
                    repeat(72) { i ->
                        val f=(i*.351f+game.travel*1.6f)%1f
                        val side=if(i%2==0)1 else -1
                        val a=center+Offset(side*u*(.05f+.13f*f+.014f*sin(i*19f)),u*(-.09f+.45f*f))
                        drawCircle(Color.White,u*.009f*(1-f)+1,a,.72f*(1-f))
                    }
                    drawImage(ship,dstOffset=IntOffset((center.x-u*.064f).roundToInt(),(center.y-u*.216f).roundToInt()),
                        dstSize=IntSize(max(1,(u*.128f).roundToInt()),max(1,(u*.432f).roundToInt())))
                }
                for(hit in game.hits) {
                    val t=hit.age/.64f
                    val at=Offset(w*hit.x,h*hit.y)
                    repeat(14) { i ->
                        val a=at+Offset(sin(i*7.7f)*(.18f+.06f*cos(i*3f)),cos(i*7.7f)*.2f+.1f*t)*u*t
                        rotate(i*61f+t*220f,a) {
                            drawRect(if(hit.gold)Color(0xffffde83) else Color.White,a,Size(u*.031f,u*.022f),1-t)
                        }
                    }
                }
            }
            if(!state.running) {
                val ended=seconds==0
                Column(Modifier.align(Alignment.TopCenter).padding(12.dp).fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp)).background(Color(0xf5082734))
                    .verticalScroll(rememberScrollState()).padding(16.dp),
                    horizontalAlignment=Alignment.CenterHorizontally,verticalArrangement=Arrangement.spacedBy(9.dp)) {
                    Text(when {ended->"Рейс завершён";state.started->"Пауза";else->"Ледовый рейс"},style=MaterialTheme.typography.titleLarge)
                    Button(onClick={
                        if(ended) state.game=IceRun()
                        state.started=true
                        state.running=true
                    },modifier=Modifier.fillMaxWidth()) {
                        Text(when { ended->"Ещё один рейс";state.started->"Продолжить";else->"Начать рейс · 60 с" })
                    }
                    Text(if(state.started) "Разбито льдин — ${game.broken} · Очки — $score"
                         else "Веди ледокол пальцем. Белая льдина даёт 10 очков, золотая — 30. Три попадания подряд повышают множитель до ×5.",fontSize=14.sp)
                }
            }
        }
    }
}