package com.netpulse.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.netpulse.app.domain.DailyUsage
import com.netpulse.app.domain.SpeedTestResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * Lightweight zero-KSP SQLite storage for daily usage history and M-Lab NDT7 speed-test logs.
 */
class NetPulseDatabase(context: Context) :
  SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL(
      """
      CREATE TABLE daily_usage (
        date_iso TEXT PRIMARY KEY NOT NULL,
        wifi_rx INTEGER NOT NULL,
        wifi_tx INTEGER NOT NULL,
        mobile_rx INTEGER NOT NULL,
        mobile_tx INTEGER NOT NULL
      )
      """.trimIndent(),
    )
    db.execSQL(
      """
      CREATE TABLE speed_tests (
        id INTEGER PRIMARY KEY AUTOINCREMENT,
        timestamp_ms INTEGER NOT NULL,
        download_mbps REAL NOT NULL,
        upload_mbps REAL NOT NULL,
        ping_ms REAL NOT NULL,
        jitter_ms REAL NOT NULL,
        server_name TEXT NOT NULL,
        server_city TEXT NOT NULL,
        transport TEXT NOT NULL
      )
      """.trimIndent(),
    )
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

  suspend fun upsertDailyUsage(usage: DailyUsage) = withContext(Dispatchers.IO) {
    val values = ContentValues().apply {
      put("date_iso", usage.dateIso)
      put("wifi_rx", usage.wifiRxBytes)
      put("wifi_tx", usage.wifiTxBytes)
      put("mobile_rx", usage.mobileRxBytes)
      put("mobile_tx", usage.mobileTxBytes)
    }
    writableDatabase.insertWithOnConflict(
      "daily_usage",
      null,
      values,
      SQLiteDatabase.CONFLICT_REPLACE,
    )
  }

  suspend fun getDailyUsageSince(days: Int): List<DailyUsage> = withContext(Dispatchers.IO) {
    val cutoff = LocalDate.now().minusDays((days - 1).coerceAtLeast(0).toLong()).toString()
    val rows = mutableListOf<DailyUsage>()
    readableDatabase.rawQuery(
      "SELECT date_iso, wifi_rx, wifi_tx, mobile_rx, mobile_tx FROM daily_usage WHERE date_iso >= ? ORDER BY date_iso DESC",
      arrayOf(cutoff),
    ).use { cursor ->
      while (cursor.moveToNext()) {
        rows += DailyUsage(
          dateIso = cursor.getString(0),
          wifiRxBytes = cursor.getLong(1),
          wifiTxBytes = cursor.getLong(2),
          mobileRxBytes = cursor.getLong(3),
          mobileTxBytes = cursor.getLong(4),
        )
      }
    }
    rows
  }

  suspend fun insertSpeedTest(result: SpeedTestResult): Long = withContext(Dispatchers.IO) {
    val values = ContentValues().apply {
      put("timestamp_ms", result.timestampMs)
      put("download_mbps", result.downloadMbps)
      put("upload_mbps", result.uploadMbps)
      put("ping_ms", result.pingMs)
      put("jitter_ms", result.jitterMs)
      put("server_name", result.serverName)
      put("server_city", result.serverCity)
      put("transport", result.transport)
    }
    writableDatabase.insert("speed_tests", null, values)
  }

  suspend fun getSpeedTests(limit: Int = 50): List<SpeedTestResult> = withContext(Dispatchers.IO) {
    val rows = mutableListOf<SpeedTestResult>()
    readableDatabase.rawQuery(
      "SELECT id, timestamp_ms, download_mbps, upload_mbps, ping_ms, jitter_ms, server_name, server_city, transport FROM speed_tests ORDER BY timestamp_ms DESC LIMIT ?",
      arrayOf(limit.toString()),
    ).use { cursor ->
      while (cursor.moveToNext()) {
        rows += SpeedTestResult(
          id = cursor.getLong(0),
          timestampMs = cursor.getLong(1),
          downloadMbps = cursor.getDouble(2),
          uploadMbps = cursor.getDouble(3),
          pingMs = cursor.getDouble(4),
          jitterMs = cursor.getDouble(5),
          serverName = cursor.getString(6),
          serverCity = cursor.getString(7),
          transport = cursor.getString(8),
        )
      }
    }
    rows
  }

  suspend fun deleteSpeedTest(id: Long) = withContext(Dispatchers.IO) {
    writableDatabase.delete("speed_tests", "id = ?", arrayOf(id.toString()))
  }

  fun exportUsageToCsv(usages: List<DailyUsage>): String = buildString {
    appendLine("date,wifi_rx_bytes,wifi_tx_bytes,mobile_rx_bytes,mobile_tx_bytes,total_bytes")
    for (u in usages) {
      appendLine("${u.dateIso},${u.wifiRxBytes},${u.wifiTxBytes},${u.mobileRxBytes},${u.mobileTxBytes},${u.grandTotal}")
    }
  }

  companion object {
    private const val DB_NAME = "netpulse.db"
    private const val DB_VERSION = 1
  }
}
