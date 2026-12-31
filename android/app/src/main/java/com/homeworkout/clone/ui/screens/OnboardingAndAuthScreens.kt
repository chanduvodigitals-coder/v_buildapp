package com.homeworkout.clone.ui.screens

import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SignalCellularAlt
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.homeworkout.clone.R
import com.homeworkout.clone.data.local.LocalAiPlan
import com.homeworkout.clone.data.remote.SmartReminderSlotDto
import com.homeworkout.clone.ui.components.WorkoutArtwork
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

private val VBlueStart = Color(0xFF0D72FF)
private val VBlueEnd = Color(0xFF0045F5)
private val VBlueBrush = Brush.horizontalGradient(listOf(VBlueStart, VBlueEnd))
private val VGold = Color(0xFFF5B82E)
private val VDarkText = Color(0xFF101521)
private val VGrayText = Color(0xFF636A76)

/**
 * Welcome / Splash Screen matching Image 1 (V/BUILD Premium Fitness) pixel-for-pixel.
 */
@Composable
fun WelcomeSplashScreen(
    onGetStarted: () -> Unit
) {
    var progress by remember { mutableStateOf(0.15f) }
    val animProgress by animateFloatAsState(targetValue = progress, animationSpec = tween(1400), label = "prep")
    LaunchedEffect(Unit) {
        delay(120)
        progress = 1f
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
    ) {
        // Subtle pale blue circle halo top-right matching Image 1
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color(0xFFF2F6FF),
                radius = size.width * 0.56f,
                center = Offset(size.width * 0.85f, size.height * 0.08f)
            )
            drawCircle(
                color = Color(0xFFF5F7FC),
                radius = size.width * 0.36f,
                center = Offset(size.width * 0.05f, size.height * 0.92f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(10.dp))
            // Official VONE Digitals emblem + V/BUILD wordmark
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(R.drawable.vone_logo_mark),
                        contentDescription = "VONE Logo",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = VBlueStart, fontWeight = FontWeight.Black)) { append("V") }
                        withStyle(SpanStyle(color = VGold, fontWeight = FontWeight.Black)) { append("/") }
                        withStyle(SpanStyle(color = VDarkText, fontWeight = FontWeight.Black)) { append("BUILD") }
                    },
                    fontFamily = OutfitFontFamily,
                    fontSize = 34.sp,
                    letterSpacing = 1.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color(0xFFFFF8E1),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFF5DC96))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color(0xFF9E7412), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PREMIUM FITNESS", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = Color(0xFF6B5314), letterSpacing = 1.sp)
                }
            }

            Spacer(Modifier.height(22.dp))
            Text("LET'S GET TO KNOW YOU", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 12.sp, color = VBlueStart, letterSpacing = 1.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Your fitness journey\nstarts here",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 28.sp,
                lineHeight = 33.sp,
                color = VDarkText,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                WorkoutArtwork(
                    imageKey = "onb_male_standing",
                    contentDescription = "Athlete",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxHeight(0.96f)
                )
            }

            // 3 feature pill chips matching Image 1
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                WelcomeChip(Icons.Default.FitnessCenter, "No equipment")
                WelcomeChip(Icons.Default.TrackChanges, "Personal plan")
            }
            Spacer(Modifier.height(8.dp))
            WelcomeChip(Icons.Default.LocalFireDepartment, "Track progress")

            Spacer(Modifier.height(20.dp))

            // Bottom floating card with progress + GET STARTED >
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PREPARING YOUR DAILY WORKOUT...",
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = VGrayText,
                            letterSpacing = 0.6.sp
                        )
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VGold, modifier = Modifier.size(16.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { animProgress },
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                        color = VBlueEnd,
                        trackColor = Color(0xFFE6ECFA),
                        strokeCap = StrokeCap.Round,
                        gapSize = 0.dp,
                        drawStopIndicator = {}
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .clip(RoundedCornerShape(28.dp))
                            .background(VBlueBrush)
                            .clickable(onClick = onGetStarted),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("GET STARTED", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = Color.White, letterSpacing = 0.8.sp)
                            Spacer(Modifier.width(8.dp))
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeChip(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = VBlueEnd, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(6.dp))
            Text(label, fontFamily = OutfitFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = VDarkText)
        }
    }
}

/**
 * Auth Screen (LOG IN & SIGN UP) matching Images 2 & 3 pixel-for-pixel.
 */
