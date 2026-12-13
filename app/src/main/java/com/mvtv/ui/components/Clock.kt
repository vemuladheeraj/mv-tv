package com.mvtv.ui.components

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.mvtv.platform.timeTicks
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class Now(val time: String, val date: String, val greeting: String)

/** The current time, refreshed by the system's minute tick while on screen. */
@Composable
fun rememberNow(): State<Now> {
    val context = LocalContext.current
    val initial = remember { format(context, System.currentTimeMillis()) }
    return produceState(initial, context) {
        timeTicks(context).collect { value = format(context, it) }
    }
}

private fun format(context: Context, millis: Long): Now {
    val date = Date(millis)
    val hour = Calendar.getInstance().apply { time = date }.get(Calendar.HOUR_OF_DAY)
    val pattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEEdMMMM")
    return Now(
        time = DateFormat.getTimeFormat(context).format(date),
        date = DateFormat.format(pattern, date).toString(),
        greeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        },
    )
}
