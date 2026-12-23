package com.example.slovodnya

import android.content.Context
import org.json.JSONArray
import java.util.TimeZone

data class Word(
    val w: String,
    val t: String,
    val e: String,
    val k: String = "",    // вид примера: «Прыказка», «Цытата»… (пусто = «Пример»)
    val a: String = "",    // источник примера (необязательно)
    val en: String = "",   // перевод на английский
    val ei: String = "",   // транскрипция английского слова (IPA)
    val de: String = "",   // перевод на немецкий
    val di: String = "",   // транскрипция немецкого слова (IPA)
    val er: String = "",   // чтение английского слова русскими буквами
    val dr: String = "",   // чтение немецкого слова русскими буквами
    val s: String = "", val editorial: Boolean = false     // слово с ударением
) {
    val kindLabel: String get() = if (k.isEmpty()) "Прыклад" else k

    /** Слово с ударением (если есть) и с большой буквы. */
    val title: String
        get() = (if (s.isNotEmpty()) s else w).replaceFirstChar { it.titlecase() }
}

data class Proverb(val p: String, val m: String, val a: String)

internal fun dayNumber(): Long {
    val now = System.currentTimeMillis()
    return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
}

object Words {
    private var cache: List<Word>? = null

    fun all(context: Context): List<Word> {
        cache?.let { return it }
        val json = context.assets.open("words.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(json)
        val list = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Word(
                o.getString("w"), o.getString("t"), o.optString("e", ""),
                o.optString("k", ""), o.optString("a", ""),
                o.optString("en", ""), o.optString("ei", ""),
                o.optString("de", ""), o.optString("di", ""),
                o.optString("er", ""), o.optString("dr", ""),
                o.optString("s", ""),o.optBoolean("editorial",false)
            )
        }
        val deck = list.shuffled(kotlin.random.Random(3027))
        cache = deck
        return deck
    }

    fun today(context: Context): Word {
        val list = all(context)
        return list[(dayNumber() % list.size).toInt()]
    }

    private var archived: List<Word>? = null
    fun find(context: Context, w: String): Word? {
        all(context).firstOrNull { it.w == w }?.let { return it }
        if (archived == null) {
            val arr = JSONArray(context.assets.open("words_archive.json").bufferedReader().use { it.readText() })
            archived = List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Word(o.getString("w"), o.getString("t"), o.optString("e"), o.optString("k"), o.optString("a"), o.optString("en"), o.optString("ei"), o.optString("de"), o.optString("di"), o.optString("er"), o.optString("dr"), o.optString("s"))
            }
        }
        return archived?.firstOrNull { it.w == w }
    }
}

object Proverbs {
    private val EMPTY = Proverb(
        "Дадайце свае прымаўкі ў «Наладах»",
        "Налады → Мае прымаўкі",
        ""
    )

    private var adult: List<Proverb>? = null

    /** Подборка пользователя (67 прымаўок, перенесены из его сообщения). */
    private fun loadAdult(context: Context): List<Proverb> {
        adult?.let { return it }
        val json = context.assets.open("proverbs_adult.json").bufferedReader().use { it.readText() }
        val arr = JSONArray(json)
        val list = List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Proverb(o.getString("p"), o.optString("m", ""), o.optString("a", ""))
        }
        adult = list
        return list
    }

    private fun base(context: Context): List<Proverb> =
        loadAdult(context)

    fun all(context: Context): List<Proverb> {
        val custom = Prefs.customProverbs(context)
        if (Prefs.onlyCustom(context) && custom.isNotEmpty()) return custom
        return (base(context) + custom).distinctBy { it.p.trim().lowercase() }
    }

    /**
     * Прымаўка дня. Если есть и подборка, и свои — они чередуются через день.
     */
    fun today(context: Context): Proverb {
        val custom = Prefs.customProverbs(context)
        val base = base(context)
        val d = dayNumber()
        if (Prefs.onlyCustom(context) && custom.isNotEmpty()) return custom[(d % custom.size).toInt()]
        if (custom.isEmpty() && base.isEmpty()) return EMPTY
        if (base.isEmpty()) return custom[(d % custom.size).toInt()]
        if (custom.isEmpty()) return base[(d % base.size).toInt()]
        return if (d % 2L == 0L) custom[((d / 2) % custom.size).toInt()]
        else base[((d / 2) % base.size).toInt()]
    }
}
