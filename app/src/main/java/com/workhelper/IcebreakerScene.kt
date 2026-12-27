package com.workhelper

import android.content.Context
import android.hardware.*
import androidx.compose.runtime.*
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.*
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.findViewTreeLifecycleOwner

@Composable
internal fun IcebreakerScene(motion: Boolean, signal: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.clipToBounds()) {
        // Also displayed while the decoder initializes, when motion is off or
        // if a device cannot play the video. The still is the first frame.
        Image(
            painter = painterResource(if (motion) R.drawable.still_sea else R.drawable.home_icebreaker_still),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        if (motion) {
            var shown by remember { mutableStateOf(false) }
            val viewport = remember { arrayOfNulls<IcebreakerLoopView>(1) }
            AndroidView(
                modifier = Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                    val rect = coordinates.boundsInWindow()
                    shown = rect.width > 0 && rect.height > 0
                    viewport[0]?.setInViewport(shown)
                },
                factory = { context -> IcebreakerLoopView(context).also { viewport[0] = it } },
                update = { viewport[0] = it }
            )
            LiveHull(shown,signal)
        }
    }
}

/** Silent hardware-decoded loop rendered into the Compose layer, below text. */
private class IcebreakerLoopView(context: Context) : TextureView(context), TextureView.SurfaceTextureListener {
    private var player: MediaPlayer? = null
    private var output: Surface? = null
    private var owner: LifecycleOwner? = null
    private var prepared = false
    private var visible = true
    private var active = false
    private var videoW = 512
    private var videoH = 384

    private val lifecycleObserver = LifecycleEventObserver { _, event ->
        when (event) {
            Lifecycle.Event.ON_RESUME -> { active = true; syncPlayback() }
            Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> {
                active = false
                syncPlayback()
            }
            Lifecycle.Event.ON_DESTROY -> { active = false; releaseMovie() }
            else -> Unit
        }
    }

    init {
        isOpaque = false
        alpha = 0f
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        surfaceTextureListener = this
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        owner = findViewTreeLifecycleOwner()
        active = owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true
        owner?.lifecycle?.addObserver(lifecycleObserver)
        if (isAvailable && player == null) surfaceTexture?.let { openMovie(it) }
    }

    override fun onDetachedFromWindow() {
        owner?.lifecycle?.removeObserver(lifecycleObserver)
        owner = null
        active = false
        releaseMovie()
        super.onDetachedFromWindow()
    }

    fun setInViewport(value: Boolean) {
        if (visible == value) return
        visible = value
        syncPlayback()
    }

    private fun syncPlayback() {
        val movie = player ?: return
        if (!prepared) return
        runCatching {
            if (active && visible && isAttachedToWindow) {
                if (!movie.isPlaying) movie.start()
            } else if (movie.isPlaying) movie.pause()
        }.onFailure { releaseMovie() }
    }

    private fun openMovie(texture: SurfaceTexture) {
        releaseMovie()
        if (!isAttachedToWindow) return
        runCatching {
            output = Surface(texture)
            val movie = MediaPlayer().also { player = it }
            movie.setSurface(output)
            movie.setDataSource(context, Uri.parse("android.resource://${context.packageName}/${R.raw.home_icebreaker}"))
            movie.isLooping = true
            movie.setVolume(0f, 0f)
            movie.setOnVideoSizeChangedListener { mp, w, h ->
                if (mp === player && w > 0 && h > 0) {
                    videoW = w
                    videoH = h
                    cropToBounds()
                }
            }
            movie.setOnPreparedListener {
                if (it === player) {
                    prepared = true
                    cropToBounds()
                    syncPlayback()
                }
            }
            movie.setOnInfoListener { mp, what, _ ->
                if (mp === player && what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) alpha = 1f
                false
            }
            movie.setOnErrorListener { mp, _, _ ->
                if (mp === player) releaseMovie()
                true
            }
            movie.prepareAsync()
        }.onFailure { releaseMovie() }
    }

    private fun cropToBounds() {
        if (width <= 0 || height <= 0) return
        val scale = maxOf(width.toFloat()/videoW, height.toFloat()/videoH)
        val transform = Matrix().apply {
            setScale(scale * videoW / width, scale * videoH / height, width / 2f, height / 2f)
        }
        setTransform(transform)
    }

    private fun releaseMovie() {
        prepared = false
        alpha = 0f
        val old = player
        player = null
        if (old != null) {
            runCatching { old.setOnPreparedListener(null); old.setOnErrorListener(null); old.setOnInfoListener(null); old.setOnVideoSizeChangedListener(null) }
            runCatching { old.release() }
        }
        output?.release()
        output = null
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) = openMovie(surface)
    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = cropToBounds()
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        releaseMovie()
        return true
    }
    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) {
        if (prepared && active) alpha = 1f
    }
}

