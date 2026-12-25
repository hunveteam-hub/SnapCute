package com.example.data.local

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class StripLocalRepository(
    private val context: Context,
    private val dao: SavedStripDao
) {
    private val stripsDir: File
        get() = File(context.filesDir, "strips").apply { if (!exists()) mkdirs() }

    val allStrips: Flow<List<SavedStripEntity>> = dao.observeAll()

    fun observeByLayout(layoutId: String): Flow<List<SavedStripEntity>> =
        dao.observeByLayout(layoutId)

    suspend fun getById(id: Long): SavedStripEntity? = dao.getById(id)

    suspend fun saveBitmapToInternal(bitmap: Bitmap, prefix: String): String =
        withContext(Dispatchers.IO) {
            val file = File(stripsDir, "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            file.absolutePath
        }

    suspend fun saveBytesToInternal(bytes: ByteArray, prefix: String, extension: String): String =
        withContext(Dispatchers.IO) {
            val file = File(stripsDir, "${prefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension")
            FileOutputStream(file).use { out ->
                out.write(bytes)
            }
            file.absolutePath
        }

    suspend fun loadBitmap(path: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.exists()) return@withContext null
        BitmapFactory.decodeFile(file.absolutePath)
    }

    suspend fun saveStripRecord(
        stripBitmap: Bitmap,
        frameBitmaps: List<Bitmap>,
        layoutId: String,
        frameThemeId: String,
        filterId: String,
        caption: String,
        subtitle: String,
        dateStampEnabled: Boolean,
        gifBytes: ByteArray? = null
    ): SavedStripEntity = withContext(Dispatchers.IO) {
        val stripPath = saveBitmapToInternal(stripBitmap, "strip")
        val framePaths = frameBitmaps.mapIndexed { idx, bmp ->
            saveBitmapToInternal(bmp, "frame_$idx")
        }
        val gifPath = gifBytes?.let { saveBytesToInternal(it, "flipbook", "gif") }

        val entity = SavedStripEntity(
            layoutId = layoutId,
            frameThemeId = frameThemeId,
            filterId = filterId,
            caption = caption.trim(),
            subtitle = subtitle.trim(),
            stripImagePath = stripPath,
            gifPath = gifPath,
            framePathsCsv = framePaths.joinToString("|"),
            dateStampEnabled = dateStampEnabled
        )
        val id = dao.insert(entity)
        entity.copy(id = id)
    }

    suspend fun updateStripGif(entity: SavedStripEntity, gifBytes: ByteArray): SavedStripEntity =
        withContext(Dispatchers.IO) {
            entity.gifPath?.let { old -> File(old).delete() }
            val newPath = saveBytesToInternal(gifBytes, "flipbook", "gif")
            val updated = entity.copy(gifPath = newPath)
            dao.update(updated)
            updated
        }

    suspend fun deleteStrip(entity: SavedStripEntity) = withContext(Dispatchers.IO) {
        dao.deleteById(entity.id)
        File(entity.stripImagePath).takeIf { it.exists() }?.delete()
        entity.gifPath?.let { File(it).takeIf { f -> f.exists() }?.delete() }
        entity.framePaths.forEach { path ->
            File(path).takeIf { it.exists() }?.delete()
        }
    }

    suspend fun exportImageToGallery(
        filePath: String,
        mimeType: String,
        displayName: String
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val source = File(filePath)
            require(source.exists()) { "Fail tidak ditemui untuk disimpan." }

            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, displayName)
                put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.MediaColumns.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/SnapComel"
                    )
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: throw IllegalStateException("Tidak dapat mencipta fail dalam galeri peranti.")

            resolver.openOutputStream(uri)?.use { out ->
                source.inputStream().use { input -> input.copyTo(out) }
            } ?: throw IllegalStateException("Gagal menulis data imej ke galeri.")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                contentValues.clear()
                contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, contentValues, null, null)
            }
            displayName
        }
    }

    fun buildShareIntent(filePath: String, mimeType: String, chooserTitle: String): Intent? {
        val file = File(filePath)
        if (!file.exists()) return null
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
}
