package com.homeworkout.clone.ui.components

import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.drawable.AnimatedImageDrawable
import android.os.Build
import android.util.LruCache
import android.widget.ImageView
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.homeworkout.clone.data.catalog.ExerciseAnimType
import com.homeworkout.clone.data.local.LocalWeightEntry
import com.homeworkout.clone.ui.theme.BmiNormal
import com.homeworkout.clone.ui.theme.BmiObese1
import com.homeworkout.clone.ui.theme.BmiObese2
import com.homeworkout.clone.ui.theme.BmiOver
import com.homeworkout.clone.ui.theme.BmiUnder
import com.homeworkout.clone.ui.theme.BmiUnderSevere
import com.homeworkout.clone.ui.theme.OutfitFontFamily
import com.homeworkout.clone.ui.theme.RealBlueAction
import com.homeworkout.clone.ui.theme.RealBlueEnd
import com.homeworkout.clone.ui.theme.RealBlueStart
import com.homeworkout.clone.ui.theme.RealChipBg
import com.homeworkout.clone.ui.theme.RealDivider
import com.homeworkout.clone.ui.theme.RealGuideTextBlack
import com.homeworkout.clone.ui.theme.RealGuideTextGray
import com.homeworkout.clone.ui.theme.RealTextMuted
import java.time.LocalDate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val workoutResCache = java.util.concurrent.ConcurrentHashMap<String, Int>()
private val exerciseResCache = java.util.concurrent.ConcurrentHashMap<String, Int>()

/**
 * Safely resolves a local drawable resource by imageKey using cached lookup and renders
 * asynchronously via Coil with automatic card-size downsampling & hardware bitmaps
 * to prevent main-thread JPEG decode jank during scrolling.
 */
@Composable
fun WorkoutArtwork(
    imageKey: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    fallbackGradient: List<Color> = listOf(Color(0xFF2B354B), Color(0xFF151C2B))
) {
    val context = LocalContext.current
    val resId = remember(imageKey) {
        workoutResCache.getOrPut(imageKey) {
            val mapped = when (imageKey) {
                "thumb_chest" -> "banner_chest_hero"
                "thumb_leg" -> "hero_six_pack"
                "thumb_butt" -> "thumb_stretch"
                "thumb_hiit" -> "hero_full_body"
                "thumb_cardio" -> "hero_dumbbell"
                "banner_stay_active" -> "banner_height_increase"
                "avatar_trainer" -> "avatar_coach_clipboard"
                "banner_explore_collage" -> "banner_with_equipment"
                else -> imageKey
            }
            val candidates = listOf(mapped, imageKey, "thumb_abs", "thumb_arm", "banner_with_equipment")
            candidates.firstNotNullOfOrNull { name ->
                val id = context.resources.getIdentifier(name, "drawable", context.packageName)
                if (id != 0) id else null
            } ?: 0
        }
    }
    if (resId != 0) {
        val req = remember(resId) {
            coil.request.ImageRequest.Builder(context)
                .data(resId)
                .crossfade(false)
                .allowHardware(true)
                .build()
        }
        coil.compose.AsyncImage(
            model = req,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            modifier = modifier.background(Brush.linearGradient(fallbackGradient))
        )
    }
}

/**
 * 3-bolt difficulty indicator matching Body Focus rows in PDF p.2 & p.10.
 */
@Composable
fun LightningDifficulty(difficulty: Int, size: Dp = 14.dp) {
    Row(horizontalArrangement = Arrangement.spacedBy(1.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { index ->
            Icon(
                imageVector = Icons.Default.Bolt,
                contentDescription = null,
                tint = if (index < difficulty) RealBlueAction else Color(0xFFD5DAE3),
                modifier = Modifier.size(size)
            )
        }
    }
}

@Composable
fun AppBackTopBar(
    title: String,
    onBack: () -> Unit,
    uppercase: Boolean = false,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = RealGuideTextBlack,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = if (uppercase) title.uppercase() else title,
            fontFamily = OutfitFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 19.sp,
            color = RealGuideTextBlack,
            modifier = Modifier.weight(1f)
        )
        trailing?.invoke()
    }
}

@Composable
fun TellUsWhatYouNeedFooter(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = RealDivider)
            Text(
                text = "Can't find what you want?",
                fontSize = 13.sp,
                color = RealGuideTextGray,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = RealDivider)
        }
        Spacer(Modifier.height(14.dp))
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onClick),
            color = Color(0xFFF1F3F7),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Edit,
                    contentDescription = null,
                    tint = RealBlueAction,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Tell us what you need",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RealBlueAction
                )
            }
        }
    }
}

private val exerciseThumbCache = LruCache<Int, androidx.compose.ui.graphics.ImageBitmap>(32)

/**
 * High-quality sculpted 2D vector exercise animation player.
 * - On API 28+ with animate=true: renders native hardware-accelerated AnimatedImageDrawable GIF
 *   from res/raw/anim_<type>.gif matching the exact uploaded muscular athlete reference.
 * - With animate=false (list rows/sheets): renders cached crisp static PNG from
 *   res/drawable-nodpi/thumb_ex_<type>.png for instant zero-jank scrolling.
 * - Fallback for API < 28 or missing asset: sculpted Canvas rig synced to the same v3 palette.
 */
