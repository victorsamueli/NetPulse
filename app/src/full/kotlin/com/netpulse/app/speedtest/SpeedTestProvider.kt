package com.netpulse.app.speedtest

import com.netpulse.app.domain.SpeedTestClient

object SpeedTestProvider {
  fun create(): SpeedTestClient = MlabNdt7SpeedTestClient()
}
