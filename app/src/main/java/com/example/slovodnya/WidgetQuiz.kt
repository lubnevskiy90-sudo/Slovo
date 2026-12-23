package com.example.slovodnya

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.view.View
import android.util.TypedValue
import kotlin.random.Random

object WidgetQuiz {
    const val ACTION = "com.example.slovodnya.QUIZ"
    private val slots = intArrayOf(R.id.answerA,R.id.answerB,R.id.answerC)
    private fun prefs(c: Context,id: Int) = c.getSharedPreferences("widget-quiz-$id",0)
    private fun pool(c: Context) = Words.all(c).filter { it.t.length <= 27 }.distinctBy { it.t }
    private fun options(c: Context,seed: Int,round: Int,count: Int): List<Word> {
        val deck = pool(c).shuffled(Random(seed))
        val current = deck[round]
        val rng = Random(seed xor (round+177))
        return (listOf(current)+deck.filter { it != current }.shuffled(rng).take(count-1)).shuffled(rng)
    }
    fun receive(c: Context, i: Intent, id: Int) {
        if (id < 0 || c.getSharedPreferences("collection",0).getInt("mode$id",0) != 2) return
        val p = prefs(c,id)
        val seed = p.getInt("seed",0)
        val round = p.getInt("round",0)
        val answered = p.getInt("selection",-1)
        if (i.getIntExtra("seed",0) != seed || i.getIntExtra("round",-1) != round) return
        val pos = i.getIntExtra("answer",-2)
        val edit = p.edit()
        if (pos == -1 && answered >= 0) {
            edit.putInt("selection",-1)
            if (round == 4) edit.putInt("seed",Random.nextInt()).putInt("round",0).putInt("score",0)
            else edit.putInt("round",round+1)
        } else {
            val count = p.getInt("count",2)
            if (answered >= 0 || pos !in 0 until count) return
            val correct = pool(c).shuffled(Random(seed))[round]
            if (options(c,seed,round,count)[pos] == correct) edit.putInt("score",p.getInt("score",0)+1)
            edit.putInt("selection",pos)
        }
        edit.apply()
        WordWidgetProvider.updateAll(c)
    }

    fun render(c: Context, manager: AppWidgetManager, id: Int, width: Int, height: Int, pal: Palette) {
        val p = prefs(c,id)
        if (!p.contains("seed")) p.edit().putInt("seed",Random.nextInt()).apply()
        val seed = p.getInt("seed",0)
        val round = p.getInt("round",0)
        val selected = p.getInt("selection",-1)
        val score = p.getInt("score",0)
        val count = if (selected >= 0) p.getInt("count",2) else if (height >= 212 && width >= 225) 3 else 2
        if (count != p.getInt("count",0)) p.edit().putInt("count",count).apply()
        val question = pool(c).shuffled(Random(seed))[round]
        val items = options(c,seed,round,count)
        val views = RemoteViews(c.packageName,R.layout.widget_quiz)
        views.setImageViewBitmap(R.id.bg, WidgetBackground.create(c,width,height,pal,quiet=true))
        val d = c.resources.displayMetrics.density
        val inset = if (WidgetBackground.style(c) == 6) 10 else 5
        views.setViewPadding(R.id.quizContent,(44*d).toInt(),(inset*d).toInt(),(8*d).toInt(),(inset*d).toInt())
        views.setImageViewBitmap(R.id.prompt,StressText.renderWord(c,question.title,pal.main,if(height<180) 17f else 23f,(width-60).coerceAtLeast(70)))
        views.setContentDescription(R.id.prompt,question.title)
        fun tap(view: Int,pos: Int) {
            val action = if (pos == -3) WordWidgetProvider.ACTION_TOGGLE_MODE else ACTION + "." + pos
            val intent = Intent(c,WordWidgetProvider::class.java).setAction(action)
                .putExtra("widget",id).putExtra("seed",seed).putExtra("round",round).putExtra("answer",pos)
            views.setOnClickPendingIntent(view,PendingIntent.getBroadcast(c,id,intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
        }
        views.setTextViewText(R.id.exitQuiz,"↔  Выйсці")
        views.setTextColor(R.id.exitQuiz,pal.main)
        tap(R.id.exitQuiz,-3)
        views.setTextViewText(R.id.progressQuiz,if(selected>=0 && round==4) "Вынік $score/5" else "${round+1}/5  ·  ★ $score")
        views.setTextColor(R.id.progressQuiz,pal.sub)
        for ((index,view) in slots.withIndex()) {
            val show = if (selected < 0) index < count else index < 2
            views.setViewVisibility(view,if(show) View.VISIBLE else View.GONE)
            if (!show) continue
            val label = when {
                selected < 0 -> items[index].t
                index == 0 -> (if(items[selected]==question) "✓ " else "✗  Правільна: ") + question.t
                round == 4 -> "Яшчэ раз ↻"
                else -> "Далей →"
            }
            views.setTextViewText(view,label)
            views.setTextViewTextSize(view,TypedValue.COMPLEX_UNIT_SP,if(width<240 || height<165) 12f else 14f)
            val button = selected >= 0 && index == 1
            views.setTextColor(view,if(button) pal.onMain else pal.text)
            views.setInt(view,"setBackgroundColor",if(button) pal.main else (pal.main and 0xffffff) or 0x19000000)
            tap(view,if(selected<0) index else if(button) -1 else -2)
        }
        manager.updateAppWidget(id,views)
    }
}
