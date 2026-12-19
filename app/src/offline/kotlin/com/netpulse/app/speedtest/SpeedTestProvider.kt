package com.netpulse.app.speedtest

import com.netpulse.app.domain.SpeedTestClient
import com.netpulse.app.domain.SpeedTestPhase
import com.netpulse.app.domain.SpeedTestState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Offline flavor intentionally omits OkHttp and INTERNET permission (F-Droid ready). */
object SpeedTestProvider {
  fun create(): SpeedTestClient = object : SpeedTestClient {
    override val isAvailable: Boolean = false
    override val unavailableReason: String =
      "Active M-Lab NDT7 speed tests require the INTERNET permission. " +
        "This offline build is designed for strict zero-network privacy and F-Droid distribution. " +
        "Install the full GitHub release build to run active bandwidth tests."

    override fun runTest(transportLabel: String): Flow<SpeedTestState> = flowOf(
      SpeedTestState(
        phase = SpeedTestPhase.ERROR,
        errorMessage = unavailableReason,
      ),
    )
  }
}
