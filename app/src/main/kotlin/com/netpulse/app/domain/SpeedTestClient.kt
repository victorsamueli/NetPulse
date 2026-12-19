package com.netpulse.app.domain

import kotlinx.coroutines.flow.Flow

/** Active bandwidth speed-test contract. Implemented with M-Lab NDT7 in `full` flavor. */
interface SpeedTestClient {
  val isAvailable: Boolean
  val unavailableReason: String? get() = null
  fun runTest(transportLabel: String): Flow<SpeedTestState>
}
