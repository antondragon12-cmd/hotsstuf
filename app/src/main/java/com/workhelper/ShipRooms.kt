package com.workhelper

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

internal data class ShipRoom(val name: String, val english: String)
internal data class RoomGroup(val title: String, val rooms: List<ShipRoom>)

private fun rooms(vararg pairs: Pair<String,String>) = pairs.map { ShipRoom(it.first,it.second) }

// General room labels based on public merchant ship arrangements and marine
// insulation references. These are reporting labels, not fire class rules.
internal val shipRoomGroups = listOf(
    RoomGroup("Машинные и технические", rooms(
        "Машинное отделение (МО)" to "Engine room / E/R",
        "МО левого борта" to "Port engine room / PS / P",
        "МО правого борта" to "Starboard engine room / SB / S",
        "Центральный пост управления (ЦПУ)" to "Engine control room / ECR",
        "Котельное отделение" to "Boiler room",
        "Румпельное отделение" to "Steering gear room",
        "Помещение дизель-генераторов" to "Generator room",
        "Помещение аварийного дизель-генератора" to "Emergency generator room / EDG",
        "Помещение электродвигателей" to "Electric motor room / propulsion motor room",
        "Помещение преобразователей" to "Converter room / VFD room",
        "Помещение главного распределительного щита (ГРЩ)" to "Main switchboard room / MSB",
        "Помещение трансформаторов" to "Transformer room",
        "Аккумуляторная" to "Battery room",
        "Сепараторная" to "Purifier room",
        "Насосная МО" to "Engine room pump space",
        "Компрессорная МО" to "Air compressor room",
        "Помещение вентиляции" to "Fan room / HVAC room / AHU",
        "Помещение кондиционирования" to "Air conditioning room / AC room",
        "Помещение холодильной установки" to "Refrigeration machinery room",
        "Помещение водоподготовки" to "Fresh water generator / water treatment",
        "Помещение очистки сточных вод" to "Sewage treatment room",
        "Помещение пожарных насосов" to "Fire pump room / emergency fire pump",
        "Механическая мастерская" to "Engine workshop",
        "Электромастерская" to "Electrical workshop",
        "Шахта машинного отделения" to "Engine casing / machinery casing",
        "Шахта дымовой трубы" to "Funnel casing"
    )),
    RoomGroup("Жилая надстройка и управление", rooms(
        "Ходовой мостик" to "Navigation bridge / wheelhouse",
        "Штурманская рубка" to "Chart room",
        "Радиорубка" to "Radio room",
        "Грузовой пост управления (ГПУ)" to "Cargo control room / CCR",
        "Каюта экипажа" to "Crew cabin",
        "Каюта офицеров" to "Officer cabin",
        "Капитанская каюта" to "Master cabin",
        "Каюта старшего механика" to "Chief engineer cabin",
        "Санитарная кабина / санузел" to "Toilet / bathroom / sanitary space",
        "Коридор надстройки" to "Accommodation corridor / passage",
        "Лестничная клетка" to "Stairway / stair enclosure",
        "Тамбур" to "Vestibule / lobby",
        "Камбуз" to "Galley",
        "Столовая экипажа" to "Crew mess room",
        "Кают-компания" to "Mess room / officers mess",
        "Салон отдыха" to "Day room / lounge",
        "Прачечная" to "Laundry",
        "Сушильная" to "Drying room",
        "Медпункт / лазарет" to "Hospital / sick bay",
        "Кладовая провизии" to "Provision store",
        "Холодильная камера" to "Cold room / chilled store",
        "Морозильная камера" to "Freezer room",
        "Спортивное помещение" to "Gymnasium",
        "Офис / судовая канцелярия" to "Ship office",
        "Раздевалка" to "Changing room / locker room"
    )),
    RoomGroup("Газовоз СПГ (LNG)", rooms(
        "Грузовая компрессорная" to "Cargo compressor room / compressor house",
        "Помещение двигателей грузовых компрессоров" to "Cargo compressor motor room",
        "Помещение подачи топливного газа" to "Fuel gas supply system / FGSS room",
        "Помещение газоподготовки" to "Gas preparation room / gas treatment",
        "Помещение повторного сжижения" to "Reliquefaction plant room",
        "Помещение испарителей" to "Vaporizer room",
        "Помещение утилизации отпарного газа" to "Gas combustion unit room / GCU",
        "Грузовая насосная" to "Cargo pump room (where fitted)",
        "Купол грузового танка" to "Cargo tank dome",
        "Грузовой трюм / пространство танка СПГ" to "Cargo hold space / LNG cargo tank",
        "Межбарьерное пространство" to "Interbarrier space",
        "Изоляционное пространство грузового танка" to "Insulation space / CCS",
        "Грузовой коллектор" to "Cargo manifold",
        "Грузовая палуба СПГ" to "LNG cargo deck"
    )),
    RoomGroup("Нефтяной танкер / продуктовоз / Aframax", rooms(
        "Грузовая насосная танкера" to "Cargo pump room",
        "Помещение балластных насосов" to "Ballast pump room",
        "Помещение гидравлики грузовых насосов" to "Hydraulic power pack room",
        "Помещение системы инертного газа" to "Inert gas generator room / IGG",
        "Помещение азотной установки" to "Nitrogen generator room",
        "Грузовой танк" to "Cargo oil tank / COT",
        "Отстойный танк" to "Slop tank",
        "Балластная цистерна" to "Ballast tank",
        "Помещение обработки балластных вод" to "Ballast water treatment room / BWTS",
        "Грузовая палуба" to "Cargo deck / main deck",
        "Район грузового коллектора" to "Cargo manifold area"
    )),
    RoomGroup("Арктические и общесудовые зоны", rooms(
        "Пост наблюдения с обогревом" to "Heated watch shelter",
        "Закрытый палубный проход" to "Enclosed deck passage / protected passage",
        "Тамбур зимней защиты" to "Winterization vestibule / air lock",
        "Помещение обогрева палубы" to "Deck heating room / winterization",
        "Бак / носовая кладовая" to "Forecastle / bosun store",
        "Помещение якорных механизмов" to "Anchor windlass space",
        "Помещение швартовных механизмов" to "Mooring machinery space",
        "Туннель трубопроводов" to "Pipe tunnel / duct keel",
        "Кабельная шахта" to "Cable trunk",
        "Коффердам" to "Cofferdam",
        "Пустотное пространство" to "Void space",
        "Форпик" to "Fore peak",
        "Ахтерпик" to "Aft peak",
        "Шпигатная / техническая зона" to "Technical space",
        "Открытая палуба" to "Open deck / weather deck",
        "Межпалубное пространство" to "Tween deck / deck space",
        "Кладовая материалов" to "Material store / paint locker",
        "Лифтовая / техническая шахта" to "Lift shaft / trunk"
    ))
)

