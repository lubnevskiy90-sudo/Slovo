package com.example.slovodnya

import android.graphics.*
import kotlin.math.abs

object Embroidery {
    // One repeat on a 19-column counted-thread grid. Each arm is a separate stitch.
    fun band(c: Canvas, length: Float, width: Float, pal: Palette) {
        val unit = width/21f
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        c.save()
        c.clipRect(0f,0f,width,length)
        p.color = if (pal.light) Color.rgb(246,236,215) else Color.rgb(42,36,39)
        c.drawRect(0f,0f,width,length,p)
        p.strokeWidth = unit*.28f
        for(i in 0..42) {
            p.color = if(i%2==0) 0x20000000 else 0x30ffffff
            c.drawLine(i*unit/2,0f,i*unit/2,length,p)
        }
        for(i in 0..(2*length/unit).toInt()) {
            p.color = if(i%2==0) 0x17000000 else 0x26ffffff
            c.drawLine(0f,i*unit/2,width,i*unit/2,p)
        }
        val red = if(pal.light) Color.rgb(169,24,44) else Color.rgb(241,89,92)
        val dark = if(pal.light) Color.rgb(48,33,36) else Color.rgb(252,227,191)
        p.strokeCap = Paint.Cap.ROUND
        fun arm(x:Float,y:Float,slope:Float,color:Int) {
            val r = unit*.38f
            fun thread(offset:Float,size:Float,tint:Int) {
                p.color=tint
                p.strokeWidth=unit*size
                c.drawLine(x-r,y-r*slope+unit*offset,x+r,y+r*slope+unit*offset,p)
            }
            thread(.09f,.48f,0x51000000)
            thread(0f,.43f,color)
            thread(-.08f,.095f,0x52ffffff)
        }
        val rows=(length/unit).toInt()
        for(row in 0..rows) for(col in 1..19) {
            val x=abs(col-10)
            val y=abs((row-rows/2+11011)%22-11)
            val d=x+y
            val color = when {
                x==9 -> if(row%4<2) dark else red
                x==8 -> continue
                d==7 || d==6 || (x==0 && y>=7) -> red
                d==4 && x in 1..3 -> dark
                d<=2 && (x==0 || y==0) -> red
                y>=8 && abs(x-5)+11-y in 2..3 -> red
                x==5 && y==11 -> dark
                else -> continue
            }
            val cx=(col+.5f)*unit
            val cy=(row+.5f)*unit
            arm(cx,cy,1f,color)
            arm(cx,cy,-1f,color)
        }
        c.restore()
    }
    fun strip(pal:Palette):Bitmap {
        val image=Bitmap.createBitmap(1050,84,Bitmap.Config.ARGB_8888)
        val canvas=Canvas(image)
        canvas.translate(1050f,0f)
        canvas.rotate(90f)
        band(canvas,1050f,84f,pal)
        return image
    }
}