@Composable
fun AuthScreen(
    onBack: () -> Unit,
    onLogin: (email: String, pass: String, onDone: (ok: Boolean, onboardingCompleted: Boolean, err: String?) -> Unit) -> Unit,
    onRegister: (name: String, email: String, pass: String, onDone: (ok: Boolean, onboardingCompleted: Boolean, err: String?) -> Unit) -> Unit,
    onContinueOffline: (name: String, email: String) -> Boolean,
    onAuthSuccess: (onboardingCompleted: Boolean) -> Unit
) {
    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFFAFBFD))
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            IconButton(onClick = onBack, modifier = Modifier.align(Alignment.CenterStart)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VDarkText, modifier = Modifier.size(26.dp))
            }
        }
        Spacer(Modifier.height(10.dp))

        // Official VONE Digitals winged-V app icon
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(R.drawable.vone_logo_mark),
                contentDescription = "VONE Digitals",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(62.dp)
            )
        }
        Spacer(Modifier.height(18.dp))

        // V BUILD badge
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp)).background(VBlueStart),
                contentAlignment = Alignment.Center
            ) {
                Text("V", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Black, fontSize = 19.sp, color = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            Text("BUILD", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Black, fontSize = 22.sp, color = VDarkText, letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(6.dp))
        Box(modifier = Modifier.width(56.dp).height(3.dp).clip(RoundedCornerShape(2.dp)).background(VBlueEnd))

        Spacer(Modifier.height(22.dp))
        Text(
            text = if (isSignUp) "Create your account" else "Welcome back",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 26.sp,
            color = VDarkText
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isSignUp) "Start your fitness journey — it only takes a minute."
            else "Sign in to continue your training and track progress.",
            fontFamily = OutfitFontFamily,
            fontSize = 14.sp,
            color = VGrayText,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(28.dp))

        // Segmented toggle pill LOG IN | SIGN UP
        Surface(
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFFF0F2F7)
        ) {
            Row(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(13.dp))
                        .then(if (!isSignUp) Modifier.background(VBlueBrush) else Modifier)
                        .clickable { isSignUp = false; errorMsg = null },
                    contentAlignment = Alignment.Center
                ) {
                    Text("LOG IN", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = if (!isSignUp) Color.White else VGrayText)
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(13.dp))
                        .then(if (isSignUp) Modifier.background(VBlueBrush) else Modifier)
                        .clickable { isSignUp = true; errorMsg = null },
                    contentAlignment = Alignment.Center
                ) {
                    Text("SIGN UP", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = if (isSignUp) Color.White else VGrayText)
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        if (isSignUp) {
            AuthInputCard(
                value = name,
                onValueChange = { name = it },
                placeholder = "Your name",
                leadingIcon = Icons.Default.Person
            )
            Spacer(Modifier.height(14.dp))
        }
        AuthInputCard(
            value = email,
            onValueChange = { email = it },
            placeholder = "Email address",
            leadingIcon = Icons.Default.Person,
            keyboardType = KeyboardType.Email
        )
        Spacer(Modifier.height(14.dp))
        AuthInputCard(
            value = password,
            onValueChange = { password = it },
            placeholder = "Password",
            leadingIcon = Icons.Default.Lock,
            isPassword = true,
            passwordVisible = showPassword,
            onTogglePassword = { showPassword = !showPassword }
        )

        if (errorMsg != null) {
            Spacer(Modifier.height(12.dp))
            Text(errorMsg!!, fontSize = 13.sp, color = Color(0xFFD93025), textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(
                text = "Continue offline with local AI plan →",
                fontFamily = OutfitFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp,
                color = RealBlueAction,
                modifier = Modifier.clickable {
                    val alreadyDone = onContinueOffline(name.ifBlank { "Athlete" }, email)
                    onAuthSuccess(alreadyDone)
                }
            )
        }

        Spacer(Modifier.height(28.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .clip(RoundedCornerShape(29.dp))
                .background(VBlueBrush)
                .clickable(enabled = !loading) {
                    errorMsg = null
                    if (isSignUp && name.isBlank()) {
                        errorMsg = "Please enter your name"
                        return@clickable
                    }
                    if (!email.contains("@")) {
                        errorMsg = "Please enter a valid email address"
                        return@clickable
                    }
                    if (password.length < 8) {
                        errorMsg = "Password must be at least 8 characters"
                        return@clickable
                    }
                    loading = true
                    if (isSignUp) {
                        onRegister(name, email, password) { ok, done, err ->
                            loading = false
                            if (ok) onAuthSuccess(done) else errorMsg = err
                        }
                    } else {
                        onLogin(email, password) { ok, done, err ->
                            loading = false
                            if (ok) onAuthSuccess(done) else errorMsg = err
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (loading) {
                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(24.dp))
            } else {
                Text(
                    text = if (isSignUp) "CREATE ACCOUNT" else "SIGN IN",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 15.sp,
                    color = Color.White,
                    letterSpacing = 0.8.sp
                )
            }
        }
        Spacer(Modifier.height(22.dp))
    }
}

@Composable
private fun AuthInputCard(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(40.dp).clip(CircleShape).background(Color(0xFFEEF3FF)),
                contentAlignment = Alignment.Center
            ) {
                Icon(leadingIcon, contentDescription = null, tint = VBlueEnd, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Box(modifier = Modifier.weight(1f)) {
                if (value.isEmpty()) {
                    Text(placeholder, fontFamily = OutfitFontFamily, fontSize = 15.sp, color = Color(0xFF7B818C))
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(fontFamily = OutfitFontFamily, fontSize = 15.sp, color = VDarkText),
                    cursorBrush = SolidColor(VBlueEnd),
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    visualTransformation = if (isPassword && !passwordVisible) PasswordVisualTransformation() else VisualTransformation.None,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isPassword && onTogglePassword != null) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEEF3FF))
                        .clickable(onClick = onTogglePassword),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = "Toggle password",
                        tint = VBlueEnd,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Full 11-step Onboarding Wizard matching PDF pages 1–13 exactly:
 * 1: Gender (p.1-2)
 * 2: Focus Area with leader dots (p.3-4)
 * 3: Main Goals photo cards (p.5)
 * 4: Motivations emoji cards (p.6)
 * 5: Push-up capacity (p.7)
 * 6: Body discomfort/concerns (p.8)
 * 7: Activity level (p.9)
 * 8: Weekly goal + 7-day first day (p.10)
 * 9: Weight & Height interactive rulers (p.11)
 * 10: Generating plan ring calling Groq AI backend (p.12)
 * 11: Your plan is ready! (p.13)
 */
@Composable
fun OnboardingWizardScreen(
    userName: String,
    onSaveSmartSlots: (List<SmartReminderSlotDto>) -> Unit = {},
    onGeneratePlan: (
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
    ) -> Unit,
    onStartWorkoutNow: (LocalAiPlan) -> Unit,
    onGoHome: () -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var gender by remember { mutableStateOf("") }
    val focusAreas = remember { mutableStateListOf<String>() }
    val mainGoals = remember { mutableStateListOf<String>() }
    val motivations = remember { mutableStateListOf<String>() }
    var pushupLevel by remember { mutableStateOf("") }
    val concerns = remember { mutableStateListOf<String>() }
    var activityLevel by remember { mutableStateOf("") }
    var weeklyDays by remember { mutableIntStateOf(4) }
    var firstDay by remember { mutableStateOf("SUNDAY") }
    val smartSlots = remember {
        mutableStateListOf(
            SmartReminderSlotDto("MORNING", "07:00", true),
            SmartReminderSlotDto("AFTERNOON", "13:00", false),
            SmartReminderSlotDto("EVENING", "18:30", true)
        )
    }
    var weightKg by remember { mutableDoubleStateOf(74.8) }
    var heightCm by remember { mutableDoubleStateOf(175.0) }
    var useLbs by remember { mutableStateOf(true) }
    var useFt by remember { mutableStateOf(true) }
    var generatedPlan by remember { mutableStateOf<LocalAiPlan?>(null) }
    var genPct by remember { mutableIntStateOf(10) }

    val canProceed = when (step) {
        1 -> gender.isNotEmpty()
        2 -> focusAreas.isNotEmpty()
        3 -> mainGoals.isNotEmpty()
        4 -> motivations.isNotEmpty()
        5 -> pushupLevel.isNotEmpty()
        6 -> true // concerns optional
        7 -> activityLevel.isNotEmpty()
        8 -> true
        9 -> true
        else -> true
    }

    // Trigger Groq AI plan call cleanly on step 10
    LaunchedEffect(step) {
        if (step == 10) {
            onSaveSmartSlots(smartSlots.toList())
            genPct = 12
            var apiDone = false
            onGeneratePlan(
                gender.ifEmpty { "Male" },
                focusAreas.toList().ifEmpty { listOf("Full Body") },
                mainGoals.toList().ifEmpty { listOf("Keep Fit") },
                motivations.toList(),
                pushupLevel.ifEmpty { "Beginner" },
                concerns.toList(),
                activityLevel.ifEmpty { "Lightly active" },
                weeklyDays,
                firstDay,
                weightKg,
                heightCm
            ) { plan ->
                generatedPlan = plan
                apiDone = true
            }
            while (genPct < 92 || !apiDone) {
                delay(90)
                if (genPct < 88) genPct += 4
                else if (apiDone && genPct < 100) genPct += 6
                if (genPct >= 100 && apiDone) break
            }
            genPct = 100
            delay(260)
            step = 11
        }
    }

    if (step == 10) {
        GeneratingPlanScreen(
            percent = genPct,
            weightLabel = if (useLbs) "${"%.1f".format(weightKg * 2.20462)}lb" else "${"%.1f".format(weightKg)}kg",
            heightLabel = if (useFt) {
                val totalIn = (heightCm / 2.54).roundToInt()
                "${totalIn / 12}ft ${totalIn % 12}in"
            } else "${heightCm.roundToInt()}cm",
            level = pushupLevel.ifEmpty { "Beginner" },
            concernsCount = concerns.count { it != "None" }
        )
        return
    }

    if (step == 11 && generatedPlan != null) {
        PlanReadyScreen(
            userName = userName,
            plan = generatedPlan!!,
            onStartNow = { onStartWorkoutNow(generatedPlan!!) },
            onGoHome = onGoHome
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(Color.White)) {
        // Top navigation bar: Back + Progress + Skip (matching PDF p.1–11)
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (step > 1) {
                IconButton(onClick = { step-- }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = VDarkText)
                }
            } else {
                Spacer(Modifier.width(48.dp))
            }
            val smoothStepProgress by animateFloatAsState(
                targetValue = step / 9f,
                animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
                label = "stepProgress"
            )
            LinearProgressIndicator(
                progress = { smoothStepProgress },
                modifier = Modifier.weight(1f).padding(horizontal = 12.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                color = VBlueEnd,
                trackColor = Color(0xFFECEFF4),
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
                drawStopIndicator = {}
            )
            Text(
                text = "Skip",
                fontFamily = OutfitFontFamily,
                fontSize = 14.sp,
                color = VGrayText,
                modifier = Modifier.clickable { step = 10 }.padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "onbStep"
        ) { s ->
            when (s) {
                1 -> StepGender(selected = gender, onSelect = { gender = it })
                2 -> StepFocusAreas(selected = focusAreas, gender = gender) { area ->
                    val singles = listOf("Arm", "Chest", "Abs", "Leg")
                    if (area == "Full Body") {
                        if (focusAreas.contains("Full Body")) {
                            focusAreas.clear()
                        } else {
                            focusAreas.clear()
                            focusAreas.add("Full Body")
                            focusAreas.addAll(singles)
                        }
                    } else {
                        if (focusAreas.contains("Full Body")) {
                            // Full Body was active -> tapping one muscle picks ONLY that muscle
                            focusAreas.clear()
                            focusAreas.add(area)
                        } else {
                            if (focusAreas.contains(area)) {
                                focusAreas.remove(area)
                            } else {
                                focusAreas.add(area)
                            }
                            if (singles.all { focusAreas.contains(it) }) {
                                focusAreas.add("Full Body")
                            }
                        }
                    }
                }
                3 -> StepMainGoals(selected = mainGoals) { g ->
                    if (mainGoals.contains(g)) mainGoals.remove(g) else mainGoals.add(g)
                }
                4 -> StepMotivations(selected = motivations) { m ->
                    if (motivations.contains(m)) motivations.remove(m) else motivations.add(m)
                }
                5 -> StepPushups(selected = pushupLevel, onSelect = { pushupLevel = it })
                6 -> StepConcerns(selected = concerns) { c ->
                    if (c == "None") {
                        concerns.clear(); concerns.add("None")
                    } else {
                        concerns.remove("None")
                        if (concerns.contains(c)) concerns.remove(c) else concerns.add(c)
                    }
                }
                7 -> StepActivityLevel(selected = activityLevel, onSelect = { activityLevel = it })
                8 -> StepWeeklyGoal(
                    days = weeklyDays,
                    firstDay = firstDay,
                    smartSlots = smartSlots,
                    onUpdateSlot = { idx, updated -> smartSlots[idx] = updated },
                    onDays = { weeklyDays = it },
                    onFirstDay = { firstDay = it }
                )
                9 -> StepBodyMetrics(
                    weightKg = weightKg,
                    heightCm = heightCm,
                    useLbs = useLbs,
                    useFt = useFt,
                    onToggleWeightUnit = { useLbs = it },
                    onToggleHeightUnit = { useFt = it },
                    onWeightChange = { weightKg = it },
                    onHeightChange = { heightCm = it }
                )
            }
        }

        // Bottom NEXT / GET MY PLAN button
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(if (canProceed) VBlueBrush else SolidColor(Color(0xFFD0D4DC)))
                    .clickable(enabled = canProceed) { step++ },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (step == 9) "GET MY PLAN" else "NEXT",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 16.sp,
                    color = Color.White,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
private fun StepGender(selected: String, onSelect: (String) -> Unit) {
    val portraitAspect = 560f / 1040f
    val animSpec = spring<Float>(dampingRatio = 0.80f, stiffness = Spring.StiffnessMediumLow)

    val maleSelected = selected == "Male"
    val femaleSelected = selected == "Female"
    val hasSelection = maleSelected || femaleSelected

    // Smooth continuous transition targets for both athletes + rotated royal-blue card
    val maleXFrac by animateFloatAsState(
        targetValue = when {
            maleSelected -> 0.45f
            femaleSelected -> 0.10f
            else -> 0.27f
        },
        animationSpec = animSpec,
        label = "maleX"
    )
    val femaleXFrac by animateFloatAsState(
        targetValue = when {
            femaleSelected -> 0.55f
            maleSelected -> 0.90f
            else -> 0.72f
        },
        animationSpec = animSpec,
        label = "femaleX"
    )
    val maleScale by animateFloatAsState(
        targetValue = when {
            maleSelected -> 1.07f
            femaleSelected -> 0.74f
            else -> 1.0f
        },
        animationSpec = animSpec,
        label = "maleScale"
    )
    val femaleScale by animateFloatAsState(
        targetValue = when {
            femaleSelected -> 1.07f
            maleSelected -> 0.74f
            else -> 1.0f
        },
        animationSpec = animSpec,
        label = "femaleScale"
    )
    val maleAlpha by animateFloatAsState(
        targetValue = if (femaleSelected) 0.34f else 1f,
        animationSpec = tween(280),
        label = "maleAlpha"
    )
    val femaleAlpha by animateFloatAsState(
        targetValue = if (maleSelected) 0.34f else 1f,
        animationSpec = tween(280),
        label = "femaleAlpha"
    )
    val maleLiftDp by animateFloatAsState(
        targetValue = if (femaleSelected) -26f else 0f,
        animationSpec = animSpec,
        label = "maleLift"
    )
    val femaleLiftDp by animateFloatAsState(
        targetValue = if (maleSelected) -26f else 0f,
        animationSpec = animSpec,
        label = "femaleLift"
    )
    val maleLabelAlpha by animateFloatAsState(
        targetValue = if (femaleSelected) 0f else 1f,
        animationSpec = tween(220),
        label = "maleLblA"
    )
    val femaleLabelAlpha by animateFloatAsState(
        targetValue = if (maleSelected) 0f else 1f,
        animationSpec = tween(220),
        label = "femaleLblA"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (hasSelection) 1f else 0f,
        animationSpec = tween(260),
        label = "cardAlpha"
    )
    val cardScale by animateFloatAsState(
        targetValue = if (hasSelection) 1f else 0.72f,
        animationSpec = animSpec,
        label = "cardScale"
    )
    val cardRotation by animateFloatAsState(
        targetValue = if (femaleSelected) -12f else 12f,
        animationSpec = animSpec,
        label = "cardRot"
    )
    val cardXFrac by animateFloatAsState(
        targetValue = if (femaleSelected) 0.55f else 0.45f,
        animationSpec = animSpec,
        label = "cardX"
    )

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))
        Text("What's your gender?", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = VDarkText)
        Spacer(Modifier.height(6.dp))
        Text("Let us know you better", fontFamily = OutfitFontFamily, fontSize = 15.sp, color = Color(0xFF4B5563))
        Spacer(Modifier.height(14.dp))

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val baseH = minOf((maxHeight - 54.dp).coerceAtLeast(260.dp), (maxWidth * 0.62f) / portraitAspect, 460.dp)
            val baseW = baseH * portraitAspect
            val topY = ((maxHeight - (baseH + 40.dp)) / 2f).coerceAtLeast(0.dp)
            val cardW = baseW * 0.72f
            val cardH = baseH * 0.44f
            val cardTopY = topY + baseH * 0.16f

            // Rotated royal-blue card with subtle diagonal glossy sheen matching reference PDF p.2
            Box(
                modifier = Modifier
                    .zIndex(if (hasSelection) 1f else 0f)
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        translationX = (maxWidth.toPx() * cardXFrac) - cardW.toPx() / 2f
                        translationY = cardTopY.toPx()
                        scaleX = cardScale
                        scaleY = cardScale
                        rotationZ = cardRotation
                        alpha = cardAlpha
                    }
                    .width(cardW)
                    .height(cardH)
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF1577FF), Color(0xFF0045F5))))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.08f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.08f)
                            ),
                            start = Offset(0f, 0f),
                            end = Offset(size.width, size.height)
                        )
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.06f),
                        radius = size.width * 0.55f,
                        center = Offset(size.width * 0.25f, size.height * 0.25f)
                    )
                }
            }

            // Male athlete smoothly sliding, scaling, and fading
            Column(
                modifier = Modifier
                    .zIndex(if (maleSelected) 2f else 0.5f)
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        translationX = (maxWidth.toPx() * maleXFrac) - baseW.toPx() / 2f
                        translationY = topY.toPx() + maleLiftDp.dp.toPx()
                        scaleX = maleScale
                        scaleY = maleScale
                        alpha = maleAlpha
                    }
                    .width(baseW),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WorkoutArtwork(
                    imageKey = "onb_male_standing",
                    contentDescription = "Male",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.width(baseW).height(baseH)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Male",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (maleSelected) 20.sp else 18.sp,
                    color = VDarkText,
                    modifier = Modifier.graphicsLayer { alpha = maleLabelAlpha }
                )
            }

            // Female athlete smoothly sliding, scaling, and fading
            Column(
                modifier = Modifier
                    .zIndex(if (femaleSelected) 2f else 0.5f)
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        translationX = (maxWidth.toPx() * femaleXFrac) - baseW.toPx() / 2f
                        translationY = topY.toPx() + femaleLiftDp.dp.toPx()
                        scaleX = femaleScale
                        scaleY = femaleScale
                        alpha = femaleAlpha
                    }
                    .width(baseW),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WorkoutArtwork(
                    imageKey = "onb_female_standing",
                    contentDescription = "Female",
                    contentScale = ContentScale.FillBounds,
                    modifier = Modifier.width(baseW).height(baseH)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Female",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (femaleSelected) 20.sp else 18.sp,
                    color = VDarkText,
                    modifier = Modifier.graphicsLayer { alpha = femaleLabelAlpha }
                )
            }

            // Clean non-overlapping touch zones so tapping left/right always picks cleanly
            Row(modifier = Modifier.fillMaxSize().zIndex(3f)) {
                Box(
                    modifier = Modifier
                        .weight(if (femaleSelected) 0.34f else if (maleSelected) 0.66f else 1f)
                        .fillMaxHeight()
                        .clickable { onSelect("Male") }
                )
                Box(
                    modifier = Modifier
                        .weight(if (maleSelected) 0.34f else if (femaleSelected) 0.66f else 1f)
                        .fillMaxHeight()
                        .clickable { onSelect("Female") }
                )
            }
        }
    }
}

