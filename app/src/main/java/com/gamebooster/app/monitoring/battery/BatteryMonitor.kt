package com.gamebooster.app.monitoring.battery

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import com.gamebooster.app.domain.model.BatterySnapshot
import com.gamebooster.app.domain.model.MetricValue

/**
 * Reads real battery percentage, temperature, charging state, voltage, and health
 * using Android's sticky ACTION_BATTERY_CHANGED intent.
 */
class BatteryMonitor(private val context: Context) {
    private val appContext = context.applicationContext

    fun read(): BatterySnapshot {
        val intent = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percentage = if (level >= 0 && scale > 0) {
            MetricValue.Available(((level * 100f) / scale.toFloat()).toInt().coerceIn(0, 100), "BatteryManager")
        } else {
            val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
            val prop = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
            if (prop in 0..100) MetricValue.Available(prop, "BatteryManager")
            else MetricValue.Unavailable("Battery capacity not exposed")
        }

        val tempTenths = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val tempC = if (tempTenths != Int.MIN_VALUE && tempTenths > -200 && tempTenths < 1500) {
            MetricValue.Available(tempTenths / 10f, "ACTION_BATTERY_CHANGED")
        } else {
            MetricValue.Unavailable("Battery temperature sensor unavailable")
        }

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val plugged = intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val chargingSource = when (plugged) {
            BatteryManager.BATTERY_PLUGGED_AC -> "AC Charger"
            BatteryManager.BATTERY_PLUGGED_USB -> "USB"
            BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Wireless"
            else -> if (isCharging) "Charging" else "Battery"
        }

        val healthInt = intent?.getIntExtra(BatteryManager.EXTRA_HEALTH, BatteryManager.BATTERY_HEALTH_UNKNOWN)
            ?: BatteryManager.BATTERY_HEALTH_UNKNOWN
        val health = when (healthInt) {
            BatteryManager.BATTERY_HEALTH_GOOD -> "Good"
            BatteryManager.BATTERY_HEALTH_OVERHEAT -> "Overheat"
            BatteryManager.BATTERY_HEALTH_DEAD -> "Dead"
            BatteryManager.BATTERY_HEALTH_OVER_VOLTAGE -> "Over Voltage"
            BatteryManager.BATTERY_HEALTH_COLD -> "Cold"
            else -> "Unknown"
        }

        val voltage = intent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, -1) ?: -1
        val voltageMv = if (voltage > 0) {
            MetricValue.Available(voltage, "ACTION_BATTERY_CHANGED")
        } else {
            MetricValue.Unavailable("Voltage unavailable")
        }

        return BatterySnapshot(
            percentage = percentage,
            temperatureCelsius = tempC,
            isCharging = isCharging,
            chargingSource = chargingSource,
            health = health,
            voltageMv = voltageMv
        )
    }
}
