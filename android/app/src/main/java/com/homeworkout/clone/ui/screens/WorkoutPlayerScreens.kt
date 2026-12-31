package com.homeworkout.clone.ui.screens

import android.content.Intent
import android.os.SystemClock
import android.provider.MediaStore
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.ThumbDown
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.homeworkout.clone.core.coach.CoachAudioManager
import com.homeworkout.clone.core.coach.TtsCueBuilder
import com.homeworkout.clone.core.coach.WorkoutMusicPlayer
import com.homeworkout.clone.core.timer.ExerciseExecutionRecord
import com.homeworkout.clone.core.timer.WorkoutExerciseItem
import com.homeworkout.clone.core.timer.WorkoutPlayerEngine
import com.homeworkout.clone.core.timer.WorkoutSnapshot
import com.homeworkout.clone.core.timer.WorkoutState
import com.homeworkout.clone.data.catalog.CatalogExercise
import com.homeworkout.clone.data.catalog.ExerciseAnimType
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.data.local.PausedWorkoutProgress
import com.homeworkout.clone.data.remote.SessionExercisePayload
import com.homeworkout.clone.data.remote.WorkoutDto
import com.homeworkout.clone.data.remote.WorkoutExerciseRefDto
import com.homeworkout.clone.ui.components.DualMuscleActionCard
import com.homeworkout.clone.ui.components.ExerciseFigureAnimation
import com.homeworkout.clone.ui.components.FeedbackBottomSheet
import com.homeworkout.clone.ui.components.MuscleAnatomyDiagram
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealBlueEnd
import com.homeworkout.clone.ui.theme.RealBlueStart
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import kotlinx.coroutines.delay
import java.time.Instant

// Signature bright cyan-left to royal-blue-right Start button gradient matching PDF p.28 & p.40
private val StartButtonGradient = listOf(Color(0xFF00C2FF), Color(0xFF0055FF))

/**
 * Workout Preview Screen matching PDF pages 28 (normal) and 42 (Restart / Continue X% + Feedback Sheet).
 */