@Composable
fun ExerciseFigureAnimation(
    animType: ExerciseAnimType,
    modifier: Modifier = Modifier,
    animate: Boolean = true,
    showMat: Boolean = true,
    dimmed: Boolean = false,
    gifUrl: String? = null
) {
    val context = LocalContext.current
    val slug = animType.name.lowercase()
    val rawResId = remember(slug) {
        exerciseResCache.getOrPut("raw_$slug") {
            context.resources.getIdentifier("anim_$slug", "raw", context.packageName)
        }
    }
    val thumbResId = remember(slug) {
        exerciseResCache.getOrPut("drw_$slug") {
            context.resources.getIdentifier("thumb_ex_$slug", "drawable", context.packageName)
        }
    }

    // Stream real animated 2D exercise GIFs via Coil (disk-cached, zero crossfade jank),
    // falling back seamlessly to local sculpted 2D athlete thumbnail if offline or loading.
    if (!gifUrl.isNullOrBlank()) {
        val req = remember(gifUrl, thumbResId) {
            coil.request.ImageRequest.Builder(context)
                .data(gifUrl)
                .crossfade(false)
                .apply {
                    if (thumbResId != 0) {
                        placeholder(thumbResId)
                        error(thumbResId)
                        fallback(thumbResId)
                    }
                }
                .build()
        }
        coil.compose.AsyncImage(
            model = req,
            contentDescription = animType.name,
            contentScale = ContentScale.Fit,
            alpha = if (dimmed) 0.35f else 1f,
            modifier = modifier
        )
        return
    }

    if (!animate && thumbResId != 0) {
        val req = remember(thumbResId) {
            coil.request.ImageRequest.Builder(context)
                .data(thumbResId)
                .crossfade(false)
                .allowHardware(true)
                .build()
        }
        coil.compose.AsyncImage(
            model = req,
            contentDescription = animType.name,
            contentScale = ContentScale.Fit,
            alpha = if (dimmed) 0.35f else 1f,
            modifier = modifier
        )
        return
    }

    if (animate && rawResId != 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        AndroidView(
            modifier = modifier,
            factory = { ctx ->
                ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    adjustViewBounds = true
                    contentDescription = animType.name
                }
            },
            update = { view ->
                view.alpha = if (dimmed) 0.35f else 1f
                if (view.tag != rawResId) {
                    (view.drawable as? AnimatedImageDrawable)?.stop()
                    runCatching {
                        val src = ImageDecoder.createSource(view.context.resources, rawResId)
                        val drawable = ImageDecoder.decodeDrawable(src)
                        view.setImageDrawable(drawable)
                        view.tag = rawResId
                        if (drawable is AnimatedImageDrawable) {
                            drawable.repeatCount = AnimatedImageDrawable.REPEAT_INFINITE
                            drawable.start()
                        }
                    }
                } else {
                    (view.drawable as? AnimatedImageDrawable)?.let {
                        if (!it.isRunning) it.start()
                    }
                }
            },
            onRelease = { view ->
                (view.drawable as? AnimatedImageDrawable)?.stop()
            }
        )
        return
    }

    // Legacy fallback (API < 28 or preview) synced to v3 sculpted athlete colors
    val phase = if (animate) {
        val transition = rememberInfiniteTransition(label = "exerciseAnim")
        val dur = when (animType) {
            ExerciseAnimType.JUMPING_JACKS -> 1100
            ExerciseAnimType.MOUNTAIN_CLIMBER -> 950
            ExerciseAnimType.HIGH_KNEES -> 780
            ExerciseAnimType.RUSSIAN_TWIST -> 1400
            else -> 1450
        }
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = dur, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "phase"
        ).value
    } else {
        when (animType) {
            ExerciseAnimType.JUMPING_JACKS -> 0.0f  // clean reference stance (Image 3)
            ExerciseAnimType.CRUNCHES -> 0.85f      // curled crunch matching p.32/33
            ExerciseAnimType.RUSSIAN_TWIST -> 0.35f // 3/4 twist matching p.34
            ExerciseAnimType.MOUNTAIN_CLIMBER -> 0.72f
            else -> 0.5f
        }
    }

    val a = if (dimmed) 0.35f else 1f
    val skin = Color(0xFFFEC2AA).copy(alpha = a)
    val skinShade = Color(0xFFF2AE92).copy(alpha = a)
    val hair = Color(0xFF45464A).copy(alpha = a)
    val tank = Color(0xFF29A2D5).copy(alpha = a)
    val tankHighlight = Color(0xFF37AEE0).copy(alpha = a)
    val tankShade = Color(0xFF2192C5).copy(alpha = a)
    val shorts = Color(0xFF1B2831).copy(alpha = a)
    val shortsShade = Color(0xFF121B23).copy(alpha = a)
    val shoeUpper = Color(0xFF525358).copy(alpha = a)
    val shoeSole = Color(0xFF25282D).copy(alpha = a)
    val matTop = Color(0xFFDDF3FA).copy(alpha = if (dimmed) 0.25f else 1f)
    val matEdge = Color(0xFFC0E4F1).copy(alpha = if (dimmed) 0.25f else 1f)
    val shadowC = Color(0xFFDCDFE5).copy(alpha = if (dimmed) 0.18f else 0.95f)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f
        // Virtual studio coordinate space: 360 x 440 (7.5-head athletic human height)
        val s = (minOf(w / 340f, h / 420f)).coerceAtLeast(0.18f)

        fun lf(x: Float, y: Float, f: Float) = x + (y - x) * f

        // Sculpted tapered bezier segment with rounded joint caps
        fun segment(p0: Offset, p1: Offset, r0: Float, r1: Float, color: Color) {
            val dx = p1.x - p0.x
            val dy = p1.y - p0.y
            val len = kotlin.math.hypot(dx, dy).coerceAtLeast(0.01f)
            val nx = -dy / len
            val ny = dx / len
            val path = Path().apply {
                moveTo(p0.x + nx * r0 * s, p0.y + ny * r0 * s)
                lineTo(p1.x + nx * r1 * s, p1.y + ny * r1 * s)
                lineTo(p1.x - nx * r1 * s, p1.y - ny * r1 * s)
                lineTo(p0.x - nx * r0 * s, p0.y - ny * r0 * s)
                close()
            }
            drawPath(path, color)
            drawCircle(color, r0 * s, p0)
            drawCircle(color, r1 * s, p1)
        }

        // Slender open hand matching Image 3 (palm + inner thumb + pointed fingers)
        fun openHand(wrist: Offset, dirX: Float, dirY: Float, thumbSign: Float, color: Color) {
            val len = kotlin.math.hypot(dirX, dirY).coerceAtLeast(0.01f)
            val ux = dirX / len
            val uy = dirY / len
            val px = -uy * thumbSign
            val py = ux * thumbSign
            val palmPath = Path().apply {
                moveTo(wrist.x - px * 5.2f * s, wrist.y - py * 5.2f * s)
                // Inner thumb flaring gently
                quadraticTo(
                    wrist.x + (ux * 6f + px * 8.5f) * s,
                    wrist.y + (uy * 6f + py * 8.5f) * s,
                    wrist.x + (ux * 16f + px * 11.5f) * s,
                    wrist.y + (uy * 16f + py * 11.5f) * s
                )
                lineTo(wrist.x + (ux * 13f + px * 6f) * s, wrist.y + (uy * 13f + py * 6f) * s)
                // Tapered fingers extending straight along wrist axis
                quadraticTo(
                    wrist.x + (ux * 29f + px * 5.5f) * s,
                    wrist.y + (uy * 29f + py * 5.5f) * s,
                    wrist.x + (ux * 34f - px * 1.5f) * s,
                    wrist.y + (uy * 34f - py * 1.5f) * s
                )
                quadraticTo(
                    wrist.x + (ux * 22f - px * 6.5f) * s,
                    wrist.y + (uy * 22f - py * 6.5f) * s,
                    wrist.x - px * 5.2f * s,
                    wrist.y - py * 5.2f * s
                )
                close()
            }
            drawPath(palmPath, color)
        }

        // Front-perspective sleek athletic sneaker matching Image 2 (clean rounded top, subtle sole)
        fun frontSneaker(ankle: Offset, sideSign: Float, scale: Float = 1f) {
            val sc = s * scale
            val sx = sideSign
            val sole = Path().apply {
                moveTo(ankle.x - sx * 9.5f * sc, ankle.y + 15f * sc)
                quadraticTo(ankle.x + sx * 3.5f * sc, ankle.y + 25f * sc, ankle.x + sx * 15f * sc, ankle.y + 15f * sc)
                lineTo(ankle.x + sx * 14f * sc, ankle.y + 10f * sc)
                lineTo(ankle.x - sx * 9f * sc, ankle.y + 10f * sc)
                close()
            }
            drawPath(sole, shoeSole)
            val upper = Path().apply {
                moveTo(ankle.x - sx * 7.8f * sc, ankle.y - 7f * sc)
                quadraticTo(ankle.x - sx * 9.8f * sc, ankle.y + 5f * sc, ankle.x - sx * 9.5f * sc, ankle.y + 14.5f * sc)
                quadraticTo(ankle.x + sx * 3.5f * sc, ankle.y + 22f * sc, ankle.x + sx * 14.8f * sc, ankle.y + 14.5f * sc)
                quadraticTo(ankle.x + sx * 14.8f * sc, ankle.y + 3.5f * sc, ankle.x + sx * 8.2f * sc, ankle.y - 7f * sc)
                quadraticTo(ankle.x + sx * 0.2f * sc, ankle.y - 3f * sc, ankle.x - sx * 7.8f * sc, ankle.y - 7f * sc)
                close()
            }
            drawPath(upper, shoeUpper)
            drawLine(shoeSole.copy(alpha = 0.55f * a), Offset(ankle.x - sx * 7f * sc, ankle.y - 6f * sc), Offset(ankle.x + sx * 7.5f * sc, ankle.y - 6f * sc), strokeWidth = 2.6f * sc, cap = StrokeCap.Round)
        }

        // Clean side-view sneaker (for profile moves: crunches, twist, plank, squat)
        fun sideSneaker(ankle: Offset, dirX: Float, tiltDeg: Float = 0f, scale: Float = 1f) {
            val sc = s * scale
            val rad = tiltDeg * (PI / 180.0)
            val ux = cos(rad).toFloat() * dirX
            val uy = sin(rad).toFloat() * dirX
            val heel = Offset(ankle.x - ux * 8f * sc, ankle.y + 8f * sc)
            val toe = Offset(ankle.x + ux * 26f * sc, ankle.y + uy * 26f * sc + 8f * sc)
            val nx = -uy * dirX
            val ny = ux * dirX
            val upper = Path().apply {
                moveTo(ankle.x - ux * 7f * sc, ankle.y - 2f * sc)
                lineTo(heel.x - nx * 4f * sc, heel.y - ny * 4f * sc)
                lineTo(toe.x, toe.y + 2f * sc)
                quadraticTo(ankle.x + ux * 18f * sc - nx * 8f * sc, ankle.y + uy * 18f * sc - ny * 8f * sc, ankle.x + ux * 8f * sc, ankle.y - 2f * sc)
                close()
            }
            drawPath(upper, shoeUpper)
            drawLine(shoeSole, Offset(heel.x, heel.y + 1.5f * sc), Offset(toe.x, toe.y + 1.5f * sc), strokeWidth = 4.6f * sc, cap = StrokeCap.Round)
        }

        fun drawMat() {
            if (!showMat) return
            val mp = Path().apply {
                moveTo(cx - 122f * s, cy + 56f * s)
                lineTo(cx + 122f * s, cy + 56f * s)
                lineTo(cx + 148f * s, cy + 88f * s)
                lineTo(cx - 148f * s, cy + 88f * s)
                close()
            }
            drawPath(mp, matTop)
            drawLine(matEdge, Offset(cx - 148f * s, cy + 88f * s), Offset(cx + 148f * s, cy + 88f * s), strokeWidth = 3.5f * s)
        }

        fun drawFrontChestAndNeck(headY: Float, shY: Float) {
            val chestSkin = Path().apply {
                moveTo(cx - 12.2f * s, headY + 12f * s)
                lineTo(cx - 11.8f * s, shY - 8f * s)
                quadraticTo(cx - 14f * s, shY - 1f * s, cx - 29f * s, shY + 5f * s)
                lineTo(cx - 29f * s, shY + 46f * s)
                lineTo(cx + 29f * s, shY + 46f * s)
                lineTo(cx + 29f * s, shY + 5f * s)
                quadraticTo(cx + 14f * s, shY - 1f * s, cx + 11.8f * s, shY - 8f * s)
                lineTo(cx + 12.2f * s, headY + 12f * s)
                close()
            }
            drawPath(chestSkin, skin)
            drawOval(skinShade.copy(alpha = 0.42f * a), Offset(cx - 11f * s, headY + 16f * s), Size(22f * s, 9.5f * s))
        }

        fun drawFrontHead(headY: Float) {
            drawOval(skinShade, Offset(cx - 18.4f * s, headY - 2f * s), Size(4.0f * s, 10.5f * s))
            drawOval(skinShade, Offset(cx + 14.4f * s, headY - 2f * s), Size(4.0f * s, 10.5f * s))
            val face = Path().apply {
                moveTo(cx - 16f * s, headY - 5f * s)
                quadraticTo(cx - 16.5f * s, headY - 27f * s, cx, headY - 27f * s)
                quadraticTo(cx + 16.5f * s, headY - 27f * s, cx + 16f * s, headY - 5f * s)
                quadraticTo(cx + 15.8f * s, headY + 14f * s, cx + 7f * s, headY + 21.5f * s)
                quadraticTo(cx, headY + 25f * s, cx - 7f * s, headY + 21.5f * s)
                quadraticTo(cx - 15.8f * s, headY + 14f * s, cx - 16f * s, headY - 5f * s)
                close()
            }
            drawPath(face, skin)
            val hairPath = Path().apply {
                moveTo(cx - 16f * s, headY - 2f * s)
                lineTo(cx - 16f * s, headY - 12f * s)
                quadraticTo(cx - 16f * s, headY - 29f * s, cx, headY - 29.5f * s)
                quadraticTo(cx + 16f * s, headY - 29f * s, cx + 16f * s, headY - 12f * s)
                lineTo(cx + 16f * s, headY - 2f * s)
                lineTo(cx + 14.2f * s, headY - 2f * s)
                lineTo(cx + 13.5f * s, headY - 14f * s)
                quadraticTo(cx + 10f * s, headY - 18.5f * s, cx, headY - 18.5f * s)
                quadraticTo(cx - 10f * s, headY - 18.5f * s, cx - 13.5f * s, headY - 14f * s)
                lineTo(cx - 14.2f * s, headY - 2f * s)
                close()
            }
            drawPath(hairPath, hair)
        }

        fun drawFrontHeadAndNeck(headY: Float) {
            drawFrontChestAndNeck(headY, headY + 46f * s)
            drawFrontHead(headY)
        }

        fun drawTaperedCalf(knee: Offset, ankle: Offset) {
            val dx = ankle.x - knee.x
            val dy = ankle.y - knee.y
            val len = kotlin.math.hypot(dx, dy).coerceAtLeast(0.01f)
            val ux = dx / len
            val uy = dy / len
            val nx = -uy
            val ny = ux
            val p1 = Offset(knee.x + ux * (len * 0.28f), knee.y + uy * (len * 0.28f))
            val p2 = Offset(knee.x + ux * (len * 0.62f), knee.y + uy * (len * 0.62f))
            val path = Path().apply {
                moveTo(knee.x + nx * 11.2f * s, knee.y + ny * 11.2f * s)
                quadraticTo(p1.x + nx * 13.2f * s, p1.y + ny * 13.2f * s, p2.x + nx * 9.5f * s, p2.y + ny * 9.5f * s)
                lineTo(ankle.x + nx * 6.8f * s, ankle.y + ny * 6.8f * s)
                lineTo(ankle.x - nx * 6.8f * s, ankle.y - ny * 6.8f * s)
                lineTo(p2.x - nx * 9.5f * s, p2.y - ny * 9.5f * s)
                quadraticTo(p1.x - nx * 13.2f * s, p1.y - ny * 13.2f * s, knee.x - nx * 11.2f * s, knee.y - ny * 11.2f * s)
                close()
            }
            drawPath(path, skin)
            drawCircle(skin, 11.0f * s, knee)
        }

        fun drawSideHead(headC: Offset, facingRight: Boolean) {
            val d = if (facingRight) 1f else -1f
            drawOval(skin, Offset(headC.x - 16f * s, headC.y - 18f * s), Size(32f * s, 36f * s))
            drawCircle(skin, 4.5f * s, Offset(headC.x + d * 15f * s, headC.y + 1f * s))
            val hp = Path().apply {
                moveTo(headC.x + d * 8f * s, headC.y - 16f * s)
                quadraticTo(headC.x - d * 18f * s, headC.y - 23f * s, headC.x - d * 18f * s, headC.y + 3f * s)
                quadraticTo(headC.x - d * 14f * s, headC.y + 14f * s, headC.x - d * 6f * s, headC.y + 10f * s)
                quadraticTo(headC.x - d * 8f * s, headC.y - 6f * s, headC.x + d * 8f * s, headC.y - 16f * s)
                close()
            }
            drawPath(hp, hair)
            drawOval(skinShade, Offset(headC.x - d * 6f * s, headC.y - 1f * s), Size(5f * s, 9f * s))
        }

        // Exact Image 2 fitted athletic blue U-neck tank top with tapered chest/lats/waist
        fun drawFrontTank(shY: Float, waistY: Float) {
            val tp = Path().apply {
                moveTo(cx - 29f * s, shY + 2f * s)
                lineTo(cx - 21f * s, shY - 2f * s)
                quadraticTo(cx, shY + 38f * s, cx + 21f * s, shY - 2f * s)
                lineTo(cx + 29f * s, shY + 2f * s)
                quadraticTo(cx + 25f * s, shY + 26f * s, cx + 33f * s, shY + 42f * s)
                quadraticTo(cx + 26f * s, shY + 74f * s, cx + 28f * s, waistY)
                quadraticTo(cx, waistY + 9f * s, cx - 28f * s, waistY)
                quadraticTo(cx - 26f * s, shY + 74f * s, cx - 33f * s, shY + 42f * s)
                quadraticTo(cx - 25f * s, shY + 26f * s, cx - 29f * s, shY + 2f * s)
                close()
            }
            drawPath(tp, tank)
            drawLine(tankShade.copy(alpha = 0.22f * a), Offset(cx + 25f * s, shY + 46f * s), Offset(cx + 24f * s, waistY - 5f * s), strokeWidth = 5f * s, cap = StrokeCap.Round)
            drawLine(tankHighlight.copy(alpha = 0.20f * a), Offset(cx - 21f * s, shY + 36f * s), Offset(cx - 19f * s, waistY - 12f * s), strokeWidth = 5.5f * s, cap = StrokeCap.Round)
        }

        when (animType) {
            // ===== EXACT REFERENCE IMAGE 3 + PDF p.29, p.30, p.31 JUMPING JACKS =====
            ExerciseAnimType.JUMPING_JACKS, ExerciseAnimType.ARM_CIRCLE -> {
                val p = if (animType == ExerciseAnimType.ARM_CIRCLE) (sin(phase * PI).toFloat() * 0.14f) else phase
                val airborne = if (animType == ExerciseAnimType.JUMPING_JACKS) sin(p * PI).toFloat() else 0f
                val liftY = -12f * airborne * s

                // Exact ground oval shadow matching Image 3
                val shW = lf(82f, 68f, airborne) * s
                drawOval(shadowC, Offset(cx - shW / 2f, cy + 168f * s), Size(shW, 22f * s))

                val headY = cy - 134f * s + liftY
                val shY = headY + 46f * s
                val waistY = shY + 106f * s
                val shortsBottomY = waistY + 98f * s // Long compression shorts down just above knees!

                // Leg positions: Image 3 upright stance (p=0) -> wide jump (p=1)
                val hipHalf = 19f * s
                val kneeX = lf(19f, 38f, p) * s
                val ankleX = lf(20f, 60f, p) * s
                val ankleY = cy + 158f * s + liftY * 0.72f
                val kneeY = (waistY + 62f * s + ankleY) / 2f - 4f * s

                // 1) Sleek tapered athletic calves aligned seamlessly along knee -> ankle axis (ZERO ankle blobs!)
                drawTaperedCalf(Offset(cx - kneeX, kneeY - 12f * s), Offset(cx - ankleX, ankleY))
                drawTaperedCalf(Offset(cx + kneeX, kneeY - 12f * s), Offset(cx + ankleX, ankleY))

                frontSneaker(Offset(cx - ankleX, ankleY - 1f * s), sideSign = -1f)
                frontSneaker(Offset(cx + ankleX, ankleY - 1f * s), sideSign = 1f)

                // 2) Long fitted dark navy compression shorts wrapping cleanly over thighs (soft curved hips!)
                val outerLegBottomX = lf(29f, 50f, p) * s
                val innerLegBottomX = lf(7f, 23f, p) * s
                val shortsPath = Path().apply {
                    moveTo(cx - 28f * s, waistY - 1f * s)
                    quadraticTo(cx, waistY + 8f * s, cx + 28f * s, waistY - 1f * s)
                    quadraticTo(cx + 35f * s + p * 8f * s, waistY + 30f * s, cx + outerLegBottomX, shortsBottomY)
                    quadraticTo(cx + (outerLegBottomX + innerLegBottomX) / 2f, shortsBottomY + 4.5f * s, cx + innerLegBottomX, shortsBottomY)
                    lineTo(cx, waistY + 56f * s)
                    lineTo(cx - innerLegBottomX, shortsBottomY)
                    quadraticTo(cx - (outerLegBottomX + innerLegBottomX) / 2f, shortsBottomY + 4.5f * s, cx - outerLegBottomX, shortsBottomY)
                    quadraticTo(cx - 35f * s - p * 8f * s, waistY + 30f * s, cx - 28f * s, waistY - 1f * s)
                    close()
                }
                drawPath(shortsPath, shorts)
                val seam = Path().apply {
                    moveTo(cx - 24f * s, waistY + 2f * s)
                    quadraticTo(cx, waistY + 14f * s, cx + 24f * s, waistY + 2f * s)
                    lineTo(cx + 8f * s, waistY + 44f * s)
                    lineTo(cx, waistY + 56f * s)
                    lineTo(cx - 8f * s, waistY + 44f * s)
                    close()
                }
                drawPath(seam, shortsShade)

                // 3) Sculpted arms cleanly emerging from shoulder sockets
                val armDeg = if (animType == ExerciseAnimType.ARM_CIRCLE) lf(82f, 102f, phase) else lf(25f, 152f, p)
                val rad = armDeg * (PI / 180.0)
                val upperLen = 65f * s
                val foreLen = 60f * s
                val clapCurve = if (animType == ExerciseAnimType.JUMPING_JACKS && p > 0.72f) (p - 0.7f) * 1.15f else 0f
                val lSh = Offset(cx - 29f * s, shY + 12f * s)
                val rSh = Offset(cx + 29f * s, shY + 12f * s)

                val lEl = Offset(lSh.x - upperLen * sin(rad).toFloat(), lSh.y + upperLen * cos(rad).toFloat())
                val rEl = Offset(rSh.x + upperLen * sin(rad).toFloat(), rSh.y + upperLen * cos(rad).toFloat())

                val lForeAng = rad - 0.14 - clapCurve * 0.42
                val rForeAng = rad - 0.14 - clapCurve * 0.42
                val lWr = Offset(lEl.x - foreLen * sin(lForeAng).toFloat(), lEl.y + foreLen * cos(lForeAng).toFloat())
                val rWr = Offset(rEl.x + foreLen * sin(rForeAng).toFloat(), rEl.y + foreLen * cos(rForeAng).toFloat())

                // Draw solid neck + chest skin BEHIND the tank top (fixes the white U-neck hole 100%!)
                drawFrontChestAndNeck(headY, shY)

                segment(lSh, lEl, 10.2f, 8.2f, skin)
                segment(lEl, lWr, 8.0f, 5.2f, skin)
                segment(rSh, rEl, 10.2f, 8.2f, skin)
                segment(rEl, rWr, 8.0f, 5.2f, skin)
                openHand(lWr, -sin(lForeAng).toFloat(), cos(lForeAng).toFloat(), thumbSign = 1f, color = skin)
                openHand(rWr, sin(rForeAng).toFloat(), cos(rForeAng).toFloat(), thumbSign = -1f, color = skin)

                // 4) Blue tank top cleanly over chest skin & shoulder sockets
                drawFrontTank(shY, waistY)

                // 5) Head cleanly on top
                drawFrontHead(headY)
            }

            // ===== ABDOMINAL CRUNCHES / LEG RAISE (PDF p.32 & p.33) =====
            ExerciseAnimType.CRUNCHES, ExerciseAnimType.LEG_RAISE -> {
                drawMat()
                val curl = phase
                val hip = Offset(cx - 12f * s, cy + 52f * s)
                val knee = if (animType == ExerciseAnimType.LEG_RAISE) {
                    Offset(cx + lf(58f, 30f, curl) * s, cy + lf(32f, -34f, curl) * s)
                } else {
                    Offset(cx + 58f * s, cy - 16f * s)
                }
                val ankle = if (animType == ExerciseAnimType.LEG_RAISE) {
                    Offset(cx + lf(108f, 52f, curl) * s, cy + lf(38f, -94f, curl) * s)
                } else {
                    Offset(cx + 102f * s, cy + 52f * s)
                }
                val shLift = if (animType == ExerciseAnimType.LEG_RAISE) 8f * s else lf(4f, 44f, curl) * s
                val shoulder = Offset(cx - 82f * s + shLift * 0.58f, cy + 40f * s - shLift)
                val headC = Offset(shoulder.x - 24f * s, shoulder.y - 12f * s - shLift * 0.14f)

                segment(hip, knee, 16f, 11.5f, shorts)
                segment(knee, ankle, 10.5f, 6.8f, skin)
                sideSneaker(ankle, dirX = 1f, scale = 0.95f)
                segment(hip, shoulder, 18.5f, 20f, tank)
                drawCircle(shorts, 18f * s, hip)
                val hand = Offset(shoulder.x + lf(46f, 84f, curl) * s, shoulder.y - lf(30f, 56f, curl) * s)
                segment(Offset(shoulder.x + 2f * s, shoulder.y - 4f * s), hand, 9.5f, 5.4f, skin)
                openHand(hand, hand.x - shoulder.x, hand.y - shoulder.y, thumbSign = -1f, color = skin)
                drawSideHead(headC, facingRight = true)
            }

            // ===== RUSSIAN TWIST (PDF p.34) =====
            ExerciseAnimType.RUSSIAN_TWIST -> {
                drawMat()
                val twist = (phase - 0.5f) * 2f
                val hip = Offset(cx - 12f * s, cy + 42f * s)
                val knee = Offset(cx + 42f * s, cy - 10f * s)
                val ankle = Offset(cx + 76f * s, cy + 42f * s)
                val shoulder = Offset(cx - 48f * s, cy - 30f * s)
                val headC = Offset(shoulder.x - 12f * s, shoulder.y - 32f * s)

                segment(Offset(hip.x + 8f * s, hip.y), Offset(knee.x + 18f * s, knee.y + 4f * s), 16f, 12f, shortsShade)
                segment(Offset(knee.x + 18f * s, knee.y + 4f * s), Offset(ankle.x + 18f * s, ankle.y - 2f * s), 10.5f, 7f, skinShade)
                sideSneaker(Offset(ankle.x + 18f * s, ankle.y - 2f * s), dirX = -1f, tiltDeg = -55f)

                segment(hip, knee, 17.5f, 12.5f, shorts)
                segment(knee, ankle, 11f, 7.2f, skin)
                sideSneaker(ankle, dirX = -1f, tiltDeg = -55f)

                segment(hip, shoulder, 20f, 22f, tank)
                val clasp = Offset(cx - 4f * s + twist * 28f * s, cy + 6f * s)
                val elbowL = Offset(shoulder.x - 10f * s + twist * 10f * s, shoulder.y + 34f * s)
                val elbowR = Offset(shoulder.x + 20f * s + twist * 12f * s, shoulder.y + 30f * s)
                segment(shoulder, elbowL, 10.5f, 8f, skinShade)
                segment(elbowL, clasp, 8f, 6.2f, skinShade)
                segment(Offset(shoulder.x + 12f * s, shoulder.y + 2f * s), elbowR, 11f, 8.2f, skin)
                segment(elbowR, clasp, 8.2f, 6.4f, skin)
                drawCircle(skin, 9f * s, clasp)
                drawSideHead(headC, facingRight = true)
            }

            // ===== MOUNTAIN CLIMBER / PLANK / PUSH-UP (PDF p.39) =====
            ExerciseAnimType.MOUNTAIN_CLIMBER, ExerciseAnimType.PLANK, ExerciseAnimType.PUSH_UP -> {
                drawMat()
                val pushDip = if (animType == ExerciseAnimType.PUSH_UP) phase * 32f * s else 0f
                val drive = if (animType == ExerciseAnimType.MOUNTAIN_CLIMBER) phase else 0f
                val hand = Offset(cx + 96f * s, cy + 62f * s)
                val shoulder = Offset(cx + 82f * s, cy - 22f * s + pushDip)
                val elbow = Offset(cx + 90f * s + pushDip * 0.4f, (shoulder.y + hand.y) / 2f)
                val hip = Offset(cx - 18f * s, cy - 4f * s + pushDip * 0.55f)
                val backFoot = Offset(cx - 118f * s, cy + 56f * s)
                val headC = Offset(shoulder.x + 32f * s, shoulder.y - 8f * s)

                segment(hip, Offset(cx - 66f * s, cy + 20f * s), 15f, 11.5f, shortsShade)
                segment(Offset(cx - 66f * s, cy + 20f * s), backFoot, 10.5f, 6.8f, skinShade)
                sideSneaker(backFoot, dirX = -1f, tiltDeg = 72f, scale = 0.85f)

                if (animType == ExerciseAnimType.MOUNTAIN_CLIMBER) {
                    val mKnee = Offset(cx + lf(-20f, 36f, drive) * s, cy + lf(32f, 20f, drive) * s)
                    val mFoot = Offset(mKnee.x - 22f * s, cy + lf(56f, 48f, drive) * s)
                    segment(hip, mKnee, 16f, 12f, shorts)
                    segment(mKnee, mFoot, 10.5f, 7f, skin)
                    sideSneaker(mFoot, dirX = -1f, tiltDeg = 60f, scale = 0.82f)
                }

                segment(hip, shoulder, 18.5f, 20f, tank)
                drawCircle(shorts, 18f * s, hip)
                segment(shoulder, elbow, 11f, 8.5f, skin)
                segment(elbow, hand, 8.5f, 6.2f, skin)
                openHand(hand, 1f, 0f, thumbSign = -1f, color = skin)
                drawSideHead(headC, facingRight = true)
            }

            // ===== SQUAT / WALL SIT / LUNGE / GLUTE BRIDGE / SUPERMAN / SIDE BEND / STANDING =====
            ExerciseAnimType.SQUAT, ExerciseAnimType.WALL_SIT -> {
                val depth = if (animType == ExerciseAnimType.WALL_SIT) 0.92f else phase
                drawOval(shadowC, Offset(cx - 46f * s, cy + 162f * s), Size(92f * s, 18f * s))
                val hip = Offset(cx - lf(0f, 38f, depth) * s, cy + lf(24f, 62f, depth) * s)
                val knee = Offset(cx + lf(6f, 32f, depth) * s, cy + lf(88f, 70f, depth) * s)
                val ankle = Offset(cx, cy + 154f * s)
                val sh = Offset(cx - lf(0f, 14f, depth) * s, hip.y - 84f * s)
                segment(hip, knee, 18f, 12.5f, shorts)
                segment(knee, ankle, 11.5f, 7.2f, skin)
                sideSneaker(ankle, dirX = 1f)
                segment(hip, sh, 20f, 22f, tank)
                val hand = Offset(sh.x + lf(14f, 74f, depth) * s, sh.y + lf(68f, 10f, depth) * s)
                segment(sh, hand, 10.5f, 6f, skin)
                openHand(hand, hand.x - sh.x, hand.y - sh.y, thumbSign = -1f, color = skin)
                drawSideHead(Offset(sh.x + 8f * s, sh.y - 34f * s), facingRight = true)
            }

            ExerciseAnimType.LUNGE -> {
                drawOval(shadowC, Offset(cx - 88f * s, cy + 162f * s), Size(176f * s, 18f * s))
                val dip = phase * 36f * s
                val hip = Offset(cx, cy + 18f * s + dip)
                val fKnee = Offset(cx + 58f * s, cy + 62f * s + dip * 0.35f)
                val fFoot = Offset(cx + 62f * s, cy + 154f * s)
                val bKnee = Offset(cx - 44f * s, cy + 78f * s + dip * 0.9f)
                val bFoot = Offset(cx - 92f * s, cy + 154f * s)
                val sh = Offset(cx, hip.y - 84f * s)
                segment(hip, bKnee, 16f, 11.5f, shortsShade)
                segment(bKnee, bFoot, 10.5f, 6.8f, skinShade)
                segment(hip, fKnee, 17.5f, 12f, shorts)
                segment(fKnee, fFoot, 11f, 7f, skin)
                sideSneaker(fFoot, dirX = 1f)
                sideSneaker(bFoot, dirX = 1f, scale = 0.85f)
                segment(hip, sh, 20f, 22f, tank)
                segment(sh, Offset(cx + 8f * s, hip.y - 10f * s), 10.5f, 6.2f, skin)
                drawSideHead(Offset(cx, sh.y - 34f * s), facingRight = true)
            }

            ExerciseAnimType.GLUTE_BRIDGE, ExerciseAnimType.STRETCH_FLOOR, ExerciseAnimType.SUPERMAN -> {
                drawMat()
                val lift = phase * 36f * s
                val sh = Offset(cx - 72f * s, cy + 52f * s - if (animType == ExerciseAnimType.SUPERMAN) lift else 0f)
                val hip = Offset(cx + 6f * s, cy + 50f * s - if (animType == ExerciseAnimType.GLUTE_BRIDGE) lift else 0f)
                val knee = Offset(cx + 62f * s, cy + if (animType == ExerciseAnimType.STRETCH_FLOOR) 50f * s else 12f * s)
                val foot = Offset(cx + 104f * s, cy + 58f * s - if (animType == ExerciseAnimType.SUPERMAN) lift else 0f)
                segment(hip, knee, 16f, 11.5f, shorts)
                segment(knee, foot, 10.5f, 6.8f, skin)
                sideSneaker(foot, dirX = 1f, scale = 0.9f)
                segment(sh, hip, 18.5f, 18.5f, tank)
                segment(sh, Offset(sh.x + if (animType == ExerciseAnimType.SUPERMAN) -48f * s else 44f * s, sh.y + if (animType == ExerciseAnimType.SUPERMAN) -18f * s else 6f * s), 9.5f, 6f, skin)
                drawSideHead(Offset(sh.x - 24f * s, sh.y - if (animType == ExerciseAnimType.STRETCH_FLOOR) 28f * s else 10f * s), facingRight = true)
            }

            ExerciseAnimType.SIDE_BEND -> {
                drawMat()
                val bend = (phase - 0.35f) * 38f * s
                val hip = Offset(cx, cy + 48f * s)
                val sh = Offset(cx + bend, cy - 36f * s)
                segment(hip, Offset(cx - 56f * s, cy + 62f * s), 16f, 10.5f, shorts)
                segment(hip, Offset(cx + 56f * s, cy + 62f * s), 16f, 10.5f, shorts)
                segment(hip, sh, 22f, 24f, tank)
                val topHand = Offset(sh.x + 38f * s + bend * 0.5f, sh.y - 68f * s)
                segment(Offset(sh.x - 16f * s, sh.y), topHand, 9.5f, 5.5f, skin)
                openHand(topHand, topHand.x - sh.x, topHand.y - sh.y, thumbSign = 1f, color = skin)
                segment(Offset(sh.x + 16f * s, sh.y), Offset(cx + 66f * s, cy + 62f * s), 9.5f, 5.5f, skin)
                drawFrontHeadAndNeck(sh.y - 42f * s)
            }

            else -> {
                // Clean athletic Image 3 standing base for curls, calf raises, high knees, burpees, dips, stretches
                val lift = phase * 34f * s
                drawOval(shadowC, Offset(cx - 42f * s, cy + 168f * s), Size(84f * s, 22f * s))
                val headY = cy - 134f * s - if (animType == ExerciseAnimType.CALF_RAISE) lift * 0.45f else 0f
                val shY = headY + 46f * s
                val waistY = shY + 106f * s
                val shortsBottomY = waistY + 98f * s
                val ankleY = cy + 158f * s - if (animType == ExerciseAnimType.CALF_RAISE) lift * 0.45f else 0f

                drawTaperedCalf(Offset(cx - 19f * s, shortsBottomY - 12f * s), Offset(cx - 20f * s, ankleY))
                frontSneaker(Offset(cx - 20f * s, ankleY - 1f * s), sideSign = -1f)
                if (animType == ExerciseAnimType.HIGH_KNEES) {
                    val rKneeY = waistY + 62f * s - lift * 1.4f
                    segment(Offset(cx + 22f * s, waistY + 40f * s), Offset(cx + 30f * s, rKneeY), 14f, 11f, shorts)
                    drawTaperedCalf(Offset(cx + 30f * s, rKneeY), Offset(cx + 30f * s, rKneeY + 58f * s))
                    frontSneaker(Offset(cx + 30f * s, rKneeY + 58f * s), sideSign = 1f)
                } else {
                    drawTaperedCalf(Offset(cx + 19f * s, shortsBottomY - 12f * s), Offset(cx + 20f * s, ankleY))
                    frontSneaker(Offset(cx + 20f * s, ankleY - 1f * s), sideSign = 1f)
                }

                // Long shorts
                val sp = Path().apply {
                    moveTo(cx - 30f * s, waistY - 1f * s)
                    quadraticTo(cx, waistY + 7f * s, cx + 30f * s, waistY - 1f * s)
                    lineTo(cx + 31f * s, shortsBottomY)
                    lineTo(cx + 7f * s, shortsBottomY)
                    lineTo(cx, waistY + 56f * s)
                    lineTo(cx - 7f * s, shortsBottomY)
                    lineTo(cx - 31f * s, shortsBottomY)
                    close()
                }
                drawPath(sp, shorts)

                // Arms
                val lSh = Offset(cx - 32f * s, shY + 15f * s)
                val rSh = Offset(cx + 32f * s, shY + 15f * s)
                if (animType == ExerciseAnimType.DUMBBELL_CURL) {
                    val curlY = shY + 68f * s - lift * 1.6f
                    segment(lSh, Offset(cx - 42f * s, shY + 66f * s), 10.6f, 8.2f, skin)
                    segment(Offset(cx - 42f * s, shY + 66f * s), Offset(cx - 42f * s, curlY), 8.2f, 5.8f, skin)
                    drawRoundRect(Color(0xFF1F242D), Offset(cx - 58f * s, curlY - 8f * s), Size(32f * s, 14f * s), CornerRadius(4f * s))
                    segment(rSh, Offset(cx + 46f * s, shY + 108f * s), 10.6f, 6.2f, skin)
                    openHand(Offset(cx + 46f * s, shY + 108f * s), 0.1f, 1f, thumbSign = -1f, color = skin)
                } else {
                    val rad = (if (animType == ExerciseAnimType.BURPEE) lf(25f, 160f, phase) else 24f) * (PI / 180.0)
                    val lEl = Offset(lSh.x - 68f * s * sin(rad).toFloat(), lSh.y + 68f * s * cos(rad).toFloat())
                    val lWr = Offset(lEl.x - 62f * s * sin(rad - 0.12).toFloat(), lEl.y + 62f * s * cos(rad - 0.12).toFloat())
                    val rEl = Offset(rSh.x + 68f * s * sin(rad).toFloat(), rSh.y + 68f * s * cos(rad).toFloat())
                    val rWr = Offset(rEl.x + 62f * s * sin(rad - 0.12).toFloat(), rEl.y + 62f * s * cos(rad - 0.12).toFloat())
                    drawCircle(skin, 11.2f * s, lSh); drawCircle(skin, 11.2f * s, rSh)
                    segment(lSh, lEl, 10.6f, 8.4f, skin); segment(lEl, lWr, 8.2f, 5.4f, skin)
                    segment(rSh, rEl, 10.6f, 8.4f, skin); segment(rEl, rWr, 8.2f, 5.4f, skin)
                    openHand(lWr, -sin(rad - 0.12).toFloat(), cos(rad - 0.12).toFloat(), thumbSign = 1f, color = skin)
                    openHand(rWr, sin(rad - 0.12).toFloat(), cos(rad - 0.12).toFloat(), thumbSign = -1f, color = skin)
                }

                drawFrontTank(shY, waistY)
                drawFrontHeadAndNeck(headY)
            }
        }
    }
}

