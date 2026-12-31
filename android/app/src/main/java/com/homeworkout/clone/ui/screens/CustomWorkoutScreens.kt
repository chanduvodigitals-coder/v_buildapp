package com.homeworkout.clone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeworkout.clone.data.catalog.CatalogExercise
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.data.local.LocalCustomExerciseRef
import com.homeworkout.clone.data.local.LocalCustomWorkout
import com.homeworkout.clone.ui.components.AppBackTopBar
import com.homeworkout.clone.ui.components.ExerciseFigureAnimation
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealBlueEnd
import com.homeworkout.clone.ui.theme.RealBlueStart
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import com.homeworkout.clone.ui.theme.RealTextMuted

/**
 * Custom Workout screen matching PDF pages 12 & 13 exactly.
 */
@Composable
fun CustomWorkoutScreen(
    customWorkouts: List<LocalCustomWorkout>,
    onBack: () -> Unit,
    onSaveCustomWorkout: (LocalCustomWorkout) -> Unit,
    onDeleteCustomWorkout: (String) -> Unit,
    onStartCustomWorkout: (LocalCustomWorkout) -> Unit
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var showNameDialog by remember { mutableStateOf(false) }
    var editingWorkoutId by remember { mutableStateOf<String?>(null) }
    val pickedIds = remember { mutableStateListOf<Int>() }
    var customTitle by remember { mutableStateOf("My Custom Workout") }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        AppBackTopBar(title = "CUSTOM WORKOUT", onBack = onBack, uppercase = true)

        if (customWorkouts.isEmpty()) {
            // Exact empty state layout matching PDF page 12
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(0.36f))
                Box(
                    modifier = Modifier
                        .size(144.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFF2F3F6)),
                    contentAlignment = Alignment.Center
                ) {
                    WorkoutArtwork(
                        imageKey = "avatar_coach_clipboard",
                        contentDescription = "Fitness coach",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize().clip(CircleShape)
                    )
                }
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "You can design your personalized plans to align\nwith your goals.",
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Color(0xFF5E636B),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(34.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.horizontalGradient(listOf(RealBlueStart, RealBlueEnd)))
                        .clickable {
                            pickedIds.clear()
                            showAddSheet = true
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .size(28.dp)
                    )
                    Text(
                        text = "Create",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                }
                Spacer(Modifier.weight(0.64f))
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(customWorkouts, key = { it.id }) { cw ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color(0xFFF6F7FA),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Brush.linearGradient(listOf(RealBlueStart, RealBlueEnd))),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(cw.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealGuideTextBlack)
                                    Text("${cw.exercises.size} exercises", fontSize = 13.sp, color = RealGuideTextGray)
                                }
                                IconButton(onClick = { onDeleteCustomWorkout(cw.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = RealGuideTextGray)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color.White,
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD5E4FF)),
                                    modifier = Modifier.weight(1f).clickable {
                                        editingWorkoutId = cw.id
                                        customTitle = cw.title
                                        pickedIds.clear()
                                        pickedIds.addAll(cw.exercises.map { it.exerciseId })
                                        showAddSheet = true
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Edit", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = RealBlueAction)
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = RealBlueAction,
                                    modifier = Modifier.weight(1f).clickable { onStartCustomWorkout(cw) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Start", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 30.dp, vertical = 18.dp)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.horizontalGradient(listOf(RealBlueStart, RealBlueEnd)))
                        .clickable {
                            editingWorkoutId = null
                            pickedIds.clear()
                            showAddSheet = true
                        }
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.align(Alignment.CenterStart).size(28.dp))
                    Text("Create", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = Color.White)
                }
            }
        }
    }

    if (showAddSheet) {
        AddExercisesSheet(
            selectedIds = pickedIds,
            onToggle = { id ->
                if (pickedIds.contains(id)) pickedIds.remove(id) else pickedIds.add(id)
            },
            onDismiss = {
                showAddSheet = false
                if (pickedIds.isNotEmpty()) {
                    if (editingWorkoutId == null) {
                        customTitle = "Custom Plan ${customWorkouts.size + 1}"
                    }
                    showNameDialog = true
                }
            }
        )
    }

    if (showNameDialog) {
        AlertDialog(
            onDismissRequest = { showNameDialog = false },
            containerColor = Color.White,
            title = { Text(if (editingWorkoutId != null) "Save Changes" else "Name Your Workout", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = customTitle,
                    onValueChange = { customTitle = it },
                    label = { Text("Workout title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val refs = pickedIds.mapNotNull { id ->
                            val ex = LocalCatalog.exercisesById[id] ?: return@mapNotNull null
                            LocalCustomExerciseRef(ex.id, ex.defaultMode, ex.defaultValue, 25)
                        }
                        if (refs.isNotEmpty()) {
                            val saved = if (editingWorkoutId != null) {
                                LocalCustomWorkout(id = editingWorkoutId!!, title = customTitle.ifBlank { "My Workout" }, exercises = refs)
                            } else {
                                LocalCustomWorkout(title = customTitle.ifBlank { "My Workout" }, exercises = refs)
                            }
                            onSaveCustomWorkout(saved)
                        }
                        editingWorkoutId = null
                        showNameDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showNameDialog = false }) { Text("Cancel") }
            }
        )
    }
}

