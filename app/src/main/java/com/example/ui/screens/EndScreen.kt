package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MockGameRepository
import com.example.model.GameState
import com.example.ui.components.LifeRadarCard
import com.example.ui.components.mouseWheelScroll

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EndScreen(
  state: GameState,
  onRestart: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler { onRestart() }
  val endingProfile = MockGameRepository.evaluateEndingProfile(state)
  val futureOutlooks = MockGameRepository.buildFutureOutlooks(state)
  val epilogueSnapshots = MockGameRepository.buildTimeTravelEpilogue(state)
  val yearLabel =
    when (state.year) {
      "A" -> "Α'"
      "B" -> "Β'"
      else -> "Γ'"
    }

  val scrollState = rememberScrollState()
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .mouseWheelScroll(scrollState)
        .verticalScroll(scrollState)
        .padding(horizontal = 20.dp, vertical = 18.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      // Ending Profile Title Banner (Section 10)
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(20.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          Box(
            modifier =
              Modifier.size(56.dp)
                .clip(CircleShape)
                .background(
                  Brush.linearGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f),
                      )
                  )
                ),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(30.dp),
            )
          }

          Spacer(modifier = Modifier.height(12.dp))

          Text(
            text = endingProfile.title,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("end_profile_title"),
          )

          Spacer(modifier = Modifier.height(6.dp))

          Text(
            text = endingProfile.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
          )

          Spacer(modifier = Modifier.height(10.dp))

          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          ) {
            Text(
              text = stringResource(R.string.header_time_format, yearLabel, state.chapter, state.week),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            )
          }
        }
      }

      // Final Radar Chart
      LifeRadarCard(
        bars = state.bars,
        lastDeltas = state.lastDeltas,
        deltaSequenceId = state.deltaSequenceId,
      )

      // 3 Ranked Future Outlooks sorted descending by probability %
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("end_future_outlooks_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 2.dp,
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.AutoGraph,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.end_future_outlooks_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }

          futureOutlooks.forEach { outlook ->
            Surface(
              modifier = Modifier.fillMaxWidth().testTag("future_outlook_${outlook.rank}"),
              shape = RoundedCornerShape(14.dp),
              color =
                if (outlook.rank == 1) {
                  MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                } else {
                  MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                },
            ) {
              Column(
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "#${outlook.rank} · ${outlook.title}",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                  )
                  Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary,
                  ) {
                    Text(
                      text = "${outlook.probabilityPercent}%",
                      style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                      color = MaterialTheme.colorScheme.onPrimary,
                      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                  }
                }
                LinearProgressIndicator(
                  progress = { outlook.probabilityPercent / 100f },
                  modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(50)),
                )
                Text(
                  text = outlook.summary,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }

      // Section 9 Epilogue: "Το ταξίδι στο χρόνο" (18, 25, 30, 35)
      Surface(
        modifier = Modifier.fillMaxWidth().testTag("end_epilogue_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      ) {
        Column(
          modifier = Modifier.fillMaxWidth().padding(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = stringResource(R.string.end_epilogue_title),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
          )
          epilogueSnapshots.forEach { snapshot ->
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = snapshot.ageLabel,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = snapshot.summary,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }

      // Active Habits Summary from In-Memory GameState
      if (state.habits.isNotEmpty()) {
        Surface(
          modifier = Modifier.fillMaxWidth(),
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.end_habits_title),
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onSurface,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              state.habits.values.forEach { habit ->
                Surface(
                  shape = RoundedCornerShape(50),
                  color =
                    if (habit.active) {
                      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.75f)
                    } else {
                      MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.68f)
                    },
                ) {
                  val suffix = if (habit.active) " (Ρουτίνα)" else ""
                  Text(
                    text = "${habit.name} · ${habit.count}/${habit.threshold}$suffix",
                    style = MaterialTheme.typography.labelMedium,
                    color =
                      if (habit.active) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                      } else {
                        MaterialTheme.colorScheme.onTertiaryContainer
                      },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                  )
                }
              }
            }
          }
        }
      }

      // Restart Simulation Button
      Button(
        onClick = onRestart,
        modifier =
          Modifier.fillMaxWidth().height(56.dp).testTag("restart_simulation_button"),
        shape = RoundedCornerShape(18.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Replay,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = stringResource(R.string.end_restart_button),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          )
        }
      }

      Spacer(modifier = Modifier.height(12.dp))
    }
  }
}
