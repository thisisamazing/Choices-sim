package com.example.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R
import com.example.config.EngineConfig
import kotlin.math.roundToInt

enum class AppScreen {
  INTRO,
  GAME,
  END,
}

enum class LifeAxis(@StringRes val labelRes: Int, val jsonKey: String) {
  HEALTH(R.string.axis_health, "health"),
  HAPPINESS(R.string.axis_happiness, "happiness"),
  MONEY(R.string.axis_money, "money"),
  FRIENDSHIPS(R.string.axis_friendships, "friends"),
  FAMILY(R.string.axis_family, "family"),
  CAREER_SCHOOL(R.string.axis_career_school, "career_school"),
}

@Immutable
data class LifeBars(val values: Map<LifeAxis, Int>) {
  fun valueOf(axis: LifeAxis): Int = values[axis]?.coerceIn(0, 100) ?: 50

  fun average(): Int {
    if (values.isEmpty()) return 0
    return (LifeAxis.entries.sumOf { valueOf(it) }.toFloat() / LifeAxis.entries.size).roundToInt()
  }

  fun lowestBar(): Pair<LifeAxis, Int> {
    val axis = LifeAxis.entries.minByOrNull { valueOf(it) } ?: LifeAxis.HEALTH
    return axis to valueOf(axis)
  }

  fun withDeltas(deltas: Map<LifeAxis, Int>): LifeBars {
    val updated = LifeAxis.entries.associateWith { axis ->
      (valueOf(axis) + (deltas[axis] ?: 0)).coerceIn(0, 100)
    }
    return LifeBars(updated)
  }
}

@Immutable
data class Habit(
  val id: String,
  val name: String,
  val category: String,
  val count: Int,
  val threshold: Int,
  val active: Boolean = false,
) {
  val isThresholdReached: Boolean
    get() = active || count >= threshold
}

@Immutable
data class StorySeed(
  val id: String,
  val triggerDay: Int,
  val condition: String,
  val scene: String,
  val triggered: Boolean = false,
)

@Immutable
data class PlayerRecord(
  val theftCaught: Boolean = false,
  val admitted: Boolean = false,
)

@Immutable
data class PlayerProfile(
  val profileType: String = "fictional",
  val goal: String = "",
  val goalUnsure: Boolean = false,
  val interest: String = "",
  val decisionInfluence: String = "",
  val priority: String = "",
  val futureFear: String = "",
  val freeTime: String = "",
  val answers: List<String> = listOf("", "", "", "", ""),
  val introAnswers: Map<Int, String> = emptyMap(),
  val traits: List<String> = emptyList(),
)

@Immutable
data class IntroOption(
  val id: String,
  val label: String,
  val subtitle: String,
  val isUnsure: Boolean = false,
  val traitTag: String? = null,
  val barAdjustment: Map<LifeAxis, Int> = emptyMap(),
  val concerning: Boolean = false,
)

@Immutable
data class IntroQuestion(
  val id: Int,
  val title: String,
  val subtitle: String,
  val options: List<IntroOption>,
)

enum class RiskSeverity(val label: String) {
  LOW("Χαμηλό"),
  MEDIUM("Μέτριο"),
  HIGH("Υψηλό");

  companion object {
    fun fromScore(severityScore: Int): RiskSeverity =
      when {
        severityScore <= 2 -> LOW
        severityScore == 3 -> MEDIUM
        else -> HIGH
      }
  }
}

@Immutable
data class ChoiceRisk(
  val probability: Double,
  val severityScore: Int,
  val consequence: String,
) {
  val percent: Int
    get() = (probability * 100.0).roundToInt().coerceIn(0, 100)

  val severity: RiskSeverity
    get() = RiskSeverity.fromScore(severityScore.coerceIn(1, 5))
}

@Immutable
data class ChoiceOption(
  val id: String,
  val label: String,
  val category: String,
  val effectRanges: Map<LifeAxis, IntRange>,
  val risk: ChoiceRisk,
) {
  val riskPercent: Int
    get() = risk.percent

  val severity: RiskSeverity
    get() = risk.severity
}

@Immutable
data class SceneData(
  val sceneId: String,
  val tag: String,
  val title: String,
  val text: String,
  val choices: List<ChoiceOption>,
  val freeTextEnabled: Boolean = true,
  val seedsToAdd: List<StorySeed> = emptyList(),
  val habitUpdates: Map<String, Int> = emptyMap(),
  val safetyFlag: String? = null,
)

@Immutable
data class EndingProfile(
  val title: String,
  val description: String,
)

@Immutable
data class EpilogueSnapshot(
  val ageLabel: String,
  val summary: String,
)

@Immutable
data class FutureOutlook(
  val rank: Int,
  val title: String,
  val probabilityPercent: Int,
  val summary: String,
)

@Immutable
data class GameState(
  val screen: AppScreen = AppScreen.INTRO,
  val introStep: Int = 0,
  val introQuestions: List<IntroQuestion> = emptyList(),
  val sessionSeed: Long = 0L,
  val day: Int = 1,
  val year: String = "A",
  val chapter: Int = 1,
  val week: Int = 1,
  val sceneInWeek: Int = 1,
  val bars: LifeBars = LifeBars(emptyMap()),
  val habits: Map<String, Habit> = emptyMap(),
  val seeds: List<StorySeed> = emptyList(),
  val branch: String? = null,
  val record: PlayerRecord = PlayerRecord(),
  val playerProfile: PlayerProfile = PlayerProfile(),
  val player: PlayerProfile = PlayerProfile(),
  val profile: PlayerProfile = PlayerProfile(),
  val historySummary: String = "Νέα αρχή στο Λύκειο.",
  val happinessBelow30Weeks: Int = 0,
  val pendingAdultSupportScene: Boolean = false,
  val currentScene: SceneData = SceneData("", "", "", "", emptyList()),
  val selectedChoiceId: String? = null,
  val isSceneLoading: Boolean = false,
  val canUndo: Boolean = false,
  val lastDeltas: Map<LifeAxis, Int> = emptyMap(),
  val deltaSequenceId: Long = 0L,
  val customInputText: String = "",
  val lastActionNote: String? = null,
  val activeSafetyAlert: String? = null,
  val apiCallsUsed: Int = 0,
  val maxCallsPerSession: Int = EngineConfig.max_calls_per_session,
  val isDebugPanelVisible: Boolean = false,
  val lastEndpointStatus: String = "Αναμονή εκκίνησης",
  val lastError: String? = null,
  val recentSceneIds: List<String> = emptyList(),
  val recentSceneSummaries: List<String> = emptyList(),
  val maxTurns: Int = 276,
  val turnCount: Int = 1,
)
