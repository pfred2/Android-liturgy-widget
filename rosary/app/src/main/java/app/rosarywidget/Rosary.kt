package app.rosarywidget

import java.time.DayOfWeek
import java.time.LocalDate

/** The rules, with no Android in them, so they can be unit tested. */
object Rosary {
    val COUNTS = listOf(5, 10, 15, 20)
    val SETS = listOf("Joyful", "Luminous", "Sorrowful", "Glorious")
    val DECADES = listOf(
        listOf("Annunciation", "Visitation", "Nativity", "Presentation", "Finding in the Temple"),
        listOf("Baptism of the Lord", "Wedding at Cana", "Proclamation of the Kingdom", "Transfiguration", "Institution of the Eucharist"),
        listOf("Agony in the Garden", "Scourging at the Pillar", "Crowning with Thorns", "Carrying of the Cross", "Crucifixion"),
        listOf("Resurrection", "Ascension", "Descent of the Holy Spirit", "Assumption", "Coronation of Mary"),
    )

    /** The customary set for a weekday, in the schedule that includes the Luminous mysteries. */
    fun setFor(date: LocalDate): Int = when (date.dayOfWeek!!) {
        DayOfWeek.MONDAY, DayOfWeek.SATURDAY -> 0
        DayOfWeek.THURSDAY -> 1
        DayOfWeek.TUESDAY, DayOfWeek.FRIDAY -> 2
        DayOfWeek.WEDNESDAY, DayOfWeek.SUNDAY -> 3
    }
}

/**
 * One day. [picks] are set numbers in the order they were chosen. Bit (set * 5 + decade) of [mask] is a
 * checked decade. Checks stay when a set is switched off, so a mistaken tap loses nothing.
 */
data class Day(val count: Int, val picks: List<Int> = emptyList(), val mask: Int = 0, val logged: Boolean = false) {
    private val need get() = count / 5

    /** The sets that show, in the usual order. */
    val sets: List<Int> get() = if (count == 20) listOf(0, 1, 2, 3) else picks.sorted()
    val missing: Int get() = need - sets.size
    val done: Int get() = sets.sumOf { s -> (0..4).count { isDone(s * 5 + it) } }
    val complete: Boolean get() = missing == 0 && done == count

    fun isDone(bit: Int) = mask shr bit and 1 == 1

    fun withCount(n: Int): Day = when {
        logged || n !in Rosary.COUNTS -> this
        n == 20 -> copy(count = 20)
        else -> copy(count = n, picks = picks.take(n / 5))
    }

    /** With 5 decades and nothing chosen, starts on the set of the weekday. Any other set can replace it. */
    fun suggest(date: LocalDate): Day =
        if (!logged && count == 5 && picks.isEmpty()) copy(picks = listOf(Rosary.setFor(date))) else this

    /** At the limit, a new set takes the place of the one chosen first. */
    fun toggleSet(s: Int): Day = when {
        logged || count == 20 || s !in 0..3 -> this
        s in picks -> copy(picks = picks - s)
        picks.size >= need -> copy(picks = picks.drop(1) + s)
        else -> copy(picks = picks + s)
    }

    fun toggleDecade(bit: Int): Day = if (logged || bit !in 0..19) this else copy(mask = mask xor (1 shl bit))

    fun log(): Day = if (complete) copy(logged = true) else this

    fun encode() = "$count;${picks.joinToString(",")};$mask;${if (logged) 1 else 0}"

    companion object {
        fun decode(s: String?): Day? = try {
            val p = s!!.split(";")
            Day(p[0].toInt(), p[1].split(",").filter { it.isNotEmpty() }.map { it.toInt() }, p[2].toInt(), p[3] == "1")
        } catch (e: Exception) {
            null
        }
    }
}
