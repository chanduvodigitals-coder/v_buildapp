package com.homeworkout.clone.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.homeworkout.clone.ui.MainViewModel
import com.homeworkout.clone.ui.screens.ActiveWorkoutScreen
import com.homeworkout.clone.ui.screens.AllExercisesScreen
import com.homeworkout.clone.ui.screens.AuthScreen
import com.homeworkout.clone.ui.screens.ChallengeListScreen
import com.homeworkout.clone.ui.screens.CollectionListScreen
import com.homeworkout.clone.ui.screens.CustomWorkoutScreen
import com.homeworkout.clone.ui.screens.DiscoverScreen
import com.homeworkout.clone.ui.screens.FirstWorkoutPopupOverlay
import com.homeworkout.clone.ui.screens.HistoryScreen
import com.homeworkout.clone.ui.screens.HomeTrainingScreen
import com.homeworkout.clone.ui.screens.LiveCameraCoachScreen
import com.homeworkout.clone.ui.screens.OnboardingWizardScreen
import com.homeworkout.clone.ui.screens.TrialExpiredLockScreen
import com.homeworkout.clone.ui.screens.WalkingTrackerScreen
import com.homeworkout.clone.ui.screens.WeeklyGoalScreen
import com.homeworkout.clone.ui.screens.WelcomeSplashScreen
import com.homeworkout.clone.ui.screens.MeSettingsScreen
import com.homeworkout.clone.ui.screens.PlanDetailScreen
import com.homeworkout.clone.ui.screens.ReportScreen
import com.homeworkout.clone.ui.screens.SearchScreen
import com.homeworkout.clone.ui.screens.WorkoutPreviewScreen
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideBg

private data class BottomTab(val route: String, val label: String, val icon: ImageVector)