@Composable
private fun StepFocusAreas(selected: List<String>, gender: String, onToggle: (String) -> Unit) {
    val areas = listOf("Full Body", "Arm", "Chest", "Abs", "Leg")
    val isFemale = gender == "Female"
    val portraitAspect = 560f / 1040f
    // Exact normalized (fx, fy) landmarks measured directly from 560x1040 studio onb_*_standing.png
    val dotCoords = if (isFemale) {
        listOf(
            null,                           // Full Body has no pointer line on PDF p.3
            Offset(0.2478f, 0.2525f),       // Arm
            Offset(0.4718f, 0.2579f),       // Chest
            Offset(0.4784f, 0.3802f),       // Abs
            Offset(0.2215f, 0.7313f)        // Leg
        )
    } else {
        listOf(
            null,                           // Full Body has no pointer line on PDF p.3
            Offset(0.3111f, 0.2717f),       // Arm
            Offset(0.4869f, 0.2925f),       // Chest
            Offset(0.5062f, 0.4324f),       // Abs
            Offset(0.3547f, 0.7589f)        // Leg
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Please choose your focus area",
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 21.sp,
            maxLines = 1,
            color = VDarkText,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(18.dp))

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val cardW = maxWidth * 0.45f
            val cardH = 56.dp
            val cardGap = 16.dp
            val stackH = cardH * areas.size + cardGap * (areas.size - 1)
            val stackTop = ((maxHeight - stackH) / 2f).coerceAtLeast(0.dp)

            // Exact 560:1040 portrait box so FillBounds maps normalized anchors with 0px error
            val athleteH = minOf(maxHeight * 0.94f, (maxWidth * 0.62f) / portraitAspect)
            val athleteW = athleteH * portraitAspect
            val athleteRightPad = (-16).dp
            val athleteLeft = maxWidth - athleteW - athleteRightPad
            val athleteTop = ((maxHeight - athleteH) / 2f).coerceAtLeast(0.dp)

            // Tall full-body athlete on right (PDF p.3-4)
            WorkoutArtwork(
                imageKey = if (isFemale) "onb_female_standing" else "onb_male_standing",
                contentDescription = "Body focus guide",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier
                    .offset(x = athleteLeft, y = athleteTop)
                    .width(athleteW)
                    .height(athleteH)
            )

            // Left column of 5 focus pill cards
            Column(
                modifier = Modifier
                    .offset(y = stackTop)
                    .width(cardW),
                verticalArrangement = Arrangement.spacedBy(cardGap)
            ) {
                areas.forEach { area ->
                    val isSel = selected.contains(area)
                    val selFillAlpha by animateFloatAsState(
                        targetValue = if (isSel) 1f else 0f,
                        animationSpec = tween(220),
                        label = "focusFill_$area"
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(cardH)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onToggle(area) },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = if (isSel) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE7E9EE)),
                        shadowElevation = if (isSel) 4.dp else 1.dp
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer { alpha = selFillAlpha }
                                    .background(VBlueBrush)
                            )
                            Box(
                                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = area,
                                    fontFamily = OutfitFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    maxLines = 1,
                                    color = if (isSel) Color.White else VDarkText
                                )
                            }
                        }
                    }
                }
            }

            // Crisp elbow leader lines + white-ringed dark dots drawn ON TOP of athlete (PDF p.3-4)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val lineColor = Color(0xFF9EA5B2)
                val strokePx = 1.1.dp.toPx()
                val whiteR = 5.0.dp.toPx()
                val darkR = 3.0.dp.toPx()
                val cRightPx = cardW.toPx()
                val cHPx = cardH.toPx()
                val cGapPx = cardGap.toPx()
                val sTopPx = stackTop.toPx()
                val aLeftPx = athleteLeft.toPx()
                val aTopPx = athleteTop.toPx()
                val aWPx = athleteW.toPx()
                val aHPx = athleteH.toPx()

                dotCoords.forEachIndexed { idx, norm ->
                    if (norm != null) {
                        val startY = sTopPx + idx * (cHPx + cGapPx) + cHPx * 0.5f
                        val start = Offset(cRightPx, startY)
                        val end = Offset(aLeftPx + norm.x * aWPx, aTopPx + norm.y * aHPx)
                        val elbow = Offset(end.x, startY)
                        drawLine(lineColor, start, elbow, strokeWidth = strokePx)
                        drawLine(lineColor, elbow, end, strokeWidth = strokePx)
                        drawCircle(Color.White, radius = whiteR, center = end)
                        drawCircle(VDarkText, radius = darkR, center = end)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepMainGoals(selected: List<String>, onToggle: (String) -> Unit) {
    val goals = listOf(
        Triple("Lose Weight", "hero_lose_weight", "Burn fat & slim down"),
        Triple("Build Muscle", "hero_six_pack", "Sculpt lean strength"),
        Triple("Keep Fit", "hero_full_body", "Stay active & healthy")
    )
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        Text("What are your main goals?", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = VDarkText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            goals.forEach { (title, img, _) ->
                val isSel = selected.contains(title)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onToggle(title) },
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSel) Color(0xFFEEF4FF) else Color.White,
                    border = androidx.compose.foundation.BorderStroke(if (isSel) 2.dp else 1.dp, if (isSel) VBlueEnd else Color(0xFFE7E9EE)),
                    shadowElevation = 2.dp
                ) {
                    Row(modifier = Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                        Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = VDarkText, modifier = Modifier.weight(1f).padding(start = 24.dp))
                        WorkoutArtwork(
                            imageKey = img,
                            contentDescription = title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.width(126.dp).fillMaxHeight().clip(RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepMotivations(selected: List<String>, onToggle: (String) -> Unit) {
    val items = listOf("\uD83D\uDE04" to "Feel confident", "\uD83C\uDF88" to "Release stress", "\uD83D\uDCAA" to "Improve health", "\uD83C\uDF1E" to "Boost energy")
    StepEmojiCardList(title = "What motivates you the\nmost?", items = items, selected = selected, onToggle = onToggle)
}

@Composable
private fun StepActivityLevel(selected: String, onSelect: (String) -> Unit) {
    val items = listOf("\uD83E\uDDD1\u200D\uD83D\uDCBB" to "Sedentary", "\uD83D\uDEB6" to "Lightly active", "\uD83C\uDFC3" to "Moderately active", "\uD83E\uDD70" to "Very active")
    StepEmojiCardList(title = "What's your activity level?", items = items, selected = listOf(selected), onToggle = onSelect)
}

@Composable
private fun StepEmojiCardList(title: String, items: List<Pair<String, String>>, selected: List<String>, onToggle: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = VDarkText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            items.forEach { (emoji, label) ->
                val isSel = selected.contains(label)
                Surface(
                    modifier = Modifier.fillMaxWidth().height(74.dp).clip(RoundedCornerShape(16.dp)).clickable { onToggle(label) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSel) Color.Transparent else Color.White,
                    border = if (isSel) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE7E9EE)),
                    shadowElevation = if (isSel) 3.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().then(if (isSel) Modifier.background(VBlueBrush) else Modifier).padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(emoji, fontSize = 26.sp)
                        Spacer(Modifier.width(16.dp))
                        Text(label, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = if (isSel) Color.White else VDarkText)
                    }
                }
            }
        }
    }
}

