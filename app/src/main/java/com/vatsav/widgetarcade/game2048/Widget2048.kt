package com.vatsav.widgetarcade.game2048

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.os.Build
import android.widget.RemoteViews
import com.vatsav.widgetarcade.R

class Widget2048 : AppWidgetProvider() {

    companion object {
        const val ACTION_MOVE_UP = "ACTION_MOVE_UP"
        const val ACTION_MOVE_DOWN = "ACTION_MOVE_DOWN"
        const val ACTION_MOVE_LEFT = "ACTION_MOVE_LEFT"
        const val ACTION_MOVE_RIGHT = "ACTION_MOVE_RIGHT"
        const val ACTION_RESET = "ACTION_RESET"

        private const val PREFS_NAME = "Game2048State"
        private const val KEY_BOARD = "board_string"
        private const val KEY_SCORE = "score"
        private const val KEY_OVER = "game_over"
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action

        if (action in listOf(ACTION_MOVE_UP, ACTION_MOVE_DOWN, ACTION_MOVE_LEFT, ACTION_MOVE_RIGHT, ACTION_RESET)) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            var board = loadBoard(prefs)
            var score = prefs.getInt(KEY_SCORE, 0)
            var isGameOver = prefs.getBoolean(KEY_OVER, false)

            if (action == ACTION_RESET) {
                board = IntArray(16) { 0 }
                score = 0
                isGameOver = false
                addRandomTile(board)
                addRandomTile(board)
            } else if (!isGameOver) {
                val (newBoard, points, moved) = when (action) {
                    ACTION_MOVE_UP -> moveUp(board)
                    ACTION_MOVE_DOWN -> moveDown(board)
                    ACTION_MOVE_LEFT -> moveLeft(board)
                    ACTION_MOVE_RIGHT -> moveRight(board)
                    else -> Triple(board, 0, false)
                }

                if (moved) {
                    board = newBoard
                    score += points
                    addRandomTile(board)
                    if (checkGameOver(board)) isGameOver = true
                }
            }

            saveGame(prefs, board, score, isGameOver)

            // Force Update
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, Widget2048::class.java)
            val appWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            onUpdate(context, appWidgetManager, appWidgetIds)
        }
    }

    private fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var board = loadBoard(prefs)
        val score = prefs.getInt(KEY_SCORE, 0)

        // Init if empty
        if (board.all { it == 0 }) {
            addRandomTile(board); addRandomTile(board)
            saveGame(prefs, board, 0, false)
        }

        val views = RemoteViews(context.packageName, R.layout.widget_2048)
        views.setTextViewText(R.id.tv_score, "SCORE: $score")

        for (i in 0 until 16) {
            val tileVal = board[i]
            val cellId = context.resources.getIdentifier("btn_$i", "id", context.packageName)

            // 1. Get Colors (Classic Theme)
            val (bgColorHex, textColorHex) = getClassicColors(tileVal)

            // 2. Set Background Tint (The Safe Way for API 31+)
            if (Build.VERSION.SDK_INT >= 31) {
                views.setColorStateList(cellId, "setBackgroundTintList", ColorStateList.valueOf(Color.parseColor(bgColorHex)))
            } else {
                // Fallback for older phones (unlikely for you, but safe to have)
                views.setInt(cellId, "setBackgroundColor", Color.parseColor(bgColorHex))
            }

            // 3. Set Text & Color
            views.setTextViewText(cellId, if (tileVal > 0) tileVal.toString() else "")
            views.setTextColor(cellId, Color.parseColor(textColorHex))
        }

        // Attach Button Actions
        views.setOnClickPendingIntent(R.id.btn_up, getPendingIntent(context, ACTION_MOVE_UP))
        views.setOnClickPendingIntent(R.id.btn_down, getPendingIntent(context, ACTION_MOVE_DOWN))
        views.setOnClickPendingIntent(R.id.btn_left, getPendingIntent(context, ACTION_MOVE_LEFT))
        views.setOnClickPendingIntent(R.id.btn_right, getPendingIntent(context, ACTION_MOVE_RIGHT))
        views.setOnClickPendingIntent(R.id.btn_reset, getPendingIntent(context, ACTION_RESET))

        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    // --- COLOR PALETTE (Classic 2048) ---
    private fun getClassicColors(value: Int): Pair<String, String> {
        return when (value) {
            0 -> Pair("#CDC1B4", "#776E65")    // Empty Grid (Light Grey)
            2 -> Pair("#EEE4DA", "#776E65")    // 2 (Beige) - Dark Text
            4 -> Pair("#EDE0C8", "#776E65")    // 4 (Dark Beige) - Dark Text
            8 -> Pair("#F2B179", "#F9F6F2")    // 8 (Orange) - White Text
            16 -> Pair("#F59563", "#F9F6F2")   // 16 (Dark Orange)
            32 -> Pair("#F67C5F", "#F9F6F2")   // 32 (Red-Orange)
            64 -> Pair("#F65E3B", "#F9F6F2")   // 64 (Red)
            128 -> Pair("#EDCF72", "#F9F6F2")  // 128 (Yellow)
            256 -> Pair("#EDCC61", "#F9F6F2")
            512 -> Pair("#EDC850", "#F9F6F2")
            1024 -> Pair("#EDC53F", "#F9F6F2")
            2048 -> Pair("#EDC22E", "#F9F6F2") // 2048 (Gold)
            else -> Pair("#3C3A32", "#F9F6F2") // Super high numbers
        }
    }

    // --- GAME LOGIC ---
    private fun loadBoard(prefs: SharedPreferences): IntArray {
        val s = prefs.getString(KEY_BOARD, "") ?: ""
        if (s.isEmpty()) return IntArray(16) { 0 }
        return s.split(",").map { it.toIntOrNull() ?: 0 }.toIntArray()
    }

    private fun saveGame(prefs: SharedPreferences, board: IntArray, score: Int, isOver: Boolean) {
        prefs.edit().putString(KEY_BOARD, board.joinToString(",")).putInt(KEY_SCORE, score).putBoolean(KEY_OVER, isOver).apply()
    }

    private fun addRandomTile(board: IntArray) {
        val emptyIndices = board.indices.filter { board[it] == 0 }
        if (emptyIndices.isNotEmpty()) {
            board[emptyIndices.random()] = if (Math.random() < 0.9) 2 else 4
        }
    }

    private fun getPendingIntent(context: Context, action: String): PendingIntent {
        val intent = Intent(context, Widget2048::class.java).apply { this.action = action }
        return PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    // --- MOVEMENT LOGIC (Condensed) ---
    private fun moveLeft(board: IntArray): Triple<IntArray, Int, Boolean> {
        var moved = false; var score = 0; val newBoard = IntArray(16)
        for (r in 0..3) {
            val row = IntArray(4) { c -> board[r * 4 + c] }
            val (merged, pts, m) = mergeLine(row)
            if (m) moved = true
            score += pts
            for (c in 0..3) newBoard[r * 4 + c] = merged[c]
        }
        return Triple(newBoard, score, moved)
    }

    private fun moveRight(board: IntArray): Triple<IntArray, Int, Boolean> {
        var moved = false; var score = 0; val newBoard = IntArray(16)
        for (r in 0..3) {
            val row = IntArray(4) { c -> board[r * 4 + c] }
            row.reverse()
            val (merged, pts, m) = mergeLine(row)
            if (m) moved = true
            score += pts
            merged.reverse()
            for (c in 0..3) newBoard[r * 4 + c] = merged[c]
        }
        return Triple(newBoard, score, moved)
    }

    private fun moveUp(board: IntArray): Triple<IntArray, Int, Boolean> {
        var moved = false; var score = 0; val newBoard = IntArray(16)
        for (c in 0..3) {
            val col = IntArray(4) { r -> board[r * 4 + c] }
            val (merged, pts, m) = mergeLine(col)
            if (m) moved = true
            score += pts
            for (r in 0..3) newBoard[r * 4 + c] = merged[r]
        }
        return Triple(newBoard, score, moved)
    }

    private fun moveDown(board: IntArray): Triple<IntArray, Int, Boolean> {
        var moved = false; var score = 0; val newBoard = IntArray(16)
        for (c in 0..3) {
            val col = IntArray(4) { r -> board[r * 4 + c] }
            col.reverse()
            val (merged, pts, m) = mergeLine(col)
            if (m) moved = true
            score += pts
            merged.reverse()
            for (r in 0..3) newBoard[r * 4 + c] = merged[r]
        }
        return Triple(newBoard, score, moved)
    }

    private fun mergeLine(line: IntArray): Triple<IntArray, Int, Boolean> {
        val nonZero = line.filter { it != 0 }.toMutableList()
        val merged = IntArray(4); var writeIdx = 0; var score = 0; var i = 0
        while (i < nonZero.size) {
            if (i + 1 < nonZero.size && nonZero[i] == nonZero[i+1]) {
                merged[writeIdx++] = nonZero[i] * 2; score += nonZero[i] * 2; i += 2
            } else {
                merged[writeIdx++] = nonZero[i]; i++
            }
        }
        return Triple(merged, score, !line.contentEquals(merged))
    }

    private fun checkGameOver(board: IntArray): Boolean {
        if (board.any { it == 0 }) return false
        for (r in 0..3) for (c in 0..2) if (board[r*4+c] == board[r*4+c+1]) return false
        for (c in 0..3) for (r in 0..2) if (board[r*4+c] == board[(r+1)*4+c]) return false
        return true
    }
}