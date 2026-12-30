package com.homeworkout.clone.ui.theme

import androidx.compose.ui.graphics.Color

// Exact palette calibrated from the Home Workout reference screenshots.
val RealBlueStart = Color(0xFF0075FF)
val RealBlueEnd = Color(0xFF004AFF)
val RealBlueAction = Color(0xFF0055FF)
val RealBlueDeep = Color(0xFF1C34CF)
val RealBlueLight = Color(0xFF4B80ED)
val RealBlueAccent = Color(0xFF005BFF)
val RealConnectBlue = Color(0xFFCCDBFF)
val RealSoftBlueBg = Color(0xFFEBF3FF)
val RealChipBlueBg = Color(0xFFF0F5FF)

val RealDark = Color(0xFF1C212C)
val RealBodyCardDark = Color(0xFF2B354B)
val RealGuideBg = Color(0xFFF6F7FA)
val RealGuideTextBlack = Color(0xFF0D0722)
val RealGuideTextGray = Color(0xFF737985)
val RealTextMuted = Color(0xFF9EA4B0)
val RealSearchBg = Color(0xFFECEDF1)
val RealChipBg = Color(0xFFF0F2F5)
val RealDivider = Color(0xFFECEEF2)
val RealLineColor = Color(0xFFE2E5EC)

val RealOrange = Color(0xFFFF726D)
val RealFlame = Color(0xFFFF4D67)
val RealPink = Color(0xFFF4306D)
val RealPurple = Color(0xFFB48DEF)
val RealYellow = Color(0xFFFCE18A)
val RealSkyBlue = Color(0xFF5EA0DC)
val RealPaleBlue = Color(0xFFEAF2FF)
val RealGoldBg = Color(0xFFF7E5C0)
val RealGoldText = Color(0xFF3E2A07)

// Challenge gradient pairs matching screenshots (p.1 & p.9)
val ChallengeBlue = listOf(Color(0xFF0078FF), Color(0xFF0048F0))
val ChallengeOrange = listOf(Color(0xFFFF861C), Color(0xFFF45800))
val ChallengePurple = listOf(Color(0xFF4D2FB5), Color(0xFF2A196E))
val ChallengeTeal = listOf(Color(0xFF00B7C6), Color(0xFF007D8F))

// Settings colorful icon square colors (p.27)
val SettingGreen = Color(0xFF3BB54A)
val SettingBlue = Color(0xFF1F87F5)
val SettingOrange = Color(0xFFFFA000)
val SettingCyan = Color(0xFF00BCD4)
val SettingPurple = Color(0xFF7244E6)
val SettingSlate = Color(0xFF607685)

// Level chip colors (p.6-7)
val LevelBegBg = Color(0xFFEAF2FF)
val LevelBegText = Color(0xFF0066FF)
val LevelIntBg = Color(0xFFFFF1E0)
val LevelIntText = Color(0xFFF08A00)
val LevelAdvBg = Color(0xFFFFE8ED)
val LevelAdvText = Color(0xFFE33D60)

// BMI segment colors (p.26)
val BmiUnderSevere = Color(0xFF2B55D4)
val BmiUnder = Color(0xFF4F81EE)
val BmiNormal = Color(0xFF54C3D4)
val BmiOver = Color(0xFFF4CE68)
val BmiObese1 = Color(0xFFEF9E58)
val BmiObese2 = Color(0xFFEA4C5C)

// Sporty Athletic Palette — Light
val BrandPrimaryLight = RealBlueAction
val BrandPrimaryDark = RealBlueLight
val BrandPrimaryContainerLight = RealSoftBlueBg
val BrandPrimaryContainerDark = RealBlueDeep

val BrandAccentLight = RealPink
val BrandAccentDark = RealOrange
val BrandAccentContainerLight = RealPaleBlue
val BrandAccentContainerDark = RealDark

val BrandFlame = RealFlame
val HeroNavyStart = RealBlueStart
val HeroNavyEnd = RealBlueEnd
val HeroCrimsonStart = RealOrange
val HeroCrimsonEnd = RealPink

val BgCanvasLight = RealGuideBg
val BgSurfaceLight = Color.White
val BgSurfaceAltLight = RealChipBg
val OutlineLight = RealLineColor
val TextPrimaryLight = RealGuideTextBlack
val TextSecondaryLight = RealGuideTextGray

// Sporty Athletic Palette — Dark
val BgCanvasDark = Color(0xFF141821)
val BgSurfaceDark = RealDark
val BgSurfaceAltDark = Color(0xFF232836)
val OutlineDark = Color(0xFF313748)
val TextPrimaryDark = Color.White
val TextSecondaryDark = Color(0xFFB4BAC8)

// Status & Metrics
val StatusSuccess = Color(0xFF00B86B)
val StatusWarning = Color(0xFFFF9500)
val StatusDanger = RealPink
val StatusInfo = RealBlueLight

// Gradient pairs
val GradientFullBody = ChallengeBlue
val GradientCore = listOf(RealOrange, RealPink)
val GradientChest = listOf(RealBlueLight, RealBlueDeep)
val GradientArms = listOf(RealPurple, RealBlueEnd)
val GradientLegs = listOf(RealBlueStart, RealSkyBlue)
val GradientBack = listOf(RealBlueDeep, RealBlueEnd)
val GradientStretch = listOf(RealYellow, RealOrange)
