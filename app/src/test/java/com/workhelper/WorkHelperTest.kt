package com.workhelper

import org.junit.Test
import org.junit.Assert.*
import java.io.File
import java.util.zip.ZipFile
import javax.xml.parsers.DocumentBuilderFactory

class WorkHelperTest {
    @Test fun voiceAmounts(){
        assertEquals(15000.0,parseVoiceCommand("получил 15 000 рублей").number!!,0.001)
        assertEquals(12.5,parseVoiceCommand("отработал 12 часов 30 минут").number!!,0.001)
        assertEquals(12.0,parseVoiceCommand("монтаж 40А 12 метров").number!!,0.001)
        assertEquals(12.5,parseVoiceCommand("смена 12,5 часа").number!!,0.001)
    }
    @Test fun calendar(){
        assertEquals("01.01.2027",shiftMonth("31.12.2026",1))
        assertEquals("01.02.2028",shiftMonth("31.03.2028",-1))
        assertFalse(validDate("31.02.2026"))
        assertTrue(isPlannedWorkDay("02.01.2027","01.01.2027",2,2))
        assertFalse(isPlannedWorkDay("03.01.2027","01.01.2027",2,2))
    }
    @Test fun shiftLimit(){
        val rows=listOf(Shift("01.01.2027",12.0,"",900.0))
        assertTrue(fitsDay(rows,"01.01.2027",-1,12.0))
        assertFalse(fitsDay(rows,"01.01.2027",-1,12.5))
        assertTrue(fitsDay(rows,"01.01.2027",0,15.0))
        assertFalse(fitsDay(rows,"01.01.2027",0,0.0))
    }
    @Test fun workbook(){
        val file=File.createTempFile("workhelper",".xlsx")
        try {
            writeWorkbook(file,listOf("Табель" to listOf(listOf("Вид","Часы"),listOf("А & Б",12.5))))
            ZipFile(file).use{ zip->
                assertEquals(5,zip.size())
                val parser=DocumentBuilderFactory.newInstance().apply{isNamespaceAware=true}.newDocumentBuilder()
                zip.entries().asSequence().forEach { e -> zip.getInputStream(e).use{parser.parse(it)} }
                val sheet=zip.getInputStream(zip.getEntry("xl/worksheets/sheet1.xml")).bufferedReader().readText()
                assertTrue(sheet.contains("<v>12.5</v>"))
                assertTrue(sheet.contains("А &amp; Б"))
            }
        }finally{file.delete()}
    }
    @Test fun damagedBackup(){
        val data=journalKeys.associateWith{"[]"}.toMutableMap()
        data["shifts"]="""[{"date":"01.01.2027","hours":12,"rate":900}]"""
        validateRows(data)
        data["shifts"]="""[{"date":"01.01.2027","hours":12},null]"""
        assertTrue(runCatching { validateRows(data) }.isFailure)
    }
}