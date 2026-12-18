package com.example.slovodnya

import android.content.Context
import android.graphics.*
import android.view.View
import java.util.Calendar
import kotlin.random.Random

class LandscapeView(context: Context, private val night: Boolean) : View(context) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val date = Calendar.getInstance()
    private val season = when(date.get(Calendar.MONTH)) { 11,0,1 -> 0; 2,3,4 -> 1; 5,6,7 -> 2; else -> 3 }
    init { contentDescription = "Сезонны краявід Беларусі" }
    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        if (width == 0 || height == 0) return
        c.save(); c.scale(width / 800f, height / 360f)
        val clip = Path().apply { addRoundRect(RectF(0f,0f,800f,360f),24f,24f,Path.Direction.CW) }; c.clipPath(clip)
        fun color(s: String) = Color.parseColor(s)
        fun fill(s: String) { p.shader = null; p.color = color(s) }
        val photo = DailyPhoto.bitmap(context)
        if (photo != null) { DailyPhoto.draw(c, photo, RectF(0f,0f,800f,360f),night); c.restore(); return }
        val sky = if(night) arrayOf("#151D35","#62677C") else arrayOf("#9CBED0","#F6DEB4")
        p.shader = LinearGradient(0f,0f,0f,360f,color(sky[0]),color(sky[1]),Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,800f,360f,p)
        val r = Random(date.get(Calendar.DAY_OF_YEAR))
        fill(if(night) "#F4E9CE" else "#FFF0C3"); c.drawCircle(100f+r.nextInt(550),65f,30f,p)
        if(night) repeat(35) { c.drawCircle(r.nextFloat()*800,r.nextFloat()*145,1.3f,p) }
        val ground = if(night) listOf("#344658","#283C45","#202F36") else when(season) { 0 -> listOf("#A9BBC0","#D5E1E3","#F0F1EA"); 1 -> listOf("#79956D","#A4B879","#D0CF91"); 2 -> listOf("#748A59","#B3A45D","#D8BE78"); else -> listOf("#8E7960","#B39865","#D5B37D") }
        ground.forEachIndexed { i, col ->
            val y=150f+i*65; fill(col)
            val path=Path().apply { moveTo(0f,y); cubicTo(180f,y-65,350f,y+65,520f,y-15); quadTo(670f,y-55,800f,y+10); lineTo(800f,360f); lineTo(0f,360f); close() }; c.drawPath(path,p)
        }
        repeat(24) { val x=r.nextFloat()*800; val y=170f+r.nextFloat()*45; val h=18f+r.nextFloat()*35; fill(if(night) "#192D35" else "#4E6757"); val t=Path().apply { moveTo(x,y-h); lineTo(x-9,y); lineTo(x+9,y); close() }; c.drawPath(t,p) }
        val x=390f+r.nextInt(230); val y=245f
        fill(if(night) "#514A47" else "#947251"); c.drawRect(x,y-48,x+94,y,p)
        fill(if(night) "#292C36" else "#754C42"); c.drawPath(Path().apply { moveTo(x-12,y-48); lineTo(x+47,y-91); lineTo(x+106,y-48); close() },p)
        fill(if(night) "#F0BD76" else "#D6E4E4"); c.drawRect(x+14,y-34,x+35,y-13,p); c.drawRect(x+60,y-34,x+81,y-13,p)
        c.restore()
    }
}
