package com.saku.finance.data.preferences

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object ProfileImageStorage {
    private const val AVATAR_FILE_NAME = "profile_avatar.jpg"
    private const val MAX_AVATAR_DIMENSION_PX = 512

    suspend fun saveProfileImage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            val decoded = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val source = ImageDecoder.createSource(context.contentResolver, sourceUri)
                    ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                        val largest = max(info.size.width, info.size.height)
                        if (largest > MAX_AVATAR_DIMENSION_PX && largest > 0) {
                            val ratio = MAX_AVATAR_DIMENSION_PX.toFloat() / largest.toFloat()
                            decoder.setTargetSize(
                                (info.size.width * ratio).toInt().coerceAtLeast(1),
                                (info.size.height * ratio).toInt().coerceAtLeast(1)
                            )
                        }
                        decoder.isMutableRequired = false
                    }
                } else {
                    context.contentResolver.openInputStream(sourceUri)?.use { stream ->
                        BitmapFactory.decodeStream(stream)
                    }
                }
            }.getOrNull() ?: return@withContext null

            val scaled = scaleDownIfNeeded(decoded, MAX_AVATAR_DIMENSION_PX)
            val targetFile = File(context.filesDir, AVATAR_FILE_NAME)

            FileOutputStream(targetFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }

            if (scaled !== decoded) {
                decoded.recycle()
            }
            scaled.recycle()

            targetFile.absolutePath
        }

    suspend fun clearProfileImage(context: Context) = withContext(Dispatchers.IO) {
        val targetFile = File(context.filesDir, AVATAR_FILE_NAME)
        if (targetFile.exists()) {
            targetFile.delete()
        }
    }

    suspend fun loadAvatarBitmap(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDimension: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val largest = max(width, height)
        if (largest <= maxDimension || largest <= 0) return bitmap

        val ratio = maxDimension.toFloat() / largest.toFloat()
        val matrix = Matrix().apply { postScale(ratio, ratio) }
        return Bitmap.createBitmap(bitmap, 0, 0, width, height, matrix, true)
    }
}
