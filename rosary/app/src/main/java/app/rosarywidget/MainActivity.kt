package app.rosarywidget

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The history: one month as a calendar. Tap a past day to correct it. */
class MainActivity : Activity() {
    private var month: YearMonth = YearMonth.now()
    private lateinit var body: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        savedInstanceState?.getString("month")?.let { month = YearMonth.parse(it) }
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(20), dp(20), dp(20))
        }
        setContentView(ScrollView(this).apply {
            setBackgroundColor(getColor(R.color.solid))
            fitsSystemWindows = true
            addView(body)
        })
        window.statusBarColor = getColor(R.color.solid)
        window.navigationBarColor = getColor(R.color.solid)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("month", month.toString())
    }

    override fun onResume() {
        super.onResume()
        show()
    }

    private fun show() {
        val today = LocalDate.now()
        val days = Store.all(this)
        // Days before the first record were never tracked, so they do not count as missed.
        val first = days.keys.minOrNull() ?: today
        body.removeAllViews()

        body.addView(text("Rosary history", 22f, R.color.ink, bold = true))

        val nav = row()
        nav.addView(arrow("‹", "Previous month", month > YearMonth.from(first.minusMonths(1))) { month = month.minusMonths(1); show() })
        nav.addView(text(month.format(DateTimeFormatter.ofPattern("MMMM yyyy")), 17f, R.color.ink, bold = true).apply {
            gravity = Gravity.CENTER
        }, LinearLayout.LayoutParams(0, -2, 1f))
        nav.addView(arrow("›", "Next month", month < YearMonth.from(today)) { month = month.plusMonths(1); show() })
        body.addView(nav, lp(top = 12))

        val names = row()
        for (n in listOf("S", "M", "T", "W", "T", "F", "S")) {
            names.addView(text(n, 12f, R.color.dim).apply { gravity = Gravity.CENTER }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        body.addView(names, lp(top = 4))

        val lead = month.atDay(1).dayOfWeek.value % 7 // weeks start on Sunday
        for (week in 0..(lead + month.lengthOfMonth() - 1) / 7) {
            val line = row()
            for (col in 0..6) {
                val n = week * 7 + col - lead + 1
                val cell = if (n in 1..month.lengthOfMonth()) dayCell(month.atDay(n), days, first, today) else View(this)
                line.addView(cell, LinearLayout.LayoutParams(0, dp(52), 1f).apply { setMargins(dp(2), dp(2), dp(2), dp(2)) })
            }
            body.addView(line)
        }

        body.addView(text("Gold: logged, with the number of decades. Outline: started, not finished. Tap a past day to correct it.", 13f, R.color.dim), lp(top = 12))

        val from = maxOf(first, month.atDay(1))
        val to = minOf(today, month.atEndOfMonth())
        val shown = days.filter { it.value.logged && YearMonth.from(it.key) == month }
        val tracked = if (to < from) 0 else (to.toEpochDay() - from.toEpochDay() + 1).toInt()
        val allTracked = (today.toEpochDay() - first.toEpochDay() + 1).toInt()
        val all = days.filter { it.value.logged }
        body.addView(text("This month: ${shown.size} of $tracked days, ${shown.values.sumOf { it.count }} decades", 16f, R.color.ink), lp(top = 20))
        body.addView(text("Since ${first.format(MEDIUM)}: ${all.size} of $allTracked days, ${all.values.sumOf { it.count }} decades", 16f, R.color.ink), lp(top = 8))
        body.addView(text("Current streak: ${Store.streak(days, today)} days", 16f, R.color.ink), lp(top = 8))
    }

    private fun dayCell(date: LocalDate, days: Map<LocalDate, Day>, first: LocalDate, today: LocalDate): View {
        val d = days[date]
        val logged = d?.logged == true
        val started = d != null && !logged && d.done > 0
        val t = TextView(this)
        t.gravity = Gravity.CENTER
        t.textSize = 13f
        t.text = when {
            logged -> "${date.dayOfMonth}\n${d!!.count}"
            started -> "${date.dayOfMonth}\n${d!!.done}/${d.count}"
            else -> "${date.dayOfMonth}"
        }
        if (logged || date == today) t.typeface = Typeface.DEFAULT_BOLD
        t.setTextColor(getColor(if (logged) R.color.on_gold else if (date < first || date > today) R.color.dim else R.color.ink))
        t.background = GradientDrawable().apply {
            cornerRadius = dp(10).toFloat()
            when {
                logged -> setColor(getColor(R.color.gold))
                started -> setStroke(dp(2), getColor(R.color.gold))
                date in first..today -> setColor(getColor(R.color.plate))
            }
        }
        t.contentDescription = date.format(MEDIUM) + ", " + describe(d)
        if (date < today) t.setOnClickListener { edit(date, d) }
        return t
    }

    private fun describe(d: Day?): String = when {
        d == null || (!d.logged && d.done == 0) -> "nothing logged"
        !d.logged -> "${d.done} of ${d.count} decades, not finished"
        d.sets.isEmpty() -> "${d.count} decades"
        else -> "${d.count} decades: ${d.sets.joinToString { Rosary.SETS[it] }}"
    }

    private fun edit(date: LocalDate, d: Day?) {
        val options = listOf("Not done") + Rosary.COUNTS.map { "$it decades done" }
        AlertDialog.Builder(this)
            .setTitle("${date.format(MEDIUM)}\n${describe(d).replaceFirstChar { it.uppercase() }}")
            .setItems(options.toTypedArray()) { _, i ->
                Store.correct(this, date, if (i == 0) null else Rosary.COUNTS[i - 1])
                show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun arrow(s: String, label: String, on: Boolean, go: () -> Unit) = text(s, 28f, R.color.gold).apply {
        gravity = Gravity.CENTER
        minWidth = dp(48)
        minHeight = dp(48)
        contentDescription = label
        if (on) setOnClickListener { go() } else visibility = View.INVISIBLE
    }

    private fun row() = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s
        textSize = size
        setTextColor(getColor(color))
        if (bold) typeface = Typeface.DEFAULT_BOLD
    }

    private fun lp(top: Int) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) }
    private fun dp(n: Int) = (n * resources.displayMetrics.density).toInt()

    private companion object {
        val MEDIUM: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
    }
}
