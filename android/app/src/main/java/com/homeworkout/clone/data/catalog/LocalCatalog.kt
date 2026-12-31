package com.homeworkout.clone.data.catalog

import androidx.compose.ui.graphics.Color
import com.homeworkout.clone.data.remote.ExerciseDto
import com.homeworkout.clone.data.remote.WorkoutDto
import com.homeworkout.clone.data.remote.WorkoutExerciseRefDto
import com.homeworkout.clone.ui.theme.ChallengeBlue
import com.homeworkout.clone.ui.theme.ChallengeOrange
import com.homeworkout.clone.ui.theme.ChallengePurple
import com.homeworkout.clone.ui.theme.ChallengeTeal

enum class ExerciseAnimType {
    JUMPING_JACKS,
    CRUNCHES,
    RUSSIAN_TWIST,
    MOUNTAIN_CLIMBER,
    PLANK,
    PUSH_UP,
    SQUAT,
    LUNGE,
    GLUTE_BRIDGE,
    BURPEE,
    ARM_CIRCLE,
    HIGH_KNEES,
    STRETCH_STANDING,
    STRETCH_FLOOR,
    LEG_RAISE,
    CALF_RAISE,
    SUPERMAN,
    DIP,
    DUMBBELL_CURL,
    WALL_SIT,
    SIDE_BEND
}

data class CatalogExercise(
    val id: Int,
    val slug: String,
    val name: String,
    val focusArea: String, // Abs, Arm, Forearm, Chest, Leg, Butt, Shoulder & Back, Full Body, Stretch
    val primaryMuscle: String,
    val focusMuscles: List<String>,
    val defaultMode: String, // "TIME" or "REPS"
    val defaultValue: Int,
    val secPerRep: Double,
    val metValue: Double,
    val difficulty: Int,
    val animType: ExerciseAnimType,
    val instructions: String,
    val commonMistakes: List<Pair<String, String>>,
    val breathingTips: List<String>,
    val recommended: Boolean = false,
    val gifUrl: String? = null
)

data class CatalogWorkout(
    val id: Int,
    val slug: String,
    val title: String,
    val subtitle: String,
    val focusGroup: String, // Abs, Arm, Forearm, Chest, Leg, Butt, Shoulder & Back, Full Body, Stretch
    val categories: Set<String>, // body_focus, just_for_you, stretch, burn_fat, build_muscle, keep_fit, height, picks, fast, beginner, challenge, equipment, warm_up, hiit, low_impact
    val difficulty: Int, // 1, 2, 3
    val durationMins: Int,
    val exerciseCountLabel: Int,
    val imageKey: String,
    val planDays: Int? = null,
    val items: List<Triple<String, String, Int>> // slug, mode, value
)

data class ChallengeItem(
    val id: String,
    val slug: String,
    val daysLabel: String,
    val totalDays: Int,
    val title: String,
    val description: String,
    val dailyTime: String,
    val level: String,
    val targetArea: String,
    val equipment: String,
    val badgeTop: String? = null,
    val filterTag: String, // "Build Muscle", "Lose Weight", "Full Body"
    val imageKey: String,
    val gradient: List<Color>,
    val accentColor: Color,
    val linkedWorkoutId: Int
)

object LocalCatalog {

    val bodyFocusTabs = listOf("Abs", "Arm", "Forearm", "Chest", "Leg", "Butt", "Shoulder & Back")

