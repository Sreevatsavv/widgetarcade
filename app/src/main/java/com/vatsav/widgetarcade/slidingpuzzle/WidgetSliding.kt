package com.vatsav.widgetarcade.slidingpuzzle

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.vatsav.widgetarcade.R
import kotlin.random.Random

class WidgetSliding : AppWidgetProvider() {

    companion object {
        const val ACTION_CLICK = "ACTION_CLICK_TILE"
        const val ACTION_RESET = "ACTION_RESET_PUZZLE"
        const val ACTION_AUTO_RESET = "ACTION_AUTO_RESET" // New Action
        const val EXTRA_POS = "pos"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (id in appWidgetIds) updateAppWidget(context, appWidgetManager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val action = intent.action
        val prefs = context.getSharedPreferences("SlidingPuzzle", Context.MODE_PRIVATE)

        if (action == ACTION_CLICK) {
            val boardStr = prefs.getString("board", getSolvedString())!!

            // If already solved (during the 5-sec wait), ignore clicks
            if (boardStr == getSolvedString()) return

            val clickedPos = intent.getIntExtra(EXTRA_POS, -1)
            val board = stringToArray(boardStr)
            val emptyPos = board.indexOf(0)

            // Logic: Is the move valid?
            if (isAdjacent(clickedPos, emptyPos)) {
                // Swap
                board[emptyPos] = board[clickedPos]
                board[clickedPos] = 0 // Old spot becomes empty

                val newBoardStr = arrayToString(board)
                prefs.edit().putString("board", newBoardStr).apply()

                // CHECK WIN
                if (newBoardStr == getSolvedString()) {
                    // 1. Show "YOU WIN" immediately
                    forceUpdate(context)
                    // 2. Schedule Auto-Reset in 5 seconds
                    scheduleAutoReset(context)
                } else {
                    forceUpdate(context)
                }
            }

        } else if (action == ACTION_RESET || action == ACTION_AUTO_RESET) {
            // Scramble a new game
            val newBoard = generateScrambledBoard()
            prefs.edit().putString("board", arrayToString(newBoard)).apply()
            forceUpdate(context)
        }
    }

    private fun scheduleAutoReset(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, WidgetSliding::class.java).apply { action = ACTION_AUTO_RESET }

        // Create a PendingIntent that fires this broadcast
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            777, // Unique Request Code
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Trigger in 5 seconds (RTC_WAKEUP wakes up the device if needed)
        val triggerTime = System.currentTimeMillis() + 5000
        try {
            alarmManager.set(AlarmManager.RTC, triggerTime, pendingIntent)
        } catch (e: SecurityException) {
            // Fallback for strict permission devices: just reset immediately if we can't schedule
            // (Unlikely to happen for basic alarms, but good practice)
        }
    }

    private fun updateAppWidget(context: Context, mgr: AppWidgetManager, id: Int) {
        val prefs = context.getSharedPreferences("SlidingPuzzle", Context.MODE_PRIVATE)

        // Load Board or Generate New
        var boardStr = prefs.getString("board", null)
        if (boardStr == null) {
            boardStr = arrayToString(generateScrambledBoard())
            prefs.edit().putString("board", boardStr).apply()
        }

        val board = stringToArray(boardStr)
        val views = RemoteViews(context.packageName, R.layout.widget_sliding)

        // WIN CONDITION CHECK
        val isSolved = boardStr == getSolvedString()
        if (isSolved) {
            views.setTextViewText(R.id.tv_status, "YOU WIN!")
            views.setTextColor(R.id.tv_status, android.graphics.Color.GREEN) // Optional: Green text for win
        } else {
            views.setTextViewText(R.id.tv_status, "ORDER THE TILES")
            views.setTextColor(R.id.tv_status, android.graphics.Color.WHITE)
        }

        // RENDER GRID
        for (i in 0 until 16) {
            val btnId = context.resources.getIdentifier("btn_$i", "id", context.packageName)
            val tileValue = board[i]

            if (tileValue == 0) {
                // Empty Spot
                views.setViewVisibility(btnId, View.INVISIBLE)
            } else {
                // Tile
                views.setViewVisibility(btnId, View.VISIBLE)
                views.setTextViewText(btnId, tileValue.toString())
                views.setInt(btnId, "setBackgroundResource", R.drawable.bg_squircle)

                // Click Action
                val intent = Intent(context, WidgetSliding::class.java).apply {
                    action = ACTION_CLICK
                    putExtra(EXTRA_POS, i)
                }
                val pendingIntent = PendingIntent.getBroadcast(
                    context, i, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(btnId, pendingIntent)
            }
        }

        // Reset Button
        val resetIntent = Intent(context, WidgetSliding::class.java).apply { action = ACTION_RESET }
        views.setOnClickPendingIntent(R.id.btn_reset, PendingIntent.getBroadcast(context, 99, resetIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))

        mgr.updateAppWidget(id, views)
    }

    private fun forceUpdate(context: Context) {
        val mgr = AppWidgetManager.getInstance(context)
        val ids = mgr.getAppWidgetIds(ComponentName(context, WidgetSliding::class.java))
        onUpdate(context, mgr, ids)
    }

    // --- HELPER LOGIC ---
    private fun isAdjacent(p1: Int, p2: Int): Boolean {
        val row1 = p1 / 4; val col1 = p1 % 4
        val row2 = p2 / 4; val col2 = p2 % 4
        return (Math.abs(row1 - row2) + Math.abs(col1 - col2)) == 1
    }

    private fun getSolvedString(): String {
        return (1..15).joinToString(",") + ",0"
    }

    private fun generateScrambledBoard(): IntArray {
        val board = (1..15).toMutableList()
        board.add(0)
        val arr = board.toIntArray()
        var emptyPos = 15
        for (i in 0 until 100) {
            val neighbors = getNeighbors(emptyPos)
            val randomNeighbor = neighbors.random()
            arr[emptyPos] = arr[randomNeighbor]
            arr[randomNeighbor] = 0
            emptyPos = randomNeighbor
        }
        return arr
    }

    private fun getNeighbors(pos: Int): List<Int> {
        val list = mutableListOf<Int>()
        val row = pos / 4; val col = pos % 4
        if (row > 0) list.add(pos - 4) // Up
        if (row < 3) list.add(pos + 4) // Down
        if (col > 0) list.add(pos - 1) // Left
        if (col < 3) list.add(pos + 1) // Right
        return list
    }

    private fun arrayToString(arr: IntArray) = arr.joinToString(",")
    private fun stringToArray(str: String) = str.split(",").map { it.toInt() }.toIntArray()
}