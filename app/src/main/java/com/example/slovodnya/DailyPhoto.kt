package com.example.slovodnya
import android.content.Context
import android.graphics.*
import java.util.Calendar
object DailyPhoto {
    private var key = ""
    private var cached: Bitmap? = null
    @Synchronized fun bitmap(context: Context): Bitmap? {
        val d = Calendar.getInstance()
        val season = when(d.get(Calendar.MONTH)) { 11,0,1 -> "winter"; 2,3,4 -> "spring"; 5,6,7 -> "summer"; else -> "autumn" }
        val files = context.assets.list("photos")?.filter { it.startsWith(season + "_") && it.endsWith(".webp") }?.sorted().orEmpty()
        if(files.isEmpty()) return null
        val name = files[d.get(Calendar.DAY_OF_YEAR) % files.size]
        if(key != name) { cached = context.assets.open("photos/$name").use { BitmapFactory.decodeStream(it) }; key = name }
        return cached
    }
    fun draw(c: Canvas, b: Bitmap, rect: RectF, night: Boolean) {
        val scale = maxOf(rect.width()/b.width, rect.height()/b.height)
        val w = b.width*scale; val h = b.height*scale
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.save(); c.clipRect(rect)
        c.drawBitmap(b, null, RectF(rect.centerX()-w/2,rect.centerY()-h/2,rect.centerX()+w/2,rect.centerY()+h/2),p)
        if(night) { p.color = Color.argb(95,10,15,35); c.drawRect(rect,p) }
        c.restore()
    }
}
