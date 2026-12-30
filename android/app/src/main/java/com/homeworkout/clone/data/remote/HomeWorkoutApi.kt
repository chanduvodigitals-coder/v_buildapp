package com.homeworkout.clone.data.remote

import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

data class TokensDto(
    val accessToken: String,
    val refreshToken: String,
    val expiresIn: String,
    val refreshExpiresAt: String
)

data class UserDto(
    val id: String,
    val email: String?,
    val authProvider: String,
    val displayName: String,
    val onboardingCompleted: Boolean = false
)

data class EntitlementDto(
    val planTier: String = "FREE",
    val isPro: Boolean = false,
    val accessState: String = "TRIAL", // "PRO" | "TRIAL" | "EXPIRED"
    val trialStartedAt: String? = null,
    val trialEndsAt: String? = null,
    val proExpiresAt: String? = null,
    val warnAt: String? = null,
    val minutesRemaining: Int? = null,
    val isLast20Min: Boolean = false,
    val aiCheckinsRemaining: Int? = 1,
    val alertsLimitPerDay: Int? = 1,
    val customWorkoutsLimit: Int? = 2
)

data class AuthResponse(
    val user: UserDto,
    val tokens: TokensDto,
    val entitlement: EntitlementDto? = null
)

data class GuestRequest(val displayName: String = "Athlete", val deviceId: String? = null)
data class LoginRequest(val email: String, val password: String, val deviceId: String? = null)
data class RegisterRequest(val email: String, val password: String, val displayName: String? = null)
data class RefreshRequest(val refreshToken: String)

data class ExerciseDto(
    val id: Int,
    val slug: String,
    val name: String,
    val focusSlug: String,
    val primaryMuscle: String,
    val defaultMode: String,
    val defaultValue: Int,
    val secPerRep: Double,
    val metValue: Double,
    val difficulty: Int,
    val isJumping: Boolean,
    val isUnilateral: Boolean,
    val animationUrl: String?,
    val thumbnailUrl: String?,
    val tips: String?,
    val commonMistakes: String?,
    val breathingGuide: String?,
    val instructions: List<String>? = null
)

data class WorkoutExerciseRefDto(
    val exerciseId: Int,
    val orderIndex: Int,
    val mode: String,
    val targetValue: Int,
    val restAfterSec: Int,
    val exercise: ExerciseDto? = null
)

data class WorkoutDto(
    val id: Int,
    val slug: String,
    val title: String,
    val subtitle: String?,
    val focusSlug: String?,
    val categorySlug: String?,
    val difficulty: Int,
    val estimatedDurationSec: Int,
    val estimatedCalories: Int,
    val exerciseCount: Int? = null,
    val coverImageUrl: String?,
    val isFeatured: Boolean,
    val exercises: List<WorkoutExerciseRefDto>? = null
)

data class PlanDto(
    val id: Int,
    val slug: String,
    val title: String,
    val description: String?,
    val totalDays: Int,
    val difficulty: Int,
    val coverImageUrl: String?
)

data class CatalogSyncResponse(
    val upToDate: Boolean,
    val catalogVersion: Int,
    val exercises: List<ExerciseDto>? = null,
    val workouts: List<WorkoutDto>? = null,
    val plans: List<PlanDto>? = null
)

data class WorkoutDetailResponse(val workout: WorkoutDto)
data class PlansResponse(val items: List<PlanDto>)

data class WeeklyGoalDto(val targetDays: Int, val completedDays: Int)
data class BodyMetricsDto(val heightCm: Double, val currentWeightKg: Double, val bmi: Double, val bmiCategory: String)

data class TodayBreakdownDto(
    val morningCalories: Double = 0.0,
    val afternoonCalories: Double = 0.0,
    val eveningCalories: Double = 0.0,
    val nightCalories: Double = 0.0,
    val morningMinutes: Int = 0,
    val afternoonMinutes: Int = 0,
    val eveningMinutes: Int = 0,
    val morningWorkouts: Int = 0,
    val afternoonWorkouts: Int = 0,
    val eveningWorkouts: Int = 0,
    val totalTodayCalories: Double = 0.0,
    val totalTodayMinutes: Int = 0
)

data class WeightLogItemDto(
    val id: String,
    val weightKg: Double,
    val loggedDate: String
)