    private val baseExercises: List<CatalogExercise> = listOf(
        CatalogExercise(
            1, "side-arm-raise", "SIDE ARM RAISE", "Arm", "Shoulders",
            listOf("Shoulders", "Upper back", "Triceps"), "REPS", 10, 2.5, 3.2, 1,
            ExerciseAnimType.ARM_CIRCLE,
            "Stand tall with feet shoulder-width apart. Raise both arms smoothly out to your sides until shoulder height, pause briefly, and lower with control.",
            listOf(
                "Shrugging shoulders" to "Keep shoulders relaxed down away from your ears so deltoids do the work.",
                "Using momentum" to "Avoid swinging your hips or torso to lift your arms.",
                "Bending neck forward" to "Keep your gaze straight ahead with a neutral spine."
            ),
            listOf("Exhale smoothly as you lift your arms.", "Inhale slowly on the controlled lowering phase."),
            recommended = true
        ),
        CatalogExercise(
            2, "wall-calf-raises", "WALL CALF RAISES", "Leg", "Calves",
            listOf("Calves", "Ankles", "Hamstrings"), "REPS", 10, 2.0, 3.5, 1,
            ExerciseAnimType.CALF_RAISE,
            "Place fingertips lightly on a wall for balance. Press onto the balls of your feet, lifting heels as high as possible, then lower slowly.",
            listOf(
                "Bouncing at the bottom" to "Pause gently at the top and lower with steady control.",
                "Rolling ankles outward" to "Keep weight evenly distributed across the balls of your feet."
            ),
            listOf("Exhale lifting your heels up.", "Inhale lowering back down.") ,
            recommended = true
        ),
        CatalogExercise(
            3, "seated-side-bend-left", "SEATED SIDE BEND LEFT", "Abs", "Obliques",
            listOf("Obliques", "Abs", "Lower back"), "TIME", 20, 1.0, 2.5, 1,
            ExerciseAnimType.SIDE_BEND,
            "Sit tall cross-legged with your left palm on the floor. Reach your right arm overhead and gently bend to the left to open the right side waist.",
            listOf(
                "Collapsing the chest" to "Keep your chest open and facing straight forward.",
                "Lifting opposite hip" to "Keep both sit bones grounded comfortably."
            ),
            listOf("Inhale to lengthen your spine.", "Exhale as you deepen gently into the stretch."),
            recommended = true
        ),
        CatalogExercise(
            4, "90-90-crunch", "90/90 CRUNCH", "Abs", "Abs",
            listOf("Abs", "Obliques", "Hip Flexors"), "REPS", 10, 2.5, 4.2, 2,
            ExerciseAnimType.CRUNCHES,
            "Lie on your back with hips and knees bent at 90 degrees. Engage your core to peel your shoulder blades off the mat and reach toward your shins.",
            listOf(
                "Pulling on the neck" to "Support your head lightly with open elbows.",
                "Letting legs drop" to "Hold shins parallel to the floor throughout the set."
            ),
            listOf("Exhale as you lift your shoulders.", "Inhale returning smoothly to the mat.")
        ),
        CatalogExercise(
            5, "abdominal-crunches", "ABDOMINAL CRUNCHES", "Abs", "Abs",
            listOf("Abs", "Obliques"), "REPS", 16, 2.3, 4.0, 1,
            ExerciseAnimType.CRUNCHES,
            "Lie flat on your back with knees bent and feet planted hip-width apart. Lift your upper back off the mat using your abs, pause, and lower slowly.",
            listOf(
                "Pulling the neck forward" to "Place fingertips lightly behind ears or reach arms straight forward.",
                "Using hip momentum" to "Keep your lower back pressed softly against the floor."
            ),
            listOf("Exhale sharply on the crunch up.", "Inhale gently as you lower down.")
        ),
        CatalogExercise(
            6, "jumping-jacks", "JUMPING JACKS", "Full Body", "Full Body",
            listOf("Calves", "Shoulders", "Quadriceps", "Glutes"), "TIME", 20, 1.0, 8.0, 1,
            ExerciseAnimType.JUMPING_JACKS,
            "Start with feet together and arms at your sides. Jump feet wide while sweeping arms overhead, then jump back smoothly to the starting stance.",
            listOf(
                "Heavy flat landings" to "Stay light on the balls of your feet to absorb impact.",
                "Partial arm sweep" to "Bring arms cleanly overhead for full range cardio work."
            ),
            listOf("Keep steady rhythmic nasal breathing.", "Exhale naturally every 2 to 3 jumps.")
        ),
        CatalogExercise(
            7, "russian-twist", "RUSSIAN TWIST", "Abs", "Obliques",
            listOf("Abs", "Obliques", "Lower back"), "REPS", 20, 2.0, 4.8, 2,
            ExerciseAnimType.RUSSIAN_TWIST,
            "Sit with knees bent and lean back slightly until your core engages. Clasp hands in front of your chest and rotate your torso smoothly side to side.",
            listOf(
                "Moving only arms" to "Rotate from your ribcage and shoulders together.",
                "Rounding lower back" to "Keep your chest proud and spine long."
            ),
            listOf("Exhale on each rotation.", "Inhale quickly passing through center.")
        ),
        CatalogExercise(
            8, "mountain-climber", "MOUNTAIN CLIMBER", "Abs", "Abs",
            listOf("Abs", "Glutes", "Quadriceps", "Calves", "Lower back"), "TIME", 20, 1.0, 8.0, 2,
            ExerciseAnimType.MOUNTAIN_CLIMBER,
            "Start in the push-up position. Bend your right knee towards your chest and keep your left leg straight, then quickly switch from one leg to the other.\n\nThis exercise strengthens multiple muscle groups.",
            listOf(
                "Hunching the back" to "Hunching your back can put undue stress on your spine and increase the risk of injury. Keep your core engaged and your back straight.",
                "Lifting the hips" to "Raising the hips too high during the exercise can cause the lower back to arch and can reduce the effectiveness of the exercise.",
                "Moving too quickly" to "Performing the exercise too quickly can reduce its effectiveness and may cause you to lose proper form.",
                "Not engaging the core" to "It requires the core muscles to be engaged throughout the entire exercise. If the core is not engaged, it can lead to poor form and an ineffective workout."
            ),
            listOf(
                "Take natural and deep breaths. Avoid holding your breath.",
                "Keep a consistent breathing rhythm throughout the exercise."
            )
        ),
        CatalogExercise(
            9, "plank", "PLANK", "Abs", "Core",
            listOf("Abs", "Lower back", "Shoulders", "Glutes"), "TIME", 30, 1.0, 3.8, 1,
            ExerciseAnimType.PLANK,
            "Rest on forearms with elbows directly beneath shoulders. Extend legs straight behind you, brace your core and glutes, and hold a straight line.",
            listOf(
                "Sagging hips" to "Squeeze glutes and pull belly button gently inward.",
                "Looking straight ahead" to "Keep gaze at the floor between your wrists to protect your neck."
            ),
            listOf("Breathe slowly and continuously.", "Do not hold your breath during isometric holds.")
        ),
        CatalogExercise(
            10, "leg-raises", "LEG RAISES", "Abs", "Lower Abs",
            listOf("Abs", "Quadriceps", "Lower back"), "REPS", 14, 2.8, 4.8, 2,
            ExerciseAnimType.LEG_RAISE,
            "Lie flat with arms by your sides. Keep legs together and raise them toward the ceiling, then lower slowly just above the floor.",
            listOf(
                "Arching lower back" to "Press lumbar spine firmly into the mat before lowering.",
                "Swinging fast" to "Lower over 2–3 seconds to keep tension in lower abs."
            ),
            listOf("Exhale lifting legs upward.", "Inhale lowering legs with control.")
        ),
        CatalogExercise(
            11, "bicycle-crunches", "BICYCLE CRUNCHES", "Abs", "Obliques",
            listOf("Abs", "Obliques", "Quadriceps"), "REPS", 20, 2.2, 5.5, 2,
            ExerciseAnimType.CRUNCHES,
            "Lie back with hands behind ears. Drive right elbow toward left knee while extending right leg, alternating sides smoothly.",
            listOf(
                "Tugging the neck" to "Lead the motion with your shoulder blade rather than your elbow.",
                "Rushing the twist" to "Pause half a second on each crunch."
            ),
            listOf("Exhale as elbow meets opposite knee.", "Inhale switching smoothly.")
        ),
        CatalogExercise(
            12, "push-ups", "PUSH-UPS", "Chest", "Chest",
            listOf("Chest", "Triceps", "Shoulders", "Abs"), "REPS", 12, 3.0, 6.0, 2,
            ExerciseAnimType.PUSH_UP,
            "Start in high plank with hands slightly wider than shoulders. Lower chest as one rigid unit toward the floor and press back up strongly.",
            listOf(
                "Flaring elbows out 90°" to "Keep elbows angled roughly 45 degrees from your ribcage.",
                "Dropping hips first" to "Brace core and glutes so torso stays completely flat."
            ),
            listOf("Inhale lowering toward the floor.", "Exhale pressing powerfully back up.")
        ),
        CatalogExercise(
            13, "wide-arm-push-ups", "WIDE ARM PUSH-UPS", "Chest", "Outer Chest",
            listOf("Chest", "Shoulders", "Triceps"), "REPS", 12, 3.0, 6.0, 2,
            ExerciseAnimType.PUSH_UP,
            "Place hands wider than shoulder width in high plank. Lower chest between hands and push firmly upward focusing on outer pec contraction.",
            listOf(
                "Overextending shoulders" to "Stop when upper arms are parallel to the floor.",
                "Head dipping ahead of chest" to "Keep neck aligned with spine."
            ),
            listOf("Inhale down, exhale pushing up.")
        ),
        CatalogExercise(
            14, "diamond-push-ups", "DIAMOND PUSH-UPS", "Arm", "Triceps",
            listOf("Triceps", "Chest", "Shoulders"), "REPS", 10, 3.2, 6.5, 3,
            ExerciseAnimType.PUSH_UP,
            "Form a diamond beneath your chest using thumbs and index fingers. Lower smoothly keeping elbows close to ribs, then press up.",
            listOf(
                "Hips sagging" to "Keep your glutes squeezed and core braced tightly.",
                "Elbows flaring wide" to "Track elbows close along your torso."
            ),
            listOf("Inhale descending, exhale pressing to lockout.")
        ),
        CatalogExercise(
            15, "incline-push-ups", "INCLINE PUSH-UPS", "Chest", "Lower Chest",
            listOf("Chest", "Triceps", "Shoulders"), "REPS", 12, 2.8, 4.5, 1,
            ExerciseAnimType.PUSH_UP,
            "Rest hands on a sturdy bench or sofa edge. Step back to a straight line, lower chest gently to the edge, and press back up.",
            listOf(
                "Bending at the waist" to "Keep a straight line from head to heels."
            ),
            listOf("Inhale down, exhale up.")
        ),
        CatalogExercise(
            16, "squats", "SQUATS", "Leg", "Quadriceps",
            listOf("Quadriceps", "Glutes", "Hamstrings", "Calves"), "REPS", 16, 2.6, 5.2, 1,
            ExerciseAnimType.SQUAT,
            "Stand shoulder-width apart with toes slightly turned out. Sit hips back until thighs are parallel to floor, then drive up through heels.",
            listOf(
                "Knees caving inward" to "Push knees outward in line with your toes.",
                "Heels lifting off floor" to "Shift weight evenly back into midfoot and heels."
            ),
            listOf("Inhale lowering into the squat.", "Exhale driving back up to standing.")
        ),
        CatalogExercise(
            17, "sumo-squats", "SUMO SQUATS", "Butt", "Glutes",
            listOf("Glutes", "Quadriceps", "Hamstrings"), "REPS", 14, 2.8, 5.2, 1,
            ExerciseAnimType.SQUAT,
            "Take a wide stance with toes angled out 45 degrees. Lower hips straight down keeping chest proud, then squeeze glutes standing up.",
            listOf("Leaning too far forward" to "Keep your torso taller than standard squats."),
            listOf("Exhale pressing through full feet.")
        ),
        CatalogExercise(
            18, "forward-lunges", "FORWARD LUNGES", "Leg", "Quadriceps",
            listOf("Quadriceps", "Glutes", "Hamstrings", "Calves"), "REPS", 14, 3.0, 5.5, 2,
            ExerciseAnimType.LUNGE,
            "Step forward long enough that both knees reach about 90 degrees. Push firmly off your front heel back to standing and switch legs.",
            listOf(
                "Banging back knee" to "Lower gently with control right above the floor.",
                "Narrow stance wobble" to "Keep feet hip-width apart laterally."
            ),
            listOf("Inhale stepping forward.", "Exhale pushing back up.")
        ),
        CatalogExercise(
            19, "glute-bridge", "GLUTE BRIDGE", "Butt", "Glutes",
            listOf("Glutes", "Hamstrings", "Lower back"), "REPS", 16, 2.6, 4.0, 1,
            ExerciseAnimType.GLUTE_BRIDGE,
            "Lie on your back with knees bent and feet flat. Press through heels to raise hips into a straight line, squeeze glutes, and lower slowly.",
            listOf("Overarching lower back" to "Squeeze glutes instead of pushing ribs upward."),
            listOf("Exhale lifting hips.", "Inhale lowering down.")
        ),
        CatalogExercise(
            20, "wall-sit", "WALL SIT", "Leg", "Quadriceps",
            listOf("Quadriceps", "Glutes", "Calves"), "TIME", 35, 1.0, 4.5, 2,
            ExerciseAnimType.WALL_SIT,
            "Slide your back down a wall until thighs are parallel to the floor and knees sit directly above ankles. Hold steadily.",
            listOf("Resting hands on thighs" to "Keep arms at your sides or across your chest."),
            listOf("Take calm slow breaths throughout the hold.")
        ),
        CatalogExercise(
            21, "triceps-dips", "TRICEPS DIPS", "Arm", "Triceps",
            listOf("Triceps", "Shoulders", "Chest"), "REPS", 12, 2.8, 4.8, 2,
            ExerciseAnimType.DIP,
            "Place hands behind you on a sturdy chair edge. Lower hips straight down bending elbows back, then push cleanly up through palms.",
            listOf("Going too deep" to "Stop once upper arms are parallel to the floor."),
            listOf("Inhale down, exhale pressing up.")
        ),
        CatalogExercise(
            22, "dumbbell-bicep-curls", "DUMBBELL BICEP CURLS", "Arm", "Biceps",
            listOf("Biceps", "Forearms"), "REPS", 12, 2.8, 4.2, 2,
            ExerciseAnimType.DUMBBELL_CURL,
            "Stand tall holding dumbbells with palms forward. Keep elbows pinned near ribs and curl weights smoothly to shoulder height.",
            listOf("Swinging back" to "Avoid leaning back to create momentum."),
            listOf("Exhale curling up, inhale lowering.")
        ),
        CatalogExercise(
            23, "arm-circles", "ARM CIRCLES", "Shoulder & Back", "Shoulders",
            listOf("Shoulders", "Upper back", "Triceps"), "TIME", 30, 1.0, 3.0, 1,
            ExerciseAnimType.ARM_CIRCLE,
            "Extend both arms out horizontally at shoulder level and draw smooth controlled circles forward, switching backward halfway.",
            listOf("Shrugging toward ears" to "Keep neck long and shoulders down."),
            listOf("Breathe evenly throughout the set.")
        ),
        CatalogExercise(
            24, "superman", "SUPERMAN HOLD", "Shoulder & Back", "Lower back",
            listOf("Lower back", "Upper back", "Glutes"), "TIME", 30, 1.0, 3.6, 1,
            ExerciseAnimType.SUPERMAN,
            "Lie face down with arms extended overhead. Lift chest, arms, and thighs slightly off the floor squeezing lower back and glutes.",
            listOf("Cranking the neck upward" to "Keep gaze down softly at the mat."),
            listOf("Use calm shallow breaths while holding.")
        ),
        CatalogExercise(
            25, "burpees", "BURPEES", "Full Body", "Full Body",
            listOf("Chest", "Quadriceps", "Abs", "Glutes", "Calves"), "REPS", 10, 4.2, 10.0, 3,
            ExerciseAnimType.BURPEE,
            "Squat down placing hands on the floor, jump back to high plank, hop feet back beneath hips, and explode straight up reaching overhead.",
            listOf("Dropping lower back in plank" to "Land with core braced tightly."),
            listOf("Exhale sharply pushing up and jumping.")
        ),
        CatalogExercise(
            26, "high-knees", "HIGH KNEES", "Full Body", "Cardio",
            listOf("Quadriceps", "Calves", "Abs"), "TIME", 30, 1.0, 9.0, 2,
            ExerciseAnimType.HIGH_KNEES,
            "Run briskly in place driving knees up to hip height while actively pumping bent arms.",
            listOf("Leaning backward" to "Keep torso upright and core tight."),
            listOf("Quick rhythmic exhales every two steps.")
        ),
        CatalogExercise(
            27, "cobra-stretch", "COBRA STRETCH", "Stretch", "Spine",
            listOf("Abs", "Lower back", "Chest"), "TIME", 30, 1.0, 2.0, 1,
            ExerciseAnimType.STRETCH_FLOOR,
            "Lie face down with palms beside lower ribs. Gently press chest upward keeping hips grounded to stretch your abs and open the chest.",
            listOf("Pinching lower back" to "Lift only to a comfortable gentle arc."),
            listOf("Deep slow belly breaths.")
        ),
        CatalogExercise(
            28, "morning-hamstring-stretch", "HAMSTRING STRETCH", "Stretch", "Hamstrings",
            listOf("Hamstrings", "Calves", "Lower back"), "TIME", 30, 1.0, 1.8, 1,
            ExerciseAnimType.STRETCH_STANDING,
            "Lift one leg cleanly and gently pull it toward you with straight knee until feeling a smooth stretch along the back of the thigh.",
            listOf("Bouncing in the stretch" to "Hold steady and relax into the breath."),
            listOf("Slow 4-second inhales and exhales.")
        ),
        CatalogExercise(
            29, "neck-shoulder-stretch", "NECK & SHOULDER STRETCH", "Stretch", "Neck",
            listOf("Upper back", "Shoulders"), "TIME", 30, 1.0, 1.8, 1,
            ExerciseAnimType.SIDE_BEND,
            "Stand or sit upright. Gently tilt your right ear toward your right shoulder, resting your hand lightly overhead for a mild release.",
            listOf("Pulling aggressively" to "Use only the weight of your hand."),
            listOf("Relax jaw and exhale tensions down.")
        ),
        CatalogExercise(
            30, "wrist-forearm-curl", "FOREARM WRIST CURLS", "Forearm", "Forearms",
            listOf("Forearms", "Biceps"), "REPS", 16, 2.0, 3.0, 1,
            ExerciseAnimType.DUMBBELL_CURL,
            "Brace forearms against thighs or a bench with palms up. Curl wrists smoothly upward and lower slowly for full forearm burn.",
            listOf("Moving elbows" to "Keep forearms stationary and isolate wrists."),
            listOf("Exhale curling up, inhale lowering.")
        ),
        CatalogExercise(
            31, "heel-touches", "HEEL TOUCHES", "Abs", "Obliques",
            listOf("Obliques", "Abs"), "REPS", 20, 1.8, 4.0, 1,
            ExerciseAnimType.CRUNCHES,
            "Lie on your back with knees bent. Lift shoulders slightly off the mat and alternate reaching right hand to right heel and left hand to left heel.",
            listOf("Swaying hips" to "Keep knees and hips anchored steady while crunching side to side."),
            listOf("Exhale on each heel tap.")
        ),
        CatalogExercise(
            32, "flutter-kicks", "FLUTTER KICKS", "Abs", "Lower Abs",
            listOf("Abs", "Quadriceps", "Lower back"), "TIME", 30, 1.0, 5.2, 2,
            ExerciseAnimType.LEG_RAISE,
            "Lie flat on your back and hover straight legs 15 cm above the mat. Alternate crisp rapid vertical kicks while keeping lower back glued down.",
            listOf("Arching lower back" to "Keep core braced down into the floor."),
            listOf("Take quick steady rhythmic breaths.")
        ),
        CatalogExercise(
            33, "v-ups", "V-UPS", "Abs", "Abs",
            listOf("Abs", "Obliques", "Quadriceps"), "REPS", 14, 3.0, 6.2, 3,
            ExerciseAnimType.LEG_RAISE,
            "Lie flat with arms overhead. Lift torso and straight legs simultaneously into a crisp V shape reaching hands toward ankles.",
            listOf("Using jerky momentum" to "Lower with full control between reps."),
            listOf("Exhale sharply lifting into the V.")
        ),
        CatalogExercise(
            34, "side-plank-left", "SIDE PLANK LEFT", "Abs", "Obliques",
            listOf("Obliques", "Abs", "Shoulders", "Glutes"), "TIME", 25, 1.0, 3.8, 2,
            ExerciseAnimType.PLANK,
            "Rest on your left forearm with elbow beneath shoulder and feet stacked. Lift hips high into one straight rigid diagonal line.",
            listOf("Dropping hips" to "Engage your left waist steadily upward."),
            listOf("Keep smooth steady nasal breaths.")
        ),
        CatalogExercise(
            35, "hollow-body-hold", "HOLLOW BODY HOLD", "Abs", "Core",
            listOf("Abs", "Quadriceps", "Lower back"), "TIME", 30, 1.0, 4.5, 3,
            ExerciseAnimType.CRUNCHES,
            "Press lower back firmly into the mat, raise shoulders slightly, extend legs low, and hold steady banana-shaped tension.",
            listOf("Lifting lower back" to "Bend knees slightly if lower back arches."),
            listOf("Short steady breaths while bracing core.")
        ),
        CatalogExercise(
            36, "wall-push-ups", "WALL PUSH-UPS", "Chest", "Chest",
            listOf("Chest", "Shoulders", "Triceps"), "REPS", 14, 2.5, 3.2, 1,
            ExerciseAnimType.PUSH_UP,
            "Stand one arm length from a wall, place palms flat at shoulder height, bend elbows cleanly toward the wall, and press firmly back.",
            listOf("Sagging hips" to "Keep a straight rigid body line."),
            listOf("Inhale moving in, exhale pushing away.")
        ),
        CatalogExercise(
            37, "knee-push-ups", "KNEE PUSH-UPS", "Chest", "Chest",
            listOf("Chest", "Triceps", "Shoulders"), "REPS", 12, 2.8, 4.6, 1,
            ExerciseAnimType.PUSH_UP,
            "Kneel in a diagonal plank line with hands beneath shoulders. Lower chest steadily toward the floor and press back up strongly.",
            listOf("Pushing hips back" to "Keep straight line from knees to head."),
            listOf("Inhale down, exhale pushing up.")
        ),
        CatalogExercise(
            38, "decline-push-ups", "DECLINE PUSH-UPS", "Chest", "Upper Chest",
            listOf("Chest", "Shoulders", "Triceps"), "REPS", 12, 3.2, 6.5, 3,
            ExerciseAnimType.PUSH_UP,
            "Elevate toes securely on a sturdy step with hands on the floor. Lower upper chest toward the mat and drive back up cleanly.",
            listOf("Dropping hips" to "Brace abs tightly throughout."),
            listOf("Inhale lowering, exhale pressing strongly.")
        ),
        CatalogExercise(
            39, "explosive-push-ups", "EXPLOSIVE PUSH-UPS", "Chest", "Chest",
            listOf("Chest", "Triceps", "Shoulders"), "REPS", 10, 3.4, 7.5, 3,
            ExerciseAnimType.PUSH_UP,
            "Lower smoothly into a push-up and press upward explosively so palms lift lightly off the mat; land with soft elbows.",
            listOf("Landing stiff-armed" to "Absorb force cleanly into the next rep."),
            listOf("Sharp exhale on explosion.")
        ),
        CatalogExercise(
            40, "plank-shoulder-taps", "PLANK SHOULDER TAPS", "Arm", "Shoulders",
            listOf("Shoulders", "Abs", "Triceps"), "REPS", 16, 2.2, 5.0, 2,
            ExerciseAnimType.PLANK,
            "Hold a crisp high plank. Lift right hand to tap left shoulder lightly without swaying hips, then alternate cleanly.",
            listOf("Rocking torso side to side" to "Widen feet slightly and brace core."),
            listOf("Exhale on each tap.")
        ),
        CatalogExercise(
            41, "plank-up-downs", "PLANK UP-DOWNS", "Arm", "Triceps",
            listOf("Triceps", "Shoulders", "Abs"), "REPS", 12, 3.8, 6.2, 3,
            ExerciseAnimType.PLANK,
            "Start on forearms, press up onto one palm then the other into high plank, and lower smoothly back to elbows.",
            listOf("Swinging hips" to "Alternate lead arm every repetition."),
            listOf("Exhale pressing to high plank.")
        ),
        CatalogExercise(
            42, "inchworm", "INCHWORM", "Full Body", "Hamstrings",
            listOf("Hamstrings", "Shoulders", "Abs", "Triceps"), "REPS", 8, 5.0, 5.5, 2,
            ExerciseAnimType.PUSH_UP,
            "Hinge forward placing hands on the floor, walk out into high plank, pause one beat, then walk hands back to feet and stand tall.",
            listOf("Rushing plank pause" to "Hold steady straight back at full extension."),
            listOf("Breathe evenly throughout travel.")
        ),
        CatalogExercise(
            43, "reverse-lunges", "REVERSE LUNGES", "Leg", "Glutes",
            listOf("Glutes", "Quadriceps", "Hamstrings"), "REPS", 14, 2.8, 5.4, 1,
            ExerciseAnimType.LUNGE,
            "Step one foot straight back, lower back knee softly just above the floor, and push through your front heel back to standing.",
            listOf("Front heel lifting" to "Keep front foot flat and knee over toes."),
            listOf("Inhale stepping back, exhale rising.")
        ),
        CatalogExercise(
            44, "jump-squats", "JUMP SQUATS", "Leg", "Quadriceps",
            listOf("Quadriceps", "Glutes", "Calves"), "REPS", 14, 2.6, 8.8, 3,
            ExerciseAnimType.SQUAT,
            "Drop smoothly into a bodyweight squat then explode vertically upward, landing softly midfoot right back into the next squat.",
            listOf("Knees caving inward" to "Keep knees tracking over toes."),
            listOf("Exhale strongly on every jump.")
        ),
        CatalogExercise(
            45, "butt-kicks", "BUTT KICKS", "Full Body", "Cardio",
            listOf("Hamstrings", "Calves", "Quadriceps"), "TIME", 30, 1.0, 8.0, 1,
            ExerciseAnimType.HIGH_KNEES,
            "Jog lightly in place kicking heels up swiftly toward glutes while keeping torso upright and arms pumping.",
            listOf("Leaning forward" to "Stand tall with relaxed shoulders."),
            listOf("Steady rhythmic breaths.")
        ),
        CatalogExercise(
            46, "cat-cow-mobility", "CAT-COW MOBILITY", "Stretch", "Spine",
            listOf("Lower back", "Upper back", "Abs"), "TIME", 35, 1.0, 2.5, 1,
            ExerciseAnimType.STRETCH_FLOOR,
            "Start on all fours. Flow smoothly between arching your spine upward (cat) and lifting chest and tailbone softly (cow).",
            listOf("Moving too fast" to "Sync each slow transition with breath."),
            listOf("Inhale cow, exhale cat.")
        ),
        CatalogExercise(
            47, "donkey-kicks", "DONKEY KICKS", "Butt", "Glutes",
            listOf("Glutes", "Hamstrings", "Lower back"), "REPS", 16, 2.2, 4.0, 1,
            ExerciseAnimType.GLUTE_BRIDGE,
            "From tabletop, drive right heel smoothly toward ceiling keeping knee bent 90 degrees, squeeze glute, and lower with control.",
            listOf("Overarching lower back" to "Keep abs braced and pelvis square."),
            listOf("Exhale kicking heel upward.")
        ),
        CatalogExercise(
            48, "pike-push-ups", "PIKE PUSH-UPS", "Shoulder & Back", "Shoulders",
            listOf("Shoulders", "Triceps", "Upper back"), "REPS", 10, 3.4, 6.2, 3,
            ExerciseAnimType.PUSH_UP,
            "Begin in high inverted V hips up. Bend elbows lowering crown of head toward floor ahead of fingers, then press strongly back up.",
            listOf("Flaring hips crooked" to "Maintain steady inverted V angle."),
            listOf("Inhale down, exhale pressing up.")
        ),
        CatalogExercise(
            49, "standing-sky-reach", "STANDING SKY REACH", "Stretch", "Spine",
            listOf("Abs", "Upper back", "Shoulders"), "TIME", 30, 1.0, 2.2, 1,
            ExerciseAnimType.STRETCH_STANDING,
            "Stand tall rising gently onto tiptoes while reaching both arms straight overhead, elongating the entire spine upward.",
            listOf("Holding breath" to "Take long slow deep inhales reaching up."),
            listOf("Inhale reaching tall, exhale settling.")
        ),
        CatalogExercise(
            50, "dumbbell-shoulder-press", "DUMBBELL SHOULDER PRESS", "Shoulder & Back", "Shoulders",
            listOf("Shoulders", "Triceps", "Upper back"), "REPS", 12, 3.0, 4.8, 2,
            ExerciseAnimType.DUMBBELL_CURL,
            "Hold dumbbells at ear height with palms facing forward. Press straight overhead smoothly until nearly locked, then lower with control.",
            listOf("Arching lower back" to "Tuck ribs gently and squeeze glutes."),
            listOf("Exhale pressing overhead.")
        )
    )

