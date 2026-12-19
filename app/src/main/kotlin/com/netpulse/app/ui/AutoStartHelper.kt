package com.netpulse.app.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent

/** Opens manufacturer-specific Auto-Start / Background Launch settings, falling back to App Info. */
object AutoStartHelper {
  private val candidates = listOf(
    "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
    "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
    "com.oplus.safecenter" to "com.oplus.safecenter.permission.startup.StartupAppListActivity",
    "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
    "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
    "com.iqoo.secure" to "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity",
    "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
    "com.samsung.android.lool" to "com.samsung.android.sm.ui.battery.BatteryActivity",
    "com.oneplus.security" to "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity",
  )

  fun openAutoStartSettings(context: Context) {
    for ((pkg, cls) in candidates) {
      val intent = Intent().apply {
        component = ComponentName(pkg, cls)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
      if (runCatching { context.startActivity(intent) }.isSuccess) {
        return
      }
    }
    PermissionHelper.openAppDetailsSettings(context)
  }
}
