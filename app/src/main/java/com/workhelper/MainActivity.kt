package com.workhelper

import kotlinx.coroutines.launch
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import android.app.DatePickerDialog
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.geometry.Offset
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val HOURLY_RATE = 900.0

private val marineMaterialCatalog = listOf(
    "Минеральная вата (плита)", "Минеральная вата (мат)", "Мат прошивной судовой",
    "Мат ламельный судовой", "Цилиндр минераловатный", "Полуцилиндр минераловатный",
    "Стекловата (мат)", "Базальтовая плита", "Противопожарная плита",
    "Фольга алюминиевая", "Фольга армированная алюминиевая", "Стеклоткань",
    "Фольгированная стеклоткань", "Фольматкань", "Стеклохолст",
    "Сетка металлическая оцинкованная", "Сетка нержавеющая", "Проволока вязальная",
    "Шпилька приварная", "Шайба прижимная", "Шайба пружинная",
    "Лента алюминиевая", "Лента стеклотканевая", "Клей для изоляции",
    "Герметик огнестойкий", "Бандажная лента", "Облицовочный лист алюминиевый",
    "Кожух защитный", "Пароизоляционный материал", "Уплотнительный материал",
    "Нож для минеральной ваты", "Полотно / ножовка"
)
private fun defaultWorkUnit(material: String): String = when {
    material.contains("цилиндр", true) || material.contains("полуцилиндр", true) -> "пог. м"
    material.contains("шпильк", true) || material.contains("шайб", true) ||
        material.contains("нож", true) || material.contains("полотно", true) ||
        material.contains("проволок", true) -> "шт."
    else -> "м²"
}

private fun defaultStockUnit(material: String): String = when {
    material.contains("цилиндр", true) || material.contains("полуцилиндр", true) ||
        material.contains("проволок", true) || material.contains("бандажная лента", true) -> "м"
    material.contains("шпильк", true) || material.contains("шайб", true) ||
        material.contains("нож", true) || material.contains("полотно", true) -> "шт."
    material.contains("клей", true) || material.contains("герметик", true) -> "кг"
    material.contains("лента", true) -> "рулон"
    else -> "м²"
}

private val marineWorkCatalog = listOf(
    "Монтаж теплоизоляции", "Монтаж звукоизоляции", "Монтаж противопожарной изоляции",
    "Изоляция переборок", "Изоляция палубы", "Изоляция потолка",
    "Изоляция трубопровода", "Изоляция воздуховода", "Изоляция оборудования",
    "Раскрой минеральной ваты", "Раскрой цилиндров", "Монтаж шпилек и шайб",
    "Установка сетки", "Обшивка фольгой / стеклотканью", "Проклейка швов",
    "Герметизация стыков", "Демонтаж изоляции", "Ремонт изоляции", "Подготовка поверхности"
)

@Composable
private fun CatalogPicker(label: String, value: String, options: List<String>, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Box {
            OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text(if (value.isBlank()) "Выбрать из списка" else value, modifier = Modifier.weight(1f), maxLines = 2)
                Icon(Icons.Default.ArrowDropDown, contentDescription = null)
            }
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEach { option ->
                    DropdownMenuItem(text = { Text(option) }, onClick = { onSelect(option); expanded = false })
                }
                DropdownMenuItem(text = { Text("Ввести вручную…") }, onClick = { onSelect(""); expanded = false })
            }
        }
    }
}


data class Entry(val type: String, val title: String, val detail: String, val date: String)
data class Shift(val date: String, val hours: Double, val note: String, val rate: Double = HOURLY_RATE)
data class Payment(val date: String, val amount: Double, val note: String)
data class WorkRecord(val date: String, val vessel: String, val workType: String, val material: String, val quantity: Double, val unit: String, val hours: Double, val note: String)
data class VoiceCommand(val type: String, val number: Double? = null, val unit: String = "", val summary: String = "")
data class StockItem(val name: String, val quantity: Double, val unit: String, val minimum: Double, val note: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val prefs = remember { getSharedPreferences("work_helper", 0) }
            var intro by remember { mutableStateOf(savedInstanceState == null && prefs.getBoolean("intro_enabled",true)) }
            if (intro) {
                ArcticIntro(this@MainActivity, prefs.getBoolean("marine_sounds_enabled",true)) { intro=false }
            } else {
val model=remember { androidx.lifecycle.ViewModelProvider(this@MainActivity)[JournalModel::class.java] }
val data by model.loaded.collectAsState()
val failure by model.failure.collectAsState()
when {
    failure -> Box(Modifier.fillMaxSize().background(Color(0xFF112436)),contentAlignment=Alignment.Center){
        Text("Ошибка базы данных. Закрой приложение и проверь свободное место. Не удаляй приложение.",Modifier.padding(28.dp),color=Color.White)
    }
    data==null -> Box(Modifier.fillMaxSize(),contentAlignment=Alignment.Center){ CircularProgressIndicator() }
    else -> WorkHelperApp(model,data!!)
}
            }
        }
    }
}

@Composable
private fun ArcticIntro(owner: ComponentActivity, sound: Boolean, finish: () -> Unit) {
    val context = LocalContext.current
    val currentFinish by rememberUpdatedState(finish)
    val video = remember { android.widget.VideoView(context) }

    androidx.activity.compose.BackHandler { currentFinish() }
    DisposableEffect(video) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
                video.stopPlayback()
                currentFinish()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            video.setOnPreparedListener(null)
            video.setOnCompletionListener(null)
            video.stopPlayback()
        }
    }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(7500)
        currentFinish()
    }
    Box(Modifier.fillMaxSize().background(Color(0xFF082431)),contentAlignment=Alignment.Center) {
        androidx.compose.ui.viewinterop.AndroidView(
            modifier=Modifier.fillMaxSize(),
            factory={
                android.widget.FrameLayout(it).apply {
                    addView(video, android.widget.FrameLayout.LayoutParams(
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                        android.view.Gravity.CENTER))
                    video.setAudioFocusRequest(android.media.AudioManager.AUDIOFOCUS_NONE)
                    video.setOnPreparedListener { player ->
                        val volume=if(sound) 0.55f else 0f
                        player.setVolume(volume,volume)
                        video.start()
                    }
                    video.setOnCompletionListener { currentFinish() }
                    video.setOnErrorListener { _,_,_ -> currentFinish(); true }
                    runCatching {
                        video.setVideoURI(android.net.Uri.parse("android.resource://"+context.packageName+"/"+R.raw.intro))
                    }.onFailure { video.post { currentFinish() } }
                }
            })
        Text("WorkHelper",Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top=30.dp),
            color=Color.White,fontSize=26.sp,fontWeight=FontWeight.Bold)
        Button(onClick=finish,modifier=Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom=24.dp),
            colors=ButtonDefaults.buttonColors(containerColor=Color(0xED092438),contentColor=Color.White)) {
            Text("Пропустить")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkHelperApp(model:JournalModel,initial:Map<String,String>) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("work_helper", 0) }
val scope=rememberCoroutineScope()
var timerRate by remember { mutableStateOf<Double?>(null) }
var timerId by remember { mutableIntStateOf(0) }
var confirmStock by remember { mutableIntStateOf(-1) }
var accent by remember { mutableIntStateOf(prefs.getInt("accent",0)) }
var analytics by remember {mutableStateOf(prefs.getBoolean("analytics",true))}
var recovery by remember {mutableStateOf(false)}
fun warn(msg:String){android.widget.Toast.makeText(context,msg,android.widget.Toast.LENGTH_LONG).show()}
    val feedback = androidx.compose.ui.platform.LocalHapticFeedback.current
    var introEnabled by remember { mutableStateOf(prefs.getBoolean("intro_enabled",true)) }
    var motion by remember { mutableStateOf(prefs.getBoolean("home_motion",true)) }
    var hidden by remember { mutableStateOf(prefs.getBoolean("home_hidden",false)) }
    var homeMonth by remember { mutableStateOf(today()) }
    var goalDraft by remember { mutableStateOf<String?>(null) }
    var entries by remember { mutableStateOf(loadEntries(initial.getValue("entries"))) }
    var shifts by remember { mutableStateOf(loadShifts(initial.getValue("shifts"))) }
    var payments by remember { mutableStateOf(loadPayments(initial.getValue("payments"))) }
    var workRecords by remember { mutableStateOf(loadWorkRecords(initial.getValue("work_records"))) }
    var showWorkDialog by remember { mutableStateOf(false) }
    var editingWorkIndex by remember { mutableIntStateOf(-1) }
    var deleteWorkIndex by remember { mutableIntStateOf(-1) }
    var workVessel by remember { mutableStateOf("") }
    var workType by remember { mutableStateOf("") }
    var workMaterial by remember { mutableStateOf("") }
    var workQuantity by remember { mutableStateOf("") }
    var workUnit by remember { mutableStateOf("м²") }
    var workHours by remember { mutableStateOf("") }
    var workNote by remember { mutableStateOf("") }
    var workDate by remember { mutableStateOf(today()) }
    var workSearch by remember { mutableStateOf("") }
    var workPeriod by remember { mutableStateOf("Все") }
    var workUnitFilter by remember { mutableStateOf("Все единицы") }
    var showDailyReportDialog by remember { mutableStateOf(false) }
    var dailyReportDate by remember { mutableStateOf(today()) }
    var hourlyRate by remember { mutableDoubleStateOf(prefs.getFloat("hourly_rate", HOURLY_RATE.toFloat()).toDouble()) }
    var rateInput by remember { mutableStateOf(hourlyRate.toString()) }
    var showRateDialog by remember { mutableStateOf(false) }
    var tab by remember { mutableIntStateOf(0) }
    var marineSoundsEnabled by remember { mutableStateOf(prefs.getBoolean("marine_sounds_enabled", true)) }
    var showAdd by remember { mutableStateOf(false) }
    var showShiftDialog by remember { mutableStateOf(false) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var editingShiftIndex by remember { mutableIntStateOf(-1) }
    var deleteShiftIndex by remember { mutableIntStateOf(-1) }
    var editingPaymentIndex by remember { mutableIntStateOf(-1) }
    var deletePaymentIndex by remember { mutableIntStateOf(-1) }
    var kind by remember { mutableStateOf("Работа") }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var entryDate by remember { mutableStateOf(today()) }
    var shiftDate by remember { mutableStateOf(today()) }
    var shiftHours by remember { mutableStateOf("") }
    var shiftNote by remember { mutableStateOf("") }
    var showShiftCalendar by remember { mutableStateOf(true) }
    var calendarMonth by remember { mutableStateOf(today()) }
    var selectedCalendarDate by remember { mutableStateOf(today()) }
    var dayOpen by remember { mutableStateOf(false) }
    var cycleEnabled by remember { mutableStateOf(prefs.getBoolean("cycle_enabled", false)) }
    var cycleWorkDays by remember { mutableIntStateOf(prefs.getInt("cycle_work_days", 15)) }
    var cycleRestDays by remember { mutableIntStateOf(prefs.getInt("cycle_rest_days", 15)) }
    var cycleStartDate by remember { mutableStateOf(prefs.getString("cycle_start_date", today()) ?: today()) }
    var showCycleDialog by remember { mutableStateOf(false) }
    var cycleEnabledInput by remember { mutableStateOf(cycleEnabled) }
    var cycleWorkInput by remember { mutableStateOf(cycleWorkDays.toString()) }
    var cycleRestInput by remember { mutableStateOf(cycleRestDays.toString()) }
    var cycleStartInput by remember { mutableStateOf(cycleStartDate) }
    var paymentDate by remember { mutableStateOf(today()) }
    var paymentAmount by remember { mutableStateOf("") }
    var paymentNote by remember { mutableStateOf("") }
    var assistantOpen by remember { mutableStateOf(false) }
    var assistantText by remember { mutableStateOf("") }
    var assistantCommand by remember { mutableStateOf<VoiceCommand?>(null) }
    var assistantMessage by remember { mutableStateOf("Скажи, что нужно сделать.") }
var stockItems by remember {mutableStateOf(loadStockItems(initial.getValue("stock_items")))}




    var stockSearch by remember { mutableStateOf("") }
    var showStockDialog by remember { mutableStateOf(false) }
    var editingStockIndex by remember { mutableIntStateOf(-1) }
    var stockName by remember { mutableStateOf("") }
    var stockQuantity by remember { mutableStateOf("") }
    var stockUnit by remember { mutableStateOf("шт.") }
    var stockMinimum by remember { mutableStateOf("0") }
    var stockNote by remember { mutableStateOf("") }

    fun saveEntries() {
        val arr = JSONArray()
        entries.forEach { arr.put(JSONObject().put("type", it.type).put("title", it.title).put("detail", it.detail).put("date", it.date)) }
model.save("entries",arr.toString())
    }
    fun saveShifts() {
        val arr = JSONArray()
        shifts.forEach { arr.put(JSONObject().put("date", it.date).put("hours", it.hours).put("note", it.note).put("rate", it.rate)) }
model.save("shifts",arr.toString())
    }
    fun saveWorkRecords() {
        val arr = JSONArray()
        workRecords.forEach { w ->
            arr.put(JSONObject().put("date", w.date).put("vessel", w.vessel).put("workType", w.workType)
                .put("material", w.material).put("quantity", w.quantity).put("unit", w.unit)
                .put("hours", w.hours).put("note", w.note))
        }
model.save("work_records",arr.toString())
    }
    fun saveStockItems() {
        val arr = JSONArray()
        stockItems.forEach { arr.put(JSONObject().put("name",it.name).put("quantity",it.quantity).put("unit",it.unit).put("minimum",it.minimum).put("note",it.note)) }
model.save("stock_items",arr.toString())
    }
    fun savePayments() {
        val arr = JSONArray()
        payments.forEach { arr.put(JSONObject().put("date", it.date).put("amount", it.amount).put("note", it.note)) }
model.save("payments",arr.toString())
    }

    fun buildBackupJson(): String {
        val backup = JSONObject()
        backup.put("format", "workhelper_backup")
        backup.put("version", 1)
        backup.put("created_at", System.currentTimeMillis())
backup.put("entries",JSONArray(model.loaded.value!!.getValue("entries")))
backup.put("shifts",JSONArray(model.loaded.value!!.getValue("shifts")))
backup.put("payments",JSONArray(model.loaded.value!!.getValue("payments")))
backup.put("work_records",JSONArray(model.loaded.value!!.getValue("work_records")))
backup.put("stock_items",JSONArray(model.loaded.value!!.getValue("stock_items")))
        backup.put("hourly_rate", hourlyRate)
        backup.put("marine_sounds_enabled", marineSoundsEnabled)
        backup.put("cycle_enabled", cycleEnabled)
        backup.put("cycle_work_days", cycleWorkDays)
        backup.put("cycle_rest_days", cycleRestDays)
        backup.put("cycle_start_date", cycleStartDate)
val settings=JSONObject()
prefs.all.forEach { (k,v) -> if(k.startsWith("target_") || k in listOf("intro_enabled","home_motion","home_hidden","accent","analytics")) settings.put(k,v) }
backup.put("options",settings)
        return backup.toString(2)
    }

    val backupExport = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            val result = runCatching {
                context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use {
                    it.write(buildBackupJson())
                } ?: error("Не удалось открыть файл для записи")
            }
            android.widget.Toast.makeText(context,
                if (result.isSuccess) "Резервная копия сохранена" else "Ошибка сохранения копии",
                android.widget.Toast.LENGTH_LONG).show()
        }
    }

    val backupImport = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
