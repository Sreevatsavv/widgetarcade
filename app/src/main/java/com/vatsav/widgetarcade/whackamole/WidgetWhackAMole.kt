package com.vatsav.widgetarcade.whackamole

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.vatsav.widgetarcade.R
import kotlin.random.Random

class WidgetWhackAMole : AppWidgetProvider() {

    companion object {
        const val ACTION_WHACK = "ACTION_WHACK"
        const val ACTION_RESET = "ACTION_RESET"
        const val EXTRA_POS = "pos"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateAppWidget(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        if (intent.action == ACTION_WHACK) {
            val clickedPos = intent.getIntExtra(EXTRA_POS, -1)
            val prefs = context.getSharedPreferences("WhackAMole", Context.MODE_PRIVATE)
            val currentMolePos = prefs.getInt("mole_pos", 0)
            var score = prefs.getInt("score", 0)

            // LOGIC CHECK
            if (clickedPos == currentMolePos) {
                // HIT! (+1 Point, Move Mole)
                score++

                // Move Mole to NEW spot (ensure it changes)
                var newPos = Random.nextInt(9)
                while (newPos == currentMolePos) {
                    newPos = Random.nextInt(9)
                }

                prefs.edit().putInt("mole_pos", newPos).putInt("score", score).apply()

            } else {
                // MISS! (Reset to 0, Restart Game)
                score = 0
                // Reset mole to default or random position to signal restart
                prefs.edit().putInt("score", 0).putInt("mole_pos", 0).apply()
            }

            // Refresh the Widget
            forceUpdate(context)

        } else if (intent.action == ACTION_RESET) {
            // Manual Reset Button
            context.getSharedPreferences("WhackAMole", Context.MODE_PRIVATE)
                .edit().putInt("score", 0).putInt("mole_pos", 0).apply()
            forceUpdate(context)
        }
    }

    private fun forceUpdate(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, WidgetWhackAMole::class.java))
        onUpdate(context, mgr, ids)
    }

    private fun updateAppWidget(context: Context, mgr: AppWidgetManager, id: Int) {
        val prefs = context.getSharedPreferences("WhackAMole", Context.MODE_PRIVATE)
        val score = prefs.getInt("score", 0)
        val molePos = prefs.getInt("mole_pos", 0)

        val views = RemoteViews(context.packageName, R.layout.widget_whackamole)
        views.setTextViewText(R.id.tv_score, "MOLES WHACKED: $score")

        // RENDER GARDEN
        for (i in 0 until 9) {
            val btnId = context.resources.getIdentifier("btn_$i", "id", context.packageName)

            if (i == molePos) {
                // --- SHOW MOLE ---
                // 1. Set Background to Brown
                views.setInt(btnId, "setBackgroundResource", R.drawable.bg_squircle_brown)
                // 2. Set Text to Mole Emoji (🐹 Hamster face looks good, or use 🐻 Bear)
                views.setTextViewText(btnId, "🐹")
                // 3. Ensure emoji visibility (White text on brown bg)
                views.setTextColor(btnId, android.graphics.Color.WHITE)
            } else {
                // --- EMPTY HOLE ---
                // 1. Set Background to Green
                views.setInt(btnId, "setBackgroundResource", R.drawable.bg_squircle_green)
                // 2. Clear text
                views.setTextViewText(btnId, "")
            }

            // Click Intent
            val intent = Intent(context, WidgetWhackAMole::class.java).apply {
                action = ACTION_WHACK
                putExtra(EXTRA_POS, i)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(btnId, pendingIntent)
        }

        // Reset Button
        val resetIntent = Intent(context, WidgetWhackAMole::class.java).apply { action = ACTION_RESET }
        views.setOnClickPendingIntent(R.id.btn_reset, PendingIntent.getBroadcast(context, 99, resetIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))

        mgr.updateAppWidget(id, views)
    }
}