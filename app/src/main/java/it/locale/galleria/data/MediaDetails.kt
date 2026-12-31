package it.locale.galleria.data

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface

data class MediaDetails(
    val width: Int,
    val height: Int,
    val camera: String?,
    val lens: String?,
    val aperture: String?,
    val exposure: String?,
    val iso: String?,
    val focal: String?,
    val latitude: Double?,
    val longitude: Double?,
)

/** Legge i metadati EXIF in locale. Le coordinate richiedono ACCESS_MEDIA_LOCATION. */
fun readDetails(context: Context, item: MediaItem): MediaDetails {
    var w = item.displayWidth
    var h = item.displayHeight
    if (item.isVideo || item.mimeType == "image/gif") {
        return MediaDetails(w, h, null, null, null, null, null, null, null, null)
    }
    val resolver = context.contentResolver
    val canLocate = context.checkSelfPermission(Manifest.permission.ACCESS_MEDIA_LOCATION) ==
        PackageManager.PERMISSION_GRANTED
    val exif = runCatching {
        val uri = if (canLocate) MediaStore.setRequireOriginal(item.uri) else item.uri
        resolver.openInputStream(uri)?.use { ExifInterface(it) }
    }.getOrNull() ?: runCatching {
        resolver.openInputStream(item.uri)?.use { ExifInterface(it) }
    }.getOrNull()
        ?: return MediaDetails(w, h, null, null, null, null, null, null, null, null)

    if (w <= 0 || h <= 0) {
        w = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
        h = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
    }
    val make = exif.getAttribute(ExifInterface.TAG_MAKE)?.trim().orEmpty()
    val model = exif.getAttribute(ExifInterface.TAG_MODEL)?.trim().orEmpty()
    val camera = when {
        model.isEmpty() -> make.ifEmpty { null }
        make.isEmpty() || model.startsWith(make, ignoreCase = true) -> model
        else -> "$make $model"
    }
    val fNumber = exif.getAttributeDouble(ExifInterface.TAG_F_NUMBER, 0.0)
    val exposureTime = exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0)
    val iso = exif.getAttributeInt(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, 0)
    // I mm con cui si indicano le fotocamere sono quelli equivalenti al 35 mm (es. 23);
    // la focale fisica dell'obiettivo (es. 7) si usa solo se la foto non riporta altro.
    val focal = exif.getAttributeInt(ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, 0).toDouble().takeIf { it > 0 }
        ?: exif.getAttributeDouble(ExifInterface.TAG_FOCAL_LENGTH, 0.0)
    val latLong = exif.latLong

    return MediaDetails(
        width = w,
        height = h,
        camera = camera,
        lens = exif.getAttribute(ExifInterface.TAG_LENS_MODEL)?.trim()?.ifEmpty { null },
        aperture = if (fNumber > 0) "f/" + trimNumber(fNumber) else null,
        exposure = when {
            exposureTime <= 0 -> null
            exposureTime >= 1 -> trimNumber(exposureTime) + " s"
            else -> "1/" + Math.round(1 / exposureTime) + " s"
        },
        iso = if (iso > 0) "ISO $iso" else null,
        focal = if (focal > 0) trimNumber(focal) + " mm" else null,
        latitude = latLong?.getOrNull(0)?.takeIf { latLong[0] != 0.0 || latLong[1] != 0.0 },
        longitude = latLong?.getOrNull(1)?.takeIf { latLong[0] != 0.0 || latLong[1] != 0.0 },
    )
}

private fun trimNumber(v: Double): String =
    if (v == Math.floor(v)) v.toLong().toString() else String.format("%.1f", v)
