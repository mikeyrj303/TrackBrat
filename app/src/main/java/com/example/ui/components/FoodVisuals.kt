package com.example.ui.components

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.local.FoodImageCache
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

/**
 * Exact Jetpack Compose port of GymMane's open-source photorealistic 3D PhotoVessel.
 * Uses the original GymMane vessel photo, alpha mask, optional wrapped cylindrical shake texture,
 * sloshing tilted meniscus, caustic sine waves, and rising bubbles.
 */
@Composable
fun PhotoVessel(
    @DrawableRes vesselRes: Int,
    @DrawableRes maskRes: Int,
    progress: Float,
    liquidColor: Color,
    aspectRatioValue: Float,
    topFraction: Float,
    bottomFraction: Float,
    curveFraction: Float,
    @DrawableRes textureRes: Int? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val fill by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(720, easing = FastOutSlowInEasing),
        label = "photo_vessel_fill"
    )
    val inf = rememberInfiniteTransition(label = "photo_vessel_phase")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(14000, easing = LinearEasing), RepeatMode.Restart),
        label = "vessel_phase"
    )

    val vesselBmp = remember(vesselRes) {
        BitmapFactory.decodeResource(context.resources, vesselRes)
    }
    val maskBmp = remember(maskRes) {
        BitmapFactory.decodeResource(context.resources, maskRes)
    }
    val textureBmp = remember(textureRes) {
        textureRes?.let { BitmapFactory.decodeResource(context.resources, it) }
    }

    val flavorFilter = remember(liquidColor) {
        val baseR = 0xC4 / 255f
        val baseG = 0xBE / 255f
        val baseB = 0xB0 / 255f
        fun k(ch: Float, b: Float) = (ch / b).coerceIn(0f, 2f)
        ColorMatrixColorFilter(
            ColorMatrix(
                floatArrayOf(
                    k(liquidColor.red, baseR), 0f, 0f, 0f, 0f,
                    0f, k(liquidColor.green, baseG), 0f, 0f, 0f,
                    0f, 0f, k(liquidColor.blue, baseB), 0f, 0f,
                    0f, 0f, 0f, 1f, 0f
                )
            )
        )
    }

    val textureShader = remember(textureBmp) {
        textureBmp?.let { BitmapShader(it, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP) }
    }

    // Reusable Paints for zero per-frame allocation
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val dstInPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        }
    }
    val innerShadePaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(0x33000000, PorterDuff.Mode.SRC_IN)
        }
    }
    val stripPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG) }
    val strokePaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE } }
    val fillPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    val texMatrix = remember { Matrix() }
    val clipPath = remember { AndroidPath() }
    val wavePath = remember { AndroidPath() }
    val ovalRect = remember { RectF() }
    val dstRect = remember { RectF() }

    Canvas(modifier = modifier.aspectRatio(aspectRatioValue)) {
        if (vesselBmp == null || maskBmp == null) return@Canvas
        val w = size.width
        val h = size.height
        dstRect.set(0f, 0f, w, h)

        drawIntoCanvas { composeCanvas ->
            val nc = composeCanvas.nativeCanvas
            val layerCount = nc.saveLayer(dstRect, null)
            nc.save()
            nc.clipRect(4f, 4f, w - 4f, h - 4f)
            // Subtle inner cavity darkening inside bottle
            nc.drawBitmap(maskBmp, null, dstRect, innerShadePaint)

            if (fill > 0.004f) {
                val eh = w * curveFraction * 2f
                val floor = h * bottomFraction
                val ceil = h * topFraction + eh * 0.5f
                val surface = floor - (floor - ceil) * fill
                val tau = (2.0 * PI).toFloat()
                val tilt = (sin(phase * tau * 3f) * 0.045f + sin(phase * tau * 7f + 1.3f) * 0.012f) *
                    min(1f, fill * 4f)
                val slope = tan(tilt)
                val reach = (kotlin.math.abs(slope) * w / 2f) + 2f
                val bodyTop = surface - reach

                // 1) Liquid Body
                nc.save()
                clipPath.reset()
                clipPath.moveTo(0f, surface - slope * w / 2f)
                clipPath.lineTo(w, surface + slope * w / 2f)
                clipPath.lineTo(w, h)
                clipPath.lineTo(0f, h)
                clipPath.close()
                nc.clipPath(clipPath)

                if (textureBmp != null && textureShader != null) {
                    drawWrappedCylinder(
                        nc = nc,
                        tex = textureBmp,
                        shader = textureShader,
                        paint = stripPaint,
                        matrix = texMatrix,
                        w = w,
                        y0 = bodyTop,
                        y1 = h,
                        turn = phase * 2f,
                        filter = flavorFilter
                    )
                    // 3D cylindrical side shading over shake texture
                    fillPaint.shader = LinearGradient(
                        0f, bodyTop, w, bodyTop,
                        intArrayOf(0x80000000.toInt(), 0x14000000, 0x1AFFFFFF, 0x0A000000, 0x8C000000.toInt()),
                        floatArrayOf(0f, 0.24f, 0.40f, 0.70f, 1f),
                        Shader.TileMode.CLAMP
                    )
                    nc.drawRect(0f, bodyTop, w, h, fillPaint)
                } else {
                    drawWaterInterior(
                        nc = nc,
                        fillPaint = fillPaint,
                        strokePaint = strokePaint,
                        wavePath = wavePath,
                        w = w,
                        h = h,
                        surface = surface,
                        floor = floor,
                        eh = eh,
                        bodyTop = bodyTop,
                        liquidColor = liquidColor,
                        phase = phase
                    )
                }

                // Bottom ambient depth darkening
                fillPaint.shader = LinearGradient(
                    0f, surface, 0f, floor + eh,
                    intArrayOf(0x00000000, 0x38000000),
                    null,
                    Shader.TileMode.CLAMP
                )
                nc.drawRect(0f, surface, w, floor + eh, fillPaint)
                nc.restore()

                // 2) Sloshing elliptical top meniscus surface
                val faceW = w * 1.04f
                ovalRect.set(w / 2f - faceW / 2f, surface - eh / 2f, w / 2f + faceW / 2f, surface + eh / 2f)
                nc.save()
                nc.translate(w / 2f, surface)
                nc.rotate(Math.toDegrees(tilt.toDouble()).toFloat())
                nc.translate(-w / 2f, -surface)

                nc.save()
                clipPath.reset()
                clipPath.addOval(ovalRect, AndroidPath.Direction.CW)
                nc.clipPath(clipPath)

                if (textureBmp != null && textureShader != null) {
                    drawWrappedCylinder(
                        nc = nc,
                        tex = textureBmp,
                        shader = textureShader,
                        paint = stripPaint,
                        matrix = texMatrix,
                        w = w,
                        y0 = ovalRect.top,
                        y1 = ovalRect.bottom,
                        turn = phase + 0.37f,
                        filter = flavorFilter
                    )
                    fillPaint.shader = RadialGradient(
                        ovalRect.centerX() - ovalRect.width() * 0.1f,
                        ovalRect.centerY() - ovalRect.height() * 0.15f,
                        ovalRect.width() * 0.55f,
                        intArrayOf(0x52FFFFFF, 0x1F000000),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    nc.drawOval(ovalRect, fillPaint)
                } else {
                    val hi = lerpColor(liquidColor, Color.White, 0.75f).copy(alpha = 0.70f).toArgb()
                    val mid = lerpColor(liquidColor, Color.White, 0.30f).copy(alpha = 0.35f).toArgb()
                    fillPaint.shader = RadialGradient(
                        ovalRect.centerX() - ovalRect.width() * 0.1f,
                        ovalRect.centerY() - ovalRect.height() * 0.1f,
                        ovalRect.width() * 0.55f,
                        intArrayOf(hi, mid),
                        null,
                        Shader.TileMode.CLAMP
                    )
                    nc.drawOval(ovalRect, fillPaint)
                }

                // Expanding subtle ripples on liquid surface
                strokePaint.strokeWidth = 0.9.dp.toPx()
                for (k in 0..2) {
                    val t = (phase * 4f + k / 3f) % 1f
                    val rx = sin(phase * tau * 2f + k) * w * 0.06f
                    val rw = ovalRect.width() * (0.20f + 0.75f * t)
                    val rh = ovalRect.height() * (0.20f + 0.75f * t)
                    val a = ((if (textureBmp == null) 0.32f else 0.18f) * (1f - t)).coerceIn(0f, 1f)
                    strokePaint.color = Color.White.copy(alpha = a).toArgb()
                    nc.drawOval(
                        ovalRect.centerX() + rx - rw / 2f,
                        ovalRect.centerY() - rh / 2f,
                        ovalRect.centerX() + rx + rw / 2f,
                        ovalRect.centerY() + rh / 2f,
                        strokePaint
                    )
                }
                nc.restore()

                // Front specular rim meniscus line
                wavePath.reset()
                for (i in 0..48) {
                    val a = 0.12f + (PI.toFloat() - 0.24f) * i / 48f
                    val ripple = sin(a * 9f - phase * tau * 10f) * eh * 0.035f
                    val px = ovalRect.centerX() + cos(a) * (ovalRect.width() / 2f - 0.5f)
                    val py = ovalRect.centerY() + sin(a) * (ovalRect.height() / 2f - 0.5f) + ripple
                    if (i == 0) wavePath.moveTo(px, py) else wavePath.lineTo(px, py)
                }
                strokePaint.strokeWidth = 1.15.dp.toPx()
                strokePaint.color = Color.White.copy(alpha = if (textureBmp == null) 0.76f else 0.35f).toArgb()
                nc.drawPath(wavePath, strokePaint)
                nc.restore()
            }

            nc.restore()
            // Clip liquid strictly inside bottle mask silhouette
            nc.drawBitmap(maskBmp, null, dstRect, dstInPaint)
            nc.restoreToCount(layerCount)

            // Draw real photorealistic 3D bottle/shaker overlay on top
            nc.drawBitmap(vesselBmp, null, dstRect, paint)
        }
    }
}