@Composable
fun AppNavHost(viewModel: MainViewModel = hiltViewModel()) {
    val bottomTabs = remember {
        listOf(
            BottomTab("training", "Training", Icons.Default.Timer),
            BottomTab("discover", "Discover", Icons.Default.Explore),
            BottomTab("walk", "Walk", Icons.Default.DirectionsWalk),
            // Temporarily hidden from bottom nav — launching soon (see Settings -> Live Camera AI Coach).
            // Route composable("camera") and LiveCameraCoachScreen remain intact for re-enable anytime.
            // BottomTab("camera", "Camera", Icons.Default.CameraAlt),
            BottomTab("report", "Report", Icons.Default.BarChart),
            BottomTab("settings", "Settings", Icons.Default.Person),
        )
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = bottomTabs.any { it.route == currentRoute }

    val localState by viewModel.localState.collectAsState()
    val initialLocalState by viewModel.initialLocalState.collectAsState()
    val selectedWorkout by viewModel.selectedWorkout.collectAsState()
    val showFeedbackOverlay by viewModel.showPostWorkoutFeedback.collectAsState()
    val todayBreakdown by viewModel.todayBreakdown.collectAsState()
    val coachCheckinState by viewModel.coachCheckinState.collectAsState()
    val activeCheckinResult by viewModel.activeCheckinResult.collectAsState()
    val coachLoading by viewModel.coachLoading.collectAsState()
    val profileBusy by viewModel.profileBusy.collectAsState()
    val entitlement by viewModel.entitlement.collectAsState()
    val billingStatus by viewModel.billingStatus.collectAsState()
    val smartSlots by viewModel.smartSlots.collectAsState()
    val walkSessions by viewModel.walkSessions.collectAsState()
    val walkSaveStatus by viewModel.walkSaveStatus.collectAsState()
    val serverStreak by viewModel.serverStreak.collectAsState()
    val motivationTracks by viewModel.motivationTracks.collectAsState()
    val cameraPauseResponse by viewModel.cameraPauseResponse.collectAsState()
    val cameraAiBusy by viewModel.cameraAiBusy.collectAsState()
    val navContext = androidx.compose.ui.platform.LocalContext.current
    val loadedState = initialLocalState
    if (loadedState == null) {
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxSize().background(Color.White)
        )
        return
    }
    val startDestination = remember {
        if (loadedState.isSignedIn && loadedState.onboardingCompleted) "training" else "welcome"
    }

    val appStrings = remember(localState.languageLabel) {
        com.homeworkout.clone.ui.i18n.AppStrings.forLanguage(localState.languageLabel)
    }
    androidx.compose.runtime.CompositionLocalProvider(
        com.homeworkout.clone.ui.i18n.LocalAppStrings provides appStrings
    ) {
    androidx.compose.foundation.layout.Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = RealGuideBg,
        bottomBar = {
            if (showBottomBar) {
                // Clean pure-white 5-tab bar (Camera temporarily hidden -> Settings "Soon")
                Column(modifier = Modifier.fillMaxWidth().background(Color.White)) {
                    HorizontalDivider(thickness = 1.dp, color = RealDivider)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceAround,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tint = if (selected) RealBlueAction else Color(0xFF838894)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(tab.icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = when (tab.route) {
                                        "training" -> appStrings.tabTraining
                                        "discover" -> appStrings.tabDiscover
                                        "walk" -> appStrings.tabWalk
                                        "camera" -> appStrings.tabCamera
                                        "report" -> appStrings.tabReport
                                        "settings" -> appStrings.tabSettings
                                        else -> tab.label
                                    },
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 10.5.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                    color = tint
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            enterTransition = { androidx.compose.animation.EnterTransition.None },
            exitTransition = { androidx.compose.animation.ExitTransition.None },
            popEnterTransition = { androidx.compose.animation.EnterTransition.None },
            popExitTransition = { androidx.compose.animation.ExitTransition.None },
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("welcome") {
                WelcomeSplashScreen(
                    onGetStarted = { navController.navigate("auth") }
                )
            }
            composable("auth") {
                AuthScreen(
                    onBack = { navController.popBackStack() },
                    onLogin = { email, pass, cb -> viewModel.loginUser(email, pass, cb) },
                    onRegister = { name, email, pass, cb -> viewModel.registerUser(name, email, pass, cb) },
                    onContinueOffline = { name, email -> viewModel.continueOffline(name, email) },
                    onAuthSuccess = { onboardingCompleted ->
                        val dest = if (onboardingCompleted) "training" else "onboarding"
                        navController.navigate(dest) {
                            popUpTo("welcome") { inclusive = true }
                        }
                    }
                )
            }
            composable("onboarding") {
                OnboardingWizardScreen(
                    userName = localState.userName,
                    onSaveSmartSlots = { slots -> viewModel.saveSmartSchedule(slots) },
                    onGeneratePlan = { gender, focus, goals, mot, push, conc, act, days, firstDay, wKg, hCm, cb ->
                        viewModel.submitOnboardingAndGeneratePlan(
                            gender = gender,
                            focusAreas = focus,
                            mainGoals = goals,
                            motivations = mot,
                            pushupLevel = push,
                            concerns = conc,
                            activityLevel = act,
                            weeklyGoalDays = days,
                            firstDayOfWeek = firstDay,
                            weightKg = wKg,
                            heightCm = hCm,
                            onComplete = cb
                        )
                    },
                    onStartWorkoutNow = { plan ->
                        val wid = plan.recommendedWorkoutIds.firstOrNull() ?: 101
                        viewModel.dismissFirstWorkoutPopup()
                        viewModel.openCatalogWorkout(wid)
                        navController.navigate("training") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                        navController.navigate("preview/$wid")
                    },
                    onGoHome = {
                        navController.navigate("training") {
                            popUpTo("onboarding") { inclusive = true }
                        }
                    }
                )
            }
            composable("training") {
                HomeTrainingScreen(
                    localState = localState,
                    serverStreak = serverStreak,
                    entitlement = entitlement,
                    onOpenPaywall = {
                        navController.navigate("settings") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenWorkout = { id ->
                        viewModel.openCatalogWorkout(id)
                        navController.navigate("preview/$id")
                    },
                    onOpenSearch = { navController.navigate("search") },
                    onOpenHistory = { navController.navigate("history") },
                    onOpenChallenges = { navController.navigate("challenges") },
                    onOpenPlan = { slug -> navController.navigate("plan/$slug") },
                    onOpenCustomWorkout = { navController.navigate("custom") },
                    onOpenCollection = { key -> navController.navigate("collection/$key") },
                    onOpenAllExercises = { navController.navigate("exercises") },
                    onGoDiscover = {
                        navController.navigate("discover") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onOpenWeeklyGoal = { navController.navigate("weekly_goal") },
                    onDismissSale = { viewModel.updateSettings(saleDismissed = true) }
                )
            }
            composable("walk") {
                val mergedWalks = remember(walkSessions, localState.walkSessions) {
                    (walkSessions + localState.walkSessions).distinctBy { it.id }
                }
                WalkingTrackerScreen(
                    userName = localState.userName,
                    userWeightKg = localState.currentWeightKg ?: 70.0,
                    isPro = entitlement.isPro,
                    walkSessions = mergedWalks,
                    walkSaveStatus = walkSaveStatus,
                    tracks = motivationTracks,
                    onRefresh = { viewModel.refreshWalkData() },
                    onSaveSession = { req -> viewModel.saveWalkSession(req) },
                    onUploadTrack = { uri, title -> viewModel.uploadMotivationSong(navContext, uri, title) },
                    onDeleteTrack = { id -> viewModel.deleteMotivationSong(id) },
                    onOpenPaywall = {
                        navController.navigate("settings") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable("camera") {
                LiveCameraCoachScreen(
                    userName = localState.userName,
                    aiPauseResponse = cameraPauseResponse,
                    aiBusy = cameraAiBusy,
                    onAskPauseAi = { ex, reps, dur, pauses, reply ->
                        viewModel.askCameraPauseAi(ex, reps, dur, pauses, reply)
                    },
                    onClearPauseAi = { viewModel.clearCameraPauseAi() },
                    onSaveSession = { req -> viewModel.saveCameraSession(req) },
                    onOpenReliefReport = {
                        navController.navigate("report") {
                            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    }
                )
            }
            composable("weekly_goal") {
                WeeklyGoalScreen(
                    initialDays = localState.weeklyGoalDays,
                    initialFirstDay = localState.firstDayOfWeek,
                    onBack = { navController.popBackStack() },
                    onSave = { days, firstDay ->
                        viewModel.setWeeklyGoal(days, firstDay)
                        navController.popBackStack()
                    }
                )
            }
            composable("discover") {
                DiscoverScreen(
                    onOpenWorkout = { id ->
                        viewModel.openCatalogWorkout(id)
                        navController.navigate("preview/$id")
                    },
                    onOpenSearch = { navController.navigate("search") },
                    onOpenHistory = { navController.navigate("history") },
                    onOpenCollection = { key -> navController.navigate("collection/$key") },
                    onOpenChallenges = { navController.navigate("challenges") },
                    onOpenAllExercises = { navController.navigate("exercises") }
                )
            }
            composable("exercises") {
                AllExercisesScreen(onBack = { navController.popBackStack() })
            }
            composable("report") {
                ReportScreen(
                    localState = localState,
                    entitlement = entitlement,
                    serverStreak = serverStreak,
                    todayBreakdown = todayBreakdown,
                    coachState = coachCheckinState,
                    activeCheckin = activeCheckinResult,
                    coachLoading = coachLoading,
                    onRefreshReport = {
                        viewModel.refreshSummary()
                        viewModel.loadCoachCheckin()
                        viewModel.refreshBilling()
                    },
                    onSendCoachCheckin = { text, pain -> viewModel.submitCoachCheckin(text, pain) },
                    onOpenWorkout = { id ->
                        viewModel.openCatalogWorkout(id)
                        navController.navigate("preview/$id")
                    },
                    onOpenHistory = { navController.navigate("history") },
                    onOpenHistoryDate = { dateIso -> navController.navigate("history?date=$dateIso") },
                    onLogWeight = { viewModel.logWeight(it) },
                    onUpdateBodyMetrics = { h, w -> viewModel.setBodyMetrics(h, w) }
                )
            }
            composable("settings") {
                MeSettingsScreen(
                    localState = localState,
                    entitlement = entitlement,
                    billingStatus = billingStatus,
                    smartSlots = smartSlots,
                    onSaveSmartSlots = { slots -> viewModel.saveSmartSchedule(slots) },
                    onUpgradePro = { planCode -> viewModel.upgradeToPro(planCode) },
                    onCancelPro = { viewModel.cancelPro() },
                    onSandboxMode = { mode -> viewModel.setSandboxTierMode(mode) },
                    profileBusy = profileBusy,
                    onUpdateProfile = { name, email, phone, address, bio, notes, cb ->
                        viewModel.updateUserProfile(name, email, phone, address, bio, notes, cb)
                    },
                    onUploadAvatar = { uri, cb ->
                        viewModel.uploadAvatarFromUri(navContext, uri, cb)
                    },
                    onSubmitFeedback = { rating, msg ->
                        viewModel.submitFeedbackOrSuggestion(rating, msg)
                    },
                    onUpdateSettings = { rest, cd, tts, sfx, half, unit, lang, hc ->
                        viewModel.updateSettings(rest, cd, tts, sfx, half, unitSystem = unit, languageLabel = lang, healthConnect = hc)
                    },
                    onUpdateWeeklyGoal = { viewModel.setWeeklyGoalDays(it) },
                    onResetProgress = { viewModel.resetProgress() },
                    onSyncNow = { viewModel.syncUserFromBackend() },
                    onRestartOnboarding = {
                        viewModel.logoutAndRestartOnboarding()
                        navController.navigate("welcome") {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable("search") {
                SearchScreen(
                    recentSearches = localState.recentSearches,
                    onSaveRecent = { viewModel.addRecentSearch(it) },
                    onClearRecent = { viewModel.clearRecentSearches() },
                    onCancel = { navController.popBackStack() },
                    onOpenWorkout = { id ->
                        viewModel.openCatalogWorkout(id)
                        navController.navigate("preview/$id")
                    },
                    onOpenCollection = { key -> navController.navigate("collection/$key") },
                    onOpenAllExercises = { navController.navigate("exercises") }
                )
            }
            composable(
                route = "history?date={date}",
                arguments = listOf(navArgument("date") { type = NavType.StringType; nullable = true; defaultValue = null })
            ) { entry ->
                val initialDate = entry.arguments?.getString("date")
                HistoryScreen(
                    sessions = localState.sessions,
                    initialDateIso = initialDate,
                    onBack = { navController.popBackStack() },
                    onOpenWorkout = { id ->
                        viewModel.openCatalogWorkout(id)
                        navController.navigate("preview/$id")
                    }
                )
            }
            composable("challenges") {
                ChallengeListScreen(
                    completedDaysMap = localState.planCompletedDays,
                    onBack = { navController.popBackStack() },
                    onOpenPlan = { slug -> navController.navigate("plan/$slug") }
                )
            }
            composable(
                route = "plan/{slug}",
                arguments = listOf(navArgument("slug") { type = NavType.StringType })
            ) { entry ->
                val slug = entry.arguments?.getString("slug") ?: "full-body-shred"
                PlanDetailScreen(
                    planSlug = slug,
                    completedDays = localState.planCompletedDays[slug].orEmpty(),
                    onBack = { navController.popBackStack() },
                    onStartDay = { workoutId, pSlug, day ->
                        viewModel.openCatalogWorkout(workoutId, planSlug = pSlug, dayNumber = day)
                        navController.navigate("preview/$workoutId")
                    }
                )
            }
            composable(
                route = "collection/{key}",
                arguments = listOf(navArgument("key") { type = NavType.StringType })
            ) { entry ->
                val key = entry.arguments?.getString("key") ?: "burn_fat"
                CollectionListScreen(
                    collectionKey = key,
                    onBack = { navController.popBackStack() },
                    onOpenWorkout = { id ->
                        viewModel.openCatalogWorkout(id)
                        navController.navigate("preview/$id")
                    }
                )
            }
            composable("custom") {
                CustomWorkoutScreen(
                    customWorkouts = localState.customWorkouts,
                    onBack = { navController.popBackStack() },
                    onSaveCustomWorkout = { viewModel.saveCustomWorkout(it) },
                    onDeleteCustomWorkout = { viewModel.deleteCustomWorkout(it) },
                    onStartCustomWorkout = { cw ->
                        val dto = viewModel.openCustomWorkout(cw)
                        navController.navigate("preview/${dto.id}")
                    }
                )
            }
            composable(
                route = "preview/{workoutId}",
                arguments = listOf(navArgument("workoutId") { type = NavType.IntType })
            ) {
                selectedWorkout?.let { workout ->
                    WorkoutPreviewScreen(
                        workout = workout,
                        pausedProgress = localState.pausedProgress[workout.id],
                        defaultRestSec = (localState.restSec + localState.adaptiveRestOffsetSec).coerceIn(10, 120),
                        defaultCountdownSec = localState.countdownSec,
                        ttsEnabled = localState.ttsEnabled,
                        sfxEnabled = localState.sfxEnabled,
                        adaptiveOffsetSec = localState.adaptiveRestOffsetSec,
                        showFeedbackSheet = showFeedbackOverlay,
                        onDismissFeedbackSheet = { viewModel.dismissPostWorkoutFeedback() },
                        onSubmitFeedback = { rating, note -> viewModel.submitPostWorkoutFeedback(rating, note) },
                        onUpdateSettings = { rest, cd, tts, sfx ->
                            viewModel.updateSettings(restSec = rest, countdownSec = cd, ttsEnabled = tts, sfxEnabled = sfx)
                        },
                        onBack = {
                            viewModel.dismissPostWorkoutFeedback()
                            navController.popBackStack()
                        },
                        onStart = { startIdx ->
                            viewModel.dismissPostWorkoutFeedback()
                            navController.navigate("player/${workout.id}/$startIdx")
                        },
                        onRestart = { viewModel.clearPausedProgress(workout.id) },
                        onUpdateExercises = { viewModel.updateSelectedWorkoutExercises(it) }
                    )
                }
            }
            composable(
                route = "player/{workoutId}/{startIdx}",
                arguments = listOf(
                    navArgument("workoutId") { type = NavType.IntType },
                    navArgument("startIdx") { type = NavType.IntType }
                )
            ) { entry ->
                val startIdx = entry.arguments?.getInt("startIdx") ?: 0
                selectedWorkout?.let { workout ->
                    ActiveWorkoutScreen(
                        workout = workout,
                        startIndex = startIdx,
                        userWeightKg = localState.currentWeightKg ?: 70.0,
                        defaultCountdownSec = localState.countdownSec,
                        defaultRestSec = (localState.restSec + localState.adaptiveRestOffsetSec).coerceIn(10, 120),
                        ttsEnabled = localState.ttsEnabled,
                        sfxEnabled = localState.sfxEnabled,
                        musicEnabledInitial = localState.musicEnabled,
                        musicVolumeInitial = localState.musicVolume,
                        exerciseReactions = localState.exerciseReactions,
                        onExerciseReaction = { exId, reaction -> viewModel.saveExerciseReaction(exId, reaction) },
                        onUpdateRestSec = { newRest -> viewModel.updateSettings(restSec = newRest) },
                        onUpdateMusicPrefs = { enabled, vol ->
                            viewModel.updateSettings(musicEnabled = enabled, musicVolume = vol)
                        },
                        onSavePaused = { idx, total, elapsedSec, quitReason ->
                            viewModel.savePausedProgress(
                                workoutId = workout.id,
                                exerciseIndex = idx,
                                totalExercises = total,
                                elapsedSec = elapsedSec,
                                quitReason = quitReason,
                                promptFeedback = true
                            )
                        },
                        onFinish = { durationSec, startedAtIso, records, rating, kcal ->
                            viewModel.submitCompletedSession(workout, durationSec, startedAtIso, records, rating, kcal)
                            viewModel.submitPostWorkoutFeedback(rating, null)
                            navController.popBackStack()
                        },
                        onExit = { navController.popBackStack() }
                    )
                }
            }
        }
    }

    // Auto-lock overlay when 24h Free Trial or 30d/365d PRO plan expires
    if (localState.isSignedIn &&
        entitlement.accessState == "EXPIRED" &&
        currentRoute != null &&
        currentRoute !in listOf("welcome", "auth", "onboarding", "settings")
    ) {
        TrialExpiredLockScreen(
            entitlement = entitlement,
            onUpgrade = { planCode -> viewModel.upgradeToPro(planCode) },
            onOpenSettings = {
                navController.navigate("settings") {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                }
            },
            onSignOut = {
                viewModel.logoutAndRestartOnboarding()
                navController.navigate("welcome") { popUpTo(0) { inclusive = true } }
            }
        )
    }

    // First Workout popup overlay (PDF page 14) shown once after onboarding completes
    if (currentRoute == "training" && localState.showFirstWorkoutPopup && entitlement.accessState != "EXPIRED") {
        val topTitle = localState.aiPlan?.planTitle ?: "FULL-BODY SCULPT"
        val topWid = localState.aiPlan?.recommendedWorkoutIds?.firstOrNull() ?: 101
        FirstWorkoutPopupOverlay(
            planTitle = topTitle,
            onDismiss = { viewModel.dismissFirstWorkoutPopup() },
            onLetsGo = {
                viewModel.dismissFirstWorkoutPopup()
                viewModel.openCatalogWorkout(topWid)
                navController.navigate("preview/$topWid")
            }
        )
    }
    }
    }
}
