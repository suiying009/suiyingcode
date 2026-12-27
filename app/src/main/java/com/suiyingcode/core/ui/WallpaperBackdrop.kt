package com.suiyingcode.core.ui

import android.graphics.BitmapFactory
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 聊天页壁纸渲染层：全屏裁剪铺底 + 可选模糊 + 主题色遮罩。
 *
 * 遮罩取当前主题的 background，因此浅色主题下是柔白蒙层、深色主题下是压暗蒙层，
 * 无需为明暗两套分别配置颜色。仅覆盖在聊天内容之下，玻璃组件的 Haze 可直接折射这层图像。
 */
@Composable
fun WallpaperBackdrop(
    imagePath: String?,
    dim: Float,
    blur: Float,
    modifier: Modifier = Modifier
) {
    if (imagePath == null) return
    val config = LocalConfiguration.current
    val density = LocalDensity.current
    val targetEdge = with(density) {
        maxOf(config.screenWidthDp, config.screenHeightDp).dp.toPx().toInt().coerceIn(1080, 2560)
    }
    val bitmap by produceState<ImageBitmap?>(initialValue = null, imagePath, targetEdge) {
        value = withContext(Dispatchers.IO) { decodeWallpaper(imagePath, targetEdge) }
    }
    val scrim = MaterialTheme.colorScheme.background.copy(alpha = dim.coerceIn(0f, 0.95f))
    val blurActive = blur > 0.5f
    val canBlur = blurActive && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Box(modifier = modifier.clipToBounds()) {
        bitmap?.let { image ->
            Image(
                bitmap = image,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    // 模糊会从边界向内衰减，先把图层略微放大再模糊，避免四周出现透明软边。
                    .graphicsLayer {
                        if (canBlur) {
                            scaleX = 1.08f
                            scaleY = 1.08f
                        }
                    }
                    .then(
                        if (canBlur) {
                            Modifier.blur(blur.dp, edgeTreatment = BlurredEdgeTreatment.Rectangle)
                        } else Modifier
                    )
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(scrim)
        )
    }
}

/** 按目标屏幕长边采样解码壁纸，控制图片内存占用；失败返回 null。 */
private fun decodeWallpaper(path: String, targetEdge: Int): ImageBitmap? = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, bounds)
    val width = bounds.outWidth
    val height = bounds.outHeight
    if (width <= 0 || height <= 0) return null
    var sample = 1
    while (maxOf(width, height) / (sample * 2) >= targetEdge) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    BitmapFactory.decodeFile(path, opts)?.asImageBitmap()
}.getOrNull()
