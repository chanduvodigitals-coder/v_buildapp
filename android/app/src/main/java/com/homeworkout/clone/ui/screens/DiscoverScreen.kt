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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeworkout.clone.data.catalog.CatalogWorkout
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBodyCardDark
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray

/**
 * Discover Tab matching PDF pages 18, 19, 20, and 21.
 */
@Composable
fun DiscoverScreen(
    onOpenWorkout: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenCollection: (String) -> Unit,
    onOpenChallenges: () -> Unit = {},
    onOpenAllExercises: () -> Unit = {}
) {
    val picks = remember { LocalCatalog.workouts.filter { "picks" in it.categories }.plus(LocalCatalog.workoutsById[119]!!).plus(LocalCatalog.workoutsById[301]!!).distinctBy { it.id } }
    val beginners = remember { listOfNotNull(LocalCatalog.workoutsById[703], LocalCatalog.workoutsById[704], LocalCatalog.workoutsById[705]) }
    val fast = remember { listOfNotNull(LocalCatalog.workoutsById[702], LocalCatalog.workoutsById[701], LocalCatalog.workoutsById[504], LocalCatalog.workoutsById[713]) }
    val challenges = remember { listOfNotNull(LocalCatalog.workoutsById[706], LocalCatalog.workoutsById[112], LocalCatalog.workoutsById[405]) }
    val stretches = remember { LocalCatalog.workouts.filter { "stretch" in it.categories }.take(6) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(Color.White),
        contentPadding = PaddingValues(bottom = 26.dp)
    ) {
        // Top Header: DISCOVER + Search + Clock (p.18)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 8.dp, top = 12.dp, bottom = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "DISCOVER",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    color = RealGuideTextBlack
                )
                Row {
                    IconButton(onClick = onOpenSearch) {
                        Icon(Icons.Default.Search, contentDescription = "Search", tint = RealGuideTextBlack, modifier = Modifier.size(26.dp))
                    }
                    IconButton(onClick = onOpenHistory) {
                        Icon(Icons.Default.Schedule, contentDescription = "History", tint = RealGuideTextBlack, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        // Hero Card: 3 Exercises Lose Belly Fat (p.18)
        item {
            val hero = remember { LocalCatalog.workoutsById[701] ?: LocalCatalog.workouts.first() }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(198.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenWorkout(hero.id) }
            ) {
                WorkoutArtwork(imageKey = "hero_full_body", contentDescription = hero.title, modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(0.15f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.72f))
                    )
                )
                Column(modifier = Modifier.align(Alignment.BottomStart).padding(18.dp)) {
                    Text(
                        hero.title,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        hero.subtitle,
                        fontSize = 13.sp,
                        lineHeight = 17.sp,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 2
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Picks for you (p.18)
        item {
            DiscoverSectionTitle("Picks for you")
            Spacer(Modifier.height(10.dp))
            DiscoverTwoRowPager(picks, onOpenWorkout)
            Spacer(Modifier.height(22.dp))
        }

        // Stay active, stay in shape banner (p.18)
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(152.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenCollection("keep_fit") }
            ) {
                WorkoutArtwork(imageKey = "banner_height_increase", contentDescription = "Stay active", modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFF5D6774).copy(alpha = 0.92f),
                            0.55f to Color(0xFF5D6774).copy(alpha = 0.50f),
                            1.0f to Color(0xFF5D6774).copy(alpha = 0.15f)
                        )
                    )
                )
                Column(modifier = Modifier.align(Alignment.CenterStart).padding(22.dp).fillMaxWidth(0.56f)) {
                    Text(
                        "Stay active,\nstay in shape",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 21.sp,
                        lineHeight = 25.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(10.dp))
                    Text("5 workouts", fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f))
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // For beginners (p.19)
        item {
            DiscoverSectionTitle("For beginners")
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(beginners, key = { it.id }) { w ->
                    PortraitDiscoverCard(w, onClick = { onOpenWorkout(w.id) })
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Fast workout (p.19)
        item {
            DiscoverSectionTitle("Fast workout")
            Spacer(Modifier.height(10.dp))
            DiscoverTwoRowPager(fast, onOpenWorkout)
            Spacer(Modifier.height(24.dp))
        }

        // Challenge (p.19)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Challenge", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = RealGuideTextBlack)
                Text(
                    "All ${LocalCatalog.challenges.size} →",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF0B57D0),
                    modifier = Modifier.clickable(onClick = onOpenChallenges).padding(vertical = 4.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(challenges, key = { it.id }) { w ->
                    PortraitDiscoverCard(w, onClick = { onOpenWorkout(w.id) })
                }
            }
            Spacer(Modifier.height(20.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFEEF4FF),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable(onClick = onOpenAllExercises)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("All ${LocalCatalog.exercises.size} Exercises", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color(0xFF0B57D0))
                        Text("Search by body area & movement", fontSize = 12.sp, color = RealGuideTextGray)
                    }
                    Text("Browse →", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0B57D0))
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // With Equipment Banner (p.20)
        item {
            DiscoverSectionTitle("With Equipment")
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(190.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFF1F2229))
                    .clickable { onOpenCollection("equipment") }
            ) {
                WorkoutArtwork(imageKey = "banner_with_equipment", contentDescription = "With Equipment", modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.verticalGradient(0.4f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.72f))
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth().align(Alignment.BottomStart).padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Boost your results with added\nresistance for faster, better gains.",
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(12.dp))
                    Surface(shape = RoundedCornerShape(24.dp), color = Color.White) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Let's Go!", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RealGuideTextBlack)
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = RealGuideTextBlack, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Stretch 2-row cards (p.20–21)
        item {
            DiscoverSectionTitle("Stretch")
            Spacer(Modifier.height(12.dp))
            val stretchCols = remember(stretches) { stretches.chunked(2) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(stretchCols) { col ->
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        col.forEach { w ->
                            Column(modifier = Modifier.width(156.dp).clickable { onOpenWorkout(w.id) }) {
                                WorkoutArtwork(
                                    imageKey = w.imageKey,
                                    contentDescription = w.title,
                                    modifier = Modifier.fillMaxWidth().height(106.dp).clip(RoundedCornerShape(14.dp))
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    w.title,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = RealGuideTextBlack,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Body focus 2x2 dark navy grid (p.21)
        item {
            DiscoverSectionTitle("Body focus")
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DarkFocusTile("Chest", Icons.Default.AccessibilityNew, Modifier.weight(1f)) { onOpenCollection("chest_collection") }
                    DarkFocusTile("Arm & Shoulder", Icons.Default.FitnessCenter, Modifier.weight(1f)) { onOpenCollection("arm_shoulder") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    DarkFocusTile("Butt & Leg", Icons.Default.DirectionsRun, Modifier.weight(1f)) { onOpenCollection("butt_leg") }
                    DarkFocusTile("Six pack", Icons.Default.GridView, Modifier.weight(1f)) { onOpenCollection("six_pack") }
                }
            }
        }
    }
}

@Composable
private fun DiscoverSectionTitle(title: String) {
    Text(
        text = title,
        fontFamily = OutfitFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 18.sp,
        color = RealGuideTextBlack,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun DiscoverTwoRowPager(items: List<CatalogWorkout>, onOpenWorkout: (Int) -> Unit) {
    val cols = remember(items) { items.chunked(2) }
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(cols) { col ->
            Column(modifier = Modifier.width(304.dp)) {
                col.forEachIndexed { idx, w ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenWorkout(w.id) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        WorkoutArtwork(
                            imageKey = w.imageKey,
                            contentDescription = w.title,
                            modifier = Modifier.size(82.dp).clip(RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(w.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack, maxLines = 2)
                            Spacer(Modifier.height(4.dp))
                            Text("${w.durationMins} min · ${LocalCatalog.difficultyLabel(w.difficulty)}", fontSize = 13.sp, color = RealGuideTextGray)
                        }
                    }
                    if (idx < col.lastIndex) HorizontalDivider(color = RealDivider, modifier = Modifier.padding(start = 96.dp))
                }
            }
        }
    }
}

@Composable
private fun PortraitDiscoverCard(w: CatalogWorkout, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(148.dp)
            .height(166.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        WorkoutArtwork(imageKey = w.imageKey, contentDescription = w.title, modifier = Modifier.fillMaxSize())
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.4f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.72f))
            )
        )
        Text(
            text = w.title,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            lineHeight = 17.sp,
            color = Color.White,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
        )
    }
}

@Composable
private fun DarkFocusTile(title: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(112.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(RealBodyCardDark)
            .clickable(onClick = onClick)
            .padding(16.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(46.dp).align(Alignment.TopEnd)
        )
        Text(
            text = title,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 16.sp,
            color = Color.White,
            modifier = Modifier.align(Alignment.BottomStart)
        )
    }
}
