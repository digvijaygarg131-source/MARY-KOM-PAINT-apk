package com.example.util

import android.content.Context
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

object DrawableBitmapCache {
    private val cache = ConcurrentHashMap<Int, ImageBitmap>()

    fun getCached(@DrawableRes resId: Int): ImageBitmap? = cache[resId]

    suspend fun loadAsync(context: Context, @DrawableRes resId: Int): ImageBitmap? {
        cache[resId]?.let { return it }
        return withContext(Dispatchers.IO) {
            cache[resId]?.let { return@withContext it }
            val opts = BitmapFactory.Options().apply {
                inPreferredConfig = android.graphics.Bitmap.Config.RGB_565
            }
            val bitmap = BitmapFactory.decodeResource(context.resources, resId, opts)
            bitmap?.asImageBitmap()?.also { cached ->
                cache.putIfAbsent(resId, cached)
            }
        }
    }
}

@Composable
fun rememberAsyncDrawableBitmap(@DrawableRes resId: Int): ImageBitmap? {
    val context = LocalContext.current.applicationContext
    val bitmap by produceState(initialValue = DrawableBitmapCache.getCached(resId), key1 = resId) {
        if (value == null) {
            value = DrawableBitmapCache.loadAsync(context, resId)
        }
    }
    return bitmap
}
