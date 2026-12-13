package com.example.ai

import android.content.Context
import android.util.Log
import com.example.config.EngineConfig
import com.example.data.MockGameRepository
import com.example.model.ChoiceOption
import com.example.model.ChoiceRisk
import com.example.model.GameState
import com.example.model.LifeAxis
import com.example.model.RiskSeverity
import com.example.model.SceneData
import com.example.model.StorySeed
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GameEngineService"
private const val INSTRUCTIONS_ASSET = "consequences_ai_studio_instructions_aaf56c22.md"
const val ENGINE_TIMEOUT_MS = 12_000L

data class SceneEndpointResult(
  val scene: SceneData,
  val usedFallback: Boolean,
  val retried: Boolean,
  val statusMessage: String,
  val errorMessage: String? = null,
)

data class FreeTextClassification(
  val category: String,
  val barChanges: Map<LifeAxis, Int>,
  val reason: String,
  val safetyFlag: String?,
)

data class FreeTextEndpointResult(
  val classification: FreeTextClassification,
  val usedFallback: Boolean,
  val retried: Boolean,
  val statusMessage: String,
  val errorMessage: String? = null,
)

interface GameEngineGateway {
  suspend fun requestScene(
    state: GameState,
    remainingCalls: Int,
    onModelAttempt: () -> Unit,
  ): SceneEndpointResult

  suspend fun classifyFreeText(
    state: GameState,
    freeText: String,
    remainingCalls: Int,
    onModelAttempt: () -> Unit,
  ): FreeTextEndpointResult
}

/**
 * Keyless Firebase AI Logic gateway implementing `/api/scene` and `/api/free-text`
 * using `consequences_ai_studio_instructions_aaf56c22.md` verbatim as systemInstruction.
 */
class FirebaseAiEngineGateway(context: Context) : GameEngineGateway {

  private val appContext = context.applicationContext

  private val instructionsText: String by lazy {
    runCatching {
        appContext.assets.open(INSTRUCTIONS_ASSET).bufferedReader().use { it.readText() }
      }
      .getOrElse {
        "Ακολούθησε αυστηρά το JSON schema του παιχνιδιού choices sim app στα ελληνικά."
      }
  }

  private val barRangeSchema by lazy {
    Schema.obj(
      properties =
        mapOf(
          "range" to Schema.array(items = Schema.integer("Two integers [min, max] within [-8, 8]"))
        )
    )
  }

  private val effectsSchema by lazy {
    val keys = LifeAxis.entries.map { it.jsonKey }
    Schema.obj(
      properties = keys.associateWith { barRangeSchema },
      optionalProperties = keys,
    )
  }

  private val habitKeys =
    listOf(
      "study_routine",
      "sleep_debt",
      "late_phone",
      "lying",
      "copying",
      "substance_use",
      "theft",
      "overspending",
    )

  private val habitUpdatesSchema by lazy {
    Schema.obj(
      properties = habitKeys.associateWith { Schema.integer("Counter delta") },
      optionalProperties = habitKeys,
    )
  }

