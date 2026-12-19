package com.netpulse.app.speedtest

import android.os.SystemClock
import com.netpulse.app.domain.SpeedTestClient
import com.netpulse.app.domain.SpeedTestPhase
import com.netpulse.app.domain.SpeedTestResult
import com.netpulse.app.domain.SpeedTestState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.abs

/**
 * Native Kotlin implementation of the Measurement Lab (M-Lab) NDT7 protocol.
 * Uses Locate API v2 + two sequential WebSocket streams (`net.measurementlab.ndt.v7`).
 *
 * Open-data note: M-Lab publishes test metrics (including client IP) under CC0 for research.
 * Always obtain explicit user consent before invoking [runTest].
 */
class MlabNdt7SpeedTestClient : SpeedTestClient {
  override val isAvailable: Boolean = true

  private val client: OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .writeTimeout(20, TimeUnit.SECONDS)
    .build()

  override fun runTest(transportLabel: String): Flow<SpeedTestState> = flow {
    emit(SpeedTestState(phase = SpeedTestPhase.LOCATING, progress = 0.05f))

    val target = runCatching { locateNearestServer() }.getOrElse { err ->
      emit(
        SpeedTestState(
          phase = SpeedTestPhase.ERROR,
          errorMessage = err.message ?: "Could not locate an M-Lab NDT7 server.",
        ),
      )
      return@flow
    }

    val rttSamplesMs = mutableListOf<Double>()
    var jitterAccum = 0.0
    var jitterCount = 0

    // --- Phase 1: Download (~10 seconds) ---
    val dlBytes = AtomicLong(0L)
    val dlDone = AtomicBoolean(false)
    val dlError = AtomicReferenceStr()
    val dlStartMs = SystemClock.elapsedRealtime()

    val dlRequest = Request.Builder()
      .url(target.downloadUrl)
      .header("Sec-WebSocket-Protocol", NDT7_SUBPROTOCOL)
      .header("User-Agent", USER_AGENT)
      .build()

    val dlWs = client.newWebSocket(
      dlRequest,
      object : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
          dlBytes.addAndGet(bytes.size.toLong())
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
          dlBytes.addAndGet(text.toByteArray(Charsets.UTF_8).size.toLong())
          extractRttMs(text)?.let { rtt ->
            synchronized(rttSamplesMs) {
              rttSamplesMs.lastOrNull()?.let { prev ->
                jitterAccum += abs(rtt - prev)
                jitterCount++
              }
              rttSamplesMs.add(rtt)
            }
          }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
          dlDone.set(true)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
          if (dlBytes.get() == 0L) dlError.set(t.message ?: "Download stream failed.")
          dlDone.set(true)
        }
      },
    )

    var lastDlMbps = 0.0
    try {
      while (!dlDone.get()) {
        currentCoroutineContext().ensureActive()
        val elapsedMs = (SystemClock.elapsedRealtime() - dlStartMs).coerceAtLeast(1L)
        if (elapsedMs >= TEST_DURATION_MS) {
          dlWs.close(1000, "complete")
          break
        }
        lastDlMbps = bytesPerMsToMbps(dlBytes.get(), elapsedMs)
        val (ping, jitter) = computePingAndJitter(rttSamplesMs, jitterAccum, jitterCount)
        emit(
          SpeedTestState(
            phase = SpeedTestPhase.DOWNLOADING,
            progress = 0.1f + 0.4f * (elapsedMs.toFloat() / TEST_DURATION_MS.toFloat()).coerceIn(0f, 1f),
            liveDownloadMbps = lastDlMbps,
            pingMs = ping,
            jitterMs = jitter,
            serverName = target.machine,
            serverCity = target.city,
          ),
        )
        delay(200L)
      }
    } finally {
      dlWs.cancel()
    }

    dlError.get()?.let { msg ->
      emit(SpeedTestState(phase = SpeedTestPhase.ERROR, errorMessage = msg))
      return@flow
    }
    val dlElapsed = (SystemClock.elapsedRealtime() - dlStartMs).coerceAtLeast(1L)
    lastDlMbps = bytesPerMsToMbps(dlBytes.get(), dlElapsed)
    val (finalPing, finalJitter) = computePingAndJitter(rttSamplesMs, jitterAccum, jitterCount)

    // --- Phase 2: Upload (~10 seconds) ---
    val ulSentBytes = AtomicLong(0L)
    val serverUlMbps = AtomicLong(0L) // encoded as (mbps * 1000)
    val ulDone = AtomicBoolean(false)
    val ulOpen = AtomicBoolean(false)
    val ulError = AtomicReferenceStr()
    val payload = ByteArray(UPLOAD_CHUNK_BYTES) { 0x5A }.toByteString()
    val ulStartMs = SystemClock.elapsedRealtime()

    val ulRequest = Request.Builder()
      .url(target.uploadUrl)
      .header("Sec-WebSocket-Protocol", NDT7_SUBPROTOCOL)
      .header("User-Agent", USER_AGENT)
      .build()

    val ulWs = client.newWebSocket(
      ulRequest,
      object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
          ulOpen.set(true)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
          extractServerUploadMbps(text)?.let { mbps ->
            serverUlMbps.set((mbps * 1000.0).toLong())
          }
        }

        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
          ulDone.set(true)
        }

        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
          if (ulSentBytes.get() == 0L) ulError.set(t.message ?: "Upload stream failed.")
          ulDone.set(true)
        }
      },
    )

    var lastUlMbps = 0.0
    try {
      var lastEmitMs = 0L
      while (!ulDone.get()) {
        currentCoroutineContext().ensureActive()
        val elapsedMs = (SystemClock.elapsedRealtime() - ulStartMs).coerceAtLeast(1L)
        if (elapsedMs >= TEST_DURATION_MS) {
          ulWs.close(1000, "complete")
          break
        }
        if (ulOpen.get()) {
          while (ulWs.queueSize() < MAX_QUEUE_BYTES && !ulDone.get()) {
            if (!ulWs.send(payload)) break
            ulSentBytes.addAndGet(UPLOAD_CHUNK_BYTES.toLong())
          }
        }
        if (elapsedMs - lastEmitMs >= 200L) {
          lastEmitMs = elapsedMs
          val serverRate = serverUlMbps.get() / 1000.0
          val clientRate = bytesPerMsToMbps(
            (ulSentBytes.get() - ulWs.queueSize()).coerceAtLeast(0L),
            elapsedMs,
          )
          lastUlMbps = if (serverRate > 0.0) serverRate else clientRate
          emit(
            SpeedTestState(
              phase = SpeedTestPhase.UPLOADING,
              progress = 0.5f + 0.48f * (elapsedMs.toFloat() / TEST_DURATION_MS.toFloat()).coerceIn(0f, 1f),
              liveDownloadMbps = lastDlMbps,
              liveUploadMbps = lastUlMbps,
              pingMs = finalPing,
              jitterMs = finalJitter,
              serverName = target.machine,
              serverCity = target.city,
            ),
          )
        }
        delay(20L)
      }
    } finally {
      ulWs.cancel()
    }

    ulError.get()?.let { msg ->
      emit(SpeedTestState(phase = SpeedTestPhase.ERROR, errorMessage = msg))
      return@flow
    }

    val serverRate = serverUlMbps.get() / 1000.0
    if (serverRate > 0.0) {
      lastUlMbps = serverRate
    } else {
      val ulElapsed = (SystemClock.elapsedRealtime() - ulStartMs).coerceAtLeast(1L)
      lastUlMbps = bytesPerMsToMbps(ulSentBytes.get(), ulElapsed)
    }

    val result = SpeedTestResult(
      timestampMs = System.currentTimeMillis(),
      downloadMbps = lastDlMbps,
      uploadMbps = lastUlMbps,
      pingMs = finalPing,
      jitterMs = finalJitter,
      serverName = target.machine,
      serverCity = target.city,
      transport = transportLabel,
    )

    emit(
      SpeedTestState(
        phase = SpeedTestPhase.DONE,
        progress = 1f,
        liveDownloadMbps = lastDlMbps,
        liveUploadMbps = lastUlMbps,
        pingMs = finalPing,
        jitterMs = finalJitter,
        serverName = target.machine,
        serverCity = target.city,
        result = result,
      ),
    )
  }.flowOn(Dispatchers.IO)

  private fun locateNearestServer(): LocateTarget {
    val req = Request.Builder()
      .url(LOCATE_URL)
      .header("User-Agent", USER_AGENT)
      .build()
    client.newCall(req).execute().use { resp ->
      if (!resp.isSuccessful) error("Locate API returned HTTP ${resp.code}")
      val body = resp.body?.string() ?: error("Empty response from M-Lab Locate API")
      val root = JSONObject(body)
      val results = root.optJSONArray("results") ?: error("No M-Lab servers available right now.")
      if (results.length() == 0) error("No nearby M-Lab servers found.")
      val first = results.getJSONObject(0)
      val urls = first.getJSONObject("urls")
      val dlUrl = urls.optString("wss:///ndt/v7/download")
      val ulUrl = urls.optString("wss:///ndt/v7/upload")
      if (dlUrl.isBlank() || ulUrl.isBlank()) error("M-Lab server missing NDT7 WebSocket URLs.")
      val location = first.optJSONObject("location")
      val city = listOfNotNull(
        location?.optString("city")?.takeIf { it.isNotBlank() },
        location?.optString("country")?.takeIf { it.isNotBlank() },
      ).joinToString(", ")
      return LocateTarget(
        machine = first.optString("machine", "M-Lab Server"),
        city = city.ifBlank { "Global" },
        downloadUrl = dlUrl,
        uploadUrl = ulUrl,
      )
    }
  }

  private fun extractRttMs(jsonText: String): Double? = runCatching {
    val tcp = JSONObject(jsonText).optJSONObject("TCPInfo") ?: return@runCatching null
    val rttUs = tcp.optDouble("MinRTT", Double.NaN).takeIf { !it.isNaN() && it > 0 }
      ?: tcp.optDouble("RTT", Double.NaN).takeIf { !it.isNaN() && it > 0 }
      ?: return@runCatching null
    rttUs / 1000.0
  }.getOrNull()

  private fun extractServerUploadMbps(jsonText: String): Double? = runCatching {
    val appInfo = JSONObject(jsonText).optJSONObject("AppInfo") ?: return@runCatching null
    val bytes = appInfo.optLong("NumBytes", -1L)
    val elapsedUs = appInfo.optLong("ElapsedTime", -1L)
    if (bytes <= 0L || elapsedUs <= 0L) return@runCatching null
    (bytes * 8.0) / elapsedUs.toDouble()
  }.getOrNull()

  private fun bytesPerMsToMbps(bytes: Long, elapsedMs: Long): Double =
    (bytes.coerceAtLeast(0L) * 8.0) / (elapsedMs.coerceAtLeast(1L) * 1000.0)

  private fun computePingAndJitter(
    samples: List<Double>,
    jitterAccum: Double,
    jitterCount: Int,
  ): Pair<Double, Double> {
    val ping = synchronized(samples) { samples.minOrNull() ?: 0.0 }
    val jitter = if (jitterCount > 0) jitterAccum / jitterCount else 0.0
    return ping to jitter
  }

  private data class LocateTarget(
    val machine: String,
    val city: String,
    val downloadUrl: String,
    val uploadUrl: String,
  )

  private class AtomicReferenceStr {
    @Volatile private var value: String? = null
    fun set(v: String) {
      value = v
    }
    fun get(): String? = value
  }

  companion object {
    private const val LOCATE_URL = "https://locate.measurementlab.net/v2/nearest/ndt/ndt7"
    private const val NDT7_SUBPROTOCOL = "net.measurementlab.ndt.v7"
    private const val USER_AGENT = "NetPulse-Android/0.1.0"
    private const val TEST_DURATION_MS = 10_000L
    private const val UPLOAD_CHUNK_BYTES = 8 * 1024
    private const val MAX_QUEUE_BYTES = 512 * 1024L
  }
}