data class RecentSessionItemDto(
    val id: String,
    val workoutId: Int = 0,
    val title: String,
    val localDate: String,
    val startedAt: String? = null,
    val durationSec: Int = 0,
    val caloriesKcal: Double = 0.0,
    val rating: String? = null
)

data class SummaryReportResponse(
    val totalWorkouts: Int,
    val totalMinutes: Int,
    val totalCaloriesKcal: Double,
    val currentStreak: Int,
    val bestStreak: Int,
    val weeklyGoal: WeeklyGoalDto,
    val bodyMetrics: BodyMetricsDto,
    val todayBreakdown: TodayBreakdownDto? = null,
    val weightLogs: List<WeightLogItemDto>? = null,
    val recentSessions: List<RecentSessionItemDto>? = null
)

data class MeUserDto(
    val id: String,
    val email: String?,
    val authProvider: String,
    val displayName: String,
    val avatarUrl: String? = null
)

data class MeProfileDto(
    val phone: String? = null,
    val address: String? = null,
    val bio: String? = null,
    val healthNotes: String? = null,
    val gender: String? = null,
    val heightCm: Double = 170.0,
    val currentWeightKg: Double = 70.0,
    val focusAreas: List<String> = emptyList()
)

data class MeSettingsDto(
    val unitSystem: String = "METRIC",
    val languageCode: String = "Default",
    val weeklyGoalDays: Int = 4,
    val firstDayOfWeek: String = "SUNDAY",
    val defaultRestSec: Int = 25,
    val defaultCountdownSec: Int = 15,
    val coachVoiceEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val halfwayCueEnabled: Boolean = true
)

data class MeResponse(
    val user: MeUserDto,
    val profile: MeProfileDto? = null,
    val settings: MeSettingsDto? = null,
    val entitlement: EntitlementDto? = null
)

data class UpdateProfileRequest(
    val displayName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val bio: String? = null,
    val healthNotes: String? = null,
    val heightCm: Double? = null,
    val currentWeightKg: Double? = null
)

data class UpdateProfileResponse(
    val user: MeUserDto? = null,
    val profile: MeProfileDto? = null
)

data class UploadAvatarRequest(val dataUrl: String)
data class AvatarResponse(val avatarUrl: String)

data class CoachPromptDto(
    val greeting: String,
    val insight: String,
    val question: String,
    val quickChips: List<String> = emptyList(),
    val modelUsed: String = "groq"
)

data class CoachExerciseDto(
    val id: Int,
    val name: String,
    val primaryMuscle: String,
    val difficulty: Int = 1,
    val equipment: String = "Body Weight",
    val animType: String = "STRETCH_FLOOR",
    val gifUrl: String? = null
)

data class CoachWorkoutDto(
    val id: Int,
    val title: String,
    val subtitle: String = "",
    val difficulty: Int = 1,
    val durationMin: Int = 10,
    val exerciseCount: Int = 0
)

data class CoachCheckinDto(
    val id: String,
    val localDate: String,
    val timeSlot: String,
    val feelingText: String,
    val painAreas: List<String> = emptyList(),
    val caloriesBurnedToday: Double = 0.0,
    val morningCalories: Double = 0.0,
    val afternoonCalories: Double = 0.0,
    val eveningCalories: Double = 0.0,
    val greeting: String,
    val summary: String,
    val question: String,
    val safetyNote: String? = null,
    val reliefTips: List<String> = emptyList(),
    val recommendedExercises: List<CoachExerciseDto> = emptyList(),
    val recommendedWorkouts: List<CoachWorkoutDto> = emptyList(),
    val modelUsed: String = "groq"
)

data class CoachCheckinGetResponse(
    val timeSlot: String,
    val localDate: String,
    val todayBreakdown: TodayBreakdownDto,
    val prompt: CoachPromptDto,
    val latestCheckin: CoachCheckinDto? = null,
    val healthNotes: String? = null,
    val suggestedWorkouts: List<CoachWorkoutDto> = emptyList()
)

data class CoachCheckinPostRequest(
    val feelingText: String,
    val painAreas: List<String> = emptyList(),
    val energyLevel: Int? = null,
    val localDate: String? = null,
    val hour: Int? = null,
    val tzOffsetMin: Int = 330
)

data class CoachCheckinPostResponse(
    val checkin: CoachCheckinDto,
    val todayBreakdown: TodayBreakdownDto,
    val entitlement: EntitlementDto? = null
)

