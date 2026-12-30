package com.caavo0.launcher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

const val WALLPAPER_PHOTO = -1
const val WALLPAPER_SYSTEM = -2

class Preset(val name: String, val top: Long, val bottom: Long, val a: Long, val b: Long, val c: Long)

val presets = listOf(
    Preset("Ametist", 0xFF2B1459, 0xFF0A0518, 0xFF9B5CFF, 0xFFE25FB5, 0xFF3D6BFF),
    Preset("Şafak", 0xFF3A1C4A, 0xFF12091C, 0xFFFF8A65, 0xFFD9569B, 0xFF7C5CFF),
    Preset("Okyanus", 0xFF062B4F, 0xFF030B17, 0xFF1FB6D9, 0xFF3D5AFE, 0xFF29D3A5),
    Preset("Zümrüt", 0xFF07362F, 0xFF030F0D, 0xFF2ED58B, 0xFF1C8FA8, 0xFFB6E35A),
    Preset("Grafit", 0xFF2A2C33, 0xFF08090B, 0xFF7E879B, 0xFF4B5268, 0xFFB7BDCB)
)

/** sharp: zemin, soft: seffaf cam, blurred: buzlu cam. */
class Wallpapers(val sharp: ImageBitmap, val soft: ImageBitmap, val blurred: ImageBitmap)

private fun photoFile(context: Context) = File(context.filesDir, "wallpaper.jpg")

fun savePhoto(context: Context, uri: Uri): Boolean = runCatching {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, bounds) }
    val options = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / inSampleSize > 2600) inSampleSize *= 2
    }
    val bitmap = context.contentResolver.openInputStream(uri)!!.use { BitmapFactory.decodeStream(it, null, options) }!!
    photoFile(context).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
}.isSuccess

fun buildWallpapers(context: Context, id: Int, width: Int, height: Int): Wallpapers {
    val sharp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(sharp)
    val photo = if (id == WALLPAPER_PHOTO) BitmapFactory.decodeFile(photoFile(context).path) else null
    if (photo != null) {
        val scale = maxOf(width / photo.width.toFloat(), height / photo.height.toFloat())
        canvas.translate((width - photo.width * scale) / 2, (height - photo.height * scale) / 2)
        canvas.scale(scale, scale)
        canvas.drawBitmap(photo, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
    } else {
        paintPreset(canvas, presets.getOrElse(id) { presets[0] }, width.toFloat(), height.toFloat())
    }
    return Wallpapers(
        sharp.asImageBitmap(),
        blur(sharp, 4, 2).asImageBitmap(),
        blur(sharp, 10, 5).asImageBitmap()
    )
}

private fun paintPreset(canvas: Canvas, p: Preset, w: Float, h: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
    paint.shader = LinearGradient(0f, 0f, 0f, h, p.top.toInt(), p.bottom.toInt(), Shader.TileMode.CLAMP)
    canvas.drawRect(0f, 0f, w, h, paint)
    fun orb(x: Float, y: Float, radius: Float, color: Long) {
        val solid = color.toInt()
        paint.shader = RadialGradient(
            x, y, radius,
            intArrayOf(solid, solid and 0x00FFFFFF or 0x88000000.toInt(), solid and 0x00FFFFFF),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
        )
        canvas.drawCircle(x, y, radius, paint)
    }
    // Yumusak isik kureleri: cam yuzeylerin arkasinda renk degisimi olsun.
    orb(w * 0.92f, h * 0.13f, w * 0.72f, p.a)
    orb(w * 0.02f, h * 0.46f, w * 0.68f, p.b)
    orb(w * 0.82f, h * 0.84f, w * 0.80f, p.c)
    orb(w * 0.10f, h * 0.98f, w * 0.48f, p.a)
}

/** Kucult + kutu bulanikligi. Bir kez hesaplanir, cizimde bedava. */
private fun blur(source: Bitmap, shrink: Int, radius: Int): Bitmap {
    val w = (source.width / shrink).coerceAtLeast(1)
    val h = (source.height / shrink).coerceAtLeast(1)
    val small = Bitmap.createScaledBitmap(source, w, h, true).copy(Bitmap.Config.ARGB_8888, true)
    val src = IntArray(w * h)
    small.getPixels(src, 0, w, 0, 0, w, h)
    val tmp = IntArray(w * h)
    repeat(3) {
        pass(src, tmp, w, h, radius)
        pass(tmp, src, h, w, radius)
    }
    small.setPixels(src, 0, w, 0, 0, w, h)
    return small
}

/** Satirlari bulaniklastirip devrik yazar; iki kez cagrilinca iki yon tamamlanir. */
private fun pass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val n = 2 * r + 1
    for (y in 0 until h) {
        var red = 0
        var green = 0
        var blue = 0
        for (i in -r..r) {
            val c = src[y * w + i.coerceIn(0, w - 1)]
            red += c shr 16 and 255
            green += c shr 8 and 255
            blue += c and 255
        }
        for (x in 0 until w) {
            dst[x * h + y] = -0x1000000 or (red / n shl 16) or (green / n shl 8) or (blue / n)
            val add = src[y * w + (x + r + 1).coerceAtMost(w - 1)]
            val sub = src[y * w + (x - r).coerceAtLeast(0)]
            red += (add shr 16 and 255) - (sub shr 16 and 255)
            green += (add shr 8 and 255) - (sub shr 8 and 255)
            blue += (add and 255) - (sub and 255)
        }
    }
}
