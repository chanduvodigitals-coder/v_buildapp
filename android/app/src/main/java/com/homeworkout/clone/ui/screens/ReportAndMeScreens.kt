package com.homeworkout.clone.ui.screens

import android.content.Intent
import android.media.AudioAttributes
import android.net.Uri
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.homeworkout.clone.BuildConfig
import com.homeworkout.clone.data.catalog.ExerciseAnimType
import com.homeworkout.clone.data.local.AppLocalState
import com.homeworkout.clone.data.remote.BillingStatusResponse
import com.homeworkout.clone.data.remote.CoachCheckinDto
import com.homeworkout.clone.data.remote.CoachCheckinGetResponse
import com.homeworkout.clone.data.remote.EntitlementDto
import com.homeworkout.clone.data.remote.SmartReminderSlotDto
import com.homeworkout.clone.data.remote.TodayBreakdownDto
import com.homeworkout.clone.ui.components.BmiScaleBar
import com.homeworkout.clone.ui.components.ExerciseFigureAnimation
import com.homeworkout.clone.ui.components.FeedbackBottomSheet
import com.homeworkout.clone.ui.components.WeightLineChart
import com.homeworkout.clone.ui.i18n.LocalAppStrings
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealFlame
import com.homeworkout.clone.ui.theme.RealGuideBg
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import com.homeworkout.clone.ui.theme.RealTextMuted
import com.homeworkout.clone.ui.theme.SettingBlue
import com.homeworkout.clone.ui.theme.SettingCyan
import com.homeworkout.clone.ui.theme.SettingGreen
import com.homeworkout.clone.ui.theme.SettingOrange
import com.homeworkout.clone.ui.theme.SettingPurple
import com.homeworkout.clone.ui.theme.SettingSlate
import java.time.LocalDate
import java.util.Locale

/**
 * Real-time Report Tab with Morning/Afternoon/Evening calorie breakdown,
 * Groq AI Coach dynamic check-in & safe relief recommendations, fixed weight chart,
 * and per-user MySQL synchronization.
 */
