package com.homeworkout.clone.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.MotionEvent
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.homeworkout.clone.BuildConfig
import com.homeworkout.clone.core.alarm.NotificationHelper
import com.homeworkout.clone.data.remote.MotivationTrackDto
import com.homeworkout.clone.data.remote.RoutePointDto
import com.homeworkout.clone.data.remote.WalkSessionItemDto
import com.homeworkout.clone.data.remote.WalkSessionRequest
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideBg
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private fun isSystemLocationEnabled(context: Context): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        lm.isLocationEnabled
    } else {
        runCatching {
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }.getOrDefault(false)
    }
}

private fun buildGoogleMapsIframeHtml(lat: Double, lng: Double, zoom: Int, satellite: Boolean): String {
    val layer = if (satellite) "k" else "m"
    val embedUrl = String.format(
        Locale.US,
        "https://maps.google.com/maps?q=%.6f,%.6f&ll=%.6f,%.6f&z=%d&t=%s&hl=en&output=embed",
        lat, lng, lat, lng, zoom, layer
    )
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=2.0, user-scalable=yes" />
          <style>
            html, body { margin: 0; padding: 0; width: 100%; height: 100%; overflow: hidden; background: #e8eef5; }
            iframe { border: 0; width: 100%; height: 100%; display: block; }
          </style>
        </head>
        <body>
          <iframe src="$embedUrl" allowfullscreen loading="eager" referrerpolicy="no-referrer-when-downgrade"></iframe>
        </body>
        </html>
    """.trimIndent()
}

private fun haversineM(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
    val r = 6_371_000.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLon = Math.toRadians(lon2 - lon1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
    return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
}

/**
 * GPS Walking Tracker Tab with start-point capture, live distance/pace/calories/steps,
 * toggleable slowdown alert, mid-walk TTS motivation, and PRO custom motivation songs.
 */
@SuppressLint("MissingPermission")
@Composable
fun WalkingTrackerScreen(
    userName: String,
    userWeightKg: Double,
    isPro: Boolean,
    walkSessions: List<WalkSessionItemDto>,
    walkSaveStatus: String? = null,
    tracks: List<MotivationTrackDto>,
    onRefresh: () -> Unit,
    onSaveSession: (WalkSessionRequest) -> Unit,
    onUploadTrack: (Uri, String) -> Unit,
    onDeleteTrack: (String) -> Unit,
    onOpenPaywall: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasLocationPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        )
    }
    var systemGpsOn by remember { mutableStateOf(isSystemLocationEnabled(context)) }
    var tracking by remember { mutableStateOf(false) }
    var elapsedSec by remember { mutableIntStateOf(0) }
    var distanceM by remember { mutableDoubleStateOf(0.0) }
    var stepsCount by remember { mutableIntStateOf(0) }
    var currentSpeedKmh by remember { mutableDoubleStateOf(0.0) }
    var slowdownAlertsEnabled by remember { mutableStateOf(true) }
    var slowdownCount by remember { mutableIntStateOf(0) }
    var statusText by remember { mutableStateOf("Tap Start to capture GPS start point") }
    var liveLat by remember { mutableStateOf<Double?>(null) }
    var liveLng by remember { mutableStateOf<Double?>(null) }
    var liveAccuracyM by remember { mutableStateOf<Float?>(null) }
    var liveProvider by remember { mutableStateOf("") }
    var startLat by remember { mutableStateOf<Double?>(null) }
    var startLng by remember { mutableStateOf<Double?>(null) }
    var startAccuracyM by remember { mutableStateOf<Float?>(null) }
    var lastLat by remember { mutableStateOf<Double?>(null) }
    var lastLng by remember { mutableStateOf<Double?>(null) }
    var lastFixTimeMs by remember { mutableStateOf(0L) }
    var awaitingStartFix by remember { mutableStateOf(false) }
    var startLockRequestedMs by remember { mutableStateOf(0L) }
    var bestCandidateLoc by remember { mutableStateOf<Location?>(null) }
    var resetMapTrigger by remember { mutableIntStateOf(0) }
    var startIso by remember { mutableStateOf("") }
    var lastSlowWarnSec by remember { mutableIntStateOf(-99) }
    var lastMotivateDist by remember { mutableDoubleStateOf(0.0) }
    var slowDurationSec by remember { mutableIntStateOf(0) }
    var startWhenPermGranted by remember { mutableStateOf(false) }
    val route = remember { mutableStateListOf<RoutePointDto>() }

    var playingTrackId by remember { mutableStateOf<String?>(null) }
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var initialStepsBase by remember { mutableIntStateOf(-1) }

    LaunchedEffect(Unit) { onRefresh() }

    // Re-check location permission & phone GPS switch whenever user returns from Settings
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasLocationPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                systemGpsOn = isSystemLocationEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(Unit) {
        var inst: TextToSpeech? = null
        inst = TextToSpeech(context.applicationContext) { st ->
            if (st == TextToSpeech.SUCCESS) {
                inst?.language = Locale.US
                inst?.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
            }
        }
        tts = inst
        onDispose {
            inst?.shutdown()
            runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
        }
    }

    fun speakWithDucking(msg: String) {
        mediaPlayer?.setVolume(0.2f, 0.2f)
        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "walk_${System.currentTimeMillis()}")
        mediaPlayer?.setVolume(0.85f, 0.85f)
    }

    val permLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val fine = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPerm = fine
        if (fine && startWhenPermGranted) {
            startWhenPermGranted = false
            tracking = true
            elapsedSec = 0
            distanceM = 0.0
            stepsCount = 0
            initialStepsBase = -1
            slowdownCount = 0
            slowDurationSec = 0
            lastMotivateDist = 0.0
            lastSlowWarnSec = -99
            // Wait for a FRESH accurate live GPS fix (never drop Start S pin on a stale cached street!)
            startLat = null; startLng = null; startAccuracyM = null
            lastLat = null; lastLng = null; lastFixTimeMs = 0L
            bestCandidateLoc = null
            awaitingStartFix = true
            startLockRequestedMs = System.currentTimeMillis()
            route.clear()
            resetMapTrigger++
            statusText = "Locking exact GPS start point..."
            startIso = Instant.now().toString()
            speakWithDucking("Walking started! Locking your starting point.")
        } else if (!fine) {
            startWhenPermGranted = false
            statusText = "Location permission denied — grant location to track live GPS."
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            onUploadTrack(uri, "Walk Song ${tracks.size + 1}")
        }
    }

    // Live FusedLocationProvider (fast indoor Wi-Fi/Cell + outdoor GPS) + LocationManager fallback
    DisposableEffect(hasLocationPerm, systemGpsOn, tracking) {
        if (!hasLocationPerm) return@DisposableEffect onDispose {}
        val lm = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val stepSensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
        val fused = LocationServices.getFusedLocationProviderClient(context)

        fun applyLocation(loc: Location, srcLabel: String = "") {
            val nowMs = System.currentTimeMillis()
            val ageMs = (nowMs - loc.time).coerceAtLeast(0L)
            val acc = if (loc.hasAccuracy()) loc.accuracy else 999f
            val lat = loc.latitude
            val lng = loc.longitude
            val providerLbl = srcLabel.ifBlank { (loc.provider ?: "GPS") }.uppercase(Locale.US)

            // Reject very stale fixes (>5 min) even for map preview
            if (ageMs <= 300_000L || liveLat == null) {
                liveLat = lat
                liveLng = lng
                liveAccuracyM = if (loc.hasAccuracy()) loc.accuracy else null
                liveProvider = providerLbl
            }
            systemGpsOn = true

            if (!tracking) {
                statusText = when {
                    ageMs > 30_000L -> "Updating live GPS position..."
                    loc.hasAccuracy() -> "Live GPS ready (±${loc.accuracy.toInt()} m)"
                    else -> "Live GPS ready"
                }
                return
            }

            // Phase A: Fresh Start-Point Lock (prevents S pin dropping on stale/wrong street!)
            if (awaitingStartFix || startLat == null) {
                if (ageMs <= 15_000L) {
                    val prevBest = bestCandidateLoc
                    if (prevBest == null || acc < (if (prevBest.hasAccuracy()) prevBest.accuracy else 999f)) {
                        bestCandidateLoc = loc
                    }
                    val waitedMs = nowMs - startLockRequestedMs
                    val chosen = if (acc <= 25f) loc else if (waitedMs >= 5_500L) {
                        bestCandidateLoc?.takeIf { (if (it.hasAccuracy()) it.accuracy else 999f) <= 50f }
                    } else null
                    if (chosen != null) {
                        startLat = chosen.latitude
                        startLng = chosen.longitude
                        startAccuracyM = if (chosen.hasAccuracy()) chosen.accuracy else null
                        lastLat = chosen.latitude
                        lastLng = chosen.longitude
                        lastFixTimeMs = chosen.time.coerceAtLeast(nowMs - 1000L)
                        awaitingStartFix = false
                        route.clear()
                        route.add(RoutePointDto(chosen.latitude, chosen.longitude))
                        statusText = "Start locked (±${(startAccuracyM ?: acc).toInt()} m)"
                    } else {
                        statusText = "Refining start accuracy (±${acc.toInt()} m)..."
                    }
                } else {
                    statusText = "Waiting for fresh GPS signal..."
                }
                return
            }

            // Phase B: Filtered Walking Route (reject stale fixes, poor accuracy, teleport spikes & jitter)
            if (ageMs > 15_000L || acc > 25f) return
            val prevLat = lastLat ?: return
            val prevLng = lastLng ?: return
            val rawDist = haversineM(prevLat, prevLng, lat, lng)
            val dtSec = ((loc.time - lastFixTimeMs) / 1000.0).coerceAtLeast(0.8)
            val impliedSpeedKmh = (rawDist / dtSec) * 3.6
            // Walking filter: ignore standing jitter (<3m) and impossible teleport jumps (>12.5 km/h)
            if (rawDist < 3.0 || impliedSpeedKmh > 12.5 || rawDist > 45.0) return

            // Smooth polyline coordinate slightly for crisp street-hugging path
            val smLat = prevLat * 0.28 + lat * 0.72
            val smLng = prevLng * 0.28 + lng * 0.72
            val stepDist = haversineM(prevLat, prevLng, smLat, smLng)
            distanceM += stepDist
            lastLat = smLat
            lastLng = smLng
            lastFixTimeMs = loc.time
            route.add(RoutePointDto(smLat, smLng))
            val spdKmh = if (loc.hasSpeed() && loc.speed in 0.2f..4.2f) loc.speed * 3.6 else impliedSpeedKmh
            currentSpeedKmh = spdKmh.coerceIn(0.0, 12.0)
            statusText = "Tracking live GPS (${route.size} pts · ±${acc.toInt()} m)"
        }

        // 1) Instant preview fix from Play Services / LocationManager (start lock still waits for fresh fix!)
        runCatching {
            fused.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && !tracking) applyLocation(loc, "FUSED")
            }
            fused.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { loc ->
                if (loc != null) applyLocation(loc, "FUSED")
            }
        }
        runCatching {
            val best = listOfNotNull(
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER),
                lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            ).maxByOrNull { it.time }
            if (best != null && !tracking && liveLat == null) {
                applyLocation(best)
            }
        }

        // 2) Continuous high-accuracy updates via FusedLocationProvider
        val fusedReq = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            if (tracking) 1500L else 3000L
        )
            .setMinUpdateIntervalMillis(if (tracking) 1000L else 2000L)
            .setMinUpdateDistanceMeters(if (tracking) 1.5f else 2f)
            .build()
        val fusedCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let { applyLocation(it, "FUSED") }
            }
        }
        runCatching {
            fused.requestLocationUpdates(fusedReq, fusedCallback, Looper.getMainLooper())
        }

        // 3) Parallel LocationManager listener fallback
        val locListener = object : LocationListener {
            override fun onLocationChanged(loc: Location) {
                applyLocation(loc)
            }
        }
        val stepListener = object : SensorEventListener {
            override fun onSensorChanged(ev: SensorEvent) {
                val v = ev.values.firstOrNull()?.toInt() ?: return
                if (initialStepsBase < 0) initialStepsBase = v
                stepsCount = (v - initialStepsBase).coerceAtLeast(0)
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        runCatching {
            if (lm.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.GPS_PROVIDER, if (tracking) 1500L else 3000L, if (tracking) 1.5f else 3f, locListener)
            }
            if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                lm.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, if (tracking) 2500L else 5000L, 3f, locListener)
            }
        }
        if (tracking) {
            stepSensor?.let { sm.registerListener(stepListener, it, SensorManager.SENSOR_DELAY_UI) }
        }

        onDispose {
            runCatching { fused.removeLocationUpdates(fusedCallback) }
            runCatching { lm.removeUpdates(locListener) }
            runCatching { sm.unregisterListener(stepListener) }
        }
    }

    // 1-second timer: mid-walk motivation cues + slowdown auto-detection alert
    LaunchedEffect(tracking) {
        while (tracking) {
            delay(1000L)
            elapsedSec += 1
            val avgSpd = if (elapsedSec > 0) (distanceM / elapsedSec) * 3.6 else 0.0

            // Mid-walk motivation cue every 500 m
            if (distanceM - lastMotivateDist >= 500.0) {
                lastMotivateDist = distanceM
                val kcalNow = (userWeightKg * 3.5 * (elapsedSec / 3600.0))
                speakWithDucking(
                    "Awesome work ${userName.ifBlank { "Athlete" }}! You walked ${String.format("%.1f", distanceM / 1000.0)} km and burned ${kcalNow.toInt()} calories!"
                )
            }

            // Slowdown detection: after 30s of walking, if speed stays < 2.2 km/h for 25s
            if (slowdownAlertsEnabled && elapsedSec > 30 && currentSpeedKmh < 2.2 && avgSpd > 0.3) {
                slowDurationSec += 1
                if (slowDurationSec >= 25 && (elapsedSec - lastSlowWarnSec) >= 60) {
                    lastSlowWarnSec = elapsedSec
                    slowDurationSec = 0
                    slowdownCount += 1
                    speakWithDucking("You slowed down. Take a deep breath and pick up the pace!")
                    NotificationHelper.showCustomAlert(
                        context,
                        "walk_slowdown_${System.currentTimeMillis()}",
                        "Walking Pace Alert",
                        "You slowed down — pick up the pace to hit your goal!",
                        NotificationHelper.CHANNEL_ALERTS
                    )
                }
            } else {
                slowDurationSec = 0
            }
        }
    }

    val caloriesBurned = userWeightKg * 3.5 * (elapsedSec / 3600.0) + (distanceM / 1000.0) * 0.45 * userWeightKg * 0.1
    val avgSpeedKmh = if (elapsedSec > 0) (distanceM / elapsedSec) * 3.6 else 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize().background(RealGuideBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("WALK TRACKER", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, color = RealGuideTextBlack)
        }

        // Live Google Maps–style Map + Exact Latitude / Longitude Card
        item {
            LiveWalkingMapCard(
                hasLocationPerm = hasLocationPerm,
                systemGpsOn = systemGpsOn,
                liveLat = liveLat,
                liveLng = liveLng,
                liveAccuracyM = liveAccuracyM,
                liveProvider = liveProvider,
                startLat = startLat,
                startLng = startLng,
                routePoints = route.toList(),
                isTracking = tracking,
                resetTrigger = resetMapTrigger,
                onEnableGpsSettings = {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                    }
                },
                onRequestPermission = {
                    startWhenPermGranted = false
                    val perms = mutableListOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        perms.add(Manifest.permission.POST_NOTIFICATIONS)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        perms.add(Manifest.permission.ACTIVITY_RECOGNITION)
                    }
                    permLauncher.launch(perms.toTypedArray())
                },
                onOpenGoogleMaps = {
                    val lat = liveLat ?: startLat ?: return@LiveWalkingMapCard
                    val lng = liveLng ?: startLng ?: return@LiveWalkingMapCard
                    val geoUri = Uri.parse(String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(Live Walk Location)", lat, lng, lat, lng))
                    val geoIntent = Intent(Intent.ACTION_VIEW, geoUri)
                    runCatching {
                        context.startActivity(geoIntent)
                    }.onFailure {
                        val webUri = Uri.parse(String.format(Locale.US, "https://www.google.com/maps/search/?api=1&query=%.6f,%.6f", lat, lng))
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
                    }
                }
            )
        }

        // Live GPS Metric Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF0D72FF), Color(0xFF0045F5)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.DirectionsWalk, contentDescription = null, tint = Color.White, modifier = Modifier.size(34.dp))
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = String.format("%.2f km", distanceM / 1000.0),
                        fontFamily = OutfitFontFamily,
                        fontWeight = FontWeight.Black,
                        fontSize = 36.sp,
                        color = RealGuideTextBlack
                    )
                    Text(statusText, fontSize = 12.sp, color = RealGuideTextGray)
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        WalkStat("${elapsedSec / 60}:${String.format("%02d", elapsedSec % 60)}", "Time")
                        WalkStat("${caloriesBurned.toInt()}", "Kcal Burned")
                        WalkStat(String.format("%.1f", avgSpeedKmh), "km/h")
                        WalkStat("$stepsCount", "Steps")
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (!tracking) {
                                startWhenPermGranted = true
                                val perms = mutableListOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    perms.add(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    perms.add(Manifest.permission.ACTIVITY_RECOGNITION)
                                }
                                permLauncher.launch(perms.toTypedArray())
                            } else {
                                tracking = false
                                val req = WalkSessionRequest(
                                    localDate = LocalDate.now().toString(),
                                    startLat = startLat,
                                    startLng = startLng,
                                    endLat = lastLat,
                                    endLng = lastLng,
                                    routePoints = route.toList(),
                                    distanceM = distanceM,
                                    durationSec = elapsedSec.coerceAtLeast(1),
                                    caloriesKcal = caloriesBurned,
                                    steps = stepsCount,
                                    avgSpeedKmh = avgSpeedKmh,
                                    slowdownAlertsCount = slowdownCount,
                                    startedAt = startIso.ifBlank { Instant.now().toString() },
                                    completedAt = Instant.now().toString()
                                )
                                awaitingStartFix = false
                                onSaveSession(req)
                                speakWithDucking("Walk complete! You covered ${String.format("%.2f", distanceM / 1000.0)} km and burned ${caloriesBurned.toInt()} calories.")
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = if (tracking) Color(0xFFE53935) else RealBlueAction),
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.fillMaxWidth().height(54.dp)
                    ) {
                        Icon(if (tracking) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (tracking) "FINISH & SAVE WALK" else "START WALKING", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                    }
                }
            }
        }

        // Slowdown Alert Toggle
        item {
            Surface(shape = RoundedCornerShape(16.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = RealBlueAction)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Slowdown Pace Alerts", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = RealGuideTextBlack)
                        Text("Notify me if I slow down while walking", fontSize = 12.sp, color = RealGuideTextGray)
                    }
                    Switch(
                        checked = slowdownAlertsEnabled,
                        onCheckedChange = { slowdownAlertsEnabled = it },
                        colors = SwitchDefaults.colors(checkedTrackColor = RealBlueAction)
                    )
                }
            }
        }

        // Persistent Latest Walk Report Card (stays visible even after navigating away & returning!)
        val latestSaved = walkSessions.firstOrNull()
        if (latestSaved != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFEEF4FF),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFBED4FF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Last Saved Walk Report",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.5.sp,
                                color = RealBlueAction
                            )
                            Text(
                                text = latestSaved.localDate,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = RealBlueAction
                            )
                        }
                        if (!walkSaveStatus.isNullOrBlank()) {
                            Text(
                                text = walkSaveStatus,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF15803D)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Distance: ${String.format(Locale.US, "%.2f", latestSaved.distanceM / 1000.0)} km · Time: ${latestSaved.durationSec / 60}m ${latestSaved.durationSec % 60}s · Burned: ${latestSaved.caloriesKcal.toInt()} kcal · Steps: ${latestSaved.steps} · Slowdown alerts: ${latestSaved.slowdownAlertsCount}",
                            fontSize = 13.sp,
                            color = RealGuideTextBlack
                        )
                    }
                }
            }
        }

        // PRO Custom Motivation Songs
        item {
            Surface(shape = RoundedCornerShape(18.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.MusicNote, contentDescription = null, tint = Color(0xFFF5B82E))
                            Spacer(Modifier.width(8.dp))
                            Text("Motivation Songs", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp, color = RealGuideTextBlack)
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isPro) RealBlueAction else Color(0xFFFFF3CD),
                            modifier = Modifier.clickable {
                                if (isPro) audioPicker.launch("audio/*") else onOpenPaywall()
                            }
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(if (isPro) Icons.Default.Upload else Icons.Default.Lock, contentDescription = null, tint = if (isPro) Color.White else Color(0xFF9C6908), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isPro) "Upload" else "PRO", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (isPro) Color.White else Color(0xFF9C6908))
                            }
                        }
                    }
                    if (tracks.isEmpty()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (isPro) "Upload your favorite MP3/M4A songs to play during walks with coach voice ducking."
                            else "Upgrade to PRO to upload custom motivation songs for your walks.",
                            fontSize = 12.sp,
                            color = RealGuideTextGray
                        )
                    } else {
                        Spacer(Modifier.height(10.dp))
                        tracks.forEach { tr ->
                            val isPlaying = playingTrackId == tr.id
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    if (isPlaying) {
                                        runCatching { mediaPlayer?.stop(); mediaPlayer?.release() }
                                        mediaPlayer = null; playingTrackId = null
                                    } else {
                                        runCatching {
                                            mediaPlayer?.stop(); mediaPlayer?.release()
                                            val url = if (tr.fileUrl.startsWith("http")) tr.fileUrl else "${BuildConfig.MEDIA_BASE_URL}${tr.fileUrl}"
                                            mediaPlayer = MediaPlayer().apply {
                                                setAudioAttributes(
                                                    AudioAttributes.Builder()
                                                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                                        .setUsage(AudioAttributes.USAGE_MEDIA)
                                                        .build()
                                                )
                                                setDataSource(url)
                                                isLooping = true
                                                prepareAsync()
                                                setOnPreparedListener { start() }
                                            }
                                            playingTrackId = tr.id
                                        }
                                    }
                                }) {
                                    Icon(if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow, contentDescription = "Play", tint = RealBlueAction)
                                }
                                Text(tr.title, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = RealGuideTextBlack, modifier = Modifier.weight(1f))
                                IconButton(onClick = { onDeleteTrack(tr.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFB0B6C2), modifier = Modifier.size(18.dp))
                                }
                            }
                            HorizontalDivider(color = RealDivider)
                        }
                    }
                }
            }
        }

        // Recent Walk History from MySQL
        if (walkSessions.isNotEmpty()) {
            item {
                Text("Recent Walks", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = RealGuideTextBlack)
            }
            items(walkSessions.take(8), key = { it.id }) { w ->
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = RealBlueAction)
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("${String.format("%.2f", w.distanceM / 1000.0)} km · ${w.localDate}", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = RealGuideTextBlack)
                                Text("${w.durationSec / 60}m · ${w.steps} steps · ${String.format("%.1f", w.avgSpeedKmh)} km/h", fontSize = 12.sp, color = RealGuideTextGray)
                            }
                        }
                        Text("${w.caloriesKcal.toInt()} kcal", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = RealBlueAction)
                    }
                }
            }
        }
    }
}

@Composable
private fun WalkStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = RealGuideTextBlack)
        Text(label, fontSize = 11.sp, color = RealGuideTextGray)
    }
}

@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
private fun LiveWalkingMapCard(
    hasLocationPerm: Boolean,
    systemGpsOn: Boolean,
    liveLat: Double?,
    liveLng: Double?,
    liveAccuracyM: Float?,
    liveProvider: String,
    startLat: Double?,
    startLng: Double?,
    routePoints: List<RoutePointDto>,
    isTracking: Boolean,
    resetTrigger: Int = 0,
    onEnableGpsSettings: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenGoogleMaps: () -> Unit
) {
    val context = LocalContext.current
    // Default to REAL Google Maps embed (exact POIs, bilingual labels, roads & rivers like screenshot)
    var useRouteMode by remember { mutableStateOf(false) }
    var satelliteMode by remember { mutableStateOf(false) }
    var followTrigger by remember { mutableIntStateOf(0) }
    var routeMapLoaded by remember { mutableStateOf(false) }
    var routeWebViewRef by remember { mutableStateOf<WebView?>(null) }
    var googleWebViewRef by remember { mutableStateOf<WebView?>(null) }
    var lastGoogleUrl by remember { mutableStateOf("") }
    var lastGoogleLat by remember { mutableStateOf<Double?>(null) }
    var lastGoogleLng by remember { mutableStateOf<Double?>(null) }
    var lastGoogleSat by remember { mutableStateOf<Boolean?>(null) }
    var lastGoogleTrigger by remember { mutableIntStateOf(0) }

    val routeMapHtml = remember {
        """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=yes" />
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css" />
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style>
            html, body, #map { height: 100%; width: 100%; margin: 0; padding: 0; background: #e8eef5; font-family: sans-serif; }
            .live-dot {
              width: 16px; height: 16px; border-radius: 50%;
              background: #1A73E8; border: 3px solid #ffffff;
              box-shadow: 0 0 0 6px rgba(26,115,232,0.28), 0 2px 6px rgba(0,0,0,0.25);
              animation: pulse 1.8s infinite;
            }
            @keyframes pulse {
              0% { box-shadow: 0 0 0 4px rgba(26,115,232,0.34), 0 2px 6px rgba(0,0,0,0.25); }
              70% { box-shadow: 0 0 0 14px rgba(26,115,232,0.0), 0 2px 6px rgba(0,0,0,0.25); }
              100% { box-shadow: 0 0 0 4px rgba(26,115,232,0.0), 0 2px 6px rgba(0,0,0,0.25); }
            }
            .start-pin {
              width: 24px; height: 24px; border-radius: 50%;
              background: #16A34A; border: 2.5px solid #ffffff;
              color: #ffffff; font-weight: 800; font-size: 11px;
              display: flex; align-items: center; justify-content: center;
              box-shadow: 0 2px 6px rgba(0,0,0,0.3);
            }
            .leaflet-control-attribution { font-size: 8px !important; opacity: 0.7; }
          </style>
        </head>
        <body>
          <div id="map"></div>
          <script>
            var streetLayer = L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
              maxZoom: 19, attribution: '&copy; OpenStreetMap'
            });
            var satLayer = L.tileLayer('https://server.arcgisonline.com/ArcGIS/rest/services/World_Imagery/MapServer/tile/{z}/{y}/{x}', {
              maxZoom: 19, attribution: '&copy; Esri'
            });
            var map = L.map('map', { zoomControl: true, layers: [streetLayer] }).setView([20.5937, 78.9629], 5);
            var isSat = false;
            var centeredOnce = false;
            var liveMarker = null;
            var accCircle = null;
            var startMarker = null;
            var routeCasing = L.polyline([], { color: '#ffffff', weight: 9, opacity: 0.85 }).addTo(map);
            var routeLine = L.polyline([], { color: '#1A73E8', weight: 5, opacity: 0.95 }).addTo(map);

            window.setSatLayer = function(sat) {
              if (sat === isSat) return;
              isSat = sat;
              if (sat) { map.removeLayer(streetLayer); map.addLayer(satLayer); }
              else { map.removeLayer(satLayer); map.addLayer(streetLayer); }
            };

            window.resetWalkMap = function() {
              if (startMarker) { map.removeLayer(startMarker); startMarker = null; }
              routeCasing.setLatLngs([]);
              routeLine.setLatLngs([]);
            };

            window.updateWalkMap = function(lat, lng, acc, sLat, sLng, pts, forceCenter) {
              if (lat === null || lng === null) return;
              var pos = [lat, lng];
              if (!liveMarker) {
                var icon = L.divIcon({ className: '', html: '<div class="live-dot"></div>', iconSize: [22, 22], iconAnchor: [11, 11] });
                liveMarker = L.marker(pos, { icon: icon, zIndexOffset: 1000 }).addTo(map);
              } else {
                liveMarker.setLatLng(pos);
              }
              if (acc && acc > 0) {
                if (!accCircle) {
                  accCircle = L.circle(pos, { radius: acc, color: '#1A73E8', weight: 1, fillColor: '#1A73E8', fillOpacity: 0.12 }).addTo(map);
                } else {
                  accCircle.setLatLng(pos);
                  accCircle.setRadius(acc);
                }
              }
              if (sLat !== null && sLng !== null) {
                if (!startMarker) {
                  var sIcon = L.divIcon({ className: '', html: '<div class="start-pin">S</div>', iconSize: [28, 28], iconAnchor: [14, 14] });
                  startMarker = L.marker([sLat, sLng], { icon: sIcon, zIndexOffset: 900 }).addTo(map);
                } else {
                  startMarker.setLatLng([sLat, sLng]);
                }
              }
              if (Array.isArray(pts) && pts.length > 0) {
                routeCasing.setLatLngs(pts);
                routeLine.setLatLngs(pts);
                routeLine.bringToFront();
              }
              if (!centeredOnce || forceCenter) {
                centeredOnce = true;
                map.setView(pos, Math.max(map.getZoom(), 16), { animate: true });
              }
            };
          </script>
        </body>
        </html>
        """.trimIndent()
    }

    // Build in-app Google Maps iframe (NEVER leaves the app or triggers "must be used in an iframe")
    LaunchedEffect(useRouteMode, liveLat, liveLng, satelliteMode, followTrigger, isTracking) {
        if (useRouteMode) return@LaunchedEffect
        val wv = googleWebViewRef ?: return@LaunchedEffect
        val lat = liveLat ?: 20.5937
        val lng = liveLng ?: 78.9629
        val zoom = if (liveLat != null) 16 else 5
        val movedM = if (lastGoogleLat != null && lastGoogleLng != null && liveLat != null && liveLng != null) {
            haversineM(lastGoogleLat!!, lastGoogleLng!!, liveLat, liveLng)
        } else Double.MAX_VALUE
        val shouldReload = lastGoogleUrl.isBlank() ||
            lastGoogleSat != satelliteMode ||
            lastGoogleTrigger != followTrigger ||
            (lastGoogleLat == null && liveLat != null) ||
            (isTracking && movedM >= 50.0)
        if (shouldReload) {
            val key = String.format(Locale.US, "%.5f,%.5f,%d,%b", lat, lng, zoom, satelliteMode)
            lastGoogleUrl = key
            lastGoogleLat = liveLat
            lastGoogleLng = liveLng
            lastGoogleSat = satelliteMode
            lastGoogleTrigger = followTrigger
            val html = buildGoogleMapsIframeHtml(lat, lng, zoom, satelliteMode)
            wv.loadDataWithBaseURL("https://www.google.com", html, "text/html", "UTF-8", null)
        }
    }

    // Clear old start pin & polyline cleanly when a fresh walk begins
    LaunchedEffect(useRouteMode, routeMapLoaded, resetTrigger) {
        if (!useRouteMode || !routeMapLoaded || resetTrigger == 0) return@LaunchedEffect
        routeWebViewRef?.evaluateJavascript("if (window.resetWalkMap) window.resetWalkMap();", null)
    }

    // Push live GPS coordinate + route polyline + satellite toggle into Route Leaflet WebView
    LaunchedEffect(useRouteMode, routeMapLoaded, liveLat, liveLng, liveAccuracyM, startLat, startLng, routePoints.size, satelliteMode, followTrigger) {
        if (!useRouteMode) return@LaunchedEffect
        val wv = routeWebViewRef ?: return@LaunchedEffect
        if (!routeMapLoaded) return@LaunchedEffect
        wv.evaluateJavascript("if (window.setSatLayer) window.setSatLayer($satelliteMode);", null)
        if (liveLat != null && liveLng != null) {
            val accJs = liveAccuracyM?.let { String.format(Locale.US, "%.1f", it) } ?: "0"
            val sLatJs = startLat?.let { String.format(Locale.US, "%.6f", it) } ?: "null"
            val sLngJs = startLng?.let { String.format(Locale.US, "%.6f", it) } ?: "null"
            val ptsJs = routePoints.joinToString(prefix = "[", postfix = "]") {
                String.format(Locale.US, "[%.6f,%.6f]", it.lat, it.lng)
            }
            val force = followTrigger > 0 || isTracking
            val js = String.format(
                Locale.US,
                "if (window.updateWalkMap) window.updateWalkMap(%.6f, %.6f, %s, %s, %s, %s, %s);",
                liveLat, liveLng, accJs, sLatJs, sLngJs, ptsJs, force
            )
            wv.evaluateJavascript(js, null)
        }
    }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Generous 360dp Google Maps–grade interactive viewport
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                    .background(Color(0xFFE8EEF5))
            ) {
                if (!useRouteMode) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                                setBackgroundColor(android.graphics.Color.parseColor("#E8EEF5"))
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.allowContentAccess = true
                                settings.loadWithOverviewMode = true
                                settings.useWideViewPort = true
                                settings.builtInZoomControls = false
                                settings.displayZoomControls = false
                                settings.setGeolocationEnabled(true)
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                webChromeClient = object : WebChromeClient() {
                                    override fun onGeolocationPermissionsShowPrompt(
                                        origin: String?,
                                        callback: GeolocationPermissions.Callback?
                                    ) {
                                        callback?.invoke(origin, true, false)
                                    }
                                }
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean {
                                        val host = request?.url?.host.orEmpty().lowercase(Locale.US)
                                        // Stay 100% inside the app — NEVER launch Chrome!
                                        val allowInApp = host.endsWith("google.com") ||
                                            host.endsWith("gstatic.com") ||
                                            host.endsWith("googleapis.com") ||
                                            host.endsWith("ggpht.com") ||
                                            host.endsWith("googleusercontent.com")
                                        return !allowInApp
                                    }
                                }
                                setOnTouchListener { v, event ->
                                    when (event.actionMasked) {
                                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                                    }
                                    false
                                }
                                val lat = liveLat ?: 20.5937
                                val lng = liveLng ?: 78.9629
                                val z = if (liveLat != null) 16 else 5
                                val key = String.format(Locale.US, "%.5f,%.5f,%d,%b", lat, lng, z, satelliteMode)
                                lastGoogleUrl = key
                                lastGoogleLat = liveLat
                                lastGoogleLng = liveLng
                                lastGoogleSat = satelliteMode
                                lastGoogleTrigger = followTrigger
                                val html = buildGoogleMapsIframeHtml(lat, lng, z, satelliteMode)
                                loadDataWithBaseURL("https://www.google.com", html, "text/html", "UTF-8", null)
                                googleWebViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        onRelease = { wv ->
                            runCatching { wv.destroy() }
                            googleWebViewRef = null
                            lastGoogleUrl = ""
                        }
                    )
                } else {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                                setLayerType(android.view.View.LAYER_TYPE_HARDWARE, null)
                                setBackgroundColor(android.graphics.Color.parseColor("#E8EEF5"))
                                settings.javaScriptEnabled = true
                                settings.domStorageEnabled = true
                                settings.cacheMode = WebSettings.LOAD_DEFAULT
                                settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                settings.userAgentString = settings.userAgentString + " VONEWalkTracker/1.0"
                                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView?, url: String?) {
                                        routeMapLoaded = true
                                    }

                                    override fun shouldOverrideUrlLoading(
                                        view: WebView?,
                                        request: WebResourceRequest?
                                    ): Boolean = true
                                }
                                setOnTouchListener { v, event ->
                                    when (event.actionMasked) {
                                        MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> v.parent?.requestDisallowInterceptTouchEvent(true)
                                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> v.parent?.requestDisallowInterceptTouchEvent(false)
                                    }
                                    false
                                }
                                loadDataWithBaseURL("https://vone.local/", routeMapHtml, "text/html", "UTF-8", null)
                                routeWebViewRef = this
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                        onRelease = { wv ->
                            runCatching { wv.destroy() }
                            routeWebViewRef = null
                            routeMapLoaded = false
                        }
                    )
                }

                // Top-left Google Maps | Route mode toggle + live dot
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White.copy(alpha = 0.96f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (!useRouteMode) RealBlueAction else Color.Transparent)
                                .clickable { useRouteMode = false }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                !hasLocationPerm -> Color(0xFFE53935)
                                                liveLat != null -> Color(0xFF22C55E)
                                                else -> Color(0xFFF59E0B)
                                            }
                                        )
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Google Maps",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (!useRouteMode) Color.White else RealGuideTextBlack
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (useRouteMode) RealBlueAction else Color.Transparent)
                                .clickable { useRouteMode = true }
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = "Live Route",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (useRouteMode) Color.White else RealGuideTextBlack
                            )
                        }
                    }
                }

                // Top-right Layer + Recenter Controls
                Column(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (satelliteMode) RealBlueAction else Color.White.copy(alpha = 0.96f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(38.dp).clickable { satelliteMode = !satelliteMode }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Layers,
                                contentDescription = "Toggle Satellite",
                                tint = if (satelliteMode) Color.White else RealGuideTextBlack,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(38.dp).clickable {
                            if (hasLocationPerm) followTrigger++ else onRequestPermission()
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.MyLocation,
                                contentDescription = "Center on me",
                                tint = RealBlueAction,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Permission / GPS-off overlay inside map
                if (!hasLocationPerm) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                            .clickable(onClick = onRequestPermission)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = RealBlueAction)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Enable Live GPS Map",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = RealBlueAction
                            )
                        }
                    }
                } else if (!systemGpsOn && liveLat == null) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = Color.White.copy(alpha = 0.96f),
                        shadowElevation = 5.dp,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                            .clickable(onClick = onEnableGpsSettings)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color(0xFFE53935))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Turn On Phone GPS",
                                fontFamily = OutfitFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color(0xFFE53935)
                            )
                        }
                    }
                }
            }

            // Live Latitude & Longitude Readout Footer with Copy + Open in Google Maps
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (liveLat != null && liveLng != null) {
                                String.format(Locale.US, "Lat: %.6f°  Lng: %.6f°", liveLat, liveLng)
                            } else {
                                "Lat: --.------°  Lng: --.------°"
                            },
                            fontFamily = OutfitFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                            color = RealGuideTextBlack
                        )
                        val meta = buildString {
                            if (liveProvider.isNotBlank()) append(liveProvider)
                            if (liveAccuracyM != null) {
                                if (isNotEmpty()) append(" · ")
                                append("±${liveAccuracyM.toInt()} m")
                            }
                            if (startLat != null && startLng != null) {
                                if (isNotEmpty()) append(" · ")
                                append(String.format(Locale.US, "Start: %.4f, %.4f", startLat, startLng))
                            } else if (isEmpty()) {
                                append(if (hasLocationPerm) "Waiting for GPS / network fix" else "Tap map to enable live GPS")
                            }
                        }
                        Text(meta, fontSize = 11.5.sp, color = RealGuideTextGray)
                    }
                    if (liveLat != null && liveLng != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF1F3F7),
                                modifier = Modifier.clickable {
                                    val coords = String.format(Locale.US, "%.6f, %.6f", liveLat, liveLng)
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("GPS Coordinates", coords))
                                    Toast.makeText(context, "Copied: $coords", Toast.LENGTH_SHORT).show()
                                }
                            ) {
                                Box(modifier = Modifier.padding(7.dp), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = "Copy", tint = RealGuideTextBlack, modifier = Modifier.size(15.dp))
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFEEF4FF),
                                modifier = Modifier.clickable(onClick = onOpenGoogleMaps)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.OpenInNew, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Open App", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = RealBlueAction)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
