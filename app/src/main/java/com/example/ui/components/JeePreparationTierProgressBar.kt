package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.data.model.MasteryReadinessTier

// Backward compatibility wrapper
@Composable
fun JeePreparationTierProgressBar(
  currentScore: Int,
  readinessTier: MasteryReadinessTier,
  completedMilestones: Int,
  totalMilestones: Int,
  modifier: Modifier = Modifier
) {
  MasteryTierProgressBar(
    currentScore = currentScore,
    readinessTier = readinessTier,
    totalMasteredNodes = completedMilestones / 4,
    totalNodes = (totalMilestones / 4).coerceAtLeast(1),
    modifier = modifier
  )
}
