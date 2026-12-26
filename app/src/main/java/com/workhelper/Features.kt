package com.workhelper

import android.content.SharedPreferences
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.*
import kotlinx.coroutines.delay

@Composable
fun ShiftClock(prefs:SharedPreferences,rate:Double,hidden:Boolean,finish:(String,Double,Double)->Unit) {
    var start by remember { mutableLongStateOf(prefs.getLong("clock_start",0)) }
    var prior by remember { mutableLongStateOf(prefs.getLong("clock_time",0)) }
    var date by remember { mutableStateOf(prefs.getString("clock_date","").orEmpty()) }
    var locked by remember { mutableDoubleStateOf(prefs.getString("clock_rate","")?.toDoubleOrNull() ?: rate) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirm by remember { mutableStateOf(false) }
    val active=date.isNotEmpty()
    fun persist(){
        prefs.edit().putString("clock_date",date).putString("clock_rate",locked.toString())
            .putLong("clock_start",start).putLong("clock_time",prior).apply()
    }
    fun pause(){
        if(start>0) prior+=(System.currentTimeMillis()-start).coerceAtLeast(0)
        start=0
        persist()
    }
    LaunchedEffect(start){
        while(start>0){ now=System.currentTimeMillis(); delay(1000) }
    }
    val elapsed=prior+if(start>0)(now-start).coerceAtLeast(0) else 0L
    val secs=elapsed/1000
    Surface(color=MaterialTheme.colorScheme.surface,shape=RoundedCornerShape(18.dp)){
        Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            if(!active) {
                TextButton(onClick={date=today();locked=rate;prior=0;now=System.currentTimeMillis();start=now;persist()},modifier=Modifier.fillMaxWidth()){
                    Text("▶   Начать смену",fontWeight=FontWeight.Bold)
                }
            } else {
                Text(if(start>0) "Смена с "+date else "Пауза · "+date,color=MaterialTheme.colorScheme.onSurfaceVariant)
                Text(String.format(Locale.ROOT,"%02d:%02d:%02d",secs/3600,secs/60%60,secs%60)+
                    if(hidden) "" else "    "+money(elapsed/3600000.0*locked),fontSize=22.sp,fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.primary)
                Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    OutlinedButton(onClick={if(start>0) pause() else {now=System.currentTimeMillis();start=now;persist()}},modifier=Modifier.weight(1f)){
                        Text(if(start>0) "Пауза" else "Продолжить")
                    }
                    Button(onClick={pause();finish(date,prior/3600000.0,locked)},modifier=Modifier.weight(1f)){Text("Завершить")}
                }
                TextButton(onClick={confirm=true}){Text("Сбросить таймер")}
            }
        }
    }
    if(confirm) AlertDialog(onDismissRequest={confirm=false},title={Text("Сбросить время без записи?")},
        confirmButton={TextButton(onClick={date="";prior=0;start=0;persist();confirm=false}){Text("Сбросить")}},
        dismissButton={TextButton(onClick={confirm=false}){Text("Отмена")}})
}

@Composable
fun MonthReview(all:List<Shift>,month:String,hidden:Boolean){
    var expanded by remember { mutableStateOf(false) }
    val rows=all.filter{it.date.takeLast(7)==month.takeLast(7)}
    val last=shiftMonth(month,-1).takeLast(7)
    val previous=all.filter{it.date.takeLast(7)==last}
    val hours=rows.sumOf{it.hours}
    val income=rows.sumOf{it.rate*it.hours}
    val days=rows.groupBy{it.date}.mapValues{it.value.sumOf{r->r.hours}}
    val delta=hours-previous.sumOf{it.hours}
    Card(shape=RoundedCornerShape(18.dp)){
        Column(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=5.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
            TextButton(onClick={expanded=!expanded},modifier=Modifier.fillMaxWidth()){
                Text(if(expanded) "Свернуть аналитику  ↑" else "Аналитика месяца  ↓")
            }
            if(expanded){
                Text("Рабочих дней: "+days.size+"   ·   Смен: "+rows.size)
                if(rows.isNotEmpty()){
                    Text("Средняя смена: "+formatHours(hours/rows.size)+" ч"+if(hidden) "" else "  ·  "+money(income/rows.size))
                    days.maxByOrNull{it.value}?.let{ Text("Больше всего часов: "+it.key+" · "+formatHours(it.value)+" ч") }
                }
                Text("К "+last+": "+(if(delta>0)"+" else "")+formatHours(delta)+" ч")
                if(!hidden) Text("Разница начислений: "+money(income-previous.sumOf{it.rate*it.hours}))
                for(i in 0..4){
                    val amount=days.filterKeys{(it.take(2).toInt()-1)/7==i}.values.sum()
                    val end=minOf((i+1)*7,java.time.YearMonth.of(month.takeLast(4).toInt(),month.substring(3,5).toInt()).lengthOfMonth())
                    if(end>i*7){
                        Text("${i*7+1}–$end   ·   "+formatHours(amount)+" ч",style=MaterialTheme.typography.labelMedium)
                        LinearProgressIndicator(progress={(amount/((end-i*7)*24)).toFloat().coerceIn(0f,1f)},modifier=Modifier.fillMaxWidth())
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}