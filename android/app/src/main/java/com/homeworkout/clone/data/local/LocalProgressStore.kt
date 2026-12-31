package com.homeworkout.clone.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private val Context.progressDataStore by preferencesDataStore(name = "homeworkout_local_state")

data class LocalSessionRecord(
    val id: String = UUID.randomUUID().toString(),
    val workoutId: Int,
    val title: String,
    val imageKey: String,
    val localDate: String, // YYYY-MM-DD
    val timestampLabel: String, // e.g. "Dec 4, 4:09 pm"
    val durationSec: Int,
    val caloriesKcal: Double,
    val rating: String? = null
)

data class LocalWeightEntry(
    val id: String = UUID.randomUUID().toString(),
    val loggedDate: String, // YYYY-MM-DD
    val weightKg: Double
)

data class LocalCustomExerciseRef(
    val exerciseId: Int,
    val mode: String, // "TIME" or "REPS"
    val targetValue: Int,
    val restAfterSec: Int = 25
)

data class LocalCustomWorkout(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val exercises: List<LocalCustomExerciseRef>
)

data class PausedWorkoutProgress(
    val workoutId: Int,
    val exerciseIndex: Int,
    val totalExercises: Int,
    val percentComplete: Int,
    val quitReason: String? = null
)

data class LocalFeedbackNote(
    val workoutId: Int? = null,
    val rating: String? = null,
    val quitReason: String? = null,
    val message: String,
    val timestampLabel: String
)

data class LocalAiPlan(
    val planTitle: String,
    val planSubtitle: String,
    val dailyTimeLabel: String,
    val levelLabel: String,
    val targetAreaLabel: String,
    val equipmentLabel: String,
    val coachingNote: String,
    val safetyFilters: List<String> = emptyList(),
    val recommendedWorkoutIds: List<Int> = emptyList(),
    val excludedExerciseCount: Int = 0,
    val modelUsed: String = "groq"
)

data class AppLocalState(
    val userName: String = "",
    val userEmail: String = "",
    val avatarUrl: String? = null,
    val userPhone: String = "",
    val userAddress: String = "",
    val userBio: String = "",
    val healthNotes: String = "",
    val isSignedIn: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val showFirstWorkoutPopup: Boolean = false,
    val gender: String = "Male",
    val focusAreas: List<String> = emptyList(),
    val concerns: List<String> = emptyList(),
    val pushupLevel: String = "Beginner",
    val activityLevel: String = "Lightly active",
    val aiPlan: LocalAiPlan? = null,
    val weeklyGoalDays: Int = 4,
    val firstDayOfWeek: String = "SUNDAY",
    val heightCm: Double = 170.0,
    val currentWeightKg: Double? = null,
    val sessions: List<LocalSessionRecord> = emptyList(),
    val walkSessions: List<com.homeworkout.clone.data.remote.WalkSessionItemDto> = emptyList(),
    val weightLogs: List<LocalWeightEntry> = emptyList(),
    val customWorkouts: List<LocalCustomWorkout> = emptyList(),
    val recentSearches: List<String> = listOf("push", "abs"),
    val pausedProgress: Map<Int, PausedWorkoutProgress> = emptyMap(),
    val planCompletedDays: Map<String, Set<Int>> = emptyMap(),
    val exerciseReactions: Map<Int, String> = emptyMap(), // exerciseId -> "LIKE" | "DISLIKE"
    val feedbackNotes: List<LocalFeedbackNote> = emptyList(),
    val adaptiveRestOffsetSec: Int = 0,
    val restSec: Int = 25,
    val countdownSec: Int = 15,
    val ttsEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val halfwayCueEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val musicVolume: Float = 0.35f,
    val unitSystem: String = "METRIC", // METRIC or IMPERIAL
    val languageLabel: String = "Default",
    val healthConnectEnabled: Boolean = false,
    val saleBannerDismissed: Boolean = false,
    val completedEmails: Set<String> = emptySet()
) {
    val totalWorkouts: Int get() = sessions.size
    val totalCalories: Double get() = sessions.sumOf { it.caloriesKcal }
    val totalMinutes: Int get() = (sessions.sumOf { it.durationSec } / 60.0).toInt()

    val bmi: Double?
        get() {
            val w = currentWeightKg ?: return null
            if (heightCm <= 0.0) return null
            val m = heightCm / 100.0
            return w / (m * m)
        }

    fun completedDatesSet(): Set<String> = sessions.map { it.localDate }.toSet()

    fun weekStartFor(today: LocalDate = LocalDate.now()): LocalDate {
        val target = runCatching { java.time.DayOfWeek.valueOf(firstDayOfWeek.uppercase()) }
            .getOrDefault(java.time.DayOfWeek.SUNDAY)
        val offset = (today.dayOfWeek.value - target.value + 7) % 7
        return today.minusDays(offset.toLong())
    }

    fun currentWeekCompletedCount(today: LocalDate = LocalDate.now()): Int {
        val weekStart = weekStartFor(today)
        val dates = completedDatesSet()
        var count = 0
        for (i in 0..6) {
            if (dates.contains(weekStart.plusDays(i.toLong()).toString())) count++
        }
        return count
    }

    fun computeStreaks(today: LocalDate = LocalDate.now()): Pair<Int, Int> {
        val parsed = completedDatesSet().mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }.sorted()
        if (parsed.isEmpty()) return 0 to 0

        var best = 1
        var run = 1
        for (i in 1 until parsed.size) {
            val diff = ChronoUnit.DAYS.between(parsed[i - 1], parsed[i])
            if (diff == 1L) {
                run++
                if (run > best) best = run
            } else if (diff > 1L) {
                run = 1
            }
        }

        val last = parsed.last()
        val gapToToday = ChronoUnit.DAYS.between(last, today)
        var current = 0
        if (gapToToday in 0..1) {
            current = 1
            for (i in parsed.lastIndex - 1 downTo 0) {
                if (ChronoUnit.DAYS.between(parsed[i], parsed[i + 1]) == 1L) current++
                else break
            }
        }
        return current to best
    }
}

