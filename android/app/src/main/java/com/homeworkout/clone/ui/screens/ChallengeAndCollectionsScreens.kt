package com.homeworkout.clone.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeworkout.clone.data.catalog.CatalogWorkout
import com.homeworkout.clone.data.catalog.ChallengeItem
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.ui.components.AppBackTopBar
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideBg
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray

/**
 * Challenge list screen matching PDF page 9.
 */
@Composable
fun ChallengeListScreen(
    completedDaysMap: Map<String, Set<Int>>,
    onBack: () -> Unit,
    onOpenPlan: (String) -> Unit
) {
    val filters = listOf("All", "Build Muscle", "Lose Weight", "Full Body")
    var selectedFilter by remember { mutableStateOf("All") }

    val list = remember(selectedFilter) {
        if (selectedFilter == "All") LocalCatalog.challenges
        else LocalCatalog.challenges.filter { it.filterTag == selectedFilter }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        AppBackTopBar(title = "Challenge", onBack = onBack)

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filters) { f ->
                val active = f == selectedFilter
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) RealBlueAction else Color(0xFFF2F3F6),
                    modifier = Modifier.clickable { selectedFilter = f }
                ) {
                    Text(
                        text = f,
                        fontSize = 14.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color.White else RealGuideTextBlack,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(list, key = { it.id }) { ch ->
                val doneCount = completedDaysMap[ch.slug]?.size ?: 0
                val nextDay = (doneCount + 1).coerceAtMost(ch.totalDays)
                ChallengeFullCard(ch, nextDay = nextDay, onClick = { onOpenPlan(ch.slug) })
            }
        }
    }
}

@Composable
private fun ChallengeFullCard(ch: ChallengeItem, nextDay: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.linearGradient(ch.gradient))
            .clickable(onClick = onClick)
    ) {
        // Right-aligned hero image blended cleanly
        WorkoutArtwork(
            imageKey = ch.imageKey,
            contentDescription = ch.title,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        // Subtle gradient scrim on left side so white text stays crisp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to ch.gradient.first().copy(alpha = 0.92f),
                        0.50f to ch.gradient.last().copy(alpha = 0.65f),
                        0.85f to Color.Transparent
                    )
                )
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth(0.68f)) {
                Text(
                    text = ch.daysLabel,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.9f),
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = ch.title,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        lineHeight = 24.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier.size(20.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = ch.accentColor, modifier = Modifier.size(16.dp))
                    }
                }
            }

            Column {
                Text(
                    text = ch.description,
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.95f),
                    maxLines = 2
                )
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                        Text(
                            text = "START DAY $nextDay",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = ch.accentColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        Box(
                            modifier = Modifier.size(28.dp).clip(CircleShape).background(ch.accentColor).align(Alignment.CenterEnd),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
    }
}

/**
 * 30-day Challenge Plan Detail screen so every Challenge card opens a real day-by-day plan.
 */
