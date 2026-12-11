package com.grman.geofencing.data.zone

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import com.grman.geofencing.R

// Apparence d'une zone sur la map
data class ZoneTypeStyleData(
    val type: String,
    @StringRes val typeResId: Int,
    val color: Int,
    val emoji: String
)

// Liste avec tous les types dans ZoneTypeSelector (CreateZoneItems)
public val zoneTypeStyles = listOf(
    ZoneTypeStyleData("Nature", R.string.zone_type_nature, Color.parseColor("#22c55e"), "🌲"),
    ZoneTypeStyleData("Patrimoine", R.string.zone_type_patrimoine, Color.parseColor("#f59e0b"), "🏛️"),
    ZoneTypeStyleData("Insolite", R.string.zone_type_insolite, Color.parseColor("#a855f7"), "✨"),
    ZoneTypeStyleData("Autre", R.string.zone_type_other, Color.parseColor("#3b82f6"), "📍"),
)

val defaultZoneTypeStyle = zoneTypeStyles.last() // default = autre

// Nom sous lequel l'image est enregistrée dans le style de la carte.
fun iconName(type: String) = "zone-icon-$type"

// Pastille colorée avec un emoji au centre
// MapLibre sait pas afficher un emoji directement : on le dessine dans un Bitmap -> qu'on lui donne ensuite comme image
fun createZoneIcon(
    style: ZoneTypeStyleData,
    sizePx: Int = 96
): Bitmap {

    // Image vide carrée (ARGB = avec transparence), et un Canvas pour dessiner dedans
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val c = sizePx / 2f // centre de l'image

    // Disque rempli avec la couleur du type (-4f pour ne pas toucher le bord de l'image)
    val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.color }
    canvas.drawCircle(c, c, c - 4f, fill)

    // Contour blanc par-dessus
    val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        this.style = Paint.Style.STROKE
        strokeWidth = 5f
    }
    canvas.drawCircle(c, c, c - 4f, stroke)

    // Emoji : texte centré horizontalement, taille = moitié de l'image
    val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = sizePx * 0.5f
        textAlign = Paint.Align.CENTER
    }
    val y = c - (text.descent() + text.ascent()) / 2
    canvas.drawText(style.emoji, c, y, text)

    return bmp
}