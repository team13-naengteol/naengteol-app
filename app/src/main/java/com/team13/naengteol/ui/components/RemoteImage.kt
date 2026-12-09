package com.team13.naengteol.ui.components

// 담당: 윤정민 (1번) — 인터넷 주소의 사진을 불러와서 보여주는 부품 (API 요리 사진용)
// 별도 라이브러리 없이 안드로이드 기본 기능으로 불러오고, 한 번 불러온 사진은 기억해 둬요.

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val imageCache = LruCache<String, ImageBitmap>(40)

@Composable
fun RemoteImage(
    url: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    placeholder: String = "🍳"   // 사진을 불러오는 중이거나 실패했을 때 보여줄 이모지
) {
    val image by produceState<ImageBitmap?>(initialValue = imageCache.get(url), url) {
        if (value == null) {
            value = loadImage(url)?.also { imageCache.put(url, it) }
        }
    }

    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        val loaded = image
        if (loaded != null) {
            Image(
                bitmap = loaded,
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Text(placeholder, style = MaterialTheme.typography.headlineMedium)
        }
    }
}

/** 사진을 내려받아서 화면에 맞게 줄인 다음 반환 (실패하면 null) */
private suspend fun loadImage(url: String): ImageBitmap? = withContext(Dispatchers.IO) {
    // 식품안전나라 사진 주소는 http로 오는데, 서버가 https로 넘기면 안드로이드가 따라가지 않아요.
    // 그래서 https 주소를 먼저 시도하고, 안 되면 원래 주소로 다시 시도해요.
    val candidates = listOf(url.replaceFirst("http://", "https://"), url).distinct()
    for (candidate in candidates) {
        val bytes = runCatching { download(candidate) }.getOrNull() ?: continue
        val bitmap = runCatching { decode(bytes) }.getOrNull()
        if (bitmap != null) return@withContext bitmap
    }
    null
}

/** 주소에서 사진 파일을 내려받기. 다른 주소로 넘기면(리다이렉트) 최대 3번까지 따라가요. */
private fun download(startUrl: String): ByteArray? {
    var current = startUrl
    repeat(4) {
        val connection = URL(current).openConnection() as HttpURLConnection
        connection.connectTimeout = 10000
        connection.readTimeout = 10000
        connection.instanceFollowRedirects = false
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android) Naengteol")
        try {
            val code = connection.responseCode
            if (code in 300..399) {
                val next = connection.getHeaderField("Location") ?: return null
                current = URL(URL(current), next).toString()
                return@repeat
            }
            if (code != HttpURLConnection.HTTP_OK) return null
            return connection.inputStream.use { it.readBytes() }
        } finally {
            connection.disconnect()
        }
    }
    return null
}

/** 큰 사진은 메모리를 많이 써서, 가로세로 600px 정도로 줄여서 불러와요. */
private fun decode(bytes: ByteArray): ImageBitmap? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    var sample = 1
    while (bounds.outWidth / (sample * 2) >= 600 && bounds.outHeight / (sample * 2) >= 600) {
        sample *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
}