@Composable
fun WorkoutPreviewScreen(
    workout: WorkoutDto,
    pausedProgress: PausedWorkoutProgress?,
    defaultRestSec: Int = 25,
    defaultCountdownSec: Int = 15,
    ttsEnabled: Boolean = true,
    sfxEnabled: Boolean = true,
    adaptiveOffsetSec: Int = 0,
    showFeedbackSheet: Boolean = false,
    onDismissFeedbackSheet: () -> Unit = {},
    onSubmitFeedback: (rating: String?, note: String?) -> Unit = { _, _ -> },
    onUpdateSettings: (restSec: Int, countdownSec: Int, tts: Boolean, sfx: Boolean) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit,
    onStart: (startIndex: Int) -> Unit,
    onRestart: () -> Unit,
    onUpdateExercises: (List<WorkoutExerciseRefDto>) -> Unit
) {
    val exercises = workout.exercises.orEmpty()
    val imgKey = LocalCatalog.workoutsById[workout.id]?.imageKey ?: workout.coverImageUrl ?: "thumb_abs"
    var menuOpen by remember { mutableStateOf(false) }
    var inspectRef by remember { mutableStateOf<Pair<CatalogExercise, String>?>(null) }
    var swapIndex by remember { mutableStateOf<Int?>(null) }
    var editMode by remember { mutableStateOf(false) }
    var showSettingsDlg by remember { mutableStateOf(false) }
    var showCustomFeedbackSheet by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // Top hero image (p.28)
        Box(modifier = Modifier.fillMaxWidth().height(256.dp)) {
            WorkoutArtwork(imageKey = imgKey, contentDescription = workout.title, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.35f),
                        0.45f to Color.Transparent,
                        1.0f to Color.Black.copy(alpha = 0.14f)
                    )
                )
            )
            IconButton(
                onClick = onBack,
                modifier = Modifier.padding(14.dp).size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.36f)).align(Alignment.TopStart)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Box(modifier = Modifier.padding(14.dp).align(Alignment.TopEnd)) {
                IconButton(
                    onClick = { menuOpen = true },
                    modifier = Modifier.size(38.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.36f))
                ) {
                    Icon(Icons.Default.MoreVert, contentDescription = "More", tint = Color.White)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(text = { Text("Workout Settings") }, onClick = { showSettingsDlg = true; menuOpen = false })
                    DropdownMenuItem(text = { Text("Edit Exercises") }, onClick = { editMode = !editMode; menuOpen = false })
                    DropdownMenuItem(text = { Text("Restart Progress") }, onClick = { onRestart(); menuOpen = false })
                }
            }
        }

        // Overlapping rounded white sheet (p.28)
        Surface(
            modifier = Modifier.fillMaxSize().padding(top = 224.dp),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            color = Color.White
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            workout.title,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 23.sp,
                            color = RealGuideTextBlack,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { showSettingsDlg = true }) {
                            Icon(Icons.Default.Tune, contentDescription = "Workout settings", tint = RealGuideTextBlack)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = RealGuideTextGray, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${workout.estimatedDurationSec / 60} mins", fontSize = 14.sp, color = RealGuideTextGray)
                        Spacer(Modifier.width(18.dp))
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = RealGuideTextGray, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("${exercises.size} Exercises", fontSize = 14.sp, color = RealGuideTextGray)
                        if (adaptiveOffsetSec != 0) {
                            Spacer(Modifier.width(10.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFEAF2FF)) {
                                Text(
                                    if (adaptiveOffsetSec > 0) "+${adaptiveOffsetSec}s rest" else "${adaptiveOffsetSec}s rest",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RealBlueAction,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Normal Start vs Resume Restart / Continue X% completed (p.28 vs p.42)
                    if (pausedProgress != null && pausedProgress.percentComplete > 0) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(Color(0xFF141820))
                                    .clickable {
                                        onRestart()
                                        onStart(0)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Restart", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(Brush.horizontalGradient(listOf(RealBlueStart, RealBlueEnd)))
                                    .clickable { onStart(pausedProgress.exerciseIndex) },
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Continue", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color.White)
                                    Text("${pausedProgress.percentComplete}% completed", fontSize = 11.sp, color = Color.White.copy(alpha = 0.88f))
                                }
                            }
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .clip(RoundedCornerShape(27.dp))
                                .background(Brush.horizontalGradient(StartButtonGradient))
                                .clickable { onStart(0) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Start", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                        }
                    }

                    Spacer(Modifier.height(22.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Exercises", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = RealGuideTextBlack)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { editMode = !editMode }.padding(vertical = 4.dp)
                        ) {
                            Text(if (editMode) "Done" else "Edit", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RealBlueAction)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    itemsIndexed(exercises) { idx, ref ->
                        val catEx = LocalCatalog.exercisesById[ref.exerciseId]
                            ?: LocalCatalog.exercisesBySlug[ref.exercise?.slug]
                            ?: LocalCatalog.exercises.first()
                        val displayName = ref.exercise?.name?.lowercase()?.split(" ")?.joinToString(" ") { w ->
                            w.replaceFirstChar { it.uppercase() }
                        } ?: catEx.name
                        val durText = if (ref.mode == "TIME") LocalCatalog.formatDuration(ref.targetValue) else "x${ref.targetValue}"

                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { inspectRef = catEx to durText }
                                    .padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (editMode) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(
                                            enabled = idx > 0,
                                            onClick = {
                                                val m = exercises.toMutableList()
                                                val tmp = m[idx - 1]; m[idx - 1] = m[idx]; m[idx] = tmp
                                                onUpdateExercises(m)
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowUpward, contentDescription = "Move Up", tint = if (idx > 0) RealBlueAction else Color(0xFFD5D9E0), modifier = Modifier.size(16.dp))
                                        }
                                        IconButton(
                                            enabled = idx < exercises.lastIndex,
                                            onClick = {
                                                val m = exercises.toMutableList()
                                                val tmp = m[idx + 1]; m[idx + 1] = m[idx]; m[idx] = tmp
                                                onUpdateExercises(m)
                                            },
                                            modifier = Modifier.size(26.dp)
                                        ) {
                                            Icon(Icons.Default.ArrowDownward, contentDescription = "Move Down", tint = if (idx < exercises.lastIndex) RealBlueAction else Color(0xFFD5D9E0), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                } else {
                                    Icon(Icons.Default.DragHandle, contentDescription = null, tint = Color(0xFFC8CCD4), modifier = Modifier.size(24.dp))
                                }

                                Spacer(Modifier.width(12.dp))
                                Box(modifier = Modifier.size(72.dp).background(Color.White), contentAlignment = Alignment.Center) {
                                    ExerciseFigureAnimation(animType = catEx.animType, animate = false, gifUrl = catEx.gifUrl, modifier = Modifier.size(68.dp))
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(displayName, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack)
                                    Spacer(Modifier.height(4.dp))
                                    Text(durText, fontSize = 13.sp, color = RealGuideTextGray)
                                }
                                if (editMode && exercises.size > 1) {
                                    IconButton(onClick = { onUpdateExercises(exercises.filterIndexed { i, _ -> i != idx }) }) {
                                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color(0xFFE33D60))
                                    }
                                } else {
                                    IconButton(onClick = { swapIndex = idx }) {
                                        Icon(Icons.Default.SwapHoriz, contentDescription = "Swap", tint = RealGuideTextGray)
                                    }
                                }
                            }
                            HorizontalDivider(color = RealDivider, modifier = Modifier.padding(start = 104.dp))
                        }
                    }
                }
            }
        }

        // Page 42 Feedback Modal rendered cleanly OVER the dimmed Preview screen!
        if (showFeedbackSheet) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.48f))
                    .clickable(onClick = onDismissFeedbackSheet),
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = Color.White
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0xFFEAF0FF),
                                    0.38f to Color.White,
                                    1.0f to Color.White
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(0.9f)) {
                                WorkoutArtwork(
                                    imageKey = "hero_full_body",
                                    contentDescription = "Coach",
                                    modifier = Modifier.size(86.dp).clip(RoundedCornerShape(16.dp))
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        "How do you feel about today's workout?",
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp,
                                        lineHeight = 23.sp,
                                        color = RealGuideTextBlack
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "We'll adjust the workout based on your feedback",
                                        fontSize = 13.sp,
                                        lineHeight = 17.sp,
                                        color = RealGuideTextGray
                                    )
                                }
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFD5D9E0))
                                    .clickable(onClick = onDismissFeedbackSheet)
                                    .align(Alignment.TopEnd),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        listOf(
                            Triple("TOO_HARD", "🥵", "Too hard"),
                            Triple("TOO_EASY", "😎", "Too easy"),
                            Triple("JUST_RIGHT", "😊", "Just right")
                        ).forEach { (code, emoji, label) ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .clickable { onSubmitFeedback(code, null) },
                                color = Color(0xFFF3F5FA),
                                shape = RoundedCornerShape(27.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Text(emoji, fontSize = 22.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(label, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealGuideTextBlack)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = RealGuideTextGray)) { append("Other feedback? ") }
                                withStyle(SpanStyle(color = RealBlueAction, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)) { append("Tell us!") }
                            },
                            fontSize = 14.sp,
                            modifier = Modifier.clickable { showCustomFeedbackSheet = true }.padding(6.dp)
                        )
                    }
                }
            }
        }
    }

    // Exercise Info Sheet (p.35-38)
    inspectRef?.let { (ex, durLabel) ->
        ExerciseInfoSheet(exercise = ex, durationLabel = durLabel, onDismiss = { inspectRef = null })
    }

    // Smart Swap Picker Sheet (p.28 ⇄ icon)
    swapIndex?.let { idx ->
        val currentRef = exercises.getOrNull(idx)
        val currentCat = LocalCatalog.exercisesById[currentRef?.exerciseId] ?: LocalCatalog.exercises.first()
        SwapExerciseSheet(
            current = currentCat,
            onPick = { replacement ->
                val updated = exercises.toMutableList()
                updated[idx] = currentRef!!.copy(
                    exerciseId = replacement.id,
                    mode = replacement.defaultMode,
                    targetValue = replacement.defaultValue,
                    exercise = LocalCatalog.toExerciseDto(replacement)
                )
                onUpdateExercises(updated)
                swapIndex = null
            },
            onDismiss = { swapIndex = null }
        )
    }

    // Workout Settings Dialog (p.28 tune icon)
    if (showSettingsDlg) {
        var r by remember { mutableFloatStateOf(defaultRestSec.toFloat()) }
        var cd by remember { mutableFloatStateOf(defaultCountdownSec.toFloat()) }
        var tts by remember { mutableStateOf(ttsEnabled) }
        var sfx by remember { mutableStateOf(sfxEnabled) }
        AlertDialog(
            onDismissRequest = { showSettingsDlg = false },
            containerColor = Color.White,
            title = { Text("Workout Settings", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Rest Time: ${r.toInt()} sec", fontWeight = FontWeight.SemiBold)
                    Slider(value = r, onValueChange = { r = it }, valueRange = 5f..120f, colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction))
                    Text("Ready Countdown: ${cd.toInt()} sec", fontWeight = FontWeight.SemiBold)
                    Slider(value = cd, onValueChange = { cd = it }, valueRange = 5f..30f, colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Coach Voice (TTS)")
                        Switch(checked = tts, onCheckedChange = { tts = it }, colors = SwitchDefaults.colors(checkedTrackColor = RealBlueAction))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Countdown Beeps")
                        Switch(checked = sfx, onCheckedChange = { sfx = it }, colors = SwitchDefaults.colors(checkedTrackColor = RealBlueAction))
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSettings(r.toInt(), cd.toInt(), tts, sfx)
                        showSettingsDlg = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showSettingsDlg = false }) { Text("Cancel") } }
        )
    }

    if (showCustomFeedbackSheet) {
        FeedbackBottomSheet(
            title = "Other feedback",
            onDismiss = { showCustomFeedbackSheet = false },
            onSubmit = { msg -> onSubmitFeedback(null, msg) }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwapExerciseSheet(
    current: CatalogExercise,
    onPick: (CatalogExercise) -> Unit,
    onDismiss: () -> Unit
) {
    val alternatives = remember(current.id) { LocalCatalog.replacementsFor(current) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
            Text(
                "Replace ${current.name}",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = RealGuideTextBlack,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
            )
            LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp)) {
                items(alternatives, key = { it.id }) { alt ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onPick(alt) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExerciseFigureAnimation(animType = alt.animType, animate = false, gifUrl = alt.gifUrl, modifier = Modifier.size(60.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(alt.name, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RealGuideTextBlack)
                            Text("${alt.primaryMuscle} · ${if (alt.defaultMode == "TIME") "${alt.defaultValue}s" else "x${alt.defaultValue}"}", fontSize = 12.sp, color = RealGuideTextGray)
                        }
                        Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFEAF2FF)) {
                            Text("SWAP", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = RealBlueAction, modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
                        }
                    }
                    HorizontalDivider(color = RealDivider)
                }
            }
        }
    }
}

