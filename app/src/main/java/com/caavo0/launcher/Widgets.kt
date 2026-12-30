package com.caavo0.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.provider.AlarmClock
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Dakikada bir gelen sistem yayiniyla guncellenir. */
@Composable
private fun rememberNow(): Date {
    val context = LocalContext.current
    var now by remember { mutableStateOf(Date()) }
    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { now = Date() }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        now = Date()
        onDispose { context.unregisterReceiver(receiver) }
    }
    return now
}

private fun format(pattern: String, date: Date) = SimpleDateFormat(pattern, Locale.getDefault()).format(date)

@Composable
fun ClockWidget(settings: Settings) {
    val context = LocalContext.current
    val now = rememberNow()
    val time = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
    Column(
        Modifier
            .fillMaxWidth()
            .press(onClick = { runCatching { context.startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS)) } })
            .glass(32.dp)
            .padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(format(time, now), color = Color.White, fontSize = settings.clockSize.sp, fontWeight = FontWeight.Thin)
        Text(format("d MMMM EEEE", now), color = Mist, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
fun CalendarWidget() {
    val context = LocalContext.current
    val now = rememberNow()
    val accent = LocalGlass.current.accent
    val today = Calendar.getInstance().apply { time = now }
    val day = Calendar.getInstance().apply {
        time = now
        add(Calendar.DAY_OF_MONTH, -((get(Calendar.DAY_OF_WEEK) - firstDayOfWeek + 7) % 7))
    }
    val week = List(7) { i -> (day.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) } }
    Row(
        Modifier
            .fillMaxWidth()
            .press(onClick = {
                val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                runCatching { context.startActivity(intent) }
            })
            .glass(28.dp)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        week.forEach { date ->
            val selected = date.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(format("EEE", date.time), color = Mist, fontSize = 11.sp)
                Box(
                    Modifier.padding(top = 4.dp).size(30.dp)
                        .background(if (selected) accent else Color.Transparent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        date.get(Calendar.DAY_OF_MONTH).toString(),
                        color = if (selected) Ink else Color.White,
                        fontSize = 14.sp, fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
