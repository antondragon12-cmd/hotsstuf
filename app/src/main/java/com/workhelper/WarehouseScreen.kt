package com.workhelper

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.NumberFormat
import java.util.Locale

private val Steel = Color(0xFF365565)
private val Wall = Color(0xFF122936)
private val BeamLight = Color(0xFF4F7786)
private val BeamDark = Color(0xFF1E3644)
private val Mint = Color(0xFF65E6D0)
private val Amber = Color(0xFFF6BE70)

internal fun stockNeedsRefill(item: StockItem): Boolean =
    item.quantity <= 0.0 || (item.minimum > 0.0 && item.quantity <= item.minimum)

private fun stockNumber(value: Double): String =
    NumberFormat.getNumberInstance(Locale.forLanguageTag("ru-RU")).apply {
        maximumFractionDigits = 6
        minimumFractionDigits = 0
    }.format(value)

@DrawableRes
internal fun rackArt(item: StockItem): Int {
    if (item.quantity <= 0.0) return R.drawable.rack_empty
    val name = item.name.lowercase(Locale.ROOT)
    return when {
        "цилиндр" in name || "труб" in name || "скорлуп" in name -> R.drawable.rack_cylinders
        "сетка" in name || "проволок" in name || "облицовочн" in name || "кожух" in name -> R.drawable.rack_metal
        "фольг" in name || "ткaн" in name || "ткан" in name || "рулон" in name ||
            "лента" in name || "стеклохолст" in name || "пароизоляц" in name -> R.drawable.rack_rolls
        "вата" in name || "плита" in name || "мат" in name && "материал" !in name -> R.drawable.rack_slabs
        else -> R.drawable.rack_boxes
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WarehouseScreen(
    stockItems: List<StockItem>,
    search: String,
    onSearch: (String) -> Unit,
    addedIndex: Int,
    onAddedShown: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Int) -> Unit,
    onDelete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(stockItems, search) {
        stockItems.withIndex().filter { it.value.name.contains(search.trim(), ignoreCase=true) }.asReversed()
    }
    val lowCount = remember(stockItems) { stockItems.count(::stockNeedsRefill) }
    val state = rememberLazyListState()
    var opened by remember { mutableIntStateOf(-1) }
    LaunchedEffect(addedIndex) {
        if (addedIndex >= 0) {
            state.scrollToItem(0)
            delay(700)
            onAddedShown()
        }
    }

    LazyColumn(state=state, modifier=modifier, contentPadding=PaddingValues(bottom=20.dp)) {
        item(key="warehouse_header") {
            Column(verticalArrangement=Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment=Alignment.CenterVertically, horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("СКЛАД МАТЕРИАЛОВ", color=Mint, style=MaterialTheme.typography.labelSmall,
                            fontWeight=FontWeight.Bold, letterSpacing=1.sp)
                        Text("Мой контейнер", style=MaterialTheme.typography.titleLarge, fontWeight=FontWeight.Bold)
                    }
                    FilledTonalButton(onClick=onAdd) {
                        Icon(Icons.Default.Add, null)
                        Spacer(Modifier.width(4.dp))
                        Text("Материал")
                    }
                }
                Row(horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                    StatCard("Позиций на складе", stockItems.size.toString(), Modifier.weight(1f))
                    StatCard("Нужно пополнить", lowCount.toString(), Modifier.weight(1f))
                }
                OutlinedTextField(
                    value=search,onValueChange=onSearch,modifier=Modifier.fillMaxWidth(),singleLine=true,
                    label={ Text("Поиск по материалам") },
                    leadingIcon={ Icon(Icons.Default.Search,null) },
                    trailingIcon={ if(search.isNotBlank()) IconButton(onClick={onSearch("")}) {Icon(Icons.Default.Close,"Очистить поиск")} }
                )
                Spacer(Modifier.height(2.dp))
            }
        }
        if (stockItems.isEmpty()) {
            item(key="empty_container") {
                Surface(
                    modifier=Modifier.fillMaxWidth(),
                    shape=RoundedCornerShape(18.dp),
                    color=Wall
                ) {
                    Column(horizontalAlignment=Alignment.CenterHorizontally) {
                        Image(painterResource(R.drawable.warehouse_empty),null,
                            Modifier.fillMaxWidth().aspectRatio(1.7f),
                            contentScale=ContentScale.Crop)
                        Column(Modifier.padding(start=16.dp,end=16.dp,top=6.dp,bottom=16.dp),
                            horizontalAlignment=Alignment.CenterHorizontally,
                            verticalArrangement=Arrangement.spacedBy(8.dp)) {
                            Text("Контейнер пока пуст",fontWeight=FontWeight.Bold,style=MaterialTheme.typography.titleMedium)
                            Text("Добавь материал, и внутри появится первый стеллаж.",
                                style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                            Button(onClick=onAdd,modifier=Modifier.fillMaxWidth()) {
                                Icon(Icons.Default.Add,null); Spacer(Modifier.width(6.dp)); Text("Добавить материал")
                            }
                        }
                    }
                }
            }
        } else {
            item(key="container_roof") {
                ContainerRoof(if(search.isBlank()) "Стеллажи" else "Найдено: ${filtered.size}")
            }
            if(filtered.isEmpty()) {
                item(key="no_matching_racks") {
                    ContainerInterior {
                        Column(Modifier.fillMaxWidth().padding(24.dp),horizontalAlignment=Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Search,null,tint=Mint,modifier=Modifier.size(32.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("Материалы не найдены",fontWeight=FontWeight.SemiBold)
                            TextButton(onClick={onSearch("")}) {Text("Очистить поиск")}
                        }
                    }
                }
            } else {
                items(filtered.chunked(2), key={ row -> "shelf_row_${row.first().index}" }) { row ->
                    ContainerInterior {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=8.dp),
                            horizontalArrangement=Arrangement.spacedBy(10.dp),
                            verticalAlignment=Alignment.Top
                        ) {
                            row.forEach { indexed ->
                                key(indexed.index) {
                                    WarehouseRack(
                                        item=indexed.value,
                                        fresh=indexed.index==addedIndex,
                                        onOpen={opened=indexed.index},
                                        modifier=Modifier.weight(1f)
                                    )
                                }
                            }
                            if (row.size==1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
            item(key="container_floor") { ContainerFloor() }
        }
    }
    val selected = stockItems.getOrNull(opened)
    if(selected != null) {
        val low = stockNeedsRefill(selected)
        AlertDialog(
            onDismissRequest={opened=-1},
            title={Text(selected.name)},
            text={
                Column(Modifier.fillMaxWidth().heightIn(max=400.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement=Arrangement.spacedBy(10.dp)) {
                    Box(Modifier.fillMaxWidth().height(160.dp).clip(RoundedCornerShape(12.dp)).background(Wall),
                        contentAlignment=Alignment.Center) {
                        Image(painterResource(rackArt(selected)),null,Modifier.fillMaxSize().padding(6.dp),
                            contentScale=ContentScale.Fit)
                    }
                    Text("Остаток",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${stockNumber(selected.quantity)} ${selected.unit}",style=MaterialTheme.typography.headlineSmall,
                        fontWeight=FontWeight.Bold,color=if(low) Amber else Mint)
                    Text(if(selected.quantity<=0) "Нет в наличии" else if(low) "Нужно пополнить" else "Остаток в норме",
                        color=if(low) Amber else Mint)
                    Text("Минимальный запас: ${stockNumber(selected.minimum)} ${selected.unit}")
                    if(selected.note.isNotBlank()) Text(selected.note,style=MaterialTheme.typography.bodyMedium)
                    TextButton(onClick={val index=opened;opened=-1;onDelete(index)}) {
                        Icon(Icons.Default.Delete,null);Spacer(Modifier.width(6.dp));Text("Удалить материал")
                    }
                }
            },
            confirmButton={Button(onClick={val index=opened; opened=-1;onEdit(index)}){Text("Изменить")}},
            dismissButton={TextButton(onClick={opened=-1}){Text("Закрыть")}}
        )
    }
}

@Composable
private fun ContainerRoof(title: String) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart=18.dp,topEnd=18.dp))
        .background(Brush.verticalGradient(listOf(BeamLight,Steel,BeamDark)))) {
        Box(Modifier.fillMaxWidth().height(8.dp).background(Color(0xFF587984)))
        Row(Modifier.fillMaxWidth().padding(horizontal=13.dp,vertical=10.dp),
            horizontalArrangement=Arrangement.SpaceBetween,verticalAlignment=Alignment.CenterVertically) {
            Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Inventory2,null,tint=Color(0xFFE0EDF1),modifier=Modifier.size(19.dp))
                Text(title,color=Color(0xFFE0EDF1),fontWeight=FontWeight.SemiBold)
            }
            Text("Нажми на стеллаж",color=Color(0xFFC5D9DE),style=MaterialTheme.typography.labelSmall)
        }
        Box(Modifier.fillMaxWidth().height(5.dp).background(Color(0xFF071821)))
    }
}

