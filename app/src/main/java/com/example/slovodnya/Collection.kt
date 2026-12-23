package com.example.slovodnya

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.graphics.Color

fun widgetPalette(context: Context, style:Int = WidgetBackground.style(context)): Palette {
    val light = Themes.all.first()
    return when (style) {
        1 -> Themes.all[1].copy(appBg=Color.rgb(26,27,34), main=Color.rgb(255,154,149),
            sub=Color.rgb(217,207,200), text=Color.WHITE, onMain=Color.rgb(69,24,32))
        2 -> light.copy(appBg=Color.rgb(243,224,185), main=Color.rgb(115,63,29),
            sub=Color.rgb(90,64,39), text=Color.rgb(50,33,18), onMain=Color.rgb(255,239,202))
        3 -> Themes.current(context)
        9 -> light.copy(appBg=Color.rgb(237,244,236),sub=Color.rgb(41,68,61),text=Color.rgb(20,40,36))
        else -> light.copy(appBg=Color.rgb(255,249,241))
    }
}

fun quiz(activity: Activity) {
    val all = Words.all(activity)
    val questions = all.shuffled().take(5)
    val missed = mutableListOf<Word>()
    var score = 0
    fun ask(i: Int) {
        if (i == questions.size) {
            AlertDialog.Builder(activity).setTitle("Вынік: $score з $i")
                .setMessage(if (missed.isEmpty()) "Усё правільна!" else
                    "Варта паўтарыць:\n\n" + missed.joinToString("\n") { it.w + " — " + it.t })
                .setPositiveButton("Яшчэ раз") { _, _ -> quiz(activity) }
                .setNegativeButton("Завяршыць", null).show()
            return
        }
        val word = questions[i]
        val choices = (all.map { it.t }.distinct().filter { it != word.t }.shuffled().take(3) + word.t).shuffled()
        AlertDialog.Builder(activity).setTitle("${i+1} / ${questions.size}   ·   ${word.title}")
            .setItems(choices.toTypedArray()) { _, index ->
                val ok = choices[index] == word.t
                if (ok) score++ else missed.add(word)
                AlertDialog.Builder(activity).setTitle(if (ok) "Правільна!" else "Памылка")
                    .setMessage(listOf(word.title + " — " + word.t,word.e).filter { it.isNotBlank() }.joinToString("\n\n"))
                    .setPositiveButton(if (i == questions.lastIndex) "Вынік" else "Далей") { _, _ -> ask(i+1) }
                    .setNegativeButton("Выйсці",null).show()
            }.setNegativeButton("Выйсці", null).show()
    }
    ask(0)
}
