package com.workhelper
import org.junit.Assert.*
import org.junit.Test

class ReportPeriodTest {
    private val dates=listOf("02.01.2027","01.01.2027","31.12.2026","30.12.2026")
    private fun report(a:String,b:String)=buildWorkReport(a,b,
        dates.map{Shift(it,2.0,"shift-$it",100.0)},
        dates.map{WorkRecord(it,"Судно","Монтаж","Фольга",3.0,"м²",1.0,"work-$it")})
    @Test fun crossesYear() {
        val s=report(dates[2],dates[1])
        for(prefix in listOf("shift-","work-")) {
            assertFalse(s.contains(prefix+dates[0]))
            assertFalse(s.contains(prefix+dates[3]))
            assertTrue(s.indexOf(prefix+dates[2])>=0)
            assertTrue(s.indexOf(prefix+dates[2])<s.indexOf(prefix+dates[1]))
        }
        assertTrue(s.contains("4 ч · 400"))
        assertTrue(s.contains("Фольга: 6 м²"))
    }
    @Test fun singleAndEmpty() {
        assertTrue(report(dates[1],dates[1]).contains("Фольга: 3 м²"))
        assertFalse(report("03.01.2027","04.01.2027").contains("Фольга"))
        assertFalse(validReportRange(dates[1],dates[2]))
    }
}