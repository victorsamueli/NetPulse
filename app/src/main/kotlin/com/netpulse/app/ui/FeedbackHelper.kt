package com.netpulse.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.netpulse.app.BuildConfig
import java.net.URLEncoder

enum class FeedbackCategory(val label: String, val githubLabel: String) {
  SUGGESTION("Feature Suggestion", "enhancement"),
  BUG("Bug Report", "bug"),
}

/**
 * Builds and opens pre-filled GitHub Issues URLs without requiring INTERNET permission.
 */
object FeedbackHelper {
  const val GITHUB_OWNER_URL = "https://github.com/victorsamueli"
  const val GITHUB_REPO_URL = "https://github.com/victorsamueli/NetPulse"

  fun buildIssueUrl(
    category: FeedbackCategory,
    title: String,
    details: String,
    appVersion: String = BuildConfig.VERSION_NAME,
    flavor: String = BuildConfig.FLAVOR,
    androidRelease: String = Build.VERSION.RELEASE ?: "unknown",
    sdkInt: Int = Build.VERSION.SDK_INT,
    device: String = "${Build.MANUFACTURER} ${Build.MODEL}".trim(),
    baseRepoUrl: String = GITHUB_REPO_URL,
  ): String {
    val cleanTitle = title.trim().ifEmpty {
      if (category == FeedbackCategory.SUGGESTION) "Feature suggestion" else "Bug report"
    }
    val body = buildString {
      if (details.isNotBlank()) {
        appendLine(details.trim())
        appendLine()
      } else {
        appendLine("<!-- Describe your suggestion or steps to reproduce -->")
        appendLine()
      }
      appendLine("---")
      appendLine("**Diagnostics**")
      appendLine("- App: NetPulse $appVersion ($flavor)")
      appendLine("- Android: $androidRelease (API $sdkInt)")
      appendLine("- Device: $device")
    }
    val encodedTitle = encode(cleanTitle)
    val encodedLabel = encode(category.githubLabel)
    val encodedBody = encode(body)
    return "${baseRepoUrl.trimEnd('/')}/issues/new?title=$encodedTitle&labels=$encodedLabel&body=$encodedBody"
  }

  fun openFeedbackInBrowser(context: Context, url: String): Boolean {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
      addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    return runCatching { context.startActivity(intent) }.isSuccess
  }

  private fun encode(value: String): String =
    URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
}