@Composable
private fun ContainerInterior(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth().drawBehind {
        drawRect(Brush.horizontalGradient(listOf(Color(0xFF0C1D25),Wall,Wall,Color(0xFF0C1D25))))
        // Corrugated steel wall, fixed corner posts and their highlights.
        val pitch=14.dp.toPx()
        var x=11.dp.toPx()
        while(x<size.width-9.dp.toPx()) {
            drawRect(Color(0xFF203D4C),Offset(x,0f),Size(3.dp.toPx(),size.height))
            drawRect(Color(0xFF091A25),Offset(x+3.dp.toPx(),0f),Size(1.dp.toPx(),size.height))
            x+=pitch
        }
        val post=9.dp.toPx()
        drawRect(Steel,Offset.Zero,Size(post,size.height))
        drawRect(Steel,Offset(size.width-post,0f),Size(post,size.height))
        drawLine(BeamLight,Offset(2.dp.toPx(),0f),Offset(2.dp.toPx(),size.height),2.dp.toPx())
        drawLine(BeamLight,Offset(size.width-2.dp.toPx(),0f),Offset(size.width-2.dp.toPx(),size.height),2.dp.toPx())
    }) { content() }
}

@Composable
private fun ContainerFloor() {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart=16.dp,bottomEnd=16.dp))) {
        Box(Modifier.fillMaxWidth().height(9.dp).background(Color(0xFF59656B)))
        Box(Modifier.fillMaxWidth().height(12.dp).background(Brush.verticalGradient(listOf(BeamLight,BeamDark))))
    }
}

