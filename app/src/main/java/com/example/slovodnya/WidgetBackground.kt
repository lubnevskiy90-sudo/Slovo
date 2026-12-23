package com.example.slovodnya

import android.content.Context
import android.graphics.*
import kotlin.math.*
import kotlin.random.Random

object WidgetBackground {
    // IDs 0..3 retain preferences from 3.1.
    val names = listOf("Беларускі лён","Начная Беларусь","Пергамент","Мінімалізм",
        "Старая папера","Вадзяны знак","Народны ручнік","Драўляная спадчына","Беларускі краявід","Беларуская прырода")
    val order = listOf(0,4,5,6,7,8,9,1,2,3)
    fun style(c:Context) = c.getSharedPreferences("collection",0).getInt("style",0).coerceIn(names.indices)
    fun create(context: Context,wDp:Int,hDp:Int,pal:Palette,quiet:Boolean=false,theme:Int=style(context),preview:Boolean=false):Bitmap {
        val scale = if(preview) 1.5f else minOf(context.resources.displayMetrics.density,900f/maxOf(wDp,hDp).coerceAtLeast(1))
        val bmp=Bitmap.createBitmap((wDp*scale).toInt().coerceAtLeast(1),(hDp*scale).toInt().coerceAtLeast(1),Bitmap.Config.ARGB_8888)
        val c=Canvas(bmp)
        c.scale(bmp.width/wDp.toFloat(),bmp.height/hDp.toFloat())
        val w=wDp.toFloat()
        val h=hDp.toFloat()
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        val rect=RectF(0f,0f,w,h)
        c.clipPath(Path().apply { addRoundRect(rect,19f,19f,Path.Direction.CW) })
        val opacity=if(preview) 255 else context.getSharedPreferences("collection",0).getInt("opacity",100).coerceIn(40,100)*255/100
        val layer=if(opacity<255) c.saveLayerAlpha(rect,opacity) else -1
        val base=when(theme) {
            0 -> 0xfff6ebd9.toInt()
            4 -> 0xffffe7ba.toInt()
            5 -> 0xfffff6e8.toInt()
            6 -> 0xfffffaf2.toInt()
            7 -> 0xffffebce.toInt()
            8 -> 0xfffcf1dc.toInt()
            9 -> 0xffedf4ec.toInt()
            else -> pal.appBg
        }
        p.color=base
        c.drawRect(rect,p)
        val r=Random(72)
        fun stitch(x:Float,y:Float,u:Float,v:Float,color:Int,thickness:Float) {
            p.color=color;p.strokeWidth=thickness
            c.drawLine(x,y,u,v,p)
        }
        fun star(cx:Float,cy:Float,radius:Float,tint:Int) {
            c.save()
            c.translate(cx,cy)
            val u=radius/11f
            repeat(8) {
                for(i in 2..10) for(j in -2..2) {
                    if(abs(i-6)+abs(j)*2>4 || (i==6 && j==0)) continue
                    val x=j*u; val y=-i*u; val d=.4f*u
                    stitch(x-d,y-d,x+d,y+d,tint,.42f*u)
                    stitch(x-d,y+d,x+d,y-d,tint,.42f*u)
                }
                c.rotate(45f)
            }
            c.restore()
        }
        when(theme) {
            0,6 -> {
                val k=if(theme==0) 26 else 15
                for(i in 0..(w*1.6f).toInt()) {
                    val x=i/1.6f
                    stitch(x,0f,x,h,Color.argb(if(i%2==0) k+r.nextInt(10) else 5,104,64,27),.46f)
                }
                for(i in 0..(h*1.6f).toInt()) {
                    val y=i/1.6f
                    stitch(0f,y,w,y,if(i%2==0) Color.argb(k,117,75,35) else 0x72ffffff,.54f)
                }
                repeat((w*h/35).toInt()) {
                    val x=r.nextFloat()*w;val y=r.nextFloat()*h
                    stitch(x,y,x+1+r.nextFloat()*3f,y,0x24ffffff,.8f)
                }
                if(theme==6) {
                    for(y in listOf(4f,h-4f)) {
                        stitch(0f,y-3.5f,w,y-3.5f,0x98a01026.toInt(),.65f)
                        stitch(0f,y+3.5f,w,y+3.5f,0x98a01026.toInt(),.65f)
                        for(i in 0..(w/9).toInt()) {
                            val x=9f*i
                            for(dx in -3..3) {
                                val dy=2.6f-abs(dx)*.8f
                                for(sign in -1..1 step 2) stitch(x+dx-.44f,y+dy*sign-.46f,x+dx+.44f,y+dy*sign+.46f,0xffa41b37.toInt(),.94f)
                            }
                            p.color=pal.main;c.drawCircle(x,y,.95f,p)
                        }
                    }
                    if(!quiet) for(i in 0..(w/6).toInt()) stitch(i*6f,h-53f,i*6f+3.7f,h-53f,0xa696182a.toInt(),.7f)
                }
            }
            4 -> {
                for(i in 0..16) {
                    p.color=Color.argb((17-i)*2,151,72,5)
                    p.style=Paint.Style.STROKE;p.strokeWidth=1.2f
                    val d=i.toFloat()
                    c.drawRoundRect(d,d,w-d,h-d,19f-d,19f-d,p)
                }
                p.style=Paint.Style.FILL
                repeat((w*h/24).toInt()) {
                    val x=r.nextFloat()*w;val y=r.nextFloat()*h
                    val edge=minOf(x,w-x,y,h-y)<13
                    p.color=Color.argb(if(edge) r.nextInt(90) else r.nextInt(32),131,58,8)
                    c.drawCircle(x,y,r.nextFloat()*(if(edge) 1.3f else .62f),p)
                }
            }
            5 -> {
                val size=minOf(w*.21f,h*.43f)
                star(w-size*.94f,h*.5f,size,if(quiet) 0x16a6142d else 0x32a6142d)
                star(w-2*size,h*.65f,size*.21f,0x25a6142d)
            }
            7 -> {
                val path=Path()
                for(i in -4..(h/1.7f).toInt()+4) {
                    val y=i*1.7f+r.nextFloat()
                    path.rewind()
                    for(x in 0..wDp+6 step 6) {
                        val yy=y+sin(x*.037f+i*.12f)*1.3f+sin(x*.017f+i*.13f)*3.2f+
                            6f*sin((y-h*.6f)*.1f)*exp(-((x-w*.72f)/37f).pow(2))
                        if(x==0) path.moveTo(0f,yy) else path.lineTo(x.toFloat(),yy)
                    }
                    p.style=Paint.Style.STROKE;p.strokeWidth=r.nextFloat()*.8f+.17f
                    p.color=Color.argb(12+r.nextInt(32),147,81,18)
                    c.drawPath(path,p)
                }
                p.style=Paint.Style.FILL
                star(w-19f,31f,18f,0x56743913)
            }
            8,9 -> Scenery.draw(c,w,h,theme==9,quiet,base)
        }
        if(layer>=0) c.restoreToCount(layer)
        if(theme!=3) Embroidery.band(c,h,39f,pal)
        return bmp
    }
}
