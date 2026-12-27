package com.workhelper

import kotlin.math.*
import kotlin.random.Random

internal class IceRun {
    data class Floe(val x:Float,var y:Float,val gold:Boolean,val radius:Float=.078f,var missed:Boolean=false)
    data class Burst(val x:Float,val y:Float,val gold:Boolean,val value:Int,var age:Float=0f)
    val floes=mutableListOf<Floe>()
    val hits=mutableListOf<Burst>()
    var x=.5f
    var target=.5f
    var bank=0f
    var remaining=60.0
    var score=0
    var streak=0
    var broken=0
    var travel=0f
    val multiplier get()=min(5,1+streak/3)
    private var next=.5f

    init {
        floes.add(Floe(.5f,.39f,false))
        floes.add(Floe(.76f,.16f,true))
    }
    fun steer(value:Float) { target=value.coerceIn(.08f,.92f) }
    fun tick(seconds:Float,aspect:Float) {
        var dt=seconds.coerceAtMost(.12f)
        while(dt>0f && remaining>0.0) {
            val step=min(dt,.016f)
            advance(step,aspect)
            dt-=step
        }
    }
    private fun advance(dt:Float,aspect:Float) {
        remaining=max(0.0,remaining-dt)
        val elapsed=60f-remaining.toFloat()
        val movement=(target-x).coerceIn(-1.6f*dt,1.6f*dt)
        x+=movement
        bank+=(movement/dt*6f-bank)*dt*10f
        val speed=.285f+elapsed*.0038f
        travel+=speed*dt
        next-=dt
        if(next<=0f) {
            val prev=floes.lastOrNull()?.x ?: .5f
            val lane=(.1f+.8f*Random.nextFloat()).coerceIn(prev-.46f,prev+.46f)
            floes.add(Floe(lane,-.09f,Random.nextFloat()<.19f,.067f+Random.nextFloat()*.026f))
            next=.77f-elapsed*.005f
        }
        hits.removeAll { it.age+=dt; it.age>.64f }
        val scale=min(1f,aspect*.76f)
        val bow=.76f-.172f*scale/aspect
        val iterator=floes.iterator()
        while(iterator.hasNext()) {
            val f=iterator.next()
            f.y+=speed*dt
            val dy=(f.y-bow)*aspect
            val dx=f.x-x-.17f*scale*sin(bank*.0174533f)
            if(!f.missed && dy<=.05f*scale && hypot(dx,dy)<(f.radius+.033f)*scale) {
                val value=(if(f.gold)30 else 10)*multiplier
                score+=value
                streak++
                broken++
                hits.add(Burst(f.x,f.y,f.gold,value))
                iterator.remove()
            } else if(dy>.05f*scale) {
                if(!f.missed) streak=0
                f.missed=true
                if(f.y>1.12f) iterator.remove()
            }
        }
    }
}