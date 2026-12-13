package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Paid
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.EngineConfig
import com.example.model.ChoiceOption
import com.example.model.GameState
import com.example.model.RiskSeverity
import com.example.ui.components.LifeRadarCard
import com.example.ui.components.mouseWheelScroll
import com.example.ui.theme.ChoicesTheme

@Composable
fun GameScreen(
  state: GameState,
  onSelectChoice: (String) -> Unit,
  onSubmitSelection: () -> Unit,
  onUndo: () -> Unit,
  onCustomInputChange: (String) -> Unit,
  onSubmitCustomChoice: () -> Unit,
  onFinishEarly: () -> Unit,
  onToggleDebugPanel: () -> Unit,
  onDismissSafetyAlert: () -> Unit,
  onSkipLoading: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val scrollState = rememberScrollState()
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .mouseWheelScroll(scrollState)
        .verticalScroll(scrollState)
        .padding(horizontal = 14.dp, vertical = 8.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(
      modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Compact School Year / Chapter / Week Header + Hidden-by-default Debug Toggle
      TimeHeaderBar(
        year = state.year,
        chapter = state.chapter,
        week = state.week,
        turnCount = state.turnCount,
        maxTurns = state.maxTurns,
        isDebugActive = state.isDebugPanelVisible,
        onToggleDebug = onToggleDebugPanel,
        onFinishEarly = onFinishEarly,
      )

      // Small Debug Panel (Hidden by Default)
      AnimatedVisibility(visible = state.isDebugPanelVisible) {
        DebugUsagePanel(state = state)
      }

      // Top: 6-Axis Radar Chart + Average & Lowest Bar summary
      LifeRadarCard(
        bars = state.bars,
        lastDeltas = state.lastDeltas,
        deltaSequenceId = state.deltaSequenceId,
      )

      if (!state.activeSafetyAlert.isNullOrBlank()) {
        SafetySupportPanel(
          message = state.activeSafetyAlert,
          onContinueSafely = onDismissSafetyAlert,
        )
      } else if (state.isSceneLoading) {
        SceneLoadingCard(
          week = state.week,
          chapter = state.chapter,
          onSkipLoading = onSkipLoading,
        )
      } else {
        // Middle: Scene Text Panel (Section 12: never displays technical error messages)
        SceneNarrativePanel(
          tag = state.currentScene.tag,
          title = state.currentScene.title,
          narrative = state.currentScene.text,
          isLoading = state.isSceneLoading,
          lastActionNote = state.lastActionNote,
        )

        // Bottom: 4 Large Choice Cards (tap to select, press Υποβολή to confirm)
        Text(
          text = stringResource(R.string.choices_section_title),
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(start = 4.dp),
        )

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          state.currentScene.choices.forEachIndexed { index, choice ->
            ChoiceActionButton(
              choice = choice,
              index = index,
              isSelected = (choice.id == state.selectedChoiceId),
              enabled = !state.isSceneLoading,
              onClick = { onSelectChoice(choice.id) },
              modifier = Modifier.testTag("choice_button_${index + 1}"),
            )
          }
        }

        if (state.currentScene.freeTextEnabled) {
          FreeTextChoiceBar(
            value = state.customInputText,
            enabled = !state.isSceneLoading,
            onValueChange = onCustomInputChange,
            onSubmit = onSubmitCustomChoice,
          )
        }

        // Action Bar: Undo + Submit ("Υποβολή")
        val canSubmit =
          !state.isSceneLoading &&
            (state.selectedChoiceId != null || state.customInputText.isNotBlank())
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          FilledTonalButton(
            onClick = onUndo,
            enabled = state.canUndo && !state.isSceneLoading,
            modifier =
              Modifier.weight(1f)
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("undo_turn_button"),
            shape = RoundedCornerShape(16.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.action_undo),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
              )
            }
          }

          Button(
            onClick = onSubmitSelection,
            enabled = canSubmit,
            modifier =
              Modifier.weight(1.3f)
                .height(52.dp)
                .minimumInteractiveComponentSize()
                .testTag("submit_choice_button"),
            shape = RoundedCornerShape(16.dp),
            colors =
              ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
              ),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = stringResource(R.string.action_submit),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
              )
            }
          }
        }

        Text(
          text = stringResource(R.string.risk_disclaimer),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
          textAlign = TextAlign.Center,
          modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        )
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TimeHeaderBar(
  year: String,
  chapter: Int,
  week: Int,
  turnCount: Int,
  maxTurns: Int,
  isDebugActive: Boolean,
  onToggleDebug: () -> Unit,
  onFinishEarly: () -> Unit,
) {
  val yearLabel =
    when (year) {
      "A" -> "Α'"
      "B" -> "Β'"
      else -> "Γ'"
    }

  Row(
    modifier = Modifier.fillMaxWidth().testTag("game_time_header"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Surface(
      shape = RoundedCornerShape(50),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
      border =
        BorderStroke(
          1.dp,
          if (isDebugActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
      tonalElevation = 2.dp,
      modifier =
        Modifier.weight(1f, fill = false)
          .clip(RoundedCornerShape(50))
          .combinedClickable(
            onClick = {},
            onLongClick = onToggleDebug,
          )
          .testTag("debug_panel_toggle"),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.CalendarMonth,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = stringResource(R.string.header_time_format, yearLabel, chapter, week),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
      ) {
        Text(
          text = stringResource(R.string.header_turn_format, turnCount, maxTurns),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onPrimaryContainer,
          modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        )
      }

      Surface(
        shape = RoundedCornerShape(50),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.85f),
        modifier =
          Modifier.minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onFinishEarly)
            .testTag("finish_early_button"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Flag,
            contentDescription = stringResource(R.string.action_finish_now_desc),
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = stringResource(R.string.action_finish_now),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
    }
  }
}

@Composable
private fun DebugUsagePanel(state: GameState) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("debug_usage_panel"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = stringResource(R.string.debug_panel_title),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text =
          stringResource(
            R.string.debug_calls_format,
            state.apiCallsUsed,
            state.maxCallsPerSession,
          ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.testTag("debug_calls_counter"),
      )
      Text(
        text = stringResource(R.string.debug_model_format, EngineConfig.model_name),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text =
          stringResource(
            R.string.debug_branch_format,
            state.branch ?: "null",
            state.day,
            state.chapter,
          ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = stringResource(R.string.debug_status_format, state.lastEndpointStatus),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text =
          stringResource(
            R.string.debug_last_error_format,
            state.lastError ?: stringResource(R.string.debug_no_error),
          ),
        style = MaterialTheme.typography.bodySmall,
        color =
          if (state.lastError != null) {
            MaterialTheme.colorScheme.error
          } else {
            MaterialTheme.colorScheme.onSurfaceVariant
          },
        modifier = Modifier.testTag("debug_last_error"),
      )
    }
  }
}

@Composable
private fun SceneLoadingCard(
  week: Int,
  chapter: Int,
  onSkipLoading: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("scene_loading_card"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
    tonalElevation = 3.dp,
    shadowElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 18.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      CircularProgressIndicator(
        modifier = Modifier.size(32.dp),
        strokeWidth = 3.dp,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = stringResource(R.string.scene_loading_label),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        textAlign = TextAlign.Center,
      )
      Text(
        text = stringResource(R.string.scene_loading_subtitle, week),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
      )
      LinearProgressIndicator(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
      )
      Text(
        text = "Κεφ. $chapter · ${stringResource(R.string.choices_loading_label)}",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
      )
      OutlinedButton(
        onClick = onSkipLoading,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("skip_loading_button"),
        shape = RoundedCornerShape(14.dp),
      ) {
        Text(
          text = stringResource(R.string.scene_loading_skip_button),
          style = MaterialTheme.typography.labelLarge,
        )
      }
    }
  }
}