    @Volatile
    var exercises: List<CatalogExercise> = baseExercises
        private set

    @Volatile
    var exercisesBySlug: Map<String, CatalogExercise> = baseExercises.associateBy { it.slug }
        private set

    @Volatile
    var exercisesById: Map<Int, CatalogExercise> = baseExercises.associateBy { it.id }
        private set

    @Volatile
    private var extraLoaded = false

    fun ensureLoaded(context: android.content.Context) {
        if (extraLoaded) return
        synchronized(this) {
            if (extraLoaded) return
            val extras = runCatching {
                val resId = context.resources.getIdentifier("exercises_extra", "raw", context.packageName)
                if (resId == 0) return@runCatching emptyList()
                val raw = context.resources.openRawResource(resId).bufferedReader(Charsets.UTF_8).use { it.readText() }
                val root = org.json.JSONObject(raw)
                val arr = root.optJSONArray("exercises") ?: return@runCatching emptyList()
                val out = ArrayList<CatalogExercise>(arr.length())
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val fmArr = o.optJSONArray("focusMuscles")
                    val focusMuscles = buildList {
                        if (fmArr != null) {
                            for (j in 0 until fmArr.length()) add(fmArr.getString(j))
                        }
                    }.ifEmpty { listOf(o.optString("primaryMuscle", "Full Body")) }
                    val tipArr = o.optJSONArray("tips")
                    val mistakes = buildList {
                        if (tipArr != null) {
                            for (j in 0 until tipArr.length()) add("Form tip ${j + 1}" to tipArr.getString(j))
                        }
                    }
                    val brArr = o.optJSONArray("breathing")
                    val breathing = buildList {
                        if (brArr != null) {
                            for (j in 0 until brArr.length()) add(brArr.getString(j))
                        }
                    }
                    val animName = o.optString("animType", "ARM_CIRCLE")
                    val animType = runCatching { ExerciseAnimType.valueOf(animName) }.getOrDefault(ExerciseAnimType.ARM_CIRCLE)
                    out.add(
                        CatalogExercise(
                            id = o.getInt("id"),
                            slug = o.getString("slug"),
                            name = o.getString("name"),
                            focusArea = o.getString("focusArea"),
                            primaryMuscle = o.getString("primaryMuscle"),
                            focusMuscles = focusMuscles,
                            defaultMode = o.optString("defaultMode", "REPS"),
                            defaultValue = o.optInt("defaultValue", 10),
                            secPerRep = o.optDouble("secPerRep", 2.5),
                            metValue = o.optDouble("metValue", 4.0),
                            difficulty = o.optInt("difficulty", 2),
                            animType = animType,
                            instructions = o.optString("instructions", ""),
                            commonMistakes = mistakes,
                            breathingTips = breathing,
                            recommended = false,
                            gifUrl = o.optString("gifUrl").takeIf { it.isNotBlank() }
                        )
                    )
                }
                out
            }.getOrDefault(emptyList())

            if (extras.isNotEmpty()) {
                val combined = baseExercises + extras
                exercises = combined
                exercisesBySlug = combined.associateBy { it.slug }
                exercisesById = combined.associateBy { it.id }
            }
            extraLoaded = true
        }
    }

    fun toExerciseDto(ex: CatalogExercise): ExerciseDto = ExerciseDto(
        id = ex.id,
        slug = ex.slug,
        name = ex.name,
        focusSlug = ex.focusArea.lowercase(),
        primaryMuscle = ex.primaryMuscle,
        defaultMode = ex.defaultMode,
        defaultValue = ex.defaultValue,
        secPerRep = ex.secPerRep,
        metValue = ex.metValue,
        difficulty = ex.difficulty,
        isJumping = ex.animType in setOf(ExerciseAnimType.JUMPING_JACKS, ExerciseAnimType.BURPEE, ExerciseAnimType.HIGH_KNEES),
        isUnilateral = false,
        animationUrl = null,
        thumbnailUrl = null,
        tips = ex.instructions,
        commonMistakes = ex.commonMistakes.joinToString("\n") { "${it.first}: ${it.second}" },
        breathingGuide = ex.breathingTips.joinToString("\n"),
        instructions = listOf(ex.instructions)
    )

    val challenges: List<ChallengeItem> = listOf(
        ChallengeItem(
            id = "full-body-shred",
            slug = "full-body-shred",
            daysLabel = "30 DAYS",
            totalDays = 30,
            title = "FULL BODY SHRED",
            description = "Build lean muscle & boost energy at home.",
            dailyTime = "7-22 Min",
            level = "Beginner",
            targetArea = "Full Body",
            equipment = "No Equipment",
            badgeTop = "CUSTOMIZED FOR YOU",
            filterTag = "Full Body",
            imageKey = "hero_full_body",
            gradient = ChallengeBlue,
            accentColor = Color(0xFF0055FF),
            linkedWorkoutId = 101
        ),
        ChallengeItem(
            id = "lose-weight-men",
            slug = "lose-weight-men",
            daysLabel = "30 DAYS",
            totalDays = 30,
            title = "LOSE WEIGHT FOR MEN",
            description = "Lose man boobs and love handles in just 5-10 min a day!",
            dailyTime = "5-10 Min",
            level = "Beginner",
            targetArea = "Full Body",
            equipment = "No Equipment",
            filterTag = "Lose Weight",
            imageKey = "hero_lose_weight",
            gradient = ChallengeOrange,
            accentColor = Color(0xFFF45800),
            linkedWorkoutId = 301
        ),
        ChallengeItem(
            id = "six-pack-challenge",
            slug = "six-pack-challenge",
            daysLabel = "30 DAYS",
            totalDays = 30,
            title = "SIX PACK CHALLENGE",
            description = "Crush this challenge and carve out your six-pack in no time!",
            dailyTime = "10-20 Min",
            level = "Intermediate",
            targetArea = "Abs",
            equipment = "No Equipment",
            filterTag = "Build Muscle",
            imageKey = "hero_six_pack",
            gradient = ChallengePurple,
            accentColor = Color(0xFF3A228C),
            linkedWorkoutId = 102
        ),
        ChallengeItem(
            id = "get-ripped-dumbbell",
            slug = "get-ripped-dumbbell",
            daysLabel = "30 DAYS",
            totalDays = 30,
            title = "GET RIPPED WITH DUMBBELL",
            description = "Boost your muscle tone with targeted resistance training.",
            dailyTime = "15-25 Min",
            level = "Intermediate",
            targetArea = "Upper Body",
            equipment = "Dumbbells",
            filterTag = "Build Muscle",
            imageKey = "hero_dumbbell",
            gradient = ChallengeTeal,
            accentColor = Color(0xFF008B9C),
            linkedWorkoutId = 403
        ),
        ChallengeItem(
            id = "intense-belly-burn-14",
            slug = "intense-belly-burn-14",
            daysLabel = "14 DAYS",
            totalDays = 14,
            title = "INTENSE BELLY FAT BURN",
            description = "Two-week high-energy core fat burn challenge at home.",
            dailyTime = "12-18 Min",
            level = "Intermediate",
            targetArea = "Abs",
            equipment = "No Equipment",
            filterTag = "Lose Weight",
            imageKey = "thumb_hiit",
            gradient = ChallengeOrange,
            accentColor = Color(0xFFEA580C),
            linkedWorkoutId = 301
        ),
        ChallengeItem(
            id = "lose-weight-men-30",
            slug = "lose-weight-men-30",
            daysLabel = "30 DAYS",
            totalDays = 30,
            title = "LOSE WEIGHT FOR MEN",
            description = "Daily fat-loss cardio and strength progression for 30 days.",
            dailyTime = "10-20 Min",
            level = "Beginner",
            targetArea = "Full Body",
            equipment = "No Equipment",
            filterTag = "Lose Weight",
            imageKey = "hero_lose_weight",
            gradient = ChallengeBlue,
            accentColor = Color(0xFF0284C7),
            linkedWorkoutId = 302
        ),
        ChallengeItem(
            id = "lose-weight-women-28",
            slug = "lose-weight-women-28",
            daysLabel = "28 DAYS",
            totalDays = 28,
            title = "LOSE WEIGHT FOR WOMEN",
            description = "Low-impact toning and daily calorie burn for 4 weeks.",
            dailyTime = "12-18 Min",
            level = "Beginner",
            targetArea = "Full Body",
            equipment = "No Equipment",
            filterTag = "Lose Weight",
            imageKey = "thumb_butt",
            gradient = ChallengePurple,
            accentColor = Color(0xFF7C3AED),
            linkedWorkoutId = 303
        ),
        ChallengeItem(
            id = "height-increase-28",
            slug = "height-increase-28",
            daysLabel = "28 DAYS",
            totalDays = 28,
            title = "HEIGHT INCREASE CHALLENGE",
            description = "Posture alignment, spinal decompression & mobility plan.",
            dailyTime = "15-20 Min",
            level = "Beginner",
            targetArea = "Full Body",
            equipment = "No Equipment",
            filterTag = "Full Body",
            imageKey = "banner_height_increase",
            gradient = ChallengeTeal,
            accentColor = Color(0xFF0D9488),
            linkedWorkoutId = 601
        )
    )

    // Exact 16-exercise Abs Beginner sequence matching PDF pages 28, 32, 34, 40, 42
    // (3 / 16 = 18.75% -> 19% completed!)
    private val absSetBeg = listOf(
        Triple("jumping-jacks", "TIME", 20),
        Triple("abdominal-crunches", "REPS", 16),
        Triple("russian-twist", "REPS", 20),
        Triple("mountain-climber", "TIME", 20),
        Triple("leg-raises", "REPS", 16),
        Triple("plank", "TIME", 20),
        Triple("abdominal-crunches", "REPS", 12),
        Triple("russian-twist", "REPS", 32),
        Triple("mountain-climber", "TIME", 20),
        Triple("bicycle-crunches", "REPS", 16),
        Triple("leg-raises", "REPS", 14),
        Triple("plank", "TIME", 30),
        Triple("seated-side-bend-left", "TIME", 20),
        Triple("90-90-crunch", "REPS", 14),
        Triple("cobra-stretch", "TIME", 30),
        Triple("morning-hamstring-stretch", "TIME", 30)
    )

    private val absSetInt = listOf(
        Triple("bicycle-crunches", "REPS", 24),
        Triple("russian-twist", "REPS", 28),
        Triple("leg-raises", "REPS", 16),
        Triple("heel-touches", "REPS", 24),
        Triple("flutter-kicks", "TIME", 30),
        Triple("mountain-climber", "TIME", 30),
        Triple("side-plank-left", "TIME", 25),
        Triple("plank", "TIME", 45),
        Triple("cobra-stretch", "TIME", 30)
    )

    private val absSetAdv = listOf(
        Triple("v-ups", "REPS", 16),
        Triple("hollow-body-hold", "TIME", 35),
        Triple("bicycle-crunches", "REPS", 28),
        Triple("flutter-kicks", "TIME", 35),
        Triple("mountain-climber", "TIME", 40),
        Triple("russian-twist", "REPS", 36),
        Triple("leg-raises", "REPS", 18),
        Triple("side-plank-left", "TIME", 35),
        Triple("plank", "TIME", 60),
        Triple("cobra-stretch", "TIME", 30)
    )

    private val armSetBeg = listOf(
        Triple("arm-circles", "TIME", 30),
        Triple("side-arm-raise", "REPS", 14),
        Triple("wall-push-ups", "REPS", 14),
        Triple("triceps-dips", "REPS", 12),
        Triple("dumbbell-bicep-curls", "REPS", 12),
        Triple("neck-shoulder-stretch", "TIME", 30)
    )

    private val armSetInt = listOf(
        Triple("dumbbell-bicep-curls", "REPS", 14),
        Triple("triceps-dips", "REPS", 16),
        Triple("plank-shoulder-taps", "REPS", 18),
        Triple("diamond-push-ups", "REPS", 12),
        Triple("side-arm-raise", "REPS", 16),
        Triple("inchworm", "REPS", 8),
        Triple("neck-shoulder-stretch", "TIME", 30)
    )

    private val armSetAdv = listOf(
        Triple("diamond-push-ups", "REPS", 14),
        Triple("plank-up-downs", "REPS", 14),
        Triple("dumbbell-shoulder-press", "REPS", 14),
        Triple("triceps-dips", "REPS", 20),
        Triple("dumbbell-bicep-curls", "REPS", 16),
        Triple("plank-shoulder-taps", "REPS", 24),
        Triple("pike-push-ups", "REPS", 12)
    )

    private val forearmSet = listOf(
        Triple("wrist-forearm-curl", "REPS", 18),
        Triple("dumbbell-bicep-curls", "REPS", 14),
        Triple("plank", "TIME", 35),
        Triple("plank-shoulder-taps", "REPS", 16),
        Triple("side-arm-raise", "REPS", 14),
        Triple("wrist-forearm-curl", "REPS", 20)
    )

    private val chestSetBeg = listOf(
        Triple("wall-push-ups", "REPS", 14),
        Triple("incline-push-ups", "REPS", 12),
        Triple("knee-push-ups", "REPS", 12),
        Triple("wide-arm-push-ups", "REPS", 10),
        Triple("arm-circles", "TIME", 25),
        Triple("cobra-stretch", "TIME", 30)
    )

    private val chestSetInt = listOf(
        Triple("push-ups", "REPS", 14),
        Triple("wide-arm-push-ups", "REPS", 14),
        Triple("incline-push-ups", "REPS", 16),
        Triple("diamond-push-ups", "REPS", 10),
        Triple("knee-push-ups", "REPS", 14),
        Triple("cobra-stretch", "TIME", 30)
    )

    private val chestSetAdv = listOf(
        Triple("decline-push-ups", "REPS", 14),
        Triple("explosive-push-ups", "REPS", 10),
        Triple("diamond-push-ups", "REPS", 14),
        Triple("wide-arm-push-ups", "REPS", 16),
        Triple("push-ups", "REPS", 18),
        Triple("plank-up-downs", "REPS", 12),
        Triple("cobra-stretch", "TIME", 30)
    )

    private val legSetBeg = listOf(
        Triple("squats", "REPS", 16),
        Triple("reverse-lunges", "REPS", 14),
        Triple("glute-bridge", "REPS", 16),
        Triple("wall-calf-raises", "REPS", 20),
        Triple("wall-sit", "TIME", 30),
        Triple("morning-hamstring-stretch", "TIME", 30)
    )

    private val legSetAdv = listOf(
        Triple("sumo-squats", "REPS", 20),
        Triple("jump-squats", "REPS", 14),
        Triple("forward-lunges", "REPS", 18),
        Triple("wall-sit", "TIME", 45),
        Triple("reverse-lunges", "REPS", 18),
        Triple("wall-calf-raises", "REPS", 26),
        Triple("morning-hamstring-stretch", "TIME", 30)
    )

    private val buttSet = listOf(
        Triple("glute-bridge", "REPS", 20),
        Triple("donkey-kicks", "REPS", 16),
        Triple("sumo-squats", "REPS", 16),
        Triple("reverse-lunges", "REPS", 14),
        Triple("donkey-kicks", "REPS", 16),
        Triple("wall-sit", "TIME", 35),
        Triple("morning-hamstring-stretch", "TIME", 30)
    )

    private val backSet = listOf(
        Triple("cat-cow-mobility", "TIME", 35),
        Triple("superman", "TIME", 30),
        Triple("arm-circles", "TIME", 30),
        Triple("pike-push-ups", "REPS", 10),
        Triple("dumbbell-shoulder-press", "REPS", 12),
        Triple("neck-shoulder-stretch", "TIME", 30)
    )

    private val stretchSet = listOf(
        Triple("morning-hamstring-stretch", "TIME", 30),
        Triple("neck-shoulder-stretch", "TIME", 30),
        Triple("cat-cow-mobility", "TIME", 35),
        Triple("seated-side-bend-left", "TIME", 25),
        Triple("cobra-stretch", "TIME", 30),
        Triple("standing-sky-reach", "TIME", 30)
    )

    private val heightSet = listOf(
        Triple("standing-sky-reach", "TIME", 35),
        Triple("cat-cow-mobility", "TIME", 35),
        Triple("cobra-stretch", "TIME", 30),
        Triple("morning-hamstring-stretch", "TIME", 30),
        Triple("seated-side-bend-left", "TIME", 30),
        Triple("superman", "TIME", 30)
    )

    private val hiitSet = listOf(
        Triple("high-knees", "TIME", 30),
        Triple("burpees", "REPS", 10),
        Triple("butt-kicks", "TIME", 30),
        Triple("mountain-climber", "TIME", 30),
        Triple("jump-squats", "REPS", 12),
        Triple("plank", "TIME", 30)
    )

    private val equipmentSet = listOf(
        Triple("dumbbell-bicep-curls", "REPS", 14),
        Triple("dumbbell-shoulder-press", "REPS", 12),
        Triple("wrist-forearm-curl", "REPS", 16),
        Triple("squats", "REPS", 18),
        Triple("plank-up-downs", "REPS", 12),
        Triple("russian-twist", "REPS", 24)
    )

    private val absSet = absSetInt
    private val armSet = armSetInt
    private val chestSet = chestSetInt
    private val legSet = legSetBeg

    val workouts: List<CatalogWorkout> = listOf(
        // Body Focus — Abs (p.2)
        CatalogWorkout(101, "abs-beginner", "Abs Beginner", "Start carving core strength", "Abs", setOf("body_focus", "beginner", "keep_fit"), 1, 14, 16, "thumb_abs", items = absSetBeg),
        CatalogWorkout(102, "abs-intermediate", "Abs Intermediate", "Intensify your mid-section burn", "Abs", setOf("body_focus", "build_muscle", "hiit"), 2, 22, 21, "thumb_abs", items = absSetInt),
        CatalogWorkout(103, "abs-advanced", "Abs Advanced", "High-intensity shredded core", "Abs", setOf("body_focus", "build_muscle", "challenge"), 3, 26, 21, "thumb_abs", items = absSetAdv),

        // Body Focus — Arm (p.2)
        CatalogWorkout(104, "arm-beginner", "Arm Beginner", "Stronger toned arms at home", "Arm", setOf("body_focus", "beginner"), 1, 15, 16, "thumb_arm", items = armSetBeg),
        CatalogWorkout(105, "arm-intermediate", "Arm Intermediate", "Build biceps & triceps power", "Arm", setOf("body_focus", "build_muscle"), 2, 21, 19, "thumb_arm", items = armSetInt),
        CatalogWorkout(106, "arm-advanced", "Arm Advanced", "Peak arm definition circuit", "Arm", setOf("body_focus", "build_muscle"), 3, 26, 22, "thumb_arm", items = armSetAdv),

        // Body Focus — Forearm (p.24)
        CatalogWorkout(107, "forearm-foundation", "Forearm Foundation", "Build grip & wrist endurance", "Forearm", setOf("body_focus", "equipment", "arm_shoulder"), 1, 20, 16, "thumb_arm", items = forearmSet),
        CatalogWorkout(108, "forearm-builder", "Forearm Builder", "Thicker stronger forearms", "Forearm", setOf("body_focus", "equipment", "arm_shoulder", "build_muscle"), 2, 24, 19, "thumb_arm", items = forearmSet),
        CatalogWorkout(109, "forearm-mastery", "Forearm Mastery", "Advanced grip strength circuit", "Forearm", setOf("body_focus", "equipment", "arm_shoulder"), 3, 26, 22, "thumb_arm", items = forearmSet),

        // Body Focus — Chest (p.23)
        CatalogWorkout(110, "chest-beginner", "Beginner Chest Workout", "Sculpt a strong athletic chest", "Chest", setOf("body_focus", "chest_collection", "beginner"), 1, 7, 10, "thumb_chest", items = chestSetBeg),
        CatalogWorkout(111, "chest-intermediate", "Killer Chest Routine", "Build full pec thickness", "Chest", setOf("body_focus", "chest_collection", "build_muscle"), 2, 9, 12, "thumb_chest", items = chestSetInt),
        CatalogWorkout(112, "chest-advanced", "Killer Chest Workout", "Ultimate chest mass builder", "Chest", setOf("body_focus", "chest_collection", "equipment", "challenge"), 3, 29, 20, "banner_chest_hero", items = chestSetAdv),

        // Body Focus — Leg (p.10)
        CatalogWorkout(113, "leg-beginner", "Leg Beginner", "Foundational lower body power", "Leg", setOf("body_focus", "beginner", "butt_leg"), 1, 23, 23, "thumb_leg", items = legSetBeg),
        CatalogWorkout(114, "leg-intermediate", "Leg Intermediate", "Sculpt quads, hamstrings & calves", "Leg", setOf("body_focus", "build_muscle", "butt_leg"), 2, 33, 36, "thumb_leg", items = legSetAdv),
        CatalogWorkout(115, "leg-advanced", "Leg Advanced", "Explosive lower body endurance", "Leg", setOf("body_focus", "build_muscle", "butt_leg"), 3, 42, 43, "thumb_leg", items = legSetAdv),

        // Body Focus — Butt (p.4)
        CatalogWorkout(116, "butt-lift", "Butt Lift & Rounder Booty", "Shape & lift glutes fast", "Butt", setOf("body_focus", "build_muscle", "butt_leg"), 1, 9, 10, "thumb_butt", items = buttSet),
        CatalogWorkout(117, "butt-toning", "10 Min Butt Workout", "Quick glute activation", "Butt", setOf("body_focus", "butt_leg", "keep_fit"), 2, 10, 12, "thumb_butt", items = buttSet),
        CatalogWorkout(118, "butt-blaster", "Butt Blaster Challenge", "High-burn glutes & thighs", "Butt", setOf("body_focus", "butt_leg", "burn_fat"), 3, 22, 18, "thumb_butt", items = buttSet),

        // Body Focus — Shoulder & Back (p.4, 22, 24)
        CatalogWorkout(119, "beginner-back-builder", "Beginner Back Builder", "Strong posture & back support", "Shoulder & Back", setOf("body_focus", "build_muscle", "keep_fit"), 1, 16, 14, "thumb_arm", items = backSet),
        CatalogWorkout(120, "wider-shoulders-beg", "Build Wider Shoulders", "Widen delts & upper back", "Shoulder & Back", setOf("equipment", "arm_shoulder", "beginner"), 1, 25, 18, "banner_arm_hero", items = backSet),
        CatalogWorkout(121, "wider-shoulders-int", "Build Wider Shoulders", "Intermediate shoulder sculpt", "Shoulder & Back", setOf("equipment", "arm_shoulder", "build_muscle"), 2, 17, 16, "banner_arm_hero", items = backSet),
        CatalogWorkout(122, "wider-shoulders-adv", "Build Wider Shoulders", "Advanced boulder shoulders", "Shoulder & Back", setOf("equipment", "arm_shoulder"), 3, 26, 20, "banner_arm_hero", items = backSet),

        // Burn Fat (p.11)
        CatalogWorkout(301, "intense-belly-fat", "Intense Belly Fat Burn", "14 days plan", "Abs", setOf("burn_fat", "hiit"), 2, 18, 16, "thumb_hiit", planDays = 14, items = hiitSet),
        CatalogWorkout(302, "lose-weight-men-plan", "Lose Weight for Men", "30 days plan", "Full Body", setOf("burn_fat", "challenge"), 1, 10, 12, "hero_lose_weight", planDays = 30, items = hiitSet),
        CatalogWorkout(303, "lose-weight-women-plan", "Lose Weight for Women", "28 days plan", "Full Body", setOf("burn_fat"), 1, 12, 14, "thumb_butt", planDays = 28, items = hiitSet),
        CatalogWorkout(304, "10-min-shredded-arms", "10 Min Shredded Arms", "Fast arm definition", "Arm", setOf("burn_fat", "arm_shoulder", "build_muscle"), 1, 11, 12, "thumb_arm", items = armSet),
        CatalogWorkout(305, "belly-hiit-beg", "Belly Fat Burner HIIT Beginner", "Torch calories at home", "Abs", setOf("burn_fat", "picks", "hiit", "beginner"), 1, 20, 24, "thumb_cardio", items = hiitSet),
        CatalogWorkout(306, "belly-hiit-int", "Belly Fat Burner HIIT Intermediate", "Sweat & burn mid-section", "Abs", setOf("burn_fat", "hiit"), 2, 26, 30, "thumb_cardio", items = hiitSet),
        CatalogWorkout(307, "belly-hiit-adv", "Belly Fat Burner HIIT Advanced", "Max fat burn interval", "Abs", setOf("burn_fat", "hiit"), 3, 29, 34, "thumb_cardio", items = hiitSet),
        CatalogWorkout(308, "lose-fat-no-jumping", "Lose Fat (No Jumping!)", "Joint-friendly apartment cardio", "Full Body", setOf("burn_fat", "picks", "low_impact"), 2, 20, 22, "thumb_cardio", items = legSet),

        // Just For You (p.3, 15)
        CatalogWorkout(401, "intense-leg-transformation", "Intense Leg Transformation", "Build powerful legs", "Leg", setOf("just_for_you", "butt_leg"), 3, 31, 30, "thumb_leg", items = legSet),
        CatalogWorkout(402, "bigger-arms-challenge", "Bigger Arms Challenge", "High-volume arm builder", "Arm", setOf("just_for_you", "arm_shoulder"), 3, 28, 23, "thumb_arm", items = armSet),
        CatalogWorkout(403, "easy-arm-dumbbell", "Easy Arm Workout with Dumbbells", "Simple resistance arm routine", "Arm", setOf("just_for_you", "equipment", "arm_shoulder"), 1, 17, 12, "thumb_arm", items = armSet),
        CatalogWorkout(404, "bigger-strong-quads", "Bigger Strong Quads Leg Workout", "Focused quad strength", "Leg", setOf("just_for_you", "butt_leg"), 2, 11, 12, "thumb_leg", items = legSet),
        CatalogWorkout(405, "killer-core-hiit", "Killer Core HIIT Advanced", "Non-stop core conditioning", "Abs", setOf("just_for_you", "challenge", "hiit"), 3, 49, 53, "thumb_hiit", items = hiitSet),
        CatalogWorkout(406, "dumbbell-abs-shaper", "Dumbbell Abs Shaper", "Weighted core sculpting", "Abs", setOf("just_for_you", "equipment"), 2, 22, 16, "thumb_abs", items = absSetInt),

        // Stretch & Warm Up / Keep Fit (p.4, 16, 17, 20)
        CatalogWorkout(501, "upper-body-stretching", "Upper Body Stretching", "Open chest, back & shoulders", "Stretch", setOf("stretch", "keep_fit", "warm_up"), 1, 13, 16, "thumb_neck_stretch", items = stretchSet),
        CatalogWorkout(502, "lower-back-pain-relief", "Lower Back Pain Relief", "Gentle spine decompression", "Stretch", setOf("stretch", "keep_fit", "low_impact"), 1, 15, 18, "thumb_stretch", items = stretchSet),
        CatalogWorkout(503, "morning-warm-up", "Morning Warm-Up", "Wake up joints & circulation", "Stretch", setOf("stretch", "keep_fit", "warm_up"), 1, 9, 10, "thumb_stretch", items = stretchSet),
        CatalogWorkout(504, "before-workout-warm-up", "Before Workout Warm-Up", "Prep muscles safely", "Stretch", setOf("stretch", "keep_fit", "warm_up"), 1, 5, 5, "thumb_cardio", items = stretchSet),
        CatalogWorkout(505, "full-body-stretching", "Full Body Stretching", "Complete mobility & recovery", "Stretch", setOf("stretch", "keep_fit"), 1, 11, 14, "thumb_stretch", items = stretchSet),
        CatalogWorkout(506, "lower-body-stretching", "Lower Body Stretching", "Release tight hips & hamstrings", "Stretch", setOf("stretch", "keep_fit"), 1, 15, 18, "thumb_butt", items = stretchSet),
        CatalogWorkout(507, "neck-shoulder-relief", "Neck & Shoulder Tension Relief", "Ease desk posture tightness", "Stretch", setOf("stretch", "keep_fit"), 1, 16, 17, "thumb_neck_stretch", items = stretchSet),
        CatalogWorkout(508, "sleepy-time-stretching", "Sleepy Time Stretching", "Wind down calmly before bed", "Stretch", setOf("stretch", "keep_fit", "low_impact"), 1, 12, 13, "thumb_stretch", items = stretchSet),
        CatalogWorkout(509, "shoulder-tension-relief", "Shoulder Tension Relief", "Release knots & soreness", "Stretch", setOf("stretch"), 1, 10, 12, "thumb_neck_stretch", items = stretchSet),

        // Height Increase (p.14)
        CatalogWorkout(601, "height-challenge", "Height Increase Challenge", "28 days plan", "Stretch", setOf("height"), 1, 15, 16, "banner_height_increase", planDays = 28, items = heightSet),
        CatalogWorkout(602, "height-starter", "Height Starter", "Gentle posture alignment", "Stretch", setOf("height"), 1, 16, 22, "banner_height_increase", items = heightSet),
        CatalogWorkout(603, "grow-taller-foundation", "Grow Taller Foundation", "Spinal extension mobility", "Stretch", setOf("height"), 1, 16, 22, "thumb_stretch", items = heightSet),
        CatalogWorkout(604, "360-height-boost", "360 Height Boost", "Full-chain decompression", "Stretch", setOf("height"), 2, 19, 22, "thumb_neck_stretch", items = heightSet),
        CatalogWorkout(605, "explosive-height-gains", "Explosive Height Gains", "Dynamic stretching & jumps", "Stretch", setOf("height"), 2, 19, 22, "banner_height_increase", items = hiitSet),
        CatalogWorkout(606, "extreme-height-growth", "Extreme Height Growth", "Deep mobility & extension", "Stretch", setOf("height"), 3, 21, 26, "thumb_stretch", items = heightSet),
        CatalogWorkout(607, "maximum-height-growth", "Maximum Height Growth", "Complete daily height routine", "Stretch", setOf("height"), 3, 21, 26, "banner_height_increase", items = heightSet),

        // Discover extras (p.18–23)
        CatalogWorkout(701, "3-ex-lose-belly-fat", "3 Exercises Lose Belly Fat", "Only 3 simple exercises and take just 6 min a day! The fat-blasting abs exercises that will curve your abs at home.", "Abs", setOf("fast", "burn_fat"), 1, 9, 9, "thumb_hiit", items = listOf(Triple("abdominal-crunches", "REPS", 18), Triple("russian-twist", "REPS", 24), Triple("mountain-climber", "TIME", 30), Triple("plank", "TIME", 35), Triple("heel-touches", "REPS", 20), Triple("cobra-stretch", "TIME", 30))),
        CatalogWorkout(702, "6-min-tabata", "6 Min Tabata", "Quick sweat burst", "Full Body", setOf("fast", "hiit"), 2, 6, 8, "thumb_cardio", items = hiitSet),
        CatalogWorkout(703, "only-4-moves-abs", "Only 4 Moves for Abs", "Simple core starter", "Abs", setOf("beginner"), 1, 8, 8, "thumb_abs", items = listOf(Triple("abdominal-crunches", "REPS", 16), Triple("heel-touches", "REPS", 20), Triple("leg-raises", "REPS", 12), Triple("plank", "TIME", 30))),
        CatalogWorkout(704, "leg-no-jumping", "Leg Workout (No Jumping!)", "Knee-friendly leg burn", "Leg", setOf("beginner", "low_impact", "butt_leg"), 1, 14, 14, "thumb_leg", items = legSetBeg),
        CatalogWorkout(705, "arm-no-pushups", "Arm Workout (No Push-Ups!)", "Sculpted arms zero push-ups", "Arm", setOf("beginner", "arm_shoulder"), 2, 19, 16, "thumb_arm", items = listOf(Triple("arm-circles", "TIME", 30), Triple("side-arm-raise", "REPS", 16), Triple("dumbbell-bicep-curls", "REPS", 14), Triple("wrist-forearm-curl", "REPS", 18), Triple("dumbbell-shoulder-press", "REPS", 12), Triple("neck-shoulder-stretch", "TIME", 30))),
        CatalogWorkout(706, "plank-challenge", "Plank Challenge", "Core stability test", "Abs", setOf("challenge"), 2, 10, 10, "thumb_cardio", items = listOf(Triple("plank", "TIME", 40), Triple("side-plank-left", "TIME", 30), Triple("plank-shoulder-taps", "REPS", 20), Triple("plank-up-downs", "REPS", 12), Triple("hollow-body-hold", "TIME", 30), Triple("cobra-stretch", "TIME", 30))),
        CatalogWorkout(707, "sculpted-arms-workout", "Sculpted Arms Workout", "Tone biceps & shoulders", "Arm", setOf("build_muscle", "equipment"), 2, 9, 10, "thumb_arm", items = equipmentSet),
        CatalogWorkout(708, "beginner-chest-sculpt", "Beginner Chest Sculpt", "With dumbbell chest routine", "Chest", setOf("equipment", "chest_collection"), 1, 26, 20, "banner_chest_hero", items = equipmentSet),
        CatalogWorkout(709, "bigger-chest-builder", "Bigger Chest Builder", "Progressive pec workout", "Chest", setOf("equipment", "chest_collection", "build_muscle"), 2, 28, 22, "thumb_chest", items = chestSetInt),
        CatalogWorkout(710, "man-boobs-hiit-beg", "Get Rid of Man Boobs HIIT", "Target chest fat fast", "Chest", setOf("equipment", "chest_collection", "burn_fat"), 1, 17, 16, "thumb_cardio", items = hiitSet),
        CatalogWorkout(711, "man-boobs-hiit-int", "Get Rid of Man Boobs HIIT", "Higher intensity chest HIIT", "Chest", setOf("chest_collection", "burn_fat"), 2, 18, 18, "thumb_cardio", items = chestSetInt),
        CatalogWorkout(712, "man-boobs-hiit-adv", "Get Rid of Man Boobs HIIT", "Max burn chest shred", "Chest", setOf("chest_collection", "burn_fat"), 3, 22, 22, "thumb_cardio", items = chestSetAdv),
        CatalogWorkout(713, "quick-bigger-chest", "Quick Bigger Chest Building", "Fast pec pump routine", "Chest", setOf("chest_collection", "fast"), 2, 11, 14, "thumb_chest", items = chestSetAdv),
    )

    val workoutsById: Map<Int, CatalogWorkout> = workouts.associateBy { it.id }

    fun toWorkoutDto(w: CatalogWorkout): WorkoutDto {
        val refs = w.items.mapIndexedNotNull { idx, (slug, mode, value) ->
            val ex = exercisesBySlug[slug] ?: return@mapIndexedNotNull null
            WorkoutExerciseRefDto(
                exerciseId = ex.id,
                orderIndex = idx,
                mode = mode,
                targetValue = value,
                restAfterSec = if (idx == w.items.lastIndex) 0 else 25,
                exercise = toExerciseDto(ex)
            )
        }
        return WorkoutDto(
            id = w.id,
            slug = w.slug,
            title = w.title,
            subtitle = w.subtitle,
            focusSlug = w.focusGroup.lowercase(),
            categorySlug = w.categories.firstOrNull(),
            difficulty = w.difficulty,
            estimatedDurationSec = w.durationMins * 60,
            estimatedCalories = (w.durationMins * 6.5).toInt().coerceAtLeast(30),
            exerciseCount = w.exerciseCountLabel,
            coverImageUrl = w.imageKey,
            isFeatured = w.id == 701,
            exercises = refs
        )
    }

    fun difficultyLabel(difficulty: Int): String = when (difficulty) {
        1 -> "Beginner"
        2 -> "Intermediate"
        else -> "Advanced"
    }

    fun replacementsFor(exercise: CatalogExercise): List<CatalogExercise> {
        val sameArea = exercises.filter { it.id != exercise.id && it.focusArea == exercise.focusArea }
        val others = exercises.filter { it.id != exercise.id && it.focusArea != exercise.focusArea }
        return (sameArea + others).take(8)
    }

    fun formatDuration(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return String.format("%02d:%02d", m, s)
    }
}
