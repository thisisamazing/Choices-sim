package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.FirebaseAiEngineGateway
import com.example.ai.GameEngineGateway
import com.example.data.MockGameRepository
import com.example.model.AppScreen
import com.example.model.ChoiceOption
import com.example.model.GameState
import com.example.model.Habit
import com.example.model.IntroOption
import com.example.model.LifeAxis
import com.example.model.LifeBars
import com.example.model.StorySeed
import kotlin.coroutines.cancellation.CancellationException
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class GameViewModel(
  private val engineGateway: GameEngineGateway,
) : ViewModel() {

  private val _gameState = MutableStateFlow(MockGameRepository.createInitialGameState())
  val gameState: StateFlow<GameState> = _gameState.asStateFlow()

  private var activeEngineJob: Job? = null
  private val undoStack = ArrayDeque<GameState>()

  private fun pushUndoSnapshot(snapshot: GameState) {
    if (undoStack.size >= 25) {
      undoStack.removeFirst()
    }
    undoStack.addLast(
      snapshot.copy(
        isSceneLoading = false,
        selectedChoiceId = null,
        customInputText = "",
      )
    )
  }

  fun selectIntroOption(option: IntroOption) {
    var shouldFetchFirstScene = false
    _gameState.update { state ->
      val currentQuestion = state.introQuestions.getOrNull(state.introStep) ?: return@update state
      val answerString = option.label.trim().ifEmpty { "Δεν είμαι σίγουρη" }
      val updatedAnswers =
        state.player.introAnswers.toMutableMap().apply {
          put(currentQuestion.id, answerString)
        }
      val orderedAnswers = (1..5).map { qId -> updatedAnswers[qId] ?: "" }
      val updatedTraits =
        if (!option.traitTag.isNullOrBlank()) {
          (state.player.traits + option.traitTag).distinct()
        } else {
          state.player.traits
        }

      val baseProfile = state.player
      val updatedProfile =
        baseProfile.copy(
          goal = if (currentQuestion.id == 3) answerString else baseProfile.goal,
          goalUnsure = if (currentQuestion.id == 3) option.isUnsure else baseProfile.goalUnsure,
          interest = if (currentQuestion.id == 1) answerString else baseProfile.interest,
          decisionInfluence =
            if (currentQuestion.id == 2) answerString else baseProfile.decisionInfluence,
          priority = if (currentQuestion.id == 3) answerString else baseProfile.priority,
          futureFear = if (currentQuestion.id == 4) answerString else baseProfile.futureFear,
          freeTime = if (currentQuestion.id == 5) answerString else baseProfile.freeTime,
          answers = orderedAnswers,
          introAnswers = updatedAnswers,
          traits = updatedTraits,
        )

      // Section 6: up to +/-5 bar adjustments from intro answers
      val clampedIntroDelta =
        option.barAdjustment.mapValues { (_, v) -> v.coerceIn(-5, 5) }
      val updatedBars = state.bars.withDeltas(clampedIntroDelta)

      val nextStep = state.introStep + 1
      val isFinishedIntro = nextStep >= state.introQuestions.size
      shouldFetchFirstScene = isFinishedIntro
      val needsSupport = state.pendingAdultSupportScene || option.concerning

      state.copy(
        screen = if (isFinishedIntro) AppScreen.GAME else AppScreen.INTRO,
        introStep = if (isFinishedIntro) state.introStep else nextStep,
        bars = updatedBars,
        pendingAdultSupportScene = needsSupport,
        isSceneLoading = if (isFinishedIntro) true else state.isSceneLoading,
        playerProfile = updatedProfile,
        player = updatedProfile,
        profile = updatedProfile,
      )
    }

    if (shouldFetchFirstScene) {
      loadSceneFromEngine()
    }
  }

  fun goToPreviousIntroQuestion() {
    _gameState.update { state ->
      if (state.introStep > 0) state.copy(introStep = state.introStep - 1) else state
    }
  }

  fun toggleDebugPanel() {
    _gameState.update { it.copy(isDebugPanelVisible = !it.isDebugPanelVisible) }
  }

  fun dismissSafetyAlertAndContinue() {
    _gameState.update { it.copy(activeSafetyAlert = null, pendingAdultSupportScene = true) }
    loadSceneFromEngine()
  }

  fun skipLoadingUseFallback() {
    activeEngineJob?.cancel()
    _gameState.update { state ->
      if (!state.isSceneLoading) return@update state
      val fallback =
        if (state.pendingAdultSupportScene) {
          MockGameRepository.getAdultSupportScene(state.year, state.chapter, state.week)
        } else {
          MockGameRepository.getFallbackSceneForWeek(
            year = state.year,
            chapter = state.chapter,
            week = state.week,
            sceneInWeek = state.sceneInWeek,
            usedSceneIds = state.recentSceneIds.toSet(),
          )
        }
      state.copy(
        currentScene = fallback,
        selectedChoiceId = null,
        isSceneLoading = false,
        pendingAdultSupportScene = false,
        lastEndpointStatus = "/api/scene · Γρήγορη συνέχεια (Fallback εβδ. ${state.week})",
      )
    }
  }

  fun selectSceneChoice(choiceId: String) {
    _gameState.update { state ->
      if (state.isSceneLoading || state.activeSafetyAlert != null) return@update state
      state.copy(
        selectedChoiceId = choiceId,
        customInputText = "",
      )
    }
  }

  fun submitCurrentChoice() {
    val current = _gameState.value
    if (current.isSceneLoading || current.activeSafetyAlert != null) return
    val selectedId = current.selectedChoiceId
    if (selectedId != null) {
      val choice = current.currentScene.choices.firstOrNull { it.id == selectedId } ?: return
      chooseSceneOption(choice)
    } else if (current.customInputText.isNotBlank()) {
      submitCustomChoice()
    }
  }

  fun undoLastTurn() {
    if (undoStack.isEmpty()) return
    activeEngineJob?.cancel()
    val previous = undoStack.removeLast()
    _gameState.value =
      previous.copy(
        isSceneLoading = false,
        canUndo = undoStack.isNotEmpty(),
        selectedChoiceId = null,
        customInputText = "",
      )
  }

  fun chooseSceneOption(choice: ChoiceOption) {
    val current = _gameState.value
    if (current.isSceneLoading || current.activeSafetyAlert != null) return

    pushUndoSnapshot(current)

    val rng = Random(current.sessionSeed + current.turnCount * 97L + choice.id.hashCode())

    // Section 3 & 5: Code computes exact bar changes within choice effectRanges (clamped -8..8)
    val rolledBarDeltas =
      choice.effectRanges
        .mapValues { (_, range) ->
          val lo = minOf(range.first, range.last).coerceIn(-8, 8)
          val hi = maxOf(range.first, range.last).coerceIn(-8, 8)
          if (lo == hi) lo else rng.nextInt(lo, hi + 1)
        }
        .toMutableMap()

    val riskTriggered =
      choice.risk.probability > 0.0 && rng.nextDouble() < choice.risk.probability
    val note =
      if (riskTriggered && choice.risk.consequence.isNotBlank()) {
        choice.risk.consequence
      } else {
        "Επέλεξες: ${choice.label}"
      }

    // Apply habit updates proposed by scene or inferred from risk category
    val habitDeltas = current.currentScene.habitUpdates.toMutableMap()
    if (choice.category == "Ψέμα") {
      habitDeltas["lying"] = (habitDeltas["lying"] ?: 0) + 1
    } else if (choice.category == "Ειλικρινής εξομολόγηση" || choice.category == "Ειλικρίνεια") {
      habitDeltas["lying"] = -1
      habitDeltas["copying"] = -1
    } else if (choice.category == "Σπουδές") {
      habitDeltas["study_routine"] = (habitDeltas["study_routine"] ?: 0) + 1
    }

    val admittedHonesty =
      choice.category == "Ειλικρινής εξομολόγηση" || choice.category == "Ζήτηση βοήθειας"

    val reachedEnd =
      applyTurnOutcome(
        actionNote = note,
        barDeltas = rolledBarDeltas,
        habitDeltas = habitDeltas,
        newSeeds = current.currentScene.seedsToAdd,
        admittedHonesty = admittedHonesty,
        advanceWeek = true,
      )

    if (!reachedEnd) {
      loadSceneFromEngine()
    }
  }

  fun updateCustomInput(text: String) {
    _gameState.update { state ->
      state.copy(
        customInputText = text,
        selectedChoiceId = if (text.isNotEmpty()) null else state.selectedChoiceId,
      )
    }
  }

  fun submitCustomChoice() {
    val stateSnapshot = _gameState.value
    val freeText = stateSnapshot.customInputText.trim()
    if (freeText.isEmpty() || stateSnapshot.isSceneLoading || stateSnapshot.activeSafetyAlert != null) {
      return
    }

    activeEngineJob?.cancel()
    activeEngineJob =
      viewModelScope.launch {
        _gameState.update { it.copy(isSceneLoading = true) }

        val current = _gameState.value
        val remaining = (current.maxCallsPerSession - current.apiCallsUsed).coerceAtLeast(0)
        val result =
          try {
            engineGateway.classifyFreeText(
              state = current,
              freeText = freeText,
              remainingCalls = remaining,
              onModelAttempt = {
                _gameState.update { s -> s.copy(apiCallsUsed = s.apiCallsUsed + 1) }
              },
            )
          } catch (e: CancellationException) {
            throw e
          } catch (t: Throwable) {
            _gameState.update { s ->
              s.copy(
                isSceneLoading = false,
                lastEndpointStatus = "/api/free-text · Fallback",
                lastError = "${t::class.simpleName ?: "Error"}: ${t.message ?: "Unknown error"}",
              )
            }
            return@launch
          }

        _gameState.update { s ->
          s.copy(
            lastEndpointStatus = result.statusMessage,
            lastError = result.errorMessage ?: s.lastError,
            isSceneLoading = false,
          )
        }

        val classification = result.classification
        val normalizedCategory = classification.category.trim().lowercase()

        // Section 1.6 & 11: safety_flag stops scene immediately and shows warm adult/helpline support
        if (!classification.safetyFlag.isNullOrBlank()) {
          _gameState.update { s ->
            s.copy(
              customInputText = "",
              activeSafetyAlert = classification.reason,
              lastActionNote = null,
            )
          }
          return@launch
        }

        // Section 8 Step 5: "άσχετο" applies -1 Happiness and keeps the same scene
        if (normalizedCategory == "άσχετο") {
          _gameState.update { s ->
            val penalty = mapOf(LifeAxis.HAPPINESS to -1)
            s.copy(
              bars = s.bars.withDeltas(penalty),
              lastDeltas = penalty,
              deltaSequenceId = s.deltaSequenceId + 1L,
              lastActionNote = "Η απάντηση δεν σχετίζεται με τη σκηνή (-1 Ευτυχία). Δοκίμασε ξανά.",
            )
          }
          return@launch
        }

        val habitDeltas =
          when (normalizedCategory) {
            "ψέμα" -> mapOf("lying" to 1)
            "ειλικρινής εξομολόγηση" -> mapOf("lying" to -1, "copying" to -1)
            else -> emptyMap()
          }

        val admittedHonesty =
          normalizedCategory == "ειλικρινής εξομολόγηση" ||
            normalizedCategory == "ζήτηση βοήθειας"

        pushUndoSnapshot(stateSnapshot)
        _gameState.update { s -> s.copy(customInputText = "", selectedChoiceId = null) }

        val reachedEnd =
          applyTurnOutcome(
            actionNote = "Δική σου επιλογή («$freeText»): ${classification.reason}",
            barDeltas = classification.barChanges,
            habitDeltas = habitDeltas,
            newSeeds = emptyList(),
            admittedHonesty = admittedHonesty,
            advanceWeek = true,
          )

        if (!reachedEnd) {
          loadSceneFromEngine()
        }
      }
  }

  fun finishGameEarly() {
    activeEngineJob?.cancel()
    _gameState.update { it.copy(screen = AppScreen.END, isSceneLoading = false) }
  }

  fun restartSimulation() {
    activeEngineJob?.cancel()
    undoStack.clear()
    _gameState.value = MockGameRepository.createInitialGameState(System.currentTimeMillis())
  }

  private fun loadSceneFromEngine() {
    activeEngineJob?.cancel()
    activeEngineJob =
      viewModelScope.launch {
        _gameState.update { it.copy(isSceneLoading = true, selectedChoiceId = null) }
        val state = _gameState.value
        val remaining = (state.maxCallsPerSession - state.apiCallsUsed).coerceAtLeast(0)
        val fallback =
          if (state.pendingAdultSupportScene) {
            MockGameRepository.getAdultSupportScene(state.year, state.chapter, state.week)
          } else {
            MockGameRepository.getFallbackSceneForWeek(
              year = state.year,
              chapter = state.chapter,
              week = state.week,
              sceneInWeek = state.sceneInWeek,
              usedSceneIds = state.recentSceneIds.toSet(),
            )
          }

        try {
          val result =
            engineGateway.requestScene(
              state = state,
              remainingCalls = remaining,
              onModelAttempt = {
                _gameState.update { s -> s.copy(apiCallsUsed = s.apiCallsUsed + 1) }
              },
            )

          _gameState.update { current ->
            val safety = result.scene.safetyFlag
            current.copy(
              currentScene = result.scene,
              isSceneLoading = false,
              pendingAdultSupportScene = false,
              lastEndpointStatus = result.statusMessage,
              lastError = result.errorMessage ?: current.lastError,
              activeSafetyAlert =
                if (!safety.isNullOrBlank()) {
                  "Εντοπίστηκε θέμα ασφάλειας. Ας προχωρήσουμε με μια ασφαλή, ήρεμη επιλογή."
                } else {
                  current.activeSafetyAlert
                },
            )
          }
        } catch (e: CancellationException) {
          throw e
        } catch (t: Throwable) {
          val errorMsg = "${t::class.simpleName ?: "Error"}: ${t.message ?: "Unknown error"}"
          _gameState.update { current ->
            current.copy(
              currentScene = fallback,
              isSceneLoading = false,
              pendingAdultSupportScene = false,
              lastEndpointStatus = "/api/scene · Fallback εβδ. ${current.week}",
              lastError = errorMsg,
            )
          }
        }
      }
  }

  /**
   * Authoritative code-owned updates per instructions sections 2, 3, 4, 9:
   * - Updates bars (0..100)
   * - Updates habit counters, thresholds (`active`), and automatic routine effects
   * - Checks seed trigger_day and conditions
   * - Checks Happiness < 30 for 2 weeks rule (Section 1.7)
   * - Updates branch and calendar progression
   */
  private fun applyTurnOutcome(
    actionNote: String,
    barDeltas: Map<LifeAxis, Int>,
    habitDeltas: Map<String, Int>,
    newSeeds: List<StorySeed>,
    admittedHonesty: Boolean,
    advanceWeek: Boolean,
  ): Boolean {
    var reachedEnd = false
    _gameState.update { state ->
      // 1. Update habit counters and thresholds
      val updatedHabits = state.habits.toMutableMap()
      habitDeltas.forEach { (habitId, delta) ->
        val existing = updatedHabits[habitId]
        if (existing != null) {
          val newCount = (existing.count + delta.coerceIn(-1, 1)).coerceAtLeast(0)
          val active = newCount >= existing.threshold
          updatedHabits[habitId] = existing.copy(count = newCount, active = active)
        }
      }

      // 2. Apply active habit routine weekly/turn modifiers (Section 4.2)
      val combinedDeltas = barDeltas.toMutableMap()
      if (updatedHabits["study_routine"]?.active == true) {
        combinedDeltas[LifeAxis.CAREER_SCHOOL] = (combinedDeltas[LifeAxis.CAREER_SCHOOL] ?: 0) + 1
      }
      if (updatedHabits["sleep_debt"]?.active == true || updatedHabits["late_phone"]?.active == true) {
        combinedDeltas[LifeAxis.HEALTH] = (combinedDeltas[LifeAxis.HEALTH] ?: 0) - 2
      }
      if (updatedHabits["overspending"]?.active == true) {
        combinedDeltas[LifeAxis.MONEY] = (combinedDeltas[LifeAxis.MONEY] ?: 0) - 1
      }
      if (updatedHabits["substance_use"]?.active == true) {
        combinedDeltas[LifeAxis.HEALTH] = (combinedDeltas[LifeAxis.HEALTH] ?: 0) - 2
      }

      val cleanDeltas = combinedDeltas.filterValues { it != 0 }
      val updatedBars = state.bars.withDeltas(cleanDeltas)

      // 3. Generate automatic seeds from habit thresholds (Section 4.2)
      val nextDay = state.day + if (advanceWeek) 7 else 1
      val extraSeeds = mutableListOf<StorySeed>()
      if ((updatedHabits["lying"]?.count ?: 0) >= 4 &&
        state.seeds.none { it.id == "seed_apokalypsi" }
      ) {
        extraSeeds +=
          StorySeed(
            id = "seed_apokalypsi",
            triggerDay = nextDay + 7,
            condition = "lying>=4",
            scene = "Η οικογένεια ανακαλύπτει τα ψέματα (Αποκάλυψη).",
          )
      }
      if ((updatedHabits["copying"]?.count ?: 0) >= 2 &&
        state.seeds.none { it.id == "seed_teacher_suspects" }
      ) {
        extraSeeds +=
          StorySeed(
            id = "seed_teacher_suspects",
            triggerDay = nextDay + 7,
            condition = "copying>=2",
            scene = "Ο καθηγητής υποψιάζεται αντιγραφή.",
          )
      }

      val mergedSeeds =
        (state.seeds + newSeeds + extraSeeds).distinctBy { it.id }.map { seed ->
          if (!seed.triggered && nextDay >= seed.triggerDay && isSeedConditionMet(seed.condition, updatedBars, updatedHabits)) {
            seed.copy(triggered = true)
          } else {
            seed
          }
        }

      // 4. Advance calendar across full 276 scenes
      // (Year A: 8 ch × 4 wk × 6 scenes = 192; B: 4 ch × 3 wk × 4 scenes = 48; C: 3 ch × 3 wk × 4 scenes = 36)
      val scenesInWeek = if (state.year == "A") 6 else 4
      var nextSceneInWeek = state.sceneInWeek + if (advanceWeek) 1 else 0
      var nextWeek = state.week
      var weekAdvanced = false
      if (nextSceneInWeek > scenesInWeek) {
        nextSceneInWeek = 1
        nextWeek += 1
        weekAdvanced = true
      }

      var nextChapter = state.chapter
      var nextYear = state.year
      val weeksInChapter = if (state.year == "A") 4 else 3
      val chaptersInYear =
        when (state.year) {
          "A" -> 8
          "B" -> 4
          else -> 3
        }

      var completedHighSchool = false
      if (nextWeek > weeksInChapter) {
        nextWeek = 1
        nextChapter += 1
        if (nextChapter > chaptersInYear) {
          nextChapter = 1
          when (state.year) {
            "A" -> nextYear = "B"
            "B" -> nextYear = "C"
            else -> {
              nextYear = "C"
              completedHighSchool = true
            }
          }
        }
      }

      val calibratedNextDay = state.day + if (weekAdvanced) 2 else 1

      // 5. Section 1.7: Happiness < 30 for 2 weeks triggers mandatory adult support scene
      val lowHappinessStreak =
        if (weekAdvanced) {
          if (updatedBars.valueOf(LifeAxis.HAPPINESS) < 30) state.happinessBelow30Weeks + 1 else 0
        } else {
          state.happinessBelow30Weeks
        }
      val requireAdultScene = weekAdvanced && lowHappinessStreak >= 2

      // 6. Update branch (Section 9)
      val computedBranch =
        when {
          (updatedHabits["theft"]?.count ?: 0) >= 1 || (updatedHabits["substance_use"]?.count ?: 0) >= 1 ->
            "risko"
          updatedBars.valueOf(LifeAxis.FRIENDSHIPS) >= 60 && updatedBars.valueOf(LifeAxis.HAPPINESS) >= 50 ->
            "parea"
          updatedBars.valueOf(LifeAxis.FRIENDSHIPS) < 40 -> "monaxia"
          else -> "isorropia"
        }

      val updatedRecord =
        state.record.copy(
          theftCaught = state.record.theftCaught || (updatedHabits["theft"]?.count ?: 0) >= 2,
          admitted = state.record.admitted || admittedHonesty,
        )

      val nextTurn = state.turnCount + 1
      reachedEnd = completedHighSchool || state.turnCount >= state.maxTurns

      val summarySnippet = "${state.historySummary} $actionNote".trim().takeLast(600)
      val updatedRecentIds =
        (state.recentSceneIds + state.currentScene.sceneId).distinct().takeLast(36)
      val sceneSnippet = "${state.currentScene.title}: ${state.currentScene.text.take(65)}"
      val updatedRecentSummaries =
        (state.recentSceneSummaries + sceneSnippet).distinct().takeLast(12)

      state.copy(
        screen = if (reachedEnd) AppScreen.END else AppScreen.GAME,
        day = calibratedNextDay,
        year = nextYear,
        chapter = nextChapter,
        week = nextWeek,
        sceneInWeek = nextSceneInWeek,
        bars = updatedBars,
        habits = updatedHabits,
        seeds = mergedSeeds,
        branch = computedBranch,
        record = updatedRecord,
        historySummary = summarySnippet,
        happinessBelow30Weeks = lowHappinessStreak,
        pendingAdultSupportScene = requireAdultScene,
        selectedChoiceId = null,
        canUndo = undoStack.isNotEmpty(),
        lastDeltas = cleanDeltas,
        deltaSequenceId = state.deltaSequenceId + 1L,
        lastActionNote = actionNote,
        recentSceneIds = updatedRecentIds,
        recentSceneSummaries = updatedRecentSummaries,
        turnCount = if (reachedEnd) state.maxTurns else nextTurn,
      )
    }
    return reachedEnd
  }

  private fun isSeedConditionMet(
    condition: String,
    bars: LifeBars,
    habits: Map<String, Habit>,
  ): Boolean {
    return when {
      condition.isBlank() || condition == "always" -> true
      condition.startsWith("lying>=") -> (habits["lying"]?.count ?: 0) >= 4
      condition.startsWith("copying>=") -> (habits["copying"]?.count ?: 0) >= 2
      condition.contains("friends<40") -> bars.valueOf(LifeAxis.FRIENDSHIPS) < 40
      else -> true
    }
  }

  companion object {
    fun provideFactory(context: Context): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return GameViewModel(FirebaseAiEngineGateway(context.applicationContext)) as T
        }
      }
  }
}
