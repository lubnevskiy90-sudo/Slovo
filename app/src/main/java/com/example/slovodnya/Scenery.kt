package com.example.slovodnya

import android.graphics.*
import kotlin.math.*
import kotlin.random.Random

/** Small landscape in the right margin, in a 200 x 160 coordinate system. */
object Scenery {
    fun draw(c: Canvas,w:Float,h:Float,nature:Boolean,quiet:Boolean,base:Int) {
        val scale = minOf((w-40f)/230f,h/158f)
        if (scale<=0f) return
        c.save()
        c.translate(w-200f*scale,(h-160f*scale)*.5f)
        c.scale(scale,scale)
        c.clipRect(0f,0f,200f,160f)
        val p=Paint(Paint.ANTI_ALIAS_FLAG)
        val r=Random(139)
        val ink=if(nature) Color.rgb(27,75,68) else Color.rgb(96,58,25)
        fun paint(a:Int) {
            p.color=ink
            p.alpha=if(quiet) a/3 else a
        }
        fun line(x:Float,y:Float,u:Float,v:Float,a:Int=155,t:Float=.6f) {
            paint(a)
            p.strokeWidth=t
            c.drawLine(x,y,u,v,p)
        }
        fun tree(x:Float,y:Float,size:Float,a:Int) {
            line(x,y,x,y-size,a,.65f)
            for(j in 1..18) {
                val yy=y-size+size*j/21f
                val dx=size*(.018f+j*.008f)*(.65f+r.nextFloat()*.5f)
                line(x,yy,x-dx,yy+dx*.6f,a,.85f)
                line(x,yy,x+dx,yy+dx*.55f,a,.85f)
            }
        }
        if(nature) {
            p.color=Color.argb(if(quiet) 22 else 80,219,143,52)
            c.drawCircle(117f,67f,15f,p)
            for(layer in 0..1) for(i in 0..68) {
                val x=3f*i
                val y=90f+layer*7f+sin(x*.06f)*3f
                tree(x,y,7f+r.nextFloat()*12f+abs(x-112f)*.08f,30+layer*23)
            }
            paint(22)
            c.drawOval(RectF(-36f,94f,240f,130f),p)
            repeat(95) {
                val x=r.nextFloat()*195
                val y=95f+r.nextFloat()*35f
                line(x,y,x+2f+r.nextFloat()*14,y,25+r.nextInt(50),.45f)
            }
            for(i in 0..7) {
                val x=149f+i*8f
                tree(x,108f,18f+i*6f+r.nextFloat()*23f,125)
                line(x-6f,108f,x+12f,109f,127)
            }
            for(i in 0..26) {
                val x=157f+r.nextFloat()*47f
                val y=142f-r.nextFloat()*22f
                line(x,145f,x-6f,y,96)
                if(i%4==0) line(x-6f,y,x-7f,y-5f,150,1.3f)
            }
            for(i in 0..2) {
                c.save()
                c.translate(149f-26*i,45f+if(i==1) -11f else 4f*i)
                val size=1f-i*.17f
                c.scale(size,size)
                paint(195)
                c.drawPath(Path().apply {
                    moveTo(-15f,1f);lineTo(-3f,-1f);quadTo(-8f,-8f,-15f,-9f)
                    quadTo(-8f,-10f,0f,-2f);quadTo(5f,-11f,14f,-10f)
                    quadTo(8f,-8f,3f,-1f);lineTo(12f,-2f);lineTo(16f,-1f)
                    lineTo(2f,1f);close()
                },p)
                c.restore()
            }
        } else {
            for(i in 0..10) {
                val y=101f+i*3f
                for(j in 0..49) {
                    val x=j*4f
                    line(x,y+sin(x*.038f+i*.1f)*5,x+4f,y+sin((x+4)*.038f+i*.1f)*5,64,.4f)
                }
            }
            repeat(4) { tree(171f+it*10,100f,46f+r.nextFloat()*43,125) }
            // Timber windmill with four slatted sails
            for(i in 0..18) line(81f+i,101f,84f+i*.67f,64f,117,.5f)
            line(83f,65f,90f,58f,210,1.6f);line(90f,58f,97f,65f,210,1.6f)
            c.save()
            c.translate(90f,68f)
            c.rotate(34f)
            repeat(4) {
                line(0f,0f,0f,-32f,230,1.2f)
                line(5f,-11f,5f,-32f,192)
                for(i in 0..10) line(0f,-12f-i*2f,5f,-12f-i*2f,158)
                c.rotate(90f)
            }
            c.restore()
            for(i in 0..12) line(124f,87f+i*1.6f,173f,87f+i*1.6f,145)
            for(x in listOf(124f,142f,173f)) line(x,87f,x,107f,200,1.2f)
            for(i in 0..31) line(133f+i,72f,143f+i,88f,148,.84f)
            line(121f,89f,133f,71f,225,1.5f)
            line(133f,71f,165f,71f,211,1.3f)
            for(x in listOf(130f,149f,162f)) {
                paint(180);c.drawRect(x,92f,x+6f,101f,p)
                p.color=base;c.drawRect(x+2.5f,92f,x+3.3f,101f,p)
            }
            for(i in 0..12) {
                val x=105f+i*8
                line(x,117f,x-1,109f+r.nextFloat()*3f,150,1f)
            }
            line(105f,113f,200f,113f,156)
        }
        val veil=Paint()
        veil.shader=LinearGradient(0f,0f,200f,0f,intArrayOf(base,Color.argb(200,Color.red(base),Color.green(base),Color.blue(base)),base and 0xffffff),floatArrayOf(0f,.4f,1f),Shader.TileMode.CLAMP)
        c.drawRect(0f,0f,200f,160f,veil)
        c.restore()
    }
}
