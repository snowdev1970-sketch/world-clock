package com.example.houstonclock

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.*
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class MainActivity : Activity() {
    private lateinit var header: LinearLayout
    private lateinit var clock: TextClock
    private lateinit var dateClock: TextClock
    private lateinit var placeText: TextView
    private lateinit var zoneText: TextView
    private lateinit var changeBtn: Button
    private lateinit var swatchRow: LinearLayout
    private lateinit var timeBtn: Button
    private lateinit var hint: TextView
    private lateinit var listBox: LinearLayout
    private var h = 8
    private var m = 0

    private val ink = Color.parseColor("#1B2A41")
    private val accent = Color.parseColor("#3D5AFE")

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun roundBg(color: Int, r: Int) = GradientDrawable().apply {
        setColor(color); cornerRadius = dp(r).toFloat()
    }
    private fun card() = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(16), dp(16), dp(16), dp(16))
        background = roundBg(Color.WHITE, 20)
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT).apply {
            setMargins(dp(12), dp(8), dp(12), dp(4))
        }
    }
    private fun title(t: String) = TextView(this).apply {
        text = t; textSize = 17f; setTypeface(null, Typeface.BOLD)
        setTextColor(ink); setPadding(0, 0, 0, dp(10))
    }
    private fun bigButton(t: String, fill: Int, textColor: Int, onClick: () -> Unit) = Button(this).apply {
        text = t; isAllCaps = false; textSize = 16f
        setTextColor(textColor); background = roundBg(fill, 14)
        layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(52)).apply { topMargin = dp(10) }
        setOnClickListener { onClick() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#F2F4F8"))
            setPadding(0, 0, 0, dp(24))
        }

        // ---------- Header: big clock ----------
        header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(48), dp(16), dp(24))
        }
        placeText = TextView(this).apply { textSize = 20f; gravity = Gravity.CENTER; setTypeface(null, Typeface.BOLD) }
        clock = TextClock(this).apply {
            textSize = 58f; gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
        dateClock = TextClock(this).apply {
            format12Hour = "EEEE, MMMM d"; format24Hour = "EEEE, MMMM d"
            textSize = 16f; gravity = Gravity.CENTER
        }
        zoneText = TextView(this).apply { textSize = 12f; gravity = Gravity.CENTER }
        changeBtn = Button(this).apply {
            text = "📍  Change country / state / time zone"
            isAllCaps = false; setTextColor(Color.WHITE)
            background = roundBg(0x33FFFFFF, 26)
            layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, dp(48)).apply { topMargin = dp(14) }
            setPadding(dp(20), 0, dp(20), 0)
            setOnClickListener { pickCountry() }
        }
        header.addView(placeText); header.addView(clock); header.addView(dateClock)
        header.addView(zoneText); header.addView(changeBtn)
        root.addView(header)

        // ---------- Widget style card ----------
        val styleCard = card()
        styleCard.addView(title("🎨  Widget style"))
        swatchRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        styleCard.addView(HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false; addView(swatchRow)
        })
        styleCard.addView(Switch(this).apply {
            text = "24-hour time"; isChecked = Settings.use24(this@MainActivity)
            setPadding(0, dp(12), 0, 0)
            setOnCheckedChangeListener { _, c -> Settings.setUse24(this@MainActivity, c); applyAll() }
        })
        styleCard.addView(bigButton("➕  Add widget to home screen", accent, Color.WHITE) { pinWidget() })
        root.addView(styleCard)

        // ---------- New reminder card ----------
        val newCard = card()
        newCard.addView(title("⏰  New reminder"))
        hint = TextView(this).apply { textSize = 13f; setTextColor(Color.GRAY) }
        timeBtn = Button(this).apply {
            isAllCaps = false; textSize = 28f; setTextColor(ink)
            background = roundBg(Color.parseColor("#EEF1F7"), 14)
            layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, dp(72))
            setOnClickListener {
                TimePickerDialog(this@MainActivity, { _, hh, mm -> h = hh; m = mm; updateTimeBtn() },
                    h, m, Settings.use24(this@MainActivity)).show()
            }
        }
        newCard.addView(timeBtn)
        newCard.addView(hint)
        val note = EditText(this).apply { hint = "Note — what should I remind you about?" }
        newCard.addView(note)
        val daily = Switch(this).apply { text = "Repeat every day"; setPadding(0, dp(8), 0, 0) }
        newCard.addView(daily)
        newCard.addView(bigButton("Set reminder", accent, Color.WHITE) {
            val zone = Settings.zone(this)
            val r = Reminder(
                (System.currentTimeMillis() / 1000).toInt(), h, m,
                note.text.toString().trim(), daily.isChecked,
                Reminders.nextTrigger(h, m, zone), zone, Settings.label(this)
            )
            val list = Reminders.load(this)
            list.add(r)
            Reminders.save(this, list)
            Reminders.schedule(this, r)
            note.setText("")
            refresh()
            Toast.makeText(this, "Reminder set ✔", Toast.LENGTH_SHORT).show()
        })
        root.addView(newCard)

        // ---------- Reminders list ----------
        val listCard = card()
        listCard.addView(title("📋  Your reminders"))
        listBox = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        listCard.addView(listBox)
        root.addView(listCard)

        setContentView(ScrollView(this).apply { addView(root) })

        val start = ZonedDateTime.now(ZoneId.of(Settings.zone(this))).plusMinutes(5)
        h = start.hour; m = start.minute
        applyAll()
    }

    private fun applyAll() {
        applyTheme(); applyPlace(); buildSwatches(); updateTimeBtn(); refresh()
    }

    private fun applyTheme() {
        val th = Themes.get(Settings.theme(this))
        val r = dp(28).toFloat()
        header.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(th.c1, th.c2)).apply {
            cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
        }
        clock.setTextColor(th.time)
        placeText.setTextColor(th.text); dateClock.setTextColor(th.text); zoneText.setTextColor(th.sub)
        changeBtn.setTextColor(th.text)
        changeBtn.background = roundBg(if (th.name == "Light") 0x1A000000 else 0x33FFFFFF, 26)
        val f = if (Settings.use24(this)) "HH:mm:ss" else "h:mm:ss a"
        clock.format12Hour = f; clock.format24Hour = f
    }

    private fun applyPlace() {
        clock.timeZone = Settings.zone(this)
        dateClock.timeZone = Settings.zone(this)
        placeText.text = Settings.label(this)
        zoneText.text = Settings.zone(this)
        hint.text = "Rings at this time in ${Settings.region(this)} (${Settings.zone(this)})"
        ClockWidget.refresh(this)
    }

    private fun updateTimeBtn() {
        val pat = if (Settings.use24(this)) "HH:mm" else "h:mm a"
        timeBtn.text = LocalTime.of(h, m).format(DateTimeFormatter.ofPattern(pat))
    }

    private fun buildSwatches() {
        swatchRow.removeAllViews()
        val sel = Settings.theme(this)
        Themes.all.forEachIndexed { i, t ->
            swatchRow.addView(View(this).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR, intArrayOf(t.c1, t.c2)).apply {
                    shape = GradientDrawable.OVAL
                    if (i == sel) setStroke(dp(4), accent) else setStroke(dp(1), Color.LTGRAY)
                }
                layoutParams = LinearLayout.LayoutParams(dp(46), dp(46)).apply { setMargins(dp(2), dp(2), dp(10), dp(2)) }
                contentDescription = t.name
                setOnClickListener { Settings.setTheme(this@MainActivity, i); applyAll() }
            })
        }
    }

    private fun pinWidget() {
        val mgr = getSystemService(AppWidgetManager::class.java)
        if (mgr.isRequestPinAppWidgetSupported) {
            mgr.requestPinAppWidget(ComponentName(this, ClockWidget::class.java), null, null)
        } else {
            Toast.makeText(this, "Long-press your home screen → Widgets → World Clock", Toast.LENGTH_LONG).show()
        }
    }

    /** Reusable searchable list dialog. */
    private fun <T> chooser(
        title: String, items: List<T>, label: (T) -> String, key: (T) -> String,
        onPick: (T, String) -> Unit, back: (() -> Unit)? = null, initial: String = ""
    ) {
        var filtered = items
        var query = ""
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(8), dp(16), 0)
        }
        val search = EditText(this).apply { hint = "🔍  Type to search"; isSingleLine = true }
        val lv = ListView(this)
        val ad = ArrayAdapter(this, android.R.layout.simple_list_item_1, items.map(label).toMutableList())
        lv.adapter = ad
        box.addView(search)
        box.addView(lv, LinearLayout.LayoutParams(MATCH_PARENT, dp(400)))
        val b = AlertDialog.Builder(this).setTitle(title).setView(box).setNegativeButton("Cancel", null)
        if (back != null) b.setNeutralButton("‹ Back") { _, _ -> back() }
        val dialog = b.create()
        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) {
                query = s.toString().trim()
                val q = query.lowercase()
                filtered = if (q.isEmpty()) items else items.filter { key(it).lowercase().contains(q) }
                ad.clear(); ad.addAll(filtered.map(label)); ad.notifyDataSetChanged()
            }
            override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
        })
        lv.setOnItemClickListener { _, _, pos, _ ->
            dialog.dismiss(); onPick(filtered[pos], query)
        }
        if (initial.isNotEmpty()) search.setText(initial)
        dialog.show()
    }

    /** Step 1: pick a country (search also finds cities/states, e.g. "houston"). */
    private fun pickCountry() {
        val countries = Places.countryList
        chooser("🌍  Step 1 · Country (${countries.size})", countries,
            label = { "${it.flag}   ${it.name}    ·  ${it.count} zone" + if (it.count > 1) "s" else "" },
            key = { it.key },
            onPick = { c, q -> pickZone(c.name, q) })
    }

    /** Step 2: pick the state / city / time zone inside that country, with live local time. */
    private fun pickZone(country: String, query: String) {
        val zones = Places.all.filter { it.country == country }
        if (zones.size == 1) { choosePlace(zones[0]); return }
        val fmt = DateTimeFormatter.ofPattern(if (Settings.use24(this)) "EEE HH:mm" else "EEE h:mm a")
        val q = if (zones.any { it.search.contains(query.lowercase()) }) query else ""
        chooser("${zones[0].flag}  Step 2 · $country", zones,
            label = {
                it.region + "\n🕒 " + fmt.format(ZonedDateTime.now(ZoneId.of(it.zone))) + "  ·  " + it.zone
            },
            key = { it.search },
            onPick = { p, _ -> choosePlace(p) },
            back = { pickCountry() }, initial = q)
    }

    private fun choosePlace(p: Place) {
        Settings.setPlace(this, p)
        applyAll()
        Toast.makeText(this, "Showing ${p.region} time", Toast.LENGTH_SHORT).show()
    }

    private fun refresh() {
        listBox.removeAllViews()
        val pat = if (Settings.use24(this)) "EEE, MMM d · HH:mm" else "EEE, MMM d · h:mm a"
        val fmt = DateTimeFormatter.ofPattern(pat)
        val list = Reminders.load(this).sortedBy { it.triggerAt }
        if (list.isEmpty()) {
            listBox.addView(TextView(this).apply { text = "No reminders yet — add one above."; setTextColor(Color.GRAY) })
        }
        for (r in list) {
            val whenText = fmt.format(Instant.ofEpochMilli(r.triggerAt).atZone(ZoneId.of(r.zone)))
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f)
            }
            col.addView(TextView(this).apply {
                text = whenText + if (r.daily) "  🔁" else ""
                textSize = 17f; setTypeface(null, Typeface.BOLD); setTextColor(ink)
            })
            if (r.note.isNotBlank()) col.addView(TextView(this).apply { text = r.note; textSize = 15f; setTextColor(ink) })
            col.addView(TextView(this).apply { text = r.place; textSize = 12f; setTextColor(Color.GRAY) })
            row.addView(col)
            row.addView(TextView(this).apply {
                text = "✕"; textSize = 22f; setTextColor(Color.parseColor("#D32F2F"))
                setPadding(dp(14), dp(6), dp(6), dp(6))
                setOnClickListener {
                    Reminders.cancel(this@MainActivity, r.id)
                    val all = Reminders.load(this@MainActivity)
                    all.removeAll { it.id == r.id }
                    Reminders.save(this@MainActivity, all)
                    Toast.makeText(this@MainActivity, "Deleted", Toast.LENGTH_SHORT).show()
                    refresh()
                }
            })
            listBox.addView(row)
        }
        ClockWidget.refresh(this)
    }
}
