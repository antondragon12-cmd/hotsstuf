package com.workhelper

import android.content.Context
import android.view.ViewGroup
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.ceil
import kotlin.math.roundToInt

// The parent computes the aspect-correct rectangle. VideoView normally fits inside it.
internal class ArcticVideo(context: Context) : VideoView(context) {
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec))
    }
}

internal class ArcticViewport(context: Context, private val movie: ArcticVideo) : ViewGroup(context) {
    init { addView(movie, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)) }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val h = MeasureSpec.getSize(heightMeasureSpec)
        setMeasuredDimension(w, h)
        // Packaged intro.mp4 is 540 x 960. Round outwards to avoid a one-pixel seam.
        val scale = maxOf(w / 540.0, h / 960.0)
        movie.measure(
            MeasureSpec.makeMeasureSpec(ceil(540 * scale).toInt(), MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(ceil(960 * scale).toInt(), MeasureSpec.EXACTLY)
        )
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val x = ((width - movie.measuredWidth) * 0.53f).roundToInt()
        val y = ((height - movie.measuredHeight) * 0.51f).roundToInt()
        movie.layout(x, y, x + movie.measuredWidth, y + movie.measuredHeight)
    }
}

@Composable
internal fun ImmersiveIntro(activity: ComponentActivity) {
    DisposableEffect(activity) {
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        val behavior = controller.systemBarsBehavior
        val bars = WindowInsetsCompat.Type.systemBars()
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(bars)
        onDispose {
            controller.show(bars)
            controller.systemBarsBehavior = behavior
        }
    }
}

@Composable
internal fun ArcticTitle() {
    val reveal = remember { Animatable(0f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, tween(durationMillis = 850, delayMillis = 140)) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val density = LocalDensity.current
        val size = minOf(maxWidth.value * 0.139f, maxHeight.value * 0.082f, 92f)
        val fade = if (wide) 0.32f else 0.42f
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
            0f to Color(0xF0081C22),
            fade * 0.48f to Color(0xB014363D),
            fade to Color.Transparent
        )))
        Column(
            Modifier.align(Alignment.TopCenter)
                .padding(top = maxHeight * (if (wide) 0.046f else 0.114f))
                .graphicsLayer {
                    alpha = reveal.value
                    translationY = (1f - reveal.value) * 12.dp.toPx()
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Fixed-proportion wordmark independent of the system body-text scale.
            val em = size / density.fontScale
            Text(buildAnnotatedString {
                withStyle(SpanStyle(color = Color(0xFFF2FCF8), fontWeight = FontWeight.Bold)) { append("Work") }
                withStyle(SpanStyle(color = Color(0xFF79E2C2), fontWeight = FontWeight.Medium)) { append("Helper") }
            }, fontSize = em.sp, lineHeight = (em * 1.13f).sp,
                letterSpacing = (-em * 0.045f).sp, maxLines = 1, softWrap = false)
            Spacer(Modifier.height((size * 0.10f).dp))
            Text("РАБОЧИЙ ПОМОЩНИК", color = Color(0xFFF2FCF8),
                fontSize = (em * 0.207f).sp, lineHeight = (em * 0.27f).sp,
                letterSpacing = (em * 0.066f).sp, fontWeight = FontWeight.Medium, maxLines = 1)
        }
    }
}