/**
 * Full-Featured Active Workout Player matching PDF pages 29–42!
 */
@Composable
fun ActiveWorkoutScreen(
    workout: WorkoutDto,
    startIndex: Int = 0,
    userWeightKg: Double,
    defaultCountdownSec: Int = 15,
    defaultRestSec: Int = 25,
    ttsEnabled: Boolean = true,
    sfxEnabled: Boolean = true,
    musicEnabledInitial: Boolean = true,
    musicVolumeInitial: Float = 0.35f,
    exerciseReactions: Map<Int, String> = emptyMap(),
    onExerciseReaction: (exerciseId: Int, reaction: String?) -> Unit = { _, _ -> },
    onUpdateRestSec: (Int) -> Unit = {},
    onUpdateMusicPrefs: (Boolean, Float) -> Unit = { _, _ -> },
    onSavePaused: (exerciseIndex: Int, total: Int, elapsedSec: Int, quitReason: String?) -> Unit = { _, _, _, _ -> },
    onFinish: (durationSec: Int, startedAtIso: String, records: List<SessionExercisePayload>, rating: String?, kcal: Double) -> Unit,
    onExit: () -> Unit
) {
    val context = LocalContext.current
    val startedAtIso = remember { Instant.now().toString() }
    val coach = remember { CoachAudioManager(context) }
    val musicPlayer = remember { WorkoutMusicPlayer(musicEnabledInitial, musicVolumeInitial) }

    LaunchedEffect(ttsEnabled, sfxEnabled) {
        coach.configure(ttsEnabled, sfxEnabled, 1.0f)
    }

    val engine = remember(workout.id) {
        val items = workout.exercises.orEmpty().mapNotNull { ref ->
            val ex = ref.exercise ?: return@mapNotNull null
            WorkoutExerciseItem(
                ex.id, ex.slug, ex.name,
                if (ref.mode == "TIME") WorkoutExerciseItem.Mode.TIME else WorkoutExerciseItem.Mode.REPS,
                ref.targetValue,
                ref.restAfterSec.takeIf { it > 0 } ?: defaultRestSec,
                ex.metValue, ex.secPerRep, ex.primaryMuscle, ex.animationUrl, ex.isUnilateral
            )
        }
        WorkoutPlayerEngine(items, userWeightKg, defaultCountdownSec, defaultRestSec, SystemClock::elapsedRealtime)
    }

    var snapshot by remember { mutableStateOf<WorkoutSnapshot>(engine.snapshot) }
    var completedRecords by remember { mutableStateOf<List<ExerciseExecutionRecord>>(emptyList()) }
    var activeRestSec by remember { mutableIntStateOf(defaultRestSec) }

    var showInfoSheet by remember { mutableStateOf(false) }
    var infoTargetOverride by remember { mutableStateOf<Pair<CatalogExercise, String>?>(null) }
    var showMusicSheet by remember { mutableStateOf(false) }
    var showPauseOverlay by remember { mutableStateOf(false) }
    var showQuitScreen by remember { mutableStateOf(false) }
    var showRestEditDlg by remember { mutableStateOf(false) }
    var showRepsEditSheet by remember { mutableStateOf(false) }
    var showFeedbackDlg by remember { mutableStateOf(false) }
    var showCustomFeedbackSheet by remember { mutableStateOf(false) }

    var musicEnabled by remember { mutableStateOf(musicEnabledInitial) }
    var musicVolume by remember { mutableFloatStateOf(musicVolumeInitial) }
    var musicPlaying by remember { mutableStateOf(false) }
    var musicRepeat by remember { mutableStateOf(true) }
    var trackIdx by remember { mutableIntStateOf(0) }

    // Short 3-2-1 start prep overlay badge directly over athlete's torso (PDF p.30!)
    var startPrepDigit by remember { mutableIntStateOf(0) }
    var lastStartedIdx by remember { mutableIntStateOf(-1) }

    DisposableEffect(engine) {
        engine.setCueListener(object : WorkoutPlayerEngine.CueListener {
            override fun onStateChanged(s: WorkoutSnapshot) { snapshot = s }
            override fun onCountdownTick(secondsLeft: Int) { coach.playTickBeep(secondsLeft == 1) }
            override fun onHalfwayCue(item: WorkoutExerciseItem) { if (ttsEnabled) coach.speak(TtsCueBuilder.halfwayCue(item)) }
            override fun onExerciseStarted(item: WorkoutExerciseItem) { if (ttsEnabled) coach.speak(TtsCueBuilder.startCue(item)) }
            override fun onRestStarted(nextItem: WorkoutExerciseItem, restSec: Int) {
                if (ttsEnabled) coach.speak(TtsCueBuilder.restCue(nextItem, restSec))
            }
            override fun onWorkoutCompleted(records: List<ExerciseExecutionRecord>, totalDurationSec: Long, totalCalories: Double) {
                completedRecords = records
                if (ttsEnabled) coach.speak(TtsCueBuilder.completionCue(totalCalories))
            }
        })
        engine.startAtIndex(startIndex)
        onDispose {
            musicPlayer.release()
            coach.release()
        }
    }

    // 60fps tick loop for ultra-smooth progress bar inside Pause button (p.31)
    LaunchedEffect(engine) {
        while (snapshot.state != WorkoutState.COMPLETED && snapshot.state != WorkoutState.ABORTED) {
            engine.tick()
            delay(50L)
        }
        if (snapshot.state == WorkoutState.COMPLETED) {
            musicPlayer.pause()
            musicPlaying = false
            showFeedbackDlg = true
        }
    }

    // Trigger 3-2-1 blue overlay on athlete torso when entering a timed exercise (p.30)
    LaunchedEffect(snapshot.state, snapshot.currentIndex) {
        if (snapshot.state == WorkoutState.ACTIVE_TIMED && snapshot.currentIndex != lastStartedIdx) {
            lastStartedIdx = snapshot.currentIndex
            for (d in 3 downTo 1) {
                startPrepDigit = d
                delay(550L)
            }
            startPrepDigit = 0
        } else if (snapshot.state != WorkoutState.ACTIVE_TIMED) {
            startPrepDigit = 0
        }
    }

    val currentItem = snapshot.currentItem
    val currentCatEx = remember(currentItem?.exerciseId) {
        LocalCatalog.exercisesById[currentItem?.exerciseId] ?: LocalCatalog.exercises.first()
    }
    val nextCatEx = remember(snapshot.nextItem?.exerciseId) {
        LocalCatalog.exercisesById[snapshot.nextItem?.exerciseId] ?: currentCatEx
    }
    val currentReaction = currentItem?.let { exerciseReactions[it.exerciseId] }

    val openInfoFor: (CatalogExercise, String, Boolean) -> Unit = { ex, dur, pauseFirst ->
        if (pauseFirst && snapshot.state != WorkoutState.PAUSED) engine.pause()
        infoTargetOverride = ex to dur
        showInfoSheet = true
    }

    // Main Player UI switching cleanly per state
    Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
        when (snapshot.state) {
            // REST SCREEN (PDF pages 32 & 34) with concave blue wave top!
            WorkoutState.REST -> {
                Column(modifier = Modifier.fillMaxSize().background(RealBlueAction)) {
                    // White top area showing animated NEXT exercise + concave curve transition
                    Box(modifier = Modifier.fillMaxWidth().weight(0.47f).background(Color.White)) {
                        ExerciseFigureAnimation(
                            animType = nextCatEx.animType,
                            gifUrl = nextCatEx.gifUrl,
                            modifier = Modifier.size(238.dp).align(Alignment.Center).padding(top = 26.dp, bottom = 14.dp)
                        )
                        // Image 4 top bar: back arrow left + Video / Music / Settings right!
                        IconButton(
                            onClick = { engine.pause(); showPauseOverlay = true },
                            modifier = Modifier.padding(14.dp).size(38.dp).clip(CircleShape).background(Color(0xFFE5E7EB)).align(Alignment.TopStart)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                        }
                        Row(modifier = Modifier.padding(14.dp).align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircleOverlayIcon(Icons.Default.Videocam, onClick = {
                                val d = snapshot.nextItem?.let { if (it.mode == WorkoutExerciseItem.Mode.TIME) "${it.targetValue}s" else "x${it.targetValue}" } ?: "20s"
                                openInfoFor(nextCatEx, d, true)
                            })
                            CircleOverlayIcon(Icons.Default.MusicNote, bg = if (musicPlaying) RealBlueAction else Color(0xFFE2E5EA), onClick = { showMusicSheet = true })
                            CircleOverlayIcon(Icons.Default.Settings, onClick = { showRestEditDlg = true })
                        }
                        // Exact concave upward blue scoop at bottom edge (matching p.32 & p.34!)
                        Canvas(modifier = Modifier.fillMaxWidth().height(34.dp).align(Alignment.BottomCenter)) {
                            val w = size.width
                            val h = size.height
                            val path = Path().apply {
                                moveTo(0f, 0f)
                                quadraticTo(w * 0.04f, h, w * 0.14f, h)
                                lineTo(w * 0.86f, h)
                                quadraticTo(w * 0.96f, h, w, 0f)
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(path, RealBlueAction)
                        }
                    }

                    // Bottom vibrant blue rest panel
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(0.53f).padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "NEXT ${snapshot.currentIndex + 2}/${snapshot.totalExercises}",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White.copy(alpha = 0.88f)
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        val nextDur = snapshot.nextItem?.let {
                                            if (it.mode == WorkoutExerciseItem.Mode.TIME) "${it.targetValue}s" else "x${it.targetValue}"
                                        }.orEmpty()
                                        openInfoFor(nextCatEx, nextDur, true)
                                    }
                                ) {
                                    Text(
                                        snapshot.nextItem?.name?.uppercase().orEmpty(),
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier.size(18.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("?", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = RealBlueAction)
                                    }
                                }
                            }
                            Text(
                                text = snapshot.nextItem?.let {
                                    if (it.mode == WorkoutExerciseItem.Mode.TIME) LocalCatalog.formatDuration(it.targetValue) else "x ${it.targetValue}"
                                }.orEmpty(),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                color = Color.White
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("REST", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                LocalCatalog.formatDuration(snapshot.remainingSecondsCeil),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 54.sp,
                                color = Color.White
                            )
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.clickable { showRestEditDlg = true }
                            ) {
                                Text(
                                    "Edit Rest Time",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp)
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .clickable { engine.previousExercise() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.SkipPrevious, contentDescription = "Previous", tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(Color.White.copy(alpha = 0.24f))
                                    .clickable { engine.addRestSeconds(20) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("+20s", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(Color.White)
                                    .clickable { engine.skipRest() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Skip", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealBlueAction)
                            }
                        }
                    }
                }
            }

            // READY TO GO (PDF page 29)
            WorkoutState.READY_COUNTDOWN -> {
                Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
                    PlayerTopAnimationCanvas(
                        animType = currentCatEx.animType,
                        gifUrl = currentCatEx.gifUrl,
                        showBack = true,
                        prepDigit = 0,
                        reaction = currentReaction,
                        musicActive = musicPlaying,
                        onBack = {
                            engine.pause()
                            showPauseOverlay = true
                        },
                        onInfo = {
                            val d = currentItem?.let { if (it.mode == WorkoutExerciseItem.Mode.TIME) "${it.targetValue}s" else "x${it.targetValue}" } ?: "20s"
                            openInfoFor(currentCatEx, d, true)
                        },
                        onMusic = { showMusicSheet = true },
                        onSettings = { showRestEditDlg = true },
                        onReaction = { reaction ->
                            currentItem?.let {
                                val next = if (currentReaction == reaction) null else reaction
                                onExerciseReaction(it.exerciseId, next)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().weight(0.55f)
                    )

                    Column(
                        modifier = Modifier.fillMaxWidth().weight(0.45f).padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("READY TO GO!", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 27.sp, color = RealBlueAction)
                            Spacer(Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable {
                                    val d = currentItem?.let { if (it.mode == WorkoutExerciseItem.Mode.TIME) "${it.targetValue}s" else "x${it.targetValue}" } ?: "20s"
                                    openInfoFor(currentCatEx, d, true)
                                }
                            ) {
                                Text(currentCatEx.name, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = RealGuideTextBlack)
                                Spacer(Modifier.width(6.dp))
                                Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Info", tint = RealGuideTextGray, modifier = Modifier.size(19.dp))
                            }
                        }

                        // Circular countdown ring with skip chevron (p.29)
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            val progress = snapshot.phaseProgress.coerceIn(0.06f, 1f)
                            Box(modifier = Modifier.size(118.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 9.dp.toPx()
                                    drawArc(Color(0xFFEBECEE), 0f, 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                                    drawArc(RealBlueAction, -90f, progress * 360f, false, style = Stroke(stroke, cap = StrokeCap.Round))
                                }
                                Text(
                                    "${snapshot.remainingSecondsCeil}",
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 38.sp,
                                    color = RealGuideTextBlack
                                )
                            }
                            IconButton(
                                onClick = { engine.skipReadyCountdown() },
                                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 26.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Skip", tint = RealGuideTextBlack, modifier = Modifier.size(34.dp))
                            }
                        }
                    }
                }
            }

            // ACTIVE TIME / ACTIVE REPS / PAUSED (PDF pages 30, 31, 33)
            else -> {
                val isReps = snapshot.state == WorkoutState.ACTIVE_REPS ||
                    (snapshot.state == WorkoutState.PAUSED && currentItem?.mode == WorkoutExerciseItem.Mode.REPS)
                val smoothProgress = snapshot.phaseProgress.coerceIn(0f, 1f)
                val overallProgress = ((snapshot.currentIndex + (if (isReps) 0.08f else smoothProgress)) / snapshot.totalExercises.coerceAtLeast(1)).coerceIn(0.02f, 1f)

                Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
                    PlayerTopAnimationCanvas(
                        animType = currentCatEx.animType,
                        gifUrl = currentCatEx.gifUrl,
                        showBack = true,
                        prepDigit = if (isReps) 0 else startPrepDigit,
                        reaction = currentReaction,
                        musicActive = musicPlaying,
                        onBack = {
                            engine.pause()
                            showPauseOverlay = true
                        },
                        onInfo = {
                            val d = currentItem?.let { if (it.mode == WorkoutExerciseItem.Mode.TIME) "${it.targetValue}s" else "x${it.targetValue}" } ?: "20s"
                            openInfoFor(currentCatEx, d, true)
                        },
                        onMusic = { showMusicSheet = true },
                        onSettings = { showRestEditDlg = true },
                        onReaction = { reaction ->
                            currentItem?.let {
                                val next = if (currentReaction == reaction) null else reaction
                                onExerciseReaction(it.exerciseId, next)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().weight(0.55f)
                    )

                    // Thin horizontal blue exercise progress bar directly below canvas (p.31 & p.33)
                    Box(modifier = Modifier.fillMaxWidth().height(3.5.dp).background(Color(0xFFF3F5F8))) {
                        Box(modifier = Modifier.fillMaxHeight().fillMaxWidth(overallProgress).background(RealBlueAction))
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().weight(0.45f).padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable {
                                val d = currentItem?.let { if (it.mode == WorkoutExerciseItem.Mode.TIME) "${it.targetValue}s" else "x${it.targetValue}" } ?: "20s"
                                openInfoFor(currentCatEx, d, true)
                            }
                        ) {
                            Text(currentCatEx.name, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = RealGuideTextBlack)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Info", tint = RealGuideTextGray, modifier = Modifier.size(19.dp))
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isReps) "×${currentItem?.targetValue ?: 16}" else LocalCatalog.formatDuration(snapshot.remainingSecondsCeil),
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 48.sp,
                                color = RealGuideTextBlack
                            )
                            if (isReps) {
                                Spacer(Modifier.height(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(0xFFF2F3F6),
                                    modifier = Modifier.clickable { showRepsEditSheet = true }
                                ) {
                                    Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Text("Reps", fontSize = 13.sp, color = RealGuideTextGray, fontWeight = FontWeight.Medium)
                                        Spacer(Modifier.width(6.dp))
                                        Icon(Icons.Default.SwapHoriz, contentDescription = "Adjust reps or switch to time", tint = RealGuideTextGray, modifier = Modifier.size(15.dp))
                                    }
                                }
                            }
                        }

                        // Bottom controls row (p.30, 31, 33)
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val canPrev = snapshot.currentIndex > 0
                            Surface(
                                modifier = Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).clickable(enabled = canPrev) { engine.previousExercise() },
                                color = if (canPrev) Color(0xFFF2F3F6) else Color(0xFFF7F8FA),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.SkipPrevious,
                                        contentDescription = "Previous",
                                        tint = if (canPrev) RealGuideTextBlack else Color(0xFFBDC3CE),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.width(14.dp))

                            if (isReps) {
                                // Wide electric blue checkmark button (p.33)
                                Box(
                                    modifier = Modifier
                                        .width(158.dp)
                                        .height(62.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(RealBlueAction)
                                        .clickable { engine.completeCurrent() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(32.dp))
                                }
                            } else {
                                // Wide pill Pause button with 60fps smooth left-to-right blue progress fill (p.30 & p.31!)
                                Box(
                                    modifier = Modifier
                                        .width(158.dp)
                                        .height(62.dp)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color(0xFFECEEF1))
                                        .clickable {
                                            if (snapshot.state == WorkoutState.PAUSED) {
                                                engine.resume()
                                            } else {
                                                engine.pause()
                                                showPauseOverlay = true
                                            }
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(smoothProgress)
                                            .background(RealBlueAction)
                                    )
                                    Icon(
                                        imageVector = if (snapshot.state == WorkoutState.PAUSED) Icons.Default.PlayArrow else Icons.Default.Pause,
                                        contentDescription = "Pause/Resume",
                                        tint = if (smoothProgress > 0.56f) Color.White else RealGuideTextBlack,
                                        modifier = Modifier.size(30.dp).align(Alignment.Center)
                                    )
                                }
                            }

                            Spacer(Modifier.width(14.dp))
                            Surface(
                                modifier = Modifier.size(62.dp).clip(RoundedCornerShape(18.dp)).clickable { engine.skipCurrent() },
                                color = Color(0xFFF2F3F6),
                                shape = RoundedCornerShape(18.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.SkipNext, contentDescription = "Next", tint = RealGuideTextBlack, modifier = Modifier.size(28.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // PAUSE SCREEN — EXACT PDF PAGE 32 STYLE showing animated NEXT exercise on white top
        // curved into royal blue lower panel with PAUSED timer, Edit Rest Time, Resume & Next!
        if (showPauseOverlay) {
            val hasNext = snapshot.nextItem != null
            val nextEx = if (hasNext) nextCatEx else currentCatEx
            val nextTitle = snapshot.nextItem?.name?.uppercase() ?: currentCatEx.name
            val nextMetric = snapshot.nextItem?.let {
                if (it.mode == WorkoutExerciseItem.Mode.TIME) LocalCatalog.formatDuration(it.targetValue) else "x ${it.targetValue}"
            } ?: ""
            val nextLabel = if (hasNext) "NEXT ${snapshot.currentIndex + 2}/${snapshot.totalExercises}" else "FINAL ${snapshot.currentIndex + 1}/${snapshot.totalExercises}"

            Column(modifier = Modifier.fillMaxSize().background(RealBlueAction)) {
                // White top area showing animated NEXT exercise + concave blue scoop (p.32!)
                Box(modifier = Modifier.fillMaxWidth().weight(0.47f).background(Color.White)) {
                    ExerciseFigureAnimation(
                        animType = nextEx.animType,
                        gifUrl = nextEx.gifUrl,
                        modifier = Modifier.size(242.dp).align(Alignment.Center).padding(bottom = 14.dp)
                    )
                    IconButton(
                        onClick = { showPauseOverlay = false; showQuitScreen = true },
                        modifier = Modifier.padding(14.dp).size(38.dp).clip(CircleShape).background(Color(0xFFE5E7EB)).align(Alignment.TopStart)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quit options", tint = Color.White)
                    }
                    Row(modifier = Modifier.padding(14.dp).align(Alignment.TopEnd), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircleOverlayIcon(Icons.Default.Videocam, onClick = { openInfoFor(nextEx, nextMetric, false) })
                        CircleOverlayIcon(Icons.Default.MusicNote, bg = if (musicPlaying) RealBlueAction else Color(0xFFE2E5EA), onClick = { showMusicSheet = true })
                        CircleOverlayIcon(Icons.Default.Settings, onClick = { showRestEditDlg = true })
                    }
                    // Concave upward blue curve matching PDF p.32 & p.34!
                    Canvas(modifier = Modifier.fillMaxWidth().height(34.dp).align(Alignment.BottomCenter)) {
                        val w = size.width
                        val h = size.height
                        val path = Path().apply {
                            moveTo(0f, 0f)
                            quadraticTo(w * 0.04f, h, w * 0.14f, h)
                            lineTo(w * 0.86f, h)
                            quadraticTo(w * 0.96f, h, w, 0f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(path, RealBlueAction)
                    }
                }

                // Vibrant blue lower panel matching PDF p.32!
                Column(
                    modifier = Modifier.fillMaxWidth().weight(0.53f).padding(horizontal = 24.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Top) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(nextLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.88f))
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.clickable { openInfoFor(nextEx, nextMetric, false) }
                            ) {
                                Text(nextTitle, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                                Spacer(Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier.size(18.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("?", fontSize = 12.sp, fontWeight = FontWeight.ExtraBold, color = RealBlueAction)
                                }
                            }
                        }
                        Text(nextMetric, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White)
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("PAUSED", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = if (currentItem?.mode == WorkoutExerciseItem.Mode.REPS) "×${currentItem.targetValue}" else LocalCatalog.formatDuration(snapshot.remainingSecondsCeil),
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 54.sp,
                            color = Color.White
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (snapshot.currentIndex > 0) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.White.copy(alpha = 0.22f),
                                    modifier = Modifier.clickable {
                                        showPauseOverlay = false
                                        engine.previousExercise()
                                    }
                                ) {
                                    Text("Previous", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier.clickable { showRestEditDlg = true }
                            ) {
                                Text("Edit Rest Time", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp))
                            }
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.16f),
                                modifier = Modifier.clickable {
                                    showPauseOverlay = false
                                    engine.restartCurrent()
                                }
                            ) {
                                Text("Restart", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp))
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(bottom = 8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(Color.White.copy(alpha = 0.24f))
                                    .clickable {
                                        showPauseOverlay = false
                                        engine.skipCurrent()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (hasNext) "Next" else "Skip", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .background(Color.White)
                                    .clickable {
                                        showPauseOverlay = false
                                        engine.resume()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Resume", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealBlueAction)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Do it later",
                            fontSize = 13.sp,
                            color = Color.White.copy(alpha = 0.9f),
                            textDecoration = TextDecoration.Underline,
                            modifier = Modifier.clickable {
                                showPauseOverlay = false
                                showQuitScreen = true
                            }.padding(4.dp)
                        )
                    }
                }
            }
        }

        // FULL-SCREEN TRANSLUCENT ROYAL BLUE QUIT SCREEN (PDF page 41!)
        if (showQuitScreen) {
            val finishQuit: (String) -> Unit = { reason ->
                val elapsed = (snapshot.elapsedWorkoutMillis / 1000L).toInt().coerceAtLeast(1)
                musicPlayer.pause()
                onSavePaused(snapshot.currentIndex, snapshot.totalExercises, elapsed, reason)
                engine.quit(reason)
                onExit()
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(Color(0xEB007AFF), Color(0xEB0052FF))))
                    .padding(24.dp)
            ) {
                IconButton(onClick = { showQuitScreen = false; showPauseOverlay = true }, modifier = Modifier.align(Alignment.TopStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Column(
                    modifier = Modifier.fillMaxWidth().align(Alignment.Center),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text("Quit", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    listOf("Just take a look", "Too hard", "Don't know how to do it").forEach { reason ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { finishQuit(reason) },
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), contentAlignment = Alignment.CenterStart) {
                                Text(reason, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { finishQuit("quit") }.padding(8.dp)
                        ) {
                            Text("Quit", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    // Exercise Info Sheet (PDF pages 35–38)
    if (showInfoSheet) {
        val (ex, dur) = infoTargetOverride ?: (currentCatEx to "${currentItem?.targetValue ?: 20}s")
        ExerciseInfoSheet(
            exercise = ex,
            durationLabel = dur,
            onDismiss = {
                showInfoSheet = false
                infoTargetOverride = null
                if (snapshot.state == WorkoutState.PAUSED && !showPauseOverlay && !showQuitScreen) {
                    engine.resume()
                }
            }
        )
    }

    // Live Reps / Time Mode Switcher Sheet (PDF page 33 "Reps ⇄" pill!)
    if (showRepsEditSheet && currentItem != null) {
        RepsModeEditSheet(
            currentMode = currentItem.mode,
            currentValue = currentItem.targetValue,
            onApply = { mode, value ->
                engine.updateCurrentTarget(mode, value)
                showRepsEditSheet = false
            },
            onDismiss = { showRepsEditSheet = false }
        )
    }

    // Real-Audio Music Player Sheet (PDF page 39!)
    if (showMusicSheet) {
        MusicPlayerSheet(
            enabled = musicEnabled,
            playing = musicPlaying,
            repeat = musicRepeat,
            volume = musicVolume,
            trackIndex = trackIdx,
            onToggleEnabled = { en ->
                musicEnabled = en
                musicPlayer.setEnabled(en)
                if (!en) musicPlaying = false
                onUpdateMusicPrefs(en, musicVolume)
            },
            onTogglePlaying = {
                if (!musicEnabled) {
                    musicEnabled = true
                    musicPlayer.setEnabled(true)
                }
                musicPlayer.togglePlayPause()
                musicPlaying = musicPlayer.isPlaying
            },
            onToggleRepeat = {
                musicRepeat = !musicRepeat
                musicPlayer.setRepeat(musicRepeat)
            },
            onVolumeChange = { vol ->
                musicVolume = vol
                musicPlayer.setVolume(vol)
                onUpdateMusicPrefs(musicEnabled, vol)
            },
            onSelectTrack = { idx ->
                trackIdx = idx
                musicPlayer.setTrackIndex(idx)
                if (musicEnabled && !musicPlaying) {
                    musicPlayer.play()
                    musicPlaying = true
                }
            },
            onNext = {
                musicPlayer.nextTrack()
                trackIdx = musicPlayer.trackIndex
            },
            onPrev = {
                musicPlayer.prevTrack()
                trackIdx = musicPlayer.trackIndex
            },
            onStreamOtherApps = {
                runCatching {
                    val intent = Intent(MediaStore.INTENT_ACTION_MUSIC_PLAYER)
                    context.startActivity(intent)
                }
            },
            onDismiss = { showMusicSheet = false }
        )
    }

    // Working Edit Rest Time dialog (PDF p.32 & p.34!)
    if (showRestEditDlg) {
        var r by remember { mutableFloatStateOf(activeRestSec.toFloat()) }
        AlertDialog(
            onDismissRequest = { showRestEditDlg = false },
            containerColor = Color.White,
            title = { Text("Edit Rest Time", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text("${r.toInt()} seconds", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = RealBlueAction)
                    Spacer(Modifier.height(6.dp))
                    Slider(
                        value = r,
                        onValueChange = { r = it },
                        valueRange = 5f..120f,
                        colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sec = r.toInt()
                        activeRestSec = sec
                        engine.setDefaultRestSec(sec)
                        onUpdateRestSec(sec)
                        showRestEditDlg = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showRestEditDlg = false }) { Text("Cancel") } }
        )
    }

    // Post-Workout Completion Feedback Sheet matching PDF page 42!
    val submitRating: (String) -> Unit = { code ->
        val payload = completedRecords.map {
            SessionExercisePayload(
                exerciseId = it.exerciseId,
                orderIndex = it.orderIndex,
                mode = it.mode.name,
                targetValue = it.targetValue,
                actualValue = it.actualValue,
                actualDurationSec = it.actualDurationSec,
                skipped = it.isSkipped
            )
        }
        showFeedbackDlg = false
        onFinish(
            (snapshot.elapsedWorkoutMillis / 1000L).toInt().coerceAtLeast(10),
            startedAtIso,
            payload,
            code,
            snapshot.estimatedCaloriesKcal.coerceAtLeast(4.0)
        )
    }

    if (showFeedbackDlg) {
        Dialog(onDismissRequest = {}, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = Color.White
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    0.0f to Color(0xFFEAF0FF),
                                    0.38f to Color.White,
                                    1.0f to Color.White
                                )
                            )
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(0.9f)) {
                                WorkoutArtwork(
                                    imageKey = "hero_full_body",
                                    contentDescription = "Trainer",
                                    modifier = Modifier.size(84.dp).clip(RoundedCornerShape(16.dp))
                                )
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        "How do you feel about today's workout?",
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 19.sp,
                                        lineHeight = 23.sp,
                                        color = RealGuideTextBlack
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("We'll adjust the workout based on your feedback", fontSize = 13.sp, color = RealGuideTextGray)
                                }
                            }
                            Box(
                                modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFDDE0E6)).clickable {
                                    submitRating("JUST_RIGHT")
                                }.align(Alignment.TopEnd),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }

                        Spacer(Modifier.height(22.dp))

                        listOf(
                            Triple("TOO_HARD", "🥵", "Too hard"),
                            Triple("TOO_EASY", "😎", "Too easy"),
                            Triple("JUST_RIGHT", "😊", "Just right")
                        ).forEach { (code, emoji, label) ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(27.dp))
                                    .clickable { submitRating(code) },
                                color = Color(0xFFF3F5FA),
                                shape = RoundedCornerShape(27.dp)
                            ) {
                                Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                    Text(emoji, fontSize = 22.sp)
                                    Spacer(Modifier.width(12.dp))
                                    Text(label, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealGuideTextBlack)
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = RealGuideTextGray)) { append("Other feedback? ") }
                                withStyle(SpanStyle(color = RealBlueAction, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)) { append("Tell us!") }
                            },
                            fontSize = 14.sp,
                            modifier = Modifier.clickable { showCustomFeedbackSheet = true }.padding(6.dp)
                        )
                    }
                }
            }
        }
    }

    if (showCustomFeedbackSheet) {
        FeedbackBottomSheet(title = "Other feedback", onDismiss = { showCustomFeedbackSheet = false }, onSubmit = {})
    }
}

