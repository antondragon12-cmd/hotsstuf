package com.workhelper

import org.junit.Assert.*
import org.junit.Test

class IceRunTest {
    @Test fun steeringAndTimer() {
        val run=IceRun()
        run.steer(2f)
        repeat(30){run.tick(.016f,1.6f)}
        assertEquals(.92f,run.x,.001f)
        run.steer(-1f)
        repeat(60){run.tick(.016f,1.6f)}
        assertEquals(.08f,run.x,.001f)
        repeat(3800){run.tick(.016f,1.6f)}
        assertEquals(0.0,run.remaining,0.0)
        val last=run.travel
        run.tick(.1f,1f)
        assertEquals(last,run.travel,0f)
    }
    @Test fun hitsAndMisses() {
        for(aspect in listOf(.6f,1f,1.8f,2.4f)) {
            val run=IceRun()
            run.floes.clear()
            repeat(4){
                run.floes.add(IceRun.Floe(.5f,.76f-.172f*minOf(1f,aspect*.76f)/aspect,it==3))
                run.tick(.016f,aspect)
            }
            assertEquals(90,run.score)
            assertEquals(4,run.broken)
            run.floes.add(IceRun.Floe(.1f,.88f,false))
            run.tick(.016f,aspect)
            assertEquals(1,run.multiplier)
            assertEquals(90,run.score)
        }
    }
}