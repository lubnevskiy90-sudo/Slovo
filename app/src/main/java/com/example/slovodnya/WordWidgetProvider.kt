package com.example.slovodnya

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews

class WordWidgetProvider : AppWidgetProvider() {

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        DailyUpdate.schedule(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        DailyUpdate.cancel(context)
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) render(context, manager, id)
        DailyUpdate.schedule(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle
    ) {
        render(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val widget = intent.getIntExtra("widget", -1)
        if (intent.action?.startsWith(WidgetQuiz.ACTION + ".") == true) {
            WidgetQuiz.receive(context,intent,widget)
            return
        }
        when (intent.action) {
            NEXT -> {
                if (widget < 0) return
                val prefs = context.getSharedPreferences("collection",0)
                val old = visibleWord(context,widget)
                val item = Words.all(context).filter { it.w != old.w }.randomOrNull()
                prefs.edit().putString("choice$widget",item?.w).putLong("day$widget",dayNumber()).apply()
                updateAll(context)
            }
            ACTION_TOGGLE_FAV -> {
                Prefs.toggleFavorite(context, visibleWord(context,widget).w)
                updateAll(context)
            }
            ACTION_TOGGLE_MODE -> {
                val id = intent.getIntExtra("widget", -1)
                val prefs = context.getSharedPreferences("collection", 0)
                if (id >= 0) prefs.edit().putInt("mode$id", (1 + prefs.getInt("mode$id", Prefs.widgetMode(context))) % 3).apply()
                updateAll(context)
            }
            DailyUpdate.ACTION_DAILY,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                updateAll(context)
                DailyUpdate.schedule(context)
            }
        }
    }