@Composable
fun PlanDetailScreen(
    planSlug: String,
    completedDays: Set<Int>,
    onBack: () -> Unit,
    onStartDay: (workoutId: Int, planSlug: String, dayNumber: Int) -> Unit
) {
    val ch = remember(planSlug) {
        LocalCatalog.challenges.find { it.slug == planSlug } ?: LocalCatalog.challenges.first()
    }
    val nextDay = (1..ch.totalDays).firstOrNull { it !in completedDays && it % 4 != 0 } ?: 1

    Column(modifier = Modifier.fillMaxSize().background(RealGuideBg)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .background(Brush.linearGradient(ch.gradient))
        ) {
            WorkoutArtwork(imageKey = ch.imageKey, contentDescription = ch.title, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0.0f to ch.gradient.first().copy(alpha = 0.90f),
                        0.65f to ch.gradient.last().copy(alpha = 0.45f)
                    )
                )
            )
            IconButton(
                onClick = onBack,
                modifier = Modifier.padding(12.dp).size(40.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.25f)).align(Alignment.TopStart)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column(modifier = Modifier.align(Alignment.BottomStart).padding(20.dp)) {
                Text("${ch.daysLabel} CHALLENGE", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.85f))
                Text(ch.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = Color.White)
                Spacer(Modifier.height(4.dp))
                Text("${completedDays.size}/${ch.totalDays} days completed · ${ch.dailyTime}", fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f))
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items((1..ch.totalDays).toList()) { day ->
                val isRest = day % 4 == 0
                val isDone = day in completedDays
                val isCurrent = day == nextDay
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isRest) {
                            onStartDay(ch.linkedWorkoutId, ch.slug, day)
                        },
                    color = if (isCurrent) Color(0xFFEAF2FF) else Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = if (isCurrent) BorderStroke(1.5.dp, RealBlueAction) else BorderStroke(1.dp, RealDivider)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Day $day", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealGuideTextBlack)
                            Text(
                                if (isRest) "Rest & Recovery" else "${ch.dailyTime} · ${ch.level}",
                                fontSize = 13.sp,
                                color = RealGuideTextGray
                            )
                        }
                        if (isDone) {
                            Box(modifier = Modifier.size(28.dp).clip(CircleShape).background(RealBlueAction), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Check, contentDescription = "Done", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        } else if (!isRest) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = if (isCurrent) RealBlueAction else Color(0xFFF0F2F6)
                            ) {
                                Text(
                                    if (isCurrent) "START" else "GO",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) Color.White else RealGuideTextBlack,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Collection / Category List Screen supporting BOTH:
 * - Plain list style (PDF p.11 Burn Fat, p.14 Height increase, p.15 Just For You, p.16 Stretch & Warm Up, p.17 Keep Fit)
 * - Hero Banner style (PDF p.22 With Equipment, p.23 Chest, p.24 Arm & Shoulder, Butt & Leg, Six pack)
 */
@Composable
fun CollectionListScreen(
    collectionKey: String,
    onBack: () -> Unit,
    onOpenWorkout: (Int) -> Unit
) {
    val meta = remember(collectionKey) { collectionMetadata(collectionKey) }
    var chipFilter by remember(collectionKey) { mutableStateOf("All") }

    val baseItems = remember(collectionKey) { filterWorkoutsByCollection(collectionKey) }
    val filteredItems = remember(baseItems, chipFilter) {
        if (chipFilter == "All") baseItems
        else baseItems.filter { it.focusGroup.equals(chipFilter, ignoreCase = true) || it.title.contains(chipFilter, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        if (meta.heroBannerKey != null) {
            // Hero Banner Style (PDF p.22, 23, 24)
            Box(modifier = Modifier.fillMaxWidth().height(210.dp).background(Color(0xFF222938))) {
                WorkoutArtwork(
                    imageKey = meta.heroBannerKey,
                    contentDescription = meta.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFF1A2232).copy(alpha = 0.88f),
                            0.65f to Color(0xFF1A2232).copy(alpha = 0.35f)
                        )
                    )
                )
                IconButton(onClick = onBack, modifier = Modifier.padding(10.dp).align(Alignment.TopStart)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White, modifier = Modifier.size(26.dp))
                }
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = 20.dp, vertical = 22.dp).fillMaxWidth(0.76f)) {
                    Text(
                        text = meta.title.uppercase(),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp,
                        color = Color.White
                    )
                    if (!meta.description.isNullOrBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = meta.description,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = Color.White.copy(alpha = 0.92f)
                        )
                    }
                }
            }

            if (meta.filterChips.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(meta.filterChips) { chip ->
                        val active = chip == chipFilter
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) RealBlueAction else Color(0xFFF1F3F6),
                            modifier = Modifier.clickable { chipFilter = chip }
                        ) {
                            Text(
                                text = chip,
                                fontSize = 14.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) Color.White else RealGuideTextBlack,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
            ) {
                items(filteredItems, key = { it.id }) { w ->
                    HeroCollectionWorkoutRow(w, onClick = { onOpenWorkout(w.id) })
                }
            }
        } else {
            // Plain Card List Style (PDF p.11, 14, 15, 16, 17)
            AppBackTopBar(title = meta.title, onBack = onBack)
            LazyColumn(
                modifier = Modifier.fillMaxSize().background(Color.White),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filteredItems, key = { it.id }) { w ->
                    PlainCollectionCardRow(w, onClick = { onOpenWorkout(w.id) })
                }
            }
        }
    }
}

@Composable
private fun PlainCollectionCardRow(w: CatalogWorkout, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        color = Color(0xFFF7F8FA),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorkoutArtwork(
                imageKey = w.imageKey,
                contentDescription = w.title,
                modifier = Modifier.size(60.dp).clip(RoundedCornerShape(12.dp))
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = w.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = RealGuideTextBlack
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (w.planDays != null) "${w.planDays} days plan" else "${w.durationMins} mins · ${w.exerciseCountLabel} exercises",
                    fontSize = 13.sp,
                    color = RealGuideTextGray
                )
            }
        }
    }
}