private fun drawWrappedCylinder(
    nc: android.graphics.Canvas,
    tex: Bitmap,
    shader: BitmapShader,
    paint: Paint,
    matrix: Matrix,
    w: Float,
    y0: Float,
    y1: Float,
    turn: Float,
    filter: ColorMatrixColorFilter?
) {
    val strips = 24
    val r = w / 2f
    val tile = tex.width / 4f
    val k = w * 0.92f / tile
    paint.colorFilter = filter
    paint.shader = shader
    for (i in 0 until strips) {
        val xa = w * i / strips
        val xb = w * (i + 1) / strips
        val xc = (xa + xb) / 2f
        val u = ((xc - r) / r).coerceIn(-0.995f, 0.995f)
        val theta = asin(u)
        val squeeze = cos(theta)
        val tx = r * theta / k + (turn % 1f) * tile + tile * 1.5f
        matrix.reset()
        matrix.setScale(k * squeeze, k)
        matrix.postTranslate(xc - k * squeeze * tx, 0f)
        shader.setLocalMatrix(matrix)
        nc.drawRect(xa - 0.5f, y0, xb + 0.5f, y1, paint)
    }
}

private fun drawWaterInterior(
    nc: android.graphics.Canvas,
    fillPaint: Paint,
    strokePaint: Paint,
    wavePath: AndroidPath,
    w: Float,
    h: Float,
    surface: Float,
    floor: Float,
    eh: Float,
    bodyTop: Float,
    liquidColor: Color,
    phase: Float
) {
    val deep = lerpColor(liquidColor, Color(0xFF0B3A66), 0.55f)
    val light = lerpColor(liquidColor, Color.White, 0.55f)

    // Vertical translucency gradient
    fillPaint.shader = LinearGradient(
        0f, surface, 0f, floor,
        intArrayOf(
            liquidColor.copy(alpha = 0.30f).toArgb(),
            liquidColor.copy(alpha = 0.42f).toArgb(),
            deep.copy(alpha = 0.62f).toArgb()
        ),
        floatArrayOf(0f, 0.45f, 1f),
        Shader.TileMode.CLAMP
    )
    nc.drawRect(0f, bodyTop, w, h, fillPaint)

    // Side edge refraction darkening
    fillPaint.shader = LinearGradient(
        0f, bodyTop, w, bodyTop,
        intArrayOf(
            deep.copy(alpha = 0.75f).toArgb(),
            deep.copy(alpha = 0f).toArgb(),
            0x00000000,
            deep.copy(alpha = 0f).toArgb(),
            deep.copy(alpha = 0.80f).toArgb()
        ),
        floatArrayOf(0f, 0.22f, 0.5f, 0.8f, 1f),
        Shader.TileMode.CLAMP
    )
    nc.drawRect(0f, bodyTop, w, h, fillPaint)

    // Vertical glass refraction light streaks
    fun streak(xf: Float, wf: Float, alpha: Float) {
        val left = w * xf - w * wf / 2f
        val right = left + w * wf
        fillPaint.shader = LinearGradient(
            left, surface, right, surface,
            intArrayOf(0x00FFFFFF, Color.White.copy(alpha = alpha).toArgb(), 0x00FFFFFF),
            null,
            Shader.TileMode.CLAMP
        )
        nc.drawRect(left, surface, right, h, fillPaint)
    }
    streak(0.27f, 0.07f, 0.32f)
    streak(0.36f, 0.03f, 0.18f)
    streak(0.74f, 0.12f, 0.12f)

    // Animated caustic waves
    val depth = floor - surface
    if (depth > 8f) {
        strokePaint.strokeWidth = 2f
        val tau = (2.0 * PI).toFloat()
        for (k in 0..3) {
            val y0 = floor - depth * (0.08f + 0.13f * k)
            if (y0 < surface + eh * 0.6f) break
            wavePath.reset()
            var x = 0f
            while (x <= w + 2f) {
                val y = y0 +
                    sin(x / w * PI.toFloat() * (3 + k) + phase * tau * (1f + k * 0.5f)) * 2.5f +
                    sin(x / w * PI.toFloat() * 7f - phase * tau * 2f) * 1.2f
                if (x == 0f) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
                x += 4f
            }
            strokePaint.color = light.copy(alpha = (0.22f - k * 0.04f).coerceAtLeast(0.03f)).toArgb()
            nc.drawPath(wavePath, strokePaint)
        }
    }

    // 9 rising glossy bubbles
    fillPaint.shader = null
    strokePaint.strokeWidth = 0.8f
    for (i in 0..8) {
        val speed = 2 + i % 3
        val k = (phase * speed + i / 9f) % 1f
        val y = floor - k * (floor - surface - eh * 0.45f)
        if (y < surface + eh * 0.45f) continue
        val x = w * (0.22f + 0.56f * ((i * 0.618f) % 1f)) + sin(phase * 20f + i * 1.7f) * w * 0.015f
        val r = w * (0.007f + 0.004f * (i % 3)) * (0.7f + 0.5f * k)
        val fade = 1f - k * 0.6f
        fillPaint.color = Color.White.copy(alpha = 0.12f * fade).toArgb()
        nc.drawCircle(x, y, r, fillPaint)
        strokePaint.color = Color.White.copy(alpha = 0.55f * fade).toArgb()
        nc.drawCircle(x, y, r, strokePaint)
        fillPaint.color = Color.White.copy(alpha = 0.70f * fade).toArgb()
        nc.drawCircle(x - r * 0.35f, y - r * 0.35f, r * 0.30f, fillPaint)
    }
}

