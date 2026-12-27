package com.workhelper

import android.webkit.WebView
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.Lifecycle

@Composable
internal fun IceRunScreen(close: () -> Unit) {
    androidx.activity.compose.BackHandler(onBack=close)
    val context = LocalContext.current
    val owner = androidx.compose.ui.platform.LocalView.current.findViewTreeLifecycleOwner()
    val game = remember(context) {
        WebView(context).apply {
            setBackgroundColor(0xff052431.toInt())
            settings.apply {
                allowFileAccess=false
                allowContentAccess=false
                blockNetworkLoads=true
                domStorageEnabled=true
                javaScriptEnabled=true
            }
            webViewClient=object: android.webkit.WebViewClient(){
                override fun shouldOverrideUrlLoading(view: WebView, request: android.webkit.WebResourceRequest) = true
            }
            val html=context.assets.open("IceRun.html").bufferedReader().use { it.readText() }
            loadDataWithBaseURL("https://appassets.androidplatform.net/",html,"text/html","UTF-8",null)
        }
    }
    DisposableEffect(game,owner) {
        val observer=LifecycleEventObserver { _, event ->
            when(event) {
                Lifecycle.Event.ON_PAUSE -> {
                    game.evaluateJavascript("window.pauseGame && pauseGame()",null)
                    game.onPause()
                }
                Lifecycle.Event.ON_RESUME -> game.onResume()
                else -> Unit
            }
        }
        owner?.lifecycle?.addObserver(observer)
        onDispose {
            owner?.lifecycle?.removeObserver(observer)
            game.destroy()
        }
    }
    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.safeDrawingPadding()) {
            TextButton(onClick=close) { Text("‹  На главную") }
            AndroidView(factory={game},modifier=Modifier.fillMaxWidth().weight(1f))
        }
    }
}