scope.launch {
            val result = runCatching {
                val raw = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                    ?: error("Не удалось прочитать файл") }
                val backup = JSONObject(raw)
                require(backup.optString("format") == "workhelper_backup") { "Это не резервная копия WorkHelper" }
                require(backup.optInt("version", 0) == 1) { "Неподдерживаемая версия копии" }
                val entriesArray = backup.optJSONArray("entries") ?: error("В копии нет записей")
                val shiftsArray = backup.optJSONArray("shifts") ?: error("В копии нет табеля")
                val paymentsArray = backup.optJSONArray("payments") ?: error("В копии нет выплат")
                val worksArray = backup.optJSONArray("work_records") ?: error("В копии нет журнала работ")
                val stockArray = backup.optJSONArray("stock_items") ?: error("В копии нет склада")
                val restoredRate = backup.optDouble("hourly_rate", HOURLY_RATE)
                require(restoredRate > 0.0 && restoredRate <= 1000000.0) { "Некорректная часовая ставка" }
                val restoredCycleStart = backup.optString("cycle_start_date", today())
                require(validDate(restoredCycleStart)) { "Некорректная дата графика" }
val data=journalKeys.associateWith{backup.getJSONArray(it).toString()}
validateRows(data)
val options=backup.optJSONObject("options")
val targets=options?.keys()?.asSequence()?.filter{it.matches(Regex("target_[0-9]{2}[.][0-9]{4}"))}?.associateWith{ requireNotNull(options).getLong(it).also { goal-> require(goal in 1L..999999999L) } }
val done=kotlinx.coroutines.CompletableDeferred<Unit>()
Journal.save(context.applicationContext,data){e->if(e==null) done.complete(Unit) else done.completeExceptionally(e)}
done.await()
model.loaded.value=data
if(options!=null){
    val editor=prefs.edit()
    prefs.all.keys.filter{it.startsWith("target_")}.forEach{editor.remove(it)}
    targets?.forEach{(key,value)->editor.putLong(key,value)}
    introEnabled=options.optBoolean("intro_enabled",true)
    motion=options.optBoolean("home_motion",true)
    hidden=options.optBoolean("home_hidden",false)
    analytics=options.optBoolean("analytics",true)
    accent=options.optInt("accent",0).coerceIn(0,2)
    editor.putBoolean("intro_enabled",introEnabled).putBoolean("home_motion",motion).putBoolean("home_hidden",hidden).putBoolean("analytics",analytics).putInt("accent",accent).apply()
}
                entries = loadEntries(entriesArray.toString())
                shifts = loadShifts(shiftsArray.toString())
                payments = loadPayments(paymentsArray.toString())
                workRecords = loadWorkRecords(worksArray.toString())
                stockItems = loadStockItems(stockArray.toString())
                hourlyRate = restoredRate
                rateInput = restoredRate.toString()
                marineSoundsEnabled = backup.optBoolean("marine_sounds_enabled", true)
                cycleEnabled = backup.optBoolean("cycle_enabled", false)
                cycleWorkDays = backup.optInt("cycle_work_days", 15).coerceIn(1, 90)
                cycleRestDays = backup.optInt("cycle_rest_days", 15).coerceIn(1, 90)
                cycleStartDate = restoredCycleStart

                prefs.edit()





                    .putFloat("hourly_rate", restoredRate.toFloat())
                    .putBoolean("marine_sounds_enabled", marineSoundsEnabled)
                    .putBoolean("cycle_enabled", cycleEnabled)
                    .putInt("cycle_work_days", cycleWorkDays)
                    .putInt("cycle_rest_days", cycleRestDays)
                    .putString("cycle_start_date", cycleStartDate)
                    .apply()
            }
            android.widget.Toast.makeText(context,
                if (result.isSuccess) "Данные восстановлены из резервной копии"
                else "Не удалось восстановить: ${result.exceptionOrNull()?.localizedMessage ?: "ошибка файла"}",
                android.widget.Toast.LENGTH_LONG).show()
}
        }
    }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) { assistantText = spoken; assistantCommand = parseVoiceCommand(spoken); assistantMessage = assistantCommand?.summary ?: "Не распознано" }
    }

    // Marine Premium 2.0 — единая палитра интерфейса
    val daytime = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) in 7..18
    val seaNavy = if(daytime) Color(0xFF0B151D) else Color(0xFF070C11)
    val deepBlue = if(daytime) Color(0xFF192B38) else Color(0xFF111D27)
