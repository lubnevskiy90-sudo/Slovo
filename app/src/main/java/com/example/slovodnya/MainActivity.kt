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

    private var chosen: Word? = null
    private var saying: Proverb? = null
    private val book by lazy { getSharedPreferences("collection", MODE_PRIVATE) }
    private var tab = 0   // 0 = слова, 1 = прымаўкі, 2 = настройки

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val t = intent?.getIntExtra("tab", -1) ?: -1
        if (t in 0..2) tab = t
        intent?.getStringExtra("choice")?.let { value ->
            if (t == 0) chosen = Words.all(this).find { it.w == value }
        }
    }

    override fun onResume() {
        super.onResume()
        build()
        WordWidgetProvider.updateAll(this)
        DailyUpdate.schedule(this)
        if (intent.getBooleanExtra("showDay", false)) {
            intent.removeExtra("showDay")
            showDay()
        }
    }

    private fun showDay(date: java.util.Calendar = java.util.Calendar.getInstance()) {
        val page = DayBook.page(date)
        val stamp = DayBook.label(DayBook.date(date)) + " " + date.get(java.util.Calendar.YEAR)
        val body = page.entries.joinToString("\n\n") {
            it.name + "\n" + it.section + "\n" + it.detail
        }
        android.app.AlertDialog.Builder(this)
            .setTitle(stamp)
            .setMessage(if(page.today) body else "З гісторыі Беларусі · факт дня\n\n" + body)
            .setPositiveButton("Закрыць", null)
            .setNeutralButton("Іншая дата") { _, _ ->
                android.app.DatePickerDialog(this, { _,y,m,d ->
                    showDay(java.util.GregorianCalendar(y,m,d))
                }, date.get(java.util.Calendar.YEAR),date.get(java.util.Calendar.MONTH),date.get(java.util.Calendar.DAY_OF_MONTH)).show()
            }.show()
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
        root.addView(android.widget.ImageView(this).apply {
            setImageBitmap(Embroidery.strip(pal))
            adjustViewBounds = true
        }, params(0))
        root.addView(label("Слова", 30f, pal.main, bold = true))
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
        val today = chosen ?: Words.today(this)
        val card = cardBox(pal)
        card.addView(label(if (chosen == null) "СЛОВА ДНЯ" else "СЛОВА", 12f, pal.sub, bold = true))
        card.addView(StressWordView(this, today.title, 34f, pal.text, true), params(4))
        card.addView(label(today.t, 18f, pal.text), params(2))
        if (book.getBoolean("dayEnabled",true)) {
            val day = DayBook.page()
            card.addView(label(day.heading,13f,pal.sub,bold=true),params(12))
            card.addView(pill(day.headline + "  ›",pal) { showDay() },params(4))
        }
        addTranslations(card, today, pal, true)
        if (today.e.isNotEmpty()) {
            card.addView(label(today.kindLabel, 12f, pal.sub, bold = true), params(14))
            card.addView(label(today.e, 16f, pal.text, italic = true), params(2))
            if (today.a.isNotEmpty()) {
                card.addView(label("— ${today.a}", 13f, pal.sub), params(2))
            }
        }
        if (today.e.isEmpty() && today.a.isNotEmpty()) card.addView(label(today.a,12f,pal.sub),params(8))
        if (today.editorial) card.addView(label("Націск патрабуе ўдакладнення",12f,pal.sub),params(6))
        val isFav = Prefs.isFavorite(this, today.w)
        card.addView(
            pill(if (isFav) "★  У абраным" else "☆  У абранае", pal) {
                Prefs.toggleFavorite(this, today.w)
                WordWidgetProvider.updateAll(this)
                build()
            },
            params(16, wrap = true)
        )
        root.addView(card, params(16))
        remember("words", today.w)
        controls(root, pal, "Іншае слова", {
            chosen = Words.all(this).filter { it.w != today.w }.randomOrNull()
        }, { shareCard(today.title, today.t) })
        root.addView(pill("А ты ведаеш?   ·   Віктарына", pal) { quiz(this) }, params(8))
        root.addView(pill("Гісторыя слоў", pal) {
            val rows = history("words").mapNotNull { Words.find(this, it) }
            pick("Гісторыя слоў", rows.map { it.title }) { chosen = rows[it]; build() }
        }, params(8))
        if (chosen != null) root.addView(pill("Да слова дня", pal) { chosen = null; build() }, params(6))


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
                val q = s?.toString()?.replace("́","")?.trim().orEmpty()
                if (q.isEmpty()) return
                val matches = Words.all(this@MainActivity).filter { it.w.contains(q, true) || it.t.contains(q, true) }
                results.addView(label("Знойдзена: ${matches.size}", 13f, pal.sub))
                matches.forEach { w ->
                    val item = cardBox(pal)
                    item.setOnClickListener { chosen = w; build() }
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
        root.addView(label("АБРАНАЕ (${favs.size})", 12f, pal.sub, bold = true), params(28))
        if (favs.isEmpty()) {
            root.addView(
                label("Пакуль пуста. Націсніце ☆ каля слова дня або на віджэце.", 15f, pal.sub),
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
        val pr = saying ?: Proverbs.today(this)
        val card = cardBox(pal)
        card.addView(label(if (saying == null) "ПРЫМАЎКА ДНЯ" else "ПРЫМАЎКА", 12f, pal.sub, bold = true))
        card.addView(label(pr.p, 24f, pal.text, bold = true), params(8))
        if (pr.m.isNotEmpty()) {
            card.addView(label("ЗНАЧЭННЕ", 12f, pal.sub, bold = true), params(18))
            card.addView(label(pr.m, 16f, pal.text), params(2))
        }
        if (pr.a.isNotEmpty()) {
            card.addView(label("РУСКІ АДПАВЕДНІК", 12f, pal.sub, bold = true), params(14))
            card.addView(label(pr.a, 16f, pal.text, italic = true), params(2))
        }
        root.addView(card, params(16))
        remember("phrases", pr.p)
        val fav = book.getStringSet("stars", emptySet()).orEmpty().toMutableSet()
        card.addView(pill(if (pr.p in fav) "★  У абраным" else "☆  У абранае", pal) {
            if (!fav.add(pr.p)) fav.remove(pr.p)
            book.edit().putStringSet("stars", fav).apply()
            build()
        }, params(10))
        controls(root, pal, "Іншая прымаўка", {
            saying = Proverbs.all(this).filter { it.p != pr.p }.randomOrNull()
        }, { shareCard(pr.p, "") })
        if (saying != null) root.addView(pill("Да прымаўкі дня", pal) { saying = null; build() }, params(6))
        val entries = Proverbs.all(this)
        fun select(title: String, rows: List<Proverb>) {
            pick(title, rows.map { it.p }) { saying = rows[it]; build() }
        }
        root.addView(pill("Абраныя прымаўкі", pal) {
            select("Абраныя", entries.filter { it.p in fav })
        }, params(8))
        root.addView(pill("Гісторыя прымавак", pal) {
            select("Гісторыя", history("phrases").mapNotNull { p -> entries.find { it.p == p } })
        }, params(8))
        val field = EditText(this).apply {
            hint = "Пошук па тэксце і значэнні"
            setTextColor(pal.text)
            setHintTextColor(pal.sub)
        }
        root.addView(field, params(12))
        root.addView(pill("Знайсці", pal) {
            val q = field.text.toString().trim()
            select("Прымаўкі", entries.filter { it.p.contains(q,true) || it.m.contains(q,true) || it.a.contains(q,true) })
        }, params(4))

        root.addView(
            label(
                "Новая прымаўка штодня. У розных мясцінах фармулёўкі могуць адрознівацца.",
                13f, pal.sub
            ),
            params(14)
        )
    }

    // ---------------- Настройки ----------------
    private fun addSettings(root: LinearLayout, pal: Palette) {
        root.addView(CheckBox(this).apply {
            text = "Сёння ў Беларусі"
            setTextColor(pal.text)
            isChecked = book.getBoolean("dayEnabled",true)
            setOnCheckedChangeListener { _, on ->
                book.edit().putBoolean("dayEnabled",on).apply()
                WordWidgetProvider.updateAll(this@MainActivity)
            }
        },params(14))
        root.addView(label("Народныя і рэлігійныя святы, літаратура і гісторыя. Калі няма падзеі на гэтую дату, з’явіцца факт пра мінулае. Мясцовыя звычаі могуць адрознівацца.",14f,pal.sub),params(4))
        root.addView(pill("Адкрыць каляндар",pal) { showDay() },params(6))
        addThemes(root, pal)
        widgetStyles(root, pal)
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
        addCustomProverbs(root, pal)
        root.addView(label("ВІДЖЭТ", 12f, pal.sub, bold = true), params(28))
        root.addView(
            label(
                "Каб дадаць: утрымлівайце палец на галоўным экране → «Віджэты» → «Слова дня».\n" +
                    "Стрэлка ↔ унізе злева пераключае рэжымы: слова, прымаўка, віктарына.\n" +
                    "Кнопка ↻ паказвае іншае слова да канца дня. Зорачка ўнізе справа дадае слова ў абранае.\n" +
                    "Павялічце вышыню віджэта, каб убачыць больш тэксту.\n" +
                    "Націск на віджэт адкрывае патрэбную ўкладку праграмы.",
                14f, pal.text
            ),
            params(8)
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
        root.addView(label("МАЕ ПРЫМАЎКІ", 12f, pal.sub, bold = true), params(28))
        root.addView(
            label(
                "Увядзіце адну або некалькі прымавак, кожную з новага радка. " +
                    "Калі пасля прымаўкі стаіць « — » і тлумачэнне, яно захаваецца як значэнне.",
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
            pill("Дадаць", pal) {
                val items = parseProverbs(input.text.toString())
                if (items.isNotEmpty()) {
                    saying = null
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
                text = "Паказваць толькі мае"
                setTextColor(pal.text)
                buttonTintList = ColorStateList.valueOf(pal.main)
                isChecked = Prefs.onlyCustom(this@MainActivity)
                setOnCheckedChangeListener { _, on ->
                    saying = null
                    Prefs.setOnlyCustom(this@MainActivity, on)
                    WordWidgetProvider.updateAll(this@MainActivity)
                }
            }
            root.addView(only, params(10))
            root.addView(label("Дададзена: ${custom.size}", 13f, pal.sub), params(8))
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
                saying = null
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
        root.addView(label("ТЭМА", 12f, pal.sub, bold = true), params(24))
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

    private fun history(key: String): List<String> {
        val arr = org.json.JSONArray(book.getString(key, "[]") ?: "[]")
        return List(arr.length()) { arr.getString(it) }
    }
    private fun remember(key: String, item: String) {
        val items = history(key)
        if (items.firstOrNull() != item)
            book.edit().putString(key, org.json.JSONArray((listOf(item) + items).distinct().take(50)).toString()).apply()
    }
    private fun pick(title: String, items: List<String>, choose: (Int) -> Unit) {
        val dialog = android.app.AlertDialog.Builder(this).setTitle(title)
        if (items.isEmpty()) dialog.setMessage("Нічога не знойдзена")
        else dialog.setItems(items.toTypedArray()) { _, i -> choose(i) }
        dialog.setNegativeButton("Закрыць", null).show()
    }
    private fun controls(root: LinearLayout, pal: Palette, name: String, next: () -> Unit, share: () -> Unit) {
        val row = LinearLayout(this)
        row.addView(pill(name, pal) { next(); build() }, LinearLayout.LayoutParams(0,-2,1f))
        row.addView(pill("Падзяліцца", pal, share), LinearLayout.LayoutParams(0,-2,1f).apply { marginStart = dp(6) })
        root.addView(row, params(10))
    }
    private fun widgetStyles(root: LinearLayout, pal: Palette) {
        val names = WidgetBackground.names
        val style = WidgetBackground.style(this)
        root.addView(pill("Віджэт · " + names[style], pal) {
            val options = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            val dialog = android.app.AlertDialog.Builder(this).setTitle("Выгляд віджэта")
                .setView(ScrollView(this).apply { addView(options) })
                .setNegativeButton("Закрыць",null).create()
            for (id in WidgetBackground.order) {
                val colors = widgetPalette(this,id)
                val image = WidgetBackground.create(this,320,140,colors,theme=id,preview=true)
                val canvas = android.graphics.Canvas(image)
                canvas.scale(1.5f,1.5f)
                val ink = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                    color = colors.sub
                    textSize = 10f
                    typeface = Typeface.DEFAULT_BOLD
                }
                canvas.drawText("СЛОВА ДНЯ",48f,26f,ink)
                ink.textSize = 21f
                ink.color = colors.main
                StressText.draw(canvas,"Імша́рына",48f,61f,ink)
                ink.textSize = 12f
                ink.color = colors.text
                canvas.drawText("болотистое место, поросшее мхом",48f,79f,ink)
                ink.color = colors.main
                canvas.drawText("↔   Прымаўкі",48f,116f,ink)
                canvas.drawText("↻      ☆",249f,116f,ink)
                val row = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(14),dp(10),dp(14),dp(8))
                    setBackgroundColor(pal.appBg)
                    addView(label((if (style == id) "✓  " else "") + names[id],16f,pal.text,bold=true))
                    addView(android.widget.ImageView(this@MainActivity).apply {
                        setImageBitmap(image)
                        adjustViewBounds = true
                    }, params(6))
                    setOnClickListener {
                        book.edit().putInt("style",id).apply()
                        dialog.dismiss()
                        WordWidgetProvider.updateAll(this@MainActivity)
                        build()
                    }
                }
                options.addView(row,params(0))
            }
            dialog.show()
        }, params(14))
        root.addView(label("Непразрыстасць фону", 14f, pal.sub), params(10))
        root.addView(android.widget.SeekBar(this).apply {
            max = 60
            progress = book.getInt("opacity",100) - 40
            setOnSeekBarChangeListener(object: android.widget.SeekBar.OnSeekBarChangeListener {
                override fun onStartTrackingTouch(bar: android.widget.SeekBar) {}
                override fun onProgressChanged(bar: android.widget.SeekBar, v: Int, user: Boolean) {}
                override fun onStopTrackingTouch(bar: android.widget.SeekBar) {
                    book.edit().putInt("opacity",40+bar.progress).apply()
                    WordWidgetProvider.updateAll(this@MainActivity)
                }
            })
        }, params(4))
    }
    private fun shareCard(title: String, body: String) {
        pick("Фармат карткі", listOf("Квадрат · 1080 × 1080","Вертыкальны · 1080 × 1920","Гарызантальны · 1920 × 1080")) {
            Cards.send(this, title, body, it)
        }
    }
}
