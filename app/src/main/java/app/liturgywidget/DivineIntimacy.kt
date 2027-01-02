package app.liturgywidget

import java.util.Calendar

/**
 * The day's reading number in "Divine Intimacy" by Fr. Gabriel of St. Mary Magdalen, one-volume
 * edition, which follows the 1962 calendar. The numbers shift each year with Easter.
 *
 * Days are counted from 0 (January 1). In [Year.runs], "9:42" means that day 9 has reading 42 and
 * the number goes up by 1 a day until the next run; 0 marks the days between Epiphany and Holy
 * Family, which have no reading of their own. [Year.second] holds the other choice on days that
 * have two, usually the regular reading beside a feast's.
 *
 * 2030 is left out: December 8 is a Sunday, and how the book shifts that week is not known.
 */
object DivineIntimacy {
    private class Year(val runs: String, val second: String)

    private val YEARS = mapOf(
        2027 to Year(
            runs = "0:36 1:38 2:37 3:39 6:0 9:42 23:77 32:371 33:87 77:372 78:132 94:374 95:149 120:373 " +
                "121:175 179:375 180:234 181:376 183:237 226:379 227:281 250:380 251:305 279:381 " +
                "280:334 283:382 284:338 303:383 306:66 317:357 331:1 339:10 341:9 342:12 355:26 " +
                "359:34 360:31 363:30 364:35",
            second = "32:86 77:131 94:148 120:174 179:233 181:235 182:236 196:378 226:280 250:304 279:333 " +
                "283:337 303:63 304:64 305:65 324:386",
        ),
        2028 to Year(
            runs = "0:36 6:0 8:42 32:371 33:67 79:372 80:114 84:374 85:119 121:373 122:156 180:375 " +
                "181:215 182:376 183:217 227:379 228:262 251:380 252:286 280:381 281:315 284:382 " +
                "285:319 302:383 303:337 305:384 307:341 325:386 326:360 337:1 342:9 343:6 344:8 " +
                "345:7 346:10 359:29 364:35 365:34",
            second = "32:66 79:113 84:118 121:155 180:214 182:216 183:377 197:378 227:261 251:285 280:314 " +
                "284:318 302:336 305:339 306:340 325:359 356:26 357:27 358:28",
        ),
        2029 to Year(
            runs = "0:36 27:77 32:371 33:83 77:372 78:128 98:374 99:149 120:373 121:171 179:375 180:230 " +
                "181:376 183:233 226:379 227:277 250:380 251:301 283:382 284:334 300:383 301:351 " +
                "304:384 306:356 307:63 321:357 324:386 325:361 335:1 341:9 342:8 343:7 344:10 357:28",
            second = "32:82 77:127 98:148 120:170 179:229 181:231 182:232 196:378 226:276 250:300 279:381 " +
                "283:333 300:350 304:354 305:355 324:360 355:26 356:27",
        ),
    )

    private fun pairs(text: String): List<Pair<Int, Int>> =
        text.split(" ").map { it.substringBefore(":").toInt() to it.substringAfter(":").toInt() }

    /** Such as "38" or "371 or 86"; null for a year that has no table. */
    fun reading(year: Int, dayOfYear: Int): String? {
        val table = YEARS[year] ?: return null
        val day = dayOfYear - 1
        val (from, first) = pairs(table.runs).last { it.first <= day }
        if (first == 0) return "any of 357\u2013363"
        val other = pairs(table.second).firstOrNull { it.first == day }?.second
        return "${first + day - from}" + if (other != null) " or $other" else ""
    }

    /** The line for today, or null. */
    fun todayLine(): String? {
        val c = Calendar.getInstance()
        return reading(c.get(Calendar.YEAR), c.get(Calendar.DAY_OF_YEAR))?.let { "Divine Intimacy: $it" }
    }
}