data class BillingPlanDto(
    val code: String,
    val title: String,
    val priceMinor: Int,
    val priceLabel: String,
    val currency: String = "INR",
    val durationDays: Int,
    val badge: String? = null
)

data class BillingOrderDto(
    val id: String,
    val planCode: String,
    val amountMinor: Int,
    val currency: String,
    val provider: String,
    val status: String,
    val createdAt: String? = null
)

data class BillingStatusResponse(
    val entitlement: EntitlementDto,
    val plans: List<BillingPlanDto> = emptyList(),
    val orders: List<BillingOrderDto> = emptyList()
)

data class CheckoutRequest(val planCode: String, val provider: String = "SANDBOX")
data class CheckoutResponse(val orderId: String, val status: String, val entitlement: EntitlementDto)
data class SandboxModeRequest(val mode: String)
data class SandboxModeResponse(val ok: Boolean, val mode: String, val entitlement: EntitlementDto)

data class SmartReminderSlotDto(
    val timeSlot: String, // MORNING | AFTERNOON | EVENING
    val timeHhmm: String, // "07:00"
    val enabled: Boolean
)

data class SmartScheduleResponse(
    val slots: List<SmartReminderSlotDto> = emptyList(),
    val alertsLimitPerDay: Int? = 1,
    val isPro: Boolean = false
)

data class SmartScheduleRequest(val slots: List<SmartReminderSlotDto>)

data class RoutePointDto(val lat: Double, val lng: Double, val ts: Long = System.currentTimeMillis())

data class WalkSessionRequest(
    val localDate: String,
    val startLat: Double?,
    val startLng: Double?,
    val endLat: Double?,
    val endLng: Double?,
    val routePoints: List<RoutePointDto> = emptyList(),
    val distanceM: Double,
    val durationSec: Int,
    val caloriesKcal: Double,
    val steps: Int,
    val avgSpeedKmh: Double,
    val slowdownAlertsCount: Int,
    val startedAt: String,
    val completedAt: String
)

data class WalkSessionItemDto(
    val id: String,
    val localDate: String,
    val distanceM: Double,
    val durationSec: Int,
    val caloriesKcal: Double,
    val steps: Int,
    val avgSpeedKmh: Double,
    val slowdownAlertsCount: Int
)

data class WalkSessionsResponse(val items: List<WalkSessionItemDto> = emptyList())

data class MotivationTrackDto(
    val id: String,
    val title: String,
    val fileUrl: String,
    val fileSizeBytes: Int = 0
)

data class MotivationTracksResponse(val items: List<MotivationTrackDto> = emptyList())
data class UploadTrackRequest(val title: String, val dataUrl: String)
data class UploadTrackResponse(val track: MotivationTrackDto)

data class CameraCheckinRequest(
    val exerciseName: String,
    val repsCompleted: Int,
    val durationSec: Int,
    val pauseCount: Int,
    val userReply: String = ""
)

data class CameraCheckinResponse(
    val question: String,
    val quickReplies: List<String> = emptyList(),
    val decision: String = "RESUME", // RESUME | SWITCH_TO_RELIEF | STOP_FOR_TODAY
    val message: String,
    val modelUsed: String = "groq"
)

data class CameraSessionRequest(
    val localDate: String,
    val exerciseName: String,
    val repsCompleted: Int,
    val formScorePct: Int,
    val pauseCount: Int,
    val lastFeelingText: String?,
    val aiDecision: String,
    val durationSec: Int,
    val caloriesKcal: Double,
    val startedAt: String,
    val completedAt: String
)

data class SessionExercisePayload(
    val exerciseId: Int,
    val orderIndex: Int,
    val mode: String,
    val targetValue: Int,
    val actualValue: Int,
    val actualDurationSec: Int,
    val skipped: Boolean
)

data class CreateSessionRequest(
    val clientMutationId: String,
    val sourceType: String,
    val workoutId: Int?,
    val planId: Int? = null,
    val planDayNumber: Int? = null,
    val customWorkoutId: String? = null,
    val workoutTitleSnapshot: String,
    val startedAt: String,
    val completedAt: String,
    val localDate: String,
    val durationSec: Int,
    val difficultyRating: String? = null,
    val status: String = "COMPLETED",
    val quitReason: String? = null,
    val exercises: List<SessionExercisePayload>
)

