package com.vatsav.widgetarcade.tictactoe
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.vatsav.widgetarcade.R

class WidgetTicTacToe : AppWidgetProvider() {

    companion object {
        private const val ACTION_CLICK = "ACTION_CLICK"
        private const val ACTION_RESET = "ACTION_RESET"
        private const val EXTRA_POS = "pos"
    }

    override fun onUpdate(context: Context, mgr: AppWidgetManager, ids: IntArray) {
        for (id in ids) updateAppWidget(context, mgr, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        // Handle Clicks
        if (intent.action == ACTION_CLICK) {
            val pos = intent.getIntExtra(EXTRA_POS, -1)
            val prefs = context.getSharedPreferences("TTT", Context.MODE_PRIVATE)

            // Load current state
            val board = prefs.getString("board", ".........")!!.toCharArray()
            val turn = prefs.getString("turn", "X")!!
            val winner = prefs.getString("winner", "")!!

            // Logic: Is the move valid?
            if (pos != -1 && board[pos] == '.' && winner.isEmpty()) {
                // Apply Move
                board[pos] = turn[0]

                // Switch Turn
                val nextTurn = if (turn == "X") "O" else "X"

                // Check Win
                val newWinner = checkWinner(String(board))

                // Save State
                prefs.edit()
                    .putString("board", String(board))
                    .putString("turn", nextTurn)
                    .putString("winner", newWinner)
                    .apply()

                // Refresh Widget
                triggerUpdate(context)
            }
        } else if (intent.action == ACTION_RESET) {
            // Clear Data
            context.getSharedPreferences("TTT", Context.MODE_PRIVATE).edit().clear().apply()
            triggerUpdate(context)
        }
    }

    private fun triggerUpdate(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, WidgetTicTacToe::class.java))
        onUpdate(ctx, mgr, ids)
    }

    private fun updateAppWidget(ctx: Context, mgr: AppWidgetManager, id: Int) {
        val prefs = ctx.getSharedPreferences("TTT", Context.MODE_PRIVATE)
        val board = prefs.getString("board", ".........")!!
        val turn = prefs.getString("turn", "X")!!
        val winner = prefs.getString("winner", "")!!

        val views = RemoteViews(ctx.packageName, R.layout.widget_tictactoe)

        // 1. Status Text
        val statusText = when {
            winner == "Draw" -> "Draw!"
            winner.isNotEmpty() -> "$winner Wins!"
            else -> "$turn's Turn"
        }
        views.setTextViewText(R.id.tv_status, statusText)
        views.setTextColor(R.id.tv_status, android.graphics.Color.BLACK)

        // 2. Render Grid
        for (i in 0 until 9) {
            val btnId = ctx.resources.getIdentifier("btn_$i", "id", ctx.packageName)
            val charAtPos = board[i]

            // 1. Set Background to White
            views.setInt(btnId, "setBackgroundResource", R.drawable.bg_squircle)

            // 2. Set Text (Black X or O)
            views.setTextViewText(btnId, if (charAtPos == '.') "" else charAtPos.toString())

            // FORCE TEXT TO BLACK
            views.setTextColor(btnId, android.graphics.Color.BLACK)

            // 3. Click Intent
            val intent = Intent(ctx, WidgetTicTacToe::class.java).apply {
                action = ACTION_CLICK
                putExtra(EXTRA_POS, i)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                ctx,
                i,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(btnId, pendingIntent)
        }

        // Reset Button
        val resetIntent = Intent(ctx, WidgetTicTacToe::class.java).apply { action = ACTION_RESET }
        views.setOnClickPendingIntent(R.id.btn_reset, PendingIntent.getBroadcast(ctx, 99, resetIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))

        mgr.updateAppWidget(id, views)
    }
    private fun checkWinner(b: String): String {
        // All possible winning lines
        val wins = arrayOf(
            intArrayOf(0,1,2), intArrayOf(3,4,5), intArrayOf(6,7,8), // Rows
            intArrayOf(0,3,6), intArrayOf(1,4,7), intArrayOf(2,5,8), // Cols
            intArrayOf(0,4,8), intArrayOf(2,4,6) // Diagonals
        )

        for (win in wins) {
            val c1 = b[win[0]]; val c2 = b[win[1]]; val c3 = b[win[2]]
            if (c1 != '.' && c1 == c2 && c2 == c3) {
                return c1.toString() // Return 'X' or 'O'
            }
        }

        if (!b.contains('.')) return "Draw" // Board is full
        return "" // No winner yet
    }
}