  // Exact Section 11 schema for /api/scene
  private val sceneResponseSchema by lazy {
    Schema.obj(
      properties =
        mapOf(
          "scene_id" to Schema.string("Scene identifier"),
          "text" to Schema.string("3 to 5 sentences in simple Greek (second person)"),
          "choices" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "id" to Schema.string("Choice id e.g. c1"),
                      "label" to Schema.string("Choice label in Greek"),
                      "category" to Schema.string("Action category label"),
                      "effects" to effectsSchema,
                      "risk" to
                        Schema.obj(
                          properties =
                            mapOf(
                              "probability" to Schema.double("Risk probability 0.0..1.0"),
                              "severity" to Schema.integer("Severity 1..5"),
                              "consequence" to Schema.string("1 sentence consequence in Greek"),
                            )
                        ),
                    )
                ),
              description = "Exactly 3 choices",
            ),
          "free_text_enabled" to Schema.boolean(),
          "seeds_to_add" to
            Schema.array(
              items =
                Schema.obj(
                  properties =
                    mapOf(
                      "id" to Schema.string(),
                      "trigger_day" to Schema.integer(),
                      "condition" to Schema.string(),
                      "scene" to Schema.string(),
                    )
                )
            ),
          "habit_updates" to habitUpdatesSchema,
          "safety_flag" to Schema.string(nullable = true),
        ),
      optionalProperties = listOf("safety_flag"),
    )
  }

  // Exact Section 11 schema for /api/free-text
  private val freeTextResponseSchema by lazy {
    val barKeys = LifeAxis.entries.map { it.jsonKey }
    Schema.obj(
      properties =
        mapOf(
          "category" to
            Schema.enumeration(
              listOf(
                "ψέμα",
                "αντιπαράθεση",
                "ζήτηση βοήθειας",
                "αποχώρηση",
                "ρίσκο",
                "ειλικρινής εξομολόγηση",
                "παράδοση σε πίεση",
                "άσχετο",
              )
            ),
          "bar_changes" to
            Schema.obj(
              properties = barKeys.associateWith { Schema.integer("Delta within allowed range") },
              optionalProperties = barKeys,
            ),
          "reason" to Schema.string("Short Greek explanation"),
          "safety_flag" to Schema.string(nullable = true),
        ),
      optionalProperties = listOf("safety_flag"),
    )
  }

  private val sceneModel by lazy {
    Firebase.ai.generativeModel(
      modelName = EngineConfig.model_name,
      generationConfig =
        generationConfig {
          maxOutputTokens = EngineConfig.max_output_tokens
          responseMimeType = "application/json"
          responseSchema = sceneResponseSchema
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
        },
      systemInstruction = content { text(instructionsText) },
    )
  }

  private val freeTextModel by lazy {
    Firebase.ai.generativeModel(
      modelName = EngineConfig.model_name,
      generationConfig =
        generationConfig {
          maxOutputTokens = EngineConfig.max_output_tokens
          responseMimeType = "application/json"
          responseSchema = freeTextResponseSchema
          thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
        },
      systemInstruction = content { text(instructionsText) },
    )
  }

  override suspend fun requestScene(
    state: GameState,
    remainingCalls: Int,
    onModelAttempt: () -> Unit,
  ): SceneEndpointResult =
    withContext(Dispatchers.IO) {
      val fallback =
        if (state.pendingAdultSupportScene) {
          MockGameRepository.getAdultSupportScene(state.year, state.chapter, state.week)
        } else {
          MockGameRepository.getFallbackSceneForWeek(state.year, state.chapter, state.week)
        }

      if (remainingCalls <= 0) {
        return@withContext SceneEndpointResult(
          scene = fallback,
          usedFallback = true,
          retried = false,
          statusMessage = "/api/scene · Όριο (${EngineConfig.max_calls_per_session}) · Fallback",
          errorMessage = "Session API call limit reached (${EngineConfig.max_calls_per_session}).",
        )
      }

      val prompt = buildScenePrompt(state)
      onModelAttempt()

      return@withContext try {
        val parsed =
          withTimeout(ENGINE_TIMEOUT_MS) {
            val response = sceneModel.generateContent(prompt)
            val rawText = response.text ?: throw IllegalStateException("Empty model response")
            InstructionsJsonParser.parseAndValidateScene(rawText, state)
          }
        SceneEndpointResult(
          scene = parsed,
          usedFallback = false,
          retried = false,
          statusMessage = "/api/scene · OK",
          errorMessage = null,
        )
      } catch (e: TimeoutCancellationException) {
        val msg = "Timeout (12s) requesting /api/scene for week ${state.week}"
        Log.e(TAG, msg, e)
        SceneEndpointResult(
          scene = fallback,
          usedFallback = true,
          retried = false,
          statusMessage = "/api/scene · Timeout -> Fallback εβδ. ${state.week}",
          errorMessage = msg,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (t: Throwable) {
        val msg = "/api/scene error: ${t::class.simpleName ?: "Error"}: ${t.message ?: "Unknown error"}"
        Log.e(TAG, msg, t)
        SceneEndpointResult(
          scene = fallback,
          usedFallback = true,
          retried = false,
          statusMessage = "/api/scene · Fallback εβδ. ${state.week}",
          errorMessage = msg,
        )
      }
    }

  override suspend fun classifyFreeText(
    state: GameState,
    freeText: String,
    remainingCalls: Int,
    onModelAttempt: () -> Unit,
  ): FreeTextEndpointResult =
    withContext(Dispatchers.IO) {
      val fallback = fallbackFreeTextClassification(freeText)

      if (remainingCalls <= 0) {
        return@withContext FreeTextEndpointResult(
          classification = fallback,
          usedFallback = true,
          retried = false,
          statusMessage = "/api/free-text · Όριο · Fallback",
          errorMessage = "Session API call limit reached (${EngineConfig.max_calls_per_session}).",
        )
      }

      val prompt = buildFreeTextPrompt(state, freeText)
      onModelAttempt()

      return@withContext try {
        val parsed =
          withTimeout(ENGINE_TIMEOUT_MS) {
            val response = freeTextModel.generateContent(prompt)
            val rawText =
              response.text ?: throw IllegalStateException("Empty free-text response")
            InstructionsJsonParser.parseAndValidateFreeText(rawText)
          }
        FreeTextEndpointResult(
          classification = parsed,
          usedFallback = false,
          retried = false,
          statusMessage = "/api/free-text · OK",
          errorMessage = null,
        )
      } catch (e: TimeoutCancellationException) {
        val msg = "Timeout (12s) requesting /api/free-text"
        Log.e(TAG, msg, e)
        FreeTextEndpointResult(
          classification = fallback,
          usedFallback = true,
          retried = false,
          statusMessage = "/api/free-text · Timeout -> Fallback",
          errorMessage = msg,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (t: Throwable) {
        val msg =
          "/api/free-text error: ${t::class.simpleName ?: "Error"}: ${t.message ?: "Unknown error"}"
        Log.e(TAG, msg, t)
        FreeTextEndpointResult(
          classification = fallback,
          usedFallback = true,
          retried = false,
          statusMessage = "/api/free-text · Fallback",
          errorMessage = msg,
        )
      }
    }

  private fun buildProfileJson(state: GameState): JSONObject {
    val profile = state.player
    val orderedAnswers =
      (1..5).map { idx ->
        (profile.introAnswers[idx] ?: profile.answers.getOrElse(idx - 1) { "" }).ifBlank { "" }
      }
    return JSONObject().apply {
      put("profile", profile.profileType)
      put("goal", profile.goal)
      put("goal_unsure", profile.goalUnsure)
      put("q1", orderedAnswers[0])
      put("q2", orderedAnswers[1])
      put("q3", orderedAnswers[2])
      put("q4", orderedAnswers[3])
      put("q5", orderedAnswers[4])
      put("answers", JSONArray(orderedAnswers))
      put("traits", JSONArray(profile.traits))
    }
  }

  private fun buildStateJson(state: GameState): JSONObject {
    // Section 2 JSON without any personal data fields (no name, email, address, school name)
    val playerJson = buildProfileJson(state)
    val profileJson = buildProfileJson(state)
    val barsJson =
      JSONObject().apply {
        LifeAxis.entries.forEach { axis -> put(axis.jsonKey, state.bars.valueOf(axis)) }
      }
    val habitsJson =
      JSONObject().apply {
        state.habits.values.forEach { h ->
          put(
            h.id,
            JSONObject().apply {
              put("count", h.count)
              put("active", h.active)
            },
          )
        }
      }
    val seedsJson =
      JSONArray().apply {
        state.seeds.filter { it.triggered }.forEach { s ->
          put(
            JSONObject().apply {
              put("id", s.id)
              put("trigger_day", s.triggerDay)
              put("condition", s.condition)
              put("scene", s.scene)
            }
          )
        }
      }
    val recordJson =
      JSONObject().apply {
        put("theft_caught", state.record.theftCaught)
        put("admitted", state.record.admitted)
      }

    return JSONObject().apply {
      put("player", playerJson)
      put("profile", profileJson)
      put("day", state.day)
      put("year", state.year)
      put("chapter", state.chapter)
      put("week", state.week)
      put("bars", barsJson)
      put("habits", habitsJson)
      put("seeds", seedsJson)
      put("branch", state.branch ?: "")
      put("record", recordJson)
      put("history_summary", state.historySummary)
    }
  }

  private fun buildScenePrompt(state: GameState): String {
    val adultPrompt =
      if (state.pendingAdultSupportScene) {
        "ΥΠΟΧΡΕΩΤΙΚΟΣ ΚΑΝΟΝΑΣ 1.7: Η Ευτυχία έμεινε κάτω από 30 για 2 εβδομάδες (ή υπήρξε ανησυχία). Η σκηνή ΠΡΕΠΕΙ να προσφέρει επαφή με έμπιστο ενήλικα."
      } else {
        ""
      }
    return """
      ENDPOINT: /api/scene
      allowed_bar_delta_range: [-8, 8] (κάθε επιλογή αγγίζει 1 ή 2 μπάρες)
      $adultPrompt
      state: ${buildStateJson(state)}
      Επίστρεψε αυστηρά JSON του τμήματος 11 με 3 επιλογές στα ελληνικά.
    """.trimIndent()
  }

  private fun buildFreeTextPrompt(state: GameState, freeText: String): String {
    return """
      ENDPOINT: /api/free-text
      allowed_bar_delta_range: [-15, 12]
      current_scene: ${state.currentScene.text}
      state: ${buildStateJson(state)}
      player_free_text: "$freeText"
      Επίστρεψε αυστηρά JSON του τμήματος 11 (category, bar_changes, reason, safety_flag).
    """.trimIndent()
  }
}

object InstructionsJsonParser {

  private val barKeyMap = LifeAxis.entries.associateBy { it.jsonKey }

  fun parseAndValidateScene(rawJson: String, state: GameState): SceneData {
    val root = JSONObject(rawJson)
    val sceneId = root.getString("scene_id").trim()
    val text = root.getString("text").trim()
    require(sceneId.isNotEmpty() && text.isNotEmpty()) { "Missing scene_id or text" }

    val choicesArr = root.getJSONArray("choices")
    require(choicesArr.length() == 3) { "Expected exactly 3 choices" }

    val choices =
      (0 until choicesArr.length()).map { idx ->
        val obj = choicesArr.getJSONObject(idx)
        val id = obj.optString("id", "c${idx + 1}").trim().ifEmpty { "c${idx + 1}" }
        val label = obj.getString("label").trim()
        val category = obj.getString("category").trim()
        require(label.isNotEmpty() && category.isNotEmpty()) { "Missing choice label/category" }

        val effectsObj = obj.getJSONObject("effects")
        val effectRanges = mutableMapOf<LifeAxis, IntRange>()
        effectsObj.keys().forEach { key ->
          val axis = barKeyMap[key]
          if (axis != null && !effectsObj.isNull(key)) {
            val rangeArr = effectsObj.getJSONObject(key).getJSONArray("range")
            if (rangeArr.length() >= 2) {
              val rawMin = rangeArr.getInt(0).coerceIn(-8, 8)
              val rawMax = rangeArr.getInt(1).coerceIn(-8, 8)
              val lo = minOf(rawMin, rawMax)
              val hi = maxOf(rawMin, rawMax)
              effectRanges[axis] = lo..hi
            }
          }
        }

        val riskObj = obj.getJSONObject("risk")
        val rawProb = riskObj.getDouble("probability")
        val normalizedProb = if (rawProb > 1.0) (rawProb / 100.0) else rawProb
        val severity = riskObj.getInt("severity").coerceIn(1, 5)
        val consequence = riskObj.optString("consequence", "").trim()

        ChoiceOption(
          id = id,
          label = label,
          category = category,
          effectRanges = effectRanges,
          risk =
            ChoiceRisk(
              probability = normalizedProb.coerceIn(0.0, 1.0),
              severityScore = severity,
              consequence = consequence,
            ),
        )
      }

    val freeTextEnabled = root.optBoolean("free_text_enabled", true)

    val seedsToAdd = mutableListOf<StorySeed>()
    val seedsArr = root.optJSONArray("seeds_to_add")
    if (seedsArr != null) {
      for (i in 0 until seedsArr.length()) {
        val sObj = seedsArr.optJSONObject(i) ?: continue
        val sId = sObj.optString("id", "").trim()
        if (sId.isNotEmpty()) {
          seedsToAdd +=
            StorySeed(
              id = sId,
              triggerDay = sObj.optInt("trigger_day", state.day + 7),
              condition = sObj.optString("condition", "always"),
              scene = sObj.optString("scene", ""),
            )
        }
      }
    }

    val habitUpdates = mutableMapOf<String, Int>()
    val habitObj = root.optJSONObject("habit_updates")
    if (habitObj != null) {
      habitObj.keys().forEach { key ->
        if (!habitObj.isNull(key)) {
          habitUpdates[key] = habitObj.getInt(key).coerceIn(-1, 1)
        }
      }
    }

    val safetyFlag =
      if (root.has("safety_flag") && !root.isNull("safety_flag")) {
        root.getString("safety_flag").trim().takeIf { it.isNotEmpty() && it != "null" }
      } else {
        null
      }

    return SceneData(
      sceneId = sceneId,
      tag = "Κεφ. ${state.chapter} · Εβδ. ${state.week}",
      title = "Εβδομάδα ${state.week}",
      text = text,
      choices = choices,
      freeTextEnabled = freeTextEnabled,
      seedsToAdd = seedsToAdd,
      habitUpdates = habitUpdates,
      safetyFlag = safetyFlag,
    )
  }

  fun parseAndValidateFreeText(rawJson: String): FreeTextClassification {
    val root = JSONObject(rawJson)
    val category = root.getString("category").trim()
    require(category.isNotEmpty()) { "Missing category" }
    val reason = root.getString("reason").trim()
    require(reason.isNotEmpty()) { "Missing reason" }

    val changesObj = root.getJSONObject("bar_changes")
    val barChanges = mutableMapOf<LifeAxis, Int>()
    changesObj.keys().forEach { key ->
      val axis = barKeyMap[key]
      if (axis != null && !changesObj.isNull(key)) {
        barChanges[axis] = changesObj.getInt(key).coerceIn(-15, 12)
      }
    }

    val safetyFlag =
      if (root.has("safety_flag") && !root.isNull("safety_flag")) {
        root.getString("safety_flag").trim().takeIf { it.isNotEmpty() && it != "null" }
      } else {
        null
      }

    return FreeTextClassification(
      category = category,
      barChanges = barChanges,
      reason = reason,
      safetyFlag = safetyFlag,
    )
  }
}

fun fallbackFreeTextClassification(freeText: String): FreeTextClassification {
  val lower = freeText.lowercase()
  // Safety check in fallback as well (Section 1.6)
  val safetyKeywords = listOf("αυτοκτον", "αυτοτραυμ", "να πεθάνω", "δεν αντέχω άλλο", "θέλω να εξαφανιστώ")
  if (safetyKeywords.any { it in lower }) {
    return FreeTextClassification(
      category = "ζήτηση βοήθειας",
      barChanges = mapOf(LifeAxis.FAMILY to 5, LifeAxis.HAPPINESS to 3),
      reason = "Είναι σημαντικό να μιλήσεις με έναν ενήλικα που εμπιστεύεσαι.",
      safetyFlag = "self_harm_support",
    )
  }

  val category =
    when {
      "βοήθ" in lower || "μαμά" in lower || "μπαμπ" in lower || "γον" in lower || "σύμβουλ" in lower ->
        "ζήτηση βοήθειας"
      "αλήθ" in lower || "ειλικρ" in lower || "παραδέχ" in lower -> "ειλικρινής εξομολόγηση"
      "ψέμ" in lower || "κρύβ" in lower -> "ψέμα"
      "φεύγ" in lower || "αποχωρ" in lower || "μόν" in lower -> "αποχώρηση"
      "μαλών" in lower || "τσακ" in lower -> "αντιπαράθεση"
      "τολμ" in lower || "ρίσκ" in lower -> "ρίσκο"
      else -> "παράδοση σε πίεση"
    }

  val changes =
    when (category) {
      "ζήτηση βοήθειας" -> mapOf(LifeAxis.FAMILY to 6, LifeAxis.HAPPINESS to 4)
      "ειλικρινής εξομολόγηση" ->
        mapOf(LifeAxis.FRIENDSHIPS to 4, LifeAxis.FAMILY to 3, LifeAxis.HAPPINESS to 3)
      "ψέμα" -> mapOf(LifeAxis.FRIENDSHIPS to -6, LifeAxis.HAPPINESS to -3)
      "αποχώρηση" -> mapOf(LifeAxis.FRIENDSHIPS to -2, LifeAxis.HEALTH to 2)
      "αντιπαράθεση" -> mapOf(LifeAxis.FRIENDSHIPS to -4, LifeAxis.HAPPINESS to -2)
      "ρίσκο" -> mapOf(LifeAxis.HAPPINESS to 2, LifeAxis.CAREER_SCHOOL to -3)
      else -> mapOf(LifeAxis.FRIENDSHIPS to 2, LifeAxis.HAPPINESS to -1)
    }

  return FreeTextClassification(
    category = category,
    barChanges = changes,
    reason = "Κατηγορία «$category» βάσει της απάντησής σου.",
    safetyFlag = null,
  )
}