@Composable
private fun PlayerTopAnimationCanvas(
    animType: ExerciseAnimType,
    showBack: Boolean,
    prepDigit: Int,
    reaction: String?,
    musicActive: Boolean,
    onBack: () -> Unit,
    onInfo: () -> Unit,
    onMusic: () -> Unit,
    onSettings: () -> Unit,
    onReaction: (String) -> Unit,
    modifier: Modifier = Modifier,
    gifUrl: String? = null
) {
    Box(modifier = modifier.background(Color.White)) {
        ExerciseFigureAnimation(
            animType = animType,
            gifUrl = gifUrl,
            modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 52.dp, bottom = 22.dp)
        )

        // Translucent big blue 3-2-1 start prep countdown on torso (matching PDF p.30!)
        if (prepDigit > 0) {
            Text(
                text = "$prepDigit",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 104.sp,
                color = RealBlueAction.copy(alpha = 0.88f),
                modifier = Modifier.align(Alignment.Center).padding(bottom = 26.dp)
            )
        }

        if (showBack) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.padding(14.dp).size(38.dp).clip(CircleShape).background(Color(0xFFE5E7EB)).align(Alignment.TopStart)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
        }

        Row(
            modifier = Modifier.padding(14.dp).align(Alignment.TopEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircleOverlayIcon(Icons.Default.Videocam, onClick = onInfo)
            CircleOverlayIcon(
                Icons.Default.MusicNote,
                bg = if (musicActive) RealBlueAction else Color(0xFFE2E5EA),
                onClick = onMusic
            )
            CircleOverlayIcon(Icons.Default.Settings, onClick = onSettings)
        }

        Row(
            modifier = Modifier.padding(14.dp).align(Alignment.BottomEnd),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CircleOverlayIcon(
                Icons.Default.ThumbDown,
                bg = if (reaction == "DISLIKE") RealBlueAction else Color(0xFFE2E5EA),
                onClick = { onReaction("DISLIKE") }
            )
            CircleOverlayIcon(
                Icons.Default.ThumbUp,
                bg = if (reaction == "LIKE") RealBlueAction else Color(0xFFE2E5EA),
                onClick = { onReaction("LIKE") }
            )
        }
    }
}

