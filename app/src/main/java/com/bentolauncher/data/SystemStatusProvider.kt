package com.bentolauncher.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Immutable
data class SystemStatus(
    val hour24: Int = 12,
    val formattedTime12h: String = "12:00",
    val formattedTime24h: String = "12:00",
    val amPm: String = "PM",
    val formattedDateUpper: String = "MONDAY, 21 DECEMBER",
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false
) {
    fun greeting(userName: String): String {
        val base = greetingForHour(hour24)
        return if (userName.isBlank()) base else "$base, $userName"
    }

    companion object {
        fun greetingForHour(hour24: Int): String = when (hour24) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Good night"
        }
    }
}

class SystemStatusProvider(private val context: Context) {

    fun observeStatus(): Flow<SystemStatus> = callbackFlow {
        fun readCurrent(batteryIntent: Intent? = null): SystemStatus {
            val now = LocalDateTime.now()
            val time12 = now.format(DateTimeFormatter.ofPattern("h:mm", Locale.getDefault()))
            val time24 = now.format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
            val amPm = now.format(DateTimeFormatter.ofPattern("a", Locale.getDefault())).uppercase()
            val dateStr = now.format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale.getDefault())
            ).uppercase()

            val batIntent = batteryIntent ?: context.registerReceiver(
                null,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED)
            )
            val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
            val status = batIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
            val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL

            return SystemStatus(
                hour24 = now.hour,
                formattedTime12h = time12,
                formattedTime24h = time24,
                amPm = amPm,
                formattedDateUpper = dateStr,
                batteryPercent = pct,
                isCharging = charging
            )
        }

        trySend(readCurrent())

        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                val battery = if (intent?.action == Intent.ACTION_BATTERY_CHANGED) intent else null
                trySend(readCurrent(battery))
            }
        }

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
            addAction(Intent.ACTION_DATE_CHANGED)
            addAction(Intent.ACTION_BATTERY_CHANGED)
        }
        context.registerReceiver(receiver, filter)

        awaitClose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }
}