data class AchievementDto(
    val id: Int,
    val slug: String,
    val title: String,
    val description: String,
    val progressPct: Int,
    val unlocked: Boolean
)

data class AchievementsResponse(val items: List<AchievementDto>)

data class ReminderDto(val id: String, val label: String, val timeHhmm: String, val daysMask: Int, val enabled: Boolean)
data class RemindersResponse(val items: List<ReminderDto>)

data class WeightLogRequest(val clientMutationId: String, val weightKg: Double, val loggedDate: String, val note: String? = null)

data class ResumeStateRequest(
    val exerciseIndex: Int,
    val totalExercises: Int,
    val percentComplete: Int,
    val elapsedSec: Int = 0,
    val quitReason: String? = null
)

data class SessionRatingRequest(val difficultyRating: String)
data class ExerciseReactionRequest(val exerciseId: Int, val reaction: String?)
data class FeedbackNoteRequest(
    val workoutId: Int? = null,
    val sessionId: String? = null,
    val rating: String? = null,
    val quitReason: String? = null,
    val message: String
)

data class SyncMutationDto(val clientMutationId: String, val entityType: String, val payload: Map<String, Any>)
data class SyncPushRequest(val mutations: List<SyncMutationDto>)
data class SyncPushResultDto(val clientMutationId: String, val status: String)
data class SyncPushResponse(val serverCursor: String, val results: List<SyncPushResultDto>)

data class AiPlanRequest(
    val displayName: String? = null,
    val gender: String = "Male",
    val focusAreas: List<String> = listOf("Full Body"),
    val mainGoals: List<String> = listOf("Keep Fit"),
    val motivations: List<String> = emptyList(),
    val pushupLevel: String = "Beginner",
    val concerns: List<String> = emptyList(),
    val activityLevel: String = "Lightly active",
    val weeklyGoalDays: Int = 4,
    val firstDayOfWeek: String = "SUNDAY",
    val weightKg: Double = 70.0,
    val heightCm: Double = 170.0
)

data class AiScheduleItemDto(
    val day: String,
    val focus: String,
    val workoutId: Int?,
    val durationLabel: String
)

data class AiPlanDto(
    val planTitle: String,
    val planSubtitle: String,
    val dailyTimeLabel: String,
    val levelLabel: String,
    val targetAreaLabel: String,
    val equipmentLabel: String,
    val coachingNote: String,
    val safetyFilters: List<String> = emptyList(),
    val recommendedWorkoutIds: List<Int> = emptyList(),
    val recommendedExerciseIds: List<Int> = emptyList(),
    val excludedExerciseCount: Int = 0,
    val weeklySchedule: List<AiScheduleItemDto> = emptyList(),
    val modelUsed: String = "groq"
)

data class AiPlanResponse(
    val userName: String? = null,
    val bmi: Double = 22.0,
    val bmiCategory: String = "NORMAL",
    val plan: AiPlanDto
)

data class AiOnboardingDto(
    val displayName: String? = null,
    val gender: String = "Male",
    val focusAreas: List<String> = emptyList(),
    val mainGoals: List<String> = emptyList(),
    val motivations: List<String> = emptyList(),
    val pushupLevel: String = "Beginner",
    val concerns: List<String> = emptyList(),
    val activityLevel: String = "Lightly active",
    val weeklyGoalDays: Int = 4,
    val firstDayOfWeek: String = "SUNDAY",
    val weightKg: Double = 70.0,
    val heightCm: Double = 170.0
)

data class AiPlanGetResponse(
    val hasPlan: Boolean,
    val onboarding: AiOnboardingDto? = null,
    val plan: AiPlanDto? = null
)

