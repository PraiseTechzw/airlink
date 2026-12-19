package com.example.core.designsystem

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object AppIconMemoryCache {
    private val cache = object : LruCache<String, Bitmap>(128) {}
    fun get(pkg: String): Bitmap? = cache.get(pkg)
    fun put(pkg: String, bmp: Bitmap) {
        cache.put(pkg, bmp)
    }
}

private fun drawableToBitmap(drawable: Drawable, sizePx: Int = 128): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
        return drawable.bitmap
    }
    val w = drawable.intrinsicWidth.takeIf { it > 0 } ?: sizePx
    val h = drawable.intrinsicHeight.takeIf { it > 0 } ?: sizePx
    val bmp = Bitmap.createBitmap(w.coerceAtMost(sizePx), h.coerceAtMost(sizePx), Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bmp)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bmp
}

/**
 * Loads the REAL installed Android launcher icon via PackageManager off-thread
 * with an in-memory LRU cache so Share Apps displays every real app's authentic icon.
 */
@Composable
fun InstalledAppIcon(
    packageName: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(packageName) { mutableStateOf(AppIconMemoryCache.get(packageName)) }

    LaunchedEffect(packageName) {
        if (bitmap == null) {
            val loaded = withContext(Dispatchers.IO) {
                runCatching {
                    val drawable = context.packageManager.getApplicationIcon(packageName)
                    drawableToBitmap(drawable, 144).also { AppIconMemoryCache.put(packageName, it) }
                }.getOrNull()
            }
            bitmap = loaded
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = modifier.clip(RoundedCornerShape(12.dp))
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Apps,
                contentDescription = contentDescription,
                tint = AirLinkThemeTokens.current.iconTintMuted,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/**
 * Authentic crisp vector Windows 4-pane logo.
 */
@Composable
fun WindowsLogoIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF3FA9F5)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val gap = w * 0.08f
        val cellW = (w - gap) / 2f
        val cellH = (h - gap) / 2f
        drawRoundRect(tint, Offset(0f, 0f), Size(cellW, cellH), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(cellW + gap, 0f), Size(cellW, cellH), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(0f, cellH + gap), Size(cellW, cellH), CornerRadius(w * 0.06f))
        drawRoundRect(tint, Offset(cellW + gap, cellH + gap), Size(cellW, cellH), CornerRadius(w * 0.06f))
    }
}

/**
 * Authentic crisp vector Web Globe with latitude/longitude meridians.
 */
@Composable
fun WebGlobeIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF56C2FF)
) {
    Canvas(modifier = modifier) {
        val stroke = size.minDimension * 0.075f
        val r = size.minDimension / 2f - stroke
        val c = Offset(size.width / 2f, size.height / 2f)
        drawCircle(tint, radius = r, center = c, style = Stroke(width = stroke))
        drawOval(
            color = tint,
            topLeft = Offset(c.x - r * 0.46f, c.y - r),
            size = Size(r * 0.92f, r * 2f),
            style = Stroke(width = stroke * 0.85f)
        )
        drawLine(tint, Offset(c.x - r, c.y), Offset(c.x + r, c.y), strokeWidth = stroke * 0.85f)
        drawLine(tint, Offset(c.x - r * 0.86f, c.y - r * 0.46f), Offset(c.x + r * 0.86f, c.y - r * 0.46f), strokeWidth = stroke * 0.7f)
        drawLine(tint, Offset(c.x - r * 0.86f, c.y + r * 0.46f), Offset(c.x + r * 0.86f, c.y + r * 0.46f), strokeWidth = stroke * 0.7f)
    }
}

/**
 * Authentic crisp Linux silhouette emblem (friendly stylized penguin badge).
 */
@Composable
fun LinuxLogoIcon(
    modifier: Modifier = Modifier,
    bodyColor: Color = Color(0xFF23293E),
    bellyColor: Color = Color.White,
    accentColor: Color = Color(0xFFFFB547)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Feet
        drawOval(accentColor, Offset(w * 0.16f, h * 0.79f), Size(w * 0.28f, h * 0.14f))
        drawOval(accentColor, Offset(w * 0.56f, h * 0.79f), Size(w * 0.28f, h * 0.14f))
        // Body
        drawOval(bodyColor, Offset(w * 0.14f, h * 0.24f), Size(w * 0.72f, h * 0.64f))
        // Head
        drawCircle(bodyColor, radius = w * 0.24f, center = Offset(w * 0.50f, h * 0.27f))
        // Belly
        drawOval(bellyColor, Offset(w * 0.28f, h * 0.40f), Size(w * 0.44f, h * 0.44f))
        // Eyes
        drawCircle(bellyColor, radius = w * 0.065f, center = Offset(w * 0.41f, h * 0.25f))
        drawCircle(bellyColor, radius = w * 0.065f, center = Offset(w * 0.59f, h * 0.25f))
        drawCircle(Color.Black, radius = w * 0.032f, center = Offset(w * 0.42f, h * 0.255f))
        drawCircle(Color.Black, radius = w * 0.032f, center = Offset(w * 0.58f, h * 0.255f))
        // Beak
        val beak = Path().apply {
            moveTo(w * 0.42f, h * 0.31f)
            lineTo(w * 0.58f, h * 0.31f)
            lineTo(w * 0.50f, h * 0.40f)
            close()
        }
        drawPath(beak, accentColor)
    }
}

/**
 * Authentic crisp Android bot head glyph.
 */
@Composable
fun AndroidBotIcon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFF2FE38D)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = w * 0.075f
        // Antennae
        drawLine(tint, Offset(w * 0.34f, h * 0.28f), Offset(w * 0.22f, h * 0.12f), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(tint, Offset(w * 0.66f, h * 0.28f), Offset(w * 0.78f, h * 0.12f), strokeWidth = stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
        // Dome head
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = true,
            topLeft = Offset(w * 0.10f, h * 0.24f),
            size = Size(w * 0.80f, h * 0.76f)
        )
        // Eyes
        drawCircle(Color(0xFF0A141E), radius = w * 0.055f, center = Offset(w * 0.35f, h * 0.48f))
        drawCircle(Color(0xFF0A141E), radius = w * 0.055f, center = Offset(w * 0.65f, h * 0.48f))
        // Body pill
        drawRoundRect(tint, Offset(w * 0.14f, h * 0.67f), Size(w * 0.72f, h * 0.24f), CornerRadius(w * 0.08f))
    }
}