@Composable
private fun StepPushups(selected: String, onSelect: (String) -> Unit) {
    val items = listOf(
        Triple("\u261D\uFE0F", "Beginner", "3-5 push-ups"),
        Triple("\u270C\uFE0F", "Intermediate", "5-10 push-ups"),
        Triple("\uD83D\uDC4D", "Advanced", "At least 10")
    )
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(10.dp))
        Text("How many push-ups can you\ndo at one time?", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, color = VDarkText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
            items.forEach { (emoji, label, sub) ->
                val isSel = selected == label
                Surface(
                    modifier = Modifier.fillMaxWidth().height(84.dp).clip(RoundedCornerShape(16.dp)).clickable { onSelect(label) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSel) Color.Transparent else Color.White,
                    border = if (isSel) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE7E9EE)),
                    shadowElevation = if (isSel) 3.dp else 1.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().then(if (isSel) Modifier.background(VBlueBrush) else Modifier).padding(horizontal = 22.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(emoji, fontSize = 26.sp)
                        Spacer(Modifier.width(16.dp))
                        Column {
                            Text(label, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = if (isSel) Color.White else VDarkText)
                            Spacer(Modifier.height(3.dp))
                            Text(sub, fontFamily = OutfitFontFamily, fontSize = 13.sp, color = if (isSel) Color.White.copy(alpha = 0.85f) else VGrayText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepConcerns(selected: List<String>, onToggle: (String) -> Unit) {
    val concernsList = listOf("Knee", "Lower back", "Shoulder", "Ankle", "Wrist", "None")
    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(8.dp))
        Text("Any discomfort or concerns\nwith your body?", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 23.sp, color = VDarkText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(16.dp))

        // First-aid lavender info banner matching PDF p.8
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF1F2FA), modifier = Modifier.fillMaxWidth()) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.MedicalServices, contentDescription = null, tint = Color(0xFFE53935), modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(14.dp))
                Text("This helps us focus on areas needing extra care and customize your fitness journey.", fontFamily = OutfitFontFamily, fontSize = 13.sp, lineHeight = 18.sp, color = Color(0xFF474C56))
            }
        }
        Spacer(Modifier.height(16.dp))

        LazyColumn(modifier = Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(concernsList) { c ->
                val isSel = selected.contains(c)
                Surface(
                    modifier = Modifier.fillMaxWidth().height(64.dp).clip(RoundedCornerShape(16.dp)).clickable { onToggle(c) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSel) Color.Transparent else Color.White,
                    border = if (isSel) null else androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE7E9EE))
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().then(if (isSel) Modifier.background(VBlueBrush) else Modifier).padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(c, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = if (isSel) Color.White else VDarkText, modifier = Modifier.weight(1f))
                        if (isSel) {
                            Box(modifier = Modifier.size(24.dp).clip(CircleShape).background(Color.White), contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Check, contentDescription = null, tint = VBlueEnd, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepWeeklyGoal(
    days: Int,
    firstDay: String,
    smartSlots: List<SmartReminderSlotDto>,
    onUpdateSlot: (Int, SmartReminderSlotDto) -> Unit,
    onDays: (Int) -> Unit,
    onFirstDay: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var open by remember { mutableStateOf(false) }
    val allDays = listOf("SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(8.dp))
        Text("Set your weekly goal", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, color = VDarkText)
        Spacer(Modifier.height(8.dp))
        Text("We recommend training at least 3 days weekly\nfor a better result.", fontFamily = OutfitFontFamily, fontSize = 14.sp, color = VGrayText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("\uD83C\uDFAF", fontSize = 18.sp); Spacer(Modifier.width(8.dp))
            Text("Weekly training days", fontFamily = OutfitFontFamily, fontSize = 15.sp, color = VGrayText)
        }
        Spacer(Modifier.height(18.dp))
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val gap = 12.dp
            val cw = (maxWidth - gap * 3) / 4f
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(gap), modifier = Modifier.fillMaxWidth()) {
                    (1..4).forEach { d -> GoalMiniTile(d, d == days, Modifier.width(cw).height(54.dp)) { onDays(d) } }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    (5..7).forEach { d -> GoalMiniTile(d, d == days, Modifier.width(cw).height(54.dp)) { onDays(d) } }
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("\uD83D\uDCC5", fontSize = 18.sp); Spacer(Modifier.width(8.dp))
            Text("First day of week", fontFamily = OutfitFontFamily, fontSize = 15.sp, color = VGrayText)
        }
        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(12.dp)).border(1.dp, if (open) VBlueEnd else Color(0xFFE5E7EB), RoundedCornerShape(12.dp)).clickable { open = !open },
            color = Color.White,
            shape = RoundedCornerShape(12.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp), contentAlignment = Alignment.Center) {
                Text(firstDay, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = VDarkText)
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = VDarkText, modifier = Modifier.align(Alignment.CenterEnd))
            }
        }
        if (open) {
            Surface(modifier = Modifier.fillMaxWidth().padding(top = 6.dp).border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp)), color = Color.White, shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    allDays.forEach { opt ->
                        val isSel = opt == firstDay
                        Box(
                            modifier = Modifier.fillMaxWidth().background(if (isSel) Color(0xFFEEF4FF) else Color.White).clickable { onFirstDay(opt); open = false }.padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(opt, fontFamily = OutfitFontFamily, fontWeight = if (isSel) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 13.sp, color = if (isSel) VBlueEnd else VDarkText)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Schedule, contentDescription = null, tint = VBlueEnd, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Preferred workout alert times (optional)", fontFamily = OutfitFontFamily, fontSize = 14.sp, color = VGrayText)
        }
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            smartSlots.forEachIndexed { idx, slot ->
                val shortLabel = when (slot.timeSlot) {
                    "MORNING" -> "Morning"
                    "AFTERNOON" -> "Afternoon"
                    else -> "Evening"
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (slot.enabled) Color(0xFFEEF4FF) else Color(0xFFF6F7FA),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (slot.enabled) VBlueEnd else Color(0xFFE5E7EB)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { onUpdateSlot(idx, slot.copy(enabled = !slot.enabled)) }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = shortLabel,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = if (slot.enabled) VBlueEnd else VGrayText
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = slot.timeHhmm,
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = if (slot.enabled) VDarkText else VGrayText,
                            modifier = Modifier.clickable {
                                val parts = slot.timeHhmm.split(":")
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        onUpdateSlot(idx, slot.copy(enabled = true, timeHhmm = String.format("%02d:%02d", h, m)))
                                    },
                                    parts.getOrNull(0)?.toIntOrNull() ?: 7,
                                    parts.getOrNull(1)?.toIntOrNull() ?: 0,
                                    true
                                ).show()
                            }
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "Tap card to toggle · Tap time to change",
            fontSize = 11.sp,
            color = VGrayText
        )
    }
}