@Composable
private fun SafetySupportPanel(
  message: String,
  onContinueSafely: () -> Unit,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("safety_support_panel"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
    tonalElevation = 2.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Favorite,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.tertiary,
        )
        Text(
          text = stringResource(R.string.safety_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }
      Text(
        text = message,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
      )
      Text(
        text = stringResource(R.string.safety_helpline_note),
        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
        color = MaterialTheme.colorScheme.onTertiaryContainer,
      )
      Button(
        onClick = onContinueSafely,
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(text = stringResource(R.string.safety_continue_button))
      }
    }
  }
}

@Composable
private fun SceneNarrativePanel(
  tag: String,
  title: String,
  narrative: String,
  isLoading: Boolean,
  lastActionNote: String?,
) {
  Surface(
    modifier = Modifier.fillMaxWidth().testTag("scene_text_panel"),
    shape = MaterialTheme.shapes.large,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    tonalElevation = 2.dp,
    shadowElevation = 2.dp,
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.weight(1f),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.size(width = 4.dp, height = 20.dp)
                .clip(RoundedCornerShape(50))
                .background(
                  Brush.verticalGradient(
                    colors =
                      listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.secondary,
                      )
                  )
                )
          )
          Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
        ) {
          Text(
            text = tag,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }

      if (isLoading) {
        Spacer(modifier = Modifier.height(10.dp))
        LinearProgressIndicator(
          modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50)),
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.scene_loading_label),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.primary,
        )
      }

      Spacer(modifier = Modifier.height(10.dp))

      Text(
        text = narrative,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
      )

      if (!lastActionNote.isNullOrBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        AnimatedContent(
          targetState = lastActionNote,
          transitionSpec = { fadeIn() togetherWith fadeOut() },
          label = "action_note_transition",
        ) { note ->
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
          ) {
            Text(
              text = note,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ChoiceActionButton(
  choice: ChoiceOption,
  index: Int,
  isSelected: Boolean,
  enabled: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val ext = ChoicesTheme.extended
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed && enabled) 0.975f else 1f,
      animationSpec = spring(dampingRatio = 0.68f, stiffness = 460f),
      label = "choice_press_scale",
    )

  val (riskBg, riskFg) =
    when (choice.severity) {
      RiskSeverity.LOW -> ext.riskLowContainer to ext.riskLow
      RiskSeverity.MEDIUM -> ext.riskMediumContainer to ext.riskMedium
      RiskSeverity.HIGH -> ext.riskHighContainer to ext.riskHigh
    }

  val categoryIcon: ImageVector =
    when (choice.category) {
      "Σπουδές" -> Icons.AutoMirrored.Rounded.MenuBook
      "Κοινωνικά", "Φιλία" -> Icons.Rounded.Groups
      "Οικονομικά" -> Icons.Rounded.Paid
      "Υγεία" -> Icons.Rounded.HealthAndSafety
      "Οικογένεια" -> Icons.Rounded.Home
      else -> Icons.Rounded.Psychology
    }

  val cardBg =
    if (isSelected) {
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.68f)
    } else {
      ext.cardOptionColors[index % ext.cardOptionColors.size]
    }
  val accentColor: Color =
    when (index % 3) {
      0 -> MaterialTheme.colorScheme.primary
      1 -> MaterialTheme.colorScheme.secondary
      else -> MaterialTheme.colorScheme.tertiary
    }
  val borderStroke =
    if (isSelected) {
      BorderStroke(2.4.dp, MaterialTheme.colorScheme.primary)
    } else {
      BorderStroke(1.dp, accentColor.copy(alpha = 0.25f))
    }

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
          alpha = if (enabled) 1f else 0.58f
        }
        .clip(MaterialTheme.shapes.medium)
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(color = accentColor),
          onClick = onClick,
        ),
    shape = MaterialTheme.shapes.medium,
    color = cardBg,
    border = borderStroke,
    tonalElevation = if (isSelected) 5.dp else 2.dp,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = choice.label,
          style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.weight(1f),
        )
        if (isSelected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp).size(22.dp),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Surface(
          shape = RoundedCornerShape(50),
          color = accentColor.copy(alpha = 0.14f),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = categoryIcon,
              contentDescription = null,
              tint = accentColor,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = choice.category,
              style = MaterialTheme.typography.labelMedium,
              color = accentColor,
            )
          }
        }

        Surface(
          shape = RoundedCornerShape(50),
          color = riskBg,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = riskFg,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text =
                stringResource(
                  R.string.risk_format,
                  choice.riskPercent,
                  choice.severity.label,
                  choice.risk.severityScore,
                ),
              style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
              color = riskFg,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun FreeTextChoiceBar(
  value: String,
  enabled: Boolean,
  onValueChange: (String) -> Unit,
  onSubmit: () -> Unit,
) {
  val keyboardController = LocalSoftwareKeyboardController.current
  val submitAction = {
    if (enabled && value.isNotBlank()) {
      keyboardController?.hide()
      onSubmit()
    }
  }

  Column(
    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
    verticalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    Text(
      text = stringResource(R.string.custom_input_title),
      style = MaterialTheme.typography.labelMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.padding(start = 4.dp),
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        enabled = enabled,
        modifier = Modifier.weight(1f).testTag("custom_choice_input"),
        placeholder = {
          Text(
            text = stringResource(R.string.custom_input_placeholder),
            style = MaterialTheme.typography.bodyMedium,
          )
        },
        maxLines = 3,
        shape = RoundedCornerShape(22.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
        keyboardActions =
          KeyboardActions(
            onSend = { submitAction() },
            onDone = { submitAction() },
          ),
        colors =
          OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
          ),
      )

      FilledIconButton(
        onClick = submitAction,
        enabled = enabled && value.isNotBlank(),
        modifier = Modifier.size(52.dp).testTag("custom_choice_send_button"),
        shape = CircleShape,
        colors =
          IconButtonDefaults.filledIconButtonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.Send,
          contentDescription = stringResource(R.string.custom_input_send_desc),
        )
      }
    }
  }
}