@Composable
private fun WarehouseRack(item: StockItem, fresh: Boolean, onOpen: () -> Unit, modifier: Modifier=Modifier) {
    val low=stockNeedsRefill(item)
    val color=if(low) Amber else Mint
    val reveal=remember { Animatable(if(fresh) .01f else 1f) }
    LaunchedEffect(fresh) { if(fresh) reveal.animateTo(1f,tween(420)) else reveal.snapTo(1f) }
    Column(
        modifier.clip(RoundedCornerShape(10.dp)).clickable(role=Role.Button,onClick=onOpen)
            .graphicsLayer {
                alpha=reveal.value
                scaleX=.91f+.09f*reveal.value
                scaleY=.91f+.09f*reveal.value
                translationY=(1f-reveal.value)*10.dp.toPx()
            },
        horizontalAlignment=Alignment.CenterHorizontally
    ) {
        // Every item owns a shelf sprite; zero quantity swaps to empty shelves.
        Box(Modifier.fillMaxWidth().aspectRatio(1.13f),contentAlignment=Alignment.Center) {
            Image(painterResource(rackArt(item)),null,Modifier.fillMaxSize(),contentScale=ContentScale.Fit)
            if(low) Box(Modifier.align(Alignment.TopEnd).padding(4.dp).size(12.dp)
                .clip(RoundedCornerShape(6.dp)).background(Amber))
        }
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(9.dp))
                .background(Color(0xFF091B26)).padding(horizontal=9.dp,vertical=9.dp),
            verticalArrangement=Arrangement.spacedBy(3.dp)
        ) {
            Text(item.name,style=MaterialTheme.typography.labelLarge,fontWeight=FontWeight.SemiBold,color=Color(0xFFF3F8FB),
                minLines=2,maxLines=2,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text("${stockNumber(item.quantity)} ${item.unit}",
                style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.Bold,color=color,
                maxLines=1,overflow=androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Text(if(item.quantity<=0) "Нет в наличии" else if(low) "Пополнить" else "В наличии",
                color=if(low) Amber else Color(0xFFB2C7CE),style=MaterialTheme.typography.labelSmall)
        }
    }
}