/**
 * Rich sculpted front + back anatomical muscle diagram highlighting target muscles in #0055FF
 * (primary) and soft blue (secondary), closely matching PDF page 36.
 */
@Composable
fun MuscleAnatomyDiagram(
    focusMuscles: List<String>,
    modifier: Modifier = Modifier
) {
    val active = remember(focusMuscles) { focusMuscles.map { it.lowercase() }.toSet() }
    val primaryKey = remember(focusMuscles) { focusMuscles.firstOrNull()?.lowercase().orEmpty() }
    fun colorFor(vararg keys: String): Color {
        val hitPrimary = keys.any { primaryKey.contains(it) }
        val hitAny = keys.any { k -> active.any { it.contains(k) } }
        return when {
            hitPrimary -> RealBlueAction
            hitAny -> Color(0xFF1F6BFF)
            else -> Color(0xFFD2D5DC)
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val base = Color(0xFFD2D5DC)
        val gap = Color.White
        val u = (h / 240f).coerceAtLeast(0.5f)

        fun poly(color: Color, vararg pts: Pair<Float, Float>, cx: Float) {
            val path = Path().apply {
                moveTo(cx + pts[0].first * u, pts[0].second * u)
                for (i in 1 until pts.size) lineTo(cx + pts[i].first * u, pts[i].second * u)
                close()
            }
            drawPath(path, color)
            drawPath(path, gap, style = Stroke(width = 1.6f * u))
        }

        fun mirrorPoly(color: Color, vararg pts: Pair<Float, Float>, cx: Float) {
            poly(color, *pts, cx = cx)
            poly(color, *pts.map { -it.first to it.second }.toTypedArray(), cx = cx)
        }

        fun drawBody(cx: Float, isBack: Boolean) {
            val shoulderC = colorFor("shoulder", "delt")
            val armC = colorFor("bicep", "tricep", "forearm", "arm")
            val chestC = colorFor("chest", "pec")
            val absC = colorFor("abs", "core", "oblique")
            val quadC = colorFor("quad", "thigh")
            val upperBackC = colorFor("upper back", "trap", "neck")
            val lowerBackC = colorFor("lower back", "spine")
            val gluteC = colorFor("glute", "butt")
            val hamC = colorFor("hamstring")
            val calfC = colorFor("calv", "ankle")

            // Head & Neck
            poly(base, -10f to 8f, 10f to 8f, 13f to 22f, 9f to 36f, -9f to 36f, -13f to 22f, cx = cx)
            poly(base, -7f to 36f, 7f to 36f, 12f to 48f, -12f to 48f, cx = cx)

            // Traps
            mirrorPoly(if (isBack) upperBackC else base, 6f to 39f, 24f to 49f, 8f to 52f, cx = cx)
            // Deltoids
            mirrorPoly(shoulderC, 22f to 49f, 34f to 54f, 36f to 67f, 24f to 69f, cx = cx)
            // Upper Arms
            mirrorPoly(armC, 27f to 69f, 38f to 69f, 44f to 96f, 35f to 99f, cx = cx)
            // Forearms & Hands
            mirrorPoly(armC, 36f to 99f, 46f to 97f, 55f to 124f, 46f to 126f, cx = cx)
            mirrorPoly(base, 47f to 126f, 57f to 124f, 64f to 139f, 53f to 142f, cx = cx)

            if (!isBack) {
                // Sculpted Pectorals
                mirrorPoly(chestC, 2f to 51f, 22f to 52f, 24f to 70f, 3f to 72f, cx = cx)
                // 6-Pack Rectus Abdominis
                for (r in 0..2) {
                    val y0 = 75f + r * 14f
                    mirrorPoly(absC, 2f to y0, 12f to y0, 11f to (y0 + 12f), 2f to (y0 + 12f), cx = cx)
                }
                // Lower Abs triangle
                poly(absC, -11f to 117f, 11f to 117f, 0f to 132f, cx = cx)
                // Obliques / Serratus
                mirrorPoly(absC, 14f to 73f, 23f to 72f, 20f to 108f, 13f to 114f, cx = cx)
                // Hip Flexor / Upper Quad
                mirrorPoly(quadC, 3f to 126f, 22f to 114f, 26f to 148f, 14f to 176f, 3f to 164f, cx = cx)
                mirrorPoly(quadC, 2f to 132f, 12f to 140f, 10f to 172f, 2f to 160f, cx = cx)
                // Knee cap
                mirrorPoly(base, 5f to 174f, 16f to 174f, 14f to 186f, 6f to 186f, cx = cx)
                // Calves (anterior)
                mirrorPoly(calfC, 6f to 187f, 18f to 189f, 14f to 224f, 7f to 224f, cx = cx)
            } else {
                // Upper back scapulae / lats
                mirrorPoly(upperBackC, 2f to 50f, 22f to 52f, 23f to 78f, 3f to 84f, cx = cx)
                mirrorPoly(lowerBackC, 2f to 84f, 19f to 79f, 15f to 106f, 2f to 114f, cx = cx)
                // Center erectors diamond
                poly(Color(0xFF7FA8FF).takeIf { active.any { it.contains("lower back") } } ?: base, 0f to 92f, 8f to 108f, 0f to 124f, -8f to 108f, cx = cx)
                // Glutes
                mirrorPoly(gluteC, 2f to 112f, 20f to 108f, 24f to 130f, 4f to 138f, cx = cx)
                // Hamstrings
                mirrorPoly(hamC, 3f to 138f, 22f to 132f, 19f to 174f, 5f to 174f, cx = cx)
                // Calves (gastrocnemius diamond)
                mirrorPoly(calfC, 6f to 178f, 19f to 184f, 14f to 222f, 7f to 222f, cx = cx)
            }

            // Feet
            mirrorPoly(base, 5f to 224f, 15f to 224f, 19f to 234f, 4f to 234f, cx = cx)
        }

        drawBody(w * 0.30f, isBack = false)
        drawBody(w * 0.70f, isBack = true)
    }
}

/**
 * Dual-phase anatomical action card shown at top of the Muscle tab in PDF page 35.
 */
@Composable
fun DualMuscleActionCard(
    animType: ExerciseAnimType,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().height(198.dp),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFFAFBFD)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                ExerciseFigureAnimation(animType = animType, animate = true, showMat = false, modifier = Modifier.size(164.dp))
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(8.dp)).background(Color(0xFFEAF2FF)).padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("START", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RealBlueAction)
                }
            }
            Box(modifier = Modifier.width(1.dp).height(110.dp).background(RealDivider))
            Box(modifier = Modifier.weight(1f).fillMaxSize(), contentAlignment = Alignment.Center) {
                ExerciseFigureAnimation(animType = animType, animate = false, showMat = false, modifier = Modifier.size(164.dp))
                Box(
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                        .clip(RoundedCornerShape(8.dp)).background(Color(0xFFFFEBE6)).padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text("PEAK BURN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFD94A2B))
                }
            }
        }
    }
}

