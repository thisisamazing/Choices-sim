package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.model.AppScreen
import com.example.ui.components.AnimatedAmbientBackdrop
import com.example.ui.screens.EndScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.IntroScreen
import com.example.ui.theme.ChoicesSimTheme
import com.example.viewmodel.GameViewModel

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    // Configure Firebase App Check with launch intent before UI or ViewModels.
    configureAppCheck(this, intent)

    enableEdgeToEdge()
    setContent {
      ChoicesSimTheme {
        ChoicesSimApp()
      }
    }
  }
}

@Composable
fun ChoicesSimApp() {
  val context = LocalContext.current
  val gameViewModel: GameViewModel =
    viewModel(factory = GameViewModel.provideFactory(context.applicationContext))
  val state by gameViewModel.gameState.collectAsStateWithLifecycle()

  AnimatedAmbientBackdrop {
    Scaffold(
      modifier = Modifier.fillMaxSize(),
      containerColor = Color.Transparent,
      contentWindowInsets = WindowInsets.safeDrawing,
    ) { innerPadding ->
      AnimatedContent(
        targetState = state.screen,
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        transitionSpec = {
          (fadeIn(animationSpec = tween(280)) +
            scaleIn(initialScale = 0.97f, animationSpec = tween(280))) togetherWith
            fadeOut(animationSpec = tween(200))
        },
        label = "screen_transition",
      ) { screen ->
        when (screen) {
          AppScreen.INTRO ->
            IntroScreen(
              introStep = state.introStep,
              questions = state.introQuestions,
              onSelectOption = gameViewModel::selectIntroOption,
              onPreviousQuestion = gameViewModel::goToPreviousIntroQuestion,
            )

          AppScreen.GAME ->
            GameScreen(
              state = state,
              onSelectChoice = gameViewModel::selectSceneChoice,
              onSubmitSelection = gameViewModel::submitCurrentChoice,
              onUndo = gameViewModel::undoLastTurn,
              onCustomInputChange = gameViewModel::updateCustomInput,
              onSubmitCustomChoice = gameViewModel::submitCustomChoice,
              onFinishEarly = gameViewModel::finishGameEarly,
              onToggleDebugPanel = gameViewModel::toggleDebugPanel,
              onDismissSafetyAlert = gameViewModel::dismissSafetyAlertAndContinue,
              onSkipLoading = gameViewModel::skipLoadingUseFallback,
            )

          AppScreen.END ->
            EndScreen(
              state = state,
              onRestart = gameViewModel::restartSimulation,
            )
        }
      }
    }
  }
}
