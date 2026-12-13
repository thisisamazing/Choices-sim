package com.example.data

import com.example.config.EngineConfig
import com.example.model.AppScreen
import com.example.model.ChoiceOption
import com.example.model.ChoiceRisk
import com.example.model.EndingProfile
import com.example.model.EpilogueSnapshot
import com.example.model.FutureOutlook
import com.example.model.GameState
import com.example.model.Habit
import com.example.model.IntroOption
import com.example.model.IntroQuestion
import com.example.model.LifeAxis
import com.example.model.LifeBars
import com.example.model.PlayerProfile
import com.example.model.PlayerRecord
import com.example.model.SceneData
import com.example.model.StorySeed

object MockGameRepository {

  private const val UNSURE_LABEL = "Δεν είμαι σίγουρη"

  fun createInitialGameState(sessionSeed: Long = System.currentTimeMillis()): GameState {
    // Section 3: initial bar value is 50 (with up to +/-5 adjustments from intro answers)
    val initialBars = LifeBars(LifeAxis.entries.associateWith { 50 })

    // Section 2 & 4.2: exact habits with counters and thresholds
    val initialHabits =
      mapOf(
        "study_routine" to
          Habit(
            id = "study_routine",
            name = "Μελέτη",
            category = "Καριέρα/Σχολείο",
            count = 0,
            threshold = 3,
          ),
        "sleep_debt" to
          Habit(
            id = "sleep_debt",
            name = "Έλλειψη ύπνου",
            category = "Υγεία",
            count = 0,
            threshold = 5,
          ),
        "late_phone" to
          Habit(
            id = "late_phone",
            name = "Κινητό τη νύχτα",
            category = "Υγεία",
            count = 0,
            threshold = 5,
          ),
        "lying" to
          Habit(
            id = "lying",
            name = "Ψέματα",
            category = "Οικογένεια",
            count = 0,
            threshold = 4,
          ),
        "copying" to
          Habit(
            id = "copying",
            name = "Αντιγραφή",
            category = "Καριέρα/Σχολείο",
            count = 0,
            threshold = 2,
          ),
        "overspending" to
          Habit(
            id = "overspending",
            name = "Υπερβολικά έξοδα",
            category = "Χρήματα",
            count = 0,
            threshold = 2,
          ),
        "substance_use" to
          Habit(
            id = "substance_use",
            name = "Αλκοόλ / τσιγάρο",
            category = "Υγεία",
            count = 0,
            threshold = 3,
          ),
        "theft" to
          Habit(
            id = "theft",
            name = "Κλοπή",
            category = "Οικογένεια",
            count = 0,
            threshold = 2,
          ),
      )

    val initialSeeds =
      listOf(
        StorySeed(
          id = "seed_first_week",
          triggerDay = 1,
          condition = "always",
          scene = "Πρώτη εβδομάδα στο νέο σχολείο (Κεφάλαιο 1).",
          triggered = true,
        )
      )

    val defaultProfile = PlayerProfile(profileType = "fictional", goal = "", goalUnsure = false)
    return GameState(
      screen = AppScreen.INTRO,
      introStep = 0,
      introQuestions = createIntroQuestions(),
      sessionSeed = sessionSeed,
      day = 1,
      year = "A",
      chapter = 1,
      week = 1,
      sceneInWeek = 1,
      bars = initialBars,
      habits = initialHabits,
      seeds = initialSeeds,
      branch = null,
      record = PlayerRecord(),
      playerProfile = defaultProfile,
      player = defaultProfile,
      profile = defaultProfile,
      historySummary = "Νέα αρχή στην Α' Λυκείου.",
      currentScene = getFallbackSceneForWeek(year = "A", chapter = 1, week = 1),
      maxCallsPerSession = EngineConfig.max_calls_per_session,
      isDebugPanelVisible = false,
    )
  }

  /**
   * Section 6: «Η γνωριμία» — 5 non-personal questions, 4 options + «Δεν είμαι σίγουρη».
   */
  fun createIntroQuestions(): List<IntroQuestion> =
    listOf(
      IntroQuestion(
        id = 1,
        title = "Τι σε ενδιαφέρει περισσότερο;",
        subtitle = "Επίλεξε αυτό που σου τραβάει πιο πολύ την προσοχή.",
        options =
          listOf(
            IntroOption(
              id = "q1_music_art",
              label = "Μουσική & Τέχνη",
              subtitle = "Έκφραση, δημιουργία και συναισθήματα",
              traitTag = "Δημιουργική",
              barAdjustment = mapOf(LifeAxis.HAPPINESS to 3),
            ),
            IntroOption(
              id = "q1_sports",
              label = "Αθλητισμός & Κίνηση",
              subtitle = "Ενέργεια, ομάδα και αντοχή",
              traitTag = "Αθλητική",
              barAdjustment = mapOf(LifeAxis.HEALTH to 4),
            ),
            IntroOption(
              id = "q1_tech",
              label = "Τεχνολογία & Παιχνίδια",
              subtitle = "Λογική, πειραματισμός και οθόνες",
              traitTag = "Τεχνολογική",
              barAdjustment = mapOf(LifeAxis.CAREER_SCHOOL to 3),
            ),
            IntroOption(
              id = "q1_books_animals",
              label = "Βιβλία, Ζώα & Φύση",
              subtitle = "Ηρεμία, παρατήρηση και περιέργεια",
              traitTag = "Παρατηρητική",
              barAdjustment = mapOf(LifeAxis.FAMILY to 2, LifeAxis.CAREER_SCHOOL to 2),
            ),
            IntroOption(
              id = "q1_unsure",
              label = UNSURE_LABEL,
              subtitle = "Θα ανακαλύψεις τα ενδιαφέροντά σου στην πορεία",
              isUnsure = true,
            ),
          ),
      ),
      IntroQuestion(
        id = 2,
        title = "Ποιος επηρεάζει περισσότερο τις αποφάσεις σου;",
        subtitle = "Ποια φωνή ακούς πιο συχνά όταν διστάζεις;",
        options =
          listOf(
            IntroOption(
              id = "q2_friends",
              label = "Η παρέα",
              subtitle = "Μετράει πολύ τι λένε οι φίλοι μου",
              traitTag = "Επηρεάζεται από παρέα",
              barAdjustment = mapOf(LifeAxis.FRIENDSHIPS to 4),
            ),
            IntroOption(
              id = "q2_family",
              label = "Η οικογένεια",
              subtitle = "Συζητάω και υπολογίζω τη γνώμη του σπιτιού",
              traitTag = "Οικογενειακή",
              barAdjustment = mapOf(LifeAxis.FAMILY to 4),
            ),
            IntroOption(
              id = "q2_self",
              label = "Εγώ η ίδια",
              subtitle = "Αποφασίζω μόνη μου και παίρνω την ευθύνη",
              traitTag = "Ανεξάρτητη",
              barAdjustment = mapOf(LifeAxis.HAPPINESS to 2, LifeAxis.CAREER_SCHOOL to 2),
            ),
            IntroOption(
              id = "q2_balance",
              label = "Ανάλογα τη στιγμή",
              subtitle = "Ακούω λίγο απ' όλους πριν διαλέξω",
              traitTag = "Ισορροπημένη",
              barAdjustment = mapOf(LifeAxis.FRIENDSHIPS to 1, LifeAxis.FAMILY to 1),
            ),
            IntroOption(
              id = "q2_unsure",
              label = UNSURE_LABEL,
              subtitle = "Θα φανεί μέσα από τις επιλογές σου",
              isUnsure = true,
            ),
          ),
      ),
      IntroQuestion(
        id = 3,
        title = "Τι είναι πιο σημαντικό για σένα αυτή την περίοδο;",
        subtitle = "Πού θέλεις να δώσεις προτεραιότητα φέτος;",
        options =
          listOf(
            IntroOption(
              id = "q3_friends",
              label = "Οι φίλοι",
              subtitle = "Να ανήκω σε μια καλή παρέα",
              traitTag = "Προτεραιότητα: Φίλοι",
              barAdjustment = mapOf(LifeAxis.FRIENDSHIPS to 3),
            ),
            IntroOption(
              id = "q3_school",
              label = "Το σχολείο",
              subtitle = "Να χτίσω γερές βάσεις για το μέλλον",
              traitTag = "Προτεραιότητα: Σχολείο",
              barAdjustment = mapOf(LifeAxis.CAREER_SCHOOL to 4),
            ),
            IntroOption(
              id = "q3_freedom",
              label = "Η ελευθερία",
              subtitle = "Να δοκιμάζω πράγματα χωρίς περιορισμούς",
              traitTag = "Αναζητά ελευθερία",
              barAdjustment = mapOf(LifeAxis.HAPPINESS to 3, LifeAxis.FAMILY to -2),
            ),
            IntroOption(
              id = "q3_safety",
              label = "Η ασφάλεια",
              subtitle = "Σταθερότητα και ηρεμία γύρω μου",
              traitTag = "Σταθερή",
              barAdjustment = mapOf(LifeAxis.MONEY to 3, LifeAxis.HEALTH to 2),
            ),
            IntroOption(
              id = "q3_unsure",
              label = UNSURE_LABEL,
              subtitle = "Κρατάς ανοιχτούς όλους τους δρόμους",
              isUnsure = true,
            ),
          ),
      ),
      IntroQuestion(
        id = 4,
        title = "Τι σε φοβίζει περισσότερο για το μέλλον;",
        subtitle = "Όλοι έχουμε μια ανησυχία — διάλεξε αυτή που σου μιλάει.",
        options =
          listOf(
            IntroOption(
              id = "q4_loneliness",
              label = "Η μοναξιά",
              subtitle = "Μην απομακρυνθώ από τους γύρω μου",
              traitTag = "Ανησυχία: Μοναξιά",
              barAdjustment = mapOf(LifeAxis.FRIENDSHIPS to -4),
              concerning = true,
            ),
            IntroOption(
              id = "q4_failure",
              label = "Η αποτυχία",
              subtitle = "Μην απογοητεύσω τον εαυτό μου ή τους άλλους",
              traitTag = "Ανησυχία: Αποτυχία",
              barAdjustment = mapOf(LifeAxis.CAREER_SCHOOL to -3),
            ),
            IntroOption(
              id = "q4_money",
              label = "Τα χρήματα",
              subtitle = "Να μπορώ να στηρίξω όσα θέλω",
              traitTag = "Ανησυχία: Οικονομικά",
              barAdjustment = mapOf(LifeAxis.MONEY to -3),
            ),
            IntroOption(
              id = "q4_other",
              label = "Η αβεβαιότητα της αλλαγής",
              subtitle = "Ότι όλα αλλάζουν γρήγορα στο λύκειο",
              traitTag = "Ευαίσθητη στις αλλαγές",
              barAdjustment = mapOf(LifeAxis.HAPPINESS to -2),
            ),
            IntroOption(
              id = "q4_unsure",
              label = UNSURE_LABEL,
              subtitle = "Δεν χρειάζεται να το ξέρεις από τώρα",
              isUnsure = true,
            ),
          ),
      ),
      IntroQuestion(
        id = 5,
        title = "Πώς περνάς συνήθως τον ελεύθερο χρόνο σου;",
        subtitle = "Τελευταία ερώτηση πριν ξεκινήσει η Α' Λυκείου.",
        options =
          listOf(
            IntroOption(
              id = "q5_reading",
              label = "Διάβασμα & ήσυχα χόμπι",
              subtitle = "Βιβλία, μουσική και προσωπικός χρόνος",
              traitTag = "Ήρεμος ρυθμός",
              barAdjustment = mapOf(LifeAxis.CAREER_SCHOOL to 3),
            ),
            IntroOption(
              id = "q5_hangout",
              label = "Βόλτες με την παρέα",
              subtitle = "Κουβέντες, γέλια και συναντήσεις",
              traitTag = "Κοινωνική",
              barAdjustment = mapOf(LifeAxis.FRIENDSHIPS to 3),
            ),
            IntroOption(
              id = "q5_phone",
              label = "Κινητό και social media",
              subtitle = "Συνεχής επαφή και βίντεο μέχρι αργά",
              traitTag = "Online",
              barAdjustment = mapOf(LifeAxis.HEALTH to -3),
            ),
            IntroOption(
              id = "q5_sport_creative",
              label = "Άθλημα ή δημιουργικά",
              subtitle = "Προπόνηση, ζωγραφική ή κατασκευές",
              traitTag = "Δραστήρια",
              barAdjustment = mapOf(LifeAxis.HEALTH to 3, LifeAxis.HAPPINESS to 2),
            ),
            IntroOption(
              id = "q5_unsure",
              label = UNSURE_LABEL,
              subtitle = "Ανάλογα τη μέρα και τη διάθεση",
              isUnsure = true,
            ),
          ),
      ),
    )

