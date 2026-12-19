package com.example.util

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Universal tactile haptic feedback utility providing low-latency physical clicks,
 * dial ticks, and confirmation pulses via both Android Vibrator and Compose HapticFeedback.
 */
class HapticFeedbackHelper(
  private val context: Context,
  private val composeHaptic: HapticFeedback? = null
) {
  private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
    val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
    manager?.defaultVibrator
  } else {
    @Suppress("DEPRECATION")
    context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
  }

  /**
   * Ultra-light micro-tick for mechanical dial/bezel graduation marks during rotation.
   * Kept on the dialer with silent hardware vibration (no speaker sound).
   */
  fun tick() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
      } else {
        @Suppress("DEPRECATION")
        vibrator?.vibrate(6L)
      }
    } catch (_: Exception) {}
  }

  /**
   * General touch click: disabled to ensure silent touches across the app.
   */
  fun click() {
    // Disabled on generic touch
  }

  /**
   * Firm heavy click preserved for dialer spring snap settlement.
   */
  fun heavyClick() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK))
      } else {
        @Suppress("DEPRECATION")
        vibrator?.vibrate(18L)
      }
    } catch (_: Exception) {}
  }

  /**
   * Celebratory double tick: disabled on touch.
   */
  fun doubleClick() {
    // Disabled on touch
  }
}

@Composable
fun rememberHapticFeedbackHelper(): HapticFeedbackHelper {
  val context = LocalContext.current
  val composeHaptic = LocalHapticFeedback.current
  return remember(context, composeHaptic) {
    HapticFeedbackHelper(context.applicationContext, composeHaptic)
  }
}
