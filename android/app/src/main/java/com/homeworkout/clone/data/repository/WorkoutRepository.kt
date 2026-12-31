package com.homeworkout.clone.data.repository

import android.content.Context
import com.google.gson.Gson
import com.homeworkout.clone.data.local.CachedExerciseEntity
import com.homeworkout.clone.data.local.CachedWorkoutEntity
import com.homeworkout.clone.data.local.CatalogDao
import com.homeworkout.clone.data.local.OutboxDao
import com.homeworkout.clone.data.local.PreferencesStore
import com.homeworkout.clone.data.local.SyncOutboxEntity
import com.homeworkout.clone.data.remote.AiPlanRequest
import com.homeworkout.clone.data.remote.AiPlanResponse
import com.homeworkout.clone.data.remote.AuthResponse
import com.homeworkout.clone.data.remote.AvatarResponse
import com.homeworkout.clone.data.remote.BillingStatusResponse
import com.homeworkout.clone.data.remote.CameraCheckinRequest
import com.homeworkout.clone.data.remote.CameraCheckinResponse
import com.homeworkout.clone.data.remote.CameraSessionRequest
import com.homeworkout.clone.data.remote.CheckoutRequest
import com.homeworkout.clone.data.remote.CheckoutResponse
import com.homeworkout.clone.data.remote.CoachCheckinGetResponse
import com.homeworkout.clone.data.remote.CoachCheckinPostRequest
import com.homeworkout.clone.data.remote.CoachCheckinPostResponse
import com.homeworkout.clone.data.remote.CreateSessionRequest
import com.homeworkout.clone.data.remote.ExerciseReactionRequest
import com.homeworkout.clone.data.remote.FeedbackNoteRequest
import com.homeworkout.clone.data.remote.HomeWorkoutApi
import com.homeworkout.clone.data.remote.LoginRequest
import com.homeworkout.clone.data.remote.MeResponse
import com.homeworkout.clone.data.remote.MotivationTracksResponse
import com.homeworkout.clone.data.remote.PlanDto
import com.homeworkout.clone.data.remote.RegisterRequest
import com.homeworkout.clone.data.remote.ResumeStateRequest
import com.homeworkout.clone.data.remote.SandboxModeRequest
import com.homeworkout.clone.data.remote.SandboxModeResponse
import com.homeworkout.clone.data.remote.SessionRatingRequest
import com.homeworkout.clone.data.remote.SmartReminderSlotDto
import com.homeworkout.clone.data.remote.SmartScheduleRequest
import com.homeworkout.clone.data.remote.SmartScheduleResponse
import com.homeworkout.clone.data.remote.SummaryReportResponse
import com.homeworkout.clone.data.remote.UpdateProfileRequest
import com.homeworkout.clone.data.remote.UpdateProfileResponse
import com.homeworkout.clone.data.remote.UploadAvatarRequest
import com.homeworkout.clone.data.remote.UploadTrackRequest
import com.homeworkout.clone.data.remote.UploadTrackResponse
import com.homeworkout.clone.data.remote.WalkSessionRequest
import com.homeworkout.clone.data.remote.WalkSessionsResponse
import com.homeworkout.clone.data.remote.WeightLogRequest
import com.homeworkout.clone.data.remote.WorkoutDto
import com.homeworkout.clone.sync.OutboxSyncWorker
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class WorkoutRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val api: HomeWorkoutApi,
    private val catalogDao: CatalogDao,
    private val outboxDao: OutboxDao,
    private val prefs: PreferencesStore
) {
    private val gson = Gson()

    val workoutsFlow: Flow<List<CachedWorkoutEntity>> = catalogDao.observeWorkouts()
    val exercisesFlow: Flow<List<CachedExerciseEntity>> = catalogDao.observeExercises()

    suspend fun ensureGuestSession() {
        if (!prefs.getAccessToken().isNullOrBlank()) return
        val res = api.createGuest()
        prefs.saveTokens(res.tokens.accessToken, res.tokens.refreshToken, res.user.id, res.user.authProvider)
    }

    suspend fun refreshCatalog(): List<PlanDto> {
        val currentVersion = prefs.getCatalogVersion()
        val sync = api.syncCatalog(sinceVersion = currentVersion)
        if (!sync.upToDate) {
            sync.exercises?.let { list ->
                catalogDao.upsertExercises(
                    list.map {
                        CachedExerciseEntity(
                            id = it.id,
                            slug = it.slug,
                            name = it.name,
                            focusSlug = it.focusSlug,
                            primaryMuscle = it.primaryMuscle,
                            defaultMode = it.defaultMode,
                            defaultValue = it.defaultValue,
                            secPerRep = it.secPerRep,
                            metValue = it.metValue,
                            difficulty = it.difficulty,
                            isJumping = it.isJumping,
                            isUnilateral = it.isUnilateral,
                            animationUrl = it.animationUrl,
                            tips = it.tips,
                            breathingGuide = it.breathingGuide
                        )
                    }
                )
            }
            sync.workouts?.let { list ->
                catalogDao.upsertWorkouts(
                    list.map {
                        CachedWorkoutEntity(
                            id = it.id,
                            slug = it.slug,
                            title = it.title,
                            subtitle = it.subtitle,
                            focusSlug = it.focusSlug,
                            categorySlug = it.categorySlug,
                            difficulty = it.difficulty,
                            estimatedDurationSec = it.estimatedDurationSec,
                            estimatedCalories = it.estimatedCalories,
                            exerciseCount = it.exercises?.size ?: it.exerciseCount ?: 0,
                            coverImageUrl = it.coverImageUrl,
                            isFeatured = it.isFeatured
                        )
                    }
                )
            }
            prefs.setCatalogVersion(sync.catalogVersion)
        }
        return runCatching { api.getPlans().items }.getOrDefault(emptyList())
    }

    suspend fun getWorkoutDetail(workoutId: Int): WorkoutDto = api.getWorkoutDetail(workoutId).workout

    suspend fun submitSessionOfflineFirst(request: CreateSessionRequest) {
        try {
            api.recordSession(request)
        } catch (_: Exception) {
            outboxDao.enqueue(
                SyncOutboxEntity(
                    clientMutationId = request.clientMutationId,
                    entityType = "SESSION",
                    payloadJson = gson.toJson(request),
                    createdAtMs = System.currentTimeMillis()
                )
            )
            OutboxSyncWorker.enqueue(context)
        }
    }

    suspend fun getSummary(todayIso: String, tzOffsetMin: Int = 330): SummaryReportResponse? {
        return runCatching { api.getSummaryReport(todayIso, tzOffsetMin) }.getOrNull()
    }

    suspend fun fetchMe(): MeResponse? = runCatching { api.getMe() }.getOrNull()

    suspend fun updateRemoteProfile(req: UpdateProfileRequest): UpdateProfileResponse = api.updateProfile(req)

    suspend fun refreshSessionIfPossible(): Boolean {
        val rt = prefs.getRefreshToken() ?: return false
        return runCatching {
            val res = api.refresh(com.homeworkout.clone.data.remote.RefreshRequest(rt))
            prefs.saveTokens(res.tokens.accessToken, res.tokens.refreshToken, res.user.id, res.user.authProvider)
            true
        }.getOrDefault(false)
    }

    suspend fun uploadAvatar(dataUrl: String): AvatarResponse {
        return try {
            api.uploadAvatar(UploadAvatarRequest(dataUrl))
        } catch (err: retrofit2.HttpException) {
            if (err.code() == 401 && refreshSessionIfPossible()) {
                api.uploadAvatar(UploadAvatarRequest(dataUrl))
            } else {
                throw err
            }
        }
    }

    suspend fun pushRemoteSettings(body: Map<String, Any>) {
        runCatching { api.updateSettings(body) }
    }

    suspend fun resetRemoteProgress() {
        runCatching { api.resetRemoteProgress() }
    }

    suspend fun pushWeightLog(weightKg: Double, dateIso: String) {
        runCatching {
            api.logWeight(
                WeightLogRequest(
                    clientMutationId = java.util.UUID.randomUUID().toString(),
                    weightKg = weightKg,
                    loggedDate = dateIso
                )
            )
        }
    }

    suspend fun fetchCoachCheckin(todayIso: String, hour: Int, tzOffsetMin: Int = 330): CoachCheckinGetResponse? =
        runCatching { api.getCoachCheckin(todayIso, hour, tzOffsetMin) }.getOrNull()

    suspend fun submitCoachCheckin(req: CoachCheckinPostRequest): CoachCheckinPostResponse =
        api.submitCoachCheckin(req)

    suspend fun pushResumeState(workoutId: Int, exerciseIndex: Int, totalExercises: Int, pct: Int, elapsedSec: Int, quitReason: String?) {
        runCatching {
            api.saveResumeState(
                workoutId,
                ResumeStateRequest(exerciseIndex, totalExercises, pct, elapsedSec, quitReason)
            )
        }
    }

    suspend fun clearResumeState(workoutId: Int) {
        runCatching { api.clearResumeState(workoutId) }
    }

    suspend fun pushExerciseReaction(exerciseId: Int, reaction: String?) {
        runCatching { api.saveExerciseReaction(ExerciseReactionRequest(exerciseId, reaction)) }
    }

    suspend fun pushFeedbackNote(workoutId: Int?, sessionId: String?, rating: String?, quitReason: String?, message: String) {
        runCatching { api.submitFeedbackNote(FeedbackNoteRequest(workoutId, sessionId, rating, quitReason, message)) }
    }

    suspend fun pushSessionRating(sessionId: String, rating: String) {
        runCatching { api.updateSessionRating(sessionId, SessionRatingRequest(rating)) }
    }

    suspend fun registerAccount(name: String, email: String, password: String): AuthResponse {
        val res = api.register(RegisterRequest(email = email.trim(), password = password, displayName = name.trim()))
        prefs.saveTokens(res.tokens.accessToken, res.tokens.refreshToken, res.user.id, res.user.authProvider)
        return res
    }

    suspend fun loginAccount(email: String, password: String): AuthResponse {
        val res = api.login(LoginRequest(email = email.trim(), password = password))
        prefs.saveTokens(res.tokens.accessToken, res.tokens.refreshToken, res.user.id, res.user.authProvider)
        return res
    }

    suspend fun generateAiPlan(req: AiPlanRequest): AiPlanResponse {
        ensureGuestSession()
        return api.generateAiPlan(req)
    }

    suspend fun fetchSavedAiPlan() = runCatching { api.getAiPlan() }.getOrNull()

    suspend fun logoutAccount() {
        runCatching { api.logout() }
        prefs.clearAuth()
    }

    suspend fun fetchBillingStatus(): BillingStatusResponse? = runCatching { api.getBillingStatus() }.getOrNull()

    suspend fun checkoutPlan(planCode: String): CheckoutResponse =
        api.checkoutPlan(CheckoutRequest(planCode = planCode, provider = "SANDBOX"))

    suspend fun cancelSubscription() {
        runCatching { api.cancelSubscription() }
    }

    suspend fun setSandboxTier(mode: String): SandboxModeResponse =
        api.setSandboxTier(SandboxModeRequest(mode))

    suspend fun fetchSmartSchedule(): SmartScheduleResponse? =
        runCatching { api.getSmartSchedule() }.getOrNull()

    suspend fun saveSmartSchedule(slots: List<SmartReminderSlotDto>) {
        runCatching { api.saveSmartSchedule(SmartScheduleRequest(slots)) }
    }

    suspend fun fetchWalkSessions(): WalkSessionsResponse? =
        runCatching { api.getWalkSessions() }.getOrNull()

    suspend fun saveWalkSession(req: WalkSessionRequest): Result<Unit> = runCatching {
        try {
            api.saveWalkSession(req)
        } catch (err: retrofit2.HttpException) {
            if (err.code() == 401 && refreshSessionIfPossible()) {
                api.saveWalkSession(req)
            } else {
                throw err
            }
        }
    }

    suspend fun fetchMotivationTracks(): MotivationTracksResponse? =
        runCatching { api.getMotivationTracks() }.getOrNull()

    suspend fun uploadMotivationTrack(title: String, dataUrl: String): UploadTrackResponse =
        api.uploadMotivationTrack(UploadTrackRequest(title, dataUrl))

    suspend fun deleteMotivationTrack(id: String) {
        runCatching { api.deleteMotivationTrack(id) }
    }

    suspend fun cameraPauseCheckin(req: CameraCheckinRequest): CameraCheckinResponse =
        api.cameraPauseCheckin(req)

    suspend fun saveCameraSession(req: CameraSessionRequest) {
        runCatching { api.saveCameraSession(req) }
    }
}