@Composable
private fun HeroCollectionWorkoutRow(w: CatalogWorkout, onClick: () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WorkoutArtwork(
                imageKey = w.imageKey,
                contentDescription = w.title,
                modifier = Modifier.size(66.dp).clip(RoundedCornerShape(14.dp))
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = w.title,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = RealGuideTextBlack
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${w.durationMins} mins · ${LocalCatalog.difficultyLabel(w.difficulty)}",
                    fontSize = 13.sp,
                    color = RealGuideTextGray
                )
            }
        }
        HorizontalDivider(color = RealDivider, modifier = Modifier.padding(start = 82.dp))
    }
}

private data class CollectionMeta(
    val title: String,
    val description: String? = null,
    val heroBannerKey: String? = null,
    val filterChips: List<String> = emptyList()
)

private fun collectionMetadata(key: String): CollectionMeta = when (key) {
    "burn_fat" -> CollectionMeta("Burn Fat")
    "build_muscle" -> CollectionMeta("Build Muscle")
    "keep_fit" -> CollectionMeta("Keep Fit")
    "height" -> CollectionMeta("Height increase")
    "just_for_you" -> CollectionMeta("Just For You")
    "stretch" -> CollectionMeta("Stretch & Warm Up")
    "equipment" -> CollectionMeta(
        "With Equipment",
        "Work out more efficiently. Maximize your workout results with the help of equipment.",
        "banner_with_equipment",
        listOf("All", "Full Body", "Abs", "Chest", "Arm")
    )
    "chest_collection" -> CollectionMeta(
        "Chest",
        "Target your chest fat with high intensity workout. No embarrassing chest bulge when taking T-shirt off!",
        "banner_chest_hero"
    )
    "arm_shoulder" -> CollectionMeta(
        "Arm & Shoulder",
        "Get stronger arms and wider shoulders with targeted workouts. Suitable for all fitness levels.",
        "banner_arm_hero"
    )
    "butt_leg" -> CollectionMeta(
        "Butt & Leg",
        "Sculpt quads, hamstrings and glutes with high-impact and knee-friendly routines.",
        "banner_with_equipment"
    )
    "six_pack", "abs_focus" -> CollectionMeta(
        "Abs",
        "Carve defined abs and strengthen your entire core at home.",
        "hero_six_pack"
    )
    "arm_focus" -> CollectionMeta("Arm")
    "forearm_focus" -> CollectionMeta("Forearm")
    "leg_focus" -> CollectionMeta("Leg")
    "butt_focus" -> CollectionMeta("Butt")
    "shoulder_back_focus" -> CollectionMeta("Shoulder & Back")
    "challenge" -> CollectionMeta("Challenge Workouts")
    "full_body" -> CollectionMeta("Full Body")
    "beginner" -> CollectionMeta("Beginner")
    "intermediate" -> CollectionMeta("Intermediate")
    "advanced" -> CollectionMeta("Advanced")
    "hiit" -> CollectionMeta("HIIT")
    "low_impact" -> CollectionMeta("Low Impact")
    "dur_lt7" -> CollectionMeta("<7 mins")
    "dur_7_15" -> CollectionMeta("7-15 mins")
    "dur_16_30" -> CollectionMeta("16-30 mins")
    "dur_10" -> CollectionMeta("≤10 mins")
    "dur_20" -> CollectionMeta("11-20 mins")
    "dur_30" -> CollectionMeta("21-30 mins")
    "dur_30p" -> CollectionMeta(">30 mins")
    else -> CollectionMeta("Workouts")
}

