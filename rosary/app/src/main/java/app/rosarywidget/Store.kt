package app.rosarywidget

import android.content.Context
import java.time.LocalDate

/** Every day's record, kept on the phone in one preferences file under its ISO date. */
object Store {
    private fun prefs(c: Context) = c.getSharedPreferences("rosary", Context.MODE_PRIVATE)

    /** A new day starts unchecked, with the number of decades that was last chosen. For 5, the weekday's set is selected. */
    fun day(c: Context, date: LocalDate): Day = saved(c, date) ?: Day(prefs(c).getInt("count", 5)).suggest(date)

    fun saved(c: Context, date: LocalDate): Day? = Day.decode(prefs(c).getString(date.toString(), null))

    fun save(c: Context, date: LocalDate, d: Day) {
        prefs(c).edit().putString(date.toString(), d.encode()).putInt("count", d.count).commit()
    }

    /** Corrects a past day in the app. Null means that it was not done. */
    fun correct(c: Context, date: LocalDate, count: Int?) {
        val old = saved(c, date)
        val new = when {
            count != null -> if (old?.count == count) old.copy(logged = true) else Day(count, logged = true)
            old != null && old.mask != 0 -> old.copy(logged = false)
            else -> null
        }
        prefs(c).edit().apply { if (new == null) remove(date.toString()) else putString(date.toString(), new.encode()) }.commit()
    }

    fun all(c: Context): Map<LocalDate, Day> = prefs(c).all.mapNotNull { (k, v) ->
        val date = runCatching { LocalDate.parse(k) }.getOrNull()
        val day = Day.decode(v as? String)
        if (date != null && day != null) date to day else null
    }.toMap()

    /** Logged days in a row up to today. Today not being logged yet does not break it. */
    fun streak(days: Map<LocalDate, Day>, today: LocalDate): Int {
        var d = if (days[today]?.logged == true) today else today.minusDays(1)
        var n = 0
        while (days[d]?.logged == true) { n++; d = d.minusDays(1) }
        return n
    }
}
