package com.grman.geofencing.data.zone

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import androidx.compose.ui.res.stringResource
import com.grman.geofencing.R
import java.io.ByteArrayOutputStream
import kotlin.math.max

private val ALLOWED_MIME_TYPES = setOf("image/jpeg", "image/png", "image/webp") // formats acceptés
private val HEIC_MIME_TYPES = setOf("image/heic", "image/heif") // photos iphone qu'on convertit en jpeg
private const val MAX_PHOTO_BYTES = 10 * 1024 * 1024 // 10Mo max
private const val MAX_DIMENSION = 2048   // côté le plus long, en pixels
private const val JPEG_QUALITY = 90

fun ContentResolver.readPhoto(uri: Uri): PhotoData {
    val mime = getType(uri) ?: "image/jpeg" // type fichier

    val photo = when (mime) {
        in ALLOWED_MIME_TYPES -> PhotoData(readBytes(uri), mime)
        in HEIC_MIME_TYPES -> convertToJpeg(uri)
        else -> throw IllegalArgumentException(
            "Format non supporté (JPEG, PNG, WebP ou HEIC uniquement)"
        )
    }

    require(photo.bytes.size <= MAX_PHOTO_BYTES) { "Photo trop lourde (max 10 Mo)" }

    return photo
}

// ouvre flux de lecture sur le fichier -> renvoie byte array
private fun ContentResolver.readBytes(uri: Uri): ByteArray =
    openInputStream(uri)?.use { it.readBytes() } ?: error("Impossible de lire la photo")

// HEIC -> JPEG
private fun ContentResolver.convertToJpeg(uri: Uri): PhotoData {

    val source = ImageDecoder.createSource(this, uri)
    val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE

        // Réduit les très grandes photos (12 Mpx+) pour limiter mémoire et poids
        val longest = max(info.size.width, info.size.height)
        if (longest > MAX_DIMENSION) {
            val scale = MAX_DIMENSION.toFloat() / longest
            decoder.setTargetSize(
                (info.size.width * scale).toInt(),
                (info.size.height * scale).toInt()
            )
        }
    }

    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
    bitmap.recycle()

    return PhotoData(out.toByteArray(), "image/jpeg")
}