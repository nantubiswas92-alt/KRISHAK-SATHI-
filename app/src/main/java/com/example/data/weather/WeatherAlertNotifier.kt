package com.example.data.weather

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.model.AppLanguage

/**
 * Opt-in local weather notification dispatcher for verified IMD official alerts or severe
 * Open-Meteo forecast thresholds when the user enables alerts for a farm location.
 *
 * Note: Background server-pushed notifications while app is closed require configuring FCM
 * and an IP-whitelisted IMD webhook in Firebase Console.
 */
class WeatherAlertNotifier(private val context: Context) {

    private val prefs by lazy {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Severe Weather & IMD Farm Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Opt-in severe rainfall, storm, wind, and temperature advisories for saved farms."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun notifySevereConditionsIfOptedIn(snapshot: WeatherSnapshot, lang: AppLanguage) {
        if (!snapshot.location.alertsOptIn) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val alertKey: String
        val title: String
        val body: String

        val severeImd = snapshot.officialAlerts.firstOrNull {
            it.severity == AlertSeverity.RED || it.severity == AlertSeverity.ORANGE || it.severity == AlertSeverity.YELLOW
        }
        val current = snapshot.current
        val today = snapshot.daily.firstOrNull()

        val gustKmh = current?.windGustsKmh ?: current?.windSpeedKmh ?: 0.0
        val todayRain = today?.precipitationSumMm ?: 0.0
        if (severeImd != null) {
            alertKey = "imd_${severeImd.id}_${snapshot.location.id}"
            title = "⚠️ ${severeImd.title} (${snapshot.location.displayTitle()})"
            body = "${severeImd.details} — ${severeImd.sourceName}"
        } else if (current != null && (current.weatherCode >= 95 || gustKmh >= 50.0 || todayRain >= 35.0)) {
            alertKey = "meteo_${snapshot.location.id}_${today?.dateIso ?: current.observationTimeIso.take(10)}"
            title = when (lang) {
                AppLanguage.BENGALI -> "⚠️ তীব্র আবহাওয়া সতর্কতা — ${snapshot.location.locality.ifBlank { snapshot.location.district }}"
                AppLanguage.HINDI -> "⚠️ गंभीर मौसम चेतावनी — ${snapshot.location.locality.ifBlank { snapshot.location.district }}"
                AppLanguage.ENGLISH -> "⚠️ Severe Weather Watch — ${snapshot.location.locality.ifBlank { snapshot.location.district }}"
            }
            body = when (lang) {
                AppLanguage.BENGALI -> "দমকা হাওয়া ${gustKmh.toInt()} কিমি/ঘণ্টা বা ভারী বৃষ্টির পূর্বাভাস (${snapshot.sourceName})। ফসল ও মাঠের কাজ সুরক্ষিত রাখুন।"
                AppLanguage.HINDI -> "तेज हवा ${gustKmh.toInt()} किमी/घंटा या भारी बारिश का पूर्वानुमान (${snapshot.sourceName})। फसल व खेत कार्य सुरक्षित रखें।"
                AppLanguage.ENGLISH -> "Wind/gusts up to ${gustKmh.toInt()} km/h or heavy rain forecast (${snapshot.sourceName}). Secure crops and outdoor field work."
            }
        } else {
            return
        }

        val now = System.currentTimeMillis()
        val lastSent = prefs.getLong("last_$alertKey", 0L)
        if (now - lastSent < COOLDOWN_MILLIS) return

        ensureChannel()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(alertKey.hashCode(), notification)
            prefs.edit().putLong("last_$alertKey", now).apply()
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }

    companion object {
        const val CHANNEL_ID = "krishak_weather_alerts"
        private const val PREFS_NAME = "krishak_weather_alert_prefs"
        private const val COOLDOWN_MILLIS = 6 * 60 * 60 * 1000L
    }
}
