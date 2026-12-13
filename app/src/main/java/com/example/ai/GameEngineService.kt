package com.example.ai

import android.content.Context
import android.util.Log
import com.example.config.EngineConfig
import com.example.data.MockGameRepository
import com.example.model.ChoiceOption
import com.example.model.ChoiceRisk
import com.example.model.GameState
import com.example.model.LifeAxis
import com.example.model.SceneData
import com.example.model.StorySeed
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "GameEngineService"
private const val INSTRUCTIONS_ASSET = "consequences_ai_studio_instructions_aaf56c22.md"
const val ENGINE_TIMEOUT_MS = 12_000L
private const val FALLBACK_MODEL_TIMEOUT_MS = 8_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES =
  listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
  )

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
 * using `consequences_ai_studio_instructions_aaf56c22.md` verbatim as systemInstruction,
 * streaming JSON responses with primary (`gemini-4-hydrogen`, LOW) -> fallback
 * (`gemini-3.5-flash-lite`, MINIMAL) transient failover.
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
              description = "Exactly 4 choices, including at least one clearly negative/negligent option",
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
          "reason" to Schema.string("Short Greek explanation of the choice consequence"),
          "safety_flag" to Schema.string(nullable = true),
        ),
      optionalProperties = listOf("safety_flag"),
    )
  }

  private fun createModel(
    modelName: String,
    level: ThinkingLevel,
    schema: Schema,
  ): GenerativeModel =
    Firebase.ai.generativeModel(
      modelName = modelName,
      generationConfig =
        generationConfig {
          maxOutputTokens = EngineConfig.max_output_tokens
          responseMimeType = "application/json"
          responseSchema = schema
          thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
      systemInstruction = content { text(instructionsText) },
    )

  // Primary models: gemini-4-hydrogen requires ThinkingLevel.LOW or higher (never MINIMAL).
  private val primarySceneModel by lazy {
    createModel(EngineConfig.model_name, ThinkingLevel.LOW, sceneResponseSchema)
  }
  private val fallbackSceneModel by lazy {
    createModel(EngineConfig.fallback_model_name, ThinkingLevel.MINIMAL, sceneResponseSchema)
  }

  private val primaryFreeTextModel by lazy {
    createModel(EngineConfig.model_name, ThinkingLevel.LOW, freeTextResponseSchema)
  }
  private val fallbackFreeTextModel by lazy {
    createModel(EngineConfig.fallback_model_name, ThinkingLevel.MINIMAL, freeTextResponseSchema)
  }

  private fun isTransientAiFailure(t: Throwable): Boolean {
    if (t is RequestTimeoutException || t is QuotaExceededException) return true
    if (t is ServerException) {
      val msg = t.message.orEmpty().lowercase()
      if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
        return false
      }
      return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
        TRANSIENT_SERVER_ERROR_PHRASES.any { it in msg }
    }
    return false
  }

  private suspend fun <T> runWithFailover(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    onAttempt: () -> Unit,
    parse: (String) -> T,
    prompt: String,
  ): Pair<T, Boolean> {
    suspend fun streamAndParse(model: GenerativeModel): T {
      val buffer = StringBuilder()
      model.generateContentStream(prompt).collect { chunk ->
        val delta = chunk.text
        if (!delta.isNullOrEmpty()) {
          buffer.append(delta)
        }
      }
      val raw = buffer.toString().trim()
      if (raw.isBlank()) throw IllegalStateException("Empty streamed model response")
      return parse(raw)
    }

    onAttempt()
    try {
      val parsed = withTimeout(ENGINE_TIMEOUT_MS) { streamAndParse(primary) }
      return parsed to false
    } catch (e: TimeoutCancellationException) {
      currentCoroutineContext().ensureActive()
      Log.w(TAG, "Primary model timed out after ${ENGINE_TIMEOUT_MS}ms; failing over", e)
    } catch (e: CancellationException) {
      throw e
    } catch (t: Throwable) {
      if (!isTransientAiFailure(t)) {
        throw t
      }
      Log.w(TAG, "Primary model hit transient failure; failing over", t)
    }

    onAttempt()
    val fallbackParsed = withTimeout(FALLBACK_MODEL_TIMEOUT_MS) { streamAndParse(fallback) }
    return fallbackParsed to true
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
          MockGameRepository.getFallbackSceneForWeek(
            year = state.year,
            chapter = state.chapter,
            week = state.week,
            sceneInWeek = state.sceneInWeek,
            usedSceneIds = state.recentSceneIds.toSet(),
          )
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

      return@withContext try {
        val (parsed, usedLiteFailover) =
          runWithFailover(
            primary = primarySceneModel,
            fallback = fallbackSceneModel,
            onAttempt = onModelAttempt,
            parse = { raw -> InstructionsJsonParser.parseAndValidateScene(raw, state) },
            prompt = prompt,
          )
        SceneEndpointResult(
          scene = parsed,
          usedFallback = false,
          retried = usedLiteFailover,
          statusMessage =
            if (usedLiteFailover) "/api/scene · OK (Failover)" else "/api/scene · OK",
          errorMessage = null,
        )
      } catch (e: TimeoutCancellationException) {
        val msg = "Timeout requesting /api/scene for ${state.year} C${state.chapter} W${state.week}"
        Log.e(TAG, msg, e)
        SceneEndpointResult(
          scene = fallback,
          usedFallback = true,
          retried = true,
          statusMessage = "/api/scene · Timeout -> Fallback εβδ. ${state.week}",
          errorMessage = msg,
        )
      } catch (e: CancellationException) {
        throw e
      } catch (t: Throwable) {
        val msg =
          "/api/scene error: ${t::class.simpleName ?: "Error"}: ${t.message ?: "Unknown error"}"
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

      return@withContext try {
        val (parsed, usedLiteFailover) =
          runWithFailover(
            primary = primaryFreeTextModel,
            fallback = fallbackFreeTextModel,
            onAttempt = onModelAttempt,
            parse = { raw -> InstructionsJsonParser.parseAndValidateFreeText(raw) },
            prompt = prompt,
          )
        FreeTextEndpointResult(
          classification = parsed,
          usedFallback = false,
          retried = usedLiteFailover,
          statusMessage =
            if (usedLiteFailover) "/api/free-text · OK (Failover)" else "/api/free-text · OK",
          errorMessage = null,
        )
      } catch (e: TimeoutCancellationException) {
        val msg = "Timeout requesting /api/free-text"
        Log.e(TAG, msg, e)
        FreeTextEndpointResult(
          classification = fallback,
          usedFallback = true,
          retried = true,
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
      put("scene_in_week", state.sceneInWeek)
      put("turn", state.turnCount)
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
    val chapterFocus = MockGameRepository.chapterThemeSummary(state.year, state.chapter, state.week)
    val panhellenicInfo =
      if (state.year != "A" || state.chapter == 8) {
        val (lo, hi) = MockGameRepository.calculatePanhellenicRange(state)
        "Εκτιμώμενο εύρος Πανελλαδικών (τμήμα 9.5): $lo% έως $hi%."
      } else {
        ""
      }
    val recentAvoidance =
      if (state.recentSceneSummaries.isNotEmpty()) {
        "ΑΠΑΓΟΡΕΥΕΤΑΙ να επαναλάβεις ή να μοιάζεις με τις πρόσφατες σκηνές: ${state.recentSceneSummaries.joinToString(" | ")}"
      } else {
        ""
      }

    return """
      ENDPOINT: /api/scene
      allowed_bar_delta_range: [-8, 8] (κάθε επιλογή αγγίζει 1 ή 2 μπάρες)
      chapter_focus: $chapterFocus (σκηνή ${state.sceneInWeek})
      $panhellenicInfo
      $adultPrompt
      $recentAvoidance
      state: ${buildStateJson(state)}
      Γράψε ΝΕΑ, πρωτότυπη σκηνή 3–5 προτάσεων στα ελληνικά (β' ενικό) με ΑΚΡΙΒΩΣ 4 επιλογές: 3 ρεαλιστικές/θετικές ή ουδέτερες επιλογές ΚΑΙ 1 ξεκάθαρα αρνητική/αμελή επιλογή (π.χ. «Δεν διαβάζω καθόλου», «Το αγνοώ», «Λέω ψέματα» με αρνητικά effects). (JSON τμήματος 11)
    """.trimIndent()
  }

  private fun buildFreeTextPrompt(state: GameState, freeText: String): String {
    val presetChoices =
      state.currentScene.choices.mapIndexed { idx, c -> "${idx + 1}. ${c.label}" }.joinToString(" | ")
    return """
      ENDPOINT: /api/free-text
      allowed_bar_delta_range: [-15, 12]
      current_scene: ${state.currentScene.text}
      preset_choices: $presetChoices
      state: ${buildStateJson(state)}
      player_free_text: "$freeText"
      Οδηγία: Η παίχτρια έγραψε δική της εναλλακτική επιλογή αντί για τις έτοιμες.
      Κατηγοριοποίησέ την σε μία από τις 7 ενεργές κατηγορίες (ψέμα, αντιπαράθεση, ζήτηση βοήθειας, αποχώρηση, ρίσκο, ειλικρινής εξομολόγηση, παράδοση σε πίεση).
      Χρησιμοποίησε «άσχετο» ΜΟΝΟ αν το κείμενο είναι ασυνάρτητο ή εντελώς εκτός θέματος.
      Δώσε ρεαλιστικές αλλαγές στις μπάρες (`bar_changes`) και σύντομη αιτιολόγηση (`reason`) στα ελληνικά.
    """.trimIndent()
  }
}

object InstructionsJsonParser {

  private val barKeyMap = LifeAxis.entries.associateBy { it.jsonKey }

  fun parseAndValidateScene(rawJson: String, state: GameState): SceneData {
    val root = JSONObject(rawJson)
    val baseId = "scene_${state.year}_${state.chapter}_${state.week}_s${state.sceneInWeek}"
    val rawSceneId = root.optString("scene_id", baseId).trim().ifEmpty { baseId }
    val sceneId =
      if (rawSceneId in state.recentSceneIds) "${rawSceneId}_t${state.turnCount}" else rawSceneId
    val text = root.getString("text").trim()
    require(text.isNotEmpty()) { "Missing scene text" }

    val choicesArr = root.getJSONArray("choices")
    require(choicesArr.length() >= 3) { "Expected at least 3 choices, got ${choicesArr.length()}" }

    val parsedChoices =
      (0 until minOf(4, choicesArr.length())).map { idx ->
        val obj = choicesArr.getJSONObject(idx)
        val id = obj.optString("id", "c${idx + 1}").trim().ifEmpty { "c${idx + 1}" }
        val label = obj.getString("label").trim()
        val category = obj.optString("category", "Επιλογή").trim().ifEmpty { "Επιλογή" }
        require(label.isNotEmpty()) { "Missing choice label" }

        val effectsObj = obj.optJSONObject("effects")
        val effectRanges = mutableMapOf<LifeAxis, IntRange>()
        if (effectsObj != null) {
          effectsObj.keys().forEach { key ->
            val axis = barKeyMap[key]
            if (axis != null && !effectsObj.isNull(key)) {
              val rangeArr = effectsObj.optJSONObject(key)?.optJSONArray("range")
              if (rangeArr != null && rangeArr.length() >= 2) {
                val rawMin = rangeArr.getInt(0).coerceIn(-8, 8)
                val rawMax = rangeArr.getInt(1).coerceIn(-8, 8)
                val lo = minOf(rawMin, rawMax)
                val hi = maxOf(rawMin, rawMax)
                effectRanges[axis] = lo..hi
              }
            }
          }
        }
        if (effectRanges.isEmpty()) {
          effectRanges[LifeAxis.HAPPINESS] = 1..3
        }

        val riskObj = obj.optJSONObject("risk")
        val rawProb = riskObj?.optDouble("probability", 0.15) ?: 0.15
        val normalizedProb = if (rawProb > 1.0) (rawProb / 100.0) else rawProb
        val severity = (riskObj?.optInt("severity", 1) ?: 1).coerceIn(1, 5)
        val consequence = riskObj?.optString("consequence", "")?.trim().orEmpty()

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
      }.toMutableList()

    // Ensure every scene ALWAYS has 4 choices and at least one clearly negative option.
    val negativeFallback =
      ChoiceOption(
        id = "c4_neg",
        label = "Δεν διαβάζω και αδιαφορώ για τις συνέπειες",
        category = "Ρίσκο",
        effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to -6..-3, LifeAxis.HAPPINESS to -3..-1),
        risk =
          ChoiceRisk(
            probability = 0.70,
            severityScore = 3,
            consequence = "Η αδιαφορία αφήνει πίσω τους στόχους σου.",
          ),
      )

    if (parsedChoices.size < 4) {
      while (parsedChoices.size < 4) {
        val nextIdx = parsedChoices.size + 1
        parsedChoices +=
          if (nextIdx == 4) {
            negativeFallback
          } else {
            negativeFallback.copy(id = "c$nextIdx")
          }
      }
    } else if (parsedChoices.none { opt -> opt.effectRanges.values.any { it.first < 0 } }) {
      parsedChoices[3] = negativeFallback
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
          habitUpdates[key] = habitObj.optInt(key, 0).coerceIn(-1, 1)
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
      tag = "Κεφ. ${state.chapter} · Εβδ. ${state.week} · #${state.sceneInWeek}",
      title = MockGameRepository.chapterTitleFor(state.year, state.chapter, state.week),
      text = text,
      choices = parsedChoices,
      freeTextEnabled = freeTextEnabled,
      seedsToAdd = seedsToAdd,
      habitUpdates = habitUpdates,
      safetyFlag = safetyFlag,
    )
  }

  fun parseAndValidateFreeText(rawJson: String): FreeTextClassification {
    val root = JSONObject(rawJson)
    val category = root.getString("category").trim().lowercase()
    require(category.isNotEmpty()) { "Missing category" }
    val reason = root.getString("reason").trim()
    require(reason.isNotEmpty()) { "Missing reason" }

    val changesObj = root.optJSONObject("bar_changes")
    val barChanges = mutableMapOf<LifeAxis, Int>()
    if (changesObj != null) {
      changesObj.keys().forEach { key ->
        val axis = barKeyMap[key]
        if (axis != null && !changesObj.isNull(key)) {
          barChanges[axis] = changesObj.optInt(key, 0).coerceIn(-15, 12)
        }
      }
    }

    if (barChanges.isEmpty() && category != "άσχετο") {
      barChanges.putAll(defaultBarChangesForCategory(category))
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

private fun defaultBarChangesForCategory(category: String): Map<LifeAxis, Int> =
  when (category.lowercase()) {
    "ζήτηση βοήθειας" -> mapOf(LifeAxis.FAMILY to 5, LifeAxis.HAPPINESS to 3)
    "ειλικρινής εξομολόγηση" ->
      mapOf(LifeAxis.FRIENDSHIPS to 4, LifeAxis.FAMILY to 3, LifeAxis.HAPPINESS to 3)
    "ψέμα" -> mapOf(LifeAxis.FRIENDSHIPS to -5, LifeAxis.HAPPINESS to -3)
    "αποχώρηση" -> mapOf(LifeAxis.FRIENDSHIPS to -2, LifeAxis.HEALTH to 3)
    "αντιπαράθεση" -> mapOf(LifeAxis.FRIENDSHIPS to -4, LifeAxis.HAPPINESS to -2)
    "ρίσκο" -> mapOf(LifeAxis.HAPPINESS to 2, LifeAxis.CAREER_SCHOOL to -3)
    else -> mapOf(LifeAxis.FRIENDSHIPS to 2, LifeAxis.HAPPINESS to 1)
  }

fun fallbackFreeTextClassification(freeText: String): FreeTextClassification {
  val lower = freeText.lowercase().trim()
  // Safety check in fallback as well (Section 1.6)
  val safetyKeywords =
    listOf("αυτοκτον", "αυτοτραυμ", "να πεθάνω", "δεν αντέχω άλλο", "θέλω να εξαφανιστώ")
  if (safetyKeywords.any { it in lower }) {
    return FreeTextClassification(
      category = "ζήτηση βοήθειας",
      barChanges = mapOf(LifeAxis.FAMILY to 5, LifeAxis.HAPPINESS to 3),
      reason = "Είναι σημαντικό να μιλήσεις με έναν ενήλικα που εμπιστεύεσαι.",
      safetyFlag = "self_harm_support",
    )
  }

  return when {
    listOf("βοήθ", "μαμά", "μπαμπ", "γον", "σύμβουλ", "καθηγητ", "δάσκαλ", "ενήλικ")
      .any { it in lower } ->
      FreeTextClassification(
        category = "ζήτηση βοήθειας",
        barChanges = mapOf(LifeAxis.FAMILY to 6, LifeAxis.HAPPINESS to 4),
        reason = "Ζητάς στήριξη από κάποιον που εμπιστεύεσαι και μοιράζεσαι το βάρος.",
        safetyFlag = null,
      )

    listOf("αλήθ", "ειλικρ", "παραδέχ", "εξηγ", "συγγνώμ", "λέω τι", "μιλάω ήρεμα")
      .any { it in lower } ->
      FreeTextClassification(
        category = "ειλικρινής εξομολόγηση",
        barChanges = mapOf(LifeAxis.FRIENDSHIPS to 4, LifeAxis.FAMILY to 3, LifeAxis.HAPPINESS to 3),
        reason = "Η ειλικρινής στάση σου χτίζει εμπιστοσύνη.",
        safetyFlag = null,
      )

    listOf("διαβάζ", "μελετ", "μάθημ", "σχολ", "εργασ", "πρόγραμ", "τεστ", "εξετάσ")
      .any { it in lower } ->
      FreeTextClassification(
        category = "ειλικρινής εξομολόγηση",
        barChanges = mapOf(LifeAxis.CAREER_SCHOOL to 5, LifeAxis.HAPPINESS to 1),
        reason = "Επενδύεις χρόνο στη μελέτη και στους στόχους σου.",
        safetyFlag = null,
      )

    listOf("κοιμ", "ύπν", "ξεκούρ", "σπίτι", "κλείνω το κινητ", "υγεία", "γυμναστ", "προπόν")
      .any { it in lower } ->
      FreeTextClassification(
        category = "αποχώρηση",
        barChanges = mapOf(LifeAxis.HEALTH to 5, LifeAxis.HAPPINESS to 2),
        reason = "Φροντίζεις την ξεκούραση και την ισορροπία σου.",
        safetyFlag = null,
      )

    listOf("χρήμ", "λεφτ", "οικονομ", "χαρτζιλ", "αποταμι", "δουλει")
      .any { it in lower } ->
      FreeTextClassification(
        category = "αποχώρηση",
        barChanges = mapOf(LifeAxis.MONEY to 4, LifeAxis.HAPPINESS to 1),
        reason = "Κρατάς μέτρο και προστατεύεις τα οικονομικά σου.",
        safetyFlag = null,
      )

    listOf("ψέμ", "κρύβ", "δικαιολογ", "δεν λέω")
      .any { it in lower } ->
      FreeTextClassification(
        category = "ψέμα",
        barChanges = mapOf(LifeAxis.FRIENDSHIPS to -5, LifeAxis.FAMILY to -4, LifeAxis.HAPPINESS to -2),
        reason = "Αποφεύγεις τη δύσκολη συζήτηση τώρα, αλλά δημιουργείς απόσταση.",
        safetyFlag = null,
      )

    listOf("φεύγ", "αποχωρ", "μόν", "όχι", "αρν", "αλλάζω παρέα")
      .any { it in lower } ->
      FreeTextClassification(
        category = "αποχώρηση",
        barChanges = mapOf(LifeAxis.FRIENDSHIPS to -2, LifeAxis.HEALTH to 3),
        reason = "Κάνεις ένα βήμα πίσω για να προστατέψεις τον εαυτό σου.",
        safetyFlag = null,
      )

    listOf("μαλών", "τσακ", "φωνάζ", "θύμ", "βρίζ", "αντιδρ")
      .any { it in lower } ->
      FreeTextClassification(
        category = "αντιπαράθεση",
        barChanges = mapOf(LifeAxis.FRIENDSHIPS to -4, LifeAxis.HAPPINESS to -2),
        reason = "Η έντονη αντίδραση φέρνει τριβή στις σχέσεις.",
        safetyFlag = null,
      )

    listOf("τολμ", "ρίσκ", "πάρτι", "ποτό", "τσιγάρ", "κλέβ", "δοκιμάζ", "πάω μαζί τους")
      .any { it in lower } ->
      FreeTextClassification(
        category = "ρίσκο",
        barChanges = mapOf(LifeAxis.FRIENDSHIPS to 2, LifeAxis.HEALTH to -3, LifeAxis.CAREER_SCHOOL to -2),
        reason = "Μπαίνεις σε μια ριψοκίνδυνη επιλογή που μπορεί να έχει συνέπειες.",
        safetyFlag = null,
      )

    else ->
      FreeTextClassification(
        category = "ειλικρινής εξομολόγηση",
        barChanges = mapOf(LifeAxis.HAPPINESS to 2, LifeAxis.FRIENDSHIPS to 2),
        reason = "Ακολουθείς τον δικό σου τρόπο αντιμετώπισης στη σκηνή.",
        safetyFlag = null,
      )
  }
}
