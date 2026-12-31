package com.homeworkout.clone.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.homeworkout.clone.core.alarm.ReminderReceiver
import com.homeworkout.clone.core.alarm.ReminderScheduler
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.data.local.AppLocalState
import com.homeworkout.clone.data.local.CachedExerciseEntity
import com.homeworkout.clone.data.local.CachedWorkoutEntity
import com.homeworkout.clone.data.local.LocalAiPlan
import com.homeworkout.clone.data.local.LocalCustomWorkout
import com.homeworkout.clone.data.local.LocalProgressStore
import com.homeworkout.clone.data.local.LocalSessionRecord
import com.homeworkout.clone.data.local.LocalWeightEntry
import com.homeworkout.clone.data.local.PausedWorkoutProgress
import com.homeworkout.clone.data.remote.AiPlanRequest
import com.homeworkout.clone.data.remote.BillingStatusResponse
import com.homeworkout.clone.data.remote.CameraCheckinRequest
import com.homeworkout.clone.data.remote.CameraCheckinResponse
import com.homeworkout.clone.data.remote.CameraSessionRequest
import com.homeworkout.clone.data.remote.CoachCheckinDto
import com.homeworkout.clone.data.remote.CoachCheckinGetResponse
import com.homeworkout.clone.data.remote.CoachCheckinPostRequest
import com.homeworkout.clone.data.remote.CreateSessionRequest
import com.homeworkout.clone.data.remote.EntitlementDto
import com.homeworkout.clone.data.remote.MotivationTrackDto
import com.homeworkout.clone.data.remote.PlanDto
import com.homeworkout.clone.data.remote.SessionExercisePayload
import com.homeworkout.clone.data.remote.SmartReminderSlotDto
import com.homeworkout.clone.data.remote.SummaryReportResponse
import com.homeworkout.clone.data.remote.TodayBreakdownDto
import com.homeworkout.clone.data.remote.UpdateProfileRequest
import com.homeworkout.clone.data.remote.WalkSessionItemDto
import com.homeworkout.clone.data.remote.WalkSessionRequest
import com.homeworkout.clone.data.remote.WorkoutDto
import com.homeworkout.clone.data.remote.WorkoutExerciseRefDto
import com.homeworkout.clone.data.repository.WorkoutRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.util.TimeZone
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val repo: WorkoutRepository,
    private val localStore: LocalProgressStore
) : ViewModel() {

    val localState: StateFlow<AppLocalState> = localStore.stateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppLocalState())

    val initialLocalState: StateFlow<AppLocalState?> = localStore.stateFlow
        .map<AppLocalState, AppLocalState?> { it }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val workouts: StateFlow<List<CachedWorkoutEntity>> = repo.workoutsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val exercises: StateFlow<List<CachedExerciseEntity>> = repo.exercisesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _plans = MutableStateFlow<List<PlanDto>>(emptyList())
    val plans: StateFlow<List<PlanDto>> = _plans.asStateFlow()

    private val _summary = MutableStateFlow<SummaryReportResponse?>(null)
    val summary: StateFlow<SummaryReportResponse?> = _summary.asStateFlow()

    private val _selectedWorkout = MutableStateFlow<WorkoutDto?>(null)
    val selectedWorkout: StateFlow<WorkoutDto?> = _selectedWorkout.asStateFlow()

    private val _selectedPlanSlug = MutableStateFlow<String?>(null)
    val selectedPlanSlug: StateFlow<String?> = _selectedPlanSlug.asStateFlow()

    private val _selectedPlanDay = MutableStateFlow<Int?>(null)
    val selectedPlanDay: StateFlow<Int?> = _selectedPlanDay.asStateFlow()

    private val _showPostWorkoutFeedback = MutableStateFlow(false)
    val showPostWorkoutFeedback: StateFlow<Boolean> = _showPostWorkoutFeedback.asStateFlow()

    private val _lastFeedbackContext = MutableStateFlow<Pair<Int?, String?>>(null to null) // workoutId, quitReason
    val lastFeedbackContext: StateFlow<Pair<Int?, String?>> = _lastFeedbackContext.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _todayBreakdown = MutableStateFlow(TodayBreakdownDto())
    val todayBreakdown: StateFlow<TodayBreakdownDto> = _todayBreakdown.asStateFlow()

    private val _coachCheckinState = MutableStateFlow<CoachCheckinGetResponse?>(null)
    val coachCheckinState: StateFlow<CoachCheckinGetResponse?> = _coachCheckinState.asStateFlow()

    private val _activeCheckinResult = MutableStateFlow<CoachCheckinDto?>(null)
    val activeCheckinResult: StateFlow<CoachCheckinDto?> = _activeCheckinResult.asStateFlow()

    private val _coachLoading = MutableStateFlow(false)
    val coachLoading: StateFlow<Boolean> = _coachLoading.asStateFlow()

    private val _profileBusy = MutableStateFlow(false)
    val profileBusy: StateFlow<Boolean> = _profileBusy.asStateFlow()

    private val _entitlement = MutableStateFlow(EntitlementDto())
    val entitlement: StateFlow<EntitlementDto> = _entitlement.asStateFlow()

    private val _billingStatus = MutableStateFlow<BillingStatusResponse?>(null)
    val billingStatus: StateFlow<BillingStatusResponse?> = _billingStatus.asStateFlow()

    private val _smartSlots = MutableStateFlow<List<SmartReminderSlotDto>>(
        listOf(
            SmartReminderSlotDto("MORNING", "07:00", true),
            SmartReminderSlotDto("AFTERNOON", "13:00", false),
            SmartReminderSlotDto("EVENING", "18:30", true)
        )
    )
    val smartSlots: StateFlow<List<SmartReminderSlotDto>> = _smartSlots.asStateFlow()

    private val _walkSessions = MutableStateFlow<List<WalkSessionItemDto>>(emptyList())
    val walkSessions: StateFlow<List<WalkSessionItemDto>> = _walkSessions.asStateFlow()

    private val _walkSaveStatus = MutableStateFlow<String?>(null)
    val walkSaveStatus: StateFlow<String?> = _walkSaveStatus.asStateFlow()

    private val _serverStreak = MutableStateFlow(0 to 0) // currentStreak to bestStreak
    val serverStreak: StateFlow<Pair<Int, Int>> = _serverStreak.asStateFlow()

    private val _motivationTracks = MutableStateFlow<List<MotivationTrackDto>>(emptyList())
    val motivationTracks: StateFlow<List<MotivationTrackDto>> = _motivationTracks.asStateFlow()

    private val _cameraPauseResponse = MutableStateFlow<CameraCheckinResponse?>(null)
    val cameraPauseResponse: StateFlow<CameraCheckinResponse?> = _cameraPauseResponse.asStateFlow()

    private val _cameraAiBusy = MutableStateFlow(false)
    val cameraAiBusy: StateFlow<Boolean> = _cameraAiBusy.asStateFlow()

    private fun syncAlertPrefsAndAlarms(ent: EntitlementDto, breakdown: TodayBreakdownDto? = null) {
        val today = LocalDate.now().toString()
        val sp = appContext.getSharedPreferences(ReminderReceiver.PREFS, Context.MODE_PRIVATE)
        val ed = sp.edit()
            .putBoolean("is_pro", ent.isPro)
            .putString("access_state", ent.accessState)
            .putString("user_name", localState.value.userName.ifBlank { "Athlete" })
        if (breakdown != null) {
            ed.putFloat("morning_kcal_$today", breakdown.morningCalories.toFloat())
            val done = buildString {
                if (breakdown.morningWorkouts > 0) append("MORNING,")
                if (breakdown.afternoonWorkouts > 0) append("AFTERNOON,")
                if (breakdown.eveningWorkouts > 0) append("EVENING,")
            }
            ed.putString("done_slots_$today", done)
        }
        ed.apply()

        // Schedule exact 20-min warning & expiry notifications from server UTC timestamp
        ReminderScheduler.cancel(appContext, "expiry_warn_20m")
        ReminderScheduler.cancel(appContext, "expiry_locked")
        val endIso = if (ent.isPro) ent.proExpiresAt else ent.trialEndsAt
        if (!endIso.isNullOrBlank()) {
            val endMs = runCatching { Instant.parse(endIso).toEpochMilli() }.getOrNull()
            if (endMs != null) {
                val warnMs = endMs - 20L * 60_000L
                val warnTitle = if (ent.isPro) "PRO Plan Expiring in 20 Min" else "Free Trial Ends in 20 Min"
                val warnBody = if (ent.isPro) {
                    "Renew VONE PRO within 20 minutes to keep all workouts, smart alerts, walking tracker & AI camera active."
                } else {
                    "Your 1-day free trial ends in 20 minutes! Upgrade to PRO so your app stays unlocked."
                }
                ReminderScheduler.scheduleOneShot(appContext, "expiry_warn_20m", warnTitle, warnBody, warnMs)
                ReminderScheduler.scheduleOneShot(
                    appContext,
                    "expiry_locked",
                    if (ent.isPro) "PRO Plan Ended" else "1-Day Free Trial Ended",
                    "Tap to upgrade to VONE PRO and unlock all features again.",
                    endMs
                )
            }
        }
    }

    private fun scheduleSmartSlotAlarms(slots: List<SmartReminderSlotDto>) {
        slots.forEach { slot ->
            val alarmId = "smart_slot_${slot.timeSlot}"
            if (slot.enabled) {
                val lbl = "${slot.timeSlot.lowercase().replaceFirstChar { it.uppercase() }} Workout"
                ReminderScheduler.scheduleSlot(appContext, alarmId, slot.timeSlot, lbl, slot.timeHhmm, 127)
            } else {
                ReminderScheduler.cancel(appContext, alarmId)
            }
        }
    }

    fun refreshBilling() {
        viewModelScope.launch {
            val st = repo.fetchBillingStatus()
            if (st != null) {
                _billingStatus.value = st
                _entitlement.value = st.entitlement
                syncAlertPrefsAndAlarms(st.entitlement, _todayBreakdown.value)
            }
        }
    }

    fun upgradeToPro(planCode: String, onDone: (Boolean, String?) -> Unit = { _, _ -> }) {
        viewModelScope.launch {
            runCatching { repo.checkoutPlan(planCode) }
                .onSuccess { res ->
                    _entitlement.value = res.entitlement
                    syncAlertPrefsAndAlarms(res.entitlement, _todayBreakdown.value)
                    refreshBilling()
                    showToast("Welcome to VONE PRO! All features unlocked.")
                    onDone(true, null)
                }
                .onFailure { onDone(false, it.message) }
        }
    }

    fun cancelPro() {
        viewModelScope.launch {
            repo.cancelSubscription()
            refreshBilling()
        }
    }

    fun setSandboxTierMode(mode: String) {
        viewModelScope.launch {
            runCatching { repo.setSandboxTier(mode) }
                .onSuccess { res ->
                    _entitlement.value = res.entitlement
                    syncAlertPrefsAndAlarms(res.entitlement, _todayBreakdown.value)
                    refreshBilling()
                    showToast("Simulated: ${res.entitlement.accessState}")
                }
        }
    }

    fun loadSmartSchedule() {
        viewModelScope.launch {
            val res = repo.fetchSmartSchedule()
            if (res != null && res.slots.isNotEmpty()) {
                _smartSlots.value = res.slots
                scheduleSmartSlotAlarms(res.slots)
            }
        }
    }

    fun saveSmartSchedule(slots: List<SmartReminderSlotDto>) {
        viewModelScope.launch {
            _smartSlots.value = slots
            scheduleSmartSlotAlarms(slots)
            repo.saveSmartSchedule(slots)
            showToast("Smart workout alerts saved!")
        }
    }

    fun refreshWalkData() {
        viewModelScope.launch {
            val localWalks = localState.value.walkSessions
            if (_walkSessions.value.isEmpty() && localWalks.isNotEmpty()) {
                _walkSessions.value = localWalks
            }
            val remote = repo.fetchWalkSessions()?.items
            if (remote != null) {
                // Keep unsynced local walks (prefixed with "local-") merged cleanly above server walks
                val pendingLocals = (_walkSessions.value + localWalks)
                    .filter { it.id.startsWith("local-") }
                    .distinctBy { it.id }
                val merged = (pendingLocals + remote).distinctBy { it.id }.take(40)
                _walkSessions.value = merged
                localStore.saveWalkSessions(merged)
            }
            repo.fetchMotivationTracks()?.let { _motivationTracks.value = it.items }
        }
    }

    fun saveWalkSession(req: WalkSessionRequest) {
        viewModelScope.launch {
            val tempId = "local-${UUID.randomUUID()}"
            val localItem = WalkSessionItemDto(
                id = tempId,
                localDate = req.localDate,
                distanceM = req.distanceM,
                durationSec = req.durationSec,
                caloriesKcal = req.caloriesKcal,
                steps = req.steps,
                avgSpeedKmh = req.avgSpeedKmh,
                slowdownAlertsCount = req.slowdownAlertsCount
            )
            // Persist offline-first immediately so leaving Walk tab NEVER loses the saved report
            val updated = (listOf(localItem) + _walkSessions.value + localState.value.walkSessions)
                .distinctBy { it.id }
                .take(40)
            _walkSessions.value = updated
            localStore.saveWalkSessions(updated)

            // Also add to local completed sessions immediately so Report & Day Streak update right away
            localStore.addCompletedSession(
                record = LocalSessionRecord(
                    id = tempId,
                    workoutId = 0,
                    title = "Walk ${String.format(java.util.Locale.US, "%.2f", req.distanceM / 1000.0)} km",
                    imageKey = "hero_lose_weight",
                    localDate = req.localDate,
                    timestampLabel = LocalProgressStore.formatTimestampNow(),
                    durationSec = req.durationSec.coerceAtLeast(1),
                    caloriesKcal = req.caloriesKcal,
                    rating = null
                )
            )
            _walkSaveStatus.value = "Walk saved!"

            val res = repo.saveWalkSession(req)
            if (res.isSuccess) {
                // Remove local placeholder once server list returns the persisted DB row
                val remote = repo.fetchWalkSessions()?.items
                if (remote != null) {
                    _walkSessions.value = remote
                    localStore.saveWalkSessions(remote)
                }
                _walkSaveStatus.value = "Walk saved & synced to cloud!"
                refreshSummary()
                loadCoachCheckin()
            } else {
                val msg = friendlyApiError(res.exceptionOrNull() ?: Exception("Offline"), "Saved locally")
                _walkSaveStatus.value = "Saved on phone ($msg)"
            }
        }
    }

    fun uploadMotivationSong(context: Context, uri: Uri, title: String) {
        viewModelScope.launch {
            runCatching {
                val dataUrl = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bytes = stream.readBytes()
                        if (bytes.size > 9_500_000) error("Song must be under 9.5 MB")
                        val mime = context.contentResolver.getType(uri) ?: "audio/mp3"
                        "data:$mime;base64,${Base64.encodeToString(bytes, Base64.NO_WRAP)}"
                    } ?: error("Cannot read audio file")
                }
                repo.uploadMotivationTrack(title, dataUrl)
            }.onSuccess {
                refreshWalkData()
                showToast("Motivation song uploaded!")
            }.onFailure {
                showToast(it.message ?: "Song upload failed")
            }
        }
    }

    fun deleteMotivationSong(id: String) {
        viewModelScope.launch {
            repo.deleteMotivationTrack(id)
            refreshWalkData()
        }
    }

    fun askCameraPauseAi(exercise: String, reps: Int, durationSec: Int, pauses: Int, reply: String) {
        viewModelScope.launch {
            _cameraAiBusy.value = true
            runCatching {
                repo.cameraPauseCheckin(CameraCheckinRequest(exercise, reps, durationSec, pauses, reply))
            }.onSuccess {
                _cameraPauseResponse.value = it
            }.onFailure { err ->
                showToast(err.message ?: "AI Camera check-in unavailable")
            }
            _cameraAiBusy.value = false
        }
    }

    fun clearCameraPauseAi() {
        _cameraPauseResponse.value = null
    }

    fun saveCameraSession(req: CameraSessionRequest) {
        viewModelScope.launch {
            repo.saveCameraSession(req)
            refreshSummary()
            loadCoachCheckin()
        }
    }

    private fun tzOffsetMin(): Int = TimeZone.getDefault().getOffset(System.currentTimeMillis()) / 60_000

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            runCatching { repo.ensureGuestSession() }
            runCatching { _plans.value = repo.refreshCatalog() }
            syncUserFromBackend()
        }
    }

    fun syncUserFromBackend() {
        viewModelScope.launch {
            runCatching {
                val me = repo.fetchMe()
                if (me != null) {
                    val p = me.profile
                    localStore.saveProfileDetails(
                        name = me.user.displayName,
                        email = me.user.email ?: localState.value.userEmail,
                        phone = p?.phone ?: "",
                        address = p?.address ?: "",
                        bio = p?.bio ?: "",
                        healthNotes = p?.healthNotes ?: "",
                        avatarUrl = me.user.avatarUrl,
                        heightCm = p?.heightCm,
                        weightKg = p?.currentWeightKg
                    )
                    me.entitlement?.let { ent ->
                        _entitlement.value = ent
                        syncAlertPrefsAndAlarms(ent, _todayBreakdown.value)
                    }
                    me.settings?.let { s ->
                        localStore.updateSettings(
                            restSec = s.defaultRestSec,
                            countdownSec = s.defaultCountdownSec,
                            ttsEnabled = s.coachVoiceEnabled,
                            sfxEnabled = s.soundEffectsEnabled,
                            halfwayCue = s.halfwayCueEnabled,
                            unitSystem = s.unitSystem,
                            languageLabel = s.languageCode
                        )
                        localStore.setWeeklyGoal(s.weeklyGoalDays, s.firstDayOfWeek)
                    }
                }
            }
            refreshSummary()
            loadCoachCheckin()
            refreshBilling()
            loadSmartSchedule()
            refreshWalkData()
        }
    }

    fun refreshSummary() {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val tz = tzOffsetMin()
            val rep = repo.getSummary(today, tz)
            _summary.value = rep
            if (rep != null) {
                _serverStreak.value = rep.currentStreak to rep.bestStreak
                rep.todayBreakdown?.let {
                    _todayBreakdown.value = it
                    syncAlertPrefsAndAlarms(_entitlement.value, it)
                }
                val syncedSessions = rep.recentSessions?.map { s ->
                    val imgKey = LocalCatalog.workoutsById[s.workoutId]?.imageKey ?: "thumb_abs"
                    LocalSessionRecord(
                        id = s.id,
                        workoutId = s.workoutId,
                        title = s.title,
                        imageKey = imgKey,
                        localDate = s.localDate,
                        timestampLabel = s.localDate,
                        durationSec = s.durationSec,
                        caloriesKcal = s.caloriesKcal,
                        rating = s.rating
                    )
                }
                val syncedWeights = rep.weightLogs?.map { w ->
                    LocalWeightEntry(id = w.id, loggedDate = w.loggedDate, weightKg = w.weightKg)
                }
                if (syncedSessions != null || syncedWeights != null) {
                    localStore.replaceSyncedReportData(
                        sessions = syncedSessions ?: localState.value.sessions,
                        weights = syncedWeights ?: localState.value.weightLogs,
                        heightCm = rep.bodyMetrics.heightCm,
                        weightKg = rep.bodyMetrics.currentWeightKg
                    )
                }
            }
        }
    }

    fun loadCoachCheckin() {
        viewModelScope.launch {
            val today = LocalDate.now().toString()
            val hour = LocalTime.now().hour
            val res = repo.fetchCoachCheckin(today, hour, tzOffsetMin())
            if (res != null) {
                _coachCheckinState.value = res
                _todayBreakdown.value = res.todayBreakdown
                if (_activeCheckinResult.value == null && res.latestCheckin != null) {
                    _activeCheckinResult.value = res.latestCheckin
                }
            }
        }
    }

    fun submitCoachCheckin(feelingText: String, painAreas: List<String> = emptyList()) {
        if (feelingText.isBlank()) return
        viewModelScope.launch {
            _coachLoading.value = true
            runCatching {
                repo.submitCoachCheckin(
                    CoachCheckinPostRequest(
                        feelingText = feelingText.trim(),
                        painAreas = painAreas,
                        localDate = LocalDate.now().toString(),
                        hour = LocalTime.now().hour,
                        tzOffsetMin = tzOffsetMin()
                    )
                )
            }.onSuccess { res ->
                _activeCheckinResult.value = res.checkin
                _todayBreakdown.value = res.todayBreakdown
                res.entitlement?.let {
                    _entitlement.value = it
                    syncAlertPrefsAndAlarms(it, res.todayBreakdown)
                }
                showToast("AI Coach updated for how you feel!")
            }.onFailure { err ->
                showToast(err.message ?: "Could not reach AI Coach")
            }
            _coachLoading.value = false
        }
    }

    fun updateUserProfile(
        name: String,
        email: String,
        phone: String,
        address: String,
        bio: String,
        healthNotes: String,
        onDone: (ok: Boolean, err: String?) -> Unit
    ) {
        viewModelScope.launch {
            _profileBusy.value = true
            runCatching {
                repo.updateRemoteProfile(
                    UpdateProfileRequest(
                        displayName = name.trim().ifEmpty { null },
                        email = email.trim().ifEmpty { null },
                        phone = phone.trim(),
                        address = address.trim(),
                        bio = bio.trim(),
                        healthNotes = healthNotes.trim()
                    )
                )
            }.onSuccess { res ->
                localStore.saveProfileDetails(
                    name = res.user?.displayName ?: name,
                    email = res.user?.email ?: email,
                    phone = res.profile?.phone ?: phone,
                    address = res.profile?.address ?: address,
                    bio = res.profile?.bio ?: bio,
                    healthNotes = res.profile?.healthNotes ?: healthNotes,
                    avatarUrl = res.user?.avatarUrl ?: localState.value.avatarUrl,
                    heightCm = res.profile?.heightCm,
                    weightKg = res.profile?.currentWeightKg
                )
                loadCoachCheckin()
                _profileBusy.value = false
                onDone(true, null)
            }.onFailure { err ->
                _profileBusy.value = false
                onDone(false, err.message ?: "Failed to update profile")
            }
        }
    }

    private fun friendlyApiError(err: Throwable, fallback: String): String {
        if (err is retrofit2.HttpException) {
            val raw = runCatching { err.response()?.errorBody()?.string() }.getOrNull().orEmpty()
            val msg = runCatching {
                org.json.JSONObject(raw).optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
            }.getOrNull()
            if (!msg.isNullOrBlank()) return msg
            if (err.code() == 401) return "Session expired — please sign out & sign in again."
            if (err.code() == 413) return "Image is too large — try another photo."
            return "$fallback (HTTP ${err.code()})"
        }
        return err.message ?: fallback
    }

    fun uploadAvatarFromUri(context: Context, uri: Uri, onDone: (ok: Boolean, err: String?) -> Unit) {
        viewModelScope.launch {
            _profileBusy.value = true
            runCatching {
                val dataUrl = withContext(Dispatchers.IO) {
                    val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                        val src = ImageDecoder.createSource(context.contentResolver, uri)
                        ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                            val maxDim = maxOf(info.size.width, info.size.height)
                            if (maxDim > 640) {
                                val scale = 640f / maxDim
                                decoder.setTargetSize(
                                    (info.size.width * scale).toInt().coerceAtLeast(1),
                                    (info.size.height * scale).toInt().coerceAtLeast(1)
                                )
                            }
                        }
                    } else {
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                        var sample = 1
                        while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1280) {
                            sample *= 2
                        }
                        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                        val decoded = context.contentResolver.openInputStream(uri)?.use {
                            BitmapFactory.decodeStream(it, null, opts)
                        } ?: error("Could not decode selected photo")
                        val maxDim = maxOf(decoded.width, decoded.height)
                        if (maxDim > 640) {
                            val ratio = 640f / maxDim
                            Bitmap.createScaledBitmap(
                                decoded,
                                (decoded.width * ratio).toInt().coerceAtLeast(1),
                                (decoded.height * ratio).toInt().coerceAtLeast(1),
                                true
                            )
                        } else decoded
                    }
                    val baos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 82, baos)
                    val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                    "data:image/jpeg;base64,$b64"
                }
                repo.uploadAvatar(dataUrl)
            }.onSuccess { res ->
                localStore.saveAvatarUrl(res.avatarUrl)
                _profileBusy.value = false
                onDone(true, null)
            }.onFailure { err ->
                _profileBusy.value = false
                onDone(false, friendlyApiError(err, "Avatar upload failed"))
            }
        }
    }

    fun submitFeedbackOrSuggestion(rating: String?, message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            repo.pushFeedbackNote(workoutId = null, sessionId = null, rating = rating, quitReason = null, message = message.trim())
            showToast("Thank you! Sent to server.")
        }
    }

    fun openCatalogWorkout(workoutId: Int, planSlug: String? = null, dayNumber: Int? = null): WorkoutDto {
        val local = LocalCatalog.workoutsById[workoutId]
        val dto = if (local != null) {
            LocalCatalog.toWorkoutDto(local)
        } else {
            LocalCatalog.toWorkoutDto(LocalCatalog.workouts.first())
        }
        _selectedWorkout.value = dto
        _selectedPlanSlug.value = planSlug
        _selectedPlanDay.value = dayNumber
        return dto
    }

    fun openCustomWorkout(cw: LocalCustomWorkout): WorkoutDto {
        val refs = cw.exercises.mapIndexedNotNull { idx, ref ->
            val ex = LocalCatalog.exercisesById[ref.exerciseId] ?: return@mapIndexedNotNull null
            WorkoutExerciseRefDto(
                exerciseId = ex.id,
                orderIndex = idx,
                mode = ref.mode,
                targetValue = ref.targetValue,
                restAfterSec = ref.restAfterSec,
                exercise = LocalCatalog.toExerciseDto(ex)
            )
        }
        val estSec = refs.sumOf { ref ->
            val active = if (ref.mode == "TIME") ref.targetValue else (ref.targetValue * 2.5).toInt()
            active + ref.restAfterSec
        }.coerceAtLeast(60)
        val dto = WorkoutDto(
            id = cw.id.hashCode().let { if (it > 0) it + 10000 else (-it) + 10000 },
            slug = "custom-${cw.id}",
            title = cw.title,
            subtitle = "Custom Workout",
            focusSlug = "full-body",
            categorySlug = "custom",
            difficulty = 2,
            estimatedDurationSec = estSec,
            estimatedCalories = ((estSec / 60.0) * 6.5).toInt().coerceAtLeast(25),
            exerciseCount = refs.size,
            coverImageUrl = "hero_full_body",
            isFeatured = false,
            exercises = refs
        )
        _selectedWorkout.value = dto
        _selectedPlanSlug.value = null
        _selectedPlanDay.value = null
        return dto
    }

    fun updateSelectedWorkoutExercises(updated: List<WorkoutExerciseRefDto>) {
        val cur = _selectedWorkout.value ?: return
        _selectedWorkout.value = cur.copy(
            exercises = updated,
            exerciseCount = updated.size
        )
    }

    fun setWeeklyGoalDays(days: Int) {
        viewModelScope.launch {
            localStore.setWeeklyGoalDays(days)
            repo.pushRemoteSettings(mapOf("weeklyGoalDays" to days))
        }
    }

    fun setWeeklyGoal(days: Int, firstDayOfWeek: String) {
        viewModelScope.launch {
            localStore.setWeeklyGoal(days, firstDayOfWeek)
            repo.pushRemoteSettings(mapOf("weeklyGoalDays" to days, "firstDayOfWeek" to firstDayOfWeek.uppercase()))
        }
    }

    fun setBodyMetrics(heightCm: Double, weightKg: Double?) {
        viewModelScope.launch {
            localStore.setBodyMetrics(heightCm, weightKg)
            runCatching {
                repo.updateRemoteProfile(
                    UpdateProfileRequest(heightCm = heightCm, currentWeightKg = weightKg)
                )
            }
            if (weightKg != null) {
                repo.pushWeightLog(weightKg, LocalDate.now().toString())
            }
            refreshSummary()
            loadCoachCheckin()
        }
    }

    fun logWeight(weightKg: Double) {
        viewModelScope.launch {
            localStore.addWeightLog(weightKg)
            repo.pushWeightLog(weightKg, LocalDate.now().toString())
            refreshSummary()
        }
    }

    fun saveCustomWorkout(cw: LocalCustomWorkout) {
        viewModelScope.launch { localStore.saveCustomWorkout(cw) }
    }

    fun deleteCustomWorkout(id: String) {
        viewModelScope.launch { localStore.deleteCustomWorkout(id) }
    }

    fun addRecentSearch(query: String) {
        viewModelScope.launch { localStore.addRecentSearch(query) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { localStore.clearRecentSearches() }
    }

    fun savePausedProgress(
        workoutId: Int,
        exerciseIndex: Int,
        totalExercises: Int,
        elapsedSec: Int = 0,
        quitReason: String? = null,
        promptFeedback: Boolean = false
    ) {
        val pct = (((exerciseIndex.toFloat()) / totalExercises.coerceAtLeast(1)) * 100f).toInt().let {
            if (exerciseIndex <= 0) 0 else it.coerceIn(1, 99)
        }
        viewModelScope.launch {
            localStore.savePausedProgress(
                PausedWorkoutProgress(
                    workoutId = workoutId,
                    exerciseIndex = exerciseIndex,
                    totalExercises = totalExercises,
                    percentComplete = pct,
                    quitReason = quitReason
                )
            )
            // Persist resume state + aborted session to backend (best-effort)
            if (workoutId < 10000) {
                repo.pushResumeState(workoutId, exerciseIndex, totalExercises, pct, elapsedSec, quitReason)
            }
            if (exerciseIndex > 0) {
                val nowIso = Instant.now().toString()
                val title = _selectedWorkout.value?.title ?: "Workout"
                val req = CreateSessionRequest(
                    clientMutationId = UUID.randomUUID().toString(),
                    sourceType = "PRESET",
                    workoutId = if (workoutId < 10000) workoutId else null,
                    workoutTitleSnapshot = title,
                    startedAt = nowIso,
                    completedAt = nowIso,
                    localDate = LocalDate.now().toString(),
                    durationSec = elapsedSec.coerceAtLeast(1),
                    status = "ABORTED",
                    quitReason = quitReason,
                    exercises = emptyList()
                )
                runCatching { repo.submitSessionOfflineFirst(req) }
            }
        }
        if (promptFeedback) {
            _lastFeedbackContext.value = workoutId to quitReason
            _showPostWorkoutFeedback.value = true
        }
    }

    fun clearPausedProgress(workoutId: Int) {
        viewModelScope.launch {
            localStore.clearPausedProgress(workoutId)
            if (workoutId < 10000) repo.clearResumeState(workoutId)
        }
    }

    fun saveExerciseReaction(exerciseId: Int, reaction: String?) {
        viewModelScope.launch {
            localStore.saveExerciseReaction(exerciseId, reaction)
            repo.pushExerciseReaction(exerciseId, reaction)
        }
    }

    fun submitPostWorkoutFeedback(rating: String?, message: String? = null) {
        val (workoutId, quitReason) = _lastFeedbackContext.value
        _showPostWorkoutFeedback.value = false
        viewModelScope.launch {
            localStore.saveFeedbackAndAdapt(rating, workoutId, quitReason, message)
            if (!message.isNullOrBlank()) {
                repo.pushFeedbackNote(
                    workoutId = workoutId?.takeIf { it < 10000 },
                    sessionId = null,
                    rating = rating,
                    quitReason = quitReason,
                    message = message
                )
            }
        }
    }

    fun dismissPostWorkoutFeedback() {
        _showPostWorkoutFeedback.value = false
    }

    fun promptFeedbackAfterCompletion(workoutId: Int) {
        _lastFeedbackContext.value = workoutId to null
        _showPostWorkoutFeedback.value = true
    }

    fun submitCompletedSession(
        workout: WorkoutDto,
        durationSec: Int,
        startedAtIso: String,
        records: List<SessionExercisePayload>,
        rating: String?,
        caloriesKcal: Double = ((durationSec / 60.0) * 6.8).coerceAtLeast(3.5)
    ) {
        val today = LocalDate.now().toString()
        val imgKey = LocalCatalog.workoutsById[workout.id]?.imageKey ?: workout.coverImageUrl ?: "thumb_abs"
        val planSlug = _selectedPlanSlug.value
        val dayNum = _selectedPlanDay.value
        val titleSnap = if (dayNum != null) "Day $dayNum - ${workout.title}" else workout.title

        viewModelScope.launch {
            localStore.addCompletedSession(
                record = LocalSessionRecord(
                    workoutId = workout.id,
                    title = titleSnap,
                    imageKey = imgKey,
                    localDate = today,
                    timestampLabel = LocalProgressStore.formatTimestampNow(),
                    durationSec = durationSec.coerceAtLeast(1),
                    caloriesKcal = caloriesKcal,
                    rating = rating
                ),
                planSlug = planSlug,
                dayNumber = dayNum
            )

            // Clear backend resume state on completion
            if (workout.id < 10000) {
                runCatching { repo.clearResumeState(workout.id) }
            }
            // Best-effort sync to Node.js + MySQL backend when available
            runCatching {
                val req = CreateSessionRequest(
                    clientMutationId = UUID.randomUUID().toString(),
                    sourceType = "PRESET",
                    workoutId = if (workout.id < 10000) workout.id else null,
                    workoutTitleSnapshot = titleSnap,
                    startedAt = startedAtIso,
                    completedAt = Instant.now().toString(),
                    localDate = today,
                    durationSec = durationSec.coerceAtLeast(1),
                    difficultyRating = rating,
                    status = "COMPLETED",
                    exercises = records
                )
                repo.submitSessionOfflineFirst(req)
            }
            refreshSummary()
            loadCoachCheckin()
        }
    }

    fun updateSettings(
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
        viewModelScope.launch {
            localStore.updateSettings(
                restSec = restSec,
                countdownSec = countdownSec,
                ttsEnabled = ttsEnabled,
                sfxEnabled = sfxEnabled,
                halfwayCue = halfwayCue,
                musicEnabled = musicEnabled,
                musicVolume = musicVolume,
                unitSystem = unitSystem,
                languageLabel = languageLabel,
                healthConnect = healthConnect,
                saleDismissed = saleDismissed
            )
            val remote = mutableMapOf<String, Any>()
            restSec?.let { remote["defaultRestSec"] = it }
            countdownSec?.let { remote["defaultCountdownSec"] = it }
            ttsEnabled?.let { remote["coachVoiceEnabled"] = it }
            sfxEnabled?.let { remote["soundEffectsEnabled"] = it }
            halfwayCue?.let { remote["halfwayCueEnabled"] = it }
            unitSystem?.let { remote["unitSystem"] = it }
            languageLabel?.let { remote["languageCode"] = it }
            if (remote.isNotEmpty()) repo.pushRemoteSettings(remote)
        }
    }

    fun resetProgress() {
        viewModelScope.launch {
            repo.resetRemoteProgress()
            localStore.resetProgress()
            _todayBreakdown.value = TodayBreakdownDto()
            _activeCheckinResult.value = null
            refreshSummary()
        }
    }

    fun registerUser(
        name: String,
        email: String,
        password: String,
        onResult: (ok: Boolean, onboardingCompleted: Boolean, errorMsg: String?) -> Unit
    ) {
        viewModelScope.launch {
            runCatching { repo.registerAccount(name, email, password) }
                .onSuccess { res ->
                    val emailNorm = (res.user.email ?: email).trim()
                    localStore.saveUserSession(res.user.displayName, emailNorm, signedIn = true)
                    onResult(true, res.user.onboardingCompleted, null)
                }
                .onFailure { err ->
                    onResult(false, false, err.message ?: "Could not reach server")
                }
        }
    }

    fun loginUser(
        email: String,
        password: String,
        onResult: (ok: Boolean, onboardingCompleted: Boolean, errorMsg: String?) -> Unit
    ) {
        viewModelScope.launch {
            runCatching { repo.loginAccount(email, password) }
                .onSuccess { res ->
                    val emailNorm = (res.user.email ?: email).trim()
                    localStore.saveUserSession(res.user.displayName, emailNorm, signedIn = true)
                    val saved = repo.fetchSavedAiPlan()
                    val doneOnServer = res.user.onboardingCompleted || saved?.hasPlan == true
                    val doneLocally = localState.value.completedEmails.contains(emailNorm.lowercase())
                    val isOnboardingDone = doneOnServer || doneLocally

                    if (saved?.hasPlan == true && saved.plan != null) {
                        val p = saved.plan
                        val o = saved.onboarding
                        localStore.saveOnboardingAndAiPlan(
                            gender = o?.gender ?: localState.value.gender,
                            focusAreas = o?.focusAreas?.takeIf { it.isNotEmpty() } ?: listOf(p.targetAreaLabel),
                            concerns = o?.concerns ?: localState.value.concerns,
                            pushupLevel = o?.pushupLevel ?: p.levelLabel,
                            activityLevel = o?.activityLevel ?: localState.value.activityLevel,
                            weeklyGoalDays = o?.weeklyGoalDays ?: localState.value.weeklyGoalDays,
                            firstDayOfWeek = o?.firstDayOfWeek ?: localState.value.firstDayOfWeek,
                            weightKg = o?.weightKg ?: localState.value.currentWeightKg ?: 70.0,
                            heightCm = o?.heightCm ?: localState.value.heightCm,
                            aiPlan = LocalAiPlan(
                                planTitle = p.planTitle,
                                planSubtitle = p.planSubtitle,
                                dailyTimeLabel = p.dailyTimeLabel,
                                levelLabel = p.levelLabel,
                                targetAreaLabel = p.targetAreaLabel,
                                equipmentLabel = p.equipmentLabel,
                                coachingNote = p.coachingNote,
                                safetyFilters = p.safetyFilters,
                                recommendedWorkoutIds = p.recommendedWorkoutIds,
                                excludedExerciseCount = p.excludedExerciseCount,
                                modelUsed = p.modelUsed
                            ),
                            showPopup = false,
                            emailForCache = emailNorm
                        )
                    } else if (isOnboardingDone) {
                        val o = saved?.onboarding
                        if (o != null) {
                            localStore.saveOnboardingAndAiPlan(
                                gender = o.gender,
                                focusAreas = o.focusAreas.ifEmpty { listOf("Full Body") },
                                concerns = o.concerns,
                                pushupLevel = o.pushupLevel,
                                activityLevel = o.activityLevel,
                                weeklyGoalDays = o.weeklyGoalDays,
                                firstDayOfWeek = o.firstDayOfWeek,
                                weightKg = o.weightKg,
                                heightCm = o.heightCm,
                                aiPlan = null,
                                showPopup = false,
                                emailForCache = emailNorm
                            )
                        } else {
                            localStore.markOnboardingCompletedLocally(showPopup = false)
                        }
                    }
                    onResult(true, isOnboardingDone, null)
                    if (isOnboardingDone) syncUserFromBackend()
                }
                .onFailure { err ->
                    onResult(false, false, err.message ?: "Invalid email or password")
                }
        }
    }

    fun continueOffline(name: String, email: String): Boolean {
        val safeName = name.ifBlank { email.substringBefore("@").ifBlank { "Athlete" } }
        val emailNorm = email.trim().lowercase()
        val alreadyDone = emailNorm.isNotEmpty() && localState.value.completedEmails.contains(emailNorm)
        viewModelScope.launch {
            localStore.saveUserSession(safeName, email.trim(), signedIn = true)
            if (alreadyDone) {
                localStore.markOnboardingCompletedLocally(showPopup = false)
            }
        }
        return alreadyDone
    }

    fun submitOnboardingAndGeneratePlan(
        gender: String,
        focusAreas: List<String>,
        mainGoals: List<String>,
        motivations: List<String>,
        pushupLevel: String,
        concerns: List<String>,
        activityLevel: String,
        weeklyGoalDays: Int,
        firstDayOfWeek: String,
        weightKg: Double,
        heightCm: Double,
        onComplete: (LocalAiPlan) -> Unit
    ) {
        viewModelScope.launch {
            val curName = localState.value.userName.ifBlank { "Athlete" }
            val req = AiPlanRequest(
                displayName = curName,
                gender = gender,
                focusAreas = focusAreas.ifEmpty { listOf("Full Body") },
                mainGoals = mainGoals.ifEmpty { listOf("Keep Fit") },
                motivations = motivations,
                pushupLevel = pushupLevel,
                concerns = concerns,
                activityLevel = activityLevel,
                weeklyGoalDays = weeklyGoalDays,
                firstDayOfWeek = firstDayOfWeek,
                weightKg = weightKg,
                heightCm = heightCm
            )
            // Try live Groq AI backend first; gracefully fall back to deterministic on-device engine if offline
            val plan = runCatching { repo.generateAiPlan(req).plan }
                .map { dto ->
                    LocalAiPlan(
                        planTitle = dto.planTitle,
                        planSubtitle = dto.planSubtitle,
                        dailyTimeLabel = dto.dailyTimeLabel,
                        levelLabel = dto.levelLabel,
                        targetAreaLabel = dto.targetAreaLabel,
                        equipmentLabel = dto.equipmentLabel,
                        coachingNote = dto.coachingNote,
                        safetyFilters = dto.safetyFilters,
                        recommendedWorkoutIds = dto.recommendedWorkoutIds,
                        excludedExerciseCount = dto.excludedExerciseCount,
                        modelUsed = dto.modelUsed
                    )
                }
                .getOrElse {
                    buildOfflineAiPlan(curName, req)
                }

            localStore.saveOnboardingAndAiPlan(
                gender = gender,
                focusAreas = req.focusAreas,
                concerns = concerns,
                pushupLevel = pushupLevel,
                activityLevel = activityLevel,
                weeklyGoalDays = weeklyGoalDays,
                firstDayOfWeek = firstDayOfWeek,
                weightKg = weightKg,
                heightCm = heightCm,
                aiPlan = plan
            )
            onComplete(plan)
        }
    }

    private fun buildOfflineAiPlan(name: String, req: AiPlanRequest): LocalAiPlan {
        val loseWeight = req.mainGoals.any { it.contains("Lose", ignoreCase = true) }
        val buildMuscle = req.mainGoals.any { it.contains("Build", ignoreCase = true) }
        val label = if (req.focusAreas.size > 2) "Full Body" else req.focusAreas.joinToString(" & ")
        val title = when {
            loseWeight -> "${label.uppercase()} FAT BURN"
            buildMuscle -> "${label.uppercase()} MUSCLE BUILD"
            else -> "${label.uppercase()} FIT PLAN"
        }
        val activeConcerns = req.concerns.filter { !it.equals("None", ignoreCase = true) }
        val noJump = activeConcerns.any { it.equals("Knee", ignoreCase = true) || it.equals("Ankle", ignoreCase = true) }
        val matched = LocalCatalog.workouts.filter { w ->
            val okFocus = req.focusAreas.any { f -> w.focusGroup.equals(f, ignoreCase = true) } || w.focusGroup == "Full Body"
            val okJump = !noJump || !w.title.contains("HIIT", ignoreCase = true) || w.title.contains("No Jumping", ignoreCase = true)
            okFocus && okJump
        }.take(6).ifEmpty { LocalCatalog.workouts.take(4) }
        val filters = if (activeConcerns.isNotEmpty()) {
            activeConcerns.map { "Joint-safe: low-impact ${it.lowercase()} care" }
        } else {
            listOf("Full mobility approved — balanced joint load")
        }
        val bmi = req.weightKg / ((req.heightCm / 100.0) * (req.heightCm / 100.0))
        return LocalAiPlan(
            planTitle = title,
            planSubtitle = "Customized for $name · ${req.activityLevel}",
            dailyTimeLabel = if (req.pushupLevel == "Beginner") "10-20 Min" else "15-26 Min",
            levelLabel = req.pushupLevel,
            targetAreaLabel = label,
            equipmentLabel = "No Equipment",
            coachingNote = "Hi $name! Your ${req.weeklyGoalDays}-day/week ${req.pushupLevel} plan targets $label (BMI ${"%.1f".format(bmi)}). Connect to the internet for live personalized coaching updates.",
            safetyFilters = filters,
            recommendedWorkoutIds = matched.map { it.id },
            excludedExerciseCount = activeConcerns.size * 18,
            modelUsed = "smart-coach"
        )
    }

    fun dismissFirstWorkoutPopup() {
        viewModelScope.launch { localStore.dismissFirstWorkoutPopup() }
    }

    fun logoutAndRestartOnboarding() {
        viewModelScope.launch {
            repo.logoutAccount()
            localStore.restartOnboardingAndAuth()
            ReminderScheduler.cancel(appContext, "expiry_warn_20m")
            ReminderScheduler.cancel(appContext, "expiry_locked")
            listOf("MORNING", "AFTERNOON", "EVENING").forEach {
                ReminderScheduler.cancel(appContext, "smart_slot_$it")
            }
            _summary.value = null
            _todayBreakdown.value = TodayBreakdownDto()
            _coachCheckinState.value = null
            _activeCheckinResult.value = null
            _entitlement.value = EntitlementDto()
            _billingStatus.value = null
            _walkSessions.value = emptyList()
            _walkSaveStatus.value = null
            _serverStreak.value = 0 to 0
            _motivationTracks.value = emptyList()
            _cameraPauseResponse.value = null
        }
    }

    fun showToast(msg: String) {
        _statusMessage.value = msg
    }

    fun clearToast() {
        _statusMessage.value = null
    }
}
