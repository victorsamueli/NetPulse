package com.netpulse.app.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.os.Build
import android.telephony.SubscriptionManager
import android.telephony.TelephonyManager
import com.netpulse.app.domain.LinkInfo

/** Reads negotiated link diagnostics (Wi-Fi frequency/link rate/RSSI, cellular carrier, VPN flag). */
class LinkInfoProvider(private val context: Context) {
  private val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
  private val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as? TelephonyManager

  fun read(): LinkInfo {
    val network = cm.activeNetwork ?: return LinkInfo()
    val caps = cm.getNetworkCapabilities(network) ?: return LinkInfo()
    val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    val isVpn = caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)

    val downMbps = (caps.linkDownstreamBandwidthKbps / 1000).coerceAtLeast(0)
    val upMbps = (caps.linkUpstreamBandwidthKbps / 1000).coerceAtLeast(0)

    return when {
      caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> {
        val wifiInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          caps.transportInfo as? WifiInfo
        } else null
        val freq = wifiInfo?.frequency ?: 0
        val freqLabel = when {
          freq in 2400..2500 -> "2.4 GHz"
          freq in 4900..5900 -> "5 GHz"
          freq >= 5925 -> "6 GHz"
          else -> ""
        }
        val rawSsid = wifiInfo?.ssid?.trim('"').orEmpty()
        val cleanSsid = if (rawSsid == "<unknown ssid>") "" else rawSsid
        val wifiDown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          wifiInfo?.rxLinkSpeedMbps?.takeIf { it > 0 } ?: downMbps
        } else downMbps
        val wifiUp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          wifiInfo?.txLinkSpeedMbps?.takeIf { it > 0 } ?: upMbps
        } else upMbps
        val rssi = wifiInfo?.rssi?.takeIf { it in -120..-1 }
        LinkInfo(
          isConnected = hasInternet,
          transport = "Wi-Fi",
          isVpnActive = isVpn,
          networkName = cleanSsid,
          linkDownMbps = wifiDown,
          linkUpMbps = wifiUp,
          frequencyLabel = freqLabel,
          signalDbm = rssi,
        )
      }
      caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> {
        val dataSubId = SubscriptionManager.getDefaultDataSubscriptionId()
        val activeTm = if (dataSubId != SubscriptionManager.INVALID_SUBSCRIPTION_ID && tm != null) {
          tm.createForSubscriptionId(dataSubId)
        } else tm
        val carrier = activeTm?.networkOperatorName?.takeIf { it.isNotBlank() }
          ?: activeTm?.simOperatorName.orEmpty()
        LinkInfo(
          isConnected = hasInternet,
          transport = "Mobile",
          isVpnActive = isVpn,
          networkName = carrier,
          linkDownMbps = downMbps,
          linkUpMbps = upMbps,
        )
      }
      caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> LinkInfo(
        isConnected = hasInternet,
        transport = "Ethernet",
        isVpnActive = isVpn,
        linkDownMbps = downMbps,
        linkUpMbps = upMbps,
      )
      else -> LinkInfo(
        isConnected = hasInternet,
        transport = if (hasInternet) "Connected" else "Offline",
        isVpnActive = isVpn,
        linkDownMbps = downMbps,
        linkUpMbps = upMbps,
      )
    }
  }
}
