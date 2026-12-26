package com.workhelper

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.room.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Executors

@Entity(primaryKeys=["section","position"])
data class JournalRow(val section:String, val position:Int, val payload:String)

@Dao
interface JournalDao {
    @Query("SELECT * FROM JournalRow ORDER BY position")
    fun read(): List<JournalRow>
    @Query("DELETE FROM JournalRow WHERE section=:key")
    fun clear(key:String)
    @Insert fun add(items:List<JournalRow>)
}

@Database(entities=[JournalRow::class],version=1,exportSchema=false)
abstract class JournalDb:RoomDatabase(){
    abstract fun rows():JournalDao
}

val journalKeys=listOf("entries","shifts","payments","work_records","stock_items")

object Journal {
    private val worker=Executors.newSingleThreadExecutor()
    private lateinit var db:JournalDb
    private fun open(c:Context):JournalDb {
        if(!::db.isInitialized) db=Room.databaseBuilder(c.applicationContext,JournalDb::class.java,"workhelper.db").build()
        return db
    }
    fun read(c:Context,result:(Result<Map<String,String>>)->Unit) {
        worker.execute {
            result(runCatching {
                val rows=open(c).rows().read()
                if(rows.none { it.section=="_initialized" }) {
                    val prefs=c.getSharedPreferences("work_helper",0)
                    val initial=journalKeys.associateWith { prefs.getString(it,"[]") ?: "[]" }
                    validateRows(initial)
                    write(initial+("_initialized" to "[{}]"))
                    initial
                } else journalKeys.associateWith { key ->
                    val json=rows.filter{it.section==key}.joinToString(",","[","]"){it.payload}
                    json
                }
            })
        }
    }
    private fun write(data:Map<String,String>) {
        db.runInTransaction(Runnable {
            data.forEach { (key,json) ->
                val array=JSONArray(json)
                db.rows().clear(key)
                db.rows().add(List(array.length()){i->JournalRow(key,i,array.getJSONObject(i).toString())})
            }
        })
    }
    fun save(c:Context,data:Map<String,String>,callback:(Throwable?)->Unit){
        worker.execute {
            val error=runCatching {open(c);write(data)}.exceptionOrNull()
            if(error==null && data.containsKey("shifts")) runCatching { ShiftWidget.refresh(c,data.getValue("shifts")) }
            callback(error)
        }
    }
}

class JournalModel(app:Application):AndroidViewModel(app) {
    val loaded=MutableStateFlow<Map<String,String>?>(null)
    val failure=MutableStateFlow(false)
    init {
        Journal.read(app){ result ->
            result.onSuccess { loaded.value=it }.onFailure { failure.value=true }
        }
    }
    fun save(key:String,data:String) {
        loaded.value=loaded.value.orEmpty()+(key to data)
        Journal.save(getApplication(),mapOf(key to data)){if(it!=null) failure.value=true}
    }
}

fun validateRows(data:Map<String,String>){
    for(key in journalKeys){
        val items=JSONArray(data.getValue(key))
        for(i in 0 until items.length()){
            val item=items.getJSONObject(i)
            fun number(field:String):Double = item.getDouble(field).also { require(it.isFinite() && it>=0) }
            fun text(field:String) { require(item.get(field) is String && item.getString(field).isNotBlank()) }
            if(key!="stock_items") require(validDate(item.getString("date")))
            when(key){
                "entries" -> text("title")
                "shifts" -> {require(number("hours")>0 && number("hours")<=24); if(item.has("rate")) require(number("rate")>0)}
                "payments" -> require(number("amount")>0)
                "work_records" -> {text("vessel");text("workType");require(number("quantity")>0);number("hours")}
                "stock_items" -> {text("name");number("quantity");number("minimum")}
            }
        }
    }
}
