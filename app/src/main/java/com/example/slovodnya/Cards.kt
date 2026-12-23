package com.example.slovodnya

import android.app.Activity
import android.content.*
import android.database.MatrixCursor
import android.graphics.*
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.widget.Toast
import java.io.File
import java.io.FileNotFoundException

class CardProvider : ContentProvider() {
    override fun onCreate() = true
    override fun getType(uri: Uri) = "image/png"
    private fun image(uri: Uri): File {
        val name = uri.lastPathSegment ?: throw FileNotFoundException()
        if (!name.matches(Regex("slovo-[0-9a-f-]{36}[.]png"))) throw FileNotFoundException()
        return File(File(requireNotNull(context).cacheDir,"cards"),name)
    }
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw FileNotFoundException()
        return ParcelFileDescriptor.open(image(uri),ParcelFileDescriptor.MODE_READ_ONLY)
    }
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?,
                       selectionArgs: Array<out String>?, sortOrder: String?): MatrixCursor {
        val f = image(uri)
        val fields = listOf(OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE)
        val columns = projection?.filter { it in fields } ?: fields
        return MatrixCursor(columns.toTypedArray()).apply {
            addRow(columns.map { if (it == OpenableColumns.SIZE) f.length() else f.name })
        }
    }
    override fun insert(uri: Uri, values: ContentValues?): Uri? = throw UnsupportedOperationException()
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
}

object Cards {
    fun send(a: Activity, title: String, description: String, format: Int) {
        val palette = widgetPalette(a)
        val folder = File(a.cacheDir,"cards")
        Thread {
            val result = runCatching {
                folder.mkdirs()
                folder.listFiles()?.filter { it.lastModified() < System.currentTimeMillis()-86400000L }?.forEach { it.delete() }
                val file = File(folder,"slovo-" + java.util.UUID.randomUUID() + ".png")
                val w = if (format == 2) 1920 else 1080
                val h = if (format == 1) 1920 else 1080
                val bmp = Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888)
                try {
                    val canvas = Canvas(bmp)
                    canvas.drawColor(palette.appBg)
                    val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.main; textAlign = Paint.Align.CENTER }
                    for (y in listOf(68f,h-68f)) {
                        for (i in -6..6) {
                            canvas.save()
                            canvas.translate(w/2f+i*60f,y)
                            canvas.rotate(45f)
                            ink.style = Paint.Style.STROKE
                            ink.strokeWidth = 5f
                            canvas.drawRect(-14f,-14f,14f,14f,ink)
                            ink.style = Paint.Style.FILL
                            canvas.drawRect(-5f,-5f,5f,5f,ink)
                            canvas.restore()
                        }
                    }
                    ink.textSize = 32f
                    ink.letterSpacing = .13f
                    canvas.drawText(if (description.isEmpty()) "ПРЫМАЎКА" else "СЛОВА",w/2f,176f,ink)
                    canvas.drawText("СЛОВА   /   БЕЛАРУСКАЯ МОВА",w/2f,h-143f,ink)
                    fun layout(s: String, size: Float, primary: Boolean): StaticLayout {
                        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                            color = if (primary) palette.text else palette.sub
                            textSize = size
                            typeface = if (primary) Typeface.create("serif",Typeface.BOLD) else Typeface.DEFAULT
                        }
                        return StaticLayout.Builder.obtain(s,0,s.length,paint,w-184)
                            .setAlignment(Layout.Alignment.ALIGN_CENTER).setIncludePad(true).build()
                    }
                    val detail = if (description.isEmpty()) null else layout(description,46f,false)
                    val extra = if (detail == null) 0 else detail.height + 38
                    var size = if (description.isEmpty()) 90f else 124f
                    var headline = layout(title,size,true)
                    while (headline.height + extra > h-440 || (description.isNotEmpty() && headline.lineCount > 1)) {
                        size -= 4f
                        require(size >= 28f)
                        headline = layout(title,size,true)
                    }
                    canvas.translate(92f,(h-headline.height-extra)/2f)
                    headline.draw(canvas)
                    canvas.translate(0f,headline.height+38f)
                    detail?.draw(canvas)
                    file.outputStream().use { check(bmp.compress(Bitmap.CompressFormat.PNG,100,it)) }
                } finally { bmp.recycle() }
                Uri.parse("content://" + a.packageName + ".cards/" + file.name)
            }
            a.runOnUiThread {
                if (!a.isFinishing && !a.isDestroyed) {
                    runCatching {
                        val uri = result.getOrThrow()
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "image/png"
                            putExtra(Intent.EXTRA_STREAM,uri)
                            clipData = ClipData.newRawUri("Slovo",uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        a.startActivity(Intent.createChooser(share,"Падзяліцца карткай"))
                    }.onFailure { Toast.makeText(a,"Не атрымалася стварыць або адправіць картку. Паспрабуйце іншы фармат.",Toast.LENGTH_LONG).show() }
                }
            }
        }.start()
    }
}