@Singleton
class LocalProgressStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val gson = Gson()

    private object Keys {
        val WEEKLY_GOAL = intPreferencesKey("weekly_goal_days")
        val FIRST_DAY_OF_WEEK = stringPreferencesKey("first_day_of_week")
        val HEIGHT_CM = stringPreferencesKey("height_cm")
        val CURRENT_WEIGHT = stringPreferencesKey("current_weight_kg")
        val SESSIONS_JSON = stringPreferencesKey("sessions_json")
        val WALK_SESSIONS_JSON = stringPreferencesKey("walk_sessions_json")
        val WEIGHTS_JSON = stringPreferencesKey("weights_json")
        val CUSTOM_WORKOUTS_JSON = stringPreferencesKey("custom_workouts_json")
        val RECENT_SEARCHES_JSON = stringPreferencesKey("recent_searches_json")
        val PAUSED_JSON = stringPreferencesKey("paused_progress_json")
        val PLAN_DAYS_JSON = stringPreferencesKey("plan_completed_days_json")
        val REST_SEC = intPreferencesKey("pref_rest_sec")
        val COUNTDOWN_SEC = intPreferencesKey("pref_countdown_sec")
        val TTS_ENABLED = booleanPreferencesKey("pref_tts_enabled")
        val SFX_ENABLED = booleanPreferencesKey("pref_sfx_enabled")
        val HALFWAY_CUE = booleanPreferencesKey("pref_halfway_cue")
        val MUSIC_ENABLED = booleanPreferencesKey("pref_music_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("pref_music_volume")
        val UNIT_SYSTEM = stringPreferencesKey("pref_unit_system")
        val LANGUAGE = stringPreferencesKey("pref_language")
        val HEALTH_CONNECT = booleanPreferencesKey("pref_health_connect")
        val SALE_DISMISSED = booleanPreferencesKey("pref_sale_dismissed")
        val EXERCISE_REACTIONS_JSON = stringPreferencesKey("exercise_reactions_json")
        val FEEDBACK_NOTES_JSON = stringPreferencesKey("feedback_notes_json")
        val ADAPTIVE_REST_OFFSET = intPreferencesKey("adaptive_rest_offset_sec")
        val USER_NAME = stringPreferencesKey("auth_user_name")
        val USER_EMAIL = stringPreferencesKey("auth_user_email")
        val AVATAR_URL = stringPreferencesKey("profile_avatar_url")
        val USER_PHONE = stringPreferencesKey("profile_phone")
        val USER_ADDRESS = stringPreferencesKey("profile_address")
        val USER_BIO = stringPreferencesKey("profile_bio")
        val HEALTH_NOTES = stringPreferencesKey("profile_health_notes")
        val IS_SIGNED_IN = booleanPreferencesKey("auth_is_signed_in")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SHOW_FIRST_WORKOUT_POPUP = booleanPreferencesKey("show_first_workout_popup")
        val GENDER = stringPreferencesKey("onb_gender")
        val FOCUS_AREAS_JSON = stringPreferencesKey("onb_focus_areas_json")
        val CONCERNS_JSON = stringPreferencesKey("onb_concerns_json")
        val PUSHUP_LEVEL = stringPreferencesKey("onb_pushup_level")
        val ACTIVITY_LEVEL = stringPreferencesKey("onb_activity_level")
        val AI_PLAN_JSON = stringPreferencesKey("ai_plan_json")
        val COMPLETED_EMAILS_JSON = stringPreferencesKey("completed_emails_json")
    }

    val stateFlow: Flow<AppLocalState> = context.progressDataStore.data.map { p ->
        val sessions: List<LocalSessionRecord> = parseJson(
            p[Keys.SESSIONS_JSON],
            object : TypeToken<List<LocalSessionRecord>>() {}.type,
            emptyList()
        )
        val walkSessions: List<com.homeworkout.clone.data.remote.WalkSessionItemDto> = parseJson(
            p[Keys.WALK_SESSIONS_JSON],
            object : TypeToken<List<com.homeworkout.clone.data.remote.WalkSessionItemDto>>() {}.type,
            emptyList()
        )
        val weights: List<LocalWeightEntry> = parseJson(
            p[Keys.WEIGHTS_JSON],
            object : TypeToken<List<LocalWeightEntry>>() {}.type,
            emptyList()
        )
        val customWorkouts: List<LocalCustomWorkout> = parseJson(
            p[Keys.CUSTOM_WORKOUTS_JSON],
            object : TypeToken<List<LocalCustomWorkout>>() {}.type,
            emptyList()
        )
        val recent: List<String> = parseJson(
            p[Keys.RECENT_SEARCHES_JSON],
            object : TypeToken<List<String>>() {}.type,
            listOf("push")
        )
        val paused: Map<Int, PausedWorkoutProgress> = parseJson(
            p[Keys.PAUSED_JSON],
            object : TypeToken<Map<Int, PausedWorkoutProgress>>() {}.type,
            emptyMap()
        )
        val planDays: Map<String, Set<Int>> = parseJson(
            p[Keys.PLAN_DAYS_JSON],
            object : TypeToken<Map<String, Set<Int>>>() {}.type,
            emptyMap()
        )
        val reactions: Map<Int, String> = parseJson(
            p[Keys.EXERCISE_REACTIONS_JSON],
            object : TypeToken<Map<Int, String>>() {}.type,
            emptyMap()
        )
        val notes: List<LocalFeedbackNote> = parseJson(
            p[Keys.FEEDBACK_NOTES_JSON],
            object : TypeToken<List<LocalFeedbackNote>>() {}.type,
            emptyList()
        )
        val aiPlan: LocalAiPlan? = p[Keys.AI_PLAN_JSON]?.let {
            runCatching { gson.fromJson(it, LocalAiPlan::class.java) }.getOrNull()
        }
        val focusList: List<String> = parseJson(
            p[Keys.FOCUS_AREAS_JSON],
            object : TypeToken<List<String>>() {}.type,
            emptyList()
        )
        val concernsList: List<String> = parseJson(
            p[Keys.CONCERNS_JSON],
            object : TypeToken<List<String>>() {}.type,
            emptyList()
        )
        val completedEmailsSet: Set<String> = parseJson(
            p[Keys.COMPLETED_EMAILS_JSON],
            object : TypeToken<Set<String>>() {}.type,
            emptySet()
        )
        AppLocalState(
            userName = p[Keys.USER_NAME] ?: "",
            userEmail = p[Keys.USER_EMAIL] ?: "",
            avatarUrl = p[Keys.AVATAR_URL],
            userPhone = p[Keys.USER_PHONE] ?: "",
            userAddress = p[Keys.USER_ADDRESS] ?: "",
            userBio = p[Keys.USER_BIO] ?: "",
            healthNotes = p[Keys.HEALTH_NOTES] ?: "",
            isSignedIn = p[Keys.IS_SIGNED_IN] ?: false,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            showFirstWorkoutPopup = p[Keys.SHOW_FIRST_WORKOUT_POPUP] ?: false,
            gender = p[Keys.GENDER] ?: "Male",
            focusAreas = focusList,
            concerns = concernsList,
            pushupLevel = p[Keys.PUSHUP_LEVEL] ?: "Beginner",
            activityLevel = p[Keys.ACTIVITY_LEVEL] ?: "Lightly active",
            aiPlan = aiPlan,
            weeklyGoalDays = p[Keys.WEEKLY_GOAL] ?: 4,
            firstDayOfWeek = p[Keys.FIRST_DAY_OF_WEEK] ?: "SUNDAY",
            heightCm = p[Keys.HEIGHT_CM]?.toDoubleOrNull() ?: 170.0,
            currentWeightKg = p[Keys.CURRENT_WEIGHT]?.toDoubleOrNull(),
            sessions = sessions,
            walkSessions = walkSessions,
            weightLogs = weights,
            customWorkouts = customWorkouts,
            recentSearches = recent,
            pausedProgress = paused,
            planCompletedDays = planDays,
            exerciseReactions = reactions,
            feedbackNotes = notes,
            adaptiveRestOffsetSec = p[Keys.ADAPTIVE_REST_OFFSET] ?: 0,
            restSec = p[Keys.REST_SEC] ?: 25,
            countdownSec = p[Keys.COUNTDOWN_SEC] ?: 15,
            ttsEnabled = p[Keys.TTS_ENABLED] ?: true,
            sfxEnabled = p[Keys.SFX_ENABLED] ?: true,
            halfwayCueEnabled = p[Keys.HALFWAY_CUE] ?: true,
            completedEmails = completedEmailsSet,
            musicEnabled = p[Keys.MUSIC_ENABLED] ?: true,
            musicVolume = p[Keys.MUSIC_VOLUME] ?: 0.35f,
            unitSystem = p[Keys.UNIT_SYSTEM] ?: "METRIC",
            languageLabel = p[Keys.LANGUAGE] ?: "Default",
            healthConnectEnabled = p[Keys.HEALTH_CONNECT] ?: false,
            saleBannerDismissed = p[Keys.SALE_DISMISSED] ?: false
        )
    }

    private fun <T> parseJson(raw: String?, type: java.lang.reflect.Type, fallback: T): T {
        if (raw.isNullOrBlank()) return fallback
        return runCatching { gson.fromJson<T>(raw, type) }.getOrNull() ?: fallback
    }

    suspend fun setWeeklyGoalDays(days: Int) {
        context.progressDataStore.edit { it[Keys.WEEKLY_GOAL] = days.coerceIn(1, 7) }
    }

    suspend fun setWeeklyGoal(days: Int, firstDayOfWeek: String) {
        context.progressDataStore.edit {
            it[Keys.WEEKLY_GOAL] = days.coerceIn(1, 7)
            it[Keys.FIRST_DAY_OF_WEEK] = firstDayOfWeek.uppercase()
        }
    }

    suspend fun setBodyMetrics(heightCm: Double, weightKg: Double?) {
        context.progressDataStore.edit {
            it[Keys.HEIGHT_CM] = heightCm.coerceIn(100.0, 250.0).toString()
            if (weightKg != null) it[Keys.CURRENT_WEIGHT] = weightKg.coerceIn(20.0, 350.0).toString()
        }
    }

    suspend fun addWeightLog(weightKg: Double, date: LocalDate = LocalDate.now()) {
        context.progressDataStore.edit { p ->
            val current: MutableList<LocalWeightEntry> = parseJson(
                p[Keys.WEIGHTS_JSON],
                object : TypeToken<MutableList<LocalWeightEntry>>() {}.type,
                mutableListOf()
            )
            val dateStr = date.toString()
            current.removeAll { it.loggedDate == dateStr }
            current.add(LocalWeightEntry(loggedDate = dateStr, weightKg = weightKg))
            current.sortBy { it.loggedDate }
            p[Keys.WEIGHTS_JSON] = gson.toJson(current)
            p[Keys.CURRENT_WEIGHT] = weightKg.toString()
        }
    }

    suspend fun addCompletedSession(record: LocalSessionRecord, planSlug: String? = null, dayNumber: Int? = null) {
        context.progressDataStore.edit { p ->
            val list: MutableList<LocalSessionRecord> = parseJson(
                p[Keys.SESSIONS_JSON],
                object : TypeToken<MutableList<LocalSessionRecord>>() {}.type,
                mutableListOf()
            )
            list.add(0, record)
            p[Keys.SESSIONS_JSON] = gson.toJson(list)

            val paused: MutableMap<Int, PausedWorkoutProgress> = parseJson(
                p[Keys.PAUSED_JSON],
                object : TypeToken<MutableMap<Int, PausedWorkoutProgress>>() {}.type,
                mutableMapOf()
            )
            paused.remove(record.workoutId)
            p[Keys.PAUSED_JSON] = gson.toJson(paused)

            if (planSlug != null && dayNumber != null) {
                val planMap: MutableMap<String, MutableSet<Int>> = parseJson(
                    p[Keys.PLAN_DAYS_JSON],
                    object : TypeToken<MutableMap<String, MutableSet<Int>>>() {}.type,
                    mutableMapOf()
                )
                val set = planMap.getOrPut(planSlug) { mutableSetOf() }
                set.add(dayNumber)
                p[Keys.PLAN_DAYS_JSON] = gson.toJson(planMap)
            }
        }
    }

    suspend fun savePausedProgress(progress: PausedWorkoutProgress) {
        context.progressDataStore.edit { p ->
            val paused: MutableMap<Int, PausedWorkoutProgress> = parseJson(
                p[Keys.PAUSED_JSON],
                object : TypeToken<MutableMap<Int, PausedWorkoutProgress>>() {}.type,
                mutableMapOf()
            )
            paused[progress.workoutId] = progress
            p[Keys.PAUSED_JSON] = gson.toJson(paused)
        }
    }

    suspend fun clearPausedProgress(workoutId: Int) {
        context.progressDataStore.edit { p ->
            val paused: MutableMap<Int, PausedWorkoutProgress> = parseJson(
                p[Keys.PAUSED_JSON],
                object : TypeToken<MutableMap<Int, PausedWorkoutProgress>>() {}.type,
                mutableMapOf()
            )
            paused.remove(workoutId)
            p[Keys.PAUSED_JSON] = gson.toJson(paused)
        }
    }

    suspend fun saveCustomWorkout(workout: LocalCustomWorkout) {
        context.progressDataStore.edit { p ->
            val list: MutableList<LocalCustomWorkout> = parseJson(
                p[Keys.CUSTOM_WORKOUTS_JSON],
                object : TypeToken<MutableList<LocalCustomWorkout>>() {}.type,
                mutableListOf()
            )
            val idx = list.indexOfFirst { it.id == workout.id }
            if (idx >= 0) list[idx] = workout else list.add(0, workout)
            p[Keys.CUSTOM_WORKOUTS_JSON] = gson.toJson(list)
        }
    }

    suspend fun deleteCustomWorkout(id: String) {
        context.progressDataStore.edit { p ->
            val list: MutableList<LocalCustomWorkout> = parseJson(
                p[Keys.CUSTOM_WORKOUTS_JSON],
                object : TypeToken<MutableList<LocalCustomWorkout>>() {}.type,
                mutableListOf()
            )
            list.removeAll { it.id == id }
            p[Keys.CUSTOM_WORKOUTS_JSON] = gson.toJson(list)
        }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        context.progressDataStore.edit { p ->
            val list: MutableList<String> = parseJson(
                p[Keys.RECENT_SEARCHES_JSON],
                object : TypeToken<MutableList<String>>() {}.type,
                mutableListOf()
            )
            list.removeAll { it.equals(trimmed, ignoreCase = true) }
            list.add(0, trimmed)
            p[Keys.RECENT_SEARCHES_JSON] = gson.toJson(list.take(10))
        }
    }

    suspend fun clearRecentSearches() {
        context.progressDataStore.edit { p ->
            p[Keys.RECENT_SEARCHES_JSON] = gson.toJson(emptyList<String>())
        }
    }

    suspend fun updateSettings(
        restSec: Int? = null,
        countdownSec: Int? = null,
        ttsEnabled: Boolean? = null,
        sfxEnabled: Boolean? = null,
        halfwayCue: Boolean? = null,
        musicEnabled: Boolean? = null,
        musicVolume: Float? = null,
        unitSystem: String? = null,
        languageLabel: String? = null,
        healthConnect: Boolean? = null,
        saleDismissed: Boolean? = null
    ) {
        context.progressDataStore.edit { p ->
            restSec?.let { p[Keys.REST_SEC] = it.coerceIn(5, 180) }
            countdownSec?.let { p[Keys.COUNTDOWN_SEC] = it.coerceIn(5, 30) }
            ttsEnabled?.let { p[Keys.TTS_ENABLED] = it }
            sfxEnabled?.let { p[Keys.SFX_ENABLED] = it }
            halfwayCue?.let { p[Keys.HALFWAY_CUE] = it }
            musicEnabled?.let { p[Keys.MUSIC_ENABLED] = it }
            musicVolume?.let { p[Keys.MUSIC_VOLUME] = it.coerceIn(0f, 1f) }
            unitSystem?.let { p[Keys.UNIT_SYSTEM] = it }
            languageLabel?.let { p[Keys.LANGUAGE] = it }
            healthConnect?.let { p[Keys.HEALTH_CONNECT] = it }
            saleDismissed?.let { p[Keys.SALE_DISMISSED] = it }
        }
    }

    suspend fun saveExerciseReaction(exerciseId: Int, reaction: String?) {
        context.progressDataStore.edit { p ->
            val map: MutableMap<Int, String> = parseJson(
                p[Keys.EXERCISE_REACTIONS_JSON],
                object : TypeToken<MutableMap<Int, String>>() {}.type,
                mutableMapOf()
            )
            if (reaction == null) map.remove(exerciseId) else map[exerciseId] = reaction
            p[Keys.EXERCISE_REACTIONS_JSON] = gson.toJson(map)
        }
    }

    suspend fun saveFeedbackAndAdapt(rating: String?, workoutId: Int?, quitReason: String?, message: String?) {
        context.progressDataStore.edit { p ->
            if (rating == "TOO_HARD") {
                val cur = p[Keys.ADAPTIVE_REST_OFFSET] ?: 0
                p[Keys.ADAPTIVE_REST_OFFSET] = (cur + 5).coerceIn(-10, 20)
            } else if (rating == "TOO_EASY") {
                val cur = p[Keys.ADAPTIVE_REST_OFFSET] ?: 0
                p[Keys.ADAPTIVE_REST_OFFSET] = (cur - 5).coerceIn(-10, 20)
            }
            if (!message.isNullOrBlank()) {
                val list: MutableList<LocalFeedbackNote> = parseJson(
                    p[Keys.FEEDBACK_NOTES_JSON],
                    object : TypeToken<MutableList<LocalFeedbackNote>>() {}.type,
                    mutableListOf()
                )
                list.add(0, LocalFeedbackNote(workoutId, rating, quitReason, message.trim(), formatTimestampNow()))
                p[Keys.FEEDBACK_NOTES_JSON] = gson.toJson(list.take(40))
            }
        }
    }

    suspend fun saveUserSession(name: String, email: String, signedIn: Boolean = true) {
        context.progressDataStore.edit { p ->
            p[Keys.USER_NAME] = name.trim()
            p[Keys.USER_EMAIL] = email.trim()
            p[Keys.IS_SIGNED_IN] = signedIn
        }
    }

    suspend fun saveOnboardingAndAiPlan(
        gender: String,
        focusAreas: List<String>,
        concerns: List<String>,
        pushupLevel: String,
        activityLevel: String,
        weeklyGoalDays: Int,
        firstDayOfWeek: String,
        weightKg: Double,
        heightCm: Double,
        aiPlan: LocalAiPlan?,
        showPopup: Boolean = true,
        emailForCache: String? = null
    ) {
        context.progressDataStore.edit { p ->
            p[Keys.GENDER] = gender
            p[Keys.FOCUS_AREAS_JSON] = gson.toJson(focusAreas)
            p[Keys.CONCERNS_JSON] = gson.toJson(concerns)
            p[Keys.PUSHUP_LEVEL] = pushupLevel
            p[Keys.ACTIVITY_LEVEL] = activityLevel
            p[Keys.WEEKLY_GOAL] = weeklyGoalDays.coerceIn(1, 7)
            p[Keys.FIRST_DAY_OF_WEEK] = firstDayOfWeek.uppercase()
            p[Keys.CURRENT_WEIGHT] = weightKg.toString()
            p[Keys.HEIGHT_CM] = heightCm.toString()
            if (aiPlan != null) {
                p[Keys.AI_PLAN_JSON] = gson.toJson(aiPlan)
            }
            p[Keys.ONBOARDING_COMPLETED] = true
            p[Keys.SHOW_FIRST_WORKOUT_POPUP] = showPopup
            val normEmail = (emailForCache ?: p[Keys.USER_EMAIL] ?: "").trim().lowercase()
            if (normEmail.isNotEmpty()) {
                val existing: MutableSet<String> = parseJson(
                    p[Keys.COMPLETED_EMAILS_JSON],
                    object : TypeToken<MutableSet<String>>() {}.type,
                    mutableSetOf()
                )
                existing.add(normEmail)
                p[Keys.COMPLETED_EMAILS_JSON] = gson.toJson(existing)
            }
        }
    }

    suspend fun markOnboardingCompletedLocally(showPopup: Boolean = false) {
        context.progressDataStore.edit { p ->
            p[Keys.ONBOARDING_COMPLETED] = true
            p[Keys.SHOW_FIRST_WORKOUT_POPUP] = showPopup
        }
    }

    suspend fun dismissFirstWorkoutPopup() {
        context.progressDataStore.edit { it[Keys.SHOW_FIRST_WORKOUT_POPUP] = false }
    }

    suspend fun saveProfileDetails(
        name: String,
        email: String,
        phone: String,
        address: String,
        bio: String,
        healthNotes: String,
        avatarUrl: String? = null,
        heightCm: Double? = null,
        weightKg: Double? = null
    ) {
        context.progressDataStore.edit { p ->
            p[Keys.USER_NAME] = name.trim()
            p[Keys.USER_EMAIL] = email.trim()
            p[Keys.USER_PHONE] = phone.trim()
            p[Keys.USER_ADDRESS] = address.trim()
            p[Keys.USER_BIO] = bio.trim()
            p[Keys.HEALTH_NOTES] = healthNotes.trim()
            if (avatarUrl != null) p[Keys.AVATAR_URL] = avatarUrl
            if (heightCm != null) p[Keys.HEIGHT_CM] = heightCm.toString()
            if (weightKg != null) p[Keys.CURRENT_WEIGHT] = weightKg.toString()
        }
    }

    suspend fun saveAvatarUrl(url: String) {
        context.progressDataStore.edit { it[Keys.AVATAR_URL] = url }
    }

    suspend fun replaceSyncedReportData(
        sessions: List<LocalSessionRecord>,
        weights: List<LocalWeightEntry>,
        heightCm: Double,
        weightKg: Double
    ) {
        context.progressDataStore.edit { p ->
            p[Keys.SESSIONS_JSON] = gson.toJson(sessions)
            p[Keys.WEIGHTS_JSON] = gson.toJson(weights)
            p[Keys.HEIGHT_CM] = heightCm.toString()
            p[Keys.CURRENT_WEIGHT] = weightKg.toString()
        }
    }

    suspend fun saveWalkSessions(items: List<com.homeworkout.clone.data.remote.WalkSessionItemDto>) {
        context.progressDataStore.edit { p ->
            p[Keys.WALK_SESSIONS_JSON] = gson.toJson(items.take(40))
        }
    }

    suspend fun restartOnboardingAndAuth() {
        context.progressDataStore.edit { p ->
            p[Keys.IS_SIGNED_IN] = false
            p[Keys.ONBOARDING_COMPLETED] = false
            p[Keys.SHOW_FIRST_WORKOUT_POPUP] = false
            p.remove(Keys.USER_NAME)
            p.remove(Keys.USER_EMAIL)
            p.remove(Keys.AVATAR_URL)
            p.remove(Keys.USER_PHONE)
            p.remove(Keys.USER_ADDRESS)
            p.remove(Keys.USER_BIO)
            p.remove(Keys.HEALTH_NOTES)
            p.remove(Keys.AI_PLAN_JSON)
            p.remove(Keys.SESSIONS_JSON)
            p.remove(Keys.WALK_SESSIONS_JSON)
            p.remove(Keys.WEIGHTS_JSON)
            p.remove(Keys.PAUSED_JSON)
            p.remove(Keys.PLAN_DAYS_JSON)
        }
    }

    suspend fun resetProgress() {
        context.progressDataStore.edit { p ->
            p.remove(Keys.SESSIONS_JSON)
            p.remove(Keys.PAUSED_JSON)
            p.remove(Keys.PLAN_DAYS_JSON)
        }
    }

    companion object {
        fun formatTimestampNow(): String {
            val fmt = DateTimeFormatter.ofPattern("MMM d, h:mm a")
            return java.time.LocalDateTime.now().format(fmt).lowercase()
                .replaceFirstChar { it.uppercase() }
        }
    }
}