val seaTeal=listOf(Color(0xFF52F1D0),Color(0xFF85CDFF),Color(0xFFFFC179))[accent]
    val steelBlue = Color(0xFFADC2CF)
    val surfaceRaised = Color(0xFF1D3140)
    val brightText = Color(0xFFF4FAFF)

    MaterialTheme(
        shapes = androidx.compose.material3.Shapes(small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp)),
        colorScheme = darkColorScheme(
        primary = seaTeal,
            primaryContainer = seaTeal, onPrimaryContainer = seaNavy,
            secondaryContainer = surfaceRaised, onSecondaryContainer = brightText,
            surfaceContainer = deepBlue, surfaceContainerHigh = surfaceRaised,
            surfaceContainerHighest = surfaceRaised, surfaceContainerLow = deepBlue,
        onPrimary = androidx.compose.ui.graphics.Color(0xFF03252B),
        secondary = androidx.compose.ui.graphics.Color(0xFF83E2DC),
        tertiary = androidx.compose.ui.graphics.Color(0xFFFFC58A),
        background = seaNavy,
        surface = deepBlue,
        surfaceVariant = surfaceRaised,
        onSurfaceVariant = steelBlue,
        onBackground = brightText,
        onSurface = brightText,
        outline = androidx.compose.ui.graphics.Color(0xFF29475A),
        outlineVariant = androidx.compose.ui.graphics.Color(0xFF1D394D)
    )) {
        Scaffold(
            containerColor = seaNavy,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
containerColor = seaNavy,
                        titleContentColor = brightText,
                        actionIconContentColor = seaTeal
                    ),
                    title = { Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
Icon(Icons.Default.Anchor,null,Modifier.size(32.dp),tint=seaTeal)
                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
Text("WorkHelper", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
                        }
                    } },
                    actions = {
                        IconButton(onClick = { tab = 4 }) { Icon(Icons.Default.Settings, "Настройки") }
if(tab!=0)                         IconButton(onClick = { assistantText = ""; assistantCommand = null; assistantMessage = "Скажи, что нужно сделать."; assistantOpen = true }) {
                            Icon(Icons.Default.Mic, "Морской помощник")
                        }
                    }
                )
            },
            bottomBar = {
                NavigationBar(containerColor = seaNavy, contentColor = seaTeal, tonalElevation = 0.dp) {
                    listOf("Главная", "Табель", "Работы", "Склад").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index, onClick = { if (marineSoundsEnabled && tab != index) playMarineSound("sonar"); tab = index },
                            icon = { Icon(when(index) { 0 -> Icons.Default.Home; 1 -> Icons.Default.CalendarMonth; 2 -> Icons.Default.Work; else -> Icons.Default.Inventory2 }, label) },
                            label = { Text(label, fontWeight = if (tab == index) FontWeight.SemiBold else FontWeight.Normal) },
                            colors = NavigationBarItemDefaults.colors(selectedIconColor = seaTeal, selectedTextColor = seaTeal, indicatorColor = androidx.compose.ui.graphics.Color(0xFF113534), unselectedIconColor = androidx.compose.ui.graphics.Color(0xFF9EB6C5), unselectedTextColor = androidx.compose.ui.graphics.Color(0xFF9EB6C5))
                        )
                    }
                }
            },
        ) { padding ->
            Column(Modifier.fillMaxSize().background(seaNavy).padding(padding).padding(horizontal = 14.dp, vertical = 8.dp).then(if(tab != 2) Modifier.verticalScroll(key(tab) { rememberScrollState() }) else Modifier)) {
                when(tab) {
                    0 -> {
                        val earnedAll = shifts.sumOf { it.hours * it.rate }
                        val paidAll = payments.sumOf { it.amount }
                        val balance = earnedAll - paidAll
                val monthKey = homeMonth.takeLast(7)
                val period = shifts.filter { it.date.endsWith(".$monthKey") }
                val hours = period.sumOf { it.hours }
                val earned = period.sumOf { it.rate * it.hours }
                val goalKey = "target_$monthKey"
                var goal by remember(monthKey) { mutableLongStateOf(prefs.getLong(goalKey,0L)) }
                val fraction = if(goal>0) (earned/goal).coerceIn(0.0,1.0).toFloat() else 0f
                val fill by animateFloatAsState(fraction,tween(if(motion) 420 else 0),label="goal")
                val animated by animateFloatAsState(balance.toFloat(),tween(if(motion) 450 else 0),label="balance")
                fun price(amount:Double) = if(hidden) "••••" else money(amount)
                val panel = RoundedCornerShape(20.dp)
                val outline = androidx.compose.foundation.BorderStroke(1.dp,Color(0xFF233745))
                Column(verticalArrangement=Arrangement.spacedBy(12.dp)) {
                    Surface(shape=panel,color=Color(0xFF042131),border=outline) {
                        Box(Modifier.fillMaxWidth()) {
                            val drift = if(motion) {
                                val loop = rememberInfiniteTransition(label="ocean")
                                val value by loop.animateFloat(-1f,1f,infiniteRepeatable(tween(4200),RepeatMode.Reverse),label="drift")
                                value
                            } else 0f
                            Box(Modifier.matchParentSize(),contentAlignment=Alignment.CenterEnd) {
                                androidx.compose.foundation.Image(
                                    painter=androidx.compose.ui.res.painterResource(R.drawable.arctic),
                                    contentDescription=null,contentScale=androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier=Modifier.fillMaxHeight().fillMaxWidth(.65f).graphicsLayer {
                                        scaleX=1.05f; scaleY=1.05f
                                        translationY=drift*size.height*.018f
                                        translationX=-drift*size.width*.012f
                                    })
                            }
                            Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                                0f to Color(0xFF031C2A),.37f to Color(0xFF031C2A),
                                .57f to Color(0xCA031C2A),.79f to Color.Transparent)))
                            Column(Modifier.fillMaxWidth().padding(16.dp,8.dp,12.dp,20.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text(if(balance<0) "Переплата" else "К получению",fontWeight=FontWeight.SemiBold)
                                    IconButton(onClick={ hidden=!hidden; prefs.edit().putBoolean("home_hidden",hidden).apply() }) {
                                        Icon(if(hidden) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                            if(hidden) "Показать суммы" else "Скрыть суммы на главной")
                                    }
                                }
                                val figure=price(kotlin.math.abs(if(animated==balance.toFloat()) balance else animated.toDouble()))
                                Text(figure,fontSize=if(figure.length>9) 26.sp else 34.sp,lineHeight=38.sp,fontWeight=FontWeight.ExtraBold)
                                Spacer(Modifier.height(14.dp))
                                HorizontalDivider(Modifier.fillMaxWidth(.59f),color=Color(0x557AABBD))
                                Spacer(Modifier.height(12.dp))
                                Row(Modifier.fillMaxWidth(.72f),horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                    listOf("Начислено" to earnedAll,"Выплачено" to paidAll).forEach { (name,value) ->
                                        Column(Modifier.weight(1f)) {
                                            Text(name,color=steelBlue,fontSize=12.sp)
                                            Text(price(value),fontSize=if(price(value).length>9) 13.sp else 15.sp,fontWeight=FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Row(horizontalArrangement=Arrangement.spacedBy(9.dp)) {
                        Button(onClick={ editingShiftIndex=-1; shiftDate=today(); shiftHours=""; shiftNote=""; showShiftDialog=true },
                            modifier=Modifier.weight(1f).heightIn(min=56.dp),shape=RoundedCornerShape(16.dp)) {
                            Icon(Icons.Default.Add,null); Spacer(Modifier.width(7.dp))
                            Text("Добавить смену",fontWeight=FontWeight.Bold,fontSize=17.sp)
                        }
                        FilledIconButton(onClick={ assistantText=""; assistantCommand=null; assistantMessage="Скажи, что нужно сделать."; assistantOpen=true },
                            modifier=Modifier.size(56.dp),shape=RoundedCornerShape(16.dp),
                            colors=IconButtonDefaults.filledIconButtonColors(containerColor=surfaceRaised,contentColor=brightText)) {
                            Icon(Icons.Default.Mic,"Голосовой помощник")
                        }
                    }
key(timerId) {
    ShiftClock(prefs,hourlyRate,hidden){ date,hoursDone,locked ->
        timerRate=locked
        editingShiftIndex=-1
        shiftDate=date
        shiftHours=if(hoursDone>0) String.format(Locale.US,"%.4f",hoursDone) else ""
        shiftNote="Таймер"
        showShiftDialog=true
    }
}
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(SimpleDateFormat("LLLL yyyy",Locale("ru")).format(parseDate(homeMonth)?:Date()).replaceFirstChar { it.uppercase() },
                            Modifier.weight(1f),fontSize=20.sp,fontWeight=FontWeight.Bold)
                        IconButton({ homeMonth=shiftMonth(homeMonth,-1) }) { Icon(Icons.Default.ChevronLeft,"Предыдущий месяц") }
                        IconButton({ homeMonth=shiftMonth(homeMonth,1) }) { Icon(Icons.Default.ChevronRight,"Следующий месяц") }
                    }
                    Surface(shape=panel,color=deepBlue,border=outline) {
                        Column(Modifier.fillMaxWidth().padding(15.dp)) {
                            Row {
                                listOf(formatHours(hours)+" ч" to "Отработано",period.size.toString() to "Смен",price(hourlyRate) to "В час").forEach { (value,title) ->
                                    Column(Modifier.weight(1f),horizontalAlignment=Alignment.CenterHorizontally) {
                                        Text(value,fontWeight=FontWeight.Bold,fontSize=if(value.length>6) 17.sp else 22.sp)
                                        Text(title,color=steelBlue,fontSize=13.sp)
                                    }
                                }
                            }
                            Spacer(Modifier.height(14.dp))
                            HorizontalDivider()
                            Column(Modifier.fillMaxWidth().clickable { goalDraft=if(goal==0L) "" else goal.toString() }.padding(top=13.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Text("Цель месяца",Modifier.weight(1f),fontWeight=FontWeight.Bold)
                                    Text(if(goal==0L) "Задать" else if(hidden) "•••" else "${(fraction*100).toInt()}%",color=seaTeal,fontWeight=FontWeight.Bold)
                                    Icon(Icons.Default.ChevronRight,null,tint=seaTeal)
                                }
                                if(goal>0 && !hidden) {
                                    Spacer(Modifier.height(9.dp))
                                    LinearProgressIndicator(progress={fill},modifier=Modifier.fillMaxWidth().height(8.dp),trackColor=Color(0xFF304954))
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(if(goal>0) price(earned)+" из "+price(goal.toDouble()) else "За месяц начислено "+price(earned),color=steelBlue,fontSize=13.sp)
                            }
                        }
                    }
if(analytics) MonthReview(shifts,homeMonth,hidden)
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text("Последние смены",Modifier.weight(1f),fontWeight=FontWeight.Bold,fontSize=19.sp)
                        TextButton(onClick={ calendarMonth=homeMonth; selectedCalendarDate=if(homeMonth.takeLast(7)==today().takeLast(7)) today() else shiftMonth(homeMonth,0); showShiftCalendar=true; tab=1 }) { Text("Табель →") }
                    }
                    if(period.isEmpty()) Text("В этом месяце смен пока нет",color=steelBlue)
                    period.asReversed().sortedByDescending { parseDate(it.date)?.time ?: 0L }.take(3).forEach { item ->
                        Surface(shape=RoundedCornerShape(16.dp),color=deepBlue,border=outline) {
                            Row(Modifier.fillMaxWidth().padding(13.dp),verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(11.dp)) {
                                Surface(color=Color(0xFF093B40),shape=RoundedCornerShape(11.dp)) {
                                    Icon(Icons.Default.Schedule,null,Modifier.padding(9.dp),tint=seaTeal)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(parseDate(item.date)?.let { SimpleDateFormat("d MMMM",Locale("ru")).format(it) }?:item.date,fontWeight=FontWeight.Bold)
                                    Text(formatHours(item.hours)+" ч · "+price(item.rate)+"/ч",fontSize=12.sp,color=steelBlue)
                                }
                                Text(price(item.hours*item.rate),fontWeight=FontWeight.Bold,modifier=Modifier.widthIn(max=125.dp))
                            }
                        }
                    }
                    OutlinedButton(onClick={ editingWorkIndex=-1; tab=2; workDate=today(); workVessel=""; workType=""; workMaterial=""; workQuantity=""; workUnit="м²"; workHours=""; workNote=""; showWorkDialog=true },modifier=Modifier.fillMaxWidth()) { Text("Записать работу") }
Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
    FilledTonalButton(onClick={editingPaymentIndex=-1;paymentDate=today();paymentAmount="";paymentNote="";showPaymentDialog=true},modifier=Modifier.weight(1f)) {
        Icon(Icons.Default.Payments,null); Spacer(Modifier.width(5.dp)); Text("Выплата")
    }
    OutlinedButton(onClick={rateInput=hourlyRate.toString(); showRateDialog=true},modifier=Modifier.weight(1f)) {
        Icon(Icons.Default.Edit,null); Spacer(Modifier.width(5.dp)); Text("Ставка")
    }
}
if(!hidden) {
                        val weekEarned = shifts.filter { isInCurrentWeek(it.date) }.sumOf { it.hours * it.rate }
 Text("Текущая неделя · ${money(weekEarned)}",style=MaterialTheme.typography.bodyMedium)
                        if(payments.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text("Последние выплаты", style=MaterialTheme.typography.titleMedium, fontWeight=FontWeight.SemiBold)
                            payments.indices.reversed().forEach { index ->
                                val p=payments[index]
                                Card(shape=RoundedCornerShape(10.dp), modifier=Modifier.fillMaxWidth().padding(vertical=3.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(10.dp)) {
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Text("${p.date}${if(p.note.isNotBlank()) " · ${p.note}" else ""}", Modifier.weight(1f), style=MaterialTheme.typography.bodySmall)
                                            Text(money(p.amount), fontWeight=FontWeight.SemiBold)
                                        }
                                        Row(horizontalArrangement=Arrangement.End, modifier=Modifier.fillMaxWidth()) {
                                            TextButton(onClick={
                                                editingPaymentIndex=index; paymentDate=p.date; paymentAmount=p.amount.toString()
                                                paymentNote=p.note; showPaymentDialog=true
                                            }) { Icon(Icons.Default.Edit, null); Text("Изменить") }
                                            TextButton(onClick={deletePaymentIndex=index}) { Icon(Icons.Default.Delete, null); Text("Удалить") }
                                        }
                                    }
                                }
                            }
                        }
                        Text("За всё время · ${shifts.size} смен · ${formatHours(shifts.sumOf { it.hours })} ч",color=steelBlue)
                        if(entries.isNotEmpty()) EntryList(entries.takeLast(3).reversed())
                    }
                    Spacer(Modifier.height(12.dp))
                }
                goalDraft?.let { draft ->
                    val target=draft.toLongOrNull() ?: 0L
                    AlertDialog(onDismissRequest={goalDraft=null},title={Text("Цель на $monthKey")},
                        text={ OutlinedTextField(value=draft,onValueChange={ v -> if(v.length<=9 && v.all { it.isDigit() }) goalDraft=v },
                            label={Text("Цель в ₽ · очисти для сброса")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true) },
                        confirmButton={TextButton(enabled=draft.isBlank() || target>0,onClick={goal=target; if(target==0L) prefs.edit().remove(goalKey).apply() else prefs.edit().putLong(goalKey,target).apply(); goalDraft=null}){Text("Сохранить")}},
                        dismissButton={TextButton(onClick={goalDraft=null}){Text("Отмена")}})
                }
                    }
                    1 -> {
                        Row(Modifier.fillMaxWidth(), verticalAlignment=Alignment.CenterVertically) {
                            Text("Табель", Modifier.weight(1f),fontSize=24.sp,fontWeight=FontWeight.Bold)
TextButton(onClick={showShiftCalendar=true;calendarMonth=today();selectedCalendarDate=today()}) { Icon(Icons.Default.Today,null); Text(" Сегодня") }
                        }
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                                SegmentedButton(selected=showShiftCalendar,onClick={showShiftCalendar=true},shape=SegmentedButtonDefaults.itemShape(0,2)) { Text("Календарь") }
                                SegmentedButton(selected=!showShiftCalendar,onClick={showShiftCalendar=false},shape=SegmentedButtonDefaults.itemShape(1,2)) { Text("Список") }
                        }
                        Spacer(Modifier.height(9.dp))
                        if (showShiftCalendar) {
                            ShiftCalendar(
                                monthDate=calendarMonth,
                                shifts=shifts,
                                selectedDate=selectedCalendarDate,
                                onDateSelected={ date ->
                                    selectedCalendarDate=date
                                    shiftDate=date
                                    shiftHours=""
                                    shiftNote=""
                                    editingShiftIndex=-1
                                    if(shifts.any { it.date==date }) dayOpen=true else showShiftDialog=true
                                },
onMonthChange={ delta ->
    val next=shiftMonth(calendarMonth,delta)
    calendarMonth=next
    selectedCalendarDate=if(next.takeLast(7)==today().takeLast(7)) today() else next
},
                                onToday={ selectedCalendarDate=today(); calendarMonth=today() },
                                cycleEnabled=cycleEnabled,
                                cycleWorkDays=cycleWorkDays,
                                cycleRestDays=cycleRestDays,
                                cycleStartDate=cycleStartDate
                            )
                        } else {
                            Text("Все смены", style=MaterialTheme.typography.titleSmall, fontWeight=FontWeight.SemiBold)
                            if(shifts.isEmpty()) Text("Пока нет смен. Нажми «Добавить смену».", Modifier.padding(vertical=12.dp), color=MaterialTheme.colorScheme.onSurfaceVariant)
else shifts.indices.reversed().sortedByDescending { parseDate(shifts[it].date)?.time ?: 0L }.forEach { index ->
                                val s=shifts[index]
                                Card(shape=RoundedCornerShape(12.dp), modifier=Modifier.fillMaxWidth().padding(vertical=3.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp)) {
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(s.date, fontWeight=FontWeight.SemiBold)
                                                Text("${formatHours(s.hours)} ч", style=MaterialTheme.typography.bodySmall)
                                                if(s.note.isNotBlank()) Text(s.note, style=MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Row(horizontalArrangement=Arrangement.End, modifier=Modifier.fillMaxWidth()) {
                                            TextButton(onClick={
                                                editingShiftIndex=index; shiftDate=s.date; shiftHours=s.hours.toString()
                                                shiftNote=s.note; showShiftDialog=true
                                            }) { Icon(Icons.Default.Edit, null); Text("Изменить") }
                                            TextButton(onClick={deleteShiftIndex=index}) { Icon(Icons.Default.Delete, null); Text("Удалить") }
                                        }
                                    }
                                }
                            }
                        }
Spacer(Modifier.height(10.dp))
Surface(shape=RoundedCornerShape(18.dp),color=deepBlue) {
 Column(Modifier.fillMaxWidth().padding(14.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text("График вахты", style=MaterialTheme.typography.titleMedium, fontWeight=FontWeight.SemiBold)
                                Text(if(cycleEnabled) "Цикл: $cycleWorkDays рабочих / $cycleRestDays выходных" else "Автоматический график выключен",
                                    style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick={
                                cycleEnabledInput=cycleEnabled; cycleWorkInput=cycleWorkDays.toString()
                                cycleRestInput=cycleRestDays.toString(); cycleStartInput=cycleStartDate
                                showCycleDialog=true
                            }) { Icon(Icons.Default.Tune, null); Text("Настроить") }
                        }
 }
}
                    }
                    else -> {
                        if (tab == 2) {
                            val filteredWork = workRecords.withIndex().filter { indexed ->
                                val w = indexed.value
                                val query = workSearch.trim()
                                val matchesSearch = query.isBlank() || listOf(w.vessel, w.workType, w.material, w.note).any { it.contains(query, ignoreCase = true) }
                                val matchesUnit = workUnitFilter == "Все единицы" || w.unit == workUnitFilter
                                matchesSearch && matchesUnit && isWorkRecordInPeriod(w.date, workPeriod)
                            }
                            val filteredTotals = filteredWork.groupBy { it.value.unit }.mapValues { entry -> entry.value.sumOf { it.value.quantity } }
                            val filteredHours = filteredWork.sumOf { it.value.hours }
                            val groupedWork = filteredWork.groupBy { it.value.date }.toList().sortedByDescending { parseDate(it.first)?.time ?: 0L }
                            val availableUnits = listOf("Все единицы") + workRecords.map { it.unit }.distinct().sorted()
                            // Keep the entire journal scrollable even when totals fill the screen.
                            LazyColumn(
                                modifier = Modifier.fillMaxSize().consumeWindowInsets(padding).imePadding(),
                                verticalArrangement = Arrangement.spacedBy(7.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                item(key = "work_summary") {
                                    Column(Modifier.fillMaxWidth()) {
                                        Card(
                                            modifier=Modifier.fillMaxWidth(),
                                            shape=RoundedCornerShape(22.dp),
                                            colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)
                                        ) {
                                            Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                                                Surface(shape=RoundedCornerShape(15.dp), color=MaterialTheme.colorScheme.surfaceVariant) {
                                                    Box(Modifier.size(48.dp), contentAlignment=Alignment.Center) { Text("⚓", style=MaterialTheme.typography.headlineMedium) }
                                                }
                                                Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(2.dp)) {
                                                    Text("ЖУРНАЛ МОНТАЖА", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.secondary, fontWeight=FontWeight.Bold)
                                                    Text("Выполненные работы", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                                                    Text("Объёмы · материалы · время", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                FilledTonalButton(onClick={
                                                    editingWorkIndex=-1; workDate=today(); workVessel=""; workType=""; workMaterial=""
                                                    workQuantity=""; workUnit="м²"; workHours=""; workNote=""; showWorkDialog=true
                                                }) { Icon(Icons.Default.Add, null); Text("Запись") }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        OutlinedButton(
                                            onClick={dailyReportDate=today(); showDailyReportDialog=true},
                                            modifier=Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Default.Description, null)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Сформировать отчёт за день")
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                            StatCard("Записей", filteredWork.size.toString(), Modifier.weight(1f))
                                            StatCard("Часов", formatHours(filteredHours), Modifier.weight(1f))
                                        }
                                        if (filteredTotals.isNotEmpty()) {
                                            Spacer(Modifier.height(8.dp))
                                            Card(shape=RoundedCornerShape(14.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surfaceVariant)) {
                                                Column(Modifier.fillMaxWidth().padding(11.dp), verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                                    Text("ОБЪЁМ ЗА ВЫБРАННЫЙ ПЕРИОД", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.secondary, fontWeight=FontWeight.Bold)
                                                    filteredTotals.forEach { (unit, total) ->
                                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                                            Text(unit, Modifier.weight(1f), style=MaterialTheme.typography.bodySmall)
                                                            Text(formatHours(total), fontWeight=FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                item(key = "work_filters") {
                                    Column(Modifier.fillMaxWidth()) {
                                        OutlinedTextField(
                                            value=workSearch, onValueChange={workSearch=it}, modifier=Modifier.fillMaxWidth(),
                                            singleLine=true, label={Text("Поиск: судно, работа, материал")},
                                            leadingIcon={Icon(Icons.Default.Search,null)},
                                            trailingIcon={if(workSearch.isNotBlank()) IconButton(onClick={workSearch=""}) { Icon(Icons.Default.Close,"Очистить") }}
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        Row(horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                                            listOf("Все","Сегодня","Неделя","Месяц").forEach { period ->
                                                FilterChip(selected=workPeriod==period, onClick={workPeriod=period}, label={Text(period)})
                                            }
                                        }
                                        var unitMenuExpanded by remember { mutableStateOf(false) }
                                        Box {
                                            OutlinedButton(onClick={unitMenuExpanded=true}) {
                                                Icon(Icons.Default.FilterList,null); Spacer(Modifier.width(6.dp)); Text(workUnitFilter)
                                            }
                                            DropdownMenu(expanded=unitMenuExpanded, onDismissRequest={unitMenuExpanded=false}) {
                                                availableUnits.forEach { unit ->
                                                    DropdownMenuItem(text={Text(unit)}, onClick={workUnitFilter=unit;unitMenuExpanded=false})
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(7.dp))
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Text("Журнал операций", Modifier.weight(1f), style=MaterialTheme.typography.titleMedium, fontWeight=FontWeight.Bold)
                                            Text("${filteredWork.size} из ${workRecords.size}", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                                if (filteredWork.isEmpty()) {
                                    item(key = "work_empty") {
                                        Card(shape=RoundedCornerShape(16.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                                            Column(Modifier.fillMaxWidth().padding(22.dp), horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                                Text("🛳️", style=MaterialTheme.typography.displaySmall)
                                                Text(if(workRecords.isEmpty()) "Журнал пока пуст" else "Ничего не найдено", fontWeight=FontWeight.Bold, style=MaterialTheme.typography.titleMedium)
                                                Text(if(workRecords.isEmpty()) "Добавь первую запись о монтаже изоляции." else "Измени поиск или фильтры, чтобы увидеть записи.", color=MaterialTheme.colorScheme.onSurfaceVariant, style=MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                    }
                                }
                                groupedWork.forEach { (date, records) ->
                                    item(key="work_date_${date}") {
                                        Text(date, Modifier.fillMaxWidth().padding(top=5.dp, bottom=1.dp), style=MaterialTheme.typography.labelMedium, color=MaterialTheme.colorScheme.secondary, fontWeight=FontWeight.Bold)
                                    }
                                    items(records, key={ "work_${it.index}" }) { indexed ->
                                        val index=indexed.index
                                        val w=indexed.value
                                        Card(shape=RoundedCornerShape(15.dp), colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.surface)) {
                                            Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement=Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment=Alignment.CenterVertically) {
                                                    Column(Modifier.weight(1f), verticalArrangement=Arrangement.spacedBy(1.dp)) {
                                                        Text(w.vessel.ifBlank { "Без названия судна" }, fontWeight=FontWeight.Bold, style=MaterialTheme.typography.titleSmall)
                                                        Text(w.workType.ifBlank { "Вид работ не указан" }, style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                    Surface(shape=RoundedCornerShape(9.dp), color=MaterialTheme.colorScheme.surfaceVariant) {
                                                        Column(Modifier.padding(horizontal=10.dp, vertical=6.dp), horizontalAlignment=Alignment.End) {
                                                            Text(formatHours(w.quantity), fontWeight=FontWeight.Bold, color=MaterialTheme.colorScheme.secondary)
                                                            Text(w.unit, style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(5.dp)) {
                                                    if(w.material.isNotBlank()) Text(w.material, Modifier.weight(1f), style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                    Text("${formatHours(w.hours)} ч", style=MaterialTheme.typography.labelMedium, color=MaterialTheme.colorScheme.secondary, fontWeight=FontWeight.SemiBold)
                                                }
                                                if(w.note.isNotBlank()) Text(w.note, style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                                Row(horizontalArrangement=Arrangement.End, modifier=Modifier.fillMaxWidth()) {
                                                    TextButton(onClick={
                                                        editingWorkIndex=index; workDate=w.date; workVessel=w.vessel; workType=w.workType
                                                        workMaterial=w.material; workQuantity=w.quantity.toString(); workUnit=w.unit
                                                        workHours=w.hours.toString(); workNote=w.note; showWorkDialog=true
                                                    }) { Icon(Icons.Default.Edit,null); Text("Изменить") }
                                                    TextButton(onClick={deleteWorkIndex=index}) { Icon(Icons.Default.Delete,null); Text("Удалить") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else if (tab == 3) {
                            val filteredStock = stockItems.withIndex().filter { it.value.name.contains(stockSearch, ignoreCase=true) }
                            val lowCount = stockItems.count { it.minimum > 0 && it.quantity <= it.minimum }
                            Row(verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text("СКЛАД МАТЕРИАЛОВ", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.secondary, fontWeight=FontWeight.Bold, letterSpacing=1.sp)
                                    Text("Остатки и запасы", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                                    Text("${stockItems.size} позиций · ${lowCount} требуют пополнения", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                FilledTonalButton(onClick={stockName="";stockQuantity="";stockUnit="шт.";stockMinimum="0";stockNote="";editingStockIndex=-1;showStockDialog=true}) {
                                    Icon(Icons.Default.Add, null); Spacer(Modifier.width(4.dp)); Text("Материал")
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                                StatCard("Позиций на складе", stockItems.size.toString(), Modifier.weight(1f))
                                StatCard("Нужно пополнить", lowCount.toString(), Modifier.weight(1f))
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(value=stockSearch,onValueChange={stockSearch=it},modifier=Modifier.fillMaxWidth(),singleLine=true,
                                label={Text("Поиск по материалам")},leadingIcon={Icon(Icons.Default.Search,null)})
                            Spacer(Modifier.height(8.dp))
                            if(filteredStock.isEmpty()) {
                                Card { Column(Modifier.fillMaxWidth().padding(20.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.Inventory2,null,tint=MaterialTheme.colorScheme.secondary,modifier=Modifier.size(32.dp))
                                    Text("Склад пока пуст",fontWeight=FontWeight.Bold)
                                    Text("Добавь материал, укажи остаток и минимальный запас.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                } }
                            } else filteredStock.forEach { indexed ->
                                val item=indexed.value
                                Card(shape=RoundedCornerShape(14.dp),modifier=Modifier.fillMaxWidth().padding(vertical=3.dp)) {
                                    Column(Modifier.fillMaxWidth().padding(12.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            Column(Modifier.weight(1f)) {
                                                Text(item.name,fontWeight=FontWeight.SemiBold)
                                                if(item.note.isNotBlank()) Text(item.note,style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Column(horizontalAlignment=Alignment.End) {
                                                Text("${formatHours(item.quantity)} ${item.unit}",fontWeight=FontWeight.Bold,color=MaterialTheme.colorScheme.secondary)
                                                if(item.minimum>0) Text("Мин.: ${formatHours(item.minimum)}",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                        Row(verticalAlignment=Alignment.CenterVertically) {
                                            if(item.minimum>0 && item.quantity<=item.minimum) {
                                                AssistChip(onClick={},label={Text("Низкий остаток")},leadingIcon={Icon(Icons.Default.Warning,null)})
                                            } else Text("Остаток в норме",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.secondary)
                                            Spacer(Modifier.weight(1f))
                                            TextButton(onClick={
                                                editingStockIndex=indexed.index;stockName=item.name;stockQuantity=item.quantity.toString();stockUnit=item.unit
                                                stockMinimum=item.minimum.toString();stockNote=item.note;showStockDialog=true
                                            }) { Icon(Icons.Default.Edit,null);Text("Изменить") }
                                            TextButton(onClick={confirmStock=indexed.index}) { Icon(Icons.Default.Delete,null);Text("Удалить") }
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
                                Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)) {
                                    Text("ПАРАМЕТРЫ ПРИЛОЖЕНИЯ",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.secondary,fontWeight=FontWeight.Bold,letterSpacing=1.sp)
                                    Text("Настройки", style=MaterialTheme.typography.headlineMedium, fontWeight=FontWeight.ExtraBold)
                                    Text("Ставка, график и отчёты",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Surface(shape=RoundedCornerShape(16.dp),color=MaterialTheme.colorScheme.surfaceVariant) {
                                    Box(Modifier.size(48.dp),contentAlignment=Alignment.Center) { Icon(Icons.Default.Settings,null,tint=MaterialTheme.colorScheme.secondary,modifier=Modifier.size(25.dp)) }
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Card { Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
Text("WorkHelper 4.0",fontWeight=FontWeight.Bold)
Text("Цвет акцента",style=MaterialTheme.typography.bodyMedium)
Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
    listOf("Мята","Лёд","Песок").forEachIndexed{i,name->
        FilterChip(selected=accent==i,onClick={accent=i;prefs.edit().putInt("accent",i).apply()},label={Text(name)})
    }
}
Row(verticalAlignment=Alignment.CenterVertically){
    Text("Аналитика месяца",Modifier.weight(1f))
    Switch(checked=analytics,onCheckedChange={analytics=it;prefs.edit().putBoolean("analytics",it).apply()})
}
Row(verticalAlignment=Alignment.CenterVertically) {
    Text("Заставка с ледоколом", Modifier.weight(1f))
    Switch(checked=introEnabled,onCheckedChange={ introEnabled=it; prefs.edit().putBoolean("intro_enabled",it).apply() })
}
Row(verticalAlignment=Alignment.CenterVertically) {
    Text("Анимации на главной", Modifier.weight(1f))
    Switch(checked=motion,onCheckedChange={ motion=it; prefs.edit().putBoolean("home_motion",it).apply() })
}
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Icon(Icons.Default.VolumeUp,null,tint=MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Морские звуки",fontWeight=FontWeight.SemiBold)
                                        Text("Сонар, корабельный звон и гудок",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Switch(checked=marineSoundsEnabled,onCheckedChange={
                                        marineSoundsEnabled=it
                                        prefs.edit().putBoolean("marine_sounds_enabled",it).apply()
                                        if(it) playMarineSound("bell")
                                    })
                                }
                                if(marineSoundsEnabled) {
                                    TextButton(onClick={playMarineSound("wave");playMarineSound("bell")}) {
                                        Icon(Icons.Default.Waves,null); Spacer(Modifier.width(6.dp)); Text("Проверить звуки")
                                    }
                                }
                            } }
                            Card { Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Icon(Icons.Default.Backup,null,tint=MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text("Резервная копия",fontWeight=FontWeight.SemiBold)
                                        Text("Сохрани табель, работы, выплаты и склад в один файл",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Button(onClick={backupExport.launch("WorkHelper_backup_${today().replace('.','_')}.json")},modifier=Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.SaveAlt,null); Spacer(Modifier.width(8.dp)); Text("Создать резервную копию")
                                }
OutlinedButton(onClick={recovery=true},modifier=Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Restore,null); Spacer(Modifier.width(8.dp)); Text("Восстановить из файла")
                                }
                                Text("Храни копию отдельно от телефона. Восстановление заменит текущие данные приложения данными из выбранного файла.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            } }
                            Spacer(Modifier.height(12.dp))
                            Spacer(Modifier.height(12.dp))
                            Card { Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Icon(Icons.Default.Payments,null,tint=MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) { Text("Часовая ставка",fontWeight=FontWeight.SemiBold);Text("${money(hourlyRate)} за час",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                                    TextButton(onClick={rateInput=hourlyRate.toString();showRateDialog=true}) { Text("Изменить") }
                                }
                                HorizontalDivider()
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Icon(Icons.Default.CalendarMonth,null,tint=MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) { Text("График вахты",fontWeight=FontWeight.SemiBold);Text(if(cycleEnabled) "${cycleWorkDays}/${cycleRestDays} · с ${cycleStartDate}" else "Выключен",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                                    TextButton(onClick={cycleEnabledInput=cycleEnabled;cycleWorkInput=cycleWorkDays.toString();cycleRestInput=cycleRestDays.toString();cycleStartInput=cycleStartDate;showCycleDialog=true}) { Text("Настроить") }
                                }
                            } }
                            Spacer(Modifier.height(12.dp))
                            Card { Column(Modifier.fillMaxWidth().padding(13.dp),verticalArrangement=Arrangement.spacedBy(7.dp)) {
                                Row(verticalAlignment=Alignment.CenterVertically) {
                                    Icon(Icons.Default.Description,null,tint=MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(8.dp))
                                    Column(Modifier.weight(1f)) { Text("Отчёты Excel",fontWeight=FontWeight.SemiBold);Text("Табель, работы, выплаты и склад",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant) }
                                }
                                var reportPay by remember { mutableStateOf(false) }
var reportStock by remember { mutableStateOf(false) }
var reportMonth by remember { mutableStateOf(false) }
Row(verticalAlignment=Alignment.CenterVertically){Checkbox(reportMonth,{reportMonth=it});Text("Только "+homeMonth.takeLast(7)+" · месяц с главной")}
Row(verticalAlignment=Alignment.CenterVertically){Checkbox(reportPay,{reportPay=it});Text("Включить ставку и выплаты")}
Row(verticalAlignment=Alignment.CenterVertically){Checkbox(reportStock,{reportStock=it});Text("Включить текущие остатки")}
Button(onClick={
    fun matches(d:String)=!reportMonth || d.takeLast(7)==homeMonth.takeLast(7)
    shareExcelReport(context,shifts.filter{matches(it.date)}, workRecords.filter{matches(it.date)},payments.filter{matches(it.date)},stockItems,reportPay,reportStock)
},modifier=Modifier.fillMaxWidth()) {
                                    Icon(Icons.Default.Share,null);Spacer(Modifier.width(8.dp));Text("Сформировать и поделиться")
                                }
                                Text("Отчёт откроется в Excel или совместимом приложении. Можно отправить его через Telegram, почту и другие приложения.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            } }
                            Spacer(Modifier.height(12.dp))
                            Card { Column(Modifier.fillMaxWidth().padding(14.dp)) {
                                Text("WorkHelper 4.0",fontWeight=FontWeight.SemiBold)
                                Text("Судовой журнал · Личный учёт",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            } }
                        }
                    }
                }
            }
        }


        if (assistantOpen) AlertDialog(
            onDismissRequest = { assistantOpen = false },
            title = { Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(10.dp))
                Column { Text("Морской помощник", fontWeight = FontWeight.Bold); Text("ГОЛОСОВОЕ УПРАВЛЕНИЕ", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary) }
            } },
            text = { Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.Mic, null, modifier = Modifier.size(30.dp), tint = MaterialTheme.colorScheme.secondary)
                        Text("Говори естественно", fontWeight = FontWeight.SemiBold)
                        Text("Добавь смену 12 часов · Сколько осталось получить?", style = MaterialTheme.typography.bodySmall)
                        Button(onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                                .putExtra(RecognizerIntent.EXTRA_PROMPT, "Скажите команду")
                            runCatching { speech.launch(intent) }.onFailure { assistantMessage = "Распознавание речи недоступно. Введи команду вручную." }
                        }, modifier = Modifier.fillMaxWidth()) { Icon(Icons.Default.Mic, null); Spacer(Modifier.width(6.dp)); Text("Начать говорить") }
                    }
                }
                OutlinedTextField(value = assistantText, onValueChange = { assistantText = it; assistantCommand = null },
                    modifier = Modifier.fillMaxWidth(), label = { Text("Текст команды") }, minLines = 2, maxLines = 3)
                OutlinedButton(onClick = { assistantCommand = parseVoiceCommand(assistantText); assistantMessage = assistantCommand?.summary ?: "" },
                    enabled = assistantText.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Распознать команду") }
                Card { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("ОТВЕТ ПОМОЩНИКА", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(assistantMessage)
                    if (assistantCommand?.type == "query") {
                        val earned = shifts.sumOf { it.hours * it.rate }
                        val paid = payments.sumOf { it.amount }
                        val resultText = when (assistantCommand?.unit) {
                            "balance" -> "Остаток: " + money(earned-paid)
                            "earned" -> "Начислено: " + money(earned)
                            "hours" -> "Часов: " + formatHours(shifts.sumOf { it.hours })
                            "month" -> "За месяц: " + money(shifts.filter { isInCurrentMonth(it.date) }.sumOf { it.hours * it.rate })
                            else -> ""
                        }
                        Text(resultText, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                } }
                Text("Примеры: «Добавь смену 12 часов» · «Запиши выплату 15000» · «Сколько заработал за месяц?»", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } },
            confirmButton = {
                val cmd = assistantCommand
                if (cmd != null && cmd.type in listOf("shift", "work", "payment")) TextButton(onClick = {
                    when (cmd.type) {
                        "shift" -> { tab=1; shiftDate=today(); shiftHours=cmd.number?.toString() ?: ""; shiftNote=""; editingShiftIndex=-1; showShiftDialog=true }
                        "payment" -> { tab=0; paymentDate=today(); paymentAmount=cmd.number?.toString() ?: ""; paymentNote=""; editingPaymentIndex=-1; showPaymentDialog=true }
                        "work" -> { tab=2; workDate=today(); workVessel=""; workType=assistantText; workMaterial=""; workQuantity=cmd.number?.toString() ?: ""; workUnit=cmd.unit.ifBlank { "м²" }; workHours=""; workNote=""; editingWorkIndex=-1; showWorkDialog=true }
                    }
                    assistantOpen=false
                }) { Text("Продолжить и проверить") }
                else TextButton(onClick = { assistantOpen=false }) { Text("Закрыть") }
            },
            dismissButton = { TextButton(onClick = { assistantOpen=false }) { Text("Отмена") } }
        )
        if (deleteWorkIndex >= 0) AlertDialog(
            onDismissRequest={deleteWorkIndex=-1},
            title={Text("Удалить запись?")},
            text={Text("Запись будет удалена из журнала судовой изоляции.")},
            confirmButton={TextButton(onClick={
                workRecords=workRecords.filterIndexed { index, _ -> index!=deleteWorkIndex }
                saveWorkRecords()
                deleteWorkIndex=-1
            }) { Text("Удалить") }},
            dismissButton={TextButton(onClick={deleteWorkIndex=-1}) { Text("Отмена") }}
        )
if(confirmStock>=0) AlertDialog(onDismissRequest={confirmStock=-1},title={Text("Удалить материал?")},text={Text(stockItems[confirmStock].name)},
 confirmButton={TextButton(onClick={stockItems=stockItems.filterIndexed{i,_->i!=confirmStock};saveStockItems();confirmStock=-1}){Text("Удалить")}},
 dismissButton={TextButton(onClick={confirmStock=-1}){Text("Отмена")}})
if(recovery) AlertDialog(onDismissRequest={recovery=false},title={Text("Заменить записи из копии?")},text={Text("Сохрани текущие записи перед импортом. После выбора файла приложение заменит данные.")},
 confirmButton={TextButton(onClick={recovery=false;backupImport.launch(arrayOf("application/json","text/*"))}){Text("Выбрать файл")}},
 dismissButton={TextButton(onClick={recovery=false}){Text("Отмена")}})
        if(showStockDialog) AlertDialog(
            onDismissRequest={showStockDialog=false;editingStockIndex=-1},
            title={Text(if(editingStockIndex>=0) "Изменить материал" else "Новый материал")},
            text={Column(Modifier.fillMaxWidth().heightIn(max=420.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                CatalogPicker("Материал / изделие", stockName, marineMaterialCatalog) { selected -> stockName = selected; if (selected.isNotBlank()) stockUnit = defaultStockUnit(selected) }
                if (stockName.isBlank() || stockName !in marineMaterialCatalog) {
                    OutlinedTextField(value=stockName,onValueChange={stockName=it},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Своё наименование")})
                }
                OutlinedTextField(value=stockQuantity,onValueChange={stockQuantity=it.replace(',','.')},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Текущий остаток")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                Row(horizontalArrangement=Arrangement.spacedBy(5.dp)) { listOf("шт.","кг","м","м²","рулон","упак.").forEach { u -> FilterChip(selected=stockUnit==u,onClick={stockUnit=u},label={Text(u)}) } }
                OutlinedTextField(value=stockMinimum,onValueChange={stockMinimum=it.replace(',','.')},modifier=Modifier.fillMaxWidth(),singleLine=true,label={Text("Минимальный остаток")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal))
                OutlinedTextField(value=stockNote,onValueChange={stockNote=it},modifier=Modifier.fillMaxWidth(),label={Text("Примечание")},minLines=1,maxLines=2)
            }},
            confirmButton={TextButton(onClick={
                val q=stockQuantity.toDoubleOrNull();val min=stockMinimum.toDoubleOrNull()
                if(stockName.isNotBlank() && q!=null && q.isFinite() && q>=0 && min!=null && min.isFinite() && min>=0) {
                    val item=StockItem(stockName.trim(),q,stockUnit,min,stockNote.trim())
                    stockItems=if(editingStockIndex>=0) stockItems.toMutableList().also { it[editingStockIndex]=item } else stockItems+item
                    saveStockItems();showStockDialog=false;editingStockIndex=-1
                } else warn("Проверь название, остаток и минимум")
            }) { Text("Сохранить") }},
            dismissButton={TextButton(onClick={showStockDialog=false;editingStockIndex=-1}) { Text("Отмена") }}
        )
        if (showDailyReportDialog) AlertDialog(
            onDismissRequest={showDailyReportDialog=false},
            title={Text("Рабочий отчёт за день")},
            text={
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    Text("Выбери дату. Отчёт соберёт смены и записи о выполненных работах за этот день.")
                    DatePickerButton("Дата отчёта", dailyReportDate) { dailyReportDate=it }
                }
            },
            confirmButton={TextButton(onClick={
                if(validDate(dailyReportDate)) {
                    shareDailyWorkReport(context,dailyReportDate,shifts,workRecords)
                    showDailyReportDialog=false
                }
            }) { Text("Сформировать") }},
            dismissButton={TextButton(onClick={showDailyReportDialog=false}) { Text("Отмена") }}
        )
        if (showWorkDialog) AlertDialog(
            onDismissRequest={showWorkDialog=false; editingWorkIndex=-1},
            title={Text(if(editingWorkIndex>=0) "Изменить запись" else "Новая изоляционная работа")},
            text={
                Column(Modifier.fillMaxWidth().heightIn(max=440.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    DatePickerButton("Дата", workDate) { workDate=it }
                    OutlinedTextField(value=workVessel,onValueChange={workVessel=it},modifier=Modifier.fillMaxWidth(),label={Text("Судно / помещение")},singleLine=true)
                    CatalogPicker("Вид работ", workType, marineWorkCatalog) { workType = it }
                    if (workType.isBlank() || workType !in marineWorkCatalog) {
                        OutlinedTextField(value=workType,onValueChange={workType=it},modifier=Modifier.fillMaxWidth(),label={Text("Свой вид работ")},singleLine=true)
                    }
                    CatalogPicker("Материал", workMaterial, marineMaterialCatalog) { selected -> workMaterial = selected; if (selected.isNotBlank()) workUnit = defaultWorkUnit(selected) }
                    if (workMaterial.isBlank() || workMaterial !in marineMaterialCatalog) {
                        OutlinedTextField(value=workMaterial,onValueChange={workMaterial=it},modifier=Modifier.fillMaxWidth(),label={Text("Свой материал")},singleLine=true)
                    }
                    OutlinedTextField(value=workQuantity,onValueChange={workQuantity=it.replace(',', '.')},modifier=Modifier.fillMaxWidth(),label={Text("Объём")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
                    Text("Единица измерения")
                    Row(horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                        listOf("м²","пог. м","шт.","сегм.").forEach { unit ->
                            FilterChip(selected=workUnit==unit,onClick={workUnit=unit},label={Text(unit)})
                        }
                    }
                    OutlinedTextField(value=workHours,onValueChange={workHours=it.replace(',', '.')},modifier=Modifier.fillMaxWidth(),label={Text("Затрачено часов")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
                    OutlinedTextField(value=workNote,onValueChange={workNote=it},modifier=Modifier.fillMaxWidth(),label={Text("Примечание")})
                }
            },
            confirmButton={TextButton(onClick={
                val q=workQuantity.toDoubleOrNull()
                val h=workHours.toDoubleOrNull() ?: if(workHours.isBlank()) 0.0 else -1.0
                if(validDate(workDate) && workVessel.isNotBlank() && workType.isNotBlank() && q!=null && q.isFinite() && q>0 && h in 0.0..24.0) {
                    val updated=WorkRecord(workDate,workVessel.trim(),workType.trim(),workMaterial.trim(),q,workUnit,h,workNote.trim())
                    workRecords=if(editingWorkIndex>=0) workRecords.toMutableList().also { it[editingWorkIndex]=updated } else workRecords+updated
                    editingWorkIndex=-1
                    saveWorkRecords()
                    if (marineSoundsEnabled && editingWorkIndex < 0) playMarineSound("bell")
                    showWorkDialog=false
                } else warn("Проверь судно, вид работы, объём и часы")
            }) { Text("Сохранить") }},
            dismissButton={TextButton(onClick={showWorkDialog=false;editingWorkIndex=-1}) { Text("Отмена") }}
        )
        if(showRateDialog) AlertDialog(
            onDismissRequest={showRateDialog=false},
            title={Text("Изменить часовую ставку")},
            text={
                Column(verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value=rateInput,onValueChange={rateInput=it.replace(',', '.')},label={Text("Ставка за час, ₽")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
                    Text("Новая ставка будет применяться только к новым сменам. Старые смены сохранят прежнюю ставку.")
                }
            },
            confirmButton={TextButton(onClick={
                val newRate=rateInput.toDoubleOrNull()
                if(newRate!=null && newRate>0 && newRate<=1000000) {
                    hourlyRate=newRate
                    prefs.edit().putFloat("hourly_rate",newRate.toFloat()).apply()
                    showRateDialog=false
                } else warn("Ставка должна быть больше нуля и не выше 1 000 000 ₽")
            }) { Text("Сохранить") }},
            dismissButton={TextButton(onClick={showRateDialog=false}) { Text("Отмена") }}
        )
        if (dayOpen && !showShiftDialog && deleteShiftIndex < 0) {
            val rows = shifts.withIndex().filter { it.value.date==selectedCalendarDate }.reversed()
            AlertDialog(
                onDismissRequest={dayOpen=false},
                title={
                    Column {
                        Text(parseDate(selectedCalendarDate)?.let {
                            SimpleDateFormat("d MMMM yyyy",Locale("ru")).format(it)
                        } ?: selectedCalendarDate,fontWeight=FontWeight.Bold)
                        Text("Смен: ${rows.size}  ·  Всего: ${formatHours(rows.sumOf { it.value.hours })} ч",
                            style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.primary)
                    }
                },
                text={
                    Column(Modifier.fillMaxWidth().heightIn(max=360.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement=Arrangement.spacedBy(8.dp)) {
                        if(cycleEnabled) {
                            val planned=isPlannedWorkDay(selectedCalendarDate, cycleStartDate, cycleWorkDays, cycleRestDays)
                            Text(if(planned) "По графику: рабочий день" else "По графику: выходной")
                        }
                        rows.forEach { row ->
                            val item=row.value
                            HorizontalDivider()
                            Text(formatHours(item.hours)+" ч",fontSize=20.sp,fontWeight=FontWeight.Bold)
                            if(item.note.isNotBlank()) Text(item.note)
                            Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween) {
                                TextButton(onClick={
                                    editingShiftIndex=row.index
                                    shiftDate=item.date
                                    shiftHours=item.hours.toString()
                                    shiftNote=item.note
                                    showShiftDialog=true
                                }) { Text("Изменить") }
                                TextButton(onClick={deleteShiftIndex=row.index}) {
                                    Text("Удалить",color=MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                },
                confirmButton={
                    Button(onClick={
                        editingShiftIndex=-1
                        shiftDate=selectedCalendarDate
                        shiftHours=""
                        shiftNote=""
                        showShiftDialog=true
                    }) { Text("Добавить ещё") }
                },
                dismissButton={TextButton(onClick={dayOpen=false}) { Text("Закрыть") }}
            )
        }
        if(deleteShiftIndex >= 0) AlertDialog(
            onDismissRequest={deleteShiftIndex=-1},
            title={Text("Удалить смену?")},
            text={val item=shifts[deleteShiftIndex]; Text("${item.date} · ${formatHours(item.hours)} ч. Удалить эту запись?")},
            confirmButton={TextButton(onClick={
                shifts=shifts.filterIndexed { index, _ -> index!=deleteShiftIndex }
                saveShifts()
                if(shifts.none { it.date==selectedCalendarDate }) dayOpen=false
                deleteShiftIndex=-1
            }) { Text("Удалить") }},
            dismissButton={TextButton(onClick={deleteShiftIndex=-1}) { Text("Отмена") }}
        )
        if(deletePaymentIndex >= 0) AlertDialog(
            onDismissRequest={deletePaymentIndex=-1},
            title={Text("Удалить выплату?")},
            text={Text("Выплата будет удалена, а остаток к получению пересчитан.")},
            confirmButton={TextButton(onClick={
                payments=payments.filterIndexed { index, _ -> index!=deletePaymentIndex }
                savePayments()
                deletePaymentIndex=-1
            }) { Text("Удалить") }},
            dismissButton={TextButton(onClick={deletePaymentIndex=-1}) { Text("Отмена") }}
        )
        if(showCycleDialog) AlertDialog(
            onDismissRequest={showCycleDialog=false},
            title={Text("График вахты")},
            text={
                Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Автоматически отмечать дни", fontWeight=FontWeight.SemiBold)
                            Text("Рабочие и выходные по повторяющемуся циклу", style=MaterialTheme.typography.bodySmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked=cycleEnabledInput,onCheckedChange={cycleEnabledInput=it})
                    }
                    OutlinedTextField(value=cycleWorkInput,onValueChange={cycleWorkInput=it.filter(Char::isDigit).take(2)},
                        label={Text("Рабочих дней подряд")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true)
                    OutlinedTextField(value=cycleRestInput,onValueChange={cycleRestInput=it.filter(Char::isDigit).take(2)},
                        label={Text("Выходных дней подряд")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Number),singleLine=true)
                    DatePickerButton("Первый день рабочего цикла",cycleStartInput) { cycleStartInput=it }
                    Text("Примеры: 15/15, 20/10, 30/15. Укажи дату, с которой начинается рабочая часть цикла.",
                        style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            confirmButton={TextButton(onClick={
                val work=cycleWorkInput.toIntOrNull()
                val rest=cycleRestInput.toIntOrNull()
                if(work!=null && rest!=null && work in 1..90 && rest in 1..90 && validDate(cycleStartInput)) {
                    cycleEnabled=cycleEnabledInput
                    cycleWorkDays=work
                    cycleRestDays=rest
                    cycleStartDate=cycleStartInput
                    prefs.edit().putBoolean("cycle_enabled",cycleEnabled)
                        .putInt("cycle_work_days",work).putInt("cycle_rest_days",rest)
                        .putString("cycle_start_date",cycleStartDate).apply()
                    showCycleDialog=false
                }
            }) { Text("Сохранить") }},
            dismissButton={TextButton(onClick={showCycleDialog=false}) { Text("Отмена") }}
        )
        if(showShiftDialog) AlertDialog(
            onDismissRequest={timerRate=null;showShiftDialog=false; editingShiftIndex=-1}, title={Text(if(editingShiftIndex>=0) "Изменить смену" else "Новая смена")},
            text={
                Column(Modifier.fillMaxWidth().heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    DatePickerButton("Дата смены", shiftDate) { shiftDate = it }
                    if(tab==1 && cycleEnabled) Text(if(isPlannedWorkDay(shiftDate, cycleStartDate, cycleWorkDays, cycleRestDays)) "По графику: рабочий день" else "По графику: выходной",style=MaterialTheme.typography.bodySmall)
Row(horizontalArrangement=Arrangement.spacedBy(6.dp)){
    listOf(8,10,12).forEach { h -> OutlinedButton(onClick={shiftHours=h.toString()}) { Text("$h ч") } }
}
if(shifts.any{it.date==shiftDate}) Text("На эту дату уже записано "+formatHours(shifts.filter{it.date==shiftDate}.sumOf{it.hours})+" ч",style=MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value=shiftHours,onValueChange={shiftHours=it.replace(',', '.')},modifier=Modifier.fillMaxWidth(),label={Text("Отработано часов")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
                    OutlinedTextField(value=shiftNote,onValueChange={shiftNote=it},modifier=Modifier.fillMaxWidth(),label={Text("Примечание (необязательно)")},singleLine=true)
                    if(tab!=1) Text("Начисление: ${money((shiftHours.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)*(timerRate ?: hourlyRate))}",color=MaterialTheme.colorScheme.secondary)
                }
            },
            confirmButton={TextButton(onClick={
                val h=shiftHours.toDoubleOrNull()

                if(validDate(shiftDate) && h!=null && fitsDay(shifts,shiftDate,editingShiftIndex,h)) {
                    val isNewShift = editingShiftIndex < 0
                    val updated=Shift(shiftDate,h,shiftNote.trim(),if(editingShiftIndex>=0) shifts[editingShiftIndex].rate else (timerRate ?: hourlyRate))
                    shifts=if(editingShiftIndex>=0) shifts.toMutableList().also { it[editingShiftIndex]=updated } else shifts+updated
                    if(tab==1) {
                        selectedCalendarDate=shiftDate
                        calendarMonth=shiftDate
                        dayOpen=false
                    }
                    editingShiftIndex=-1
                    saveShifts()
if(timerRate!=null){
    prefs.edit().remove("clock_start").remove("clock_time").remove("clock_rate").remove("clock_date").apply()
    timerId++
    timerRate=null
}
feedback.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                    if (isNewShift && marineSoundsEnabled) playShipHorn()
                    showShiftDialog=false
                } else warn("Проверь часы. Суммарно за сутки допустимо до 24 ч")
            }) { Text("Сохранить") }},
            dismissButton={TextButton(onClick={timerRate=null;showShiftDialog=false; editingShiftIndex=-1}) { Text("Отмена") }}
        )
        if(showPaymentDialog) AlertDialog(
            onDismissRequest={showPaymentDialog=false; editingPaymentIndex=-1}, title={Text(if(editingPaymentIndex>=0) "Изменить выплату" else "Новая выплата")},
            text={
                Column(Modifier.fillMaxWidth().heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    DatePickerButton("Дата выплаты", paymentDate) { paymentDate = it }
                    OutlinedTextField(value=paymentAmount,onValueChange={paymentAmount=it.replace(',', '.')},modifier=Modifier.fillMaxWidth(),label={Text("Сумма, ₽")},keyboardOptions=KeyboardOptions(keyboardType=KeyboardType.Decimal),singleLine=true)
                    OutlinedTextField(value=paymentNote,onValueChange={paymentNote=it},modifier=Modifier.fillMaxWidth(),label={Text("Примечание (необязательно)")},singleLine=true)
                }
            },
            confirmButton={TextButton(onClick={
                val a=paymentAmount.toDoubleOrNull()
                if(validDate(paymentDate) && a!=null && a.isFinite() && a>0) {
                    val updated=Payment(paymentDate,a,paymentNote.trim())
                    payments=if(editingPaymentIndex>=0) payments.toMutableList().also { it[editingPaymentIndex]=updated } else payments+updated
                    editingPaymentIndex=-1
                    savePayments()
                    if (marineSoundsEnabled && editingPaymentIndex < 0) playMarineSound("metal")
                    showPaymentDialog=false
                } else warn("Введи сумму больше нуля")
            }) { Text("Сохранить") }},
            dismissButton={TextButton(onClick={showPaymentDialog=false; editingPaymentIndex=-1}) { Text("Отмена") }}
        )
        if(showAdd) AlertDialog(
            onDismissRequest={showAdd=false}, title={Text("Новая запись · $kind")},
            text={
                Column(Modifier.heightIn(max=360.dp).verticalScroll(rememberScrollState()),verticalArrangement=Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value=title,onValueChange={title=it},label={Text("Название / операция")})
                    OutlinedTextField(value=detail,onValueChange={detail=it},label={Text("Часы, объём, материал, сумма…")})
                    DatePickerButton("Дата записи", entryDate) { entryDate = it }
                }
            },
            confirmButton={TextButton(onClick={
                if(title.isNotBlank()) { entries=entries+Entry(kind,title.trim(),detail.trim(),entryDate); saveEntries(); showAdd=false }
            }) { Text("Сохранить") }},
            dismissButton={TextButton(onClick={showAdd=false}) { Text("Отмена") }}
        )
    }
}

@Composable
fun ShiftCalendar(
    monthDate: String,
    shifts: List<Shift>,
    selectedDate: String,
    onDateSelected: (String) -> Unit,
    onMonthChange: (Int) -> Unit,
    onToday: () -> Unit,
    cycleEnabled: Boolean,
    cycleWorkDays: Int,
    cycleRestDays: Int,
    cycleStartDate: String
) {
    val monthCalendar = Calendar.getInstance().apply {
        time = parseDate(monthDate) ?: Date()
        set(Calendar.DAY_OF_MONTH, 1)
    }
    val monthLabel = SimpleDateFormat("LLLL yyyy", Locale("ru")).format(monthCalendar.time)
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale("ru")) else it.toString() }
    val firstOffset = (monthCalendar.get(Calendar.DAY_OF_WEEK) + 5) % 7
    val daysInMonth = monthCalendar.getActualMaximum(Calendar.DAY_OF_MONTH)
    val cells = (List(firstOffset) { 0 } + (1..daysInMonth).toList()).toMutableList()
    while (cells.size % 7 != 0) cells.add(0)
    val hoursByDate = shifts.groupBy { it.date }.mapValues { entry -> entry.value.sumOf { it.hours } }
    val teal = MaterialTheme.colorScheme.secondary
    val todayDate = today()
    val monthKey = SimpleDateFormat("MM.yyyy", Locale("ru")).format(monthCalendar.time)
    val monthShifts = shifts.filter { it.date.endsWith(".$monthKey") }
    val monthHours = monthShifts.sumOf { it.hours }

val swipe = Modifier.pointerInput(monthKey) {
    var distance = 0f
    val threshold = 48.dp.toPx()
    detectHorizontalDragGestures(
        onDragStart={distance=0f},
        onDragEnd={if(kotlin.math.abs(distance)>=threshold) onMonthChange(if(distance<0) 1 else -1)},
        onHorizontalDrag={ change,amount -> change.consume(); distance+=amount }
    )
}
Surface(modifier=Modifier.fillMaxWidth().then(swipe),shape=RoundedCornerShape(22.dp),
    color=MaterialTheme.colorScheme.surface,
    border=androidx.compose.foundation.BorderStroke(1.dp,MaterialTheme.colorScheme.outlineVariant)) {
 Column(Modifier.fillMaxWidth().padding(10.dp),verticalArrangement=Arrangement.spacedBy(5.dp)) {
            Row(verticalAlignment=Alignment.CenterVertically) {
                IconButton(onClick={onMonthChange(-1)}) { Icon(Icons.Default.ChevronLeft, "Предыдущий месяц") }
                Column(Modifier.weight(1f), horizontalAlignment=Alignment.CenterHorizontally) {
                    Text(monthLabel, style=MaterialTheme.typography.titleMedium, fontWeight=FontWeight.Bold)
                }
                IconButton(onClick={onMonthChange(1)}) { Icon(Icons.Default.ChevronRight, "Следующий месяц") }
            }
Surface(shape=RoundedCornerShape(14.dp),color=Color(0xFF093540)) {
    Row(Modifier.fillMaxWidth().padding(12.dp),verticalAlignment=Alignment.CenterVertically) {
        listOf("Смен" to monthShifts.size.toString(),"Часов" to formatHours(monthHours),"Часов за смену" to (if(monthShifts.isEmpty()) "—" else formatHours(monthHours/monthShifts.size)+" ч")).forEachIndexed { index, pair ->
            Column(Modifier.weight(if(index==2) 1.8f else 1f),horizontalAlignment=Alignment.CenterHorizontally) {
                Text(pair.first,color=Color(0xFFB4CFD8),style=MaterialTheme.typography.labelMedium)
                Text(pair.second,fontWeight=FontWeight.Bold,fontSize=if(pair.second.length>9) 15.sp else 18.sp,
                    color=if(index==2) MaterialTheme.colorScheme.primary else Color.White)
            }
        }
    }
}
Spacer(Modifier.height(3.dp))
            Row(horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                listOf("ПН","ВТ","СР","ЧТ","ПТ","СБ","ВС").forEach { day ->
                    Box(Modifier.weight(1f), contentAlignment=Alignment.Center) {
                        Text(day, style=MaterialTheme.typography.labelSmall, color=if(day=="СБ" || day=="ВС") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight=FontWeight.Bold)
                    }
                }
            }

            cells.chunked(7).forEach { week ->
                Row(horizontalArrangement=Arrangement.spacedBy(3.dp)) {
                    week.forEach { day ->
                        if (day==0) {
                            Spacer(Modifier.weight(1f).height(40.dp))
                        } else {
                            val date = String.format(Locale("ru"), "%02d.%02d.%04d", day, monthCalendar.get(Calendar.MONTH)+1, monthCalendar.get(Calendar.YEAR))
                            val selected = date==selectedDate
                            val worked = hoursByDate[date]
                            val plannedWork = cycleEnabled && isPlannedWorkDay(date,cycleStartDate,cycleWorkDays,cycleRestDays)
                            val isToday = date==todayDate
                            val dayOfWeek = Calendar.getInstance().apply { time=parseDate(date) ?: Date() }.get(Calendar.DAY_OF_WEEK)
                            val weekend = dayOfWeek==Calendar.SATURDAY || dayOfWeek==Calendar.SUNDAY
                            val holiday = isRussianHoliday(date)
                            val dayColor = when {
                                selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                holiday -> MaterialTheme.colorScheme.error
                                weekend -> MaterialTheme.colorScheme.tertiary
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                            Surface(
                                modifier=Modifier.weight(1f).heightIn(min=48.dp).clickable { onDateSelected(date) },
                                shape=RoundedCornerShape(10.dp),
 border = if (isToday && !selected) androidx.compose.foundation.BorderStroke(1.dp, teal) else null,
                                color=when {
                                    selected -> MaterialTheme.colorScheme.primaryContainer
worked!=null -> Color(0xFF10423F)
plannedWork -> Color(0xFF1E364E)
                                    holiday -> MaterialTheme.colorScheme.error.copy(alpha=0.10f)
                                    weekend -> MaterialTheme.colorScheme.tertiary.copy(alpha=0.08f)
                                    isToday -> MaterialTheme.colorScheme.surfaceVariant
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            ) {
                                Column(horizontalAlignment=Alignment.CenterHorizontally, verticalArrangement=Arrangement.Center) {
                                    Text(day.toString(), fontWeight=if(selected || isToday || holiday) FontWeight.Bold else FontWeight.Medium,
                                        color=dayColor)
                                    if (worked!=null) {
                                        Text("${formatHours(worked)}ч", style=MaterialTheme.typography.labelSmall,
                                            color=if(selected) MaterialTheme.colorScheme.onPrimaryContainer else teal, fontSize=10.sp, maxLines=1)
                                    } else if(plannedWork) {
                                        Text("ПЛАН", style=MaterialTheme.typography.labelSmall,
                                            color=if(selected) MaterialTheme.colorScheme.onPrimaryContainer else Color(0xFF9CD2FF), fontSize=10.sp, maxLines=1)
                                    } else {
                                        Spacer(Modifier.height(3.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(bottom=2.dp), horizontalArrangement=Arrangement.spacedBy(12.dp), verticalAlignment=Alignment.CenterVertically) {
                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(4.dp)))
                    Text("Выходной", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(7.dp).background(MaterialTheme.colorScheme.error, RoundedCornerShape(4.dp)))
                    Text("Праздник РФ", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(6.dp)) {
                Surface(Modifier.size(8.dp), shape=RoundedCornerShape(4.dp), color=MaterialTheme.colorScheme.primary) {}
                Text("Есть смена", style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.onSurfaceVariant)
                if(cycleEnabled) {
                    Surface(Modifier.size(8.dp),shape=RoundedCornerShape(4.dp),color=Color(0xFF9CD2FF)) {}
                    Text("План",style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick=onToday) { Text("Сегодня") }
            }
Text("Нажми на дату, чтобы открыть смены",Modifier.align(Alignment.CenterHorizontally),style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

fun isPlannedWorkDay(date: String, cycleStartDate: String, workDays: Int, restDays: Int): Boolean {
    val target = parseDate(date) ?: return false
    val start = parseDate(cycleStartDate) ?: return false
    if(workDays<=0 || restDays<=0) return false
    val utc = java.util.TimeZone.getTimeZone("UTC")
    fun dayNumber(value: Date): Long {
        val cal=Calendar.getInstance(utc,Locale.US).apply {
            time=value
            set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0); set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0)
        }
        return cal.timeInMillis / 86400000L
    }
    val offset=dayNumber(target)-dayNumber(start)
    val cycleLength=workDays+restDays
    return Math.floorMod(offset,cycleLength.toLong()) < workDays
}

fun shiftMonth(value: String, delta: Int): String {
    val calendar = Calendar.getInstance().apply {
        time = parseDate(value) ?: Date()
        set(Calendar.DAY_OF_MONTH, 1)
        add(Calendar.MONTH, delta)
    }
    return SimpleDateFormat("dd.MM.yyyy", Locale("ru")).format(calendar.time)
}

@Composable
fun DatePickerButton(label: String, date: String, onDateSelected: (String) -> Unit) {
    val context = LocalContext.current
    OutlinedButton(onClick = {
        val initial = parseDate(date) ?: Date()
        val calendar = Calendar.getInstance().apply { time = initial }
        DatePickerDialog(
            context,
            { _, year, month, day ->
                onDateSelected(String.format(Locale("ru"), "%02d.%02d.%04d", day, month + 1, year))
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }, modifier = Modifier.fillMaxWidth()) {
        Icon(Icons.Default.CalendarMonth, contentDescription = null)
        Spacer(Modifier.width(8.dp))
        Text("$label: $date")
    }
}

@Composable
fun SummaryLine(label:String,value:String,emphasize:Boolean=false) {
    Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically) {
        Text(label,Modifier.weight(1f),style=MaterialTheme.typography.bodyMedium)
        Text(value,fontWeight=if(emphasize) FontWeight.Bold else FontWeight.Medium,color=if(emphasize) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurface)
    }
}
@Composable
fun StatCard(label:String,value:String,modifier:Modifier=Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.fillMaxWidth().padding(13.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = if (value.length > 9) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}
@Composable
fun EntryList(entries:List<Entry>) {
    if(entries.isEmpty()) Box(Modifier.fillMaxWidth().padding(20.dp),contentAlignment=Alignment.Center) {
        Text("Здесь появятся последние записи.", color=MaterialTheme.colorScheme.onSurfaceVariant)
    } else Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        entries.forEach { e ->
            Card(shape=RoundedCornerShape(12.dp)) {
                Column(Modifier.fillMaxWidth().padding(horizontal=11.dp, vertical=9.dp), verticalArrangement=Arrangement.spacedBy(3.dp)) {
                    Row(verticalAlignment=Alignment.CenterVertically) {
                        Text(e.title,Modifier.weight(1f),fontWeight=FontWeight.SemiBold,style=MaterialTheme.typography.bodyMedium)
                        SuggestionChip(onClick={},label={Text(e.type,style=MaterialTheme.typography.labelSmall)})
                    }
                    if(e.detail.isNotBlank()) Text(e.detail,style=MaterialTheme.typography.bodySmall)
                    Text(e.date,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}


private fun playMarineSound(kind: String) {
    Thread {
        val sampleRate = 44100
        val duration = when (kind) { "sonar" -> 0.72; "wave" -> 1.25; "metal" -> 0.48; else -> 1.05 }
        val count = (sampleRate * duration).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val value = when (kind) {
                "sonar" -> {
                    val first = kotlin.math.sin(2.0 * Math.PI * 920.0 * t) * kotlin.math.exp(-t * 5.2)
                    val echoT = (t - 0.24).coerceAtLeast(0.0)
                    val echo = if (t >= 0.24) kotlin.math.sin(2.0 * Math.PI * 1320.0 * echoT) * kotlin.math.exp(-echoT * 6.5) * 0.42 else 0.0
                    (first + echo) * 0.34
                }
                "wave" -> {
                    val swell = 0.5 + 0.5 * kotlin.math.sin(2.0 * Math.PI * 0.8 * t)
                    val wash = kotlin.math.sin(2.0 * Math.PI * 73.0 * t) * 0.28 +
                        kotlin.math.sin(2.0 * Math.PI * 97.0 * t) * 0.18 +
                        kotlin.math.sin(2.0 * Math.PI * 131.0 * t) * 0.12
                    val texture = kotlin.math.sin(2.0 * Math.PI * 317.0 * t) * kotlin.math.sin(2.0 * Math.PI * 23.0 * t) * 0.08
                    (wash + texture) * swell * (1.0 - t / duration) * 0.55
                }
                "metal" -> {
                    val decay = kotlin.math.exp(-t * 8.0)
                    (kotlin.math.sin(2.0 * Math.PI * 740.0 * t) * 0.5 +
                        kotlin.math.sin(2.0 * Math.PI * 1110.0 * t) * 0.28 +
                        kotlin.math.sin(2.0 * Math.PI * 1480.0 * t) * 0.14) * decay * 0.42
                }
                else -> {
                    val decay = kotlin.math.exp(-t * 2.8)
                    (kotlin.math.sin(2.0 * Math.PI * 620.0 * t) * 0.5 +
                        kotlin.math.sin(2.0 * Math.PI * 930.0 * t) * 0.32 +
                        kotlin.math.sin(2.0 * Math.PI * 1240.0 * t) * 0.18) * decay * 0.38
                }
            }
            val fadeIn = (t / 0.025).coerceIn(0.0, 1.0)
            val fadeOut = ((duration - t) / 0.08).coerceIn(0.0, 1.0)
            samples[i] = (value * fadeIn * fadeOut * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        var track: AudioTrack? = null
        try {
            val minBuffer = AudioTrack.getMinBufferSize(sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            track = AudioTrack.Builder()
                .setAudioAttributes(AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .setAudioFormat(AudioFormat.Builder().setSampleRate(sampleRate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT).build())
                .setBufferSizeInBytes(maxOf(minBuffer, samples.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC).build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((duration * 1000).toLong() + 120)
        } catch (_: Exception) {
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }.start()
}

private fun playShipHorn() {
    Thread {
        val sampleRate = 44100
        val durationSeconds = 1.6
        val count = (sampleRate * durationSeconds).toInt()
        val samples = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val fadeIn = (t / 0.12).coerceIn(0.0, 1.0)
            val fadeOut = ((durationSeconds - t) / 0.28).coerceIn(0.0, 1.0)
            val envelope = fadeIn * fadeOut
            val fundamental = kotlin.math.sin(2.0 * Math.PI * 110.0 * t)
            val secondTone = kotlin.math.sin(2.0 * Math.PI * 146.83 * t)
            val harmonics = 0.22 * kotlin.math.sin(2.0 * Math.PI * 220.0 * t)
            val value = (fundamental * 0.42 + secondTone * 0.42 + harmonics) * envelope * 0.72
            samples[i] = (value * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        var track: AudioTrack? = null
        try {
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
            )
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuffer, samples.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            Thread.sleep((durationSeconds * 1000).toLong() + 150)
        } catch (_: Exception) {
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
        }
    }.start()
}


fun parseVoiceCommand(raw: String): VoiceCommand {
    val t = raw.lowercase(Locale("ru")).replace("ё","е")
    val digits=t.replace(Regex("""(?<=\d)[\s\u00A0\u202F]+(?=\d{3}(?!\d))"""),"")
    val matches=Regex("""(?<!\d)\d+(?:[,.]\d+)?(?![\dа-яa-z])""").findAll(digits).toList()
    val duration=Regex("""(\d+(?:[,.]\d+)?)\s*(?:час[а-я]*|ч\b)(?:\s*(\d{1,2})\s*мин[а-я]*)?""").find(digits)
    val n=if(duration!=null && ("смен" in t || "отработал" in t)){
        val h=duration.groupValues[1].replace(',','.').toDoubleOrNull()
        val mins=duration.groupValues[2].toIntOrNull() ?: 0
        if(h!=null && mins<60) h+mins/60.0 else null
    } else matches.singleOrNull()?.value?.replace(',','.')?.toDoubleOrNull()
    val unit = when { t.contains("погон") || t.contains("метров") && !t.contains("квадрат") -> "пог. м"; t.contains("сегмент") -> "сегм."; t.contains("штук") -> "шт."; else -> "м²" }
    return when {
        listOf("остаток","осталось получить","баланс").any { t.contains(it) } -> VoiceCommand("query",unit="balance",summary="Проверяю остаток по табелю.")
        listOf("заработал за месяц","начислено за месяц","доход за месяц").any { t.contains(it) } -> VoiceCommand("query",unit="month",summary="Считаю начисления за месяц.")
        listOf("сколько заработал","начислено всего").any { t.contains(it) } -> VoiceCommand("query",unit="earned",summary="Считаю все начисления.")
        listOf("сколько часов","часов всего").any { t.contains(it) } -> VoiceCommand("query",unit="hours",summary="Считаю отработанные часы.")
        listOf("выплат","получил").any { t.contains(it) } -> VoiceCommand("payment",n,summary=if(n!=null) "Подготовлена выплата на " + money(n) + ". Проверь перед сохранением." else "Укажи сумму выплаты.")
        listOf("смен","отработал").any { t.contains(it) } -> VoiceCommand("shift",n,summary=if(n!=null) "Подготовлена смена на " + formatHours(n) + " часов. Проверь перед сохранением." else "Укажи количество часов.")
        listOf("работ","изоляц","монтаж","квадрат","погон","сегмент").any { t.contains(it) } -> VoiceCommand("work",n,unit,if(n!=null) "Подготовлена запись на " + formatHours(n) + " " + unit + ". Заполни судно и проверь поля." else "Подготовлена запись о работе. Заполни судно и объём.")
        else -> VoiceCommand("unknown",summary="Не распознал команду. Скажи, например: «Добавь смену 12 часов».")
    }
}

fun today():String=SimpleDateFormat("dd.MM.yyyy",Locale("ru")).format(Date())
fun money(value:Double):String=String.format(Locale("ru"),"%,.0f ₽",value).replace(',',' ')
fun formatHours(value:Double):String=if(value%1.0==0.0) value.toInt().toString() else String.format(Locale("ru"),"%.2f",value)
fun validDate(value:String):Boolean=runCatching { val f=SimpleDateFormat("dd.MM.yyyy",Locale("ru")); f.isLenient=false; f.parse(value)!=null }.getOrDefault(false)

fun isRussianHoliday(value: String): Boolean {
    val date = parseDate(value) ?: return false
    val calendar = Calendar.getInstance().apply { time=date }
    val month = calendar.get(Calendar.MONTH) + 1
    val day = calendar.get(Calendar.DAY_OF_MONTH)
    return when (month) {
        1 -> day in 1..8
        2 -> day == 23
        3 -> day == 8
        5 -> day == 1 || day == 9
        6 -> day == 12
        11 -> day == 4
        else -> false
    }
}
fun parseDate(value:String):Date?=runCatching { val f=SimpleDateFormat("dd.MM.yyyy",Locale("ru")); f.isLenient=false; f.parse(value) }.getOrNull()

fun isWorkRecordInPeriod(value: String, period: String): Boolean {
    if (period == "Все") return true
    val date = parseDate(value) ?: return false
    return when (period) {
        "Сегодня" -> SimpleDateFormat("dd.MM.yyyy", Locale("ru")).format(date) == today()
        "Неделя" -> isInCurrentWeek(value)
        "Месяц" -> isInCurrentMonth(value)
        else -> true
    }
}

fun isInCurrentMonth(value:String):Boolean {
    val d=parseDate(value) ?: return false
    val c=Calendar.getInstance(); val x=Calendar.getInstance().apply { time=d }
    return c.get(Calendar.YEAR)==x.get(Calendar.YEAR) && c.get(Calendar.MONTH)==x.get(Calendar.MONTH)
}
fun isInCurrentWeek(value:String):Boolean {
    val d=parseDate(value) ?: return false
    val start=Calendar.getInstance().apply { set(Calendar.DAY_OF_WEEK,firstDayOfWeek); set(Calendar.HOUR_OF_DAY,0); set(Calendar.MINUTE,0); set(Calendar.SECOND,0); set(Calendar.MILLISECOND,0) }
    val end=(start.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH,7) }
    return !d.before(start.time) && d.before(end.time)
}
fun loadEntries(raw:String):List<Entry> = runCatching {
    val arr=JSONArray(raw); (0 until arr.length()).map { i -> val o=arr.getJSONObject(i); Entry(o.optString("type"),o.optString("title"),o.optString("detail"),o.optString("date")) }
}.getOrDefault(emptyList())
fun loadShifts(raw:String):List<Shift> = runCatching {
    val arr=JSONArray(raw); (0 until arr.length()).map { i -> val o=arr.getJSONObject(i); Shift(o.optString("date"),o.optDouble("hours"),o.optString("note"),o.optDouble("rate", HOURLY_RATE)) }
}.getOrDefault(emptyList())
fun loadWorkRecords(raw:String):List<WorkRecord> = runCatching {
    val arr=JSONArray(raw)
    (0 until arr.length()).map { i ->
        val o=arr.getJSONObject(i)
        WorkRecord(o.optString("date"),o.optString("vessel"),o.optString("workType"),o.optString("material"),
            o.optDouble("quantity"),o.optString("unit","м²"),o.optDouble("hours"),o.optString("note"))
    }
}.getOrDefault(emptyList())
fun loadStockItems(raw:String):List<StockItem> = runCatching {
    if(raw.isBlank()) emptyList() else {
        val arr=JSONArray(raw);(0 until arr.length()).map { i -> val o=arr.getJSONObject(i);StockItem(o.optString("name"),o.optDouble("quantity"),o.optString("unit","шт."),o.optDouble("minimum"),o.optString("note")) }
    }
}.getOrDefault(emptyList())

fun loadPayments(raw:String):List<Payment> = runCatching {
    val arr=JSONArray(raw); (0 until arr.length()).map { i -> val o=arr.getJSONObject(i); Payment(o.optString("date"),o.optDouble("amount"),o.optString("note")) }
}.getOrDefault(emptyList())


private fun xmlEscape(value: String): String = value.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;").replace("'","&apos;")

private fun shareDailyWorkReport(
    context: android.content.Context,
    date: String,
    shifts: List<Shift>,
    works: List<WorkRecord>
) {
    val dayShifts = shifts.filter { it.date == date }
    val dayWorks = works.filter { it.date == date }
    val totalShiftHours = dayShifts.sumOf { it.hours }
    val totalWorkHours = dayWorks.sumOf { it.hours }
    val earned = dayShifts.sumOf { it.hours * it.rate }
    val materialTotals = dayWorks
        .filter { it.material.isNotBlank() }
        .groupBy { it.material.trim() to it.unit }
        .mapValues { (_, records) -> records.sumOf { it.quantity } }
        .toList()
        .sortedBy { it.first.first.lowercase(Locale("ru")) }

    val report = buildString {
        appendLine("РАБОЧИЙ ОТЧЁТ")
        appendLine("Дата: $date")
        appendLine("Сформировано в приложении WorkHelper")
        appendLine()
        appendLine("1. УЧЁТ РАБОЧЕГО ВРЕМЕНИ")
        if (dayShifts.isEmpty()) appendLine("Смен за этот день нет.")
        else dayShifts.forEachIndexed { index, shift ->
            appendLine("${index + 1}. ${formatHours(shift.hours)} ч · ставка ${money(shift.rate)}/ч · начислено ${money(shift.hours * shift.rate)}")
            if (shift.note.isNotBlank()) appendLine("   Примечание: ${shift.note}")
        }
        appendLine("Итого по сменам: ${formatHours(totalShiftHours)} ч · ${money(earned)}")
        appendLine()
        appendLine("2. ВЫПОЛНЕННЫЕ РАБОТЫ")
        if (dayWorks.isEmpty()) appendLine("Записей о работах за этот день нет.")
        else dayWorks.forEachIndexed { index, work ->
            appendLine("${index + 1}. ${work.vessel.ifBlank { "Судно / помещение не указано" }}")
            appendLine("   Работа: ${work.workType}")
            appendLine("   Объём: ${formatHours(work.quantity)} ${work.unit}")
            if (work.material.isNotBlank()) appendLine("   Материал: ${work.material}")
            if (work.hours > 0) appendLine("   Затрачено: ${formatHours(work.hours)} ч")
            if (work.note.isNotBlank()) appendLine("   Примечание: ${work.note}")
        }
        appendLine("Итого записано работ: ${dayWorks.size} · трудозатраты ${formatHours(totalWorkHours)} ч")
        appendLine()
        appendLine("3. МАТЕРИАЛЫ, УКАЗАННЫЕ В ЗАПИСЯХ")
        if (materialTotals.isEmpty()) appendLine("Материалы не указаны.")
        else materialTotals.forEach { (key, quantity) ->
            appendLine("• ${key.first}: ${formatHours(quantity)} ${key.second}")
        }
        appendLine()
        appendLine("Примечание: объёмы материалов собраны из записей о работах. Это не подтверждённое складское списание.")
    }

    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Рабочий отчёт за $date")
        putExtra(Intent.EXTRA_TEXT, report)
    }
    context.startActivity(Intent.createChooser(send, "Поделиться рабочим отчётом"))
}

internal fun writeWorkbook(file:File,tables:List<Pair<String,List<List<Any>>>>){
    val ns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"
    val rel="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
    val pkg="http://schemas.openxmlformats.org/package/2006/relationships"
    val mime="application/vnd.openxmlformats-officedocument.spreadsheetml"
    java.util.zip.ZipOutputStream(file.outputStream().buffered()).use { zip ->
        fun part(path:String,xml:String){
            zip.putNextEntry(java.util.zip.ZipEntry(path))
            zip.write(xml.toByteArray(Charsets.UTF_8))
            zip.closeEntry()
        }
        val ids=1..tables.size
        part("[Content_Types].xml","""<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="$mime.sheet.main+xml"/>"""+ids.joinToString(""){"""<Override PartName="/xl/worksheets/sheet$it.xml" ContentType="$mime.worksheet+xml"/>"""}+"</Types>")
        part("_rels/.rels","""<Relationships xmlns="$pkg"><Relationship Id="rId1" Type="$rel/officeDocument" Target="xl/workbook.xml"/></Relationships>""")
        part("xl/workbook.xml","""<workbook xmlns="$ns" xmlns:r="$rel"><sheets>"""+ids.joinToString(""){"""<sheet name="${tables[it-1].first}" sheetId="$it" r:id="rId$it"/>"""}+"</sheets></workbook>")
        part("xl/_rels/workbook.xml.rels","""<Relationships xmlns="$pkg">"""+ids.joinToString(""){"""<Relationship Id="rId$it" Type="$rel/worksheet" Target="worksheets/sheet$it.xml"/>"""}+"</Relationships>")
        for(i in ids){
            val rows=tables[i-1].second
            val xml=buildString {
                append("""<worksheet xmlns="$ns"><sheetViews><sheetView workbookViewId="0"><pane ySplit="1" topLeftCell="A2" activePane="bottomLeft" state="frozen"/></sheetView></sheetViews><cols>""")
                rows.first().indices.forEach { j->
                    val width=(rows.maxOf{it[j].toString().length}+4).coerceIn(15,54)
                    append("""<col min="${j+1}" max="${j+1}" width="$width" customWidth="1"/>""")
                }
                append("</cols><sheetData>")
                rows.forEachIndexed { index,row->
                    append("""<row r="${index+1}">""")
                    row.forEachIndexed { j,cell->
                        val addr=('A'+j).toString()+(index+1)
                        if(cell is Number) append("""<c r="$addr"><v>$cell</v></c>""")
                        else append("""<c r="$addr" t="inlineStr"><is><t xml:space="preserve">${xmlEscape(cell.toString().filter{it>=' ' || it=='\n'})}</t></is></c>""")
                    }
                    append("</row>")
                }
                append("</sheetData></worksheet>")
            }
            part("xl/worksheets/sheet$i.xml",xml)
        }
    }
}

private fun shareExcelReport(context: android.content.Context, shifts: List<Shift>, works: List<WorkRecord>, payments: List<Payment>, stock: List<StockItem>, finance:Boolean, includeStock:Boolean) {
    runCatching {
        val earned=shifts.sumOf{it.hours*it.rate}
        val paid=payments.sumOf{it.amount}
        val tables=mutableListOf<Pair<String,List<List<Any>>>>()
        if(finance) tables+="Сводка" to listOf(listOf("Показатель","Значение"),listOf("Начислено, ₽",earned),listOf("Выплачено, ₽",paid),listOf("Остаток, ₽",earned-paid),listOf("Часов",shifts.sumOf{it.hours}))
        if(finance) tables+="Табель" to (listOf(listOf("Дата","Часы","Ставка, ₽/ч","Начислено, ₽","Примечание"))+shifts.map{listOf(it.date,it.hours,it.rate,it.rate*it.hours,it.note)})
        else tables+="Табель" to (listOf(listOf("Дата","Часы"))+shifts.map{listOf(it.date,it.hours)})
        tables+="Работы" to (listOf(listOf("Дата","Судно","Работа","Материал","Объём","Ед.","Часы","Примечание"))+works.map{listOf(it.date,it.vessel,it.workType,it.material,it.quantity,it.unit,it.hours,it.note)})
        if(finance) tables+="Выплаты" to (listOf(listOf("Дата","Сумма, ₽","Примечание"))+payments.map{listOf(it.date,it.amount,it.note)})
        if(includeStock) tables+="Склад" to (listOf(listOf("Материал","Остаток","Ед.","Минимум","Примечание"))+stock.map{listOf(it.name,it.quantity,it.unit,it.minimum,it.note)})
        val dir=File(context.cacheDir,"reports").apply{mkdirs()}
        val file=File(dir,"WorkHelper_${System.currentTimeMillis()}.xlsx")
        writeWorkbook(file,tables)
        val uri=FileProvider.getUriForFile(context,"${context.packageName}.fileprovider",file)
        val send=Intent(Intent.ACTION_SEND).apply {
            type="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            putExtra(Intent.EXTRA_STREAM,uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(send,"Поделиться отчётом Excel"))
    }.onFailure {android.widget.Toast.makeText(context,"Не удалось создать отчёт: "+it.localizedMessage,android.widget.Toast.LENGTH_LONG).show()}
}
internal fun fitsDay(rows:List<Shift>,date:String,edit:Int,hours:Double):Boolean {
    val used=rows.filterIndexed{i,item-> i!=edit && item.date==date}.sumOf{it.hours}
    return hours>0 && hours+used<=24.00000001
}
