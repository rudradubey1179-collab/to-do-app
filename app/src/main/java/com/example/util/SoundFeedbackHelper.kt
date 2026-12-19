package com.example.util

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * SoundFeedbackHelper - all touch sounds disabled.
 * Haptic feedback is preserved exclusively on the dialer.
 */
class SoundFeedbackHelper(private val context: Context) {

  /**
   * Sound disabled on touch.
   */
  fun playRatchetTick() {
    // Disabled: zero sound on touch
  }

  /**
   * Sound disabled on touch.
   */
  fun playSnapSettlement() {
    // Disabled: zero sound on touch
  }

  fun release() {
    // No-op
  }
}

@Composable
fun rememberSoundFeedbackHelper(): SoundFeedbackHelper {
  val context = LocalContext.current
  return remember(context) { SoundFeedbackHelper(context.applicationContext) }
}