private class Swell : SensorEventListener {
    var tilt = 0f
    var roll = 0f
    var speed = 0f
    var spray = 0f
    var rotation = 0
    private var last = 0L
    private var kick = 0L
    private var direction = 1f
    private var gx = 0f
    private var gy = 0f
    private var gz = 0f

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    override fun onSensorChanged(e: SensorEvent) {
        val (x,y,z) = e.values
        val dt = (e.timestamp-last)*1e-9f
        last = e.timestamp
        val a = if(dt > .45f) 1f else 1f-exp(-dt.coerceAtLeast(0f)*5f)
        gx += (x-gx)*a
        gy += (y-gy)*a
        gz += (z-gz)*a
        val side = when(rotation) {
            Surface.ROTATION_90 -> -gy
            Surface.ROTATION_180 -> -gx
            Surface.ROTATION_270 -> gy
            else -> gx
        }
        tilt = (-side*.082f).coerceIn(-.58f,.58f)
        val impulse = sqrt((x-gx)*(x-gx)+(y-gy)*(y-gy)+(z-gz)*(z-gz))
        if(impulse > 6f && e.timestamp-kick > 350_000_000L) {
            kick=e.timestamp
            direction = if(abs(roll)>.2f) -sign(roll) else -direction
            speed = direction*(5f+impulse*.5f).coerceAtMost(12f)
            spray=1f
        }
    }

    fun step(dt: Float) {
        speed += ((tilt-roll)*75f-speed*3.1f)*dt
        roll = (roll+speed*dt).coerceIn(-1f,1f)
        spray = (spray-dt*.72f).coerceAtLeast(0f)
    }
}

@Composable
private fun LiveHull(shown:Boolean, signal:(Boolean)->Unit) {
    val view = androidx.compose.ui.platform.LocalView.current
    val owner = view.findViewTreeLifecycleOwner()
    var active by remember { mutableStateOf(false) }
    DisposableEffect(owner,shown) {
        val observer = LifecycleEventObserver { source,_ ->
            active = shown && source.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        active = shown && owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED)==true
        owner?.lifecycle?.addObserver(observer)
        onDispose { owner?.lifecycle?.removeObserver(observer) }
    }
    val sea = remember(active) { Swell() }
    DisposableEffect(active,view) {
        val manager = view.context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        if(active) {
            sea.rotation = view.display?.rotation ?: 0
            manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)?.let {
                manager.registerListener(sea,it,SensorManager.SENSOR_DELAY_GAME)
            }
        }
        onDispose { manager.unregisterListener(sea) }
    }
    val atlas = ImageBitmap.imageResource(R.drawable.hull)
    val play by rememberUpdatedState(signal)
    var time by remember { mutableFloatStateOf(0f) }
    var tap by remember { mutableStateOf(Offset.Zero) }
    var start by remember { mutableFloatStateOf(-5f) }
    LaunchedEffect(active) {
        if(active) {
            var last = withFrameNanos { it }
            while(true) {
                val now = withFrameNanos { it }
                val dt = ((now-last)*1e-9f).coerceAtMost(.05f)
                if(dt>=.015f) {
                    sea.step(dt)
                    time+=dt
                    last=now
                }
            }
        }
    }
    androidx.compose.foundation.Canvas(Modifier.fillMaxSize().pointerInput(sea) {
        detectTapGestures { point ->
            val w = max(size.width.toFloat(),size.height*4f/3f)
            val u = (point.x-size.width/2f)/w+.5f
            val v = (point.y-size.height/2f)/(w*.75f)+.5f
            val ship = u in .27f.. .91f && abs(v-(.76f*u+.16f)) < .18f
            if(time-start>.48f) play(ship)
            tap=point
            start=time
            sea.speed=if(u>.59f) -5f else 5f
            sea.spray=.65f
        }
    }) {
        val t=time
        val w=max(size.width,size.height*4f/3f)
        val h=w*.75f
        val left=(size.width-w)/2
        val top=(size.height-h)/2
        val age=t-start
        repeat(3) { i ->
            val f=age-i*.18f
            if(f in 0f..1f) {
                val r=w*(.025f+.23f*f)
                drawOval(Color(0xFFA8F7FF),tap-Offset(r,r*.54f),Size(r*2,r*1.08f),
                    alpha=.8f*(1-f),style=Stroke(w*.005f))
            }
        }
        val angle=sea.roll+.065f*sin(t*1.8f)
        val pose=(12+12*angle).roundToInt().coerceIn(0,24)
        val bob=h*(.007f*sin(t*2.5f)+.026f*sea.roll)
        drawImage(atlas,IntOffset(pose%5*360,pose/5*270),IntSize(360,270),
            IntOffset(left.roundToInt(),(top+bob).roundToInt()),IntSize(w.roundToInt(),h.roundToInt()))
        if(sea.spray>0f) repeat(28) { i ->
            val f=(t*1.65f+i*.38197f)%1f
            val x=.825f+.075f*sin(i*7f)+f*.07f
            val y=.86f-.12f*(x-.825f)-4*f*(1-f)*(.06f+.09f*abs(sin(i*3f)))
            drawCircle(Color.White,w*(.002f+.004f*(1-f)),Offset(left+w*x,top+h*y+bob),
                alpha=sea.spray*(1-f))
        }
    }
}