    companion object {
        private const val NEXT = "com.example.slovodnya.NEXT"
        private fun visibleWord(c: Context,id: Int): Word {
            val p = c.getSharedPreferences("collection",0)
            if (p.getLong("day$id",-1L) == dayNumber()) {
                val key = p.getString("choice$id",null)
                Words.all(c).find { it.w == key }?.let { return it }
            }
            return Words.today(c)
        }
        const val ACTION_TOGGLE_FAV = "com.example.slovodnya.TOGGLE_FAV"
        const val ACTION_TOGGLE_MODE = "com.example.slovodnya.TOGGLE_MODE"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, WordWidgetProvider::class.java)
            )
            for (id in ids) render(context, manager, id)
        }

        private fun vis(on: Boolean): Int = if (on) View.VISIBLE else View.GONE

        private fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val prefs = context.getSharedPreferences("collection", 0)
            val pal = widgetPalette(context)
            val font = Prefs.widgetFont(context)
            val mode = prefs.getInt("mode$id", Prefs.widgetMode(context))

            val opts = manager.getAppWidgetOptions(id)
            val landscape =
                context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val wDp = (if (landscape) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 0)
                       else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0))
                .let { if (it > 0) it else 250 }
            val hDp = (if (landscape) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
                       else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 0))
                .let { if (it > 0) it else 140 }
            if (mode == 2) {
                WidgetQuiz.render(context,manager,id,wDp,hDp,pal)
                return
            }
            val tall = hDp >= 210

            val views = RemoteViews(context.packageName, R.layout.widget_word)
            val density = context.resources.displayMetrics.density
            val compact = hDp < 180
            val showDay = mode == 0 && prefs.getBoolean("dayEnabled",true)
            views.setViewVisibility(R.id.dayLink,vis(showDay))
            views.setViewVisibility(R.id.headerDay,vis(!showDay || !compact))
            if (showDay) {
                val page = DayBook.page()
                val prefix = if (page.today) {
                    if(compact) DayBook.label(DayBook.date(java.util.Calendar.getInstance())) + " · " else "Сёння · "
                } else if (wDp < 270) "Факт · " else "З гісторыі · "
                views.setTextViewText(R.id.dayLink,prefix + page.headline + "  ›")
                views.setTextColor(R.id.dayLink,pal.main)
                views.setContentDescription(R.id.dayLink,page.heading + ". " + page.headline)
                val details = Intent(context,MainActivity::class.java)
                    .setAction("com.example.slovodnya.OPEN_DAY")
                    .putExtra("showDay",true).putExtra("tab",0)
                    .putExtra("choice",visibleWord(context,id).w)
                views.setOnClickPendingIntent(R.id.dayLink,PendingIntent.getActivity(context,id,details,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            }
            val left = 48
            val towel = WidgetBackground.style(context) == 6
            val top = if (towel) 11 else if (compact) 8 else 12
            views.setViewPadding(R.id.content, (left * density).toInt(), (top * density).toInt(), (16 * density).toInt(), ((if (towel) 9 else 4) * density).toInt())
            val cal = java.util.Calendar.getInstance()
            val months = listOf("студзеня", "лютага", "сакавіка", "красавіка", "мая", "чэрвеня", "ліпеня", "жніўня", "верасня", "кастрычніка", "лістапада", "снежня")
            views.setTextViewText(R.id.widgetDate, "${cal.get(java.util.Calendar.DAY_OF_MONTH)} ${months[cal.get(java.util.Calendar.MONTH)]}")
            views.setTextColor(R.id.widgetDate, pal.sub)
            views.setViewVisibility(R.id.widgetDate, vis(wDp >= 260))
            views.setInt(R.id.rule, "setBackgroundColor", if (towel && mode == 0 && hDp < 260) 0 else (pal.sub and 0x00FFFFFF) or 0x33000000)
            views.setTextColor(R.id.widgetHeading, pal.sub)
            views.setTextViewText(R.id.widgetHeading, if (mode == 0) "СЛОВА ДНЯ" else "ПРЫМАЎКА ДНЯ")
            views.setImageViewBitmap(R.id.bg, WidgetBackground.create(context, wDp, hDp, pal, quiet = mode == 1 || hDp >= 260))

            views.setTextViewTextSize(R.id.translation, android.util.TypedValue.COMPLEX_UNIT_SP, (if (compact) 12f else 14f) + (font - 1) * 2f)
            views.setInt(R.id.translation, "setMaxLines", if(showDay && hDp < 155) 1 else if(showDay && hDp < 210) 2 else if (tall) 6 else if (compact) 3 else 4)
            views.setTextViewTextSize(R.id.proverb, android.util.TypedValue.COMPLEX_UNIT_SP, (14f + font * 2f - (Proverbs.today(context).p.length / (if (compact) 30 else 50)).coerceAtMost(4)).coerceAtLeast(12f))
            // кнопка переключения слово / прымаўка
            views.setTextViewText(R.id.modeLabel, if (mode == 0) "Прымаўкі" else "Віктарына")
            views.setTextColor(R.id.modeArrow, pal.main)
            views.setTextColor(R.id.modeLabel, pal.sub)
            views.setOnClickPendingIntent(
                R.id.modeBtn,
                PendingIntent.getBroadcast(
                    context, id,
                    Intent(context, WordWidgetProvider::class.java).setAction(ACTION_TOGGLE_MODE).putExtra("widget", id),
                    PendingIntent.FLAG_IMMUTABLE
                )
            )

            if (mode == 0) {
                val word = visibleWord(context,id)
                if (word.w != Words.today(context).w) views.setTextViewText(R.id.widgetHeading,"СЛОВА")
                views.setViewVisibility(R.id.wordImg, View.VISIBLE)
                views.setViewVisibility(R.id.translation, View.VISIBLE)
                views.setViewVisibility(R.id.proverb, View.GONE)
                views.setViewVisibility(R.id.proverbMeaning, View.GONE)
                views.setViewVisibility(R.id.fav, View.VISIBLE)

                views.setImageViewBitmap(
                    R.id.wordImg,
                    StressText.renderWord(context, word.title, pal.main, (if (showDay && compact) 18f else if (compact) 23f else 28f) + (font - 1) * 3f, (wDp - left - 20).coerceAtLeast(60))
                )
                views.setContentDescription(R.id.wordImg, word.title)
                views.setTextViewText(R.id.translation, if (compact) word.t else word.t.replace(Regex(";\\s*(?=\\d+\\))"), "\n"))
                views.setTextColor(R.id.translation, pal.text)

                val exampleText = if (word.a.isNotEmpty()) "${word.e} — ${word.a}" else word.e
                views.setViewVisibility(R.id.example, vis(word.e.isNotEmpty() && hDp >= 260))
                views.setTextViewText(R.id.example, exampleText)
                views.setTextColor(R.id.example, pal.sub)

                val isFav = Prefs.isFavorite(context, word.w)
                views.setTextViewText(R.id.fav, if (isFav) "★" else "☆")
                views.setTextColor(R.id.fav, pal.main)
                views.setOnClickPendingIntent(
                    R.id.fav,
                    PendingIntent.getBroadcast(
                        context, id,
                        Intent(context, WordWidgetProvider::class.java).setAction(ACTION_TOGGLE_FAV).putExtra("widget",id),
                        PendingIntent.FLAG_IMMUTABLE
                    )
                )
            } else {
                val pr = Proverbs.today(context)
                views.setViewVisibility(R.id.wordImg, View.GONE)
                views.setViewVisibility(R.id.translation, View.GONE)
                views.setViewVisibility(R.id.example, View.GONE)
                views.setViewVisibility(R.id.fav, View.GONE)
                views.setViewVisibility(R.id.proverb, View.VISIBLE)
                views.setViewVisibility(R.id.proverbMeaning, vis(pr.m.isNotBlank()))

                views.setTextViewText(R.id.proverb, pr.p)
                views.setTextColor(R.id.proverb, pal.text)
                views.setInt(R.id.proverb, "setMaxLines", if (compact) 2 else 4)
                views.setInt(R.id.proverbMeaning, "setMaxLines", if (tall) 5 else if (compact) 2 else 3)
                views.setTextViewTextSize(R.id.proverbMeaning, android.util.TypedValue.COMPLEX_UNIT_SP, if (compact) 12f else 14f)
                views.setTextViewText(R.id.proverbMeaning, pr.m)
                views.setTextColor(R.id.proverbMeaning, pal.sub)
            }

            // тап по виджету открывает приложение на нужной вкладке
            views.setViewVisibility(R.id.nextEntry,vis(mode == 0))
            views.setTextColor(R.id.nextEntry,pal.main)
            views.setOnClickPendingIntent(R.id.nextEntry, PendingIntent.getBroadcast(context,id,
                Intent(context,WordWidgetProvider::class.java).setAction(NEXT).putExtra("widget",id),
                PendingIntent.FLAG_IMMUTABLE))
            val open = Intent(context, MainActivity::class.java).putExtra("tab", mode)
            if (mode == 0 && visibleWord(context,id).w != Words.today(context).w)
                open.putExtra("choice",visibleWord(context,id).w)
            views.setOnClickPendingIntent(
                R.id.root,
                PendingIntent.getActivity(
                    context, id, open,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )

            manager.updateAppWidget(id, views)
        }
    }
}