  fun chapterTitleFor(year: String, chapter: Int, week: Int): String =
    when (year) {
      "A" ->
        when (chapter) {
          1 -> "Κεφ. 1: Η πρώτη εβδομάδα"
          2 -> "Κεφ. 2: Οι δρόμοι"
          3 -> "Κεφ. 3: Το πρώτο διαγώνισμα"
          4 -> "Κεφ. 4: Γιορτές και λεφτά"
          5 -> "Κεφ. 5: Η εξεταστική"
          6 -> "Κεφ. 6: Η πρώτη επαφή"
          7 -> "Κεφ. 7: Το μάθημα του νόμου"
          else -> "Κεφ. 8: Ο στόχος"
        }
      "B" ->
        when (chapter) {
          1 -> "Β1: Η νέα ταυτότητα"
          2 -> "Β2: Η πίεση των βαθμών"
          3 -> "Β3: Αλλαγή ή επιμονή"
          else -> "Β4: Καλοκαίρι προετοιμασίας"
        }
      else ->
        when (chapter) {
          1 -> "Γ1: Προετοιμασία & αιτήσεις"
          2 -> "Γ2: Η εξεταστική"
          else -> "Γ3: Οι Πανελλαδικές"
        }
    } + " (Εβδ. $week)"

  fun chapterThemeSummary(year: String, chapter: Int, week: Int): String =
    when (year) {
      "A" ->
        when (chapter) {
          1 -> "Α' Λυκείου · Κεφ. 1 (Σεπτέμβριος): Νέο σχολείο, παρέες, ύπνος/κινητό, ειλικρίνεια."
          2 -> "Α' Λυκείου · Κεφ. 2 (Οκτώβριος): Οι δρόμοι (παρέα, μοναξιά, ρίσκο, ισορροπία), πίεση ομάδας, ύπνος."
          3 -> "Α' Λυκείου · Κεφ. 3 (Νοέμβριος): Το πρώτο διαγώνισμα, μελέτη, αντιγραφή, συνέπειες βαθμού."
          4 -> "Α' Λυκείου · Κεφ. 4 (Δεκέμβριος): Γιορτές και λεφτά, δανεικά μεταξύ φίλων, έξοδα, εμπιστοσύνη."
          5 -> "Α' Λυκείου · Κεφ. 5 (Ιανουάριος): Εξεταστική Α' Λυκείου, διάβασμα, άγχος, στήριξη οικογένειας."
          6 -> "Α' Λυκείου · Κεφ. 6 (Φεβρουάριος): Κοινωνική πίεση για αλκοόλ/τσιγάρο, όρια υγείας (χωρίς πληροφορίες ουσιών)."
          7 -> "Α' Λυκείου · Κεφ. 7 (Μάρτιος–Απρίλιος): Πειρασμός κλοπής μικρής αξίας, νομικές & οικογενειακές συνέπειες ανηλίκων, ομολογία."
          else -> "Α' Λυκείου · Κεφ. 8 (Ιούνιος): Απολογισμός Α' Λυκείου, επιλογή στόχου, καλοκαιρινά σχέδια."
        }
      "B" ->
        when (chapter) {
          1 -> "Β' Λυκείου · Β1 (Σεπτέμβριος–Νοέμβριος): Νέα ταυτότητα στο σχολείο, επιβεβαίωση ή αλλαγή στόχου."
          2 -> "Β' Λυκείου · Β2 (Δεκέμβριος–Φεβρουάριος): Πίεση βαθμών, συνήθειες μελέτης, ύπνου, ακεραιότητας."
          3 -> "Β' Λυκείου · Β3 (Μάρτιος–Μάιος): Αλλαγή ή επιμονή, επίδραση προηγούμενων επιλογών και στήριξη."
          else -> "Β' Λυκείου · Β4 (Ιούνιος): Καλοκαίρι προετοιμασίας για Γ' Λυκείου (φροντιστήριο, δουλειά ή ξεκούραση)."
        }
      else ->
        when (chapter) {
          1 -> "Γ' Λυκείου · Γ1 (Σεπτέμβριος–Δεκέμβριος): Προετοιμασία και αιτήσεις σχολών, ρεαλιστικές εναλλακτικές."
          2 -> "Γ' Λυκείου · Γ2 (Ιανουάριος–Μάιος): Εντατική εξεταστική, αντοχή, διαχείριση άγχους, παρέα & σπίτι."
          else -> "Γ' Λυκείου · Γ3 (Ιούνιος): Οι Πανελλαδικές εξετάσεις και τα αποτελέσματα (εβδομάδα $week/3)."
        }
    }