internal fun matchingRooms(query: String): List<RoomGroup> {
    val q=query.trim()
    return shipRoomGroups.mapNotNull { group ->
        val matches=if(q.isEmpty() || group.title.contains(q,ignoreCase=true)) group.rooms
            else group.rooms.filter { room ->
                room.name.contains(q,ignoreCase=true) || room.english.contains(q,ignoreCase=true)
            }
        if(matches.isEmpty()) null else RoomGroup(group.title,matches)
    }
}

@Composable
internal fun ShipRoomPicker(value: String, recentRooms: List<String> = emptyList(), onSelect: (String) -> Unit) {
    var open by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text("Помещение / зона судна",style=MaterialTheme.typography.labelMedium,color=MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedButton(onClick={query="";open=true},modifier=Modifier.fillMaxWidth()) {
            Text(value.ifBlank{"Выбрать помещение"},Modifier.weight(1f),maxLines=3)
            Icon(Icons.Default.ArrowDropDown,null)
        }
    }
    if(open) {
        val groups=remember(query,recentRooms) {
            val matches=matchingRooms(query)
            if(query.isBlank() && recentRooms.isNotEmpty()) listOf(RoomGroup("Недавние",recentRooms.map{ShipRoom(it,"")})) + matches else matches
        }
        AlertDialog(
            onDismissRequest={open=false},
            title={Text("Помещение судна")},
            text={
                Column(Modifier.fillMaxWidth().heightIn(max=450.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value=query,onValueChange={query=it},modifier=Modifier.fillMaxWidth(),singleLine=true,
                        label={Text("Поиск по названию")},
                        leadingIcon={Icon(Icons.Default.Search,null)}
                    )
                    LazyColumn(Modifier.weight(1f,fill=false)) {
                        groups.forEach { group ->
                            item(key=group.title) {
                                Text(group.title,Modifier.padding(top=10.dp,bottom=4.dp),
                                    style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.secondary,fontWeight=FontWeight.Bold)
                            }
                            items(group.rooms,key={group.title + "|" + it.name}) { room ->
                                TextButton(onClick={onSelect(room.name);open=false},modifier=Modifier.fillMaxWidth(),
                                    contentPadding=PaddingValues(horizontal=4.dp,vertical=6.dp)) {
                                    Column(Modifier.fillMaxWidth()) {
                                        Text(room.name,style=MaterialTheme.typography.bodyMedium,color=MaterialTheme.colorScheme.onSurface)
                                        if(room.english.isNotBlank()) Text(room.english,style=MaterialTheme.typography.labelSmall,color=MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider(color=MaterialTheme.colorScheme.outlineVariant.copy(alpha=.45f))
                            }
                        }
                        if(groups.isEmpty()) item {Text("Совпадений нет. Можно сохранить своё название.")}
                    }
                    if(query.isNotBlank()) OutlinedButton(onClick={onSelect(query.trim());open=false},modifier=Modifier.fillMaxWidth()) {
                        Text("Использовать своё название",maxLines=2)
                    }
                }
            },
            confirmButton={TextButton(onClick={open=false}){Text("Закрыть")}},
            dismissButton={TextButton(onClick={onSelect("");open=false}){Text("Не указано")}}
        )
    }
}