private fun lerpColor(a: Color, b: Color, t: Float): Color {
    val c = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * c,
        green = a.green + (b.green - a.green) * c,
        blue = a.blue + (b.blue - a.blue) * c,
        alpha = a.alpha + (b.alpha - a.alpha) * c
    )
}

@Composable
fun WaterBottleGraphic(
    progress: Float,
    liquidTopColor: Color,
    liquidBottomColor: Color,
    modifier: Modifier = Modifier.height(166.dp)
) {
    PhotoVessel(
        vesselRes = R.drawable.vessel_water,
        maskRes = R.drawable.vessel_water_mask,
        progress = progress,
        liquidColor = Color(0xFF4FB4F2),
        aspectRatioValue = 202f / 640f,
        topFraction = 0.269f,
        bottomFraction = 0.989f,
        curveFraction = 0.08f,
        textureRes = null,
        modifier = modifier
    )
}

@Composable
fun ProteinShakerGraphic(
    progress: Float,
    liquidTopColor: Color,
    liquidBottomColor: Color,
    modifier: Modifier = Modifier.height(166.dp)
) {
    PhotoVessel(
        vesselRes = R.drawable.vessel_shake,
        maskRes = R.drawable.vessel_shake_mask,
        progress = progress,
        liquidColor = liquidTopColor,
        aspectRatioValue = 241f / 640f,
        topFraction = 0.407f,
        bottomFraction = 0.975f,
        curveFraction = 0.066f,
        textureRes = R.drawable.shake_texture,
        modifier = modifier
    )
}

