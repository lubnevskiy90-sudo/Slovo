package com.example.slovodnya

import android.content.Context
import android.graphics.*
import java.util.Calendar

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
        if (style != 2) {
            val photoHeight = if (style == 0) minOf(22f, height * .15f) else height
            val photo = DailyPhoto.bitmap(context)
            if (photo != null) { DailyPhoto.draw(c, photo, RectF(0f,0f,width,photoHeight),style == 3 || !pal.light) } else {
            val view = LandscapeView(context, style == 3 || !pal.light)
            view.layout(0, 0, w, h)
            c.save(); c.scale(width / w, photoHeight / h); view.draw(c); c.restore()
            }
            if (style != 0) {
                p.color = if (style == 1) Color.argb(195, 15, 25, 23) else Color.argb(220, 19, 19, 28)
                c.drawRect(rect, p)
            }
        }
        p.color = pal.main
        val y = if (style == 0) 9f else 10f
        for (i in -2..2) {
            val x = width / 2 + i * 12f
            c.drawPath(Path().apply { moveTo(x,y-4); lineTo(x+4,y); lineTo(x,y+4); lineTo(x-4,y); close() },p)
        }
        p.alpha = 75; p.strokeWidth = 0.7f
        c.drawLine(18f,height-34f,width-18f,height-34f,p)
        return bmp
    }
}
