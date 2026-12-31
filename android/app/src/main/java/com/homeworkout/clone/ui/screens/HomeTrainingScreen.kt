package com.homeworkout.clone.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelfImprovement
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.homeworkout.clone.data.catalog.CatalogWorkout
import com.homeworkout.clone.data.catalog.ChallengeItem
import com.homeworkout.clone.data.catalog.LocalCatalog
import com.homeworkout.clone.data.local.AppLocalState
import com.homeworkout.clone.data.remote.EntitlementDto
import com.homeworkout.clone.ui.components.FeedbackBottomSheet
import com.homeworkout.clone.ui.components.LightningDifficulty
import com.homeworkout.clone.ui.components.ProUpgradeSheet
import com.homeworkout.clone.ui.components.TellUsWhatYouNeedFooter
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealBlueEnd
import com.homeworkout.clone.ui.theme.RealBlueStart
import com.homeworkout.clone.ui.theme.RealChipBg
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealFlame
import com.homeworkout.clone.ui.theme.RealGoldBg
import com.homeworkout.clone.ui.theme.RealGoldText
import com.homeworkout.clone.ui.theme.RealGuideBg
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import com.homeworkout.clone.ui.theme.RealSearchBg
import com.homeworkout.clone.ui.theme.RealTextMuted
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Training Home Screen matching PDF pages 1, 2, 3, 4, 5, and 10.
 */
