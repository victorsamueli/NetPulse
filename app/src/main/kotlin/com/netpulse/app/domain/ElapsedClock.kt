package com.netpulse.app.domain

import android.os.SystemClock

/** Monotonic clock abstraction for drift-free speed math and deterministic unit tests. */
fun interface ElapsedClock {
  fun elapsedRealtimeMs(): Long
}

class SystemElapsedClock : ElapsedClock {
  override fun elapsedRealtimeMs(): Long = SystemClock.elapsedRealtime()
}
