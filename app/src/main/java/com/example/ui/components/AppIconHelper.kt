package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

private object AppIconMemoryCache {
    val cache = ConcurrentHashMap<String, ImageBitmap>()
    val missing = ConcurrentHashMap.newKeySet<String>()
}

@Composable
fun InstalledAppIconBadge(
    packageName: String,
    contentDescription: String?,
    fallbackIcon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    sizeDp: Int = 38
) {
    val context = LocalContext.current
    val bitmap by produceState<ImageBitmap?>(
        initialValue = AppIconMemoryCache.cache[packageName],
        key1 = packageName
    ) {
        if (value != null || packageName.isBlank() || AppIconMemoryCache.missing.contains(packageName)) {
            return@produceState
        }
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                if (drawable is BitmapDrawable && drawable.bitmap != null && !drawable.bitmap.isRecycled) {
                    drawable.bitmap.asImageBitmap()
                } else {
                    val bmp = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
                    val canvas = Canvas(bmp)
                    drawable.setBounds(0, 0, canvas.width, canvas.height)
                    drawable.draw(canvas)
                    bmp.asImageBitmap()
                }
            }.getOrNull()
        }
        if (loaded != null) {
            AppIconMemoryCache.cache[packageName] = loaded
            value = loaded
        } else {
            AppIconMemoryCache.missing.add(packageName)
        }
    }

    val shape = RoundedCornerShape((sizeDp / 3).dp)
    if (bitmap != null) {
        Box(
            modifier = modifier
                .size(sizeDp.dp)
                .clip(shape)
                .background(accent.copy(alpha = 0.08f))
                .border(1.dp, accent.copy(alpha = 0.35f), shape)
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = bitmap!!,
                contentDescription = contentDescription,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size((sizeDp - 6).dp)
                    .clip(RoundedCornerShape(((sizeDp - 6) / 3).dp))
            )
        }
    } else {
        CompactIconBadge(
            icon = fallbackIcon,
            accent = accent,
            modifier = modifier,
            sizeDp = sizeDp,
            iconSizeDp = (sizeDp * 0.52f).toInt().coerceAtLeast(16)
        )
    }
}