@Composable
fun HomeTrainingScreen(
    localState: AppLocalState,
    serverStreak: Pair<Int, Int> = 0 to 0,
    entitlement: EntitlementDto = EntitlementDto(),
    onOpenPaywall: () -> Unit = {},
    onOpenWorkout: (Int) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenPlan: (String) -> Unit,
    onOpenCustomWorkout: () -> Unit,
    onOpenCollection: (String) -> Unit,
    onOpenAllExercises: () -> Unit = {},
    onGoDiscover: () -> Unit,
    onOpenWeeklyGoal: () -> Unit,
    onDismissSale: () -> Unit
) {
    val s = com.homeworkout.clone.ui.i18n.LocalAppStrings.current
    val today = remember { LocalDate.now() }
    val weekStart = remember(today, localState.firstDayOfWeek) { localState.weekStartFor(today) }
    val completedDates = remember(localState.sessions) { localState.completedDatesSet() }
    val weeklyDone = remember(localState.sessions, today, localState.firstDayOfWeek) { localState.currentWeekCompletedCount(today) }

    var selectedFocusTab by remember { mutableStateOf("Abs") }
    val focusRowState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    var selectedGoalTab by remember { mutableStateOf("Build Muscle") }
    var showProSheet by remember { mutableStateOf(false) }
    var showFeedback by remember { mutableStateOf(false) }

    val focusGroups = remember {
        LocalCatalog.bodyFocusTabs.map { tab ->
            tab to LocalCatalog.workouts.filter { it.focusGroup == tab && "body_focus" in it.categories }.take(3)
        }
    }

    val popularGoalWorkouts = remember(selectedGoalTab) {
        when (selectedGoalTab) {
            "Burn Fat" -> LocalCatalog.workouts.filter { "burn_fat" in it.categories }
            "Keep Fit" -> LocalCatalog.workouts.filter { "keep_fit" in it.categories }
            else -> LocalCatalog.workouts.filter { "build_muscle" in it.categories }
        }
    }
    val (localStreak, _) = remember(localState.sessions, today) { localState.computeStreaks(today) }
    val displayStreak = maxOf(localStreak, serverStreak.first)

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RealGuideBg),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        // Header: HOME WORKOUT + Flame + PRO↑ (p.1)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RealGuideBg)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.homeTitle,
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 21.sp,
                    color = RealGuideTextBlack,
                    letterSpacing = (-0.2).sp
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenHistory() }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = RealFlame,
                            modifier = Modifier.size(26.dp)
                        )
                        if (displayStreak > 0) {
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "$displayStreak",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = RealFlame
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (entitlement.isPro) Color(0xFFFFF3C4) else RealGoldBg,
                        border = if (entitlement.isPro) BorderStroke(1.dp, Color(0xFFE5A910)) else null,
                        modifier = Modifier.clickable { onOpenPaywall() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.WorkspacePremium,
                                contentDescription = null,
                                tint = if (entitlement.isPro) Color(0xFF9C6908) else RealGoldText,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when {
                                    entitlement.isPro -> "PRO ACTIVE"
                                    entitlement.accessState == "EXPIRED" -> "LOCKED"
                                    else -> "PRO↑"
                                },
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 12.sp,
                                color = if (entitlement.isPro) Color(0xFF7A5100) else RealGoldText
                            )
                        }
                    }
                }
            }
            if (!entitlement.isPro && entitlement.minutesRemaining != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (entitlement.accessState == "EXPIRED") Color(0xFFFFEBEE) else Color(0xFFEEF4FF),
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                        .clickable { onOpenPaywall() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (entitlement.accessState == "EXPIRED") "Free trial ended · Upgrade to unlock"
                            else "1-Day Free Trial · ${formatRemainingShort(entitlement.minutesRemaining)}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (entitlement.accessState == "EXPIRED") Color(0xFFC62828) else RealBlueAction
                        )
                        Text(
                            text = "Manage",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (entitlement.accessState == "EXPIRED") Color(0xFFC62828) else RealBlueAction
                        )
                    }
                }
            }
        }

        // Search pill + Discover quick pill (5-tab nav keeps Discover 1-tap away!)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onOpenSearch),
                    color = RealSearchBg,
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = RealTextMuted, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(s.searchHint, fontSize = 14.sp, color = RealTextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Surface(
                    modifier = Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onGoDiscover),
                    color = Color.White,
                    shape = RoundedCornerShape(24.dp),
                    border = BorderStroke(1.dp, Color(0xFFD5E4FF))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.tabDiscover,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = RealBlueAction
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = RealBlueAction,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        // Weekly Goal Card (p.1)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .clickable(onClick = onOpenHistory),
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                shadowElevation = 0.5.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.weeklyGoal,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = RealGuideTextBlack
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable(onClick = onOpenWeeklyGoal).padding(4.dp)
                        ) {
                            Text(
                                text = buildAnnotatedString {
                                    withStyle(SpanStyle(color = RealBlueAction, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)) {
                                        append("$weeklyDone")
                                    }
                                    withStyle(SpanStyle(color = RealGuideTextBlack, fontWeight = FontWeight.Bold, fontSize = 14.sp)) {
                                        append("/${localState.weeklyGoalDays}")
                                    }
                                }
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.Default.Edit, contentDescription = "Edit Goal", tint = RealTextMuted, modifier = Modifier.size(15.dp))
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (i in 0..6) {
                            val d = weekStart.plusDays(i.toLong())
                            val isToday = d == today
                            val isDone = completedDates.contains(d.toString())
                            val isFuture = d.isAfter(today)
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isDone) RealBlueAction else Color.Transparent)
                                    .then(
                                        if (isToday && !isDone) Modifier.border(1.8.dp, Color(0xFF9AC0FF), CircleShape)
                                        else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${d.dayOfMonth}",
                                    fontSize = 14.sp,
                                    fontWeight = if (isToday || isDone) FontWeight.Bold else FontWeight.SemiBold,
                                    color = when {
                                        isDone -> Color.White
                                        isToday -> RealBlueAction
                                        isFuture -> RealTextMuted
                                        else -> RealGuideTextBlack
                                    }
                                )
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        // Personalized AI Coach Plan Card (shown after onboarding + Groq AI generation)
        if (localState.aiPlan != null) {
            item {
                val ai = localState.aiPlan!!
                val firstWid = ai.recommendedWorkoutIds.firstOrNull() ?: 101
                val greet = if (localState.userName.isNotBlank()) "Hi ${localState.userName}!" else "Your AI Coach Plan"
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onOpenWorkout(firstWid) },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            WorkoutArtwork(
                                imageKey = "avatar_coach_clipboard",
                                contentDescription = "AI Coach",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.size(44.dp).clip(CircleShape)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("$greet · ${ai.planTitle}", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = RealGuideTextBlack)
                                Text("${ai.dailyTimeLabel} · ${ai.levelLabel}", fontSize = 12.sp, color = RealBlueAction, fontWeight = FontWeight.SemiBold)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RealBlueAction)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(ai.coachingNote, fontFamily = OutfitFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = RealGuideTextGray)
                        if (ai.safetyFilters.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFEEF4FF)) {
                                Text(
                                    text = ai.safetyFilters.first(),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RealBlueAction,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        // Challenge Carousel (p.1)
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Challenge", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = RealGuideTextBlack)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable(onClick = onOpenChallenges).padding(vertical = 4.dp)
                ) {
                    Text("More", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RealBlueAction)
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(18.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(LocalCatalog.challenges, key = { it.id }) { ch ->
                    val doneDays = localState.planCompletedDays[ch.slug]?.size ?: 0
                    HomeChallengeCard(ch = ch, nextDay = (doneDays + 1).coerceAtMost(ch.totalDays), onClick = { onOpenPlan(ch.slug) })
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Body Focus Section (p.1, 2, 10)
        item {
            val activeFocusKey = when (selectedFocusTab) {
                "Abs" -> "abs_focus"
                "Arm" -> "arm_focus"
                "Forearm" -> "forearm_focus"
                "Chest" -> "chest_collection"
                "Leg" -> "leg_focus"
                "Butt" -> "butt_focus"
                "Shoulder & Back" -> "shoulder_back_focus"
                else -> "abs_focus"
            }
            SectionHeaderWithMore("Body Focus") { onOpenCollection(activeFocusKey) }
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(LocalCatalog.bodyFocusTabs) { tab ->
                    val active = tab == selectedFocusTab
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (active) Color.White else RealChipBg,
                        border = if (active) BorderStroke(1.5.dp, RealBlueAction) else null,
                        modifier = Modifier.clickable {
                            selectedFocusTab = tab
                            val idx = LocalCatalog.bodyFocusTabs.indexOf(tab)
                            if (idx >= 0) scope.launch { focusRowState.animateScrollToItem(idx) }
                        }
                    ) {
                        Text(
                            text = tab,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) RealBlueAction else RealGuideTextGray,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            // Dismissible seasonal promo banner (matches p.1 cleanly without third-party ads)
            if (!localState.saleBannerDismissed) {
                Spacer(Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(74.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.horizontalGradient(listOf(Color(0xFFC81D25), Color(0xFFE63946))))
                        .clickable { showProSheet = true }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("75% OFF", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = Color.White)
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(10.dp), color = Color(0xFFFEE599)) {
                                    Text("Lowest price!", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7D2E00), modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                }
                            }
                            Text("Holiday Fitness Pass — Unlocked", fontSize = 12.sp, color = Color.White.copy(alpha = 0.92f))
                        }
                    }
                    Box(
                        modifier = Modifier
                            .padding(8.dp)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.35f))
                            .clickable(onClick = onDismissSale)
                            .align(Alignment.TopEnd),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = Color.White, modifier = Modifier.size(14.dp))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Horizontal peeking columns of 3 workouts per Body Focus (p.2 & p.10)
            LazyRow(
                state = focusRowState,
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(focusGroups, key = { it.first }) { (_, list) ->
                    Column(modifier = Modifier.width(304.dp)) {
                        list.forEachIndexed { idx, w ->
                            BodyFocusRowItem(w, onClick = { onOpenWorkout(w.id) })
                            if (idx < list.lastIndex) {
                                HorizontalDivider(color = RealDivider, modifier = Modifier.padding(start = 100.dp))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 2-row Quick Filter Tag Pills (p.2 & p.10)
            val tagCols = listOf(
                Triple("Recent", Icons.Default.Schedule, "recent") to Triple("Warm-Up", Icons.Default.AccessibilityNew, "stretch"),
                Triple("Intermediate", Icons.Default.Layers, "intermediate") to Triple("Burn Fat", Icons.Default.LocalFireDepartment, "burn_fat"),
                Triple("Keep Fit", Icons.Default.Favorite, "keep_fit") to Triple("Build Muscle", Icons.Default.FitnessCenter, "build_muscle"),
                Triple("Beginner", Icons.Default.Star, "beginner") to Triple("Stretch", Icons.Default.SelfImprovement, "stretch")
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(tagCols) { (top, bottom) ->
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        QuickFilterChip(top.first, top.second) {
                            if (top.third == "recent") onOpenHistory() else onOpenCollection(top.third)
                        }
                        QuickFilterChip(bottom.first, bottom.second) { onOpenCollection(bottom.third) }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Custom Workout Banner (p.3)
        item {
            Text(
                "Custom Workout",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp,
                color = RealGuideTextBlack,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(146.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(Brush.linearGradient(listOf(RealBlueStart, RealBlueEnd)))
                    .clickable(onClick = onOpenCustomWorkout)
                    .padding(22.dp)
            ) {
                Column(modifier = Modifier.align(Alignment.CenterStart)) {
                    Text(
                        text = "CREATE\nYOUR OWN",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 23.sp,
                        lineHeight = 27.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                        Text(
                            text = "GO",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = RealBlueAction,
                            modifier = Modifier.padding(horizontal = 26.dp, vertical = 7.dp)
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 10.dp)
                        .size(66.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Recommended Banner — HEIGHT INCREASE (p.3)
        item {
            val heightWorkouts = remember { LocalCatalog.workouts.filter { "height" in it.categories } }
            val heightExercisesTotal = remember(heightWorkouts) { heightWorkouts.sumOf { it.exerciseCountLabel } }
            SectionHeaderWithMore("Recommended") { onOpenCollection("height") }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(138.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .clickable { onOpenCollection("height") }
            ) {
                WorkoutArtwork(imageKey = "banner_height_increase", contentDescription = "Height Increase", modifier = Modifier.fillMaxSize())
                Box(
                    modifier = Modifier.fillMaxSize().background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFF7FAEE0).copy(alpha = 0.85f),
                            0.55f to Color(0xFF7FAEE0).copy(alpha = 0.25f),
                            1.0f to Color.Transparent
                        )
                    )
                )
                Column(modifier = Modifier.align(Alignment.CenterStart).padding(20.dp).fillMaxWidth(0.68f)) {
                    Text(
                        "HEIGHT\nINCREASE",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        lineHeight = 22.sp,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text("Unlock your maximum height potential", fontSize = 12.sp, color = Color.White.copy(alpha = 0.94f), lineHeight = 15.sp)
                    Spacer(Modifier.height(8.dp))
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(0xCC3B6C9E)) {
                        Text(
                            text = "${heightWorkouts.size} Workouts · $heightExercisesTotal Exercises",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Just For You (p.3)
        item {
            SectionHeaderWithMore("Just For You") { onOpenCollection("just_for_you") }
            Spacer(Modifier.height(10.dp))
            val jfy = remember { LocalCatalog.workouts.filter { "just_for_you" in it.categories }.chunked(2) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(jfy) { pair ->
                    Column(modifier = Modifier.width(304.dp)) {
                        pair.forEachIndexed { idx, w ->
                            CompactWorkoutRowItem(w, onClick = { onOpenWorkout(w.id) })
                            if (idx < pair.lastIndex) HorizontalDivider(color = RealDivider, modifier = Modifier.padding(start = 94.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Stretch & Warm Up (p.4)
        item {
            SectionHeaderWithMore("Stretch & Warm Up") { onOpenCollection("stretch") }
            Spacer(Modifier.height(10.dp))
            val stretches = remember { LocalCatalog.workouts.filter { "stretch" in it.categories }.take(5) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(stretches, key = { it.id }) { w ->
                    Box(
                        modifier = Modifier
                            .width(196.dp)
                            .height(122.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onOpenWorkout(w.id) }
                    ) {
                        WorkoutArtwork(imageKey = w.imageKey, contentDescription = w.title, modifier = Modifier.fillMaxSize())
                        Box(
                            modifier = Modifier.fillMaxSize().background(
                                Brush.verticalGradient(0.35f to Color.Transparent, 1.0f to Color.Black.copy(alpha = 0.65f))
                            )
                        )
                        Text(
                            text = w.title,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart).padding(12.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Popular Goals (p.4–5)
        item {
            val activeGoalKey = when (selectedGoalTab) {
                "Burn Fat" -> "burn_fat"
                "Keep Fit" -> "keep_fit"
                else -> "build_muscle"
            }
            SectionHeaderWithMore("Popular Goals") { onOpenCollection(activeGoalKey) }
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(listOf("Build Muscle", "Burn Fat", "Keep Fit")) { g ->
                    val active = g == selectedGoalTab
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (active) Color.White else RealChipBg,
                        border = if (active) BorderStroke(1.5.dp, RealBlueAction) else null,
                        modifier = Modifier.clickable { selectedGoalTab = g }
                    ) {
                        Text(
                            text = g,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            color = if (active) RealBlueAction else RealGuideTextGray,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 9.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            val goalChunks = remember(popularGoalWorkouts) { popularGoalWorkouts.chunked(3) }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(goalChunks) { group ->
                    Surface(
                        modifier = Modifier.width(308.dp),
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        shadowElevation = 0.5.dp
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            group.forEach { w ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().clickable { onOpenWorkout(w.id) },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    WorkoutArtwork(
                                        imageKey = w.imageKey,
                                        contentDescription = w.title,
                                        modifier = Modifier.size(68.dp).clip(RoundedCornerShape(14.dp))
                                    )
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(w.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack, maxLines = 2)
                                        Spacer(Modifier.height(3.dp))
                                        Text("${w.durationMins} min · ${LocalCatalog.difficultyLabel(w.difficulty)}", fontSize = 13.sp, color = RealGuideTextGray)
                                    }
                                    Box(
                                        modifier = Modifier.size(28.dp).clip(CircleShape).background(RealGuideTextBlack),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable {
                                    onOpenCollection(
                                        when (selectedGoalTab) {
                                            "Burn Fat" -> "burn_fat"
                                            "Keep Fit" -> "keep_fit"
                                            else -> "build_muscle"
                                        }
                                    )
                                },
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("More", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RealBlueAction)
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // Explore more workouts collage banner (p.5)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFEEF4FF),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 14.dp)
                    .clickable(onClick = onOpenAllExercises)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("All ${LocalCatalog.exercises.size} Exercises", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = RealBlueAction)
                        Text("Browse & search every exercise", fontSize = 12.sp, color = RealGuideTextGray)
                    }
                    Text("View →", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = RealBlueAction)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(92.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF1F2A44))
                    .clickable(onClick = onGoDiscover)
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    listOf("thumb_abs", "hero_full_body", "banner_chest_hero", "thumb_arm").forEach { key ->
                        WorkoutArtwork(imageKey = key, modifier = Modifier.weight(1f).fillMaxSize())
                    }
                }
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF15223E).copy(alpha = 0.68f)))
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Explore more\nworkouts",
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        lineHeight = 20.sp,
                        color = Color.White
                    )
                    Surface(shape = RoundedCornerShape(20.dp), color = Color.White) {
                        Text("Go", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RealGuideTextBlack, modifier = Modifier.padding(horizontal = 26.dp, vertical = 7.dp))
                    }
                }
            }
        }

        // Tell us what you need footer (p.5)
        item { TellUsWhatYouNeedFooter(onClick = { showFeedback = true }) }
    }

    if (showProSheet) ProUpgradeSheet(onDismiss = { showProSheet = false })
    if (showFeedback) FeedbackBottomSheet(onDismiss = { showFeedback = false }, onSubmit = {})
}

/**
 * Full-screen "Set your weekly goal" page matching the uploaded reference screenshot exactly.
 */
@Composable
fun WeeklyGoalScreen(
    initialDays: Int,
    initialFirstDay: String,
    onBack: () -> Unit,
    onSave: (days: Int, firstDayOfWeek: String) -> Unit
) {
    var selectedDays by remember(initialDays) { mutableIntStateOf(initialDays.coerceIn(1, 7)) }
    var firstDay by remember(initialFirstDay) { mutableStateOf(initialFirstDay.uppercase()) }
    var dropdownOpen by remember { mutableStateOf(false) }
    val dayOptions = listOf(
        "SUNDAY",
        "MONDAY",
        "TUESDAY",
        "WEDNESDAY",
        "THURSDAY",
        "FRIDAY",
        "SATURDAY"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Minimal top back arrow row (no title text, exact match to screenshot)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp)
        ) {
            androidx.compose.material3.IconButton(onClick = onBack) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color(0xFF111318),
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Set your weekly goal",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 26.sp,
                color = Color(0xFF111318),
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "We recommend training at least 3 days weekly\nfor a better result.",
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = Color(0xFF3E434C),
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(38.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "\uD83C\uDFAF", fontSize = 18.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Weekly training days",
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    color = Color(0xFF4B5058)
                )
            }

            Spacer(Modifier.height(22.dp))

            // 2-row day selector (1-4 top row, 5-7 centered bottom row with identical card width)
            androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val gap = 12.dp
                val cardWidth = (maxWidth - gap * 3) / 4f
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap)
                    ) {
                        (1..4).forEach { day ->
                            WeeklyGoalDayTile(
                                day = day,
                                selected = day == selectedDays,
                                onClick = { selectedDays = day },
                                modifier = Modifier.width(cardWidth).height(56.dp)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                        (5..7).forEach { day ->
                            WeeklyGoalDayTile(
                                day = day,
                                selected = day == selectedDays,
                                onClick = { selectedDays = day },
                                modifier = Modifier.width(cardWidth).height(56.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(34.dp))
            androidx.compose.material3.HorizontalDivider(
                color = Color(0xFFECEEF2),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)
            )
            Spacer(Modifier.height(32.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "\uD83D\uDCC5", fontSize = 18.sp)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "First day of week",
                    fontFamily = OutfitFontFamily,
                    fontSize = 15.sp,
                    color = Color(0xFF4B5058)
                )
            }

            Spacer(Modifier.height(20.dp))

            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp)) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, if (dropdownOpen) RealBlueAction else Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
                        .clickable { dropdownOpen = !dropdownOpen },
                    color = Color.White,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = firstDay,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = Color(0xFF111318)
                        )
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.ArrowDropDown,
                            contentDescription = "Choose first day",
                            tint = Color(0xFF111318),
                            modifier = Modifier.align(Alignment.CenterEnd).size(26.dp)
                        )
                    }
                }
                androidx.compose.animation.AnimatedVisibility(visible = dropdownOpen) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp)
                            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp)),
                        color = Color.White,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 4.dp
                    ) {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(184.dp)
                        ) {
                            items(dayOptions) { option ->
                                val isSel = option == firstDay
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSel) Color(0xFFEEF4FF) else Color.White)
                                        .clickable {
                                            firstDay = option
                                            dropdownOpen = false
                                        }
                                        .padding(horizontal = 20.dp, vertical = 14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = option,
                                        fontFamily = OutfitFontFamily,
                                        fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        fontSize = 15.sp,
                                        color = if (isSel) RealBlueAction else Color(0xFF111318)
                                    )
                                    if (isSel) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = RealBlueAction,
                                            modifier = Modifier.align(Alignment.CenterEnd).size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bottom pinned blue gradient Save pill button
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF0B74FF), Color(0xFF0047F5))))
                    .clickable { onSave(selectedDays, firstDay) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Save",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun WeeklyGoalDayTile(
    day: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (selected) {
                    Modifier.background(Brush.horizontalGradient(listOf(Color(0xFF0B74FF), Color(0xFF0047F5))))
                } else {
                    Modifier
                        .background(Color.White)
                        .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "$day",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 18.sp,
            color = if (selected) Color.White else Color(0xFF111318)
        )
    }
}

@Composable
private fun HomeChallengeCard(ch: ChallengeItem, nextDay: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .width(308.dp)
            .padding(top = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(228.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.linearGradient(ch.gradient))
                .clickable(onClick = onClick)
        ) {
            WorkoutArtwork(imageKey = ch.imageKey, contentDescription = ch.title, modifier = Modifier.fillMaxSize())
            Box(
                modifier = Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0.0f to ch.gradient.first().copy(alpha = 0.94f),
                        0.56f to ch.gradient.last().copy(alpha = 0.62f),
                        0.92f to Color.Transparent
                    )
                )
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(start = 18.dp, end = 18.dp, top = 26.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth(0.66f)) {
                    Text(
                        text = ch.title,
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        lineHeight = 23.sp,
                        color = Color.White,
                        maxLines = 2
                    )
                }

                // 2x2 attribute grid (p.1)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(0.84f), horizontalArrangement = Arrangement.SpaceBetween) {
                        ChallengeInfoCell(Icons.Default.CalendarMonth, ch.dailyTime, "Daily Time", ch.accentColor, Modifier.weight(1f))
                        ChallengeInfoCell(Icons.Default.BarChart, ch.level, "Level", ch.accentColor, Modifier.weight(1f))
                    }
                    Row(modifier = Modifier.fillMaxWidth(0.84f), horizontalArrangement = Arrangement.SpaceBetween) {
                        ChallengeInfoCell(Icons.Default.TrackChanges, ch.targetArea, "Target area", ch.accentColor, Modifier.weight(1f))
                        ChallengeInfoCell(Icons.Default.Check, ch.equipment, "Equipment", ch.accentColor, Modifier.weight(1f))
                    }
                }

                // White START DAY pill
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                        Text(
                            text = "START DAY $nextDay",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = ch.accentColor,
                            modifier = Modifier.align(Alignment.Center)
                        )
                        Box(
                            modifier = Modifier.size(26.dp).clip(CircleShape).background(ch.accentColor).align(Alignment.CenterEnd),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        // Top overlapping badge (p.1: CUSTOMIZED FOR YOU)
        if (!ch.badgeTop.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = RealGoldBg,
                modifier = Modifier.padding(start = 16.dp).offset(y = (-8).dp)
            ) {
                Text(
                    text = ch.badgeTop,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = RealGoldText,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ChallengeInfoCell(
    icon: ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        }
        Spacer(Modifier.width(6.dp))
        Column {
            Text(value, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
            Text(label, fontSize = 10.sp, color = Color.White.copy(alpha = 0.8f), maxLines = 1)
        }
    }
}

@Composable
private fun BodyFocusRowItem(w: CatalogWorkout, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WorkoutArtwork(
            imageKey = w.imageKey,
            contentDescription = w.title,
            modifier = Modifier.size(86.dp).clip(RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(w.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = RealGuideTextBlack)
            Spacer(Modifier.height(4.dp))
            Text("${w.durationMins} mins · ${w.exerciseCountLabel} Exercises", fontSize = 13.sp, color = RealGuideTextGray)
            Spacer(Modifier.height(6.dp))
            LightningDifficulty(w.difficulty)
        }
    }
}

@Composable
private fun CompactWorkoutRowItem(w: CatalogWorkout, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick).padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WorkoutArtwork(
            imageKey = w.imageKey,
            contentDescription = w.title,
            modifier = Modifier.size(80.dp).clip(RoundedCornerShape(14.dp))
        )
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(w.title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = RealGuideTextBlack, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text("${w.durationMins} min · ${LocalCatalog.difficultyLabel(w.difficulty)}", fontSize = 13.sp, color = RealGuideTextGray)
        }
    }
}

@Composable
private fun QuickFilterChip(label: String, icon: ImageVector, onClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFFEEF1F6),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RealGuideTextBlack)
        }
    }
}

@Composable
private fun SectionHeaderWithMore(title: String, onMore: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = RealGuideTextBlack)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable(onClick = onMore).padding(vertical = 4.dp)
        ) {
            Text("More", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RealBlueAction)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(18.dp))
        }
    }
}
