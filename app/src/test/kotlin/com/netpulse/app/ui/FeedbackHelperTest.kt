package com.netpulse.app.ui

import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackHelperTest {
  @Test
  fun buildsEncodedSuggestionUrlWithDiagnostics() {
    val url = FeedbackHelper.buildIssueUrl(
      category = FeedbackCategory.SUGGESTION,
      title = "Add widget & tile",
      details = "Please add a 2x1 widget!",
      appVersion = "0.1.0",
      flavor = "full",
      androidRelease = "16",
      sdkInt = 36,
      device = "Google Pixel 9",
      baseRepoUrl = "https://github.com/victorsamueli/NetPulse",
    )
    assertTrue(url.startsWith("https://github.com/victorsamueli/NetPulse/issues/new?"))
    assertTrue(url.contains("labels=enhancement"))
    assertTrue(url.contains("title=Add%20widget%20%26%20tile"))
    assertTrue(url.contains("NetPulse%200.1.0%20%28full%29"))
    assertTrue(url.contains("API%2036"))
    assertTrue(url.contains("Google%20Pixel%209"))
  }

  @Test
  fun buildsBugUrlWithDefaultTitleWhenBlank() {
    val url = FeedbackHelper.buildIssueUrl(
      category = FeedbackCategory.BUG,
      title = "   ",
      details = "",
      appVersion = "0.1.0",
      flavor = "offline",
      androidRelease = "15",
      sdkInt = 35,
      device = "Test Phone",
    )
    assertTrue(url.contains("labels=bug"))
    assertTrue(url.contains("title=Bug%20report"))
    assertTrue(url.contains("offline"))
  }
}
