package com.workhelper

import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Entry(val type: String, val title: String, val detail: String, val date: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { WorkHelperApp() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkHelperApp() {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("work_helper", 0) }
    var entries by remember { mutableStateOf(loadEntries(prefs.getString("entries", "[]") ?: "[]")) }
    var tab by remember { mutableIntStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }
    var kind by remember { mutableStateOf("Работа") }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }

    fun save() {
        val arr = JSONArray()
        entries.forEach {
            arr.put(JSONObject().put("type", it.type).put("title", it.title)
                .put("detail", it.detail).put("date", it.date))
        }
        prefs.edit().putString("entries", arr.toString()).apply()
    }

    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!spoken.isNullOrBlank()) {
            title = spoken
            showAdd = true
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        primary = androidx.compose.ui.graphics.Color(0xFF8B7CFF),
        secondary = androidx.compose.ui.graphics.Color(0xFF55D6C2),
        background = androidx.compose.ui.graphics.Color(0xFF0B0D14),
        surface = androidx.compose.ui.graphics.Color(0xFF171A26)
    )) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Column {
                        Text("Рабочий помощник", fontWeight = FontWeight.Bold)
                        Text("Локальный режим · Android", style = MaterialTheme.typography.labelSmall)
                    } },
                    actions = {
                        IconButton(onClick = {
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ru-RU")
                            runCatching { speech.launch(intent) }
                        }) { Icon(Icons.Default.Mic, "Голосовой ввод") }
                    }
                )
            },
            bottomBar = {
                NavigationBar {
                    listOf("Главная", "Табель", "Работы", "Склад").forEachIndexed { index, label ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(when(index) {
                                0 -> Icons.Default.Home
                                1 -> Icons.Default.Schedule
                                2 -> Icons.Default.Construction
                                else -> Icons.Default.Inventory2
                            }, label) },
                            label = { Text(label) }
                        )
                    }
                }
            },
            floatingActionButton = {
                FloatingActionButton(onClick = {
                    kind = when(tab) { 1 -> "Смена"; 2 -> "Работа"; 3 -> "Склад"; else -> "Работа" }
                    title = ""; detail = ""; showAdd = true
                }) { Icon(Icons.Default.Add, "Добавить запись") }
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                when(tab) {
                    0 -> {
                        Text("Сегодня", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            StatCard("Записей", entries.size.toString(), Modifier.weight(1f))
                            StatCard("Смен", entries.count { it.type == "Смена" }.toString(), Modifier.weight(1f))
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("Быстрые действия", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilledTonalButton(onClick = { kind="Смена"; title="Рабочая смена"; detail=""; showAdd=true }) { Text("Добавить смену") }
                            FilledTonalButton(onClick = { kind="Работа"; title=""; detail=""; showAdd=true }) { Text("Записать работу") }
                        }
                        Spacer(Modifier.height(18.dp))
                        Text("Последние записи", style = MaterialTheme.typography.titleMedium)
                        EntryList(entries.takeLast(5).reversed())
                    }
                    else -> {
                        val filtered = entries.filter {
                            when(tab) { 1 -> it.type == "Смена"; 2 -> it.type == "Работа"; else -> it.type == "Склад" }
                        }.reversed()
                        Text(when(tab) { 1 -> "Табель рабочего времени"; 2 -> "Выполненные работы"; else -> "Склад материалов" },
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        EntryList(filtered)
                    }
                }
            }
        }

        if(showAdd) {
            AlertDialog(
                onDismissRequest = { showAdd=false },
                title = { Text("Новая запись · $kind") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value=title, onValueChange={title=it}, label={Text("Название / операция")})
                        OutlinedTextField(value=detail, onValueChange={detail=it}, label={Text("Часы, объём, материал, сумма…")})
                        Text("Дата: ${today()}", style=MaterialTheme.typography.labelSmall)
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        if(title.isNotBlank()) {
                            entries = entries + Entry(kind, title.trim(), detail.trim(), today())
                            save(); showAdd=false
                        }
                    }) { Text("Сохранить") }
                },
                dismissButton = { TextButton(onClick={showAdd=false}) { Text("Отмена") } }
            )
        }
    }
}

@Composable
fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier, shape=RoundedCornerShape(18.dp)) {
        Column(Modifier.padding(16.dp)) {
            Text(label, style=MaterialTheme.typography.labelMedium)
            Text(value, style=MaterialTheme.typography.headlineMedium, fontWeight=FontWeight.Bold)
        }
    }
}

@Composable
fun EntryList(entries: List<Entry>) {
    if(entries.isEmpty()) {
        Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment=Alignment.Center) {
            Text("Пока нет записей. Нажми +, чтобы добавить первую.")
        }
    } else {
        LazyColumn(verticalArrangement=Arrangement.spacedBy(8.dp)) {
            items(entries) { e ->
                Card(shape=RoundedCornerShape(14.dp)) {
                    Column(Modifier.fillMaxWidth().padding(14.dp)) {
                        Row(verticalAlignment=Alignment.CenterVertically) {
                            Text(e.title, Modifier.weight(1f), fontWeight=FontWeight.SemiBold)
                            SuggestionChip(onClick={}, label={Text(e.type)})
                        }
                        if(e.detail.isNotBlank()) Text(e.detail, style=MaterialTheme.typography.bodyMedium)
                        Text(e.date, style=MaterialTheme.typography.labelSmall, color=MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }
    }
}

fun today(): String = SimpleDateFormat("dd.MM.yyyy", Locale("ru")).format(Date())

fun loadEntries(raw: String): List<Entry> = runCatching {
    val arr=JSONArray(raw)
    (0 until arr.length()).map { i ->
        val o=arr.getJSONObject(i)
        Entry(o.optString("type"),o.optString("title"),o.optString("detail"),o.optString("date"))
    }
}.getOrDefault(emptyList())