private fun filterWorkoutsByCollection(key: String): List<CatalogWorkout> = when (key) {
    "burn_fat" -> LocalCatalog.workouts.filter { "burn_fat" in it.categories }
    "build_muscle" -> LocalCatalog.workouts.filter { "build_muscle" in it.categories }
    "keep_fit" -> LocalCatalog.workouts.filter { "keep_fit" in it.categories }
    "height" -> LocalCatalog.workouts.filter { "height" in it.categories }
    "just_for_you" -> LocalCatalog.workouts.filter { "just_for_you" in it.categories }
    "stretch" -> LocalCatalog.workouts.filter { "stretch" in it.categories }
    "equipment" -> LocalCatalog.workouts.filter { "equipment" in it.categories }
    "chest_collection" -> LocalCatalog.workouts.filter { "chest_collection" in it.categories || it.focusGroup == "Chest" }
    "arm_shoulder" -> LocalCatalog.workouts.filter { "arm_shoulder" in it.categories || it.focusGroup == "Arm" || it.focusGroup == "Forearm" || it.focusGroup == "Shoulder & Back" }
    "butt_leg" -> LocalCatalog.workouts.filter { "butt_leg" in it.categories || it.focusGroup == "Leg" || it.focusGroup == "Butt" }
    "six_pack", "abs_focus" -> LocalCatalog.workouts.filter { it.focusGroup == "Abs" }
    "arm_focus" -> LocalCatalog.workouts.filter { it.focusGroup == "Arm" }
    "forearm_focus" -> LocalCatalog.workouts.filter { it.focusGroup == "Forearm" }
    "leg_focus" -> LocalCatalog.workouts.filter { it.focusGroup == "Leg" }
    "butt_focus" -> LocalCatalog.workouts.filter { it.focusGroup == "Butt" }
    "shoulder_back_focus" -> LocalCatalog.workouts.filter { it.focusGroup == "Shoulder & Back" }
    "challenge" -> LocalCatalog.workouts.filter { "challenge" in it.categories || it.planDays != null }
    "full_body" -> LocalCatalog.workouts.filter { it.focusGroup == "Full Body" }
    "beginner" -> LocalCatalog.workouts.filter { it.difficulty == 1 }
    "intermediate" -> LocalCatalog.workouts.filter { it.difficulty == 2 }
    "advanced" -> LocalCatalog.workouts.filter { it.difficulty == 3 }
    "hiit" -> LocalCatalog.workouts.filter { "hiit" in it.categories }
    "low_impact" -> LocalCatalog.workouts.filter { "low_impact" in it.categories }
    "dur_lt7" -> LocalCatalog.workouts.filter { it.durationMins < 7 }
    "dur_7_15" -> LocalCatalog.workouts.filter { it.durationMins in 7..15 }
    "dur_16_30" -> LocalCatalog.workouts.filter { it.durationMins in 16..30 }
    "dur_10" -> LocalCatalog.workouts.filter { it.durationMins <= 10 }
    "dur_20" -> LocalCatalog.workouts.filter { it.durationMins in 11..20 }
    "dur_30" -> LocalCatalog.workouts.filter { it.durationMins in 21..30 }
    "dur_30p" -> LocalCatalog.workouts.filter { it.durationMins > 30 }
    else -> LocalCatalog.workouts
}

/**
 * Full searchable browser for all 500 exercises in LocalCatalog.
 */
@Composable
fun AllExercisesScreen(onBack: () -> Unit) {
    val areas = listOf("All", "Abs", "Arm", "Forearm", "Chest", "Leg", "Butt", "Shoulder & Back", "Full Body", "Stretch")
    var selectedArea by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }

    val filtered = remember(selectedArea, search) {
        LocalCatalog.exercises.filter { ex ->
            val okArea = selectedArea == "All" || ex.focusArea.equals(selectedArea, ignoreCase = true)
            val okSearch = search.isBlank() ||
                ex.name.contains(search, ignoreCase = true) ||
                ex.primaryMuscle.contains(search, ignoreCase = true)
            okArea && okSearch
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        AppBackTopBar(title = "All Exercises (${LocalCatalog.exercises.size})", onBack = onBack)

        androidx.compose.material3.OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search ${LocalCatalog.exercises.size} exercises...") },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(areas) { area ->
                val active = area == selectedArea
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) RealBlueAction else Color(0xFFF2F3F6),
                    modifier = Modifier.clickable { selectedArea = area }
                ) {
                    Text(
                        text = area,
                        fontSize = 13.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) Color.White else RealGuideTextBlack,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
            }
        }

        Text(
            text = "${filtered.size} exercises",
            fontSize = 12.sp,
            color = RealGuideTextGray,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(filtered, key = { it.id }) { ex ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFFF7F8FA),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        com.homeworkout.clone.ui.components.ExerciseFigureAnimation(
                            animType = ex.animType,
                            animate = false,
                            gifUrl = ex.gifUrl,
                            modifier = Modifier.size(58.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = ex.name,
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = RealGuideTextBlack,
                                maxLines = 2
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "${ex.focusArea} · ${ex.primaryMuscle}",
                                fontSize = 12.sp,
                                color = RealGuideTextGray
                            )
                        }
                        Text(
                            text = if (ex.defaultMode == "TIME") "${ex.defaultValue}s" else "x${ex.defaultValue}",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = RealBlueAction
                        )
                    }
                }
            }
        }
    }
}
