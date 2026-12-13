package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush

@Composable
fun AnimatedAmbientBackdrop(
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val transition = rememberInfiniteTransition(label = "ambient_backdrop")
  val drift by
    transition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 9000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "ambient_drift",
    )

  val bg = MaterialTheme.colorScheme.background
  val primaryGlow = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f)
  val secondaryGlow = MaterialTheme.colorScheme.secondary.copy(alpha = 0.09f)
  val tertiaryGlow = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.08f)

  Box(
    modifier =
      modifier.fillMaxSize().drawBehind {
        drawRect(color = bg)
        if (size.minDimension <= 0f) return@drawBehind

        val orb1Radius = (size.minDimension * 0.72f).coerceAtLeast(1f)
        val orb1Center =
          Offset(
            x = size.width * (0.18f + 0.12f * drift),
            y = size.height * (0.12f + 0.05f * drift),
          )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(primaryGlow, primaryGlow.copy(alpha = 0f)),
              center = orb1Center,
              radius = orb1Radius,
            ),
          center = orb1Center,
          radius = orb1Radius,
        )

        val orb2Radius = (size.minDimension * 0.65f).coerceAtLeast(1f)
        val orb2Center =
          Offset(
            x = size.width * (0.88f - 0.14f * drift),
            y = size.height * (0.42f + 0.08f * drift),
          )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(secondaryGlow, secondaryGlow.copy(alpha = 0f)),
              center = orb2Center,
              radius = orb2Radius,
            ),
          center = orb2Center,
          radius = orb2Radius,
        )

        val orb3Radius = (size.minDimension * 0.68f).coerceAtLeast(1f)
        val orb3Center =
          Offset(
            x = size.width * (0.3f + 0.16f * drift),
            y = size.height * (0.86f - 0.06f * drift),
          )
        drawCircle(
          brush =
            Brush.radialGradient(
              colors = listOf(tertiaryGlow, tertiaryGlow.copy(alpha = 0f)),
              center = orb3Center,
              radius = orb3Radius,
            ),
          center = orb3Center,
          radius = orb3Radius,
        )
      }
  ) {
    content()
  }
}