@Composable
private fun CircleOverlayIcon(
    icon: ImageVector,
    bg: Color = Color(0xFFE2E5EA),
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier.size(38.dp).clip(CircleShape).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RepsModeEditSheet(
    currentMode: WorkoutExerciseItem.Mode,
    currentValue: Int,
    onApply: (WorkoutExerciseItem.Mode, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf(currentMode) }
    var value by remember { mutableIntStateOf(currentValue) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp).padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Switch Mode & Target", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 19.sp, color = RealGuideTextBlack)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(WorkoutExerciseItem.Mode.REPS to "Reps", WorkoutExerciseItem.Mode.TIME to "Time (sec)").forEach { (m, label) ->
                    val sel = m == mode
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (sel) RealBlueAction else Color(0xFFF1F3F6),
                        modifier = Modifier.clickable {
                            mode = m
                            value = if (m == WorkoutExerciseItem.Mode.TIME && value < 15) 30 else value
                        }
                    ) {
                        Text(label, color = if (sel) Color.White else RealGuideTextBlack, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFF1F3F6)).clickable { value = (value - 2).coerceAtLeast(5) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Remove, contentDescription = "Decrease", tint = RealGuideTextBlack) }
                Text(
                    if (mode == WorkoutExerciseItem.Mode.TIME) LocalCatalog.formatDuration(value) else "×$value",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 34.sp,
                    color = RealBlueAction
                )
                Box(
                    modifier = Modifier.size(48.dp).clip(CircleShape).background(Color(0xFFF1F3F6)).clickable { value = (value + 2).coerceAtMost(120) },
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Add, contentDescription = "Increase", tint = RealGuideTextBlack) }
            }
            Spacer(Modifier.height(24.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(RealBlueAction)
                    .clickable { onApply(mode, value) },
                contentAlignment = Alignment.Center
            ) { Text("Apply", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White) }
        }
    }
}

