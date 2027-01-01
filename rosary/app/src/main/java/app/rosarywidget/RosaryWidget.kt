package app.rosarywidget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

class RosaryWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        updateAll(context)
        scheduleNextDay(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_TAP -> {
                val today = LocalDate.now()
                // A tap on a picture of yesterday only brings the widget up to date.
                if (intent.getStringExtra("date") == today.toString()) {
                    val old = Store.day(context, today)
                    val n = intent.getIntExtra("n", -1)
                    val new = when (intent.getStringExtra("what")) {
                        "count" -> old.withCount(n).suggest(today)
                        "set" -> old.toggleSet(n)
                        "decade" -> old.toggleDecade(n)
                        "log" -> old.log()
                        "undo" -> old.copy(logged = false)
                        else -> old
                    }
                    if (new != old) Store.save(context, today, new)
                }
                updateAll(context)
            }
            ACTION_NEW_DAY, Intent.ACTION_BOOT_COMPLETED -> {
                updateAll(context)
                scheduleNextDay(context)
            }
        }
    }

    companion object {
        const val ACTION_TAP = "app.rosarywidget.TAP"
        const val ACTION_NEW_DAY = "app.rosarywidget.NEW_DAY"
        private val COUNT_IDS = listOf(R.id.count_5, R.id.count_10, R.id.count_15, R.id.count_20)
        private val SET_IDS = listOf(R.id.set_0, R.id.set_1, R.id.set_2, R.id.set_3)

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, RosaryWidget::class.java))
            if (ids.isEmpty()) return
            val today = LocalDate.now()
            manager.updateAppWidget(ids, build(context, today, Store.day(context, today)))
        }

        fun build(context: Context, date: LocalDate, d: Day): RemoteViews {
            val v = RemoteViews(context.packageName, R.layout.widget)
            fun show(id: Int, on: Boolean) = v.setViewVisibility(id, if (on) View.VISIBLE else View.GONE)
            fun pill(id: Int, on: Boolean, label: String, tap: PendingIntent) {
                v.setInt(id, "setBackgroundResource", if (on) R.drawable.pill_on else R.drawable.pill_off)
                v.setTextColor(id, context.getColor(if (on) R.color.on_gold else R.color.ink))
                v.setContentDescription(id, if (on) "$label, selected" else label)
                v.setOnClickPendingIntent(id, tap)
            }

            v.setTextViewText(R.id.title, if (d.missing == 0) "Rosary · ${d.done} of ${d.count}" else "Rosary")
            v.setOnClickPendingIntent(
                R.id.history, PendingIntent.getActivity(
                    context, 0, Intent(context, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )
            Rosary.COUNTS.forEachIndexed { i, n ->
                pill(COUNT_IDS[i], d.count == n, "$n decades", tap(context, date, "count", n))
            }
            show(R.id.sets, d.count != 20)
            Rosary.SETS.forEachIndexed { i, name ->
                pill(SET_IDS[i], i in d.sets, "$name mysteries", tap(context, date, "set", i))
            }

            show(R.id.hint, d.missing > 0)
            v.setTextViewText(
                R.id.hint, when {
                    d.count == 5 -> "Choose a set of mysteries"
                    d.sets.isEmpty() -> "Choose ${d.missing} sets of mysteries"
                    else -> "Choose ${d.missing} more"
                }
            )

            show(R.id.list, d.sets.isNotEmpty())
            v.setRemoteAdapter(R.id.list, rows(context, d))
            // Each row fills in its own decade number, so this one intent has to be mutable.
            val template = Intent(context, RosaryWidget::class.java).setAction(ACTION_TAP)
                .setData(Uri.parse("rosary://decade/$date")).putExtra("date", date.toString()).putExtra("what", "decade")
            v.setPendingIntentTemplate(
                R.id.list, PendingIntent.getBroadcast(
                    context, 0, template, PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
                )
            )

            show(R.id.log, d.complete && !d.logged)
            v.setTextViewText(R.id.log, "Log ${d.count} decades for today")
            v.setOnClickPendingIntent(R.id.log, tap(context, date, "log", 0))
            show(R.id.logged, d.logged)
            v.setTextViewText(R.id.logged_text, "Logged today · ${d.count} decades")
            v.setOnClickPendingIntent(R.id.undo, tap(context, date, "undo", 0))
            return v
        }

        /** One set is one column. Two or more stand in pairs, side by side. */
        private fun rows(context: Context, d: Day): RemoteViews.RemoteCollectionItems {
            val b = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(2)
            for (pair in d.sets.chunked(2)) {
                val right = pair.getOrNull(1)
                val rightSide = if (right != null) View.VISIBLE else if (d.sets.size > 1) View.INVISIBLE else View.GONE
                val head = RemoteViews(context.packageName, R.layout.head)
                head.setTextViewText(R.id.head_left, Rosary.SETS[pair[0]].uppercase())
                head.setTextViewText(R.id.head_right, right?.let { Rosary.SETS[it].uppercase() } ?: "")
                head.setViewVisibility(R.id.head_right, rightSide)
                b.addItem(1000L + pair[0], head)
                for (i in 0..4) {
                    val row = RemoteViews(context.packageName, R.layout.row)
                    cell(row, d, pair[0], i, R.id.left, R.id.left_check, R.id.left_text)
                    row.setViewVisibility(R.id.right, rightSide)
                    if (right != null) cell(row, d, right, i, R.id.right, R.id.right_check, R.id.right_text)
                    b.addItem(pair[0] * 5L + i, row)
                }
            }
            return b.build()
        }

        private fun cell(row: RemoteViews, d: Day, set: Int, i: Int, box: Int, check: Int, text: Int) {
            val bit = set * 5 + i
            val on = d.isDone(bit)
            val name = "${i + 1}. ${Rosary.DECADES[set][i]}"
            row.setImageViewResource(check, if (on) R.drawable.check_on else R.drawable.check_off)
            row.setTextViewText(text, name)
            row.setContentDescription(box, "$name, ${if (on) "done" else "not done"}")
            row.setOnClickFillInIntent(box, Intent().putExtra("n", bit))
        }

        private fun tap(context: Context, date: LocalDate, what: String, n: Int): PendingIntent {
            val i = Intent(context, RosaryWidget::class.java).setAction(ACTION_TAP)
                .setData(Uri.parse("rosary://$what/$n/$date"))
                .putExtra("date", date.toString()).putExtra("what", what).putExtra("n", n)
            return PendingIntent.getBroadcast(context, 0, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        }

        /** An inexact alarm shortly after midnight, so the widget starts over on the new day. */
        private fun scheduleNextDay(context: Context) {
            val at = LocalDate.now().plusDays(1).atTime(0, 1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val pi = PendingIntent.getBroadcast(
                context, 0, Intent(context, RosaryWidget::class.java).setAction(ACTION_NEW_DAY),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).set(AlarmManager.RTC, at, pi)
        }
    }
}