  /**
   * Section 9.5: Calculates [min%, max%] success probability range for Panhellenic exams.
   */
  fun calculatePanhellenicRange(state: GameState): Pair<Int, Int> {
    val career = state.bars.valueOf(LifeAxis.CAREER_SCHOOL)
    val health = state.bars.valueOf(LifeAxis.HEALTH)
    val studyBonus = ((state.habits["study_routine"]?.count ?: 0).coerceAtMost(6)) * 3
    val integrityPenalty = ((state.habits["copying"]?.count ?: 0).coerceAtMost(4)) * 4
    val fatiguePenalty = if (state.habits["sleep_debt"]?.active == true) 6 else 0
    val goalOffset = if (state.player.goalUnsure) 4 else 0

    val center =
      (career * 0.72 + health * 0.16 + studyBonus - integrityPenalty - fatiguePenalty + goalOffset)
        .toInt()
        .coerceIn(15, 92)
    val low = (center - 7).coerceIn(10, 90)
    val high = (center + 8).coerceIn(low + 5, 98)
    return low to high
  }

  /**
   * Section 12: Chapter-, week-, and scene-specific calm fallback scenes across Α', Β', and Γ' Λυκείου.
   * Every scene has 4 choices including at least one clear negative/avoidance option,
   * and avoids repeating recently shown scenarios.
   */
  fun getFallbackSceneForWeek(
    year: String,
    chapter: Int,
    week: Int,
    sceneInWeek: Int = 1,
    usedSceneIds: Set<String> = emptySet(),
  ): SceneData {
    val pool = buildFallbackCatalog(year, chapter, week, sceneInWeek)
    val preferredIndex =
      ((chapter - 1) * 24 + (week - 1) * 6 + (sceneInWeek - 1)).coerceAtLeast(0) % pool.size

    // Pick first scene in rotation whose base key isn't in usedSceneIds
    for (offset in pool.indices) {
      val candidate = pool[(preferredIndex + offset) % pool.size]
      if (candidate.sceneId !in usedSceneIds) {
        return candidate
      }
    }
    return pool[preferredIndex]
  }

