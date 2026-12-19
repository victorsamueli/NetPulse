package com.netpulse.app.domain

import kotlin.math.roundToLong

/**
 * Drift-corrected throughput calculator using real elapsed monotonic time.
 * Guards against:
 * - First tick (establishes baseline and emits [SpeedSample.ZERO])
 * - Unsupported/negative TrafficStats values (-1L)
 * - Counter resets on interface flaps or reboots
 * - Zero or negative elapsed time
 * Optional exponential moving average (EMA) smoothing reduces jittery jumps.
 */
class SpeedCalculator(private val emaAlpha: Double = 0.45) {
  private var lastRxBytes: Long? = null
  private var lastTxBytes: Long? = null
  private var lastElapsedMs: Long? = null
  private var smoothedDown = 0.0
  private var smoothedUp = 0.0

  fun reset() {
    lastRxBytes = null
    lastTxBytes = null
    lastElapsedMs = null
    smoothedDown = 0.0
    smoothedUp = 0.0
  }

  fun onSample(
    rxBytes: Long,
    txBytes: Long,
    elapsedMs: Long,
    smoothing: Boolean = false,
  ): SpeedSample {
    if (rxBytes < 0L || txBytes < 0L) {
      reset()
      return SpeedSample.ZERO.copy(elapsedMs = elapsedMs)
    }

    val prevRx = lastRxBytes
    val prevTx = lastTxBytes
    val prevTime = lastElapsedMs

    lastRxBytes = rxBytes
    lastTxBytes = txBytes
    lastElapsedMs = elapsedMs

    if (prevRx == null || prevTx == null || prevTime == null) {
      return SpeedSample.ZERO.copy(elapsedMs = elapsedMs)
    }

    val dtMs = elapsedMs - prevTime
    if (dtMs <= 0L) {
      return SpeedSample.ZERO.copy(elapsedMs = elapsedMs)
    }

    // Counter reset or interface flap -> treat negative delta as 0 instead of huge spike.
    val dRx = (rxBytes - prevRx).coerceAtLeast(0L)
    val dTx = (txBytes - prevTx).coerceAtLeast(0L)

    val rawDown = dRx * 1000.0 / dtMs.toDouble()
    val rawUp = dTx * 1000.0 / dtMs.toDouble()

    val (finalDown, finalUp) = if (smoothing) {
      smoothedDown = emaAlpha * rawDown + (1.0 - emaAlpha) * smoothedDown
      smoothedUp = emaAlpha * rawUp + (1.0 - emaAlpha) * smoothedUp
      smoothedDown to smoothedUp
    } else {
      smoothedDown = rawDown
      smoothedUp = rawUp
      rawDown to rawUp
    }

    return SpeedSample(
      downloadBytesPerSec = finalDown.roundToLong().coerceAtLeast(0L),
      uploadBytesPerSec = finalUp.roundToLong().coerceAtLeast(0L),
      elapsedMs = elapsedMs,
    )
  }
}
