package com.workhelper

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.widget.RemoteViews

class ShiftWidget:AppWidgetProvider(){
    override fun onUpdate(context:Context,manager:AppWidgetManager,ids:IntArray) {
        val token=goAsync()
        Journal.read(context.applicationContext){ r->
            try { r.onSuccess { refresh(context,it.getValue("shifts")) } }
            finally { token?.finish() }
        }
    }
    companion object {
        fun refresh(context:Context,json:String){
            val list=loadShifts(json).filter{isInCurrentMonth(it.date)}
            val views=RemoteViews(context.packageName,R.layout.shift_widget)
            views.setTextViewText(R.id.widget_title,"WorkHelper  ·  "+today().takeLast(7))
            views.setTextViewText(R.id.widget_time,formatHours(list.sumOf{it.hours})+" ч   ·   Смен: "+list.size)
            val open=Intent(context,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            views.setOnClickPendingIntent(R.id.widget_root,PendingIntent.getActivity(context,4,open,PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            AppWidgetManager.getInstance(context).updateAppWidget(ComponentName(context,ShiftWidget::class.java),views)
        }
    }
}