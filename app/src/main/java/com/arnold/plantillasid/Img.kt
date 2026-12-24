package com.arnold.plantillasid

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import android.util.LruCache
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object Img {
    val cache = object : LruCache<String, Bitmap>(48 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap) = value.byteCount
    }

    fun sample(w: Int, h: Int, maxSide: Int): Int {
        var s = 1
        while (max(w, h) / (s * 2) >= maxSide) s *= 2
        return s
    }

    fun bounds(file: File): Pair<Int, Int> {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, o)
        return o.outWidth to o.outHeight
    }

    fun decodeFile(file: File, maxSide: Int): Bitmap? {
        if (!file.exists()) return null
        val (w, h) = bounds(file)
        if (w <= 0) return null
        val o = BitmapFactory.Options().apply { inSampleSize = sample(w, h, maxSide) }
        return BitmapFactory.decodeFile(file.absolutePath, o)
    }

    fun thumb(file: File, side: Int = 360): Bitmap? {
        val k = file.absolutePath + "@" + side
        cache.get(k)?.let { return it }
        val b = decodeFile(file, side) ?: return null
        val s = side.toDouble() / max(b.width, b.height)
        val t = if (s < 1) Bitmap.createScaledBitmap(b, max(1, (b.width * s).roundToInt()), max(1, (b.height * s).roundToInt()), true) else b
        if (t !== b) b.recycle()
        cache.put(k, t)
        return t
    }

    /** Abre una imagen de la galería, corrige la rotación EXIF y la limita a maxSide. */
    fun loadUri(ctx: Context, uri: Uri, maxSide: Int = 2560): Bitmap? {
        val cr = ctx.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0) return null
        val opts = BitmapFactory.Options().apply { inSampleSize = sample(o.outWidth, o.outHeight, maxSide) }
        var b = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) } ?: return null
        val rot = try {
            cr.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (e: Exception) { 0f }
        if (rot != 0f) {
            val m = Matrix().apply { postRotate(rot) }
            b = Bitmap.createBitmap(b, 0, 0, b.width, b.height, m, true)
        }
        return b
    }

    /** Puntaje de nitidez (varianza del Laplaciano) sobre una copia de 512 px de ancho. */
    fun score(b: Bitmap): Double {
        val s = 512.0 / max(b.width, b.height)
        val sm = if (s < 1) Bitmap.createScaledBitmap(b, max(3, (b.width * s).roundToInt()), max(3, (b.height * s).roundToInt()), true) else b
        val w = sm.width
        val h = sm.height
        val px = IntArray(w * h)
        sm.getPixels(px, 0, w, 0, 0, w, h)
        if (sm !== b) sm.recycle()
        return Sharpness.laplacianVariance(Sharpness.toGray(px), w, h)
    }

    fun saveJpeg(b: Bitmap, file: File, q: Int = 95) {
        file.parentFile?.mkdirs()
        FileOutputStream(file).use { b.compress(Bitmap.CompressFormat.JPEG, q, it) }
    }

    /** Guarda en la galería, en Imágenes/PlantillasIdentidad[/sub]. */
    fun saveToGallery(ctx: Context, b: Bitmap, name: String, sub: String = "", png: Boolean = true): Uri? {
        val cv = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, if (png) "image/png" else "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/PlantillasIdentidad" + (if (sub.isNotEmpty()) "/$sub" else ""))
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val cr = ctx.contentResolver
        val uri = cr.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: return null
        try {
            val ok = cr.openOutputStream(uri)?.use {
                b.compress(if (png) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG, if (png) 100 else 95, it)
            } ?: false
            if (!ok) {
                cr.delete(uri, null, null)
                return null
            }
            cv.clear(); cv.put(MediaStore.Images.Media.IS_PENDING, 0)
            cr.update(uri, cv, null, null)
        } catch (e: Exception) {
            try { cr.delete(uri, null, null) } catch (_: Exception) {}
            return null
        }
        return uri
    }

    fun safeName(s: String) = s.replace(Regex("[^A-Za-z0-9áéíóúñÁÉÍÓÚÑ_-]+"), "_").trim('_').ifEmpty { "persona" }
}
