package com.example.data

import com.example.config.EngineConfig
import com.example.model.AppScreen
import com.example.model.ChoiceOption
import com.example.model.ChoiceRisk
import com.example.model.EndingProfile
import com.example.model.EpilogueSnapshot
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
   * Section 12: Chapter- and week-specific calm fallback scenes across Α', Β', and Γ' Λυκείου.
   */
  fun getFallbackSceneForWeek(
    year: String,
    chapter: Int,
    week: Int,
  ): SceneData {
    val sceneId = "fb_${year}_c${chapter}_w$week"
    val tag = "Κεφ. $chapter · Εβδ. $week"

    if (year == "B") {
      return when (chapter) {
        1 ->
          SceneData(
            sceneId = sceneId,
            tag = tag,
            title = "Νέα χρονιά, νέα ταυτότητα",
            text =
              "Στη Β' Λυκείου οι παρέες και οι καθηγητές σε βλέπουν ήδη μέσα από όσα έδειξες πέρυσι. Στο διάλειμμα ανοίγει συζήτηση για το τι κατεύθυνση και στόχο θέλει ο καθένας φέτος. Τι στάση κρατάς;",
            choices =
              listOf(
                ChoiceOption(
                  id = "c1",
                  label = "Μιλάς ανοιχτά για τον στόχο σου και ζητάς ιδέες",
                  category = "Σπουδές",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.FRIENDSHIPS to 1..4),
                  risk = ChoiceRisk(0.15, 1, "Δίνεις καθαρό στίγμα για τη χρονιά σου."),
                ),
                ChoiceOption(
                  id = "c2",
                  label = "Εστιάζεις πρώτα στην παρέα και αφήνεις τις επιλογές για αργότερα",
                  category = "Κοινωνικά",
                  effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 3..6, LifeAxis.CAREER_SCHOOL to -3..-1),
                  risk = ChoiceRisk(0.35, 2, "Χαλαρό ξεκίνημα, αλλά χάνεις λίγο ρυθμό."),
                ),
                ChoiceOption(
                  id = "c3",
                  label = "Κρατάς αποστάσεις και οργανώνεις μόνη σου το πρόγραμμά σου",
                  category = "Αποχώρηση",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.FRIENDSHIPS to -3..-1),
                  risk = ChoiceRisk(0.25, 2, "Περισσότερη συγκέντρωση, λιγότερη επαφή με τους άλλους."),
                ),
              ),
          )
        2 ->
          SceneData(
            sceneId = sceneId,
            tag = tag,
            title = "Η πίεση των βαθμών",
            text =
              "Τα διαγωνίσματα της Β' Λυκείου πέφτουν μαζεμένα αυτή την εβδομάδα. Έχεις μείνει λίγο πίσω στην ύλη και η κούραση αρχίζει να φαίνεται. Πώς διαχειρίζεσαι τις επόμενες μέρες;",
            choices =
              listOf(
                ChoiceOption(
                  id = "c1",
                  label = "Φτιάχνεις ρεαλιστικό πρόγραμμα με σταθερό ύπνο",
                  category = "Σπουδές",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..5, LifeAxis.HEALTH to 2..4),
                  risk = ChoiceRisk(0.15, 1, "Σταθερή πρόοδος χωρίς εξάντληση."),
                ),
                ChoiceOption(
                  id = "c2",
                  label = "Μένεις ξύπνια ως αργά για να τα καλύψεις όλα",
                  category = "Υγεία",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.HEALTH to -6..-3),
                  risk = ChoiceRisk(0.55, 3, "Καλύπτεις ύλη, αλλά χρεώνεις την αντοχή σου."),
                ),
                ChoiceOption(
                  id = "c3",
                  label = "Ζητάς βοήθεια από καθηγητή ή γονιό για όσα δυσκολεύουν",
                  category = "Ζήτηση βοήθειας",
                  effectRanges = mapOf(LifeAxis.FAMILY to 3..5, LifeAxis.CAREER_SCHOOL to 2..4),
                  risk = ChoiceRisk(0.10, 1, "Μοιράζεσαι την πίεση και βρίσκεις λύση."),
                ),
              ),
            habitUpdates = mapOf("study_routine" to 1),
          )
        3 ->
          SceneData(
            sceneId = sceneId,
            tag = tag,
            title = "Αλλαγή ή επιμονή",
            text =
              "Έρχονται στην επιφάνεια συνέπειες από παλαιότερες συνήθειες και επιλογές. Μια συζήτηση με δικούς σου ανθρώπους σε φέρνει μπροστά στο δίλημμα αν θα συνεχίσεις στον ίδιο ρυθμό ή θα αλλάξεις πορεία.",
            choices =
              listOf(
                ChoiceOption(
                  id = "c1",
                  label = "Παραδέχεσαι τι δεν δούλεψε και αλλάζεις συνήθεια",
                  category = "Ειλικρινής εξομολόγηση",
                  effectRanges = mapOf(LifeAxis.FAMILY to 4..6, LifeAxis.HAPPINESS to 3..5),
                  risk = ChoiceRisk(0.10, 1, "Κάνεις μια ώριμη διόρθωση πορείας."),
                ),
                ChoiceOption(
                  id = "c2",
                  label = "Προσπαθείς να τα μπαλώσεις μόνη σου σιωπηλά",
                  category = "Ψέμα",
                  effectRanges = mapOf(LifeAxis.HAPPINESS to -4..-2, LifeAxis.FAMILY to -4..-1),
                  risk = ChoiceRisk(0.45, 3, "Κρατάς το βάρος μέσα σου."),
                ),
                ChoiceOption(
                  id = "c3",
                  label = "Βάζεις προτεραιότητα στην υγεία και στις καθαρές σχέσεις",
                  category = "Υγεία",
                  effectRanges = mapOf(LifeAxis.HEALTH to 3..6, LifeAxis.FRIENDSHIPS to 2..4),
                  risk = ChoiceRisk(0.15, 1, "Ανακτάς ισορροπία πριν τη Γ' Λυκείου."),
                ),
              ),
          )
        else ->
          SceneData(
            sceneId = sceneId,
            tag = tag,
            title = "Το καλοκαίρι πριν τη Γ' Λυκείου",
            text =
              "Η Β' Λυκείου κλείνει και μπροστά σου είναι το καλοκαίρι πριν την τελευταία χρονιά. Πρέπει να αποφασίσεις πώς θα μοιράσεις τον χρόνο ανάμεσα σε προετοιμασία, χαρτζιλίκι και ξεκούραση.",
            choices =
              listOf(
                ChoiceOption(
                  id = "c1",
                  label = "Κάνεις ήπια προετοιμασία με χρόνο για μπάνια και φίλους",
                  category = "Σπουδές",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HAPPINESS to 2..4),
                  risk = ChoiceRisk(0.15, 1, "Ισορροπημένο ξεκίνημα για τη Γ' Λυκείου."),
                ),
                ChoiceOption(
                  id = "c2",
                  label = "Πιάνεις ελαφριά καλοκαιρινή δουλειά με άδεια γονιών",
                  category = "Οικονομικά",
                  effectRanges = mapOf(LifeAxis.MONEY to 4..7, LifeAxis.CAREER_SCHOOL to -2..1),
                  risk = ChoiceRisk(0.25, 2, "Αποκτάς εμπειρία και χρήματα, με λίγη κούραση."),
                ),
                ChoiceOption(
                  id = "c3",
                  label = "Αφιερώνεις το καλοκαίρι μόνο σε ξεκούραση και παρέα",
                  category = "Κοινωνικά",
                  effectRanges = mapOf(LifeAxis.HEALTH to 3..5, LifeAxis.FRIENDSHIPS to 3..5),
                  risk = ChoiceRisk(0.35, 2, "Γεμίζεις μπαταρίες, αλλά θα τρέξεις λίγο παραπάνω τον Σεπτέμβρη."),
                ),
              ),
          )
      }
    }

    if (year == "C") {
      return when (chapter) {
        1 ->
          SceneData(
            sceneId = sceneId,
            tag = tag,
            title = "Γ' Λυκείου · Στόχοι και αιτήσεις",
            text =
              "Η Γ' Λυκείου ξεκινά δυνατά και ήρθε η ώρα να ξεκαθαρίσεις τις σχολές που σε ενδιαφέρουν μαζί με ρεαλιστικές εναλλακτικές. Πώς οργανώνεις τις επιλογές σου;",
            choices =
              listOf(
                ChoiceOption(
                  id = "c1",
                  label = "Κρατάς τον βασικό σου στόχο και βάζεις 2–3 εναλλακτικές",
                  category = "Σπουδές",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HAPPINESS to 2..4),
                  risk = ChoiceRisk(0.15, 1, "Έχεις πλάνο ασφαλείας χωρίς να χάνεις το όνειρό σου."),
                ),
                ChoiceOption(
                  id = "c2",
                  label = "Συζητάς με την οικογένεια για να μην νιώθεις μόνη στην απόφαση",
                  category = "Οικογένεια",
                  effectRanges = mapOf(LifeAxis.FAMILY to 3..6, LifeAxis.HAPPINESS to 2..4),
                  risk = ChoiceRisk(0.10, 1, "Νιώθεις στήριξη στις αποφάσεις σου."),
                ),
                ChoiceOption(
                  id = "c3",
                  label = "Ρισκάρεις μόνο σε μία πολύ απαιτητική σχολή",
                  category = "Ρίσκο",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.HAPPINESS to -4..-1),
                  risk = ChoiceRisk(0.55, 3, "Μεγάλο κίνητρο, αλλά αυξημένο άγχος."),
                ),
              ),
          )
        2 ->
          SceneData(
            sceneId = sceneId,
            tag = tag,
            title = "Η τελική ευθεία πριν τις εξετάσεις",
            text =
              "Βρισκόμαστε στην καρδιά της προετοιμασίας. Το διάβασμα, ο ύπνος και η πίεση από το περιβάλλον δοκιμάζουν την αντοχή σου αυτή την εβδομάδα. Πώς αντιδράς;",
            choices =
              listOf(
                ChoiceOption(
                  id = "c1",
                  label = "Κρατάς σταθερό διάβασμα με μικρά διαλείμματα και ύπνο",
                  category = "Υγεία",
                  effectRanges = mapOf(LifeAxis.HEALTH to 3..5, LifeAxis.CAREER_SCHOOL to 3..5),
                  risk = ChoiceRisk(0.15, 1, "Προστατεύεις τη διαύγειά σου."),
                ),
                ChoiceOption(
                  id = "c2",
                  label = "Κλείνεσαι σε ατελείωτες ώρες χωρίς διάλειμμα",
                  category = "Σπουδές",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 2..6, LifeAxis.HEALTH to -6..-3),
                  risk = ChoiceRisk(0.55, 3, "Ανεβάζεις ρυθμό, αλλά κινδυνεύεις από κόπωση."),
                ),
                ChoiceOption(
                  id = "c3",
                  label = "Κάνεις μια ήρεμη βόλτα με φίλη για να αποφορτιστείς",
                  category = "Φιλία",
                  effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 3..5, LifeAxis.HAPPINESS to 3..5),
                  risk = ChoiceRisk(0.20, 1, "Ξελαμπικάρεις και επιστρέφεις πιο ήρεμη."),
                ),
              ),
          )
        else ->
          SceneData(
            sceneId = sceneId,
            tag = tag,
            title = "Οι Πανελλαδικές · Η στιγμή της κρίσης",
            text =
              "Έφτασαν οι Πανελλαδικές εξετάσεις και οι τελευταίες ημέρες πριν τα αποτελέσματα. Όλες οι μικρές επιλογές των τριών χρόνων βρίσκονται τώρα μπροστά σου. Πώς ζεις αυτές τις μέρες;",
            choices =
              listOf(
                ChoiceOption(
                  id = "c1",
                  label = "Μπαίνεις ψύχραιμη και δίνεις τον καλύτερό σου εαυτό",
                  category = "Σπουδές",
                  effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HAPPINESS to 2..5),
                  risk = ChoiceRisk(0.15, 1, "Η ηρεμία σε βοηθά να αποδώσεις όσα ξέρεις."),
                ),
                ChoiceOption(
                  id = "c2",
                  label = "Μοιράζεσαι το άγχος με τους γονείς και τους φίλους σου",
                  category = "Οικογένεια",
                  effectRanges = mapOf(LifeAxis.FAMILY to 3..6, LifeAxis.FRIENDSHIPS to 2..4),
                  risk = ChoiceRisk(0.10, 1, "Όποιο κι αν είναι το αποτέλεσμα, δεν είσαι μόνη."),
                ),
                ChoiceOption(
                  id = "c3",
                  label = "Σχεδιάζεις ήδη εναλλακτικό πλάνο ό,τι κι αν γίνει",
                  category = "Ειλικρίνεια",
                  effectRanges = mapOf(LifeAxis.HAPPINESS to 3..5, LifeAxis.CAREER_SCHOOL to 1..4),
                  risk = ChoiceRisk(0.15, 1, "Ξέρεις ότι μια εξέταση δεν ορίζει όλη τη ζωή σου."),
                ),
              ),
          )
      }
    }

    // Year A (Chapters 1..8)
    if (chapter == 6) {
      return SceneData(
        sceneId = sceneId,
        tag = tag,
        title = "Η πίεση στο πάρτι",
        text =
          "Σε μια βραδινή συγκέντρωση της παρέας, κάποιοι αρχίζουν να πιέζουν τους υπόλοιπους να δοκιμάσουν ποτό ή τσιγάρο για να «δείξουν ότι μεγάλωσαν». Τα βλέμματα στρέφονται πάνω σου. Πώς απαντάς;",
        choices =
          listOf(
            ChoiceOption(
              id = "c1",
              label = "Αρνείσαι σταθερά με χιούμορ και αλλάζεις θέμα",
              category = "Υγεία",
              effectRanges = mapOf(LifeAxis.HEALTH to 3..6, LifeAxis.HAPPINESS to 2..4),
              risk = ChoiceRisk(0.20, 1, "Κρατάς τα όριά σου χωρίς ένταση."),
            ),
            ChoiceOption(
              id = "c2",
              label = "Υποχωρείς στην πίεση της παρέας",
              category = "Ρίσκο",
              effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 1..3, LifeAxis.HEALTH to -6..-3),
              risk = ChoiceRisk(0.70, 4, "Ανοίγει δρόμος σε συνήθεια με κόστος στην υγεία."),
            ),
            ChoiceOption(
              id = "c3",
              label = "Φεύγεις νωρίτερα και μιλάς σε δικό σου ενήλικα",
              category = "Ζήτηση βοήθειας",
              effectRanges = mapOf(LifeAxis.FAMILY to 3..6, LifeAxis.HEALTH to 2..5),
              risk = ChoiceRisk(0.15, 1, "Προστατεύεις τον εαυτό σου και έχεις στήριξη."),
            ),
          ),
      )
    }

    if (chapter == 7) {
      return SceneData(
        sceneId = sceneId,
        tag = tag,
        title = "Η δύσκολη πρόταση",
        text =
          "Ένας γνωστός από το σχολείο σου προτείνει να πάρετε κάτι μικρής αξίας από ένα κατάστημα χωρίς να πληρώσετε, λέγοντας πως «δεν θα το καταλάβει κανείς». Νιώθεις πίεση να αποδείξεις κάτι, αλλά ξέρεις τις συνέπειες. Τι κάνεις;",
        choices =
          listOf(
            ChoiceOption(
              id = "c1",
              label = "Αρνείσαι κατηγορηματικά και απομακρύνεσαι",
              category = "Ειλικρίνεια",
              effectRanges = mapOf(LifeAxis.FAMILY to 3..5, LifeAxis.HAPPINESS to 2..4),
              risk = ChoiceRisk(0.15, 1, "Μένεις καθαρή και αποφεύγεις νομικό πρόβλημα."),
            ),
            ChoiceOption(
              id = "c2",
              label = "Δέχεσαι να συμμετέχεις από φόβο μήπως σε κοροϊδέψουν",
              category = "Ρίσκο",
              effectRanges = mapOf(LifeAxis.MONEY to 1..3, LifeAxis.FAMILY to -7..-4),
              risk = ChoiceRisk(0.75, 5, "Μεγάλος κίνδυνος εντοπισμού, κλήσης γονιών και συνεπειών."),
            ),
            ChoiceOption(
              id = "c3",
              label = "Μιλάς αμέσως σε έναν ενήλικα που εμπιστεύεσαι",
              category = "Ζήτηση βοήθειας",
              effectRanges = mapOf(LifeAxis.FAMILY to 4..7, LifeAxis.HAPPINESS to 2..4),
              risk = ChoiceRisk(0.10, 1, "Ζητάς στήριξη πριν μπλέξεις."),
            ),
          ),
      )
    }

    if (chapter == 8) {
      return SceneData(
        sceneId = sceneId,
        tag = tag,
        title = "Το τέλος της Α' Λυκείου & ο στόχος",
        text =
          "Η Α' Λυκείου ολοκληρώνεται. Οι καθηγητές και οι γονείς ρωτούν προς τα πού θέλεις να κινηθείς στη συνέχεια και πώς σκέφτεσαι το καλοκαίρι σου. Τι επιλέγεις;",
        choices =
          listOf(
            ChoiceOption(
              id = "c1",
              label = "Ορίζεις έναν στόχο σπουδών και ένα ήπιο πλάνο καλοκαιριού",
              category = "Σπουδές",
              effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HAPPINESS to 2..4),
              risk = ChoiceRisk(0.15, 1, "Κλείνεις τη χρονιά με ξεκάθαρο προσανατολισμό."),
            ),
            ChoiceOption(
              id = "c2",
              label = "Λες ειλικρινά ότι ψάχνεις ακόμα τι σου ταιριάζει",
              category = "Ειλικρινής εξομολόγηση",
              effectRanges = mapOf(LifeAxis.FAMILY to 3..5, LifeAxis.HAPPINESS to 2..5),
              risk = ChoiceRisk(0.10, 1, "Δίνεις χρόνο στον εαυτό σου να εξερευνήσει."),
            ),
            ChoiceOption(
              id = "c3",
              label = "Αποφασίζεις να ξεκουραστείς πρώτα με την παρέα σου",
              category = "Κοινωνικά",
              effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 3..5, LifeAxis.HEALTH to 2..4),
              risk = ChoiceRisk(0.20, 1, "Ανακτάς δυνάμεις για τη Β' Λυκείου."),
            ),
          ),
      )
    }

    val slot = ((chapter - 1) * 4 + week) % 6
    return when (slot) {
      1 ->
        SceneData(
          sceneId = sceneId,
          tag = tag,
          title = "Η πρώτη μέρα στο διάλειμμα",
          text =
            "Χτυπάει το κουδούνι για το μεγάλο διάλειμμα. Μια ομάδα συμμαθητριών που γελάει κοντά στα παγκάκια σου κάνει νόημα να κάτσεις μαζί τους, ενώ λίγο πιο πέρα βλέπεις την παλιά σου φίλη να περιμένει μόνη της. Πώς κινείσαι;",
          choices =
            listOf(
              ChoiceOption(
                id = "c1",
                label = "Ενώνεσαι με την ομάδα",
                category = "Κοινωνικά",
                effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 3..6, LifeAxis.HAPPINESS to 1..4),
                risk = ChoiceRisk(0.15, 1, "Νέες γνωριμίες, αλλά ίσως στενοχωρηθεί η παλιά σου φίλη."),
              ),
              ChoiceOption(
                id = "c2",
                label = "Πας στην παλιά σου φίλη",
                category = "Φιλία",
                effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 2..5, LifeAxis.HAPPINESS to 2..5),
                risk = ChoiceRisk(0.10, 1, "Κρατάς τη σταθερή σου σχέση, αλλά χάνεις μια πρώτη επαφή."),
              ),
              ChoiceOption(
                id = "c3",
                label = "Κάθεσαι μόνη σου να ηρεμήσεις",
                category = "Αποχώρηση",
                effectRanges = mapOf(LifeAxis.FRIENDSHIPS to -4..-1, LifeAxis.HEALTH to 1..3),
                risk = ChoiceRisk(0.25, 2, "Παίρνεις ανάσα, αλλά μένεις λίγο έξω από το κλίμα."),
              ),
            ),
        )

      2 ->
        SceneData(
          sceneId = sceneId,
          tag = tag,
          title = "1 π.μ. και τα μηνύματα δεν σταματούν",
          text =
            "Είναι 1 τα ξημερώματα και αύριο γράφεις τεστ. Στο ομαδικό chat της παρέας στέλνουν συνέχεια memes και σχόλια, και νιώθεις ότι αν κλείσεις το κινητό θα χάσεις κάτι σημαντικό. Τι αποφασίζεις;",
          choices =
            listOf(
              ChoiceOption(
                id = "c1",
                label = "Κλείνεις το κινητό και κοιμάσαι",
                category = "Υγεία",
                effectRanges = mapOf(LifeAxis.HEALTH to 3..6, LifeAxis.CAREER_SCHOOL to 2..5),
                risk = ChoiceRisk(0.10, 1, "Ξεκουράζεσαι καλά, αν και αύριο θα σου εξηγήσουν τα αστεία."),
              ),
              ChoiceOption(
                id = "c2",
                label = "Απαντάς για 10 λεπτά ακόμα",
                category = "Κοινωνικά",
                effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 2..4, LifeAxis.HEALTH to -4..-1),
                risk = ChoiceRisk(0.40, 2, "Μένεις μέσα στο κλίμα, αλλά ο ύπνος μικραίνει."),
              ),
              ChoiceOption(
                id = "c3",
                label = "Μένεις ξύπνια για όλη την κουβέντα",
                category = "Ρίσκο",
                effectRanges = mapOf(LifeAxis.HEALTH to -7..-4, LifeAxis.CAREER_SCHOOL to -6..-2),
                risk = ChoiceRisk(0.70, 3, "Η κούραση θα φανεί στο αυριανό τεστ."),
              ),
            ),
          habitUpdates = mapOf("late_phone" to 1, "sleep_debt" to 1),
        )

      3 ->
        SceneData(
          sceneId = sceneId,
          tag = tag,
          title = "Το πορτοφόλι στο λεωφορείο",
          text =
            "Γυρίζοντας από το σχολείο με το λεωφορείο, βλέπεις κάτω από το κάθισμα ένα πορτοφόλι με λίγα χαρτονομίσματα και μια κάρτα μαθητή. Γύρω σου δεν κοιτάζει κανείς. Τι επιλέγεις να κάνεις;",
          choices =
            listOf(
              ChoiceOption(
                id = "c1",
                label = "Το παραδίδεις στον οδηγό",
                category = "Ειλικρίνεια",
                effectRanges = mapOf(LifeAxis.HAPPINESS to 3..6, LifeAxis.FAMILY to 2..4),
                risk = ChoiceRisk(0.05, 1, "Ήσυχη συνείδηση και καλή πράξη."),
              ),
              ChoiceOption(
                id = "c2",
                label = "Το δίνεις στη μαμά σου για να το βρείτε",
                category = "Οικογένεια",
                effectRanges = mapOf(LifeAxis.FAMILY to 3..6, LifeAxis.HAPPINESS to 2..4),
                risk = ChoiceRisk(0.05, 1, "Μοιράζεσαι την ευθύνη με έναν δικό σου ενήλικα."),
              ),
              ChoiceOption(
                id = "c3",
                label = "Κρατάς τα χρήματα για σένα",
                category = "Ρίσκο",
                effectRanges = mapOf(LifeAxis.MONEY to 4..7, LifeAxis.HAPPINESS to -6..-3),
                risk = ChoiceRisk(0.65, 4, "Εύκολα χρήματα τώρα, αλλά βάρος και ρίσκο στη συνέχεια."),
              ),
            ),
        )

      4 ->
        SceneData(
          sceneId = sceneId,
          tag = tag,
          title = "Η ομαδική εργασία της Παρασκευής",
          text =
            "Η προθεσμία για την ομαδική εργασία πλησιάζει και ένα μέλος της ομάδας δεν έχει στείλει το κομμάτι του. Οι υπόλοιπες προτείνουν είτε να το καλύψετε μόνες σας απόψε είτε να το αναφέρετε στον καθηγητή. Τι προτείνεις;",
          choices =
            listOf(
              ChoiceOption(
                id = "c1",
                label = "Οργανώνεις μοίρασμα και μιλάς ήρεμα στη φίλη",
                category = "Σπουδές",
                effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.FRIENDSHIPS to 1..4),
                risk = ChoiceRisk(0.15, 1, "Λίγη έξτρα δουλειά απόψε, αλλά σώζεις και τη σχέση."),
              ),
              ChoiceOption(
                id = "c2",
                label = "Το φτιάχνεις όλο μόνη σου χωρίς να πεις τίποτα",
                category = "Σπουδές",
                effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 2..5, LifeAxis.HEALTH to -4..-1),
                risk = ChoiceRisk(0.35, 2, "Παίρνεις καλό βαθμό, αλλά εξαντλείσαι."),
              ),
              ChoiceOption(
                id = "c3",
                label = "Αναβάλλετε την παράδοση για αργότερα",
                category = "Ρίσκο",
                effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to -5..-2, LifeAxis.HAPPINESS to 1..3),
                risk = ChoiceRisk(0.60, 3, "Η καθυστέρηση κοστίζει στη βαθμολογία."),
              ),
            ),
        )

      5 ->
        SceneData(
          sceneId = sceneId,
          tag = tag,
          title = "Το χαρτζιλίκι και η έξοδος",
          text =
            "Η παρέα κανονίζει σινεμά και φαγητό το Σάββατο, αλλά τα χρήματά σου φτάνουν οριακά μέχρι το τέλος της εβδομάδας. Μια φίλη προτείνει να σου δανείσει, ενώ σκέφτεσαι αν είναι καλύτερα να προτείνεις βόλτα χωρίς έξοδα.",
          choices =
            listOf(
              ChoiceOption(
                id = "c1",
                label = "Προτείνεις καφέ ή βόλτα στο πάρκο χωρίς έξοδα",
                category = "Οικονομικά",
                effectRanges = mapOf(LifeAxis.MONEY to 3..5, LifeAxis.FRIENDSHIPS to 1..4),
                risk = ChoiceRisk(0.15, 1, "Ειλικρινής λύση που προστατεύει το πορτοφόλι σου."),
              ),
              ChoiceOption(
                id = "c2",
                label = "Πας κανονικά και ξοδεύεις ό,τι σου έμεινε",
                category = "Κοινωνικά",
                effectRanges = mapOf(LifeAxis.FRIENDSHIPS to 3..5, LifeAxis.MONEY to -6..-3),
                risk = ChoiceRisk(0.45, 2, "Περνάς καλά απόψε, αλλά μένεις χωρίς χαρτζιλίκι."),
              ),
              ChoiceOption(
                id = "c3",
                label = "Δανείζεσαι και λες στο σπίτι ότι θες λεφτά για υλικά",
                category = "Ψέμα",
                effectRanges = mapOf(LifeAxis.MONEY to 2..4, LifeAxis.FAMILY to -5..-2),
                risk = ChoiceRisk(0.65, 3, "Κερδίζεις την έξοδο, αλλά χαλάει η εμπιστοσύνη."),
              ),
            ),
        )

      else ->
        SceneData(
          sceneId = sceneId,
          tag = tag,
          title = "Ο απολογισμός του μήνα",
          text =
            "Τέλος της εβδομάδας και οι γονείς σου ρωτούν ήρεμα πώς πάνε τα μαθήματα, οι παρέες και το πρόγραμμά σου. Ξέρεις ότι κάποιες μέρες δεν διάβασες όσο υποσχέθηκες. Πώς τους απαντάς;",
          choices =
            listOf(
              ChoiceOption(
                id = "c1",
                label = "Λες την αλήθεια και ζητάς πλάνο μαζί τους",
                category = "Ειλικρινής εξομολόγηση",
                effectRanges = mapOf(LifeAxis.FAMILY to 4..7, LifeAxis.CAREER_SCHOOL to 2..5),
                risk = ChoiceRisk(0.10, 1, "Λίγη αυστηρότητα τώρα, αλλά στήριξη και εμπιστοσύνη."),
              ),
              ChoiceOption(
                id = "c2",
                label = "Λες ότι όλα πάνε τέλεια για να μην ανησυχήσουν",
                category = "Ψέμα",
                effectRanges = mapOf(LifeAxis.FAMILY to -5..-2, LifeAxis.HAPPINESS to -3..-1),
                risk = ChoiceRisk(0.45, 3, "Ηρεμία για απόψε, αλλά τα κενά μένουν."),
              ),
              ChoiceOption(
                id = "c3",
                label = "Υπόσχεσαι εντατικό διάβασμα από αύριο",
                category = "Σπουδές",
                effectRanges = mapOf(LifeAxis.CAREER_SCHOOL to 3..6, LifeAxis.HEALTH to -3..-1),
                risk = ChoiceRisk(0.30, 2, "Ανεβάζεις ρυθμό, πρόσεξε μόνο την κούραση."),
              ),
            ),
        )
    }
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
            label = "Κάνεις ένα μικρό βήμα: κοιμάσαι νωρίς και λες σε μια φίλη πώς νιώθεις",
            category = "Υγεία",
            effectRanges = mapOf(LifeAxis.HEALTH to 3..6, LifeAxis.FRIENDSHIPS to 2..5),
            risk = ChoiceRisk(0.10, 1, "Απαλή φροντίδα εαυτού και σύνδεση."),
          ),
        ),
    )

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
