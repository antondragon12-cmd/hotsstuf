package com.workhelper
import org.junit.Assert.*
import org.junit.Test

class WarehouseRoomsTest {
    @Test fun roomSearchSupportsEnglishAndRussian() {
        assertTrue(matchingRooms("ECR").flatMap{it.rooms}.any{it.name.contains("ЦПУ")})
        assertTrue(matchingRooms("компрессор").flatMap{it.rooms}.any{it.name=="Грузовая компрессорная"})
        assertTrue(matchingRooms("Aframax").flatMap{it.rooms}.any{it.name=="Грузовая насосная танкера"})
        assertTrue(matchingRooms("zzz-not-a-room").isEmpty())
    }

    @Test fun oldWorkRowsRemainReadableAndNewRoomsAreOptional() {
        val raw="""[{"date":"26.12.2026","vessel":"Заказ 1","workType":"Монтаж","material":"Плита","quantity":12,"unit":"м²","hours":4,"note":""}]"""
        val old=loadWorkRecords(raw).single()
        assertEquals("Заказ 1",old.vessel)
        assertEquals("",old.room)
        assertEquals("",old.roomDetail)
        val new=loadWorkRecords(raw.replace("\"note\":\"\"","\"note\":\"\",\"room\":\"Машинное отделение\",\"roomDetail\":\"Палуба 2\"")).single()
        assertEquals("Машинное отделение",new.room)
        assertEquals("Палуба 2",new.roomDetail)
    }
}