@Composable
private fun GoalMiniTile(day: Int, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (selected) Modifier.background(VBlueBrush) else Modifier.background(Color.White).border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp)))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text("$day", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = if (selected) Color.White else VDarkText)
    }
}

@Composable
private fun StepBodyMetrics(
    weightKg: Double,
    heightCm: Double,
    useLbs: Boolean,
    useFt: Boolean,
    onToggleWeightUnit: (Boolean) -> Unit,
    onToggleHeightUnit: (Boolean) -> Unit,
    onWeightChange: (Double) -> Unit,
    onHeightChange: (Double) -> Unit
) {
    var editWeightOpen by remember { mutableStateOf(false) }
    var editHeightOpen by remember { mutableStateOf(false) }
    val latestWeight by rememberUpdatedState(weightKg)
    val latestHeight by rememberUpdatedState(heightCm)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(10.dp))
        Text("Let us know you better", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, color = VDarkText)
        Spacer(Modifier.height(6.dp))
        Text("Tap the number or drag the ruler to adjust", fontFamily = OutfitFontFamily, fontSize = 14.sp, color = VGrayText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(28.dp))

        // Weight header + unit toggle
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Weight", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = VDarkText)
            UnitTogglePill("kg", "lbs", useLbs, onToggleWeightUnit)
        }
        Spacer(Modifier.height(12.dp))
        val displayW = if (useLbs) weightKg * 2.20462 else weightKg
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricStepBtn("−") { onWeightChange((latestWeight - (if (useLbs) 0.4536 else 0.5)).coerceIn(30.0, 200.0)) }
            Spacer(Modifier.width(18.dp))
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = VBlueEnd, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)) { append("%.1f".format(displayW)) }
                    withStyle(SpanStyle(color = VDarkText, fontSize = 15.sp, fontWeight = FontWeight.Bold)) { append(if (useLbs) "  lbs" else "  kg") }
                },
                fontFamily = OutfitFontFamily,
                modifier = Modifier.clickable { editWeightOpen = true }.padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Spacer(Modifier.width(18.dp))
            MetricStepBtn("+") { onWeightChange((latestWeight + (if (useLbs) 0.4536 else 0.5)).coerceIn(30.0, 200.0)) }
        }
        Spacer(Modifier.height(8.dp))
        TickRuler(
            value = weightKg,
            min = 30.0,
            max = 200.0,
            onDragDelta = { delta -> onWeightChange((latestWeight - delta * 0.14).coerceIn(30.0, 200.0)) }
        )

        Spacer(Modifier.height(34.dp))

        // Height header + unit toggle
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Height", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, color = VDarkText)
            UnitTogglePill("cm", "ft", useFt, onToggleHeightUnit)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetricStepBtn("−") { onHeightChange((latestHeight - (if (useFt) 2.54 else 1.0)).coerceIn(110.0, 230.0)) }
            Spacer(Modifier.width(18.dp))
            if (useFt) {
                val totalIn = (heightCm / 2.54).roundToInt()
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = VBlueEnd, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)) { append("${totalIn / 12}") }
                        withStyle(SpanStyle(color = VDarkText, fontSize = 15.sp, fontWeight = FontWeight.Bold)) { append(" ft  ") }
                        withStyle(SpanStyle(color = VBlueEnd, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)) { append("${totalIn % 12}") }
                        withStyle(SpanStyle(color = VDarkText, fontSize = 15.sp, fontWeight = FontWeight.Bold)) { append(" in") }
                    },
                    fontFamily = OutfitFontFamily,
                    modifier = Modifier.clickable { editHeightOpen = true }.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            } else {
                Text(
                    text = buildAnnotatedString {
                        withStyle(SpanStyle(color = VBlueEnd, fontSize = 36.sp, fontWeight = FontWeight.ExtraBold)) { append("${heightCm.roundToInt()}") }
                        withStyle(SpanStyle(color = VDarkText, fontSize = 15.sp, fontWeight = FontWeight.Bold)) { append("  cm") }
                    },
                    fontFamily = OutfitFontFamily,
                    modifier = Modifier.clickable { editHeightOpen = true }.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
            Spacer(Modifier.width(18.dp))
            MetricStepBtn("+") { onHeightChange((latestHeight + (if (useFt) 2.54 else 1.0)).coerceIn(110.0, 230.0)) }
        }
        Spacer(Modifier.height(8.dp))
        TickRuler(
            value = heightCm,
            min = 110.0,
            max = 230.0,
            onDragDelta = { delta -> onHeightChange((latestHeight - delta * 0.16).coerceIn(110.0, 230.0)) }
        )
        Spacer(Modifier.height(16.dp))
    }

    if (editWeightOpen) {
        var txt by remember { mutableStateOf("%.1f".format(if (useLbs) weightKg * 2.20462 else weightKg)) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editWeightOpen = false },
            containerColor = Color.White,
            title = { Text("Enter Weight (${if (useLbs) "lbs" else "kg"})", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = txt,
                    onValueChange = { txt = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        txt.toDoubleOrNull()?.let { v ->
                            val kg = if (useLbs) v / 2.20462 else v
                            onWeightChange(kg.coerceIn(30.0, 200.0))
                        }
                        editWeightOpen = false
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = VBlueEnd)
                ) { Text("Set") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { editWeightOpen = false }) { Text("Cancel") }
            }
        )
    }

    if (editHeightOpen) {
        var txt by remember { mutableStateOf("${heightCm.roundToInt()}") }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editHeightOpen = false },
            containerColor = Color.White,
            title = { Text("Enter Height (cm)", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = txt,
                    onValueChange = { txt = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                androidx.compose.material3.Button(
                    onClick = {
                        txt.toDoubleOrNull()?.let { cm ->
                            onHeightChange(cm.coerceIn(110.0, 230.0))
                        }
                        editHeightOpen = false
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = VBlueEnd)
                ) { Text("Set") }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { editHeightOpen = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun MetricStepBtn(symbol: String, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color(0xFFEEF4FF),
        modifier = Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(symbol, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Black, fontSize = 22.sp, color = VBlueEnd)
        }
    }
}

@Composable
private fun UnitTogglePill(left: String, right: String, rightSelected: Boolean, onToggle: (Boolean) -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFECEFF4)) {
        Row(modifier = Modifier.padding(2.dp)) {
            Box(
                modifier = Modifier.clip(RoundedCornerShape(18.dp)).then(if (!rightSelected) Modifier.background(VBlueBrush) else Modifier).clickable { onToggle(false) }.padding(horizontal = 16.dp, vertical = 6.dp)
            ) { Text(left, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (!rightSelected) Color.White else VGrayText) }
            Box(
                modifier = Modifier.clip(RoundedCornerShape(18.dp)).then(if (rightSelected) Modifier.background(VBlueBrush) else Modifier).clickable { onToggle(true) }.padding(horizontal = 16.dp, vertical = 6.dp)
            ) { Text(right, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = if (rightSelected) Color.White else VGrayText) }
        }
    }
}

