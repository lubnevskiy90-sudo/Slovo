package com.example.slovodnya

import android.content.Context
import android.graphics.*

object WidgetBackground {
    fun create(context: Context, wDp: Int, hDp: Int, pal: Palette, style: Int): Bitmap {
        val scale = minOf(context.resources.displayMetrics.density, 900f / maxOf(wDp, hDp).coerceAtLeast(1))
        val w = (wDp * scale).toInt().coerceAtLeast(1)
        val h = (hDp * scale).toInt().coerceAtLeast(1)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(w / wDp.toFloat(), h / hDp.toFloat())
        val width = wDp.toFloat(); val height = hDp.toFloat()
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = RectF(0f, 0f, width, height)
        c.clipPath(Path().apply { addRoundRect(rect, 20f, 20f, Path.Direction.CW) })
        p.color = pal.appBg; c.drawRect(rect, p)
        if (style == 0) {
            p.color = pal.main; c.drawRect(0f, 0f, 32f, height, p)
            p.color = pal.onMain
            val count = ((height - 44f) / 30f).toInt().coerceAtLeast(0) + 1
            val first = (height - (count - 1) * 30f) / 2f
            for (i in 0 until count) {
                val y = first + i * 30f
                val diamond = Path().apply {
                    fillType = Path.FillType.EVEN_ODD
                    moveTo(16f,y-11f); lineTo(27f,y); lineTo(16f,y+11f); lineTo(5f,y); close()
                    moveTo(16f,y-6f); lineTo(22f,y); lineTo(16f,y+6f); lineTo(10f,y); close()
                }
                c.drawPath(diamond,p)
                c.drawRect(13f,y-3f,19f,y+3f,p)
                if (i < count - 1) c.drawRect(14f,y+14f,18f,y+16f,p)
            }
        } else if (style == 1) {
            p.color = pal.main; c.drawRoundRect(10f,16f,14f,height-16f,2f,2f,p)
        } else {
            p.color = pal.main
            for (i in -2..2) {
                val x = width / 2 + i * 14f
                c.drawPath(Path().apply { moveTo(x,5f); lineTo(x+4f,9f); lineTo(x,13f); lineTo(x-4f,9f); close() },p)
            }
        }
        return bmp
    }
}
