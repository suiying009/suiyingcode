package com.suiyingcode.feature.settings.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.datastore.preferences.core.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.FileOutputStream
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * 聊天页自定义壁纸设置。
 *
 * @param imagePath 压缩后的壁纸文件绝对路径；null 表示跟随主题。
 * @param dim 主题色遮罩浓度（0~[MAX_DIM]），越高文字越清晰、壁纸越淡。
 * @param blur 壁纸模糊半径（dp，0~[MAX_BLUR]），制造景深并压低背景干扰。
 */
data class ChatWallpaperSettings(
    val imagePath: String? = null,
    val dim: Float = DEFAULT_DIM,
    val blur: Float = DEFAULT_BLUR
) {
    val isActive: Boolean get() = imagePath != null

    companion object {
        const val DEFAULT_DIM = 0.45f
        const val MAX_DIM = 0.8f
        const val DEFAULT_BLUR = 6f
        const val MAX_BLUR = 30f

        val Default = ChatWallpaperSettings()
    }
}

/**
 * 聊天壁纸仓库：选中的图片会按长边上限缩小、按 EXIF 摆正后保存为 JPEG，
 * 文件放在私有目录，不依赖相册 content URI 的临时授权。
 */
@Singleton
class ChatWallpaperRepository @Inject constructor(
    @param:ApplicationContext private val context: Context
) {
    private companion object {
        /** 壁纸解码长边上限：覆盖主流手机竖屏分辨率，同时控制解码内存。 */
        const val MAX_EDGE = 2400
        const val JPEG_QUALITY = 90
    }

    private val wallpaperDir = File(context.filesDir, "chat-wallpapers")

    val settingsFlow: Flow<ChatWallpaperSettings> = context.themeDataStore.data
        .map { prefs ->
            val path = prefs[CHAT_WALLPAPER_PATH_KEY]?.takeIf { File(it).isFile }
            ChatWallpaperSettings(
                imagePath = path,
                dim = (prefs[CHAT_WALLPAPER_DIM_KEY] ?: ChatWallpaperSettings.DEFAULT_DIM)
                    .coerceIn(0f, ChatWallpaperSettings.MAX_DIM),
                blur = (prefs[CHAT_WALLPAPER_BLUR_KEY] ?: ChatWallpaperSettings.DEFAULT_BLUR)
                    .coerceIn(0f, ChatWallpaperSettings.MAX_BLUR)
            )
        }
        .distinctUntilChanged()

    /** 选择新壁纸：先压缩落盘成功，再更新 DataStore 并删除旧图；失败时旧壁纸保持不变。 */
    suspend fun setWallpaper(uri: Uri) {
        val saved = withContext(Dispatchers.IO) { saveWallpaper(uri) } ?: return
        var oldPath: String? = null
        context.themeDataStore.edit { prefs ->
            oldPath = prefs[CHAT_WALLPAPER_PATH_KEY]
            prefs[CHAT_WALLPAPER_PATH_KEY] = saved.absolutePath
        }
        oldPath?.takeIf { it != saved.absolutePath }?.let { runCatching { File(it).delete() } }
    }

    /** 移除壁纸并删除私有目录中的图片文件。 */
    suspend fun clearWallpaper() {
        var oldPath: String? = null
        context.themeDataStore.edit { prefs ->
            oldPath = prefs.remove(CHAT_WALLPAPER_PATH_KEY)
        }
        oldPath?.let { runCatching { File(it).delete() } }
    }

    suspend fun setDim(dim: Float) {
        context.themeDataStore.edit {
            it[CHAT_WALLPAPER_DIM_KEY] = dim.coerceIn(0f, ChatWallpaperSettings.MAX_DIM)
        }
    }

    suspend fun setBlur(blur: Float) {
        context.themeDataStore.edit {
            it[CHAT_WALLPAPER_BLUR_KEY] = blur.coerceIn(0f, ChatWallpaperSettings.MAX_BLUR)
        }
    }

    private fun saveWallpaper(uri: Uri): File? {
        if (!wallpaperDir.exists() && !wallpaperDir.mkdirs()) return null
        val target = File(wallpaperDir, "wallpaper_${System.currentTimeMillis()}.jpg")
        val temp = File(wallpaperDir, "${target.name}.tmp")
        return try {
            val bitmap = decodePicked(uri) ?: return null
            try {
                val written = FileOutputStream(temp).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                if (!written) return null
            } finally {
                bitmap.recycle()
            }
            if (temp.length() <= 0L) {
                temp.delete()
                return null
            }
            if (target.exists()) target.delete()
            if (!temp.renameTo(target)) {
                temp.delete()
                return null
            }
            target
        } catch (_: Exception) {
            temp.delete()
            null
        } catch (_: OutOfMemoryError) {
            temp.delete()
            null
        }
    }

    private fun decodePicked(uri: Uri): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeWithImageDecoder(uri)
        else decodeWithBitmapFactory(uri)

    /** API 28+：ImageDecoder 自动处理 EXIF 方向，并在解码阶段按目标尺寸缩放。 */
    private fun decodeWithImageDecoder(uri: Uri): Bitmap? = runCatching {
        val source = ImageDecoder.createSource(context.contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val width = info.size.width
            val height = info.size.height
            val longest = maxOf(width, height)
            if (longest > MAX_EDGE) {
                val scale = MAX_EDGE.toFloat() / longest
                decoder.setTargetSize(
                    (width * scale).roundToInt().coerceAtLeast(1),
                    (height * scale).roundToInt().coerceAtLeast(1)
                )
            }
        }
    }.getOrNull()

    /** API 26~27：采样解码 → 按 EXIF 摆正 → 长边缩到上限。 */
    private fun decodeWithBitmapFactory(uri: Uri): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        val width = bounds.outWidth
        val height = bounds.outHeight
        if (width <= 0 || height <= 0) return null
        var sample = 1
        while (maxOf(width, height) / (sample * 2) >= MAX_EDGE) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return null
        val orientation = context.contentResolver.openInputStream(uri)?.use { input ->
            runCatching {
                ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)
        } ?: ExifInterface.ORIENTATION_NORMAL
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> { matrix.postRotate(90f); matrix.postScale(-1f, 1f) }
            ExifInterface.ORIENTATION_TRANSVERSE -> { matrix.postRotate(270f); matrix.postScale(-1f, 1f) }
            else -> Unit
        }
        val oriented = if (matrix.isIdentity) decoded
        else Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
            .also { if (it !== decoded) decoded.recycle() }
        val longest = maxOf(oriented.width, oriented.height)
        if (longest > MAX_EDGE) {
            val scale = MAX_EDGE.toFloat() / longest
            val scaled = Bitmap.createScaledBitmap(
                oriented,
                (oriented.width * scale).roundToInt().coerceAtLeast(1),
                (oriented.height * scale).roundToInt().coerceAtLeast(1),
                true
            )
            if (scaled !== oriented) oriented.recycle()
            scaled
        } else oriented
    }.getOrNull()
}