/**
 * Clean Weight line chart matching PDF p.25-26 with horizontal gridlines, Y labels, and dates.
 */
@Composable
fun WeightLineChart(
    logs: List<LocalWeightEntry>,
    unitLabel: String,
    convert: (Double) -> Double,
    modifier: Modifier = Modifier,
    fallbackWeightKg: Double? = null
) {
    val gridColor = Color(0xFFECEEF3)
    val labelColor = RealTextMuted

    val today = remember { LocalDate.now() }
    val xLabels = remember(today, logs) {
        if (logs.size >= 2) {
            logs.takeLast(7).map { it.loggedDate.takeLast(2) }
        } else {
            (-3..3).map { today.plusDays(it.toLong()).dayOfMonth.toString() }
        }
    }

    val effectiveLogs = remember(logs, fallbackWeightKg) {
        if (logs.isNotEmpty()) logs
        else if (fallbackWeightKg != null) listOf(LocalWeightEntry(loggedDate = today.toString(), weightKg = fallbackWeightKg))
        else emptyList()
    }

    val yValues = remember(effectiveLogs, unitLabel) {
        if (effectiveLogs.isEmpty()) {
            if (unitLabel == "lbs") listOf(180, 165, 150, 135, 120)
            else listOf(85, 78, 70, 62, 55)
        } else {
            val vals = effectiveLogs.map { convert(it.weightKg) }
            val minV = kotlin.math.floor((vals.minOrNull() ?: 60.0) - 5.0)
            val maxV = kotlin.math.ceil((vals.maxOrNull() ?: 80.0) + 5.0)
            val step = ((maxV - minV) / 4.0).coerceAtLeast(1.0)
            (4 downTo 0).map { (minV + step * it).roundToInt() }
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().height(172.dp)) {
            // Y axis labels
            Column(
                modifier = Modifier.width(34.dp).fillMaxSize().padding(vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                yValues.forEach { v ->
                    Text(
                        text = "$v",
                        fontSize = 11.sp,
                        color = labelColor
                    )
                }
            }
            // Plot grid + line
            Canvas(modifier = Modifier.weight(1f).fillMaxSize().padding(vertical = 10.dp, horizontal = 6.dp)) {
                val rows = yValues.size
                for (i in 0 until rows) {
                    val y = size.height * i / (rows - 1).coerceAtLeast(1)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                if (effectiveLogs.isNotEmpty()) {
                    val pts = effectiveLogs.takeLast(7)
                    val minY = yValues.last().toDouble()
                    val maxY = yValues.first().toDouble().coerceAtLeast(minY + 1.0)
                    val coords = pts.mapIndexed { idx, entry ->
                        val x = if (pts.size == 1) size.width / 2f
                        else size.width * idx / (pts.size - 1)
                        val norm = ((convert(entry.weightKg) - minY) / (maxY - minY)).coerceIn(0.0, 1.0)
                        val y = (size.height * (1.0 - norm)).toFloat()
                        Offset(x, y)
                    }

                    if (coords.size > 1) {
                        val path = Path().apply {
                            moveTo(coords.first().x, coords.first().y)
                            coords.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(path, RealBlueAction, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round))
                    }
                    coords.forEach { pt ->
                        drawCircle(Color.White, radius = 5.5.dp.toPx(), center = pt)
                        drawCircle(RealBlueAction, radius = 3.8.dp.toPx(), center = pt)
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 34.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            xLabels.forEach { d ->
                Text(text = d, fontSize = 11.sp, color = labelColor)
            }
        }
    }
}

/**
 * 6-segment color-coded BMI bar matching PDF p.26 (15, 16, 18.5, 25, 30, 35, 40).
 */
@Composable
fun BmiScaleBar(bmi: Double?, modifier: Modifier = Modifier) {
    val segments = listOf(
        BmiUnderSevere to 0.35f,
        BmiUnder to 0.55f,
        BmiNormal to 1.4f,
        BmiOver to 1.0f,
        BmiObese1 to 0.9f,
        BmiObese2 to 0.9f
    )
    Column(modifier = modifier.fillMaxWidth()) {
        if (bmi != null) {
            val fraction = ((bmi - 15.0) / 25.0).coerceIn(0.0, 1.0).toFloat()
            Box(modifier = Modifier.fillMaxWidth().height(12.dp)) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val px = size.width * fraction
                    val tri = Path().apply {
                        moveTo(px, size.height)
                        lineTo(px - 6.dp.toPx(), 0f)
                        lineTo(px + 6.dp.toPx(), 0f)
                        close()
                    }
                    drawPath(tri, RealGuideTextBlack)
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().height(14.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            segments.forEach { (color, w) ->
                Box(
                    modifier = Modifier
                        .weight(w)
                        .height(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("15", "16", "18.5", "25", "30", "35", "40").forEach { lbl ->
                Text(text = lbl, fontSize = 11.sp, color = RealGuideTextGray)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedbackBottomSheet(
    title: String = "Tell us what you need",
    onDismiss: () -> Unit,
    onSubmit: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 28.dp)
        ) {
            Text(title, fontFamily = OutfitFontFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = RealGuideTextBlack)
            Spacer(Modifier.height(6.dp))
            Text("Share workout ideas or features you'd love to see next.", fontSize = 14.sp, color = RealGuideTextGray)
            Spacer(Modifier.height(14.dp))
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text("Type your suggestion...") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = RoundedCornerShape(14.dp)
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    if (text.isNotBlank()) onSubmit(text.trim())
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(26.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
            ) {
                Text("Submit", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProUpgradeSheet(onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.White,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 10.dp).padding(bottom = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier.size(64.dp).clip(CircleShape).background(Color(0xFFF7E5C0)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.WorkspacePremium, contentDescription = null, tint = Color(0xFF9C6908), modifier = Modifier.size(34.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text("HOME WORKOUT PRO", fontFamily = OutfitFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = RealGuideTextBlack)
            Spacer(Modifier.height(6.dp))
            Text(
                "Everything in this clean-room build is already unlocked locally â€” zero ads, full catalog, custom plans & coach audio.",
                fontSize = 14.sp,
                color = RealGuideTextGray,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(18.dp))
            listOf(
                "Ad-free clean experience",
                "Unlimited custom workout routines",
                "All 30-day challenges & body focus plans",
                "Offline progress history & weight charts"
            ).forEach { perk ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(22.dp).clip(CircleShape).background(Color(0xFFEAF2FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, tint = RealBlueAction, modifier = Modifier.size(14.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(perk, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = RealGuideTextBlack)
                }
            }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(27.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RealBlueAction)
            ) {
                Text("Continue", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        }
    }
}
