package com.example.data.storage

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class LocalImageStorage(private val context: Context) {

    private val imagesRootDir: File
        get() = File(context.filesDir, "images").apply { if (!exists()) mkdirs() }

    suspend fun saveImageFromUri(uri: Uri, subfolder: String): String? = withContext(Dispatchers.IO) {
        runCatching {
            val targetDir = File(imagesRootDir, subfolder).apply { if (!exists()) mkdirs() }
            val outFile = File(targetDir, "img_${UUID.randomUUID()}.jpg")

            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, options)
            }

            val maxDim = 1280
            var sampleSize = 1
            while (options.outWidth / sampleSize > maxDim || options.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }

            val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOptions)
            } ?: return@runCatching null

            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 85, fos)
            }
            bitmap.recycle()
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveImageBytes(bytes: ByteArray, subfolder: String, fileName: String): String =
        withContext(Dispatchers.IO) {
            val targetDir = File(imagesRootDir, subfolder).apply { if (!exists()) mkdirs() }
            val outFile = File(targetDir, fileName)
            FileOutputStream(outFile).use { it.write(bytes) }
            outFile.absolutePath
        }

    fun getRelativeImagePath(absolutePath: String): String? {
        val rootPath = imagesRootDir.absolutePath
        return if (absolutePath.startsWith(rootPath)) {
            absolutePath.removePrefix(rootPath).trimStart(File.separatorChar)
        } else {
            val file = File(absolutePath)
            if (file.exists()) "restored/${file.name}" else null
        }
    }

    fun resolveRelativeImagePath(relativePath: String): File {
        val file = File(imagesRootDir, relativePath)
        file.parentFile?.let { if (!it.exists()) it.mkdirs() }
        return file
    }

    fun deleteImage(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.absolutePath.startsWith(context.filesDir.absolutePath)) {
                file.delete()
            }
        }
    }
}
