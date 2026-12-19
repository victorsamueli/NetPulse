package com.netpulse.app.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.netpulse.app.MainActivity
import com.netpulse.app.R
import com.netpulse.app.domain.AppSettings
import com.netpulse.app.domain.DailyUsage
import com.netpulse.app.domain.IndicatorMode
import com.netpulse.app.domain.SpeedFormatter
import com.netpulse.app.domain.SpeedSample

object NotificationFactory {
  private const val LEGACY_SPEED_CHANNEL_ID = "netpulse_live_speed"
  const val SPEED_CHANNEL_ID = "netpulse_live_speed_v2"
  const val OVERLAY_MIN_CHANNEL_ID = "netpulse_overlay_min"
  const val ALERT_CHANNEL_ID = "netpulse_data_alerts"
  const val SPEED_NOTIFICATION_ID = 1001
  const val CAP_ALERT_NOTIFICATION_ID = 1002

  fun ensureChannels(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (nm.getNotificationChannel(LEGACY_SPEED_CHANNEL_ID) != null) {
      nm.deleteNotificationChannel(LEGACY_SPEED_CHANNEL_ID)
    }
    if (nm.getNotificationChannel(SPEED_CHANNEL_ID) == null) {
      val speedChannel = NotificationChannel(
        SPEED_CHANNEL_ID,
        context.getString(R.string.notification_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = context.getString(R.string.notification_channel_desc)
        setShowBadge(false)
        enableLights(false)
        enableVibration(false)
        setSound(null, null)
        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
      }
      nm.createNotificationChannel(speedChannel)
    }
    if (nm.getNotificationChannel(OVERLAY_MIN_CHANNEL_ID) == null) {
      val minChannel = NotificationChannel(
        OVERLAY_MIN_CHANNEL_ID,
        "Floating Pill Background Service",
        NotificationManager.IMPORTANCE_MIN,
      ).apply {
        description = "Minimal quiet notification required by Android while the floating pill is active."
        setShowBadge(false)
        enableLights(false)
        enableVibration(false)
        setSound(null, null)
        lockscreenVisibility = Notification.VISIBILITY_SECRET
      }
      nm.createNotificationChannel(minChannel)
    }
    if (nm.getNotificationChannel(ALERT_CHANNEL_ID) == null) {
      val alertChannel = NotificationChannel(
        ALERT_CHANNEL_ID,
        context.getString(R.string.alert_channel_name),
        NotificationManager.IMPORTANCE_DEFAULT,
      ).apply {
        description = context.getString(R.string.alert_channel_desc)
      }
      nm.createNotificationChannel(alertChannel)
    }
  }

  fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
      ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED

  fun buildSpeedNotification(
    context: Context,
    renderer: SpeedIconRenderer,
    sample: SpeedSample,
    settings: AppSettings,
    todayUsage: DailyUsage,
    isOffline: Boolean = false,
  ): Notification {
    val launchIntent = PendingIntent.getActivity(
      context,
      0,
      Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    // Overlay-only mode: keep foreground service alive with an IMPORTANCE_MIN collapsed row (no duplicate icon).
    if (settings.indicatorMode == IndicatorMode.FLOATING_PILL) {
      return NotificationCompat.Builder(context, OVERLAY_MIN_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_tile_speed)
        .setContentTitle("NetPulse floating pill active")
        .setContentText("Tap to open settings")
        .setContentIntent(launchIntent)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setShowWhen(false)
        .setPriority(NotificationCompat.PRIORITY_MIN)
        .setCategory(NotificationCompat.CATEGORY_SERVICE)
        .setVisibility(NotificationCompat.VISIBILITY_SECRET)
        .build()
    }

    val stopIntent = PendingIntent.getService(
      context,
      1,
      Intent(context, SpeedMonitorService::class.java).apply {
        action = SpeedMonitorService.ACTION_STOP
      },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val dlText = SpeedFormatter.formatFull(sample.downloadBytesPerSec, settings.unitType, settings.numberBase, settings.decimalPrecision)
    val ulText = SpeedFormatter.formatFull(sample.uploadBytesPerSec, settings.unitType, settings.numberBase, settings.decimalPrecision)
    val title = if (isOffline) "Offline — No network" else "↓ $dlText   ↑ $ulText"

    val body = if (settings.showDailySummaryInNotification) {
      "Today: Wi-Fi ${SpeedFormatter.formatBytes(todayUsage.wifiTotal, settings.numberBase)} · " +
        "Mobile ${SpeedFormatter.formatBytes(todayUsage.mobileTotal, settings.numberBase)}"
    } else {
      "Tap to open NetPulse dashboard"
    }

    val builder = NotificationCompat.Builder(context, SPEED_CHANNEL_ID)
      .setContentTitle(title)
      .setContentText(body)
      .setContentIntent(launchIntent)
      .setOngoing(true)
      .setOnlyAlertOnce(true)
      .setShowWhen(false)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .setCategory(NotificationCompat.CATEGORY_SERVICE)
      .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
      .setVisibility(
        if (settings.showOnLockScreen) NotificationCompat.VISIBILITY_PUBLIC
        else NotificationCompat.VISIBILITY_SECRET,
      )
      .addAction(0, "Stop", stopIntent)

    if (isOffline && settings.hideWhenOffline) {
      builder.setSmallIcon(R.drawable.ic_tile_speed)
    } else {
      val bitmap = renderer.render(sample, settings)
      builder.setSmallIcon(IconCompat.createWithBitmap(bitmap))
    }

    return builder.build()
  }

  fun buildCapAlertNotification(context: Context, title: String, message: String): Notification =
    NotificationCompat.Builder(context, ALERT_CHANNEL_ID)
      .setSmallIcon(R.drawable.ic_tile_speed)
      .setContentTitle(title)
      .setContentText(message)
      .setAutoCancel(true)
      .setPriority(NotificationCompat.PRIORITY_DEFAULT)
      .build()
}
