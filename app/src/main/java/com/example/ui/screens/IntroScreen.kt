package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.IntroOption
import com.example.model.IntroQuestion
import com.example.ui.components.mouseWheelScroll
import com.example.ui.theme.ChoicesTheme

@Composable
fun IntroScreen(
  introStep: Int,
  questions: List<IntroQuestion>,
  onSelectOption: (IntroOption) -> Unit,
  onPreviousQuestion: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (questions.isEmpty()) return
  val currentQuestion = questions[introStep.coerceIn(0, questions.lastIndex)]
  val totalSteps = questions.size

  BackHandler(enabled = introStep > 0) { onPreviousQuestion() }

  val progressTarget = (introStep + 1).toFloat() / totalSteps.toFloat()
  val animatedProgress by
    animateFloatAsState(
      targetValue = progressTarget,
      animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
      label = "intro_progress",
    )

  val scrollState = rememberScrollState()
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .mouseWheelScroll(scrollState)
        .verticalScroll(scrollState)
        .padding(horizontal = 16.dp, vertical = 10.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
      // Top Progress Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        AnimatedVisibility(visible = introStep > 0) {
          IconButton(
            onClick = onPreviousQuestion,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("intro_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.intro_back_desc),
              tint = MaterialTheme.colorScheme.onSurface,
            )
          }
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = stringResource(R.string.intro_badge),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(R.string.intro_progress_format, introStep + 1, totalSteps),
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.testTag("intro_progress_label"),
            )
          }
          Spacer(modifier = Modifier.height(8.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .testTag("intro_progress_bar")
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(animatedProgress)
                  .height(10.dp)
                  .clip(RoundedCornerShape(50))
                  .background(
                    Brush.horizontalGradient(
                      colors =
                        listOf(
                          MaterialTheme.colorScheme.primary,
                          MaterialTheme.colorScheme.secondary,
                        )
                    )
                  )
            )
          }
        }
      }

      Spacer(modifier = Modifier.height(12.dp))

      // Animated Question + Options Transition
      AnimatedContent(
        targetState = currentQuestion,
        transitionSpec = {
          val forward = targetState.id >= initialState.id
          if (forward) {
            (slideInHorizontally(animationSpec = spring(stiffness = 380f)) { it / 3 } +
              fadeIn()) togetherWith
              (slideOutHorizontally { -it / 4 } + fadeOut())
          } else {
            (slideInHorizontally(animationSpec = spring(stiffness = 380f)) { -it / 3 } +
              fadeIn()) togetherWith
              (slideOutHorizontally { it / 4 } + fadeOut())
          }
        },
        label = "intro_question_transition",
      ) { question ->
        Column(modifier = Modifier.fillMaxWidth()) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(14.dp),
              )
              Text(
                text = stringResource(R.string.intro_step_format, question.id),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
              )
            }
          }

          Spacer(modifier = Modifier.height(8.dp))

          Text(
            text = question.title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.testTag("intro_question_title"),
          )

          Spacer(modifier = Modifier.height(3.dp))

          Text(
            text = question.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )

          Spacer(modifier = Modifier.height(12.dp))

          val primaryOptions = question.options.filter { !it.isUnsure }
          val unsureOption = question.options.firstOrNull { it.isUnsure }
          val optionIcons =
            listOf(
              Icons.Rounded.Explore,
              Icons.Rounded.Bolt,
              Icons.Rounded.Favorite,
              Icons.Rounded.Lightbulb,
            )
          val accentColors =
            listOf(
              MaterialTheme.colorScheme.primary,
              MaterialTheme.colorScheme.secondary,
              MaterialTheme.colorScheme.tertiary,
              ChoicesTheme.extended.happinessColor,
            )

          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            primaryOptions.forEachIndexed { index, option ->
              IntroOptionCard(
                option = option,
                containerColor =
                  ChoicesTheme.extended.cardOptionColors[
                    index % ChoicesTheme.extended.cardOptionColors.size],
                accentColor = accentColors[index % accentColors.size],
                icon = optionIcons[index % optionIcons.size],
                onClick = { onSelectOption(option) },
                modifier = Modifier.testTag("intro_option_${index + 1}"),
              )
            }

            if (unsureOption != null) {
              IntroUnsureCard(
                option = unsureOption,
                onClick = { onSelectOption(unsureOption) },
                modifier = Modifier.testTag("intro_option_unsure"),
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

@Composable
private fun IntroOptionCard(
  option: IntroOption,
  containerColor: Color,
  accentColor: Color,
  icon: ImageVector,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.975f else 1f,
      animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
      label = "option_press_scale",
    )

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(MaterialTheme.shapes.medium)
        .clickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(color = accentColor),
          onClick = onClick,
        ),
    shape = MaterialTheme.shapes.medium,
    color = containerColor,
    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
    tonalElevation = 1.dp,
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(36.dp).clip(CircleShape).background(accentColor.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accentColor,
          modifier = Modifier.size(19.dp),
        )
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = option.label,
          style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = option.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
private fun IntroUnsureCard(
  option: IntroOption,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scale by
    animateFloatAsState(
      targetValue = if (isPressed) 0.98f else 1f,
      animationSpec = spring(dampingRatio = 0.68f, stiffness = 450f),
      label = "unsure_press_scale",
    )

  Surface(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .graphicsLayer {
          scaleX = scale
          scaleY = scale
        }
        .clip(MaterialTheme.shapes.medium)
        .clickable(
          interactionSource = interactionSource,
          indication = androidx.compose.material3.ripple(),
          onClick = onClick,
        ),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(18.dp),
        )
      }
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = option.label,
          style = MaterialTheme.typography.titleSmall,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text = option.subtitle,
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}
