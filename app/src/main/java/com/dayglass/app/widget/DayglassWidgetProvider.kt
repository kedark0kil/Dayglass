package com.dayglass.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.dayglass.app.MainActivity
import com.dayglass.app.R
import com.dayglass.app.data.local.DayglassDatabase
import com.dayglass.app.data.model.TransactionType
import com.dayglass.app.ui.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

class DayglassWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_REFRESH) {
            val now = android.os.SystemClock.elapsedRealtime()
            if (now - lastRefreshElapsedMs < REFRESH_COOLDOWN_MS) return
            lastRefreshElapsedMs = now
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DayglassWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                onUpdate(context, manager, ids)
            }
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.dayglass.app.widget.ACTION_REFRESH"
        private const val REFRESH_COOLDOWN_MS = 2_000L
        @Volatile
        private var lastRefreshElapsedMs = 0L

        fun requestUpdate(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, DayglassWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                val intent = Intent(context, DayglassWidgetProvider::class.java).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                }
                context.sendBroadcast(intent)
            }
        }

        private suspend fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val db = DayglassDatabase.getInstance(context)
            val today = LocalDate.now()
            val todayEpoch = today.toEpochDay()

            val todayTasks = db.taskDao().getAllTasks().filter { it.scheduledDateEpochDay == todayEpoch }
            val pendingTasks = todayTasks.filter { !it.isCompleted }
                .sortedWith(compareBy<com.dayglass.app.data.local.entity.TaskEntity> { it.scheduledTimeMinutes ?: Int.MAX_VALUE }.thenBy { it.sortOrder })

            val activeHabits = db.habitDao().getAllHabits().filter { !it.isArchived }
            val todayCompletedHabitIds = db.habitDao().getAllCompletions()
                .filter { it.dateEpochDay == todayEpoch }
                .map { it.habitId }
                .toSet()
            val habitsDoneCount = activeHabits.count { it.id in todayCompletedHabitIds }

            val todaySpent = db.expenseDao().getAllExpenses()
                .filter {
                    it.dateEpochDay == todayEpoch &&
                        it.transactionType == TransactionType.EXPENSE.name
                }
                .sumOf { it.amount }

            val dateLabel = today.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
            val tasksLabel = if (pendingTasks.isEmpty() && todayTasks.isNotEmpty()) {
                "All done"
            } else {
                "${pendingTasks.size} left"
            }
            val habitsLabel = "$habitsDoneCount/${activeHabits.size}"
            val currencyFmt = NumberFormat.getCurrencyInstance().apply {
                maximumFractionDigits = if (todaySpent % 1.0 == 0.0) 0 else 2
            }
            val spentLabel = currencyFmt.format(todaySpent)

            val nextTask = pendingTasks.firstOrNull()
            val nextUpText = if (nextTask != null) {
                val timeStr = DateTimeUtils.formatTimeMinutes(nextTask.scheduledTimeMinutes)
                "Next: ${nextTask.title} · $timeStr"
            } else {
                "All caught up for today"
            }

            val launchIntent = Intent(context, MainActivity::class.java)
            val launchPendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val refreshIntent = Intent(context, DayglassWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            val refreshPendingIntent = PendingIntent.getBroadcast(
                context,
                1,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.dayglass_widget).apply {
                    setTextViewText(R.id.widget_date, dateLabel)
                    setTextViewText(R.id.widget_tasks_value, tasksLabel)
                    setTextViewText(R.id.widget_habits_value, habitsLabel)
                    setTextViewText(R.id.widget_spent_value, spentLabel)
                    setTextViewText(R.id.widget_next_up, nextUpText)
                    setOnClickPendingIntent(R.id.widget_root, launchPendingIntent)
                    setOnClickPendingIntent(R.id.widget_refresh, refreshPendingIntent)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}
