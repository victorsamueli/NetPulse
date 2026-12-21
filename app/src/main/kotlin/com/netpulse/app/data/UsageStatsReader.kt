package com.netpulse.app.data

import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Process
import com.netpulse.app.domain.AppUsage
import com.netpulse.app.domain.DailyUsage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

/** Reads Wi-Fi, Mobile, and per-app byte totals via [NetworkStatsManager] when Usage Access is granted. */
class UsageStatsReader(private val context: Context) {
  private val statsManager: NetworkStatsManager? =
    context.getSystemService(Context.NETWORK_STATS_SERVICE) as? NetworkStatsManager

  fun hasUsageAccess(): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode = appOps.unsafeCheckOpNoThrow(
      AppOpsManager.OPSTR_GET_USAGE_STATS,
      Process.myUid(),
      context.packageName,
    )
    return mode == AppOpsManager.MODE_ALLOWED
  }

  suspend fun readDailyUsage(date: LocalDate = LocalDate.now()): DailyUsage =
    withContext(Dispatchers.IO) {
      val manager = statsManager ?: return@withContext emptyDay(date)
      if (!hasUsageAccess()) return@withContext emptyDay(date)

      val zone = ZoneId.systemDefault()
      val startMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
      val endMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

      val (wifiRx, wifiTx) = querySummary(manager, ConnectivityManager.TYPE_WIFI, startMs, endMs)
      val (mobRx, mobTx) = querySummary(manager, ConnectivityManager.TYPE_MOBILE, startMs, endMs)
      DailyUsage(
        dateIso = date.toString(),
        wifiRxBytes = wifiRx,
        wifiTxBytes = wifiTx,
        mobileRxBytes = mobRx,
        mobileTxBytes = mobTx,
      )
    }

  suspend fun readRecentDays(days: Int): List<DailyUsage> = withContext(Dispatchers.IO) {
    val today = LocalDate.now()
    (0 until days).map { offset -> readDailyUsage(today.minusDays(offset.toLong())) }
  }

  suspend fun readPerAppUsage(days: Int = 30): List<AppUsage> = withContext(Dispatchers.IO) {
    val manager = statsManager ?: return@withContext emptyList()
    if (!hasUsageAccess()) return@withContext emptyList()

    val zone = ZoneId.systemDefault()
    val endMs = System.currentTimeMillis()
    val startMs = LocalDate.now().minusDays((days - 1).coerceAtLeast(0).toLong())
      .atStartOfDay(zone).toInstant().toEpochMilli()

    val wifiByUid = queryByUid(manager, ConnectivityManager.TYPE_WIFI, startMs, endMs)
    val mobByUid = queryByUid(manager, ConnectivityManager.TYPE_MOBILE, startMs, endMs)
    val allUids = wifiByUid.keys + mobByUid.keys

    val pm = context.packageManager
    val launcherIntent = android.content.Intent(android.content.Intent.ACTION_MAIN).apply {
      addCategory(android.content.Intent.CATEGORY_LAUNCHER)
    }
    val launcherApps = runCatching {
      pm.queryIntentActivities(launcherIntent, 0).map { it.activityInfo.applicationInfo }
    }.getOrDefault(emptyList())
    val installedApps = runCatching {
      pm.getInstalledApplications(PackageManager.GET_META_DATA)
    }.getOrDefault(emptyList())
    val uidToApp = (launcherApps + installedApps)
      .distinctBy { it.packageName }
      .groupBy { it.uid }

    allUids.mapNotNull { uid ->
      val wifi = wifiByUid[uid] ?: 0L
      val mob = mobByUid[uid] ?: 0L
      if (wifi + mob <= 0L) return@mapNotNull null

      val appInfo = uidToApp[uid]?.firstOrNull() ?: runCatching {
        val pkgName = pm.getPackagesForUid(uid)?.firstOrNull()
        pkgName?.let { pm.getApplicationInfo(it, 0) }
      }.getOrNull()

      val label = when {
        appInfo != null -> runCatching { pm.getApplicationLabel(appInfo).toString() }
          .getOrDefault(appInfo.packageName)
        uid == 0 -> "Android OS"
        uid == 1000 -> "System"
        uid == 1051 -> "Tethering / Hotspot"
        else -> "App (UID $uid)"
      }
      val pkg = appInfo?.packageName ?: "uid.$uid"
      val isSystem = when {
        uid < Process.FIRST_APPLICATION_UID -> true
        appInfo == null -> false // User-range UID (>= 10000) not resolved via launcher query -> keep visible
        else -> {
          val isFlagSystem = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
          val isUpdatedSystem = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
          isFlagSystem && !isUpdatedSystem
        }
      }
      AppUsage(
        packageName = pkg,
        appName = label,
        uid = uid,
        isSystemApp = isSystem,
        wifiBytes = wifi,
        mobileBytes = mob,
      )
    }.sortedByDescending { it.totalBytes }
  }

  @Suppress("DEPRECATION")
  private fun querySummary(
    manager: NetworkStatsManager,
    networkType: Int,
    startMs: Long,
    endMs: Long,
  ): Pair<Long, Long> = runCatching {
    val bucket = manager.querySummaryForDevice(networkType, null, startMs, endMs)
    bucket.rxBytes.coerceAtLeast(0L) to bucket.txBytes.coerceAtLeast(0L)
  }.getOrDefault(0L to 0L)

  @Suppress("DEPRECATION")
  private fun queryByUid(
    manager: NetworkStatsManager,
    networkType: Int,
    startMs: Long,
    endMs: Long,
  ): Map<Int, Long> {
    val totals = mutableMapOf<Int, Long>()
    runCatching {
      val stats: NetworkStats = manager.querySummary(networkType, null, startMs, endMs)
      val bucket = NetworkStats.Bucket()
      while (stats.hasNextBucket()) {
        stats.getNextBucket(bucket)
        val uid = bucket.uid
        val bytes = (bucket.rxBytes + bucket.txBytes).coerceAtLeast(0L)
        totals[uid] = (totals[uid] ?: 0L) + bytes
      }
      stats.close()
    }
    return totals
  }

  private fun emptyDay(date: LocalDate) = DailyUsage(date.toString(), 0L, 0L, 0L, 0L)
}
