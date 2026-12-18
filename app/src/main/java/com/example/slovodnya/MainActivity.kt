package com.example.slovodnya

import android.app.Activity
import android.os.Bundle
import android.text.InputType
import android.widget.CheckBox
import android.widget.EditText
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {

    private var tab = 0   // 0 = слова, 1 = прымаўкі, 2 = настройки

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val t = intent?.getIntExtra("tab", -1) ?: -1
        if (t in 0..2) tab = t
    }

    override fun onResume() {
        super.onResume()
        build()
        WordWidgetProvider.updateAll(this)
        DailyUpdate.schedule(this)
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun params(top: Int = 0, wrap: Boolean = false): LinearLayout.LayoutParams =
        LinearLayout.LayoutParams(
            if (wrap) LinearLayout.LayoutParams.WRAP_CONTENT else LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(top) }

    private fun label(
        text: String, sizeSp: Float, color: Int,
        bold: Boolean = false, italic: Boolean = false
    ): TextView = TextView(this).apply {
        this.text = text
        textSize = sizeSp
        setTextColor(color)
        val style = when {
            bold && italic -> Typeface.BOLD_ITALIC
            bold -> Typeface.BOLD
            italic -> Typeface.ITALIC
            else -> Typeface.NORMAL
        }
        setTypeface(null, style)
    }

    private fun pill(text: String, pal: Palette, onClick: () -> Unit): Button =
        Button(this).apply {
            this.text = text
            isAllCaps = false
            setTextColor(pal.onMain)
            background = GradientDrawable().apply {
                setColor(pal.main)
                cornerRadius = dp(24).toFloat()
            }
            setPadding(dp(18), dp(8), dp(18), dp(8))
            setOnClickListener { onClick() }
        }

    private fun tabButton(text: String, selected: Boolean, pal: Palette, onClick: () -> Unit): TextView =
        TextView(this).apply {
            this.text = text
            textSize = 15f
            gravity = Gravity.CENTER
            setTypeface(null, Typeface.BOLD)
            setTextColor(if (selected) pal.onMain else pal.text)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(22).toFloat()
                if (selected) {
                    setColor(pal.main)
                } else {
                    setColor(pal.card)
                    setStroke(dp(1), pal.main)
                }
            }
            setOnClickListener { onClick() }
        }

    private fun cardBox(pal: Palette): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(18), dp(20), dp(18))
        background = GradientDrawable().apply {
            setColor(pal.card)
            cornerRadius = dp(18).toFloat()
            setStroke(dp(1), pal.main)
        }
    }

    private fun build() {
        val pal = Themes.current(this)
        window.setBackgroundDrawable(ColorDrawable(pal.appBg))
        window.statusBarColor = pal.appBg
        val ui = window.decorView.systemUiVisibility
        window.decorView.systemUiVisibility =
            if (pal.light) ui or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR
            else ui and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(40))
        }

        // --- вкладки ---
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val names = listOf("Словы", "Прымаўкі", "Налады")
        names.forEachIndexed { i, name ->
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                .apply {
                    marginStart = if (i == 0) 0 else dp(4)
                    marginEnd = if (i == names.lastIndex) 0 else dp(4)
                }
            bar.addView(tabButton(name, tab == i, pal) { tab = i; build() }, lp)
        }
        root.addView(label("❖  Слова дня", 27f, pal.main, bold = true))
        root.addView(label("Адкрый родную мову нанова", 14f, pal.sub), params(4))
        root.addView(bar, params(18))

        when (tab) {
            0 -> addWords(root, pal)
            1 -> addProverb(root, pal)
            else -> addSettings(root, pal)
        }

        val scroll = ScrollView(this)
        scroll.addView(root)
        setContentView(scroll)
    }

    // ---------------- Вкладка «Слова» ----------------
    private fun addWords(root: LinearLayout, pal: Palette) {
        val today = Words.today(this)
        if (Prefs.scenery(this)) {
            root.addView(LandscapeView(this, !pal.light), LinearLayout.LayoutParams(-1, dp(170)).apply { topMargin = dp(16) })
            root.addView(label("КРАЯВІД ДНЯ · ілюстрацыя", 12f, pal.sub, bold = true), params(5))
        }
        val card = cardBox(pal)
        card.addView(label("СЛОВА ДНЯ", 12f, pal.sub, bold = true))
        card.addView(StressWordView(this, today.title, 34f, pal.text, true), params(4))
        card.addView(label(today.t, 18f, pal.text), params(2))
        addTranslations(card, today, pal, true)
        if (today.e.isNotEmpty()) {
            card.addView(label(today.kindLabel, 12f, pal.sub, bold = true), params(14))
            card.addView(label(today.e, 16f, pal.text, italic = true), params(2))
            if (today.a.isNotEmpty()) {
                card.addView(label("— ${today.a}", 13f, pal.sub), params(2))
            }
        }
        val isFav = Prefs.isFavorite(this, today.w)
        card.addView(
            pill(if (isFav) "★  В избранном" else "☆  В избранное", pal) {
                Prefs.toggleFavorite(this, today.w)
                WordWidgetProvider.updateAll(this)
                build()
            },
            params(16, wrap = true)
        )
        root.addView(card, params(16))

        val search = EditText(this).apply {
            hint = "Пошук слова…"
            setTextColor(pal.text)
            setHintTextColor(pal.sub)
            isSingleLine = true
        }
        root.addView(search, params(16))
        val results = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        root.addView(results, params(4))
        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                results.removeAllViews()
                val q = s?.toString()?.trim().orEmpty()
                if (q.isEmpty()) return
                val matches = Words.all(this@MainActivity).filter { it.w.contains(q, true) || it.t.contains(q, true) }
                results.addView(label("Знойдзена: ${matches.size}", 13f, pal.sub))
                matches.take(30).forEach { w ->
                    val item = cardBox(pal)
                    item.addView(StressWordView(this@MainActivity, w.title, 22f, pal.text, true))
                    item.addView(label(w.t, 15f, pal.text))
                    item.addView(pill(if (Prefs.isFavorite(this@MainActivity, w.w)) "★" else "☆", pal) {
                        Prefs.toggleFavorite(this@MainActivity, w.w)
                        WordWidgetProvider.updateAll(this@MainActivity)
                        build()
                    }, params(6, true))
                    results.addView(item, params(6))
                }
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        })
        val favs = Prefs.favorites(this).mapNotNull { Words.find(this, it) }.sortedBy { it.w }
        root.addView(label("ИЗБРАННОЕ (${favs.size})", 12f, pal.sub, bold = true), params(28))
        if (favs.isEmpty()) {
            root.addView(
                label("Пока пусто. Нажмите ☆ у слова дня или на самом виджете.", 15f, pal.sub),
                params(8)
            )
        }
        for (w in favs) root.addView(favRow(w, pal), params(10))
    }

    private fun addTranslations(parent: LinearLayout, w: Word, pal: Palette, big: Boolean) {
        val size = if (big) 15f else 13f
        if (w.en.isNotEmpty()) {
            val line = "EN  ${w.en}  [${w.ei}]" + if (w.er.isNotEmpty()) "  ≈ ${w.er}" else ""
            parent.addView(label(line, size, pal.sub), params(if (big) 10 else 4))
        }
        if (w.de.isNotEmpty()) {
            val line = "DE  ${w.de}  [${w.di}]" + if (w.dr.isNotEmpty()) "  ≈ ${w.dr}" else ""
            parent.addView(label(line, size, pal.sub), params(2))
        }
    }

    private fun favRow(w: Word, pal: Palette): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(16), dp(12), dp(8), dp(12))
            background = GradientDrawable().apply {
                setColor(pal.card)
                cornerRadius = dp(14).toFloat()
            }
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(StressWordView(this, w.title, 20f, pal.text, true))
        col.addView(label(w.t, 15f, pal.text), params(2))
        addTranslations(col, w, pal, false)
        if (w.e.isNotEmpty()) col.addView(label(w.e, 14f, pal.sub, italic = true), params(4))
        if (w.a.isNotEmpty()) col.addView(label("— ${w.a}", 12f, pal.sub), params(2))
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))

        val remove = label("✕", 20f, pal.sub).apply {
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setOnClickListener {
                Prefs.toggleFavorite(this@MainActivity, w.w)
                WordWidgetProvider.updateAll(this@MainActivity)
                build()
            }
        }
        row.addView(remove)
        return row
    }

    // ---------------- Вкладка «Прымаўкі» ----------------
    private fun addProverb(root: LinearLayout, pal: Palette) {
        val pr = Proverbs.today(this)
        val card = cardBox(pal)
        card.addView(label("ПРЫМАЎКА ДНЯ", 12f, pal.sub, bold = true))
        card.addView(label(pr.p, 24f, pal.text, bold = true), params(8))
        if (pr.m.isNotEmpty()) {
            card.addView(label("ЗНАЧЕНИЕ", 12f, pal.sub, bold = true), params(18))
            card.addView(label(pr.m, 16f, pal.text), params(2))
        }
        if (pr.a.isNotEmpty()) {
            card.addView(label("РУССКИЙ АНАЛОГ", 12f, pal.sub, bold = true), params(14))
            card.addView(label(pr.a, 16f, pal.text, italic = true), params(2))
        }
        root.addView(card, params(16))
        root.addView(
            label(
                "Новая прымаўка каждый день. Формулировки в разных регионах могут немного отличаться.",
                13f, pal.sub
            ),
            params(14)
        )
    }

    // ---------------- Настройки ----------------
    private fun addSettings(root: LinearLayout, pal: Palette) {
        addThemes(root, pal)
        root.addView(label("СТЫЛЬ ВІДЖЭТА", 12f, pal.sub, bold = true), params(24))
        val styles = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        listOf("Краявід", "Атмасфера", "Спадчына", "Начная Беларусь").forEachIndexed { i, name ->
            styles.addView(RadioButton(this).apply {
                id = 2000 + i; text = name; setTextColor(pal.text)
                buttonTintList = ColorStateList.valueOf(pal.main)
            })
        }
        styles.check(2000 + Prefs.widgetStyle(this))
        styles.setOnCheckedChangeListener { _, id ->
            Prefs.setWidgetStyle(this, id - 2000); WordWidgetProvider.updateAll(this)
        }
        root.addView(styles, params(4))
        root.addView(label("ПАМЕР ШРЫФТУ ВІДЖЭТА", 12f, pal.sub, bold = true), params(12))
        val fonts = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        listOf("Малы", "Звычайны", "Вялікі").forEachIndexed { i, name ->
            fonts.addView(RadioButton(this).apply {
                id = 2100 + i; text = name; setTextColor(pal.text)
                buttonTintList = ColorStateList.valueOf(pal.main)
            })
        }
        fonts.check(2100 + Prefs.widgetFont(this))
        fonts.setOnCheckedChangeListener { _, id ->
            Prefs.setWidgetFont(this, id - 2100); WordWidgetProvider.updateAll(this)
        }
        root.addView(fonts, params(4))
        root.addView(CheckBox(this).apply {
            text = "Паказваць краявід дня"
            setTextColor(pal.text)
            buttonTintList = ColorStateList.valueOf(pal.main)
            isChecked = Prefs.scenery(this@MainActivity)
            setOnCheckedChangeListener { _, on -> Prefs.setScenery(this@MainActivity, on) }
        }, params(12))
        root.addView(android.widget.Button(this).apply {
            text = "Аўтары фотаздымкаў"
            setOnClickListener {
                val credits = runCatching { assets.open("photos/credits.txt").bufferedReader().use { it.readText() } }.getOrDefault("Фотаздымкі недаступныя")
                android.app.AlertDialog.Builder(this@MainActivity).setTitle("Аўтары фотаздымкаў").setMessage(credits).setPositiveButton("OK", null).show()
            }
        }, params(12))
        addAdultToggle(root, pal)
        addCustomProverbs(root, pal)
        root.addView(label("ВИДЖЕТ", 12f, pal.sub, bold = true), params(28))
        root.addView(
            label(
                "Добавить: долгий тап по рабочему столу → «Виджеты» → «Слова дня».\n" +
                    "Стрелка ↔ внизу слева на виджете переключает слово дня и прымаўку дня.\n" +
                    "Звёздочка внизу справа добавляет слово в избранное.\n" +
                    "Если растянуть виджет по высоте, появятся пример или значение прымаўки.\n" +
                    "Тап по виджету открывает приложение на нужной вкладке.",
                14f, pal.text
            ),
            params(8)
        )
    }

    // ---------------- Нецензурные прымаўки ----------------
    private fun addAdultToggle(root: LinearLayout, pal: Palette) {
        root.addView(label("ПРЫМАЎКІ", 12f, pal.sub, bold = true), params(28))
        val cb = CheckBox(this).apply {
            text = "Включать подборку из 67 прымаўок"
            setTextColor(pal.text)
            buttonTintList = ColorStateList.valueOf(pal.main)
            isChecked = Prefs.showAdult(this@MainActivity)
            setOnCheckedChangeListener { _, on ->
                Prefs.setShowAdult(this@MainActivity, on)
                WordWidgetProvider.updateAll(this@MainActivity)
            }
        }
        root.addView(cb, params(6))
        root.addView(
            label(
                "Грубая лексика будет видна на виджете на главном экране. Отключите, если не хотите её показывать.",
                13f, pal.sub
            ),
            params(4)
        )
    }

    // ---------------- Мои прымаўки ----------------
    private fun parseProverbs(text: String): List<Proverb> {
        // «Прымаўка. — пояснение» делится на текст и значение
        val sep = Regex("""([.!?…»"”])\s+[—–-]\s+""")
        return text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { line ->
            val m = sep.find(line)
            if (m != null) {
                Proverb(
                    line.substring(0, m.range.first + 1).trim(),
                    line.substring(m.range.last + 1).trim(),
                    ""
                )
            } else {
                Proverb(line, "", "")
            }
        }
    }

    private fun addCustomProverbs(root: LinearLayout, pal: Palette) {
        root.addView(label("МОИ ПРЫМАЎКІ", 12f, pal.sub, bold = true), params(28))
        root.addView(
            label(
                "Вставьте одну или несколько прымаўок, каждая с новой строки. " +
                    "Если после прымаўки идёт « — » и пояснение, оно сохранится как значение.",
                13f, pal.sub
            ),
            params(6)
        )
        val input = EditText(this).apply {
            hint = "Прымаўкі…"
            setHintTextColor(pal.sub)
            setTextColor(pal.text)
            textSize = 15f
            minLines = 3
            gravity = Gravity.TOP or Gravity.START
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
            setPadding(dp(12), dp(10), dp(12), dp(10))
            background = GradientDrawable().apply {
                setColor(pal.card)
                cornerRadius = dp(12).toFloat()
                setStroke(dp(1), pal.main)
            }
        }
        root.addView(input, params(8))
        root.addView(
            pill("Добавить", pal) {
                val items = parseProverbs(input.text.toString())
                if (items.isNotEmpty()) {
                    Prefs.addCustomProverbs(this, items)
                    WordWidgetProvider.updateAll(this)
                    build()
                }
            },
            params(10, wrap = true)
        )

        val custom = Prefs.customProverbs(this)
        if (custom.isNotEmpty()) {
            val only = CheckBox(this).apply {
                text = "Показывать только мои"
                setTextColor(pal.text)
                buttonTintList = ColorStateList.valueOf(pal.main)
                isChecked = Prefs.onlyCustom(this@MainActivity)
                setOnCheckedChangeListener { _, on ->
                    Prefs.setOnlyCustom(this@MainActivity, on)
                    WordWidgetProvider.updateAll(this@MainActivity)
                }
            }
            root.addView(only, params(10))
            root.addView(label("Добавлено: ${custom.size}", 13f, pal.sub), params(8))
            for (x in custom) root.addView(customRow(x, pal), params(8))
        }
    }

    private fun customRow(x: Proverb, pal: Palette): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(10), dp(6), dp(10))
            background = GradientDrawable().apply {
                setColor(pal.card)
                cornerRadius = dp(12).toFloat()
            }
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        col.addView(label(x.p, 15f, pal.text, bold = true))
        if (x.m.isNotEmpty()) col.addView(label(x.m, 13f, pal.sub), params(2))
        row.addView(col, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        val remove = label("✕", 18f, pal.sub).apply {
            setPadding(dp(14), dp(8), dp(14), dp(8))
            setOnClickListener {
                Prefs.removeCustomProverb(this@MainActivity, x.p)
                WordWidgetProvider.updateAll(this@MainActivity)
                build()
            }
        }
        row.addView(remove)
        return row
    }

    // ---------------- Тема ----------------
    private fun addThemes(root: LinearLayout, pal: Palette) {
        root.addView(label("ТЕМА", 12f, pal.sub, bold = true), params(24))
        val group = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        Themes.all.forEachIndexed { i, t ->
            val rb = RadioButton(this).apply {
                id = 1000 + i
                text = t.name
                textSize = 17f
                setTextColor(pal.text)
                buttonTintList = ColorStateList.valueOf(pal.main)
                setPadding(dp(8), dp(10), dp(8), dp(10))
            }
            group.addView(rb)
        }
        group.check(1000 + Prefs.theme(this).coerceIn(0, Themes.all.lastIndex))
        group.setOnCheckedChangeListener { _, checkedId ->
            Prefs.setTheme(this, checkedId - 1000)
            WordWidgetProvider.updateAll(this)
            build()
        }
        root.addView(group, params(4))
    }
}