@Composable
fun ReportScreen(
    localState: AppLocalState,
    entitlement: EntitlementDto = EntitlementDto(),
    serverStreak: Pair<Int, Int> = 0 to 0,
    todayBreakdown: TodayBreakdownDto = TodayBreakdownDto(),
    coachState: CoachCheckinGetResponse? = null,
    activeCheckin: CoachCheckinDto? = null,
    coachLoading: Boolean = false,
    onRefreshReport: () -> Unit = {},
    onSendCoachCheckin: (feelingText: String, painAreas: List<String>) -> Unit = { _, _ -> },
    onOpenWorkout: (Int) -> Unit = {},
    onOpenHistory: () -> Unit,
    onOpenHistoryDate: (String) -> Unit = { onOpenHistory() },
    onLogWeight: (Double) -> Unit,
    onUpdateBodyMetrics: (heightCm: Double, weightKg: Double?) -> Unit
) {
    val s = LocalAppStrings.current
    val today = remember { LocalDate.now() }
    val weekStart = remember(today) { today.minusDays((today.dayOfWeek.value % 7).toLong()) }
    var selectedWeekDate by remember { mutableStateOf(today) }
    val completedDates = remember(localState.sessions) { localState.completedDatesSet() }
    val (localStreak, localBest) = remember(localState.sessions, today) { localState.computeStreaks(today) }
    val currentStreak = maxOf(localStreak, serverStreak.first)
    val bestStreak = maxOf(localBest, serverStreak.second, if (localState.totalWorkouts > 0 || currentStreak > 0) 1 else 0)

    val isImperial = localState.unitSystem == "IMPERIAL"
    val unitLabel = if (isImperial) "lbs" else "kg"
    val convertWeight: (Double) -> Double = { kg -> if (isImperial) kg * 2.20462 else kg }

    val heaviest = localState.weightLogs.maxOfOrNull { convertWeight(it.weightKg) }
    val lightest = localState.weightLogs.minOfOrNull { convertWeight(it.weightKg) }
    val currentDisplay = localState.currentWeightKg?.let { convertWeight(it) }
    val bmi = localState.bmi

    var showWeightDialog by remember { mutableStateOf(false) }
    var showBmiDialog by remember { mutableStateOf(false) }
    var feelingInput by remember { mutableStateOf("") }

    // Fetch latest real-time stats & time-of-day Groq coach prompt when Report tab opens
    LaunchedEffect(Unit) { onRefreshReport() }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RealGuideBg),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Title + Refresh
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = s.reportTitle,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    color = RealGuideTextBlack
                )
                IconButton(onClick = onRefreshReport) {
                    Icon(Icons.Default.Refresh, contentDescription = "Refresh", tint = RealBlueAction)
                }
            }
        }

        // Top 3-metric Summary Card
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 0.5.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 22.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    ReportTopMetric(Icons.Default.WorkspacePremium, "${localState.totalWorkouts}", s.metricWorkout)
                    ReportTopMetric(Icons.Default.LocalFireDepartment, "${localState.totalCalories.toInt()}", s.metricKcal)
                    ReportTopMetric(Icons.Default.Schedule, "${localState.totalMinutes}", s.metricMinute)
                }
            }
        }

        // Today Morning / Afternoon / Evening Calorie Breakdown Card (Real-time MySQL)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 0.5.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            s.todayActivity,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = RealGuideTextBlack
                        )
                        Text(
                            "${todayBreakdown.totalTodayCalories.toInt()} kcal · ${todayBreakdown.totalTodayMinutes}m",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RealBlueAction
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DaySlotCard(
                            icon = Icons.Default.WbTwilight,
                            iconTint = Color(0xFFF59E0B),
                            label = s.morning,
                            kcal = todayBreakdown.morningCalories.toInt(),
                            mins = todayBreakdown.morningMinutes,
                            modifier = Modifier.weight(1f)
                        )
                        DaySlotCard(
                            icon = Icons.Default.WbSunny,
                            iconTint = Color(0xFF0EA5E9),
                            label = s.afternoon,
                            kcal = todayBreakdown.afternoonCalories.toInt(),
                            mins = todayBreakdown.afternoonMinutes,
                            modifier = Modifier.weight(1f)
                        )
                        DaySlotCard(
                            icon = Icons.Default.NightsStay,
                            iconTint = Color(0xFF6366F1),
                            label = s.evening,
                            kcal = todayBreakdown.eveningCalories.toInt(),
                            mins = todayBreakdown.eveningMinutes,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // In-Progress / Resume Workouts Card (surfaces partial % completed workouts right in Report!)
        val inProgress = localState.pausedProgress.values.filter { it.percentComplete > 0 }.sortedByDescending { it.percentComplete }
        if (inProgress.isNotEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 0.5.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "In Progress",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = RealGuideTextBlack
                        )
                        inProgress.forEach { prog ->
                            val w = com.homeworkout.clone.data.catalog.LocalCatalog.workoutsById[prog.workoutId]
                            val wTitle = w?.title ?: "Workout #${prog.workoutId}"
                            val wImg = w?.imageKey ?: "thumb_abs"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF6F8FC),
                                modifier = Modifier.fillMaxWidth().clickable { onOpenWorkout(prog.workoutId) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    com.homeworkout.clone.ui.components.WorkoutArtwork(
                                        imageKey = wImg,
                                        contentDescription = wTitle,
                                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            wTitle,
                                            fontFamily = OutfitFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = RealGuideTextBlack,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${prog.percentComplete}% completed · ${prog.exerciseIndex}/${prog.totalExercises} exercises",
                                            fontSize = 11.5.sp,
                                            color = RealBlueAction,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(Modifier.height(6.dp))
                                        LinearProgressIndicator(
                                            progress = { (prog.percentComplete / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                                            color = RealBlueAction,
                                            trackColor = Color(0xFFDDE5F4),
                                            gapSize = 0.dp,
                                            drawStopIndicator = {}
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Surface(shape = RoundedCornerShape(12.dp), color = RealBlueAction) {
                                        Text(
                                            "Resume",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Dynamic Groq AI Daily Coach Check-In Card
        item {
            val prompt = coachState?.prompt
            val timeSlot = coachState?.timeSlot ?: "TODAY"
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD6E4FF)),
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF0D72FF), Color(0xFF0045F5)))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    "${s.aiDailyCoach} · $timeSlot",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = RealGuideTextBlack
                                )
                                Text(
                                    "Smart Coach · ${if (entitlement.isPro) "Unlimited PRO" else "${entitlement.aiCheckinsRemaining ?: 0} free left"}",
                                    fontSize = 11.sp,
                                    color = if (entitlement.isPro) Color(0xFFB45309) else RealBlueAction,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = prompt?.greeting ?: "Hi ${localState.userName.ifBlank { "Athlete" }}!",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = RealGuideTextBlack
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = prompt?.insight
                            ?: if (todayBreakdown.morningCalories > 0)
                                "You burned ${todayBreakdown.morningCalories.toInt()} kcal in the morning. Tell me how your body feels now."
                            else "Share how your body feels right now (e.g. heavy legs, back stiffness, low energy) for safe custom exercises.",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = RealGuideTextGray
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = prompt?.question ?: "Any pain, heaviness, or tiredness right now?",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = RealBlueAction
                    )

                    // Quick reply chips
                    val chips = prompt?.quickChips?.takeIf { it.isNotEmpty() }
                        ?: listOf("Feeling heavy & leg pain", "Stiff lower back", "Tired / low energy", "Feeling great!")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        chips.forEach { chip ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color(0xFFEEF4FF),
                                modifier = Modifier.clickable(enabled = !coachLoading) {
                                    feelingInput = chip
                                    onSendCoachCheckin(chip, inferPainAreas(chip))
                                }
                            ) {
                                Text(
                                    text = chip,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RealBlueAction,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = feelingInput,
                        onValueChange = { feelingInput = it },
                        placeholder = { Text("Type how you feel (e.g. heavy legs, knee pain)...", fontSize = 13.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        maxLines = 2
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (feelingInput.isNotBlank()) {
                                onSendCoachCheckin(feelingInput.trim(), inferPainAreas(feelingInput))
                            }
                        },
                        enabled = !coachLoading && feelingInput.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                        shape = RoundedCornerShape(23.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                    ) {
                        if (coachLoading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.aiThinking, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(s.askAiButton, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                    // Live Groq AI response for this user
                    if (activeCheckin != null) {
                        Spacer(Modifier.height(16.dp))
                        HorizontalDivider(color = RealDivider)
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "For: \"${activeCheckin.feelingText}\"",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = RealGuideTextGray
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            activeCheckin.summary,
                            fontSize = 13.5.sp,
                            lineHeight = 19.sp,
                            color = RealGuideTextBlack
                        )
                        if (!activeCheckin.safetyNote.isNullOrBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFFFF4E5),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF5D19C)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Safety note: ${activeCheckin.safetyNote}",
                                    fontSize = 12.sp,
                                    lineHeight = 17.sp,
                                    color = Color(0xFF7A4B00),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                        if (activeCheckin.reliefTips.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            activeCheckin.reliefTips.forEach { tip ->
                                Text(
                                    "• $tip",
                                    fontSize = 12.5.sp,
                                    lineHeight = 18.sp,
                                    color = RealGuideTextBlack,
                                    modifier = Modifier.padding(vertical = 2.dp)
                                )
                            }
                        }
                        if (activeCheckin.recommendedExercises.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                s.reliefExercisesTitle,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = RealGuideTextBlack
                            )
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(activeCheckin.recommendedExercises) { ex ->
                                    val anim = runCatching { ExerciseAnimType.valueOf(ex.animType) }
                                        .getOrDefault(ExerciseAnimType.STRETCH_FLOOR)
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFFF6F8FC),
                                        modifier = Modifier.width(136.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            ExerciseFigureAnimation(
                                                animType = anim,
                                                animate = false,
                                                gifUrl = ex.gifUrl,
                                                modifier = Modifier.size(66.dp)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                ex.name,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = RealGuideTextBlack,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                ex.primaryMuscle,
                                                fontSize = 10.sp,
                                                color = RealGuideTextGray,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (activeCheckin.recommendedWorkouts.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                s.safeWorkoutsTitle,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp,
                                color = RealGuideTextBlack
                            )
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                activeCheckin.recommendedWorkouts.forEach { w ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFFEEF4FF),
                                        modifier = Modifier.fillMaxWidth().clickable { onOpenWorkout(w.id) }
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(w.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = RealGuideTextBlack)
                                                Text("${w.durationMin} min · ${w.exerciseCount} exercises", fontSize = 11.5.sp, color = RealGuideTextGray)
                                            }
                                            Text(s.startNow, fontWeight = FontWeight.ExtraBold, fontSize = 12.5.sp, color = RealBlueAction)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // History Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.historyTitle, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = RealGuideTextBlack)
                Text(
                    s.allRecords,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RealBlueAction,
                    modifier = Modifier.clickable(onClick = onOpenHistory).padding(vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 0.5.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        val letters = listOf("S", "M", "T", "W", "T", "F", "S")
                        for (i in 0..6) {
                            val d = weekStart.plusDays(i.toLong())
                            val isToday = d == today
                            val isSelected = d == selectedWeekDate
                            val isDone = completedDates.contains(d.toString())
                            val isFuture = d.isAfter(today)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedWeekDate = d }
                                    .padding(horizontal = 2.dp, vertical = 2.dp)
                            ) {
                                Text(letters[i], fontSize = 12.sp, color = if (isSelected) RealBlueAction else RealGuideTextGray, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isDone && isSelected -> RealBlueAction
                                                isSelected -> Color(0xFF0D0722)
                                                isDone -> Color(0xFF3E8BFF)
                                                else -> Color.Transparent
                                            }
                                        )
                                        .then(
                                            if (isToday && !isSelected) Modifier.border(1.8.dp, Color(0xFF9AC0FF), CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${d.dayOfMonth}",
                                        fontSize = 14.sp,
                                        fontWeight = if (isSelected || isToday || isDone) FontWeight.Bold else FontWeight.SemiBold,
                                        color = when {
                                            isSelected || isDone -> Color.White
                                            isToday -> RealBlueAction
                                            isFuture -> RealTextMuted
                                            else -> RealGuideTextBlack
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Selected day live preview strip (tap to open full History on that exact date!)
                    val selStr = selectedWeekDate.toString()
                    val selSessions = localState.sessions.filter { it.localDate == selStr }
                    val selKcal = selSessions.sumOf { it.caloriesKcal }
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF6F8FC),
                        modifier = Modifier.fillMaxWidth().clickable { onOpenHistoryDate(selStr) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${selectedWeekDate.format(java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d"))} · ${selSessions.size} ${s.metricWorkout} · ${selKcal.toInt()} ${s.metricKcal}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RealGuideTextBlack
                            )
                            Text("→", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = RealBlueAction)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    HorizontalDivider(color = RealDivider)
                    Spacer(Modifier.height(14.dp))

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text(s.dayStreak, fontSize = 13.sp, color = RealGuideTextGray)
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = RealFlame, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("$currentStreak", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = RealGuideTextBlack)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(s.personalBest, fontSize = 13.sp, color = RealGuideTextGray)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "$bestStreak ${if (bestStreak == 1) "day" else "days"}",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = RealGuideTextBlack
                            )
                        }
                    }
                }
            }
        }

        // Weight Section (Fixed realistic Y-axis!)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.weightTitle, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = RealGuideTextBlack)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RealBlueAction,
                    modifier = Modifier.clickable { showWeightDialog = true }
                ) {
                    Text(
                        s.logBtn,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 0.5.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column {
                            Text(s.currentLabel, fontSize = 13.sp, color = RealGuideTextGray)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = currentDisplay?.let { String.format("%.1f %s", it, unitLabel) } ?: "--",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 22.sp,
                                color = RealGuideTextBlack
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Row {
                                Text("${s.heaviestLabel}  ", fontSize = 13.sp, color = RealGuideTextGray)
                                Text(heaviest?.let { String.format("%.1f", it) } ?: "--", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RealGuideTextBlack)
                            }
                            Spacer(Modifier.height(4.dp))
                            Row {
                                Text("${s.lightestLabel}  ", fontSize = 13.sp, color = RealGuideTextGray)
                                Text(lightest?.let { String.format("%.1f", it) } ?: "--", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RealGuideTextBlack)
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                    WeightLineChart(
                        logs = localState.weightLogs,
                        unitLabel = unitLabel,
                        convert = convertWeight,
                        fallbackWeightKg = localState.currentWeightKg
                    )
                }
            }
        }

        // BMI Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(s.bmiTitle, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = RealGuideTextBlack)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = RealBlueAction,
                    modifier = Modifier.clickable { showBmiDialog = true }
                ) {
                    Text(
                        s.editBtn,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 9.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 0.5.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        text = bmi?.let { String.format("%.1f", it) } ?: "--",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 24.sp,
                        color = RealGuideTextBlack
                    )
                    Spacer(Modifier.height(14.dp))
                    BmiScaleBar(bmi = bmi)
                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(color = RealDivider)
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(s.heightLabel, fontSize = 15.sp, color = RealGuideTextGray)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { showBmiDialog = true }
                        ) {
                            Text(
                                text = "${localState.heightCm.toInt()} cm  ",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = RealGuideTextBlack
                            )
                            Text(
                                s.editBtn,
                                fontSize = 14.sp,
                                color = RealGuideTextGray,
                                textDecoration = TextDecoration.Underline
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Default.Edit, contentDescription = "Edit Height", tint = RealTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
        }
    }

    if (showWeightDialog) {
        var input by remember { mutableStateOf(localState.currentWeightKg?.let { String.format("%.1f", it) } ?: "70") }
        AlertDialog(
            onDismissRequest = { showWeightDialog = false },
            containerColor = Color.White,
            title = { Text("Log Weight", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Weight ($unitLabel)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val v = input.toDoubleOrNull()
                        if (v != null && v > 20.0) {
                            val kg = if (isImperial) v / 2.20462 else v
                            onLogWeight(kg)
                        }
                        showWeightDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showWeightDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBmiDialog) {
        var hIn by remember { mutableStateOf(localState.heightCm.toInt().toString()) }
        var wIn by remember { mutableStateOf(localState.currentWeightKg?.let { String.format("%.1f", it) } ?: "70") }
        AlertDialog(
            onDismissRequest = { showBmiDialog = false },
            containerColor = Color.White,
            title = { Text("Edit Body Metrics", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = hIn,
                        onValueChange = { hIn = it },
                        label = { Text("Height (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = wIn,
                        onValueChange = { wIn = it },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val h = hIn.toDoubleOrNull() ?: localState.heightCm
                        val w = wIn.toDoubleOrNull()
                        onUpdateBodyMetrics(h, w)
                        showBmiDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showBmiDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun inferPainAreas(text: String): List<String> {
    val t = text.lowercase()
    val out = mutableListOf<String>()
    if (t.contains("leg") || t.contains("calf") || t.contains("thigh") || t.contains("heavy")) out.add("Leg")
    if (t.contains("knee")) out.add("Knee")
    if (t.contains("back") || t.contains("waist")) out.add("Lower back")
    if (t.contains("shoulder") || t.contains("neck")) out.add("Shoulder")
    if (t.contains("wrist")) out.add("Wrist")
    if (t.contains("ankle")) out.add("Ankle")
    return out
}

@Composable
private fun DaySlotCard(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    kcal: Int,
    mins: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF6F8FC),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 11.sp, color = RealGuideTextGray, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text("$kcal kcal", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = RealGuideTextBlack)
            Text("${mins}m", fontSize = 10.5.sp, color = RealTextMuted)
        }
    }
}

@Composable
private fun ReportTopMetric(icon: ImageVector, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = RealGuideTextBlack, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(10.dp))
        Text(value, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = RealGuideTextBlack)
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 13.sp, color = RealGuideTextGray)
    }
}

/**
 * Real-time Settings Tab with User Profile Photo Upload, Edit Details (Name, Email,
 * Phone, Address, Health Notes), live TTS Voice Test, Feedback/Rating backend sync,
 * and every Settings control persisted to MySQL.
 */
@Composable
fun MeSettingsScreen(
    localState: AppLocalState,
    entitlement: EntitlementDto = EntitlementDto(),
    billingStatus: BillingStatusResponse? = null,
    smartSlots: List<SmartReminderSlotDto> = emptyList(),
    onSaveSmartSlots: (List<SmartReminderSlotDto>) -> Unit = {},
    onUpgradePro: (String) -> Unit = {},
    onCancelPro: () -> Unit = {},
    onSandboxMode: (String) -> Unit = {},
    profileBusy: Boolean = false,
    onUpdateProfile: (
        name: String,
        email: String,
        phone: String,
        address: String,
        bio: String,
        healthNotes: String,
        onDone: (Boolean, String?) -> Unit
    ) -> Unit = { _, _, _, _, _, _, cb -> cb(true, null) },
    onUploadAvatar: (Uri, onDone: (Boolean, String?) -> Unit) -> Unit = { _, cb -> cb(true, null) },
    onSubmitFeedback: (rating: String?, message: String) -> Unit = { _, _ -> },
    onUpdateSettings: (
        restSec: Int?,
        countdownSec: Int?,
        ttsEnabled: Boolean?,
        sfxEnabled: Boolean?,
        halfwayCue: Boolean?,
        unitSystem: String?,
        languageLabel: String?,
        healthConnect: Boolean?
    ) -> Unit,
    onUpdateWeeklyGoal: (Int) -> Unit,
    onResetProgress: () -> Unit,
    onSyncNow: () -> Unit,
    onRestartOnboarding: (() -> Unit)? = null
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    var showProfileDlg by remember { mutableStateOf(false) }
    var showWorkoutDlg by remember { mutableStateOf(false) }
    var showGeneralDlg by remember { mutableStateOf(false) }
    var showTtsDlg by remember { mutableStateOf(false) }
    var showLangDlg by remember { mutableStateOf(false) }
    var showSuggestSheet by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }
    var showRateDlg by remember { mutableStateOf(false) }
    var showHealthSoonDlg by remember { mutableStateOf(false) }
    var showCameraSoonDlg by remember { mutableStateOf(false) }
    var showAlertsDlg by remember { mutableStateOf(false) }
    var showSubDlg by remember { mutableStateOf(false) }
    var profileMsg by remember { mutableStateOf<String?>(null) }

    // Live Android Photo Picker for profile avatar upload
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onUploadAvatar(uri) { ok, err ->
                profileMsg = if (ok) "Profile photo uploaded!" else (err ?: "Upload failed")
            }
        }
    }

    // Lazily initialize TTS ONLY when the Voice Options dialog is opened (avoids lag entering Settings)
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }
    var ttsStatusNote by remember { mutableStateOf("") }
    DisposableEffect(showTtsDlg) {
        if (!showTtsDlg) {
            return@DisposableEffect onDispose {}
        }
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsReady = true
                instance?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            } else {
                ttsReady = false
                ttsStatusNote = "TTS init failed (status=$status)"
            }
        }
        ttsEngine = instance
        onDispose {
            instance?.shutdown()
            ttsEngine = null
            ttsReady = false
        }
    }
    LaunchedEffect(ttsReady, s.code) {
        if (ttsReady) {
            val avail = ttsEngine?.isLanguageAvailable(s.ttsLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (avail >= TextToSpeech.LANG_AVAILABLE) {
                ttsEngine?.language = s.ttsLocale
                ttsStatusNote = ""
            } else {
                ttsEngine?.language = Locale.US
                ttsStatusNote = "Using English voice (${localState.languageLabel} voice pack not installed)"
            }
        }
    }

    var avatarLoadFailed by remember(localState.avatarUrl) { mutableStateOf(false) }
    val fullAvatarUrl = remember(localState.avatarUrl) {
        localState.avatarUrl?.let { raw ->
            when {
                raw.startsWith("data:image/") -> raw
                raw.contains("/api/v1/avatars/") -> {
                    val path = raw.substring(raw.indexOf("/api/v1/avatars/"))
                    "${BuildConfig.MEDIA_BASE_URL}$path"
                }
                raw.contains("/uploads/") -> {
                    val path = raw.substring(raw.indexOf("/uploads/"))
                    "${BuildConfig.MEDIA_BASE_URL}$path"
                }
                raw.startsWith("http") -> raw
                else -> "${BuildConfig.MEDIA_BASE_URL}$raw"
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RealGuideBg),
        contentPadding = PaddingValues(bottom = 28.dp)
    ) {
        item {
            Text(
                text = s.settingsTitle,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 21.sp,
                color = RealGuideTextBlack,
                modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 20.dp, vertical = 18.dp)
            )
        }

        // Real-time User Profile Card with Photo Upload + Email/Phone/Address
        item {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                shadowElevation = 1.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clickable {
                                    photoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                        ) {
                            if (fullAvatarUrl != null && !avatarLoadFailed) {
                                AsyncImage(
                                    model = fullAvatarUrl,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    onError = { avatarLoadFailed = true },
                                    modifier = Modifier.fillMaxSize().clip(CircleShape).border(2.dp, Color(0xFFD6E4FF), CircleShape)
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(Color(0xFF0D72FF), Color(0xFF0045F5)))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = localState.userName.take(1).uppercase().ifBlank { "A" },
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 26.sp,
                                        color = Color.White
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(RealBlueAction)
                                    .border(2.dp, Color.White, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                if (profileBusy) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 1.5.dp, modifier = Modifier.size(12.dp))
                                } else {
                                    Icon(Icons.Default.CameraAlt, contentDescription = "Upload photo", tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = localState.userName.ifBlank { "Athlete" },
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 18.sp,
                                    color = RealGuideTextBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(6.dp))
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (entitlement.isPro) Color(0xFFFFF3CD) else Color(0xFFEEF4FF)
                                ) {
                                    Text(
                                        text = when (entitlement.accessState) {
                                            "PRO" -> "PRO"
                                            "TRIAL" -> formatRemainingShort(entitlement.minutesRemaining)
                                            else -> "EXPIRED"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = if (entitlement.isPro) Color(0xFF9C6908) else if (entitlement.accessState == "EXPIRED") Color(0xFFC62828) else RealBlueAction,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            if (localState.userEmail.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Mail, contentDescription = null, tint = RealGuideTextGray, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(localState.userEmail, fontSize = 12.sp, color = RealGuideTextGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (localState.userPhone.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Phone, contentDescription = null, tint = RealGuideTextGray, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(localState.userPhone, fontSize = 12.sp, color = RealGuideTextGray)
                                }
                            }
                            if (localState.userAddress.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = RealGuideTextGray, modifier = Modifier.size(13.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(localState.userAddress, fontSize = 12.sp, color = RealGuideTextGray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFFEEF4FF),
                            modifier = Modifier.clickable { showProfileDlg = true }
                        ) {
                            Text(
                                "Edit",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = RealBlueAction,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                    if (!profileMsg.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(profileMsg!!, fontSize = 12.sp, color = RealBlueAction, fontWeight = FontWeight.SemiBold)
                    }
                    if (localState.healthNotes.isNotBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFF6F8FC), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                "AI Health Notes: ${localState.healthNotes}",
                                fontSize = 11.5.sp,
                                color = RealGuideTextGray,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Group 1
        item {
            Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                ColorfulSettingRow(
                    Color(0xFFF59E0B),
                    Icons.Default.WorkspacePremium,
                    "Subscription & Trial",
                    if (entitlement.isPro) "PRO ACTIVE · ${formatRemainingShort(entitlement.minutesRemaining)}"
                    else "${entitlement.accessState} · ${formatRemainingShort(entitlement.minutesRemaining)}",
                    onClick = { showSubDlg = true }
                )
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                val activeSlotSummary = smartSlots.filter { it.enabled }.joinToString(" · ") { it.timeHhmm }.ifBlank { "Off" }
                ColorfulSettingRow(
                    Color(0xFF0EA5E9),
                    Icons.Default.Schedule,
                    "Workout Alerts",
                    if (entitlement.isPro) "$activeSlotSummary (Unlimited)" else "$activeSlotSummary (1/day Free)",
                    onClick = { showAlertsDlg = true }
                )
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                ColorfulSettingRow(SettingGreen, Icons.Default.WaterDrop, s.workoutSettings, "${localState.restSec}s · ${localState.countdownSec}s", onClick = { showWorkoutDlg = true })
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                ColorfulSettingRow(SettingBlue, Icons.Default.Settings, s.generalSettings, "${localState.unitSystem} · ${localState.weeklyGoalDays}d/wk", onClick = { showGeneralDlg = true })
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                ColorfulSettingRow(SettingOrange, Icons.Default.Mic, s.voiceOptions, if (localState.ttsEnabled) "ON" else "OFF", onClick = { showTtsDlg = true })
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                ColorfulSettingRow(SettingCyan, Icons.Default.ChatBubble, s.suggestFeatures, null, onClick = { showSuggestSheet = true })
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                ColorfulSettingRow(SettingPurple, Icons.Default.Language, s.languageOptions, localState.languageLabel, onClick = { showLangDlg = true })
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showCameraSoonDlg = true }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFEEF2FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Live Camera AI Coach",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = RealGuideTextBlack
                        )
                        Text(
                            "Auto rep count & form guidance",
                            fontSize = 12.sp,
                            color = RealGuideTextGray
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEEF2FF)
                    ) {
                        Text(
                            text = s.comingSoon,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFF4F46E5),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showHealthSoonDlg = true }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFEEF4FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = Color(0xFF2B6EF2), modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(16.dp))
                    Text(s.syncHealthConnect, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = RealGuideTextBlack, modifier = Modifier.weight(1f))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEEF4FF)
                    ) {
                        Text(
                            text = s.comingSoon,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = RealBlueAction,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }

        // Group 2 (Remove Ads removed as requested)
        item {
            Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                ColorfulSettingRow(SettingSlate, Icons.Default.Share, s.shareFriends, null, showChevron = false) {
                    val share = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, "Train at home with V/BUILD Home Workout — AI personalized coaching, no equipment needed!")
                    }
                    context.startActivity(Intent.createChooser(share, s.shareFriends))
                }
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                ColorfulSettingRow(SettingSlate, Icons.Default.Star, s.rateUs, null, showChevron = false) { showRateDlg = true }
                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                ColorfulSettingRow(SettingSlate, Icons.Default.Edit, s.feedback, null, showChevron = false) { showFeedback = true }
                if (onRestartOnboarding != null) {
                    HorizontalDivider(color = RealDivider, modifier = Modifier.padding(horizontal = 20.dp))
                    ColorfulSettingRow(Color(0xFFE53935), Icons.Default.Logout, s.signOut, null, showChevron = true) { onRestartOnboarding() }
                }
            }
        }
    }

    if (showProfileDlg) {
        var name by remember { mutableStateOf(localState.userName) }
        var email by remember { mutableStateOf(localState.userEmail) }
        var phone by remember { mutableStateOf(localState.userPhone) }
        var address by remember { mutableStateOf(localState.userAddress) }
        var bio by remember { mutableStateOf(localState.userBio) }
        var healthNotes by remember { mutableStateOf(localState.healthNotes) }
        var errText by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showProfileDlg = false },
            containerColor = Color.White,
            title = { Text("Edit Profile", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TextButton(
                        enabled = !profileBusy,
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        if (profileBusy) {
                            CircularProgressIndicator(color = RealBlueAction, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        } else {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(if (profileBusy) "Uploading photo..." else "Upload / Change Profile Photo", color = RealBlueAction, fontWeight = FontWeight.Bold)
                    }
                    if (!profileMsg.isNullOrBlank()) {
                        val isErr = profileMsg!!.contains("fail", true) || profileMsg!!.contains("expired", true) || profileMsg!!.contains("error", true) || profileMsg!!.contains("large", true)
                        Text(profileMsg!!, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (isErr) Color(0xFFD93025) else Color(0xFF15803D))
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = email, onValueChange = { email = it }, label = { Text("Email Address") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address / City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Bio / Fitness Goal") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = healthNotes,
                        onValueChange = { healthNotes = it },
                        label = { Text("Health Notes (used by AI Coach)") },
                        placeholder = { Text("e.g. mild knee pain, back stiffness") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (errText != null) {
                        Text(errText!!, fontSize = 12.sp, color = Color(0xFFD93025))
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !profileBusy,
                    onClick = {
                        errText = null
                        onUpdateProfile(name, email, phone, address, bio, healthNotes) { ok, err ->
                            if (ok) {
                                profileMsg = "Profile saved to database!"
                                showProfileDlg = false
                            } else {
                                errText = err
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text(if (profileBusy) "Saving..." else "Save") }
            },
            dismissButton = { TextButton(onClick = { showProfileDlg = false }) { Text("Cancel") } }
        )
    }

    if (showWorkoutDlg) {
        var rest by remember { mutableFloatStateOf(localState.restSec.toFloat()) }
        var cd by remember { mutableFloatStateOf(localState.countdownSec.toFloat()) }
        AlertDialog(
            onDismissRequest = { showWorkoutDlg = false },
            containerColor = Color.White,
            title = { Text("Workout Settings", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Training Rest: ${rest.toInt()} sec", fontWeight = FontWeight.SemiBold)
                    Slider(value = rest, onValueChange = { rest = it }, valueRange = 5f..120f, colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction))
                    Text("Countdown Time: ${cd.toInt()} sec", fontWeight = FontWeight.SemiBold)
                    Slider(value = cd, onValueChange = { cd = it }, valueRange = 5f..30f, colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Sound Effects")
                        Switch(checked = localState.sfxEnabled, onCheckedChange = { onUpdateSettings(null, null, null, it, null, null, null, null) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Halfway Voice Cue")
                        Switch(checked = localState.halfwayCueEnabled, onCheckedChange = { onUpdateSettings(null, null, null, null, it, null, null, null) })
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { onUpdateSettings(rest.toInt(), cd.toInt(), null, null, null, null, null, null); showWorkoutDlg = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showWorkoutDlg = false }) { Text("Cancel") } }
        )
    }

    if (showGeneralDlg) {
        var goalDays by remember { mutableIntStateOf(localState.weeklyGoalDays) }
        AlertDialog(
            onDismissRequest = { showGeneralDlg = false },
            containerColor = Color.White,
            title = { Text("General Settings", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Unit System", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("METRIC", "IMPERIAL").forEach { u ->
                            val sel = localState.unitSystem == u
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (sel) RealBlueAction else Color(0xFFF0F2F6),
                                modifier = Modifier.clickable { onUpdateSettings(null, null, null, null, null, u, null, null) }
                            ) {
                                Text(u, color = if (sel) Color.White else RealGuideTextBlack, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
                            }
                        }
                    }
                    Text("Weekly Goal: $goalDays days", fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = goalDays.toFloat(),
                        onValueChange = { goalDays = it.toInt() },
                        onValueChangeFinished = { onUpdateWeeklyGoal(goalDays) },
                        valueRange = 1f..7f,
                        steps = 5,
                        colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction)
                    )
                    TextButton(onClick = { onSyncNow(); showGeneralDlg = false }) { Text("Sync Backend Data Now", color = RealBlueAction) }
                    TextButton(onClick = { onResetProgress(); showGeneralDlg = false }) { Text("Reset Workout Progress", color = Color(0xFFE33D60)) }
                }
            },
            confirmButton = { Button(onClick = { showGeneralDlg = false }, colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)) { Text("Done") } }
        )
    }

    if (showTtsDlg) {
        var speechRate by remember { mutableFloatStateOf(1.0f) }
        var testMsg by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showTtsDlg = false },
            containerColor = Color.White,
            title = { Text(s.voiceOptions, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(s.coachVoiceGuide)
                        Switch(checked = localState.ttsEnabled, onCheckedChange = { onUpdateSettings(null, null, it, null, null, null, null, null) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(s.halfwayCue)
                        Switch(checked = localState.halfwayCueEnabled, onCheckedChange = { onUpdateSettings(null, null, null, null, it, null, null, null) })
                    }
                    Text("Speech speed: ${String.format("%.1fx", speechRate)}", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    Slider(
                        value = speechRate,
                        onValueChange = { speechRate = it },
                        valueRange = 0.7f..1.5f,
                        colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction)
                    )
                    Text(
                        text = if (ttsReady) {
                            if (ttsStatusNote.isNotBlank()) ttsStatusNote else s.voiceReady
                        } else {
                            s.voiceUnavailable
                        },
                        fontSize = 12.sp,
                        color = if (ttsReady) Color(0xFF16A34A) else Color(0xFFD93025)
                    )
                    Button(
                        onClick = {
                            if (!ttsReady || ttsEngine == null) {
                                testMsg = s.voiceUnavailable
                            } else {
                                ttsEngine?.setSpeechRate(speechRate)
                                val rc = ttsEngine?.speak(
                                    if (ttsStatusNote.isNotBlank()) "Hello! Your voice coach is ready!" else s.voiceSample,
                                    TextToSpeech.QUEUE_FLUSH,
                                    null,
                                    "tts_test_${System.currentTimeMillis()}"
                                )
                                testMsg = if (rc == TextToSpeech.SUCCESS) "Speaking..." else "Speak error ($rc)"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEEF4FF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.VolumeUp, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(s.testVoice, color = RealBlueAction, fontWeight = FontWeight.Bold)
                    }
                    if (testMsg.isNotBlank()) {
                        Text(testMsg, fontSize = 11.5.sp, color = RealGuideTextGray)
                    }
                }
            },
            confirmButton = { Button(onClick = { showTtsDlg = false }, colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)) { Text(s.done) } }
        )
    }

    if (showLangDlg) {
        val langs = listOf("Default", "English", "Hindi", "Spanish", "French", "German")
        AlertDialog(
            onDismissRequest = { showLangDlg = false },
            containerColor = Color.White,
            title = { Text("Language Options", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    langs.forEach { l ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                onUpdateSettings(null, null, null, null, null, null, l, null)
                                showLangDlg = false
                            }.padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(l, fontWeight = if (localState.languageLabel == l) FontWeight.Bold else FontWeight.Normal)
                            if (localState.languageLabel == l) Text("Selected", color = RealBlueAction, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLangDlg = false }) { Text("Close") } }
        )
    }

    if (showSubDlg) {
        ManageSubscriptionDialog(
            entitlement = entitlement,
            billingStatus = billingStatus,
            onDismiss = { showSubDlg = false },
            onUpgrade = onUpgradePro,
            onCancelPro = onCancelPro,
            onSandboxMode = onSandboxMode
        )
    }

    if (showAlertsDlg) {
        SmartWorkoutAlertsDialog(
            initialSlots = smartSlots,
            isPro = entitlement.isPro,
            alertsLimit = entitlement.alertsLimitPerDay,
            onDismiss = { showAlertsDlg = false },
            onSave = onSaveSmartSlots
        )
    }

    if (showCameraSoonDlg) {
        AlertDialog(
            onDismissRequest = { showCameraSoonDlg = false },
            containerColor = Color.White,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFEEF2FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = Color(0xFF4F46E5), modifier = Modifier.size(26.dp))
                }
            },
            title = {
                Text(
                    "Live Camera AI Coach — Launching Soon",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Train smarter with real-time, hands-free AI coaching right from your front camera.",
                        fontSize = 13.5.sp,
                        color = RealGuideTextBlack
                    )
                    Text(
                        "• Live posture tracking & skeleton overlay\n" +
                            "• Automatic rep counting for squats, jumping jacks & more\n" +
                            "• Smart pause detection — if you stop, AI checks in to resume, switch to relief stretches, or rest\n" +
                            "• 100% private: camera processing stays on your device and video never leaves your phone",
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = RealGuideTextGray
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showCameraSoonDlg = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Got It") }
            }
        )
    }

    if (showHealthSoonDlg) {
        AlertDialog(
            onDismissRequest = { showHealthSoonDlg = false },
            containerColor = Color.White,
            title = { Text(s.syncHealthConnect, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = { Text(s.healthConnectSoonMsg, fontSize = 14.sp, color = RealGuideTextGray) },
            confirmButton = {
                Button(
                    onClick = { showHealthSoonDlg = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text(s.done) }
            }
        )
    }

    if (showRateDlg) {
        var stars by remember { mutableIntStateOf(5) }
        AlertDialog(
            onDismissRequest = { showRateDlg = false },
            containerColor = Color.White,
            title = { Text("Enjoying V/BUILD?", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (1..5).forEach { s ->
                        Icon(
                            Icons.Default.Star,
                            contentDescription = "Star $s",
                            tint = if (s <= stars) Color(0xFFFFB300) else Color(0xFFDDE1E8),
                            modifier = Modifier.size(34.dp).clickable { stars = s }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitFeedback(null, "User rated app $stars/5 stars")
                        showRateDlg = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Submit Rating") }
            },
            dismissButton = { TextButton(onClick = { showRateDlg = false }) { Text("Close") } }
        )
    }

    if (showSuggestSheet) {
        FeedbackBottomSheet(
            title = "Suggest Other Features",
            onDismiss = { showSuggestSheet = false },
            onSubmit = { msg -> onSubmitFeedback(null, "[FEATURE_SUGGESTION] $msg") }
        )
    }
    if (showFeedback) {
        FeedbackBottomSheet(
            title = s.feedback,
            onDismiss = { showFeedback = false },
            onSubmit = { msg -> onSubmitFeedback(null, msg) }
        )
    }
}

@Composable
private fun ColorfulSettingRow(
    badgeColor: Color,
    icon: ImageVector,
    title: String,
    subtitle: String?,
    showChevron: Boolean = true,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(badgeColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, color = RealGuideTextBlack)
            if (!subtitle.isNullOrBlank()) {
                Text(subtitle, fontSize = 12.sp, color = RealGuideTextGray)
            }
        }
        if (showChevron) {
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color(0xFFB5BAC4), modifier = Modifier.size(22.dp))
        }
    }
}
