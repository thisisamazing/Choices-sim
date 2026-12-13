package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.LifeAxis
import com.example.model.LifeBars
import com.example.ui.theme.ChoicesTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.launch

@Composable
fun axisAccentColor(axis: LifeAxis): Color {
  val ext = ChoicesTheme.extended
  return when (axis) {
    LifeAxis.HEALTH -> ext.healthColor
    LifeAxis.HAPPINESS -> ext.happinessColor
    LifeAxis.MONEY -> ext.moneyColor
    LifeAxis.FRIENDSHIPS -> ext.friendshipsColor
    LifeAxis.FAMILY -> ext.familyColor
    LifeAxis.CAREER_SCHOOL -> ext.careerColor
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeRadarCard(
  bars: LifeBars,
  lastDeltas: Map<LifeAxis, Int>,
  deltaSequenceId: Long,
  modifier: Modifier = Modifier,
) {
  val average = bars.average()
  val (lowestAxis, lowestValue) = bars.lowestBar()
  val lowestAxisLabel = stringResource(lowestAxis.labelRes)

  Surface(
    modifier = modifier.fillMaxWidth().testTag("radar_chart_card"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    tonalElevation = 3.dp,
    shadowElevation = 2.dp,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .border(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
            shape = MaterialTheme.shapes.large,
          )
          .padding(horizontal = 10.dp, vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      LifeRadarChart(
        bars = bars,
        lastDeltas = lastDeltas,
        deltaSequenceId = deltaSequenceId,
        modifier = Modifier.fillMaxWidth(),
      )

      Spacer(modifier = Modifier.height(4.dp))

      FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoGraph,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.radar_average_format, average),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.testTag("radar_average_text"),
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.TrendingDown,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = stringResource(R.string.radar_lowest_format, lowestAxisLabel, lowestValue),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSecondaryContainer,
              modifier = Modifier.testTag("radar_lowest_text"),
            )
          }
        }
      }

      val nonZeroDeltas =
        LifeAxis.entries.mapNotNull { axis ->
          val delta = lastDeltas[axis] ?: 0
          if (delta != 0) axis to delta else null
        }
      if (nonZeroDeltas.isNotEmpty()) {
        val ext = ChoicesTheme.extended
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.radar_last_changes_label),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(4.dp))
        FlowRow(
          modifier = Modifier.fillMaxWidth().testTag("radar_deltas_strip"),
          horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          nonZeroDeltas.forEach { (axis, delta) ->
            val isPositive = delta > 0
            val badgeBg =
              if (isPositive) ext.deltaPositiveContainer else ext.deltaNegativeContainer
            val badgeFg = if (isPositive) ext.deltaPositive else ext.deltaNegative
            val signText = if (isPositive) "+$delta%" else "$delta%"
            Surface(
              shape = RoundedCornerShape(50),
              color = badgeBg,
            ) {
              Text(
                text = "${stringResource(axis.labelRes)} $signText",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = badgeFg,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun LifeRadarChart(
  bars: LifeBars,
  lastDeltas: Map<LifeAxis, Int>,
  deltaSequenceId: Long,
  modifier: Modifier = Modifier,
) {
  val ext = ChoicesTheme.extended
  val axes = LifeAxis.entries

  // Smooth spring animation per axis whenever a bar value changes
  val animatedValues =
    axes.map { axis ->
      val animated by
        animateFloatAsState(
          targetValue = bars.valueOf(axis).toFloat(),
          animationSpec =
            spring(
              dampingRatio = Spring.DampingRatioMediumBouncy,
              stiffness = Spring.StiffnessLow,
            ),
          label = "radar_axis_${axis.name}",
        )
      axis to animated
    }

  // Delta floating animation state (remains visible on screen until the next round)
  val deltaAlpha = remember { Animatable(0f) }
  val deltaOffsetY = remember { Animatable(0f) }
  val deltaScale = remember { Animatable(0.75f) }

  LaunchedEffect(deltaSequenceId, lastDeltas) {
    if (deltaSequenceId > 0L && lastDeltas.isNotEmpty()) {
      deltaAlpha.snapTo(0.2f)
      deltaOffsetY.snapTo(8f)
      deltaScale.snapTo(0.72f)
      launch { deltaAlpha.animateTo(1f, tween(220)) }
      launch { deltaOffsetY.animateTo(-4f, spring(dampingRatio = 0.7f, stiffness = 320f)) }
      launch { deltaScale.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 380f)) }
    } else {
      deltaAlpha.snapTo(0f)
    }
  }

  val axisColors = axes.map { axisAccentColor(it) }

  BoxWithConstraints(
    modifier = modifier.height(220.dp).testTag("radar_chart_canvas"),
    contentAlignment = Alignment.Center,
  ) {
    val density = LocalDensity.current
    val widthPx = with(density) { maxWidth.toPx() }
    val heightPx = with(density) { maxHeight.toPx() }
    val center = Offset(widthPx / 2f, heightPx / 2f)
    val radius = (minOf(widthPx * 0.22f, heightPx * 0.275f)).coerceAtLeast(46f)
    val labelGapPx = with(density) { 8.dp.toPx() }

    Canvas(modifier = Modifier.fillMaxSize()) {
      val levels = 5
      for (level in 1..levels) {
        val levelRadius = radius * (level / levels.toFloat())
        val ringPath = Path()
        axes.forEachIndexed { index, _ ->
          val angleRad = (-90.0 + index * 60.0) * PI / 180.0
          val point =
            Offset(
              x = center.x + (levelRadius * cos(angleRad)).toFloat(),
              y = center.y + (levelRadius * sin(angleRad)).toFloat(),
            )
          if (index == 0) ringPath.moveTo(point.x, point.y) else ringPath.lineTo(point.x, point.y)
        }
        ringPath.close()

        if (level == levels) {
          drawPath(path = ringPath, color = ext.radarGrid.copy(alpha = 0.14f))
        }
        drawPath(
          path = ringPath,
          color = ext.radarGrid.copy(alpha = if (level == levels) 0.75f else 0.42f),
          style = Stroke(width = if (level == levels) 1.6.dp.toPx() else 1.dp.toPx()),
        )
      }

      // Radial spokes
      axes.forEachIndexed { index, _ ->
        val angleRad = (-90.0 + index * 60.0) * PI / 180.0
        val edge =
          Offset(
            x = center.x + (radius * cos(angleRad)).toFloat(),
            y = center.y + (radius * sin(angleRad)).toFloat(),
          )
        drawLine(
          color = ext.radarGrid.copy(alpha = 0.52f),
          start = center,
          end = edge,
          strokeWidth = 1.dp.toPx(),
        )
      }

      // Data polygon
      val dataPoints =
        animatedValues.mapIndexed { index, (_, value) ->
          val normalized = (value / 100f).coerceIn(0.03f, 1f)
          val angleRad = (-90.0 + index * 60.0) * PI / 180.0
          Offset(
            x = center.x + (radius * normalized * cos(angleRad)).toFloat(),
            y = center.y + (radius * normalized * sin(angleRad)).toFloat(),
          )
        }

      val dataPath =
        Path().apply {
          dataPoints.forEachIndexed { idx, pt ->
            if (idx == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
          }
          close()
        }

      drawPath(
        path = dataPath,
        brush =
          Brush.radialGradient(
            colors = listOf(ext.radarFillStart, ext.radarFillEnd),
            center = center,
            radius = radius,
          ),
      )

      drawPath(
        path = dataPath,
        color = ext.radarStroke,
        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
      )

      // Vertex dots
      dataPoints.forEachIndexed { index, pt ->
        val dotColor = axisColors[index]
        drawCircle(color = dotColor.copy(alpha = 0.25f), radius = 8.5.dp.toPx(), center = pt)
        drawCircle(color = dotColor, radius = 4.5.dp.toPx(), center = pt)
        drawCircle(color = Color.White, radius = 1.8.dp.toPx(), center = pt)
      }
    }

    // Perimeter labels + animated "+X" / "-X" delta pills positioned using exact measured sizes
    androidx.compose.ui.layout.Layout(
      modifier = Modifier.fillMaxSize(),
      content = {
        axes.forEachIndexed { index, axis ->
          val rawLabel = stringResource(axis.labelRes)
          val displayLabel =
            if (axis == LifeAxis.CAREER_SCHOOL) rawLabel.replace("/", "/\n") else rawLabel
          val value = bars.valueOf(axis)
          val delta = lastDeltas[axis] ?: 0
          val accent = axisColors[index]

          Column(
            horizontalAlignment =
              when (index) {
                0, 3 -> Alignment.CenterHorizontally
                1, 2 -> Alignment.Start
                else -> Alignment.End
              },
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              if (index == 4 || index == 5) {
                Text(
                  text = displayLabel,
                  style =
                    MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = TextAlign.End,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
              } else {
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(accent))
                Text(
                  text = displayLabel,
                  style =
                    MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp, lineHeight = 13.sp),
                  color = MaterialTheme.colorScheme.onSurface,
                  textAlign = if (index == 0 || index == 3) TextAlign.Center else TextAlign.Start,
                  maxLines = 2,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }

            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Text(
                text = "$value",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = accent,
              )

              if (delta != 0 && deltaAlpha.value > 0.02f) {
                val isPositive = delta > 0
                val badgeBg =
                  if (isPositive) ext.deltaPositiveContainer else ext.deltaNegativeContainer
                val badgeFg = if (isPositive) ext.deltaPositive else ext.deltaNegative
                val badgeText = if (isPositive) "+$delta" else "$delta"

                Box(
                  modifier =
                    Modifier.graphicsLayer {
                        alpha = deltaAlpha.value
                        translationY = deltaOffsetY.value
                        scaleX = deltaScale.value
                        scaleY = deltaScale.value
                      }
                      .clip(RoundedCornerShape(50))
                      .background(badgeBg)
                      .padding(horizontal = 6.dp, vertical = 1.dp)
                ) {
                  Text(
                    text = badgeText,
                    style =
                      MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = badgeFg,
                  )
                }
              }
            }
          }
        }
      },
    ) { measurables, constraints ->
      val childConstraints =
        constraints.copy(
          minWidth = 0,
          minHeight = 0,
          maxWidth = (constraints.maxWidth * 0.36f).roundToInt().coerceAtLeast(1),
        )
      val placeables = measurables.map { it.measure(childConstraints) }

      layout(constraints.maxWidth, constraints.maxHeight) {
        placeables.forEachIndexed { index, placeable ->
          val angleRad = (-90.0 + index * 60.0) * PI / 180.0
          val vertexX = center.x + (radius * cos(angleRad)).toFloat()
          val vertexY = center.y + (radius * sin(angleRad)).toFloat()

          val rawX =
            when (index) {
              0, 3 -> vertexX - placeable.width / 2f
              1, 2 -> vertexX + labelGapPx
              else -> vertexX - placeable.width - labelGapPx
            }
          val rawY =
            when (index) {
              0 -> vertexY - placeable.height - labelGapPx
              3 -> vertexY + labelGapPx
              else -> vertexY - placeable.height / 2f
            }

          val maxX = (constraints.maxWidth - placeable.width).coerceAtLeast(0)
          val maxY = (constraints.maxHeight - placeable.height).coerceAtLeast(0)
          val x = rawX.roundToInt().coerceIn(0, maxX)
          val y = rawY.roundToInt().coerceIn(0, maxY)
          placeable.placeRelative(x, y)
        }
      }
    }
  }
}
