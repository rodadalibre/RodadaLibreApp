package com.rodrigocarreon.rodadalibre.core

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory

/** Map pin: a colored drop with the vector icon in white inside. Its tip is at the bottom center (the default marker anchor). */
fun pinBitmapDescriptor(context: Context, iconResId: Int, @ColorInt pinColor: Int): BitmapDescriptor? {
    val icon = ContextCompat.getDrawable(context, iconResId)?.mutate() ?: return null
    val density = context.resources.displayMetrics.density
    val width = (40 * density).toInt()
    val height = (50 * density).toInt()
    val radius = width / 2f

    val bitmap = createBitmap(width, height)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = pinColor }
    canvas.drawCircle(radius, radius, radius, paint)
    val tip = Path().apply {
        moveTo(radius * 0.45f, radius * 1.6f)
        lineTo(radius, height.toFloat())
        lineTo(radius * 1.55f, radius * 1.6f)
        close()
    }
    canvas.drawPath(tip, paint)

    val iconSize = (22 * density).toInt()
    val left = (radius - iconSize / 2f).toInt()
    icon.setTint(Color.WHITE)
    icon.setBounds(left, left, left + iconSize, left + iconSize)
    icon.draw(canvas)

    return BitmapDescriptorFactory.fromBitmap(bitmap)
}
