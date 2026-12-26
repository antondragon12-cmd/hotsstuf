package com.workhelper

import android.content.Context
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
internal fun IcebreakerScene(motion: Boolean, modifier: Modifier = Modifier) {
    Box(modifier) {
        // Also displayed while the decoder initializes, when motion is off or
        // if a device cannot play the video. The still is the first frame.
        Image(
            painter = painterResource(R.drawable.home_icebreaker_still),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
        if (motion) {
            val viewport = remember { arrayOfNulls<IcebreakerLoopView>(1) }
            AndroidView(
                modifier = Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                    val rect = coordinates.boundsInWindow()
                    viewport[0]?.setInViewport(rect.width > 0 && rect.height > 0)
                },
                factory = { context -> IcebreakerLoopView(context).also { viewport[0] = it } },
                update = { viewport[0] = it }
            )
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
