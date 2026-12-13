package com.example

import com.example.ai.ENGINE_TIMEOUT_MS
import com.example.ai.FreeTextClassification
import com.example.ai.FreeTextEndpointResult
import com.example.ai.GameEngineGateway
import com.example.ai.SceneEndpointResult
import com.example.config.EngineConfig
import com.example.data.MockGameRepository
import com.example.model.AppScreen
import com.example.model.ChoiceOption
import com.example.model.ChoiceRisk
import com.example.model.GameState
import com.example.model.LifeAxis
import com.example.model.LifeBars
import com.example.model.PlayerRecord
import com.example.viewmodel.GameViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ExampleUnitTest {

  private val testDispatcher = StandardTestDispatcher()

  @Before
  fun setUp() {
    Dispatchers.setMain(testDispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  @Test
  fun intro_saves_all_5_answers_including_not_sure_as_plain_strings_in_player_and_profile() =
    runTest(testDispatcher) {
      val viewModel = GameViewModel(FakeEngineGateway())

      // Pick regular answers for Q1, Q2, Q4 and "Δεν είμαι σίγουρη" for Q3, Q5
      viewModel.selectIntroOption(viewModel.gameState.value.introQuestions[0].options[0])
      viewModel.selectIntroOption(viewModel.gameState.value.introQuestions[1].options[1])
      viewModel.selectIntroOption(viewModel.gameState.value.introQuestions[2].options.last())
      viewModel.selectIntroOption(viewModel.gameState.value.introQuestions[3].options[2])
      viewModel.selectIntroOption(viewModel.gameState.value.introQuestions[4].options.last())

      advanceUntilIdle()

      val state = viewModel.gameState.value
      assertEquals(AppScreen.GAME, state.screen)
      assertEquals(5, state.player.answers.size)
      assertEquals(5, state.profile.answers.size)
      assertTrue(state.player.answers.all { it.isNotEmpty() })
      assertTrue(state.profile.answers.all { it.isNotEmpty() })
      assertEquals("Δεν είμαι σίγουρη", state.player.priority)
      assertEquals("Δεν είμαι σίγουρη", state.profile.goal)
      assertEquals("Δεν είμαι σίγουρη", state.player.freeTime)
      assertEquals("Δεν είμαι σίγουρη", state.profile.introAnswers[5])
      assertTrue(state.player.goalUnsure)
    }

  @Test
  fun engine_timeout_is_12s_and_errors_surface_fallback_and_debug_last_error() =
    runTest(testDispatcher) {
      assertEquals(12_000L, ENGINE_TIMEOUT_MS)

      val viewModel = GameViewModel(FakeEngineGateway(throwOnScene = true))
      repeat(5) { step ->
        val question = viewModel.gameState.value.introQuestions[step]
        viewModel.selectIntroOption(question.options.last())
      }
      advanceUntilIdle()

      val state = viewModel.gameState.value
      assertFalse(state.isSceneLoading)
      assertTrue(state.currentScene.sceneId.contains("A_c1_w1_s1"))
      assertEquals(4, state.currentScene.choices.size)
      assertNotNull(state.lastError)
      assertTrue(state.lastError!!.contains("Simulated timeout"))
    }

  @Test
  fun intro_flow_and_select_submit_choice_clamps_ranges_and_advances_scene() =
    runTest(testDispatcher) {
      val fakeGateway = FakeEngineGateway()
      val viewModel = GameViewModel(fakeGateway)

      assertEquals(AppScreen.INTRO, viewModel.gameState.value.screen)
      assertFalse(viewModel.gameState.value.isDebugPanelVisible)
      assertEquals(EngineConfig.max_calls_per_session, viewModel.gameState.value.maxCallsPerSession)

      repeat(5) { step ->
        val question = viewModel.gameState.value.introQuestions[step]
        viewModel.selectIntroOption(question.options.first())
      }
      advanceUntilIdle()

      assertEquals(AppScreen.GAME, viewModel.gameState.value.screen)
      assertEquals(1, viewModel.gameState.value.apiCallsUsed)
      assertEquals(4, viewModel.gameState.value.currentScene.choices.size)

      val careerBefore = viewModel.gameState.value.bars.valueOf(LifeAxis.CAREER_SCHOOL)
      val choice = viewModel.gameState.value.currentScene.choices.first()
      viewModel.selectSceneChoice(choice.id)
      assertEquals(choice.id, viewModel.gameState.value.selectedChoiceId)
      viewModel.submitCurrentChoice()
      advanceUntilIdle()

      val after = viewModel.gameState.value
      // Model proposed 99..99, code must clamp to <= 8 (max change 8 per choice in Section 3)
      assertTrue(after.bars.valueOf(LifeAxis.CAREER_SCHOOL) <= careerBefore + 8)
      assertEquals(1, after.week)
      assertEquals(2, after.sceneInWeek)
      assertEquals(2, after.day)
      assertTrue(after.canUndo)
      assertEquals(2, after.apiCallsUsed)
    }

  @Test
  fun irrelevant_free_text_penalizes_happiness_by_one_and_keeps_same_week() =
    runTest(testDispatcher) {
      val viewModel = GameViewModel(FakeEngineGateway(irrelevantFreeText = true))
      repeat(5) { step ->
        val question = viewModel.gameState.value.introQuestions[step]
        viewModel.selectIntroOption(question.options.last())
      }
      advanceUntilIdle()

      val weekBefore = viewModel.gameState.value.week
      val happinessBefore = viewModel.gameState.value.bars.valueOf(LifeAxis.HAPPINESS)

      viewModel.updateCustomInput("μπλα μπλα άσχετο")
      viewModel.submitCustomChoice()
      advanceUntilIdle()

      val after = viewModel.gameState.value
      assertEquals(weekBefore, after.week)
      assertEquals(happinessBefore - 1, after.bars.valueOf(LifeAxis.HAPPINESS))
    }

  @Test
  fun safety_flag_stops_scene_and_shows_support_alert() =
    runTest(testDispatcher) {
      val viewModel = GameViewModel(FakeEngineGateway(triggerSafetyFlag = true))
      repeat(5) { step ->
        val question = viewModel.gameState.value.introQuestions[step]
        viewModel.selectIntroOption(question.options.last())
      }
      advanceUntilIdle()

      viewModel.updateCustomInput("κείμενο")
      viewModel.submitCustomChoice()
      advanceUntilIdle()

      assertNotNull(viewModel.gameState.value.activeSafetyAlert)
      viewModel.dismissSafetyAlertAndContinue()
      advanceUntilIdle()
      assertEquals(null, viewModel.gameState.value.activeSafetyAlert)
    }

  @Test
  fun section_10_ending_profiles_evaluate_in_priority_order() {
    val base = MockGameRepository.createInitialGameState()
    val brilliant =
      MockGameRepository.evaluateEndingProfile(
        base.copy(
          bars = LifeBars(LifeAxis.entries.associateWith { 75 })
        )
      )
    assertEquals("Λαμπρή πορεία", brilliant.title)

    val brilliantWithCracks =
      MockGameRepository.evaluateEndingProfile(
        base.copy(
          bars =
            LifeBars(
              mapOf(
                LifeAxis.HEALTH to 65,
                LifeAxis.HAPPINESS to 60,
                LifeAxis.MONEY to 60,
                LifeAxis.FRIENDSHIPS to 30,
                LifeAxis.FAMILY to 55,
                LifeAxis.CAREER_SCHOOL to 75,
              )
            )
        )
      )
    assertEquals("Λαμπρή πορεία με ρωγμές", brilliantWithCracks.title)

    val secondChance =
      MockGameRepository.evaluateEndingProfile(
        base.copy(record = PlayerRecord(theftCaught = false, admitted = true))
      )
    assertEquals("Δεύτερη ευκαιρία", secondChance.title)

    val epilogue = MockGameRepository.buildTimeTravelEpilogue(base)
    assertEquals(4, epilogue.size)
  }

  @Test
  fun full_three_year_campaign_runs_276_scenes_across_A_B_C_before_ending() =
    runTest(testDispatcher) {
      val viewModel = GameViewModel(FakeEngineGateway())
      repeat(5) { step ->
        val question = viewModel.gameState.value.introQuestions[step]
        viewModel.selectIntroOption(question.options.first())
      }
      advanceUntilIdle()

      assertEquals(276, viewModel.gameState.value.maxTurns)

      // Play 275 turns -> must still be on GAME screen in Year C Chapter 3 Week 3 Scene 4
      repeat(275) {
        assertEquals(AppScreen.GAME, viewModel.gameState.value.screen)
        viewModel.chooseSceneOption(viewModel.gameState.value.currentScene.choices.first())
        advanceUntilIdle()
      }

      val lastScene = viewModel.gameState.value
      assertEquals(AppScreen.GAME, lastScene.screen)
      assertEquals("C", lastScene.year)
      assertEquals(3, lastScene.chapter)
      assertEquals(3, lastScene.week)
      assertEquals(4, lastScene.sceneInWeek)

      // 276th turn finishes Γ' Λυκείου and moves to END
      viewModel.chooseSceneOption(lastScene.currentScene.choices.first())
      advanceUntilIdle()
      assertEquals(AppScreen.END, viewModel.gameState.value.screen)
    }

  @Test
  fun undo_restores_previous_scene_bars_and_turn_count() =
    runTest(testDispatcher) {
      val viewModel = GameViewModel(FakeEngineGateway())
      repeat(5) { step ->
        val question = viewModel.gameState.value.introQuestions[step]
        viewModel.selectIntroOption(question.options.first())
      }
      advanceUntilIdle()

      val initialSnapshot = viewModel.gameState.value
      assertFalse(initialSnapshot.canUndo)

      val choice = initialSnapshot.currentScene.choices.first()
      viewModel.selectSceneChoice(choice.id)
      viewModel.submitCurrentChoice()
      advanceUntilIdle()

      val afterSubmit = viewModel.gameState.value
      assertEquals(2, afterSubmit.turnCount)
      assertTrue(afterSubmit.canUndo)

      viewModel.undoLastTurn()
      advanceUntilIdle()

      val restored = viewModel.gameState.value
      assertEquals(1, restored.turnCount)
      assertEquals(initialSnapshot.bars, restored.bars)
      assertEquals(initialSnapshot.currentScene.sceneId, restored.currentScene.sceneId)
      assertFalse(restored.canUndo)
    }

  @Test
  fun valid_free_text_choice_advances_scene_and_updates_action_note() =
    runTest(testDispatcher) {
      val viewModel = GameViewModel(FakeEngineGateway())
      repeat(5) { step ->
        val question = viewModel.gameState.value.introQuestions[step]
        viewModel.selectIntroOption(question.options.last())
      }
      advanceUntilIdle()

      val familyBefore = viewModel.gameState.value.bars.valueOf(LifeAxis.FAMILY)
      viewModel.updateCustomInput("Μιλάω ειλικρινά με τη μαμά μου")
      viewModel.submitCustomChoice()
      advanceUntilIdle()

      val after = viewModel.gameState.value
      assertEquals(2, after.sceneInWeek)
      assertEquals("", after.customInputText)
      assertTrue(after.bars.valueOf(LifeAxis.FAMILY) > familyBefore)
      assertTrue(after.lastActionNote.orEmpty().contains("Δική σου επιλογή"))
    }

  @Test
  fun chapter_fallbacks_have_4_choices_with_negative_option_and_outlooks_sum_to_100() {
    val a6 = MockGameRepository.getFallbackSceneForWeek("A", 6, 1, sceneInWeek = 1)
    val a6s2 = MockGameRepository.getFallbackSceneForWeek("A", 6, 1, sceneInWeek = 2, usedSceneIds = setOf(a6.sceneId))
    val b2 = MockGameRepository.getFallbackSceneForWeek("B", 2, 1, sceneInWeek = 1)
    val c3 = MockGameRepository.getFallbackSceneForWeek("C", 3, 2, sceneInWeek = 1)

    listOf(a6, a6s2, b2, c3).forEach { scene ->
      assertTrue(scene.title.isNotBlank())
      assertEquals(4, scene.choices.size)
      assertTrue(scene.choices.any { c -> c.effectRanges.values.any { it.first < 0 } })
    }
    assertTrue(a6.sceneId != a6s2.sceneId)

    // Verify 3 ranked future outlooks summing strictly to 100% across diverse bar profiles
    val base = MockGameRepository.createInitialGameState()
    val profiles =
      listOf(
        base,
        base.copy(bars = LifeBars(LifeAxis.entries.associateWith { 85 })),
        base.copy(bars = LifeBars(LifeAxis.entries.associateWith { 25 })),
        base.copy(bars = LifeBars(mapOf(LifeAxis.CAREER_SCHOOL to 90, LifeAxis.MONEY to 80, LifeAxis.HEALTH to 30, LifeAxis.FRIENDSHIPS to 20, LifeAxis.FAMILY to 40, LifeAxis.HAPPINESS to 35))),
      )
    profiles.forEach { st ->
      val outlooks = MockGameRepository.buildFutureOutlooks(st)
      assertEquals(3, outlooks.size)
      assertEquals(listOf(1, 2, 3), outlooks.map { it.rank })
      assertEquals(100, outlooks.sumOf { it.probabilityPercent })
      assertTrue(outlooks[0].probabilityPercent >= outlooks[1].probabilityPercent)
      assertTrue(outlooks[1].probabilityPercent >= outlooks[2].probabilityPercent)
    }

    val sleepReply = com.example.ai.fallbackFreeTextClassification("πάω να κοιμηθώ νωρίς")
    assertEquals("αποχώρηση", sleepReply.category)
    assertTrue((sleepReply.barChanges[LifeAxis.HEALTH] ?: 0) > 0)

    val studyReply = com.example.ai.fallbackFreeTextClassification("διαβάζω για το τεστ")
    assertTrue((studyReply.barChanges[LifeAxis.CAREER_SCHOOL] ?: 0) > 0)
  }

  private class FakeEngineGateway(
    private val irrelevantFreeText: Boolean = false,
    private val triggerSafetyFlag: Boolean = false,
    private val throwOnScene: Boolean = false,
  ) : GameEngineGateway {
    override suspend fun requestScene(
      state: GameState,
      remainingCalls: Int,
      onModelAttempt: () -> Unit,
    ): SceneEndpointResult {
      onModelAttempt()
      if (throwOnScene) {
        throw IllegalStateException("Simulated timeout or invalid JSON")
      }
      val base =
        MockGameRepository.getFallbackSceneForWeek(
          year = state.year,
          chapter = state.chapter,
          week = state.week,
          sceneInWeek = state.sceneInWeek,
          usedSceneIds = state.recentSceneIds.toSet(),
        )
      val patchedChoices =
        base.choices.mapIndexed { idx, choice ->
          if (idx == 0) {
            ChoiceOption(
              id = choice.id,
              label = choice.label,
              category = "Σπουδές",
              effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 99..99),
              risk = ChoiceRisk(0.2, 2, "Δοκιμαστική συνέπεια."),
            )
          } else {
            choice
          }
        }
      return SceneEndpointResult(
        scene = base.copy(choices = patchedChoices),
        usedFallback = false,
        retried = false,
        statusMessage = "/api/scene · OK",
      )
    }

    override suspend fun classifyFreeText(
      state: GameState,
      freeText: String,
      remainingCalls: Int,
      onModelAttempt: () -> Unit,
    ): FreeTextEndpointResult {
      onModelAttempt()
      val classification =
        when {
          triggerSafetyFlag ->
            FreeTextClassification(
              category = "ζήτηση βοήθειας",
              barChanges = emptyMap(),
              reason = "Μίλησε τώρα με έναν ενήλικα που εμπιστεύεσαι.",
              safetyFlag = "self_harm_support",
            )
          irrelevantFreeText ->
            FreeTextClassification(
              category = "άσχετο",
              barChanges = emptyMap(),
              reason = "Άσχετη απάντηση.",
              safetyFlag = null,
            )
          else ->
            FreeTextClassification(
              category = "ειλικρινής εξομολόγηση",
              barChanges = mapOf(LifeAxis.FAMILY to 4),
              reason = "Ειλικρίνεια.",
              safetyFlag = null,
            )
        }
      return FreeTextEndpointResult(
        classification = classification,
        usedFallback = false,
        retried = false,
        statusMessage = "/api/free-text · OK",
      )
    }
  }
}