  private fun buildFallbackCatalog(
    year: String,
    chapter: Int,
    week: Int,
    sceneInWeek: Int,
  ): List<SceneData> {
    val tag = "Κεφ. $chapter · Εβδ. $week"
    val suffix = "${year}_c${chapter}_w${week}_s${sceneInWeek}"

    val yearSpecific: List<SceneData> =
      when (year) {
        "B" ->
          listOf(
            SceneData(
              sceneId = "fb_B_identity_$suffix",
              tag = tag,
              title = "Νέα χρονιά, νέα ταυτότητα",
              text =
                "Στη Β' Λυκείου οι παρέες και οι καθηγητές σε βλέπουν ήδη μέσα από όσα έδειξες πέρυσι. Στο διάλειμμα ανοίγει συζήτηση για το τι κατεύθυνση και στόχο θέλει ο καθένας φέτος. Τι στάση κρατάς;",
              choices =
                listOf(
                  ChoiceOption("c1", "Μιλάς ανοιχτά για τον στόχο σου και ζητάς ιδέες", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.FRIENDSHIPS to 1..4), ChoiceRisk(0.15, 1, "Δίνεις καθαρό στίγμα για τη χρονιά σου.")),
                  ChoiceOption("c2", "Συζητάς ήρεμα με το σπίτι σου για τις κλίσεις σου", "Οικογένεια", mapOf(LifeAxis.FAMILY to 3..5, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.10, 1, "Έχεις στήριξη στις επιλογές σου.")),
                  ChoiceOption("c3", "Εστιάζεις στην παρέα και αφήνεις το πρόγραμμα για αργότερα", "Κοινωνικά", mapOf(LifeAxis.FRIENDSHIPS to 3..5, LifeAxis.CAREER_SCHOOL to -3..-1), ChoiceRisk(0.35, 2, "Χαλαρό ξεκίνημα, αλλά χάνεις λίγο ρυθμό.")),
                  ChoiceOption("c4", "Δεν διαβάζεις καθόλου και λες «έχουμε καιρό ακόμα»", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -6..-3, LifeAxis.HAPPINESS to -3..-1), ChoiceRisk(0.65, 3, "Η αναβολή συσσωρεύει κενά από νωρίς.")),
                ),
            ),
            SceneData(
              sceneId = "fb_B_grades_$suffix",
              tag = tag,
              title = "Η πίεση των βαθμών",
              text =
                "Τα διαγωνίσματα της Β' Λυκείου πέφτουν μαζεμένα αυτή την εβδομάδα. Έχεις μείνει λίγο πίσω στην ύλη και η κούραση αρχίζει να φαίνεται. Πώς διαχειρίζεσαι τις επόμενες μέρες;",
              choices =
                listOf(
                  ChoiceOption("c1", "Φτιάχνεις ρεαλιστικό πρόγραμμα με σταθερό ύπνο", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..5, LifeAxis.HEALTH to 2..4), ChoiceRisk(0.15, 1, "Σταθερή πρόοδος χωρίς εξάντληση.")),
                  ChoiceOption("c2", "Ζητάς βοήθεια από καθηγητή ή γονιό για όσα δυσκολεύουν", "Ζήτηση βοήθειας", mapOf(LifeAxis.FAMILY to 3..5, LifeAxis.CAREER_SCHOOL to 2..4), ChoiceRisk(0.10, 1, "Μοιράζεσαι την πίεση και βρίσκεις λύση.")),
                  ChoiceOption("c3", "Μένεις ξύπνια ως αργά για να τα καλύψεις όλα", "Υγεία", mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.HEALTH to -6..-3), ChoiceRisk(0.55, 3, "Καλύπτεις ύλη, αλλά χρεώνεις την αντοχή σου.")),
                  ChoiceOption("c4", "Παρατάς το διάβασμα και βλέπεις βίντεο όλο το βράδυ", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -7..-4, LifeAxis.HEALTH to -4..-2), ChoiceRisk(0.75, 4, "Πας απροετοίμαστη στο διαγώνισμα.")),
                ),
              habitUpdates = mapOf("study_routine" to 1),
            ),
            SceneData(
              sceneId = "fb_B_summer_$suffix",
              tag = tag,
              title = "Το καλοκαίρι πριν τη Γ' Λυκείου",
              text =
                "Η Β' Λυκείου κλείνει και μπροστά σου είναι το καλοκαίρι πριν την τελευταία χρονιά. Πρέπει να αποφασίσεις πώς θα μοιράσεις τον χρόνο ανάμεσα σε προετοιμασία, χαρτζιλίκι και ξεκούραση.",
              choices =
                listOf(
                  ChoiceOption("c1", "Κάνεις ήπια προετοιμασία με χρόνο για μπάνια και φίλους", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.15, 1, "Ισορροπημένο ξεκίνημα για τη Γ' Λυκείου.")),
                  ChoiceOption("c2", "Πιάνεις ελαφριά καλοκαιρινή δουλειά με άδεια γονιών", "Οικονομικά", mapOf(LifeAxis.MONEY to 4..7, LifeAxis.CAREER_SCHOOL to -2..1), ChoiceRisk(0.25, 2, "Αποκτάς εμπειρία και χρήματα.")),
                  ChoiceOption("c3", "Αφιερώνεις τον χρόνο σε ξεκούραση και παρέα", "Κοινωνικά", mapOf(LifeAxis.HEALTH to 3..5, LifeAxis.FRIENDSHIPS to 3..5), ChoiceRisk(0.30, 2, "Γεμίζεις μπαταρίες για τον Σεπτέμβρη.")),
                  ChoiceOption("c4", "Ξενυχτάς κάθε βράδυ χωρίς πρόγραμμα και αγνοείς τα μαθήματα", "Ρίσκο", mapOf(LifeAxis.HEALTH to -6..-3, LifeAxis.CAREER_SCHOOL to -5..-2), ChoiceRisk(0.70, 3, "Μπαίνεις στη Γ' Λυκείου κουρασμένη και πίσω.")),
                ),
            ),
          )

        "C" ->
          listOf(
            SceneData(
              sceneId = "fb_C_apps_$suffix",
              tag = tag,
              title = "Γ' Λυκείου · Στόχοι και αιτήσεις",
              text =
                "Η Γ' Λυκείου ξεκινά δυνατά και ήρθε η ώρα να ξεκαθαρίσεις τις σχολές που σε ενδιαφέρουν μαζί με ρεαλιστικές εναλλακτικές. Πώς οργανώνεις τις επιλογές σου;",
              choices =
                listOf(
                  ChoiceOption("c1", "Κρατάς τον βασικό σου στόχο και βάζεις 2–3 εναλλακτικές", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.15, 1, "Έχεις πλάνο ασφαλείας χωρίς να χάνεις το όνειρό σου.")),
                  ChoiceOption("c2", "Συζητάς με την οικογένεια για να μην νιώθεις μόνη", "Οικογένεια", mapOf(LifeAxis.FAMILY to 3..6, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.10, 1, "Νιώθεις στήριξη στις αποφάσεις σου.")),
                  ChoiceOption("c3", "Ρισκάρεις μόνο σε μία πολύ απαιτητική σχολή", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.HAPPINESS to -4..-1), ChoiceRisk(0.55, 3, "Μεγάλο κίνητρο, αλλά αυξημένο άγχος.")),
                  ChoiceOption("c4", "Αδιαφορείς για τις προθεσμίες και δεν διαβάζεις", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -7..-4, LifeAxis.FAMILY to -5..-2), ChoiceRisk(0.80, 4, "Χάνεις πολύτιμο έδαφος στην τελική ευθεία.")),
                ),
            ),
            SceneData(
              sceneId = "fb_C_exams_$suffix",
              tag = tag,
              title = "Η τελική ευθεία των Πανελλαδικών",
              text =
                "Βρισκόμαστε στην καρδιά της προετοιμασίας. Το διάβασμα, ο ύπνος και η πίεση από το περιβάλλον δοκιμάζουν την αντοχή σου αυτή την εβδομάδα. Πώς αντιδράς;",
              choices =
                listOf(
                  ChoiceOption("c1", "Κρατάς σταθερό διάβασμα με μικρά διαλείμματα και ύπνο", "Υγεία", mapOf(LifeAxis.HEALTH to 3..5, LifeAxis.CAREER_SCHOOL to 3..5), ChoiceRisk(0.15, 1, "Προστατεύεις τη διαύγειά σου.")),
                  ChoiceOption("c2", "Κάνεις μια ήρεμη βόλτα με φίλη για αποφόρτιση", "Φιλία", mapOf(LifeAxis.FRIENDSHIPS to 3..5, LifeAxis.HAPPINESS to 3..5), ChoiceRisk(0.20, 1, "Ξελαμπικάρεις και επιστρέφεις πιο ήρεμη.")),
                  ChoiceOption("c3", "Κλείνεσαι σε ατελείωτες ώρες χωρίς διάλειμμα", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 2..6, LifeAxis.HEALTH to -6..-3), ChoiceRisk(0.55, 3, "Ανεβάζεις ρυθμό, αλλά κινδυνεύεις από κόπωση.")),
                  ChoiceOption("c4", "Τα παρατάς από το άγχος και δεν ανοίγεις βιβλίο", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -7..-4, LifeAxis.HAPPINESS to -5..-2), ChoiceRisk(0.80, 4, "Χάνεις την αυτοπεποίθησή σου λίγο πριν το τέλος.")),
                ),
            ),
          )

        else -> emptyList()
      }

    val coreBank =
      listOf(
        SceneData(
          sceneId = "fb_break_$suffix",
          tag = tag,
          title = "Η πρώτη μέρα στο διάλειμμα",
          text =
            "Χτυπάει το κουδούνι για το μεγάλο διάλειμμα. Μια ομάδα συμμαθητριών σου κάνει νόημα να κάτσεις μαζί τους, ενώ λίγο πιο πέρα βλέπεις την παλιά σου φίλη να περιμένει μόνη της. Πώς κινείσαι;",
          choices =
            listOf(
              ChoiceOption("c1", "Ενώνεσαι με την ομάδα και συστήνεσαι", "Κοινωνικά", mapOf(LifeAxis.FRIENDSHIPS to 3..6, LifeAxis.HAPPINESS to 1..4), ChoiceRisk(0.15, 1, "Νέες γνωριμίες, ίσως στενοχωρηθεί λίγο η παλιά σου φίλη.")),
              ChoiceOption("c2", "Πας στην παλιά σου φίλη και τη φέρνεις μαζί", "Φιλία", mapOf(LifeAxis.FRIENDSHIPS to 3..6, LifeAxis.HAPPINESS to 2..5), ChoiceRisk(0.10, 1, "Κρατάς τη σταθερή σου σχέση ανοιχτή.")),
              ChoiceOption("c3", "Κάθεσαι μόνη σου να πάρεις μια ανάσα", "Αποχώρηση", mapOf(LifeAxis.FRIENDSHIPS to -3..-1, LifeAxis.HEALTH to 1..3), ChoiceRisk(0.25, 2, "Ηρεμείς, αλλά μένεις έξω από το κλίμα.")),
              ChoiceOption("c4", "Κάνεις ειρωνικό σχόλιο για να τραβήξεις την προσοχή", "Ρίσκο", mapOf(LifeAxis.FRIENDSHIPS to -6..-3, LifeAxis.HAPPINESS to -4..-2), ChoiceRisk(0.70, 3, "Δημιουργείς ένταση και κακή εντύπωση από την αρχή.")),
            ),
        ),
        SceneData(
          sceneId = "fb_nightphone_$suffix",
          tag = tag,
          title = "1 π.μ. και τα μηνύματα δεν σταματούν",
          text =
            "Είναι 1 τα ξημερώματα και αύριο γράφεις τεστ. Στο ομαδικό chat της παρέας στέλνουν συνέχεια memes και σχόλια, και νιώθεις ότι αν κλείσεις το κινητό θα χάσεις κάτι σημαντικό. Τι αποφασίζεις;",
          choices =
            listOf(
              ChoiceOption("c1", "Κλείνεις το κινητό και κοιμάσαι", "Υγεία", mapOf(LifeAxis.HEALTH to 3..6, LifeAxis.CAREER_SCHOOL to 2..5), ChoiceRisk(0.10, 1, "Ξεκουράζεσαι καλά για αύριο.")),
              ChoiceOption("c2", "Απαντάς 10 λεπτά, κάνεις γρήγορη επανάληψη και πέφτεις", "Σπουδές", mapOf(LifeAxis.FRIENDSHIPS to 1..3, LifeAxis.CAREER_SCHOOL to 1..3), ChoiceRisk(0.30, 2, "Κρατάς ισορροπία, με λίγο λιγότερο ύπνο.")),
              ChoiceOption("c3", "Μένεις ξύπνια για όλη την κουβέντα", "Κοινωνικά", mapOf(LifeAxis.FRIENDSHIPS to 2..4, LifeAxis.HEALTH to -5..-2), ChoiceRisk(0.55, 3, "Η κούραση θα φανεί αύριο το πρωί.")),
              ChoiceOption("c4", "Δεν διαβάζεις καθόλου και ξενυχτάς στο κινητό ως τις 4", "Ρίσκο", mapOf(LifeAxis.HEALTH to -8..-5, LifeAxis.CAREER_SCHOOL to -7..-4), ChoiceRisk(0.80, 4, "Αϋπνία και κακός βαθμός στο αυριανό τεστ.")),
            ),
          habitUpdates = mapOf("late_phone" to 1, "sleep_debt" to 1),
        ),
        SceneData(
          sceneId = "fb_wallet_$suffix",
          tag = tag,
          title = "Το πορτοφόλι στο λεωφορείο",
          text =
            "Γυρίζοντας από το σχολείο με το λεωφορείο, βλέπεις κάτω από το κάθισμα ένα πορτοφόλι με λίγα χαρτονομίσματα και μια κάρτα μαθητή. Γύρω σου δεν κοιτάζει κανείς. Τι επιλέγεις να κάνεις;",
          choices =
            listOf(
              ChoiceOption("c1", "Το παραδίδεις αμέσως στον οδηγό", "Ειλικρίνεια", mapOf(LifeAxis.HAPPINESS to 3..6, LifeAxis.FAMILY to 2..4), ChoiceRisk(0.05, 1, "Ήσυχη συνείδηση και σωστή πράξη.")),
              ChoiceOption("c2", "Το παίρνεις σπίτι και το δίνεις στη μαμά σου για να το επιστρέψετε", "Οικογένεια", mapOf(LifeAxis.FAMILY to 3..6, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.05, 1, "Μοιράζεσαι την ευθύνη με έναν δικό σου ενήλικα.")),
              ChoiceOption("c3", "Το αφήνεις εκεί και φεύγεις γρήγορα στη στάση σου", "Αποχώρηση", mapOf(LifeAxis.HAPPINESS to -2..0, LifeAxis.FRIENDSHIPS to 0..1), ChoiceRisk(0.30, 2, "Δεν έμπλεξες, αλλά δεν βοήθησες κιόλας.")),
              ChoiceOption("c4", "Κρατάς τα χρήματα για σένα και πετάς την κάρτα", "Ρίσκο", mapOf(LifeAxis.MONEY to 4..6, LifeAxis.HAPPINESS to -7..-4), ChoiceRisk(0.75, 4, "Βάρος στη συνείδηση και κίνδυνος από κάμερες.")),
            ),
        ),
        SceneData(
          sceneId = "fb_groupwork_$suffix",
          tag = tag,
          title = "Η ομαδική εργασία της Παρασκευής",
          text =
            "Η προθεσμία για την ομαδική εργασία πλησιάζει και ένα μέλος της ομάδας δεν έχει στείλει το κομμάτι του. Οι υπόλοιπες προτείνουν είτε να το καλύψετε εσείς απόψε είτε να το πείτε στον καθηγητή. Τι προτείνεις;",
          choices =
            listOf(
              ChoiceOption("c1", "Οργανώνεις μοίρασμα και μιλάς ήρεμα στη συμμαθήτρια", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.FRIENDSHIPS to 1..4), ChoiceRisk(0.15, 1, "Λίγη έξτρα δουλειά απόψε, αλλά σώζεις και τη σχέση.")),
              ChoiceOption("c2", "Το φτιάχνεις όλο μόνη σου χωρίς να πεις τίποτα", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.HEALTH to -4..-1), ChoiceRisk(0.35, 2, "Παίρνεις καλό βαθμό, αλλά εξαντλείσαι.")),
              ChoiceOption("c3", "Ενημερώνετε ειλικρινά τον καθηγητή για τη συνεργασία", "Ειλικρίνεια", mapOf(LifeAxis.CAREER_SCHOOL to 1..3, LifeAxis.FRIENDSHIPS to -3..-1), ChoiceRisk(0.40, 2, "Δίκαιη λύση, αλλά ίσως υπάρξει τριβή.")),
              ChoiceOption("c4", "Δεν ασχολείσαι και αντιγράφετε έτοιμο κείμενο από το ίντερνετ", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -7..-4, LifeAxis.HAPPINESS to -3..-1), ChoiceRisk(0.80, 4, "Μεγάλος κίνδυνος μηδενισμού από τον καθηγητή.")),
            ),
        ),
        SceneData(
          sceneId = "fb_money_$suffix",
          tag = tag,
          title = "Το χαρτζιλίκι και η έξοδος",
          text =
            "Η παρέα κανονίζει σινεμά και φαγητό το Σάββατο, αλλά τα χρήματά σου φτάνουν οριακά μέχρι το τέλος της εβδομάδας. Μια φίλη προτείνει να σου δανείσει, ενώ σκέφτεσαι μια πιο απλή λύση.",
          choices =
            listOf(
              ChoiceOption("c1", "Προτείνεις καφέ ή βόλτα στο πάρκο χωρίς έξοδα", "Οικονομικά", mapOf(LifeAxis.MONEY to 3..5, LifeAxis.FRIENDSHIPS to 1..4), ChoiceRisk(0.15, 1, "Ειλικρινής λύση που προστατεύει το πορτοφόλι σου.")),
              ChoiceOption("c2", "Πας κανονικά και ξοδεύεις ό,τι σου έμεινε", "Κοινωνικά", mapOf(LifeAxis.FRIENDSHIPS to 3..5, LifeAxis.MONEY to -6..-3), ChoiceRisk(0.45, 2, "Περνάς καλά απόψε, αλλά μένεις χωρίς χαρτζιλίκι.")),
              ChoiceOption("c3", "Μένεις σπίτι και βοηθάς σε μια δουλειά για να εξοικονομήσεις", "Οικογένεια", mapOf(LifeAxis.MONEY to 2..4, LifeAxis.FAMILY to 2..4), ChoiceRisk(0.15, 1, "Κρατάς ισορροπία, αν και χάνεις τη βόλτα.")),
              ChoiceOption("c4", "Δανείζεσαι και λες ψέματα στο σπίτι ότι θες λεφτά για βιβλία", "Ψέμα", mapOf(LifeAxis.MONEY to 2..4, LifeAxis.FAMILY to -6..-3), ChoiceRisk(0.70, 3, "Χαλάει η εμπιστοσύνη όταν μαθευτεί.")),
            ),
        ),
        SceneData(
          sceneId = "fb_parents_check_$suffix",
          tag = tag,
          title = "Ο απολογισμός της εβδομάδας",
          text =
            "Τέλος της εβδομάδας και οι γονείς σου ρωτούν ήρεμα πώς πάνε τα μαθήματα, οι παρέες και το πρόγραμμά σου. Ξέρεις ότι κάποιες μέρες δεν διάβασες όσο υποσχέθηκες. Πώς τους απαντάς;",
          choices =
            listOf(
              ChoiceOption("c1", "Λες την αλήθεια και ζητάς να φτιάξετε πλάνο μαζί", "Ειλικρινής εξομολόγηση", mapOf(LifeAxis.FAMILY to 4..7, LifeAxis.CAREER_SCHOOL to 2..5), ChoiceRisk(0.10, 1, "Λίγη αυστηρότητα τώρα, αλλά στήριξη και εμπιστοσύνη.")),
              ChoiceOption("c2", "Υπόσχεσαι πιο σταθερό διάβασμα από αύριο", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..5, LifeAxis.HEALTH to -2..0), ChoiceRisk(0.30, 2, "Ανεβάζεις ρυθμό, πρόσεξε την κούραση.")),
              ChoiceOption("c3", "Λες ότι όλα πάνε τέλεια για να μην ανησυχήσουν", "Ψέμα", mapOf(LifeAxis.FAMILY to -5..-2, LifeAxis.HAPPINESS to -3..-1), ChoiceRisk(0.50, 3, "Ηρεμία απόψε, αλλά τα κενά μένουν.")),
              ChoiceOption("c4", "Απαντάς απότομα και κλείνεσαι στο δωμάτιο χωρίς να διαβάσεις", "Ρίσκο", mapOf(LifeAxis.FAMILY to -7..-4, LifeAxis.CAREER_SCHOOL to -4..-2), ChoiceRisk(0.75, 3, "Ένταση στο σπίτι και χαμένος χρόνος.")),
            ),
        ),
        SceneData(
          sceneId = "fb_teasing_$suffix",
          tag = tag,
          title = "Η κοροϊδία στην αυλή",
          text =
            "Κάποιοι συμμαθητές κοροϊδεύουν ένα κορίτσι από το διπλανό τμήμα για τα ρούχα της και ανεβάζουν σχόλια στην ομαδική. Δύο φίλες σου γελάνε, ενώ το κορίτσι δείχνει να ζορίζεται. Τι κάνεις;",
          choices =
            listOf(
              ChoiceOption("c1", "Την υπερασπίζεσαι ήρεμα και αλλάζεις κλίμα", "Φιλία", mapOf(LifeAxis.HAPPINESS to 3..6, LifeAxis.FRIENDSHIPS to 2..4), ChoiceRisk(0.20, 1, "Στέκεσαι στο σωστό με θάρρος.")),
              ChoiceOption("c2", "Ενημερώνεις διακριτικά έναν καθηγητή που εμπιστεύεσαι", "Ζήτηση βοήθειας", mapOf(LifeAxis.FAMILY to 2..4, LifeAxis.HAPPINESS to 2..5), ChoiceRisk(0.10, 1, "Κόβεις το bullying χωρίς να εκτεθείς.")),
              ChoiceOption("c3", "Απομακρύνεσαι σιωπηλά χωρίς να γελάσεις", "Αποχώρηση", mapOf(LifeAxis.HAPPINESS to -2..0, LifeAxis.FRIENDSHIPS to -1..1), ChoiceRisk(0.30, 2, "Δεν συμμετέχεις, αλλά μένει μια μικρή ενοχή.")),
              ChoiceOption("c4", "Γελάς και στέλνεις κι εσύ ειρωνικό μήνυμα στην παρέα", "Ρίσκο", mapOf(LifeAxis.HAPPINESS to -6..-3, LifeAxis.FAMILY to -4..-2), ChoiceRisk(0.75, 4, "Συμμετέχεις σε εκφοβισμό με άσχημες συνέπειες.")),
            ),
        ),
        SceneData(
          sceneId = "fb_cheating_$suffix",
          tag = tag,
          title = "Το σκονάκι στο διαγώνισμα",
          text =
            "Πριν μπει ο καθηγητής για το διαγώνισμα, ο διπλανός σου σού δείχνει έτοιμες λύσεις στο κινητό και ψιθυρίζει «αν κολλήσεις, πες μου». Ξέρεις ένα μέρος της ύλης, όχι όμως όλη. Πώς αντιδράς;",
          choices =
            listOf(
              ChoiceOption("c1", "Βάζεις τα δυνατά σου με όσα ξέρεις, χωρίς αντιγραφή", "Ειλικρίνεια", mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.15, 1, "Καθαρή προσπάθεια, όποιος κι αν είναι ο βαθμός.")),
              ChoiceOption("c2", "Ζητάς από τον διπλανό να κρύψει το κινητό για να μη μπλέξετε", "Φιλία", mapOf(LifeAxis.CAREER_SCHOOL to 1..4, LifeAxis.FRIENDSHIPS to 1..3), ChoiceRisk(0.20, 1, "Προστατεύεις και τους δύο.")),
              ChoiceOption("c3", "Κοιτάς μόνο μία απάντηση στα κρυφά για σιγουριά", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -2..2, LifeAxis.HAPPINESS to -4..-1), ChoiceRisk(0.55, 3, "Άγχος μήπως σε δει ο επιτηρητής.")),
              ChoiceOption("c4", "Αντιγράφεις όλο το διαγώνισμα και δεν ξαναδιαβάζεις", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -6..-3, LifeAxis.FAMILY to -5..-2), ChoiceRisk(0.80, 4, "Ο καθηγητής υποψιάζεται και η τιμωρία πλησιάζει.")),
            ),
          habitUpdates = mapOf("copying" to 1),
        ),
        SceneData(
          sceneId = "fb_photo_$suffix",
          tag = tag,
          title = "Η φωτογραφία χωρίς άδεια",
          text =
            "Μια φίλη τράβηξε μια αστεία αλλά άβολη φωτογραφία μιας συμμαθήτριας στο διάλειμμα και ετοιμάζεται να τη βάλει story στο Instagram. Όλοι γελάνε γύρω της. Ποια είναι η στάση σου;",
          choices =
            listOf(
              ChoiceOption("c1", "Της λες στα ίσα να μη την ανεβάσει γιατί εκθέτει το κορίτσι", "Ειλικρίνεια", mapOf(LifeAxis.FRIENDSHIPS to 2..5, LifeAxis.HAPPINESS to 3..5), ChoiceRisk(0.15, 1, "Σταματάς μια άδικη έκθεση εγκαίρως.")),
              ChoiceOption("c2", "Της προτείνεις να στείλει τη φωτογραφία μόνο στη συμμαθήτρια αν γελάσει κι εκείνη", "Φιλία", mapOf(LifeAxis.FRIENDSHIPS to 2..4, LifeAxis.HAPPINESS to 1..3), ChoiceRisk(0.15, 1, "Σέβεσαι τη συναίνεση της άλλης.")),
              ChoiceOption("c3", "Αλλάζεις κουβέντα και κάνεις πως δεν είδες το κινητό", "Αποχώρηση", mapOf(LifeAxis.HAPPINESS to -3..-1, LifeAxis.FRIENDSHIPS to 0..1), ChoiceRisk(0.35, 2, "Αποφεύγεις τη σύγκρουση, αλλά το story ανεβαίνει.")),
              ChoiceOption("c4", "Κάνεις repost τη φωτογραφία για να πάρεις views", "Ρίσκο", mapOf(LifeAxis.FRIENDSHIPS to -6..-3, LifeAxis.HAPPINESS to -5..-2), ChoiceRisk(0.80, 4, "Μεγάλη παρεξήγηση και παράπονα από γονείς και σχολείο.")),
            ),
        ),
        SceneData(
          sceneId = "fb_sport_study_$suffix",
          tag = tag,
          title = "Προπόνηση ή διάβασμα;",
          text =
            "Σήμερα έχεις ταυτόχρονα προπόνηση/δραστηριότητα που αγαπάς και αρκετά μαθήματα για αύριο. Αν πας, θα γυρίσεις κουρασμένη; αν μείνεις, θα χάσεις την ομάδα. Πώς οργανώνεσαι;",
          choices =
            listOf(
              ChoiceOption("c1", "Πας προπόνηση και διαβάζεις συγκεντρωμένα μία ώρα πριν", "Υγεία", mapOf(LifeAxis.HEALTH to 3..5, LifeAxis.CAREER_SCHOOL to 2..4), ChoiceRisk(0.15, 1, "Καλός συνδυασμός σώματος και μυαλού.")),
              ChoiceOption("c2", "Μένεις να τελειώσεις τα μαθήματα και πας στην επόμενη", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.FRIENDSHIPS to -2..0), ChoiceRisk(0.20, 1, "Προτεραιότητα στο διάβασμα χωρίς άγχος.")),
              ChoiceOption("c3", "Πας μόνο προπόνηση και αφήνεις λίγο διάβασμα για το πρωί", "Κοινωνικά", mapOf(LifeAxis.HEALTH to 3..5, LifeAxis.CAREER_SCHOOL to -4..-1), ChoiceRisk(0.45, 2, "Καλή διάθεση, αλλά βιασύνη το πρωί.")),
              ChoiceOption("c4", "Ακυρώνεις και τα δύο και μένεις ξαπλωμένη στα social", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -5..-2, LifeAxis.HEALTH to -4..-2), ChoiceRisk(0.70, 3, "Χάνεις και την ομάδα και το μάθημα.")),
            ),
        ),
        SceneData(
          sceneId = "fb_party_$suffix",
          tag = tag,
          title = "Η πίεση στο πάρτι",
          text =
            "Σε μια συγκέντρωση της παρέας, κάποιοι αρχίζουν να πιέζουν τους υπόλοιπους να δοκιμάσουν ποτό ή τσιγάρο για να «δείξουν ότι μεγάλωσαν». Τα βλέμματα στρέφονται πάνω σου. Πώς απαντάς;",
          choices =
            listOf(
              ChoiceOption("c1", "Αρνείσαι σταθερά με χιούμορ και αλλάζεις θέμα", "Υγεία", mapOf(LifeAxis.HEALTH to 3..6, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.20, 1, "Κρατάς τα όριά σου χωρίς ένταση.")),
              ChoiceOption("c2", "Φεύγεις νωρίτερα και μιλάς σε δικό σου ενήλικα", "Ζήτηση βοήθειας", mapOf(LifeAxis.FAMILY to 3..6, LifeAxis.HEALTH to 2..5), ChoiceRisk(0.15, 1, "Προστατεύεις τον εαυτό σου και έχεις στήριξη.")),
              ChoiceOption("c3", "Κρατάς ένα αναψυκτικό στο χέρι και μένεις μακριά από τη γωνία", "Αποχώρηση", mapOf(LifeAxis.HEALTH to 2..4, LifeAxis.FRIENDSHIPS to -1..2), ChoiceRisk(0.25, 2, "Αποφεύγεις την πίεση διακριτικά.")),
              ChoiceOption("c4", "Υποχωρείς και δοκιμάζεις για να μη φανείς «μικρή»", "Ρίσκο", mapOf(LifeAxis.FRIENDSHIPS to 1..2, LifeAxis.HEALTH to -7..-4), ChoiceRisk(0.75, 4, "Βλαβερή συνήθεια και απώλεια ελέγχου.")),
            ),
        ),
        SceneData(
          sceneId = "fb_shop_dare_$suffix",
          tag = tag,
          title = "Η δύσκολη πρόταση στο περίπτερο",
          text =
            "Ένας γνωστός από το σχολείο σου προτείνει να πάρετε κάτι μικρής αξίας από ένα κατάστημα χωρίς να πληρώσετε, λέγοντας πως «δεν θα το καταλάβει κανείς». Πώς αντιδράς;",
          choices =
            listOf(
              ChoiceOption("c1", "Αρνείσαι κατηγορηματικά και φεύγεις από εκεί", "Ειλικρίνεια", mapOf(LifeAxis.FAMILY to 3..5, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.15, 1, "Μένεις καθαρή και μακριά από μπλεξίματα.")),
              ChoiceOption("c2", "Μιλάς αμέσως σε έναν ενήλικα που εμπιστεύεσαι", "Ζήτηση βοήθειας", mapOf(LifeAxis.FAMILY to 4..7, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.10, 1, "Ζητάς στήριξη πριν γίνει λάθος.")),
              ChoiceOption("c3", "Πληρώνεις κανονικά ό,τι ήθελες και αλλάζεις παρέα", "Οικονομικά", mapOf(LifeAxis.MONEY to -2..0, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.15, 1, "Δείχνεις στην πράξη τα όριά σου.")),
              ChoiceOption("c4", "Δέχεσαι να συμμετέχεις από φόβο μήπως σε κοροϊδέψουν", "Ρίσκο", mapOf(LifeAxis.MONEY to 1..2, LifeAxis.FAMILY to -8..-5), ChoiceRisk(0.80, 5, "Μεγάλος κίνδυνος εντοπισμού, κλήσης γονιών και νομικών συνεπειών.")),
            ),
        ),
        SceneData(
          sceneId = "fb_goal_$suffix",
          tag = tag,
          title = "Πού θέλεις να πας;",
          text =
            "Σε μια συζήτηση επαγγελματικού προσανατολισμού στο σχολείο, ο καθηγητής ρωτά ποιες κατευθύνσεις και σπουδές σάς ενδιαφέρουν για το μέλλον. Τι κάνεις σήμερα;",
          choices =
            listOf(
              ChoiceOption("c1", "Σημειώνεις 2–3 τομείς που σου ταιριάζουν και ρωτάς λεπτομέρειες", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HAPPINESS to 2..4), ChoiceRisk(0.15, 1, "Αποκτάς πιο καθαρή εικόνα για τα επόμενα βήματα.")),
              ChoiceOption("c2", "Λες ειλικρινά ότι το ψάχνεις ακόμα και ζητάς υλικό", "Ειλικρινής εξομολόγηση", mapOf(LifeAxis.FAMILY to 2..4, LifeAxis.HAPPINESS to 2..5), ChoiceRisk(0.10, 1, "Δίνεις χρόνο στον εαυτό σου χωρίς άγχος.")),
              ChoiceOption("c3", "Ακούς τι λένε οι φίλες σου για να πάρετε παρόμοια πορεία", "Κοινωνικά", mapOf(LifeAxis.FRIENDSHIPS to 2..4, LifeAxis.CAREER_SCHOOL to -2..1), ChoiceRisk(0.35, 2, "Ομαδική επιλογή, ίσως όμως δεν ταιριάζει απόλυτα σε σένα.")),
              ChoiceOption("c4", "Δεν προσέχεις καθόλου στο μάθημα και σκιτσάρεις αδιάφορα", "Ρίσκο", mapOf(LifeAxis.CAREER_SCHOOL to -5..-2, LifeAxis.HAPPINESS to -3..-1), ChoiceRisk(0.65, 3, "Χάνεις μια καλή ευκαιρία να ανακαλύψεις τι σου αρέσει.")),
            ),
        ),
        SceneData(
          sceneId = "fb_doctor_$suffix",
          tag = tag,
          title = "Κούραση και φροντίδα υγείας",
          text =
            "Τις τελευταίες μέρες νιώθεις συχνά πονοκεφάλους και κούραση στο σχολείο. Η μαμά σου προτείνει να πάτε στον γιατρό και να μειώσεις τις οθόνες το βράδυ. Πώς το βλέπεις;",
          choices =
            listOf(
              ChoiceOption("c1", "Πας στον γιατρό και βάζεις όριο στις οθόνες μετά τις 23:00", "Υγεία", mapOf(LifeAxis.HEALTH to 4..7, LifeAxis.FAMILY to 2..4), ChoiceRisk(0.10, 1, "Προλαμβάνεις την εξάντληση.")),
              ChoiceOption("c2", "Υπόσχεσαι περισσότερο νερό και ξεκούραση αυτή την εβδομάδα", "Υγεία", mapOf(LifeAxis.HEALTH to 2..5, LifeAxis.HAPPINESS to 1..3), ChoiceRisk(0.20, 1, "Μικρή αλλά θετική αλλαγή.")),
              ChoiceOption("c3", "Λες να πάτε την άλλη εβδομάδα γιατί έχεις διαβάσματα", "Σπουδές", mapOf(LifeAxis.CAREER_SCHOOL to 1..3, LifeAxis.HEALTH to -3..-1), ChoiceRisk(0.40, 2, "Προλαβαίνεις το μάθημα, αλλά η κούραση μένει.")),
              ChoiceOption("c4", "Λες ψέματα ότι είσαι μια χαρά και ξενυχτάς πάλι στο κινητό", "Ψέμα", mapOf(LifeAxis.HEALTH to -7..-4, LifeAxis.FAMILY to -4..-2), ChoiceRisk(0.75, 3, "Η κόπωση μεγαλώνει και πέφτει η απόδοσή σου.")),
            ),
        ),
      )

    return yearSpecific + coreBank
  }

  /**
   * Section 1.7 / 6: Supportive trusted-adult scene when Happiness < 30 for 2 weeks or concerning intro.
   */
  fun getAdultSupportScene(year: String, chapter: Int, week: Int): SceneData =
    SceneData(
      sceneId = "support_${year}_c${chapter}_w$week",
      tag = "Στήριξη",
      title = "Κάποιος σε ακούει",
      text =
        "Τις τελευταίες μέρες το βάρος φαίνεται πιο μεγάλο και η διάθεσή σου έχει πέσει. Δεν χρειάζεται να το κουβαλάς μόνη σου: ένας γονέας, ένας καθηγητής ή ο σύμβουλος του σχολείου μπορεί να σταθεί δίπλα σου αν του ανοιχτείς.",
      choices =
        listOf(
          ChoiceOption(
            id = "sup_1",
            label = "Μιλάς ειλικρινά με έναν γονέα ή δικό σου ενήλικα",
            category = "Ζήτηση βοήθειας",
            effectRanges = mapOf(LifeAxis.FAMILY to 5..8, LifeAxis.HAPPINESS to 5..8),
            risk = ChoiceRisk(0.05, 1, "Μοιράζεσαι αυτό που νιώθεις και παίρνεις στήριξη."),
          ),
          ChoiceOption(
            id = "sup_2",
            label = "Ζητάς μια σύντομη κουβέντα με τον σύμβουλο του σχολείου",
            category = "Ζήτηση βοήθειας",
            effectRanges = mapOf(LifeAxis.HAPPINESS to 4..7, LifeAxis.HEALTH to 3..6),
            risk = ChoiceRisk(0.05, 1, "Ένα ασφαλές περιβάλλον για να βάλεις τάξη στις σκέψεις σου."),
          ),
          ChoiceOption(
            id = "sup_3",
            label = "Κοιμάσαι νωρίς και λες σε μια καλή φίλη πώς νιώθεις",
            category = "Υγεία",
            effectRanges = mapOf(LifeAxis.HEALTH to 3..6, LifeAxis.FRIENDSHIPS to 2..5),
            risk = ChoiceRisk(0.10, 1, "Απαλή φροντίδα εαυτού και σύνδεση."),
          ),
          ChoiceOption(
            id = "sup_4",
            label = "Αποφεύγεις όλους και κλείνεσαι στο δωμάτιο χωρίς να μιλήσεις",
            category = "Αποχώρηση",
            effectRanges = mapOf(LifeAxis.HAPPINESS to -6..-3, LifeAxis.FAMILY to -4..-2),
            risk = ChoiceRisk(0.70, 3, "Η απομόνωση κάνει το βάρος μεγαλύτερο."),
          ),
        ),
    )

  /**
   * Generates 3 ranked future scenarios sorted from highest probability to lowest probability,
   * summing strictly to 100%.
   */
  fun buildFutureOutlooks(state: GameState): List<FutureOutlook> {
    val health = state.bars.valueOf(LifeAxis.HEALTH)
    val happiness = state.bars.valueOf(LifeAxis.HAPPINESS)
    val money = state.bars.valueOf(LifeAxis.MONEY)
    val friends = state.bars.valueOf(LifeAxis.FRIENDSHIPS)
    val family = state.bars.valueOf(LifeAxis.FAMILY)
    val career = state.bars.valueOf(LifeAxis.CAREER_SCHOOL)
    val theftCount = state.habits["theft"]?.count ?: 0
    val substanceRisk = (state.habits["substance_use"]?.count ?: 0) >= 2 || state.habits["substance_use"]?.active == true
    val studyBonus = (state.habits["study_routine"]?.count ?: 0) * 6

    data class RawScenario(val title: String, val score: Int, val summary: String)

    val candidates =
      listOf(
        RawScenario(
          title = "Δυναμική Ακαδημαϊκή & Επαγγελματική Πορεία",
          score = (career * 1.3 + studyBonus + health * 0.4 + if (family >= 50) 15 else 0).toInt().coerceAtLeast(10),
          summary =
            "Επιτυχία σε σχολή ή κατεύθυνση που σε εκφράζει, με σταθερές βάσεις από τη συνέπεια στο διάβασμα (Καριέρα/Σχολείο $career/100).",
        ),
        RawScenario(
          title = "Ισορροπημένη Ζωή με Γερές Σχέσεις",
          score = ((friends + family + happiness) * 0.65 + health * 0.35 + if (theftCount == 0 && !substanceRisk) 20 else 0).toInt().coerceAtLeast(12),
          summary =
            "Σταθερή καθημερινότητα, ζεστοί δεσμοί με φίλους ($friends/100) και οικογένεια ($family/100), και καλή ψυχική ισορροπία.",
        ),
        RawScenario(
          title = "Ανεξάρτητη & Δημιουργική Διαδρομή (Πλάνο Β')",
          score = ((money + happiness + friends) * 0.55 + if (state.player.goalUnsure) 18 else 6).toInt().coerceAtLeast(10),
          summary =
            "Αξιοποιείς πρακτικές δεξιότητες, εργασία ή εναλλακτικές σπουδές, χτίζοντας σταδιακά τη δική σου οικονομική αυτονομία (Χρήματα $money/100).",
        ),
        RawScenario(
          title = "Πορεία Υψηλής Πίεσης & Ανάγκη Επανεκκίνησης",
          score = (((100 - health) + (100 - career) + (100 - happiness)) * 0.55 + theftCount * 18 + if (substanceRisk) 25 else 0).toInt().coerceAtLeast(8),
          summary =
            "Η κόπωση ή τα κενά του λυκείου φέρνουν προσωρινή επιβράδυνση· χρειάζεσαι συνειδητή ξεκούραση και στήριξη από δικούς σου ανθρώπους για νέα αρχή.",
        ),
      )

    val top3 = candidates.sortedByDescending { it.score }.take(3)
    val totalScore = top3.sumOf { it.score }.coerceAtLeast(1)

    var p1 = ((top3[0].score * 100.0) / totalScore).toInt().coerceIn(34, 80)
    var p2 = ((top3[1].score * 100.0) / totalScore).toInt().coerceIn(15, 45)
    if (p2 > p1) p2 = p1
    var p3 = 100 - p1 - p2
    if (p3 < 5) {
      val diff = 5 - p3
      p1 = (p1 - diff).coerceAtLeast(p2)
      p3 = 100 - p1 - p2
    }
    if (p3 > p2) {
      val avg = (p2 + p3) / 2
      p2 = avg + (p2 + p3) % 2
      p3 = avg
      p1 = 100 - p2 - p3
    }

    val percents = listOf(p1, p2, p3).sortedDescending()
    return top3.mapIndexed { idx, item ->
      FutureOutlook(
        rank = idx + 1,
        title = item.title,
        probabilityPercent = percents[idx],
        summary = item.summary,
      )
    }
  }

  /**
   * Section 10: Exact 8 ending profiles evaluated in strict priority order.
   */
  fun evaluateEndingProfile(state: GameState): EndingProfile {
    val theftCount = state.habits["theft"]?.count ?: 0
    val substanceCount = state.habits["substance_use"]?.count ?: 0
    val family = state.bars.valueOf(LifeAxis.FAMILY)
    val health = state.bars.valueOf(LifeAxis.HEALTH)
    val friends = state.bars.valueOf(LifeAxis.FRIENDSHIPS)
    val career = state.bars.valueOf(LifeAxis.CAREER_SCHOOL)
    val admitted = state.record.admitted

    val repeatedTheftNoCorrection = theftCount >= 2 && !admitted
    val addictionRisk = substanceCount >= 3 || state.habits["substance_use"]?.active == true

    return when {
      repeatedTheftNoCorrection && family < 40 ->
        EndingProfile(
          title = "Φυλακή ανηλίκων",
          description = "Κράτηση σε ίδρυμα, με ρεαλιστικές συνέπειες. Φαίνεται καθαρά τι χάνεται όταν οι επιλογές επαναλαμβάνονται.",
        )

      repeatedTheftNoCorrection && family >= 40 ->
        EndingProfile(
          title = "Μόνιμο αρχείο",
          description = "Σοβαρή επιτήρηση και περιορισμοί, χωρίς κράτηση, με στήριξη από το σπίτι.",
        )

      addictionRisk && theftCount > 0 && health < 35 ->
        EndingProfile(
          title = "Κατάρρευση",
          description = "Επείγουσα βοήθεια και ενήλικας στο πλευρό σου για να σταθείς ξανά στα πόδια σου.",
        )

      addictionRisk && health >= 35 ->
        EndingProfile(
          title = "Θεραπεία και ανάρρωση",
          description = "Μακρύς δρόμος με στήριξη και σταθερή απομάκρυνση από τις ουσίες.",
        )

      admitted && (friends >= 50 || family >= 50) ->
        EndingProfile(
          title = "Δεύτερη ευκαιρία",
          description = "Κοινωφελής δράση, ειλικρίνεια και επανένταξη με ανθρώπους δίπλα σου.",
        )

      admitted && friends < 50 && family < 50 ->
        EndingProfile(
          title = "Σιωπηλή επιστροφή",
          description = "Διόρθωση της πορείας, αλλά με μοναξιά και απώλειες στις σχέσεις.",
        )

      career >= 60 ->
        if (friends < 40 || family < 40) {
          EndingProfile(
            title = "Λαμπρή πορεία με ρωγμές",
            description = "Επιτυχία στο σχολείο και ευκαιρίες, αλλά με αισθητό κόστος στις σχέσεις.",
          )
        } else {
          EndingProfile(
            title = "Λαμπρή πορεία",
            description = "Υποτροφία ή δυνατές ευκαιρίες, με ισορροπία ανάμεσα σε στόχους και ανθρώπους.",
          )
        }

      else ->
        EndingProfile(
          title = "Ισορροπημένη ζωή",
          description = "Φυσικό τέλος, με μικρά λάθη, πολύτιμες αναμνήσεις και ανοιχτό ορίζοντα.",
        )
    }
  }

  /**
   * Section 9 Epilogue: "Το ταξίδι στο χρόνο" — 4 life snapshots (18, 25, 30, 35).
   */
  fun buildTimeTravelEpilogue(state: GameState): List<EpilogueSnapshot> {
    val health = state.bars.valueOf(LifeAxis.HEALTH)
    val happiness = state.bars.valueOf(LifeAxis.HAPPINESS)
    val money = state.bars.valueOf(LifeAxis.MONEY)
    val friends = state.bars.valueOf(LifeAxis.FRIENDSHIPS)
    val family = state.bars.valueOf(LifeAxis.FAMILY)
    val career = state.bars.valueOf(LifeAxis.CAREER_SCHOOL)

    val age18 =
      when {
        career >= 60 ->
          "Πετυχαίνεις σε σχολή της επιλογής σου και μπαίνεις στην ενήλικη ζωή με αυτοπεποίθηση."
        career >= 45 ->
          "Βρίσκεις μια καλή εναλλακτική διαδρομή σπουδών ή κατάρτισης που σου ταιριάζει."
        else ->
          "Παίρνεις λίγο χρόνο να ανασυνταχθείς και να δοκιμάσεις μια νέα αρχή με δικό σου ρυθμό."
      }

    val age25 =
      when {
        friends >= 55 && career >= 50 ->
          "Κάνεις τα πρώτα σταθερά επαγγελματικά σου βήματα έχοντας δίπλα σου φίλους από το σχολείο."
        friends < 40 ->
          "Επικεντρώνεσαι στη δουλειά και προσπαθείς συνειδητά να ξαναχτίσεις ουσιαστικές φιλίες."
        else ->
          "Ισορροπείς ανάμεσα στις πρώτες ευθύνες της δουλειάς και στις παρέες που κράτησαν."
      }

    val age30 =
      when {
        family >= 55 && money >= 50 && health >= 50 ->
          "Η σχέση με την οικογένειά σου, η υγεία και τα οικονομικά σου βρίσκονται σε σταθερή βάση."
        health < 45 ->
          "Μαθαίνεις να προσέχεις περισσότερο την υγεία και την ξεκούρασή σου μέσα στην καθημερινότητα."
        else ->
          "Χτίζεις βήμα-βήμα την ανεξαρτησία σου, αξιοποιώντας όσα έμαθες από τις επιλογές σου."
      }

    val age35 =
      when {
        happiness >= 55 && state.bars.average() >= 55 ->
          "Κοιτάς πίσω στην Α' Λυκείου με χαμόγελο: οι μικρές καθημερινές επιλογές σε έφεραν σε μια ζωή που νιώθεις δική σου."
        else ->
          "Καταλαβαίνεις πως καμία πορεία δεν είναι γραμμή ευθεία — και κάθε αλλαγή πορείας ανοίγει νέο δρόμο."
      }

    return listOf(
      EpilogueSnapshot("18 ετών · Γ' Λυκείου", age18),
      EpilogueSnapshot("25 ετών · Πρώτα βήματα", age25),
      EpilogueSnapshot("30 ετών · Ισορροπία", age30),
      EpilogueSnapshot("35 ετών · Το βλέμμα πίσω", age35),
    )
  }
}