@Composable
private fun TickRuler(value: Double, min: Double, max: Double, onDragDelta: (Float) -> Unit) {
    val currentOnDrag by rememberUpdatedState(onDragDelta)
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .pointerInput(min, max) {
                detectHorizontalDragGestures { change, dragAmount ->
                    change.consume()
                    currentOnDrag(dragAmount)
                }
            }
    ) {
        val midX = size.width / 2f
        val tickStep = 14f
        val count = (size.width / tickStep).toInt()
        val frac = ((value - min) / (max - min)).toFloat() * 100f
        for (i in -count / 2..count / 2) {
            val idx = (frac + i).roundToInt()
            val x = midX + i * tickStep
            val isMajor = idx % 5 == 0
            drawLine(
                color = if (isMajor) Color(0xFFC0C6D0) else Color(0xFFE3E7EE),
                start = Offset(x, if (isMajor) 10f else 22f),
                end = Offset(x, 48f),
                strokeWidth = if (isMajor) 2.5f else 1.5f
            )
        }
        drawLine(color = VBlueEnd, start = Offset(midX, 0f), end = Offset(midX, 54f), strokeWidth = 3.5f, cap = StrokeCap.Round)
    }
}

@Composable
private fun GeneratingPlanScreen(percent: Int, weightLabel: String, heightLabel: String, level: String, concernsCount: Int) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.White).padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("GENERATING THE PLAN\nFOR YOU", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = VDarkText, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Text("Preparing your plan based on your goal...", fontFamily = OutfitFontFamily, fontSize = 14.sp, color = VGrayText)
        Spacer(Modifier.height(44.dp))

        Box(modifier = Modifier.size(196.dp), contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawArc(color = Color(0xFFF0F2F6), startAngle = 0f, sweepAngle = 360f, useCenter = false, style = Stroke(width = 22.dp.toPx()))
                drawArc(color = VBlueEnd, startAngle = -90f, sweepAngle = (percent / 100f) * 360f, useCenter = false, style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round))
            }
            Text("$percent%", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 42.sp, color = VDarkText)
        }
        Spacer(Modifier.height(42.dp))
        GenStepRow("Analyze your body: $heightLabel, $weightLabel", done = percent >= 30)
        Spacer(Modifier.height(12.dp))
        GenStepRow("Adjust your fitness level: $level", done = percent >= 65)
        Spacer(Modifier.height(12.dp))
        GenStepRow(
            if (concernsCount > 0) "Filtering safe moves for $concernsCount concern(s)" else "Building AI personalized workouts",
            done = percent >= 95
        )
    }
}

