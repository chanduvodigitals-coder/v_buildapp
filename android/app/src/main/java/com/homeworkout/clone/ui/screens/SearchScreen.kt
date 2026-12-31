package com.homeworkout.clone.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeworkout.clone.data.catalog.CatalogWorkout
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.ui.components.FeedbackBottomSheet
import com.homeworkout.clone.ui.components.TellUsWhatYouNeedFooter
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.theme.LevelAdvBg
import com.homeworkout.clone.ui.theme.LevelAdvText
import com.homeworkout.clone.ui.theme.LevelBegBg
import com.homeworkout.clone.ui.theme.LevelBegText
import com.homeworkout.clone.ui.theme.LevelIntBg
import com.homeworkout.clone.ui.theme.LevelIntText
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import com.homeworkout.clone.ui.theme.RealSearchBg
import com.homeworkout.clone.ui.theme.RealTextMuted

/**
 * Search Screen matching PDF pages 6 & 7 exactly.
 */
@Composable
fun SearchScreen(
    recentSearches: List<String>,
    onSaveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onCancel: () -> Unit,
    onOpenWorkout: (Int) -> Unit,
    onOpenCollection: (String) -> Unit,
    onOpenAllExercises: () -> Unit = {}
) {
    var query by remember { mutableStateOf("") }
    var showFeedback by remember { mutableStateOf(false) }

    val matchingWorkouts = remember(query) {
        val q = query.trim()
        if (q.isEmpty()) emptyList()
        else LocalCatalog.workouts.filter {
            it.title.contains(q, ignoreCase = true) ||
                it.subtitle.contains(q, ignoreCase = true) ||
                it.focusGroup.contains(q, ignoreCase = true)
        }
    }

    val bodyFocusAvatars = listOf(
        Triple("Full Body", "hero_full_body", "full_body"),
        Triple("Abs", "thumb_abs", "abs_focus"),
        Triple("Arm", "thumb_arm", "arm_shoulder"),
        Triple("Butt & Leg", "thumb_butt", "butt_leg"),
        Triple("Chest", "banner_chest_hero", "chest_collection"),
        Triple("Shoulder & Back", "banner_arm_hero", "arm_shoulder")
    )

    val workoutTypesCol1 = listOf(
        Triple("Fat\nBurning", Icons.Outlined.LocalFireDepartment, "burn_fat"),
        Triple("Warm-Up", Icons.Outlined.AccessibilityNew, "stretch"),
        Triple("HIIT", Icons.Outlined.Bolt, "hiit"),
        Triple("Stretch", Icons.Outlined.SelfImprovement, "stretch")
    )
    val workoutTypesCol2 = listOf(
        Triple("Build\nMuscle", Icons.Outlined.FitnessCenter, "build_muscle"),
        Triple("With\nEquipment", Icons.Outlined.FitnessCenter, "equipment"),
        Triple("Low\nImpact", Icons.Outlined.SentimentSatisfied, "low_impact")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Top search pill + Cancel button (p.6)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(24.dp),
                color = RealSearchBg
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = RealTextMuted, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text("Search workouts, plans...", color = RealTextMuted, fontSize = 15.sp)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = TextStyle(
                                color = RealGuideTextBlack,
                                fontSize = 15.sp,
                                fontFamily = OutfitFontFamily
                            ),
                            cursorBrush = SolidColor(RealBlueAction),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { onSaveRecent(query) }),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = RealGuideTextGray, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.width(14.dp))
            Text(
                text = "Cancel",
                color = RealBlueAction,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable(onClick = onCancel).padding(vertical = 8.dp)
            )
        }

        if (query.isNotBlank()) {
            // Live Search Results
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (matchingWorkouts.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("No workouts found for \"$query\"", fontSize = 15.sp, color = RealGuideTextGray)
                        }
                    }
                    item { TellUsWhatYouNeedFooter(onClick = { showFeedback = true }) }
                } else {
                    items(matchingWorkouts, key = { it.id }) { w ->
                        SearchWorkoutResultRow(w, onClick = {
                            onSaveRecent(query)
                            onOpenWorkout(w.id)
                        })
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                // Recent
                if (recentSearches.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealGuideTextBlack)
                            Text(
                                "Clear",
                                fontSize = 14.sp,
                                color = RealTextMuted,
                                modifier = Modifier.clickable(onClick = onClearRecent).padding(4.dp)
                            )
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(recentSearches) { term ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xFFF3F4F7),
                                    modifier = Modifier.clickable { query = term }
                                ) {
                                    Text(
                                        text = term,
                                        fontSize = 14.sp,
                                        color = RealGuideTextBlack,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }
                }

                // Body Focus circular avatars (p.6)
                item {
                    Text(
                        "Body Focus",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RealGuideTextBlack,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(bodyFocusAvatars) { (label, imgKey, colKey) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.width(72.dp).clickable { onOpenCollection(colKey) }
                            ) {
                                WorkoutArtwork(
                                    imageKey = imgKey,
                                    contentDescription = label,
                                    modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0xFFF0F2F6))
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(label, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = RealGuideTextBlack, maxLines = 1)
                            }
                        }
                    }
                    Spacer(Modifier.height(18.dp))
                }

                // Workout Type 2-row horizontal cards (p.6–7)
                item {
                    Text(
                        "Workout Type",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RealGuideTextBlack,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    val pairs = listOf(
                        workoutTypesCol1[0] to workoutTypesCol1[1],
                        workoutTypesCol2[0] to workoutTypesCol2[1],
                        workoutTypesCol1[2] to workoutTypesCol1[3],
                        workoutTypesCol2[2] to null
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(pairs) { (top, bottom) ->
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                WorkoutTypeTile(top.first, top.second) { onOpenCollection(top.third) }
                                if (bottom != null) {
                                    WorkoutTypeTile(bottom.first, bottom.second) { onOpenCollection(bottom.third) }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                }

                // Level pastel pills (p.6–7)
                item {
                    Text(
                        "Level",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RealGuideTextBlack,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LevelChip("Beginner", LevelBegBg, LevelBegText, Modifier.weight(1f)) { onOpenCollection("beginner") }
                        LevelChip("Intermediate", LevelIntBg, LevelIntText, Modifier.weight(1f)) { onOpenCollection("intermediate") }
                        LevelChip("Advanced", LevelAdvBg, LevelAdvText, Modifier.weight(1f)) { onOpenCollection("advanced") }
                    }
                    Spacer(Modifier.height(20.dp))
                }

                // Duration cards (p.6–7)
                item {
                    Text(
                        "Duration",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = RealGuideTextBlack,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(
                            listOf(
                                Triple("<7", "mins", "dur_lt7"),
                                Triple("7-15", "mins", "dur_7_15"),
                                Triple("16-30", "mins", "dur_16_30"),
                                Triple(">30", "mins", "dur_30p")
                            )
                        ) { (big, unit, key) ->
                            Surface(
                                modifier = Modifier.width(126.dp).height(72.dp).clip(RoundedCornerShape(14.dp)).clickable { onOpenCollection(key) },
                                color = Color(0xFFF3F6FD),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp)) {
                                    Icon(
                                        Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFFE0E7F5),
                                        modifier = Modifier.size(48.dp).align(Alignment.BottomEnd)
                                    )
                                    Column {
                                        Text(big, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = RealGuideTextBlack)
                                        Text(unit, fontSize = 13.sp, color = RealGuideTextBlack)
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFEEF4FF),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .clickable(onClick = onOpenAllExercises)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("All ${LocalCatalog.exercises.size} Exercises", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = RealBlueAction)
                                Text("Browse & search every move by muscle area", fontSize = 12.sp, color = RealGuideTextGray)
                            }
                            Text("View →", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RealBlueAction)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                }

                item {
                    TellUsWhatYouNeedFooter(onClick = { showFeedback = true })
                }
            }
        }
    }

    if (showFeedback) {
        FeedbackBottomSheet(onDismiss = { showFeedback = false }, onSubmit = {})
    }
}

@Composable
private fun WorkoutTypeTile(title: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.width(158.dp).height(72.dp).clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick),
        color = Color(0xFFF3F7FD),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                lineHeight = 18.sp,
                color = RealGuideTextBlack
            )
            Icon(icon, contentDescription = null, tint = RealGuideTextBlack, modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun LevelChip(label: String, bg: Color, textColor: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(44.dp).clip(RoundedCornerShape(10.dp)).clickable(onClick = onClick),
        color = bg,
        shape = RoundedCornerShape(10.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = textColor)
        }
    }
}

@Composable
private fun SearchWorkoutResultRow(w: CatalogWorkout, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorkoutArtwork(
                imageKey = w.imageKey,
                contentDescription = w.title,
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(w.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack)
                Spacer(Modifier.height(3.dp))
                Text(
                    if (w.planDays != null) "${w.planDays} days plan" else "${w.durationMins} mins · ${LocalCatalog.difficultyLabel(w.difficulty)}",
                    fontSize = 13.sp,
                    color = RealGuideTextGray
                )
            }
        }
        HorizontalDivider(color = RealDivider, modifier = Modifier.padding(start = 78.dp))
    }
}