/**
 * Exact Compose port of GymMane's 3D FoodSticker:
 * Supports bundled GymMane 3D WebP drawables ("res://food_..."), cached local files from Open Food Facts,
 * and live remote HTTPS URLs via Coil, with subtle tilt and soft ground contact shadow.
 */
@SuppressLint("DiscouragedApi")
@Composable
fun FoodStickerImage(
    imageUrl: String?,
    name: String,
    size: Dp = 48.dp,
    tilt: Boolean = true,
    shadow: Boolean = true,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val angle = if (tilt) ((name.hashCode() % 9) - 4) * 0.7f else 0f

    val bundledResId = remember(imageUrl) {
        if (FoodImageCache.isBundledRes(imageUrl)) {
            val resName = FoodImageCache.resName(imageUrl!!)
            context.resources.getIdentifier(resName, "drawable", context.packageName).takeIf { it != 0 }
        } else null
    }

    val isBundledAsset = remember(imageUrl) { FoodImageCache.isBundledAsset(imageUrl) }

    val localFile = remember(imageUrl) {
        if (!FoodImageCache.isBundledRes(imageUrl) && !isBundledAsset && !FoodImageCache.isRemoteUrl(imageUrl)) {
            FoodImageCache.resolveLocalFile(imageUrl)
        } else null
    }

    val isRemote = remember(imageUrl) { FoodImageCache.isRemoteUrl(imageUrl) }

    Box(
        modifier = modifier
            .size(size)
            .rotate(angle),
        contentAlignment = Alignment.Center
    ) {
        if (shadow && (bundledResId != null || isBundledAsset || localFile != null || isRemote)) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.76f)
                    .height(size * 0.18f)
                    .offset(y = size * 0.04f)
                    .background(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0x78000000), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )
        }

        when {
            bundledResId != null -> {
                Image(
                    painter = painterResource(id = bundledResId),
                    contentDescription = name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
            isBundledAsset -> {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(false)
                        .build(),
                    contentDescription = name,
                    contentScale = ContentScale.Fit,
                    loading = { FoodPlatePlaceholder(name = name, size = size) },
                    error = { FoodPlatePlaceholder(name = name, size = size) },
                    modifier = Modifier.fillMaxSize()
                )
            }
            localFile != null -> {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(localFile)
                        .crossfade(true)
                        .build(),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    loading = { FoodPlatePlaceholder(name = name, size = size) },
                    error = { FoodPlatePlaceholder(name = name, size = size) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            isRemote -> {
                SubcomposeAsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(imageUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    loading = { FoodPlatePlaceholder(name = name, size = size) },
                    error = { FoodPlatePlaceholder(name = name, size = size) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(2.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            }
            else -> {
                FoodPlatePlaceholder(name = name, size = size)
            }
        }
    }
}

@Composable
private fun FoodPlatePlaceholder(name: String, size: Dp) {
    // v1.2.1: placeholder disc + icon follow the theme (were fixed graphite hexes —
    // near-black discs on the white Daylight cards)
    val plateA = MaterialTheme.colorScheme.surfaceContainerHighest
    val plateB = MaterialTheme.colorScheme.surfaceContainerHigh
    val plateC = MaterialTheme.colorScheme.surfaceDim
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(size * 0.05f)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(plateA, plateB, plateC)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Restaurant,
            contentDescription = name,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(size * 0.36f)
        )
    }
}

/**
 * Composes up to 4 real 3D food stickers arranged on top of the active meal recessed plate dial,
 * directly matching GymMane's FoodPlate visual.
 */
@Composable
fun FoodPlateCluster(
    items: List<Pair<String?, String>>,
    size: Dp = 108.dp,
    modifier: Modifier = Modifier
) {
    val shown = items.take(4)
    val layout = when (shown.size) {
        1 -> listOf(Triple(0f, 0f, 0.68f))
        2 -> listOf(Triple(-0.18f, 0.04f, 0.52f), Triple(0.18f, -0.04f, 0.52f))
        3 -> listOf(Triple(-0.19f, 0.12f, 0.44f), Triple(0.19f, 0.12f, 0.44f), Triple(0f, -0.17f, 0.44f))
        else -> listOf(
            Triple(-0.18f, -0.16f, 0.40f),
            Triple(0.18f, -0.16f, 0.40f),
            Triple(-0.18f, 0.18f, 0.40f),
            Triple(0.18f, 0.18f, 0.40f)
        )
    }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val sizePx = with(density) { size.toPx() }

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        shown.forEachIndexed { idx, (img, name) ->
            val (fx, fy, fs) = layout[idx]
            val itemSize = size * fs
            FoodStickerImage(
                imageUrl = img,
                name = name,
                size = itemSize,
                tilt = true,
                shadow = true,
                modifier = Modifier.offset {
                    IntOffset((fx * sizePx).roundToInt(), (fy * sizePx).roundToInt())
                }
            )
        }
    }
}

/**
 * Real photorealistic 3D supplement product icons directly from GymMane open-source assets.
 */
@Composable
fun SupplementTubIcon(
    isPowderShaker: Boolean,
    isBar: Boolean = false,
    modifier: Modifier = Modifier.size(38.dp)
) {
    val resId = when {
        isBar -> R.drawable.supp_bar
        isPowderShaker -> R.drawable.peek_shake
        else -> R.drawable.peek_protein
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.72f)
                .height(6.dp)
                .background(
                    Brush.radialGradient(listOf(Color(0x66000000), Color.Transparent)),
                    shape = CircleShape
                )
        )
        Image(
            painter = painterResource(id = resId),
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize()
        )
    }
}

/**
 * Real 3D ceramic meal prep bowl composed from GymMane's original rice, broccoli, and chicken breast stickers.
 */
@Composable
fun MealPrepBowlIcon(modifier: Modifier = Modifier.size(66.dp)) {
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        val bowlSize = minOf(maxWidth, maxHeight)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        // v1.2.1: theme-following recessed tones (was fixed graphite)
                        colors = listOf(
                            MaterialTheme.colorScheme.surfaceContainerHighest,
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.surfaceDim
                        )
                    )
                )
        )
        FoodPlateCluster(
            items = listOf(
                "res://food_jasmine_rice" to "Rice",
                "res://food_chicken_breast" to "Chicken",
                "res://food_broccoli" to "Broccoli"
            ),
            size = bowlSize * 0.94f
        )
    }
}