@Composable
private fun GenStepRow(text: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        if (done) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color(0xFF7CA7FA), modifier = Modifier.size(20.dp))
        } else {
            CircularProgressIndicator(color = VBlueEnd, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(text, fontFamily = OutfitFontFamily, fontSize = 14.sp, color = if (done) VGrayText else VDarkText)
    }
}

@Composable
private fun PlanReadyScreen(
    userName: String,
    plan: LocalAiPlan,
    onStartNow: () -> Unit,
    onGoHome: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.White)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.height(12.dp))
        WorkoutArtwork(
            imageKey = "avatar_coach_clipboard",
            contentDescription = "Coach",
            contentScale = ContentScale.Fit,
            modifier = Modifier.size(92.dp).clip(CircleShape)
        )
        Spacer(Modifier.height(12.dp))
        Text("Your plan is ready!", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp, color = VDarkText)
        Spacer(Modifier.height(6.dp))
        Text(
            text = if (userName.isNotBlank()) "We personalized this AI plan for $userName" else "We have selected this plan that suits you best",
            fontFamily = OutfitFontFamily,
            fontSize = 14.sp,
            color = VGrayText,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(22.dp))

        // Vivid royal-blue plan card matching PDF p.13
        Box(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(VBlueBrush)
                    .padding(20.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(plan.planTitle, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Black, fontSize = 22.sp, color = Color.White, modifier = Modifier.fillMaxWidth(0.75f))
                    Spacer(Modifier.height(18.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PlanStatTile(Icons.Default.CalendarMonth, plan.dailyTimeLabel, "Daily Time", Modifier.weight(1f))
                        PlanStatTile(Icons.Default.SignalCellularAlt, plan.levelLabel, "Level", Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PlanStatTile(Icons.Default.TrackChanges, plan.targetAreaLabel, "Target area", Modifier.weight(1f))
                        PlanStatTile(Icons.Default.Check, plan.equipmentLabel, "Equipment", Modifier.weight(1f))
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xFFFFE6BF),
                modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp)
            ) {
                Text("CUSTOMIZED FOR YOU", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 11.sp, color = Color(0xFF4A3712), modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        // AI coaching note & safety filter badges
        Surface(shape = RoundedCornerShape(16.dp), color = Color(0xFFF3F6FD), modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = VBlueEnd, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Smart Coach", fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = VBlueEnd)
                }
                Spacer(Modifier.height(6.dp))
                Text(plan.coachingNote, fontFamily = OutfitFontFamily, fontSize = 13.sp, lineHeight = 19.sp, color = VDarkText)
                if (plan.safetyFilters.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    plan.safetyFilters.take(3).forEach { f ->
                        Text("• $f", fontFamily = OutfitFontFamily, fontSize = 12.sp, color = VGrayText)
                    }
                }
            }
        }

        Spacer(Modifier.height(26.dp))
        Box(
            modifier = Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(28.dp)).background(VBlueBrush).clickable(onClick = onStartNow),
            contentAlignment = Alignment.Center
        ) {
            Text("START NOW", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White, letterSpacing = 0.8.sp)
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = "Go to homepage",
            fontFamily = OutfitFontFamily,
            fontSize = 14.sp,
            color = VGrayText,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier.clickable(onClick = onGoHome).padding(8.dp)
        )
    }
}