/**
 * Add Exercises Modal Sheet matching PDF page 13 exactly:
 * - Nearly full-height white modal sheet with rounded top corners
 * - Bold "Add Exercises" header + soft grey circular X close icon
 * - Funnel filter pill "All Areas (N)"
 * - Soft rounded search pill "Search exercises"
 * - "Recommended", then digits (9), then A-Z royal-blue section headers
 * - Pure white exercise rows with zero divider lines, crisp static athlete thumbnails,
 *   uppercase title, x10 / 00:20 subtitle, and soft circular select dot
 * - Bottom floating royal-blue gradient Close / Add (N) pill over soft white fade
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExercisesSheet(
    selectedIds: List<Int>,
    onToggle: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    var areaFilter by remember { mutableStateOf("All Areas") }
    var menuOpen by remember { mutableStateOf(false) }

    val areas = listOf("All Areas", "Abs", "Arm", "Forearm", "Chest", "Leg", "Butt", "Shoulder & Back", "Full Body", "Stretch")

    val filtered = remember(search, areaFilter) {
        LocalCatalog.exercises.filter { ex ->
            val okArea = areaFilter == "All Areas" || ex.focusArea == areaFilter
            val okSearch = search.isBlank() || ex.name.contains(search, ignoreCase = true)
            okArea && okSearch
        }
    }

    val recommended = remember(filtered) { filtered.filter { it.recommended } }
    val grouped = remember(filtered) {
        filtered
            .sortedBy { it.name.uppercase() }
            .groupBy { it.name.first().uppercaseChar().toString() }
            .toList()
            .sortedWith(compareBy({ !it.first[0].isDigit() }, { it.first }))
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        dragHandle = null,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().fillMaxHeight(0.93f).background(Color.White)) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 20.dp, top = 20.dp, bottom = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Add Exercises",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        color = Color(0xFF111318)
                    )
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD9DCE2))
                            .clickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Funnel Filter Pill ("All Areas (N)")
                Box(modifier = Modifier.padding(horizontal = 22.dp)) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFF0F2F5),
                        modifier = Modifier.clickable { menuOpen = true }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterAlt,
                                contentDescription = null,
                                tint = Color(0xFF6B7078),
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "$areaFilter (${filtered.size})",
                                fontFamily = OutfitFontFamily,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF1C1F26)
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = Color.White
                    ) {
                        areas.forEach { a ->
                            DropdownMenuItem(
                                text = { Text(a, fontFamily = OutfitFontFamily) },
                                onClick = { areaFilter = a; menuOpen = false }
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Soft Search Pill
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp)
                        .height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xFFF2F3F6)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = Color(0xFF7B8089),
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (search.isEmpty()) {
                                Text(
                                    text = "Search exercises",
                                    fontFamily = OutfitFontFamily,
                                    color = Color(0xFF8A8F98),
                                    fontSize = 15.sp
                                )
                            }
                            BasicTextField(
                                value = search,
                                onValueChange = { search = it },
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = RealGuideTextBlack,
                                    fontSize = 15.sp,
                                    fontFamily = OutfitFontFamily
                                ),
                                cursorBrush = SolidColor(RealBlueAction),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Grouped List (extra bottom padding so last row scrolls cleanly above Close button)
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 8.dp, bottom = 96.dp)
                ) {
                    if (recommended.isNotEmpty() && search.isBlank()) {
                        item(key = "hdr_rec") {
                            Text(
                                text = "Recommended",
                                fontFamily = OutfitFontFamily,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RealBlueAction,
                                modifier = Modifier.padding(top = 8.dp, bottom = 6.dp)
                            )
                        }
                        items(recommended, key = { "rec_${it.id}" }) { ex ->
                            AddExerciseRow(
                                ex = ex,
                                selected = selectedIds.contains(ex.id),
                                onClick = { onToggle(ex.id) }
                            )
                        }
                    }
                    grouped.forEach { (letter, list) ->
                        item(key = "hdr_$letter") {
                            Text(
                                text = letter,
                                fontFamily = OutfitFontFamily,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = RealBlueAction,
                                modifier = Modifier.padding(top = 20.dp, bottom = 6.dp)
                            )
                        }
                        items(list, key = { "ex_${it.id}" }) { ex ->
                            AddExerciseRow(
                                ex = ex,
                                selected = selectedIds.contains(ex.id),
                                onClick = { onToggle(ex.id) }
                            )
                        }
                    }
                }
            }

            // Bottom floating blue pill Close / Add button with soft white fade behind it (PDF p.13!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            0f to Color.White.copy(alpha = 0f),
                            0.28f to Color.White.copy(alpha = 0.92f),
                            1f to Color.White
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(Brush.horizontalGradient(listOf(RealBlueStart, RealBlueEnd)))
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (selectedIds.isEmpty()) "Close" else "Add (${selectedIds.size})",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun AddExerciseRow(ex: CatalogExercise, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Pure white seamless thumbnail area matching PDF p.13 (no grey box, no divider line)
        Box(
            modifier = Modifier
                .width(76.dp)
                .height(64.dp)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            ExerciseFigureAnimation(
                animType = ex.animType,
                animate = false,
                gifUrl = ex.gifUrl,
                modifier = Modifier.size(64.dp)
            )
        }
        Spacer(Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ex.name.uppercase(),
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.sp,
                color = Color(0xFF111419)
            )
            Spacer(Modifier.height(5.dp))
            Text(
                text = if (ex.defaultMode == "TIME") LocalCatalog.formatDuration(ex.defaultValue) else "x${ex.defaultValue}",
                fontFamily = OutfitFontFamily,
                fontSize = 13.sp,
                color = Color(0xFF6E737B)
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (selected) RealBlueAction else Color(0xFFDFE2E7)),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
