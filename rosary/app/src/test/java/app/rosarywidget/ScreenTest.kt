package app.rosarywidget

import android.appwidget.AppWidgetHostView
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.ListView
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** Inflates the real widget as a launcher does, and saves pictures to build/shots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h800dp-xhdpi")
class ScreenTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val today = LocalDate.now()

    private fun save(name: String, v: View, w: Int, h: Int) {
        val px = context.resources.displayMetrics.density
        fun m(n: Int) = View.MeasureSpec.makeMeasureSpec((n * px).toInt(), View.MeasureSpec.EXACTLY)
        v.measure(m(w), m(h)); v.layout(0, 0, v.measuredWidth, v.measuredHeight)
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        Canvas(bmp).apply { drawColor(0xFF6B7F99.toInt()); v.draw(this) }
        File("build/shots").mkdirs()
        File("build/shots/$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun widget(name: String, d: Day, w: Int = 360, h: Int = 480): View {
        // Android fills a widget's list only inside a real host view.
        val frame = AppWidgetHostView(context)
        frame.addView(RosaryWidget.build(context, today, d).apply(context, frame))
        save(name, frame, w, h)
        return frame
    }

    @Test fun pictures() {
        widget("1-start", Day(5))
        widget("2-five", Day(5, listOf(1), 0b0000001100000))
        widget("3-ten-ready", Day(10, listOf(0, 2), 0xFFFFF))
        widget("4-fifteen", Day(15, listOf(0, 2, 3), 0b11111))
        val v = widget("5-twenty", Day(20, mask = 0xFFFFF))
        assertEquals(12, v.findViewById<ListView>(R.id.list).adapter.count)
        assertEquals(View.VISIBLE, v.findViewById<View>(R.id.log).visibility)
        assertTrue(v.findViewById<View>(R.id.log).height > 0)
        widget("6-logged", Day(5, listOf(1), 0xFFFFF, true))
        widget("7-small", Day(20, mask = 0xFFFFF), 260, 250)
    }

    private fun send(what: String, n: Int, date: LocalDate = today) = RosaryWidget().onReceive(
        context, Intent(RosaryWidget.ACTION_TAP).putExtra("date", date.toString()).putExtra("what", what).putExtra("n", n)
    )

    @Test fun tapsSaveAndLog() {
        assertEquals(listOf(Rosary.setFor(today)), Store.day(context, today).sets)
        val other = (Rosary.setFor(today) + 1) % 4
        send("set", other)
        assertEquals(listOf(other), Store.day(context, today).sets)
        Store.save(context, today, Day(5))
        send("count", 10); send("set", 1); send("set", 3)
        for (b in (5..9) + (15..18)) send("decade", b)
        send("log", 0)
        assertFalse(Store.day(context, today).logged)
        send("decade", 19); send("log", 0)
        assertTrue(Store.day(context, today).logged)
        send("undo", 0)
        assertFalse(Store.day(context, today).logged)
        val before = Store.day(context, today)
        send("decade", 5, today.minusDays(1))
        assertEquals(before, Store.day(context, today))
        // A new day keeps the number of decades and nothing else.
        assertEquals(Day(10), Store.day(context, today.plusDays(1)))
    }

    @Test fun history() {
        for (i in listOf(0L, 1, 2, 4, 5, 8, 33)) Store.save(context, today.minusDays(i), Day(listOf(5, 10, 15, 20)[(i % 4).toInt()], listOf(0), 31, true))
        Store.save(context, today.minusDays(3), Day(10, listOf(0, 1), 0b111))
        Store.correct(context, today.minusDays(6), 15)
        assertEquals(Day(15, logged = true), Store.saved(context, today.minusDays(6)))
        Store.correct(context, today.minusDays(6), null)
        assertNull(Store.saved(context, today.minusDays(6)))
        val a = Robolectric.buildActivity(MainActivity::class.java).setup().get()
        save("8-history", a.window.decorView, 400, 800)
        val out = java.util.ArrayList<View>()
        a.window.decorView.findViewsWithText(out, "Previous month", View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION)
        out[0].performClick()
        save("9-history-previous", a.window.decorView, 400, 800)
    }
}