@Composable
private fun PlanStatTile(icon: androidx.compose.ui.graphics.vector.ImageVector, value: String, label: String, modifier: Modifier) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(8.dp))
        Column {
            Text(value, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color.White, maxLines = 1)
            Text(label, fontFamily = OutfitFontFamily, fontSize = 11.sp, color = Color.White.copy(alpha = 0.8f))
        }
    }
}

/**
 * First Workout bottom popup over Home screen matching PDF page 14.
 */
@Composable
fun FirstWorkoutPopupOverlay(
    planTitle: String,
    onDismiss: () -> Unit,
    onLetsGo: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.55f))
            .clickable(onClick = onDismiss)
    ) {
        Column(modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .padding(start = 18.dp, bottom = 10.dp)
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.35f))
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                    .background(VBlueBrush)
                    .clickable(enabled = false) {}
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                WorkoutArtwork(
                    imageKey = "hero_full_body",
                    contentDescription = "First workout",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth(0.8f).height(180.dp).clip(RoundedCornerShape(18.dp))
                )
                Spacer(Modifier.height(20.dp))
                Text(
                    text = "Embark on your\nfirst workout!",
                    fontFamily = OutfitFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Try these top exercises for a $planTitle!",
                    fontFamily = OutfitFontFamily,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(27.dp))
                        .background(Color.White)
                        .clickable(onClick = onLetsGo),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Let's Go!", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = VDarkText)
                }
            }
        }
    }
}