interface HomeWorkoutApi {
    @POST("auth/guest")
    suspend fun createGuest(@Body body: GuestRequest = GuestRequest()): AuthResponse

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): AuthResponse

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): AuthResponse

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): AuthResponse

    @POST("auth/logout")
    suspend fun logout(): Map<String, Any>

    @GET("catalog/sync")
    suspend fun syncCatalog(@Query("sinceVersion") sinceVersion: Int = 0): CatalogSyncResponse

    @GET("workouts/{id}")
    suspend fun getWorkoutDetail(@Path("id") id: Int): WorkoutDetailResponse

    @GET("plans")
    suspend fun getPlans(): PlansResponse

    @POST("sessions")
    suspend fun recordSession(@Body body: CreateSessionRequest): Map<String, Any>

    @PUT("sessions/resume/{workoutId}")
    suspend fun saveResumeState(@Path("workoutId") workoutId: Int, @Body body: ResumeStateRequest): Map<String, Any>

    @DELETE("sessions/resume/{workoutId}")
    suspend fun clearResumeState(@Path("workoutId") workoutId: Int): Map<String, Any>

    @PATCH("sessions/{id}/rating")
    suspend fun updateSessionRating(@Path("id") sessionId: String, @Body body: SessionRatingRequest): Map<String, Any>

    @POST("feedback/exercise")
    suspend fun saveExerciseReaction(@Body body: ExerciseReactionRequest): Map<String, Any>

    @POST("feedback/note")
    suspend fun submitFeedbackNote(@Body body: FeedbackNoteRequest): Map<String, Any>

    @GET("reports/summary")
    suspend fun getSummaryReport(
        @Query("today") today: String,
        @Query("tzOffsetMin") tzOffsetMin: Int = 330
    ): SummaryReportResponse

    @POST("reports/weight")
    suspend fun logWeight(@Body body: WeightLogRequest): Map<String, Any>

    @GET("me")
    suspend fun getMe(): MeResponse

    @PUT("me/profile")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): UpdateProfileResponse

    @POST("me/avatar")
    suspend fun uploadAvatar(@Body body: UploadAvatarRequest): AvatarResponse

    @POST("me/progress/reset")
    suspend fun resetRemoteProgress(): Map<String, Any>

    @GET("achievements")
    suspend fun getAchievements(): AchievementsResponse

    @GET("reminders")
    suspend fun getReminders(): RemindersResponse

    @POST("reminders")
    suspend fun createReminder(@Body body: Map<String, Any>): Map<String, Any>

    @DELETE("reminders/{id}")
    suspend fun deleteReminder(@Path("id") id: String): Map<String, Any>

    @POST("sync/push")
    suspend fun pushSync(@Body body: SyncPushRequest): SyncPushResponse

    @PUT("me/settings")
    suspend fun updateSettings(@Body body: Map<String, Any>): Map<String, Any>

    @POST("ai/plan")
    suspend fun generateAiPlan(@Body body: AiPlanRequest): AiPlanResponse

    @GET("ai/plan")
    suspend fun getAiPlan(): AiPlanGetResponse

    @GET("ai/coach-checkin")
    suspend fun getCoachCheckin(
        @Query("today") today: String,
        @Query("hour") hour: Int,
        @Query("tzOffsetMin") tzOffsetMin: Int = 330
    ): CoachCheckinGetResponse

    @POST("ai/coach-checkin")
    suspend fun submitCoachCheckin(@Body body: CoachCheckinPostRequest): CoachCheckinPostResponse

    @GET("billing/status")
    suspend fun getBillingStatus(): BillingStatusResponse

    @POST("billing/checkout")
    suspend fun checkoutPlan(@Body body: CheckoutRequest): CheckoutResponse

    @POST("billing/cancel")
    suspend fun cancelSubscription(): Map<String, Any>

    @POST("billing/sandbox/state")
    suspend fun setSandboxTier(@Body body: SandboxModeRequest): SandboxModeResponse

    @GET("reminders/smart-schedule")
    suspend fun getSmartSchedule(): SmartScheduleResponse

    @PUT("reminders/smart-schedule")
    suspend fun saveSmartSchedule(@Body body: SmartScheduleRequest): Map<String, Any>

    @GET("walking/sessions")
    suspend fun getWalkSessions(): WalkSessionsResponse

    @POST("walking/sessions")
    suspend fun saveWalkSession(@Body body: WalkSessionRequest): Map<String, Any>

    @GET("walking/music")
    suspend fun getMotivationTracks(): MotivationTracksResponse

    @POST("walking/music")
    suspend fun uploadMotivationTrack(@Body body: UploadTrackRequest): UploadTrackResponse

    @DELETE("walking/music/{id}")
    suspend fun deleteMotivationTrack(@Path("id") id: String): Map<String, Any>

    @POST("camera/checkin")
    suspend fun cameraPauseCheckin(@Body body: CameraCheckinRequest): CameraCheckinResponse

    @POST("camera/sessions")
    suspend fun saveCameraSession(@Body body: CameraSessionRequest): Map<String, Any>
}
