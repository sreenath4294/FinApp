package com.project.finapp.ui.tour

import android.content.Context

// Remembers whether the startup tour has been finished. This is a display flag, not financial data.
object TourPrefs {
    private const val PREFS = "app_tour"
    private const val KEY_DONE = "done"

    fun isDone(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DONE, false)

    fun setDone(context: Context, done: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DONE, done)
            .apply()
    }
}