/**
 * Exercise Info Bottom Sheet matching PDF pages 35, 36, 37, and 38 pixel-accurately!
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExerciseInfoSheet(
    exercise: CatalogExercise,
    durationLabel: String,
    onDismiss: () -> Unit
) {
    var tab by remember { mutableStateOf("Muscle") } // Video | Muscle | How to do
    var videoPlaying by remember { mutableStateOf(false) }
    var videoSec by remember { mutableIntStateOf(0) }
    var showCaptions by remember { mutableStateOf(true) }

    LaunchedEffect(videoPlaying, tab) {
        while (videoPlaying && tab == "How to do") {
            delay(1000L)
            videoSec = (videoSec + 1) % 45
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().height(650.dp)) {
            Text(
                exercise.name,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 19.sp,
                color = RealGuideTextBlack,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
            )

            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
                // Visual Area switching cleanly per tab (p.35 vs p.38!)
                when (tab) {
                    "Muscle" -> DualMuscleActionCard(animType = exercise.animType)
                    "How to do" -> {
                        // Interactive dark tutorial player card (matching PDF p.38 clean-room!)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(206.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0A0C10))
                                .clickable { videoPlaying = !videoPlaying }
                        ) {
                            if (videoPlaying) {
                                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF1E2636))) {
                                    ExerciseFigureAnimation(
                                        animType = exercise.animType,
                                        gifUrl = exercise.gifUrl,
                                        modifier = Modifier.fillMaxSize().padding(vertical = 22.dp)
                                    )
                                }
                            }
                            // Top bar: avatar + title + CC toggle
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp).align(Alignment.TopCenter),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(30.dp).clip(CircleShape).background(Color(0xFFE91E63)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("H", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color.White)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("How to Do: ${exercise.name}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1)
                                    Text("Home Workout Guide", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                }
                                IconButton(onClick = { showCaptions = !showCaptions }, modifier = Modifier.size(32.dp)) {
                                    Icon(
                                        Icons.Default.ClosedCaption,
                                        contentDescription = "Captions",
                                        tint = if (showCaptions) Color.White else Color.White.copy(alpha = 0.45f)
                                    )
                                }
                            }
                            // Center Play icon when paused
                            if (!videoPlaying) {
                                Box(
                                    modifier = Modifier.size(58.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.18f)).align(Alignment.Center),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = "Play tutorial", tint = Color.White, modifier = Modifier.size(38.dp))
                                }
                            }
                            // Captions when playing
                            if (videoPlaying && showCaptions) {
                                Surface(
                                    color = Color.Black.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 16.dp, vertical = 40.dp)
                                ) {
                                    Text(
                                        exercise.instructions.take(78),
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            // Bottom scrubber bar (p.38!)
                            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp).align(Alignment.BottomCenter)) {
                                Text(
                                    "${LocalCatalog.formatDuration(videoSec)} / 00:44",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                                Spacer(Modifier.height(6.dp))
                                Box(modifier = Modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(alpha = 0.3f))) {
                                    Box(modifier = Modifier.fillMaxHeight().fillMaxWidth((videoSec / 44f).coerceIn(0.03f, 1f)).background(Color(0xFFFF2442)))
                                }
                            }
                        }
                    }
                    else -> {
                        Box(
                            modifier = Modifier.fillMaxWidth().height(198.dp).clip(RoundedCornerShape(16.dp)).background(Color(0xFFFAFBFD)),
                            contentAlignment = Alignment.Center
                        ) {
                            ExerciseFigureAnimation(animType = exercise.animType, gifUrl = exercise.gifUrl, modifier = Modifier.size(182.dp))
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Segmented pill tabs: Video | Muscle | How to do (p.35 & p.38)
                Surface(shape = RoundedCornerShape(24.dp), color = Color(0xFFF1F3F6), modifier = Modifier.align(Alignment.CenterHorizontally)) {
                    Row(modifier = Modifier.padding(3.dp)) {
                        listOf("Video", "Muscle", "How to do").forEach { t ->
                            val sel = t == tab
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(if (sel) RealBlueAction else Color.Transparent)
                                    .clickable { tab = t }
                                    .padding(horizontal = 22.dp, vertical = 9.dp)
                            ) {
                                Text(t, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else RealGuideTextGray)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("DURATION", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = RealBlueAction)
                    Text(durationLabel, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack)
                }

                Spacer(Modifier.height(18.dp))
                Text("INSTRUCTIONS", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = RealBlueAction)
                Spacer(Modifier.height(8.dp))
                Text(exercise.instructions, fontSize = 14.sp, lineHeight = 21.sp, color = RealGuideTextBlack)

                Spacer(Modifier.height(20.dp))
                Text("FOCUS AREA", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = RealBlueAction)
                Spacer(Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    exercise.focusMuscles.forEach { m ->
                        Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFF3F5FA)) {
                            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(RealBlueAction))
                                Spacer(Modifier.width(8.dp))
                                Text(m, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = RealGuideTextBlack)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(22.dp))
                // Rich sculpted anatomical diagram (p.36!)
                MuscleAnatomyDiagram(focusMuscles = exercise.focusMuscles, modifier = Modifier.fillMaxWidth().height(230.dp))

                Spacer(Modifier.height(22.dp))
                Text("COMMON MISTAKES", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = RealBlueAction)
                Spacer(Modifier.height(12.dp))
                exercise.commonMistakes.forEachIndexed { idx, (title, desc) ->
                    Row(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.Top) {
                        Box(
                            modifier = Modifier.size(24.dp).clip(CircleShape).background(Color(0xFFEAF2FF)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("${idx + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = RealBlueAction)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack)
                            Spacer(Modifier.height(3.dp))
                            Text(desc, fontSize = 14.sp, lineHeight = 20.sp, color = RealGuideTextGray)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text("BREATHING TIPS", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = RealBlueAction)
                Spacer(Modifier.height(8.dp))
                exercise.breathingTips.forEach { tip ->
                    Text("•  $tip", fontSize = 14.sp, lineHeight = 21.sp, color = RealGuideTextBlack, modifier = Modifier.padding(bottom = 8.dp))
                }
                Spacer(Modifier.height(18.dp))
            }

            // Bottom pinned CLOSE pill (p.35–38)
            Box(modifier = Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 20.dp, vertical = 14.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(Brush.horizontalGradient(listOf(RealBlueStart, RealBlueEnd)))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text("CLOSE", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                }
            }
        }
    }
}

/**
 * Real-Audio Music Player Bottom Sheet matching PDF page 39!
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MusicPlayerSheet(
    enabled: Boolean,
    playing: Boolean,
    repeat: Boolean,
    volume: Float,
    trackIndex: Int,
    onToggleEnabled: (Boolean) -> Unit,
    onTogglePlaying: () -> Unit,
    onToggleRepeat: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onSelectTrack: (Int) -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onStreamOtherApps: () -> Unit,
    onDismiss: () -> Unit
) {
    var showPlaylist by remember { mutableStateOf(false) }
    val track = WorkoutMusicPlayer.TRACKS[trackIndex.coerceIn(0, WorkoutMusicPlayer.TRACKS.lastIndex)]

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 22.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Music", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, color = RealGuideTextBlack)
                Switch(checked = enabled, onCheckedChange = onToggleEnabled, colors = SwitchDefaults.colors(checkedTrackColor = RealBlueAction))
            }
            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(60.dp).clip(CircleShape).background(Brush.linearGradient(listOf(Color(0xFFD145D9), Color(0xFF4566FF)))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(track.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = RealGuideTextBlack)
                    Text("${track.artist} · ${track.bpm} BPM", fontSize = 13.sp, color = RealGuideTextGray)
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleRepeat) {
                    Icon(Icons.Default.Repeat, contentDescription = "Repeat", tint = if (repeat) RealBlueAction else Color(0xFFB5BAC4), modifier = Modifier.size(24.dp))
                }
                IconButton(onClick = onPrev) {
                    Icon(Icons.Default.FastRewind, contentDescription = "Prev", tint = RealGuideTextBlack, modifier = Modifier.size(28.dp))
                }
                Box(
                    modifier = Modifier.size(62.dp).clip(CircleShape).background(RealBlueAction).clickable(onClick = onTogglePlaying),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(if (playing) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = "Play/Pause", tint = Color.White, modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = onNext) {
                    Icon(Icons.Default.FastForward, contentDescription = "Next", tint = RealGuideTextBlack, modifier = Modifier.size(28.dp))
                }
                IconButton(onClick = { showPlaylist = !showPlaylist }) {
                    Icon(Icons.AutoMirrored.Filled.PlaylistPlay, contentDescription = "Playlist", tint = if (showPlaylist) RealBlueAction else RealGuideTextBlack, modifier = Modifier.size(26.dp))
                }
            }

            if (showPlaylist) {
                Spacer(Modifier.height(10.dp))
                Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFF5F7FB), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        WorkoutMusicPlayer.TRACKS.forEachIndexed { idx, t ->
                            val sel = idx == trackIndex
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { onSelectTrack(idx) }.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(t.title, fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium, color = if (sel) RealBlueAction else RealGuideTextBlack, fontSize = 14.sp)
                                Text("${t.bpm} BPM", fontSize = 12.sp, color = RealGuideTextGray)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = null, tint = Color(0xFFB8BDC8))
                Slider(
                    value = volume,
                    onValueChange = onVolumeChange,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                    colors = SliderDefaults.colors(thumbColor = RealBlueAction, activeTrackColor = RealBlueAction)
                )
                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color(0xFFB8BDC8))
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Stream audio from other apps  ›",
                fontSize = 13.sp,
                color = RealGuideTextGray,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onStreamOtherApps).padding(vertical = 8.dp)
            )
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .clip(RoundedCornerShape(27.dp))
                    .background(RealBlueAction)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Text("DONE", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
            }
        }
    }
}
