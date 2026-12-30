'use strict';

// Original clean-room bodyweight fitness catalog (zero third-party copied text/assets).
// Mode: 'TIME' (seconds) or 'REPS' (repetitions).

// Focus area names, descriptions, workout titles and category labels match the
// real "Home Workout - No Equipment" app's in-app strings, while the exercise
// library and instruction text remain original clean-room content.
const FOCUS_AREAS = [
  { slug: 'abs', name: 'Abs', description: 'Chase those dream abs! Here are some great exercises to make your abs stunning.', sortOrder: 1 },
  { slug: 'arm', name: 'Arm', description: 'Get stronger arms and wider shoulders with targeted workouts. Suitable for all fitness levels.', sortOrder: 2 },
  { slug: 'back', name: 'Back', description: 'Relax back muscles and prevent back injuries', sortOrder: 3 },
  { slug: 'butt', name: 'Butt', description: 'High intensity workouts make you feel your butt burning. Increase the curve of your butt in the most efficient way.', sortOrder: 4 },
  { slug: 'chest', name: 'Chest', description: 'Time to build your superhero chest! Check this perfect workout to carve out a strong chest.', sortOrder: 5 },
  { slug: 'full-body', name: 'Full Body', description: 'Our well-rounded fitness plan targets different muscle groups, keeping your workouts exciting.', sortOrder: 6 },
  { slug: 'leg', name: 'Leg', description: 'Leg day is power day. Embrace the burn!', sortOrder: 7 },
  { slug: 'shoulder-back', name: 'Shoulder & Back', description: 'Sculpt sleek arms, a sexy back, and a flat belly. Start glowing!', sortOrder: 8 },
  { slug: 'stretch', name: 'Stretch', description: 'Relax your body and improve range of motion. It’s also a good stretching routine for running and exercise.', sortOrder: 9 },
];

const WORKOUT_CATEGORIES = [
  { slug: 'home-focus', name: 'Body Focus', section: 'HOME', sortOrder: 1 },
  { slug: 'picks-for-you', name: 'You May Like', section: 'DISCOVER', sortOrder: 1 },
  { slug: 'quick-7min', name: '7 Min', section: 'DISCOVER', sortOrder: 2 },
  { slug: 'fat-burn', name: 'Fat Burning HIIT', section: 'DISCOVER', sortOrder: 3 },
  { slug: 'no-jumping', name: 'No Jumping', section: 'DISCOVER', sortOrder: 4 },
  { slug: 'warmup-stretch', name: 'Stretch & Warm Up', section: 'DISCOVER', sortOrder: 5 },
];

// [slug, name, focusSlug, primary, secondary[], mode, defaultVal, secPerRep, met, diff(1..3), unilateral, jumping, tips, mistakes, breathing, steps[]]
const rawExercises = [
  // --- ABS (14) ---
  ['abdominal-crunches', 'Abdominal Crunches', 'abs', 'Rectus Abdominis', ['Obliques'], 'REPS', 16, 2.4, 4.0, 1, 0, 0,
    'Lift shoulder blades just off the floor and pause briefly at the top.', 'Avoid pulling on your neck with clasped hands.', 'Exhale as you curl up, inhale lowering down.',
    ['Lie flat on your back with knees bent and feet hip-width apart.', 'Place fingertips lightly behind your ears with elbows wide.', 'Engage your core and lift your upper back off the mat.', 'Lower slowly with control without dropping your shoulders.']],
  ['heel-touches', 'Heel Touches', 'abs', 'Obliques', ['Rectus Abdominis'], 'REPS', 20, 1.8, 4.0, 1, 0, 0,
    'Keep shoulder blades slightly lifted throughout the movement.', 'Do not sway your hips side to side.', 'Exhale on each reach toward your heel.',
    ['Lie on your back with knees bent and arms at your sides.', 'Slightly lift your head and shoulders off the floor.', 'Bend sideways to touch your right heel with your right hand.', 'Return through center and reach for your left heel.']],
  ['leg-raises', 'Leg Raises', 'abs', 'Lower Abs', ['Hip Flexors'], 'REPS', 14, 2.8, 4.8, 2, 0, 0,
    'Press your lower back firmly into the floor throughout.', 'Stop lowering before your lower back arches.', 'Inhale lowering legs, exhale lifting up.',
    ['Lie flat with arms resting straight along your sides.', 'Keep both legs together and nearly straight.', 'Lift legs toward the ceiling until hips are nearly stacked.', 'Lower slowly until heels hover just above the floor.']],
  ['plank-hold', 'Plank Hold', 'abs', 'Core Stabilizers', ['Shoulders', 'Glutes'], 'TIME', 30, 1.0, 3.8, 1, 0, 0,
    'Form a straight line from crown of head to heels.', 'Do not let hips sag or pike upward.', 'Breathe steadily in through the nose and out through the mouth.',
    ['Rest on forearms with elbows directly under shoulders.', 'Extend legs behind you and tuck toes under.', 'Brace core, squeeze glutes, and keep gaze down.', 'Hold steady without holding your breath.']],
  ['russian-twists', 'Russian Twists', 'abs', 'Obliques', ['Rectus Abdominis'], 'REPS', 20, 2.0, 4.8, 2, 0, 0,
    'Rotate from your ribcage rather than swinging only your arms.', 'Keep your spine long and chest lifted.', 'Exhale sharply on each twist.',
    ['Sit tall with knees bent and heels lightly touching the floor.', 'Lean back slightly until your core engages.', 'Clasp hands in front of your chest.', 'Rotate torso smoothly right, then left to complete one pair.']],
  ['bicycle-crunches', 'Bicycle Crunches', 'abs', 'Obliques', ['Rectus Abdominis', 'Hip Flexors'], 'REPS', 20, 2.2, 5.5, 2, 0, 0,
    'Keep tempo controlled to maximize core tension.', 'Avoid tugging your head forward.', 'Exhale as opposite elbow meets knee.',
    ['Lie back with hands gently behind your head and knees bent.', 'Lift shoulders and extend right leg forward.', 'Rotate right elbow toward left knee.', 'Switch sides smoothly in a steady pedaling motion.']],
  ['mountain-climbers', 'Mountain Climbers', 'abs', 'Core Stabilizers', ['Shoulders', 'Quads'], 'TIME', 30, 1.0, 8.0, 2, 0, 1,
    'Keep hands stacked directly under shoulders and hips level.', 'Drive knees toward chest without bouncing hips up.', 'Maintain brisk rhythmic breathing.',
    ['Start in a crisp high plank position.', 'Drive your right knee toward your chest.', 'Quickly switch legs, extending right back and pulling left in.', 'Continue alternating at a controlled athletic pace.']],
  ['dead-bug', 'Dead Bug', 'abs', 'Transverse Abdominis', ['Hip Flexors'], 'REPS', 14, 3.0, 3.5, 1, 0, 0,
    'Glue your lumbar spine gently against the mat.', 'Move slowly so opposite limbs extend together.', 'Exhale fully as limbs extend away.',
    ['Lie on your back with arms pointed up and knees bent 90 degrees.', 'Lower right arm overhead while extending left leg straight.', 'Pause briefly before returning to start.', 'Repeat with left arm and right leg.']],
  ['side-plank-left', 'Side Plank (Left)', 'abs', 'Obliques', ['Glute Medius', 'Shoulders'], 'TIME', 25, 1.0, 3.8, 2, 1, 0,
    'Stack shoulders, hips, and ankles in one straight plane.', 'Keep top hip from rolling forward.', 'Keep steady nasal breaths throughout the hold.',
    ['Lie on your left side with elbow directly beneath shoulder.', 'Stack feet or stagger top foot forward for balance.', 'Lift hips off the floor into a rigid line.', 'Hold calmly while bracing your left side waist.']],
  ['side-plank-right', 'Side Plank (Right)', 'abs', 'Obliques', ['Glute Medius', 'Shoulders'], 'TIME', 25, 1.0, 3.8, 2, 1, 0,
    'Keep neck neutral in line with your spine.', 'Avoid shrugging your supporting shoulder.', 'Breathe evenly without bracing your jaw.',
    ['Lie on your right side with elbow beneath shoulder.', 'Extend legs straight and stack ankles.', 'Drive hips upward into a straight side line.', 'Hold steady for the target duration.']],
  ['flutter-kicks', 'Flutter Kicks', 'abs', 'Lower Abs', ['Hip Flexors'], 'TIME', 30, 1.0, 5.2, 2, 0, 0,
    'Keep kicks small and rapid while lower back stays down.', 'Place hands under hips only if lower back lifts.', 'Use smooth short breaths.',
    ['Lie flat on your back with legs extended.', 'Lift shoulders slightly and hover heels 15 cm off the mat.', 'Alternate raising and lowering legs in crisp kicks.', 'Keep core tight throughout the interval.']],
  ['reverse-crunches', 'Reverse Crunches', 'abs', 'Lower Abs', ['Rectus Abdominis'], 'REPS', 14, 2.8, 4.5, 2, 0, 0,
    'Curl hips up gently instead of swinging knees with momentum.', 'Lower hips slowly vertebra by vertebra.', 'Exhale lifting hips, inhale lowering.',
    ['Lie on your back with knees bent 90 degrees over hips.', 'Rest palms flat by your sides for stability.', 'Engage lower abs to peel hips slightly off the floor.', 'Return slowly without letting knees drop past hips.']],
  ['v-ups', 'V-Ups', 'abs', 'Rectus Abdominis', ['Hip Flexors'], 'REPS', 12, 3.2, 6.2, 3, 0, 0,
    'Keep legs straight and lift torso and legs simultaneously.', 'Regress by bending knees slightly if hamstrings are tight.', 'Exhale sharply as hands meet ankles.',
    ['Lie flat with arms extended overhead.', 'Contract core to lift upper body and legs together into a V.', 'Reach fingertips toward toes at peak height.', 'Lower smoothly back to full extension.']],
  ['hollow-body-hold', 'Hollow Body Hold', 'abs', 'Transverse Abdominis', ['Lower Abs', 'Quads'], 'TIME', 30, 1.0, 4.5, 3, 0, 0,
    'Tuck pelvis slightly so lower back never leaves the floor.', 'Keep toes pointed and thighs squeezed.', 'Use quick shallow breaths while bracing.',
    ['Lie on your back with arms overhead.', 'Press lower back down and raise shoulders slightly.', 'Extend legs low while keeping back sealed to floor.', 'Hold the banana-shaped tension cleanly.']],

  // --- CHEST (12) ---
  ['wall-push-ups', 'Wall Push-Ups', 'chest', 'Pectorals', ['Triceps', 'Front Delts'], 'REPS', 12, 2.5, 3.2, 1, 0, 0,
    'Walk feet farther back to increase difficulty.', 'Keep body rigid from ankles to shoulders.', 'Inhale toward wall, exhale pushing away.',
    ['Stand facing a wall roughly one arm length away.', 'Place palms flat on the wall at shoulder height.', 'Bend elbows at roughly 45 degrees as chest nears wall.', 'Press firmly back to starting posture.']],
  ['incline-push-ups', 'Incline Push-Ups', 'chest', 'Lower Chest', ['Triceps', 'Core'], 'REPS', 12, 2.8, 4.5, 1, 0, 0,
    'Use a sturdy bench, sofa edge, or counter.', 'Keep elbows angled back around 45 degrees.', 'Inhale lowering, exhale pressing up.',
    ['Place hands slightly wider than shoulders on an elevated surface.', 'Step feet back into a straight plank angle.', 'Lower chest toward the edge with elbows tucked.', 'Press cleanly back to full arm extension.']],
  ['knee-push-ups', 'Knee Push-Ups', 'chest', 'Pectorals', ['Triceps', 'Shoulders'], 'REPS', 12, 2.8, 4.6, 1, 0, 0,
    'Maintain a straight line from knees through hips to head.', 'Avoid leaving hips pushed backward.', 'Inhale down, exhale up.',
    ['Start kneeling with palms stacked beneath shoulders.', 'Shift weight forward so body forms a diagonal line.', 'Lower chest nearly to the mat with controlled elbows.', 'Push through palms back to start.']],
  ['standard-push-ups', 'Push-Ups', 'chest', 'Pectorals', ['Triceps', 'Front Delts', 'Core'], 'REPS', 12, 3.0, 6.0, 2, 0, 0,
    'Keep glutes and abs engaged so lower back never dips.', 'Track elbows at roughly 45 degrees from torso.', 'Inhale down, exhale driving up.',
    ['Start in high plank with hands slightly outside shoulder width.', 'Lower entire body as one rigid unit toward the floor.', 'Pause briefly when chest hovers just above mat.', 'Press through full palms back to lockout.']],
  ['wide-arm-push-ups', 'Wide-Arm Push-Ups', 'chest', 'Outer Chest', ['Front Delts'], 'REPS', 12, 3.0, 6.0, 2, 0, 0,
    'Go only as deep as shoulders feel strong and comfortable.', 'Keep wrists comfortable and fingers spread wide.', 'Inhale down, exhale press.',
    ['Set hands wider than shoulder width in high plank.', 'Lower chest steadily between hands.', 'Pause softly near the bottom.', 'Press back up focusing on squeezing chest.']],
  ['decline-push-ups', 'Decline Push-Ups', 'chest', 'Upper Chest', ['Front Delts', 'Triceps'], 'REPS', 10, 3.2, 6.5, 3, 0, 0,
    'Elevate feet on a stable chair or step.', 'Avoid flaring hips upward or sagging lower back.', 'Inhale lowering, exhale pressing strongly.',
    ['Place toes on a sturdy elevated platform and hands on the floor.', 'Set hands directly under shoulders.', 'Lower head and chest toward floor smoothly.', 'Push strongly back to straight arms.']],
  ['diamond-push-ups', 'Diamond Push-Ups', 'chest', 'Inner Chest', ['Triceps'], 'REPS', 10, 3.2, 6.5, 3, 0, 0,
    'Slide hands slightly lower if wrists feel tight.', 'Keep elbows close to your ribcage.', 'Inhale down, exhale press.',
    ['Form a diamond shape beneath your chest with thumbs and index fingers.', 'Brace core in a straight plank line.', 'Lower chest smoothly toward your hands.', 'Extend arms completely at the top.']],
  ['staggered-push-ups', 'Staggered Push-Ups', 'chest', 'Pectorals', ['Triceps', 'Core'], 'REPS', 10, 3.2, 6.2, 2, 0, 0,
    'Switch hand lead every repetition or halfway through set.', 'Keep chest facing squarely toward the mat.', 'Exhale on each press up.',
    ['Start in plank with one hand forward and one back near ribs.', 'Lower chest evenly toward the ground.', 'Press up smoothly and alternate hand positions.', 'Keep hips square throughout.']],
  ['hindu-push-ups', 'Hindu Push-Ups', 'chest', 'Pectorals', ['Shoulders', 'Triceps', 'Mobility'], 'REPS', 10, 4.0, 6.5, 3, 0, 0,
    'Flow smoothly from high hips down and forward into upward chest lift.', 'Keep core braced as hips drop near floor.', 'Exhale as chest sweeps upward.',
    ['Begin in downward-facing dog with hips high.', 'Bend elbows and swoop chest low along the floor.', 'Straighten arms and lift chest forward and up.', 'Push hips back to the high V start.']],
  ['chest-squeeze-isometric', 'Isometric Chest Squeeze', 'chest', 'Inner Chest', ['Shoulders'], 'TIME', 30, 1.0, 3.0, 1, 0, 0,
    'Press palms firmly together throughout the whole hold.', 'Keep shoulders relaxed down away from ears.', 'Breathe deeply and steadily.',
    ['Stand or sit tall with elbows raised out wide.', 'Press palms flat together directly in front of sternum.', 'Apply steady maximal pressure inward.', 'Maintain posture and steady breathing.']],
  ['plyo-clapping-push-ups', 'Explosive Push-Ups', 'chest', 'Pectorals', ['Triceps', 'Power'], 'REPS', 8, 3.4, 7.5, 3, 0, 1,
    'Land with soft elbows to absorb force smoothly.', 'Skip clapping if building power; focus on lifting palms lightly.', 'Sharp exhale on explosion upward.',
    ['Start in standard push-up position with tight core.', 'Lower rapidly with control toward the mat.', 'Drive explosively so hands clear the floor briefly.', 'Land softly into the next controlled rep.']],
  ['cobra-chest-stretch', 'Cobra Chest Stretch', 'stretch', 'Pectorals', ['Abs', 'Spine'], 'TIME', 30, 1.0, 2.2, 1, 0, 0,
    'Stop below any lower-back pinch.', 'Draw shoulders back and down to open chest.', 'Slow deep belly breaths.',
    ['Lie face down with palms beside lower ribs.', 'Gently press chest off the floor keeping hips grounded.', 'Look slightly forward with long neck.', 'Hold comfortably while breathing deeply.']],

  // --- ARM (12) ---
  ['arm-circles-cw', 'Arm Circles (Forward)', 'arm', 'Shoulders', ['Biceps', 'Upper Back'], 'TIME', 30, 1.0, 3.0, 1, 0, 0,
    'Keep arms straight and controlled at shoulder height.', 'Avoid shrugging ears upward.', 'Steady breathing throughout.',
    ['Stand tall with feet shoulder-width apart.', 'Extend both arms directly out to sides.', 'Trace smooth medium circles forward.', 'Keep torso still while shoulders work.']],
  ['arm-circles-ccw', 'Arm Circles (Backward)', 'arm', 'Rear Delts', ['Shoulders', 'Upper Back'], 'TIME', 30, 1.0, 3.0, 1, 0, 0,
    'Squeeze shoulder blades slightly as arms sweep back.', 'Keep elbows soft rather than hyperextended.', 'Breathe evenly.',
    ['Extend arms sideways at shoulder level.', 'Draw smooth backward circles.', 'Maintain neutral neck and tall posture.', 'Control circle size evenly.']],
  ['triceps-dips', 'Triceps Dips (Chair/Floor)', 'arm', 'Triceps', ['Front Delts', 'Chest'], 'REPS', 12, 2.8, 4.8, 2, 0, 0,
    'Use a stable chair or bench; keep back close to edge.', 'Stop when upper arms are parallel to floor.', 'Inhale down, exhale pressing up.',
    ['Sit on edge of sturdy chair with hands beside hips.', 'Slide hips off edge with knees bent or straight.', 'Lower hips straight down bending elbows back.', 'Push through palms to extend arms cleanly.']],
  ['inchworms', 'Inchworms', 'arm', 'Shoulders', ['Hamstrings', 'Core', 'Triceps'], 'REPS', 8, 5.0, 5.5, 2, 0, 0,
    'Keep knees straight as hamstrings allow when walking out.', 'Pause briefly in solid plank each rep.', 'Breathe smoothly throughout travel.',
    ['Stand tall and hinge forward placing palms on floor.', 'Walk hands forward until body is in high plank.', 'Pause one second with core braced.', 'Walk hands back to feet and stand tall.']],
  ['plank-shoulder-taps', 'Plank Shoulder Taps', 'arm', 'Shoulders', ['Core', 'Triceps'], 'REPS', 16, 2.2, 5.0, 2, 0, 0,
    'Widen feet slightly to keep hips completely still.', 'Tap slowly without rocking torso.', 'Exhale on each tap.',
    ['Hold a firm high plank position.', 'Lift right hand to tap left shoulder lightly.', 'Return right hand and tap right shoulder with left hand.', 'Keep pelvis square to the floor throughout.']],
  ['plank-up-downs', 'Plank Up-Downs', 'arm', 'Triceps', ['Shoulders', 'Core'], 'REPS', 10, 4.0, 6.2, 3, 0, 0,
    'Alternate which arm presses up each round.', 'Avoid letting hips swing side to side.', 'Exhale pressing to high plank.',
    ['Start in forearm plank with braced core.', 'Place right palm where right elbow sat, then left palm.', 'Press up into high plank.', 'Lower back to elbows with control.']],
  ['triceps-floor-extensions', 'Floor Triceps Extensions', 'arm', 'Triceps', ['Core'], 'REPS', 12, 3.0, 4.5, 2, 0, 0,
    'Keep elbows tucked directly forward, not flaring out.', 'Use knees on floor to scale down easily.', 'Exhale extending elbows.',
    ['Begin in forearm plank with palms flat.', 'Keep core tight and hips level.', 'Press palms firmly to lift elbows off the mat.', 'Lower elbows gently back down under control.']],
  ['diamond-knee-pushups', 'Knee Diamond Push-Ups', 'arm', 'Triceps', ['Inner Chest'], 'REPS', 10, 3.0, 4.5, 1, 0, 0,
    'Great bridge toward full diamond push-ups.', 'Keep wrists aligned and elbows tucked.', 'Inhale down, exhale up.',
    ['Kneel in angled plank line with hands forming a diamond.', 'Lower chest steadily toward your thumbs.', 'Pause briefly just above hands.', 'Press smoothly back to full extension.']],
  ['side-arm-raises', 'Side Arm Raises', 'arm', 'Lateral Delts', ['Traps'], 'TIME', 30, 1.0, 3.2, 1, 0, 0,
    'Focus on slow tension with active shoulder control.', 'Stop at shoulder height.', 'Exhale lifting, inhale lowering.',
    ['Stand tall with arms at your sides and fists lightly closed.', 'Raise arms smoothly out sideways to shoulder height.', 'Hold briefly at top with tense deltoids.', 'Lower slowly over two full seconds.']],
  ['shadow-punches', 'Shadow Punches', 'arm', 'Shoulders', ['Triceps', 'Core', 'Cardio'], 'TIME', 30, 1.0, 6.8, 1, 0, 0,
    'Rotate hips slightly and snap fists back to guard.', 'Stay light on the balls of your feet.', 'Short sharp exhales on punches.',
    ['Stand in staggered athletic stance with fists near chin.', 'Alternate punching straight out left and right.', 'Pull each punching hand straight back to guard.', 'Keep brisk athletic cadence.']],
  ['reverse-wall-push-taps', 'Doorframe / Reverse Rows', 'arm', 'Biceps', ['Upper Back', 'Rear Delts'], 'REPS', 12, 3.0, 4.0, 1, 0, 0,
    'Grip a secure doorframe or sturdy towel anchor carefully.', 'Lead the pull with elbows drawing behind ribs.', 'Exhale pulling in, inhale extending.',
    ['Hold edges of a sturdy doorframe standing close with feet forward.', 'Lean back cleanly until arms are straight.', 'Pull chest smoothly toward hands squeezing shoulder blades.', 'Return slowly with control.']],
  ['triceps-overhead-stretch', 'Overhead Triceps Stretch', 'stretch', 'Triceps', ['Lats'], 'TIME', 30, 1.0, 2.0, 1, 0, 0,
    'Keep ribs tucked and head upright against arm.', 'Switch sides halfway through timer.', 'Deep calm breaths.',
    ['Reach right arm overhead and bend elbow behind head.', 'Gently press elbow downward with left hand.', 'Hold smoothly without forcing shoulder.', 'Switch to left arm halfway.']],

  // --- LEG (14) ---
  ['bodyweight-squats', 'Squats', 'leg', 'Quadriceps', ['Glutes', 'Hamstrings'], 'REPS', 14, 2.8, 5.2, 1, 0, 0,
    'Keep chest lifted and heels glued to the floor.', 'Track knees in the same direction as toes.', 'Inhale down, exhale driving up.',
    ['Stand with feet shoulder-width apart and toes turned slightly out.', 'Sit hips back and bend knees to lower torso.', 'Reach parallel depth or comfortable pain-free range.', 'Drive through midfoot and heels to stand tall.']],
  ['sumo-squats', 'Sumo Squats', 'leg', 'Inner Thighs', ['Glutes', 'Quadriceps'], 'REPS', 14, 2.8, 5.2, 1, 0, 0,
    'Maintain a taller torso angle than regular squats.', 'Push knees gently outward on ascent.', 'Exhale standing up and squeeze glutes.',
    ['Stand wide with toes angled out about 45 degrees.', 'Drop hips straight down between ankles.', 'Hold one beat at bottom depth.', 'Drive evenly through full feet back up.']],
  ['lunges', 'Forward Lunges', 'leg', 'Quadriceps', ['Glutes', 'Hamstrings'], 'REPS', 14, 3.0, 5.5, 2, 0, 0,
    'Step long enough so front heel remains flat.', 'Keep torso tall and core braced.', 'Exhale pushing back to start.',
    ['Stand tall with hands on hips or clasped at chest.', 'Step forward and lower both knees toward 90 degrees.', 'Stop gently before back knee bangs floor.', 'Push firmly through front heel back to standing.']],
  ['reverse-lunges', 'Reverse Lunges', 'leg', 'Glutes', ['Quadriceps', 'Hamstrings'], 'REPS', 14, 3.0, 5.4, 1, 0, 0,
    'Often kinder on knees than forward lunges.', 'Keep front shin nearly vertical.', 'Inhale stepping back, exhale driving forward.',
    ['Stand tall with feet hip-width apart.', 'Step right foot smoothly backward lowering back knee.', 'Keep weight centered over front heel.', 'Drive up to standing and alternate legs.']],
  ['glute-bridge', 'Glute Bridge', 'butt', 'Glutes', ['Hamstrings', 'Lower Back'], 'REPS', 16, 2.6, 4.0, 1, 0, 0,
    'Squeeze glutes firmly at top instead of overarching spine.', 'Pause one full second at peak.', 'Exhale lifting hips.',
    ['Lie on back with knees bent and feet flat hip-width apart.', 'Push evenly through heels to lift hips.', 'Form a straight line from shoulders to knees.', 'Lower hips slowly until just above mat.']],
  ['single-leg-bridge-left', 'Single-Leg Bridge (Left)', 'butt', 'Glutes', ['Hamstrings', 'Core'], 'REPS', 12, 2.8, 4.5, 2, 1, 0,
    'Keep hips completely level—do not let free hip drop.', 'Drive hard through grounded left heel.', 'Exhale pressing upward.',
    ['Lie back with left foot flat and right leg extended up.', 'Brace core and lift hips with left glute.', 'Pause cleanly at top.', 'Lower slowly with control.']],
  ['single-leg-bridge-right', 'Single-Leg Bridge (Right)', 'butt', 'Glutes', ['Hamstrings', 'Core'], 'REPS', 12, 2.8, 4.5, 2, 1, 0,
    'Keep both hip bones level throughout the rep.', 'Avoid cramping by keeping foot slightly closer.', 'Exhale pressing up.',
    ['Lie back with right foot flat and left leg lifted.', 'Drive through right heel raising hips high.', 'Squeeze glute for a beat.', 'Lower slowly under control.']],
  ['calf-raises', 'Standing Calf Raises', 'leg', 'Calves', ['Ankles'], 'REPS', 20, 2.0, 3.5, 1, 0, 0,
    'Pause high on tiptoes to maximize contraction.', 'Hold a wall lightly if balancing is tricky.', 'Exhale lifting heels.',
    ['Stand upright with feet hip-width apart.', 'Press smoothly onto the balls of both feet.', 'Lift heels as high as possible.', 'Lower slowly until heels kiss the floor.']],
  ['wall-sit', 'Wall Sit', 'leg', 'Quadriceps', ['Glutes'], 'TIME', 35, 1.0, 4.5, 2, 0, 0,
    'Keep thighs parallel to floor and back flat to wall.', 'Resist resting hands on thighs.', 'Steady slow breaths.',
    ['Slide back down a flat wall until knees hit 90 degrees.', 'Stack knees directly over ankles.', 'Brace core gently and relax shoulders.', 'Hold motionless until timer ends.']],
  ['side-lying-leg-lift-left', 'Side-Lying Leg Lift (Left)', 'butt', 'Glute Medius', ['Outer Thigh'], 'REPS', 14, 2.4, 3.6, 1, 1, 0,
    'Keep toes pointing straight forward, not up.', 'Avoid rolling hips backward.', 'Exhale lifting leg.',
    ['Lie on right side with legs straight and stacked.', 'Support head with bottom arm.', 'Lift top left leg smoothly upward.', 'Lower just shy of touching bottom leg.']],
  ['side-lying-leg-lift-right', 'Side-Lying Leg Lift (Right)', 'butt', 'Glute Medius', ['Outer Thigh'], 'REPS', 14, 2.4, 3.6, 1, 1, 0,
    'Control the lowering phase slowly.', 'Keep torso straight and waist lightly engaged.', 'Exhale lifting.',
    ['Lie on left side with hips stacked vertically.', 'Keep right leg straight with foot flexed.', 'Raise leg cleanly toward ceiling.', 'Lower with steady tension.']],
  ['curtsy-lunges', 'Curtsy Lunges', 'leg', 'Glutes', ['Outer Thigh', 'Quads'], 'REPS', 14, 3.0, 5.5, 2, 0, 0,
    'Keep chest proud and front knee tracking over toes.', 'Take a comfortable diagonal step.', 'Exhale returning tall.',
    ['Stand tall with feet hip-width apart.', 'Step left foot diagonally behind right leg.', 'Lower gently until front thigh nears parallel.', 'Return to center and switch sides.']],
  ['jump-squats', 'Jump Squats', 'leg', 'Quadriceps', ['Glutes', 'Calves', 'Power'], 'REPS', 12, 2.8, 8.8, 3, 0, 1,
    'Land softly midfoot directly into the next squat bend.', 'Keep knees from collapsing inward.', 'Exhale explosively jumping.',
    ['Stand shoulder-width apart and drop into quarter/half squat.', 'Swing arms back then drive upward jumping cleanly.', 'Absorb landing smoothly with bent knees.', 'Reset posture quickly between jumps.']],
  ['quad-stretch', 'Standing Quad Stretch', 'stretch', 'Quadriceps', ['Hip Flexors'], 'TIME', 30, 1.0, 2.0, 1, 0, 0,
    'Keep knees close together and stand tall.', 'Switch sides halfway.', 'Relaxed slow breaths.',
    ['Stand near a wall for balance if needed.', 'Pull right heel gently toward glutes.', 'Hold hip tucked forward subtly.', 'Switch to left leg halfway.']],

  // --- SHOULDER & BACK (12) ---
  ['superman-hold', 'Superman Hold', 'back', 'Lower Back', ['Glutes', 'Upper Back'], 'TIME', 30, 1.0, 3.6, 1, 0, 0,
    'Keep gaze down so neck stays aligned with spine.', 'Lift thighs and chest evenly just a few inches.', 'Short calm breaths.',
    ['Lie face down with arms extended forward.', 'Squeeze glutes and upper back to lift arms and legs.', 'Keep chin tucked softly.', 'Hold cleanly for the full interval.']],
  ['superman-swimmers', 'Swimmers', 'back', 'Back Extensors', ['Glutes', 'Rear Delts'], 'REPS', 20, 2.0, 4.4, 2, 0, 0,
    'Alternate lifting opposite arm and leg with crisp control.', 'Avoid rocking torso side to side.', 'Steady rhythmic breathing.',
    ['Lie prone with arms overhead.', 'Lift right arm and left leg slightly off floor.', 'Lower and lift left arm with right leg.', 'Continue alternating smoothly.']],
  ['pike-push-ups', 'Pike Push-Ups', 'shoulder-back', 'Shoulders', ['Triceps', 'Upper Chest'], 'REPS', 10, 3.4, 6.2, 3, 0, 0,
    'Aim crown of head slightly ahead of fingertips.', 'Keep heels lifted if hamstrings are tight.', 'Inhale down, exhale pressing up.',
    ['Start in downward dog with hips high and hands shoulder-width.', 'Bend elbows lowering head smoothly toward floor.', 'Hover just above the mat.', 'Press powerfully back to high pike.']],
  ['prone-y-raises', 'Prone Y Raises', 'shoulder-back', 'Lower Traps', ['Rear Delts', 'Upper Back'], 'REPS', 12, 3.0, 3.2, 1, 0, 0,
    'Keep thumbs pointed upward and shoulders down.', 'Small controlled lifts beat momentum.', 'Exhale lifting arms.',
    ['Lie face down with arms extended forward in a Y shape.', 'Thumbs point toward the ceiling.', 'Lift both arms smoothly squeezing mid-back.', 'Lower slowly to hover above floor.']],
  ['prone-w-raises', 'Prone W Raises', 'shoulder-back', 'Mid Back', ['Rear Delts', 'Rotator Cuff'], 'REPS', 12, 3.0, 3.2, 1, 0, 0,
    'Squeeze shoulder blades together and down.', 'Avoid arching your neck upward.', 'Exhale lifting elbows.',
    ['Lie face down with elbows bent into a W shape.', 'Lift chest slightly keeping neck neutral.', 'Drive thumbs and elbows upward squeezing upper back.', 'Pause briefly and lower with control.']],
  ['cat-cow-stretch', 'Cat-Cow Mobility', 'stretch', 'Spine', ['Core', 'Shoulders'], 'TIME', 35, 1.0, 2.5, 1, 0, 0,
    'Move slowly through every vertebra.', 'Keep palms stacked directly below shoulders.', 'Inhale cow (drop belly), exhale cat (round spine).',
    ['Start on all fours with knees under hips.', 'Arch back smoothly lifting chest and tailbone.', 'Reverse movement rounding spine high toward ceiling.', 'Flow steadily with breathing.']],
  ['bird-dog', 'Bird Dog', 'back', 'Back Stabilizers', ['Core', 'Glutes'], 'REPS', 14, 3.2, 3.5, 1, 0, 0,
    'Imagine balancing a glass of water across your lower back.', 'Reach long rather than arching high.', 'Exhale extending, inhale returning.',
    ['Start on hands and knees in tabletop.', 'Extend right arm forward and left leg straight back.', 'Pause two seconds holding flat hips.', 'Return smoothly and alternate sides.']],
  ['wall-angels', 'Wall Angels', 'shoulder-back', 'Upper Back', ['Rear Delts', 'Posture'], 'REPS', 12, 3.6, 2.8, 1, 0, 0,
    'Keep lower back, head, and wrists near wall without flaring ribs.', 'Move gently within pain-free shoulder mobility.', 'Exhale sliding arms upward.',
    ['Stand with back and head resting comfortably against a wall.', 'Raise elbows to 90 degrees with backs of hands near wall.', 'Glide arms overhead smoothly.', 'Pull elbows back down toward ribcage.']],
  ['snow-angels-prone', 'Prone Snow Angels', 'shoulder-back', 'Mid Back', ['Rear Delts', 'Glutes'], 'REPS', 10, 3.8, 3.6, 2, 0, 0,
    'Keep arms hovering just off the floor the entire sweep.', 'Keep forehead angled down.', 'Steady slow breathing.',
    ['Lie face down with arms extended past hips.', 'Lift chest slightly and hover straight arms.', 'Sweep arms wide around to overhead.', 'Return back down near hips in control.']],
  ['reverse-snow-bridge', 'Reverse Plank Hold', 'back', 'Posterior Chain', ['Shoulders', 'Glutes', 'Hamstrings'], 'TIME', 25, 1.0, 4.0, 2, 0, 0,
    'Point toes gently and keep hips high.', 'Bend knees slightly if shoulders feel tight.', 'Breathe evenly keeping neck aligned.',
    ['Sit with legs extended straight and palms behind hips.', 'Press firmly into hands and heels lifting hips.', 'Hold straight line from ankles to shoulders.', 'Squeeze glutes and open chest gently.']],
  ['childs-pose', 'Child’s Pose', 'stretch', 'Lats', ['Lower Back', 'Hips'], 'TIME', 30, 1.0, 1.8, 1, 0, 0,
    'Let forehead rest softly on mat and sink hips toward heels.', 'Walk fingertips slightly farther to feel lat stretch.', 'Slow deep diaphragmatic breaths.',
    ['Kneel with big toes touching and knees slightly wide.', 'Fold forward extending arms along the floor.', 'Relax neck and shoulders down completely.', 'Breathe slowly into your back ribs.']],
  ['scapular-push-ups', 'Scapular Push-Ups', 'shoulder-back', 'Serratus Anterior', ['Shoulders', 'Upper Back'], 'REPS', 14, 2.4, 3.8, 1, 0, 0,
    'Keep elbows completely straight; only shoulder blades move.', 'Maintain tight plank throughout.', 'Exhale protracting (pushing floor away).',
    ['Start in high plank with locked elbows.', 'Let chest sink slightly drawing shoulder blades together.', 'Push floor away spreading shoulder blades wide.', 'Repeat smoothly without bending elbows.']],

  // --- FULL BODY & CARDIO (14) ---
  ['jumping-jacks', 'Jumping Jacks', 'full-body', 'Full Body', ['Calves', 'Shoulders', 'Cardio'], 'TIME', 30, 1.0, 8.0, 1, 0, 1,
    'Land lightly on the balls of your feet.', 'Keep arms reaching cleanly overhead.', 'Steady rhythmic breathing.',
    ['Stand upright with feet together and arms at sides.', 'Jump feet wide while sweeping arms overhead.', 'Jump back softly returning hands to sides.', 'Repeat at an energetic steady pace.']],
  ['step-jacks', 'Step Jacks (No Jumping)', 'full-body', 'Full Body', ['Shoulders', 'Calves'], 'TIME', 30, 1.0, 5.0, 1, 0, 0,
    'Joint-friendly zero-impact alternative to jumping jacks.', 'Keep brisk arm drive for cardio benefit.', 'Breathe smoothly.',
    ['Stand tall with arms down.', 'Step right foot wide while sweeping arms overhead.', 'Return center and step left foot wide.', 'Alternate smoothly with zero impact.']],
  ['high-knees', 'High Knees', 'full-body', 'Cardio', ['Hip Flexors', 'Calves', 'Core'], 'TIME', 30, 1.0, 9.0, 2, 0, 1,
    'Pump arms actively and stay tall—avoid leaning backward.', 'Land softly on forefoot.', 'Exhale rhythmically every two steps.',
    ['Stand tall with core braced.', 'Drive right knee up to hip height.', 'Quickly switch to left knee in place.', 'Keep brisk rhythmic running motion.']],
  ['butt-kicks', 'Butt Kicks', 'full-body', 'Hamstrings', ['Calves', 'Cardio'], 'TIME', 30, 1.0, 8.0, 1, 0, 1,
    'Keep knees pointing straight down beneath hips.', 'Stay light on feet and pump arms.', 'Consistent easy breaths.',
    ['Stand upright ready to jog in place.', 'Kick right heel smoothly up toward glutes.', 'Alternate immediately with left heel.', 'Maintain steady cardio tempo.']],
  ['march-in-place', 'Power March in Place', 'full-body', 'Cardio', ['Core', 'Hip Flexors'], 'TIME', 30, 1.0, 4.5, 1, 0, 0,
    'Ideal warm-up or low-impact cardio recovery move.', 'Swing opposite arms briskly with knees.', 'Steady nasal breathing.',
    ['Stand tall with shoulders relaxed.', 'Lift right knee high while swinging left arm.', 'Lower softly and switch sides.', 'Keep posture proud throughout.']],
  ['burpees-modified', 'No-Push-Up Burpees', 'full-body', 'Full Body', ['Quads', 'Core', 'Cardio'], 'REPS', 10, 4.0, 8.8, 2, 0, 1,
    'Step back into plank instead of jumping for lower impact.', 'Brace core when landing in plank.', 'Exhale jumping or standing tall.',
    ['Stand tall then squat down planting hands on mat.', 'Jump or step feet straight back into crisp plank.', 'Pull feet forward back beneath hips.', 'Stand or hop up reaching hands overhead.']],
  ['burpees-full', 'Full Burpees', 'full-body', 'Full Body', ['Chest', 'Quads', 'Cardio'], 'REPS', 10, 4.5, 10.5, 3, 0, 1,
    'Pace smoothly to keep every push-up crisp.', 'Absorb jump landing softly into next squat.', 'Exhale pushing up and hopping.',
    ['Squat down and place hands firmly on floor.', 'Jump feet back to high plank and drop chest cleanly.', 'Press up and snap feet forward to hands.', 'Explode straight up overhead and repeat.']],
  ['skater-hops', 'Skater Hops', 'full-body', 'Glutes', ['Calves', 'Cardio', 'Balance'], 'TIME', 30, 1.0, 7.8, 2, 0, 1,
    'Stabilize smoothly on each landing before pushing off.', 'Keep chest lifted.', 'Exhale on lateral push.',
    ['Shift weight to right leg in slight athletic bend.', 'Leap sideways to land softly on left foot.', 'Sweep right foot gently behind left without dropping hips.', 'Bound back across to the right.']],
  ['squat-to-reach', 'Squat to Overhead Reach', 'full-body', 'Full Body', ['Glutes', 'Shoulders', 'Mobility'], 'TIME', 30, 1.0, 5.2, 1, 0, 0,
    'Great total-body low-impact warm-up.', 'Keep heels grounded in the squat.', 'Inhale down, exhale reaching tall.',
    ['Stand shoulder-width apart.', 'Sit smoothly into a bodyweight squat.', 'Drive upward sweeping both arms tall overhead.', 'Flow smoothly without rushing.']],
  ['walkout-plank-jacks', 'Walkout to Plank Jacks', 'full-body', 'Full Body', ['Shoulders', 'Core', 'Calves'], 'REPS', 8, 5.5, 7.5, 2, 0, 1,
    'Keep hips level during the jack step.', 'Option: step feet out one at a time for no impact.', 'Steady breathing.',
    ['Hinge forward and walk hands to high plank.', 'Hop feet out wide and back in cleanly.', 'Walk hands back toward feet.', 'Stand tall to finish one rep.']],
  ['bear-crawl-hold', 'Bear Crawl Hold', 'full-body', 'Core Stabilizers', ['Quads', 'Shoulders'], 'TIME', 30, 1.0, 5.2, 2, 0, 0,
    'Hover knees only 3–5 cm off the mat.', 'Keep back flat like a tabletop.', 'Steady short breaths.',
    ['Start on hands and knees with toes tucked.', 'Stack wrists under shoulders and knees under hips.', 'Lift knees subtly off the ground.', 'Hold rigid resisting any hip sway.']],
  ['fast-feet-shuffle', 'Fast Feet Shuffle', 'full-body', 'Cardio', ['Calves', 'Quads'], 'TIME', 25, 1.0, 8.5, 2, 0, 1,
    'Stay low in an athletic quarter squat.', 'Keep steps quick, quiet, and light.', 'Short rapid breaths.',
    ['Stand wide with knees slightly bent and chest up.', 'Rapidly tap left and right forefeet in place.', 'Keep arms poised forward for balance.', 'Maintain fast athletic rhythm.']],
  ['standing-cross-crunch', 'Standing Cross Crunches', 'full-body', 'Obliques', ['Hip Flexors', 'Cardio'], 'TIME', 30, 1.0, 5.0, 1, 0, 0,
    'No jumping required; crunch ribs toward lifted knee.', 'Keep standing knee slightly soft.', 'Exhale on each knee-elbow touch.',
    ['Stand upright with hands behind ears.', 'Lift right knee diagonally toward left elbow.', 'Lower smoothly and lift left knee to right elbow.', 'Keep crisp rhythmic tempo.']],
  ['full-body-cooldown', 'Full-Body Standing Stretch', 'stretch', 'Mobility', ['Hamstrings', 'Shoulders', 'Spine'], 'TIME', 40, 1.0, 2.0, 1, 0, 0,
    'Release jaw and shoulder tension as heart rate settles.', 'Never bounce into a stretch.', 'Slow 4-second inhales and exhales.',
    ['Reach arms wide and overhead for two full breaths.', 'Fold softly forward letting knees bend slightly.', 'Roll back up slowly stacking each vertebra.', 'Roll shoulders back gently to finish.']],
];

const EXERCISES = rawExercises.map((row) => ({
  slug: row[0],
  name: row[1],
  focusSlug: row[2],
  primaryMuscle: row[3],
  secondaryMuscles: row[4],
  defaultMode: row[5],
  defaultValue: row[6],
  secPerRep: row[7],
  metValue: row[8],
  difficulty: row[9],
  equipmentRequired: 0,
  isUnilateral: row[10],
  isJumping: row[11],
  tips: row[12],
  commonMistakes: row[13],
  breathingGuide: row[14],
  steps: row[15],
  animationUrl: `/media/exercises/${row[0]}.svg`,
  thumbnailUrl: `/media/exercises/${row[0]}.svg`,
}));

// Helper to build workout entries concisely: [exerciseSlug, mode, value, restSec]
const WORKOUTS = [
  // --- HOME: ABS (3 levels) ---
  { slug: 'abs-beginner', title: 'Beginner Abs Shred', subtitle: 'Just 7 min a day for visible abs! Get started with short and easy abs workouts. No excuses!', focusSlug: 'abs', categorySlug: 'home-focus', difficulty: 1, featured: 0, sortOrder: 1, exercises: [
    ['jumping-jacks', 'TIME', 20, 15], ['abdominal-crunches', 'REPS', 14, 20], ['heel-touches', 'REPS', 16, 20], ['dead-bug', 'REPS', 12, 20], ['plank-hold', 'TIME', 25, 20], ['cobra-chest-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'abs-intermediate', title: 'Belly Fat Burner HIIT Intermediate', subtitle: 'Melt that belly fat away today and feel the burn!', focusSlug: 'abs', categorySlug: 'home-focus', difficulty: 2, featured: 0, sortOrder: 2, exercises: [
    ['jumping-jacks', 'TIME', 30, 15], ['abdominal-crunches', 'REPS', 20, 20], ['russian-twists', 'REPS', 24, 20], ['leg-raises', 'REPS', 14, 25], ['bicycle-crunches', 'REPS', 20, 25], ['mountain-climbers', 'TIME', 30, 20], ['plank-hold', 'TIME', 40, 20], ['cobra-chest-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'abs-advanced', title: 'Belly Fat Burner HIIT Advanced', subtitle: 'Burn belly fat, shape your waist and feel proud!', focusSlug: 'abs', categorySlug: 'home-focus', difficulty: 3, featured: 0, sortOrder: 3, exercises: [
    ['high-knees', 'TIME', 30, 15], ['v-ups', 'REPS', 14, 25], ['hollow-body-hold', 'TIME', 30, 25], ['reverse-crunches', 'REPS', 16, 20], ['flutter-kicks', 'TIME', 35, 25], ['side-plank-left', 'TIME', 30, 15], ['side-plank-right', 'TIME', 30, 20], ['mountain-climbers', 'TIME', 40, 20], ['plank-hold', 'TIME', 50, 0]
  ]},

  // --- HOME: CHEST (3 levels) ---
  { slug: 'chest-beginner', title: 'Beginner Chest Workout', subtitle: 'Time to build your superhero chest! Check this perfect workout to carve out a strong chest.', focusSlug: 'chest', categorySlug: 'home-focus', difficulty: 1, featured: 0, sortOrder: 4, exercises: [
    ['arm-circles-cw', 'TIME', 25, 15], ['wall-push-ups', 'REPS', 14, 20], ['incline-push-ups', 'REPS', 12, 25], ['knee-push-ups', 'REPS', 10, 25], ['chest-squeeze-isometric', 'TIME', 25, 20], ['cobra-chest-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'chest-intermediate', title: 'Bigger Chest Builder', subtitle: 'If you want to build up pecs, try this routine to see the best chest gains that you are capable of.', focusSlug: 'chest', categorySlug: 'home-focus', difficulty: 2, featured: 0, sortOrder: 5, exercises: [
    ['jumping-jacks', 'TIME', 30, 15], ['incline-push-ups', 'REPS', 14, 20], ['standard-push-ups', 'REPS', 12, 25], ['wide-arm-push-ups', 'REPS', 12, 25], ['staggered-push-ups', 'REPS', 10, 25], ['knee-push-ups', 'REPS', 12, 20], ['chest-squeeze-isometric', 'TIME', 30, 20], ['cobra-chest-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'chest-advanced', title: 'Killer Chest Workout', subtitle: 'Arm your chest for the fight! This is the ultimate chest workout to gain pec mass.', focusSlug: 'chest', categorySlug: 'home-focus', difficulty: 3, featured: 0, sortOrder: 6, exercises: [
    ['jumping-jacks', 'TIME', 30, 15], ['decline-push-ups', 'REPS', 12, 25], ['diamond-push-ups', 'REPS', 12, 25], ['hindu-push-ups', 'REPS', 10, 30], ['plyo-clapping-push-ups', 'REPS', 8, 30], ['wide-arm-push-ups', 'REPS', 14, 25], ['standard-push-ups', 'REPS', 14, 20], ['cobra-chest-stretch', 'TIME', 30, 0]
  ]},

  // --- HOME: ARM (3 levels) ---
  { slug: 'arm-beginner', title: 'Beginner Arm Routine', subtitle: '7 min arm fat blasting workout! Get rid of flabby arms and sculpt beautiful, lean arms.', focusSlug: 'arm', categorySlug: 'home-focus', difficulty: 1, featured: 0, sortOrder: 7, exercises: [
    ['arm-circles-cw', 'TIME', 25, 10], ['arm-circles-ccw', 'TIME', 25, 15], ['side-arm-raises', 'TIME', 30, 20], ['diamond-knee-pushups', 'REPS', 10, 25], ['reverse-wall-push-taps', 'REPS', 12, 20], ['shadow-punches', 'TIME', 30, 20], ['triceps-overhead-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'arm-intermediate', title: 'Arm Building Circuit', subtitle: 'Get stronger arms and wider shoulders with targeted workouts. Suitable for all fitness levels.', focusSlug: 'arm', categorySlug: 'home-focus', difficulty: 2, featured: 0, sortOrder: 8, exercises: [
    ['arm-circles-cw', 'TIME', 30, 15], ['triceps-dips', 'REPS', 14, 25], ['inchworms', 'REPS', 8, 25], ['plank-shoulder-taps', 'REPS', 16, 20], ['triceps-floor-extensions', 'REPS', 12, 25], ['shadow-punches', 'TIME', 40, 20], ['triceps-overhead-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'arm-advanced', title: 'Arm Mass Builder', subtitle: 'No push-ups! No equipment! Tone and shape your arms with effective arm workouts.', focusSlug: 'arm', categorySlug: 'home-focus', difficulty: 3, featured: 0, sortOrder: 9, exercises: [
    ['shadow-punches', 'TIME', 30, 15], ['diamond-push-ups', 'REPS', 12, 25], ['plank-up-downs', 'REPS', 12, 25], ['triceps-dips', 'REPS', 16, 25], ['pike-push-ups', 'REPS', 10, 30], ['inchworms', 'REPS', 10, 25], ['triceps-floor-extensions', 'REPS', 14, 20], ['triceps-overhead-stretch', 'TIME', 30, 0]
  ]},

  // --- HOME: LEG (3 levels) ---
  { slug: 'leg-beginner', title: '10 Min Leg Workout', subtitle: 'Leg day is power day. Embrace the burn!', focusSlug: 'leg', categorySlug: 'home-focus', difficulty: 1, featured: 0, sortOrder: 10, exercises: [
    ['march-in-place', 'TIME', 25, 15], ['bodyweight-squats', 'REPS', 14, 25], ['reverse-lunges', 'REPS', 12, 25], ['glute-bridge', 'REPS', 16, 20], ['side-lying-leg-lift-left', 'REPS', 14, 15], ['side-lying-leg-lift-right', 'REPS', 14, 20], ['calf-raises', 'REPS', 20, 20], ['quad-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'leg-intermediate', title: 'Shred Your Quads', subtitle: 'Burn thigh fat in 7 min. Low impact workout that is suitable for everyone, even people with weak knees.', focusSlug: 'leg', categorySlug: 'home-focus', difficulty: 2, featured: 0, sortOrder: 11, exercises: [
    ['jumping-jacks', 'TIME', 30, 15], ['sumo-squats', 'REPS', 16, 25], ['lunges', 'REPS', 16, 25], ['curtsy-lunges', 'REPS', 14, 25], ['single-leg-bridge-left', 'REPS', 12, 15], ['single-leg-bridge-right', 'REPS', 12, 25], ['wall-sit', 'TIME', 35, 25], ['calf-raises', 'REPS', 24, 20], ['quad-stretch', 'TIME', 30, 0]
  ]},
  { slug: 'leg-advanced', title: 'Intense Leg Power Challenge', subtitle: 'Sculpt your lower body, transform your whole self!', focusSlug: 'leg', categorySlug: 'home-focus', difficulty: 3, featured: 0, sortOrder: 12, exercises: [
    ['high-knees', 'TIME', 30, 15], ['jump-squats', 'REPS', 12, 30], ['lunges', 'REPS', 20, 25], ['sumo-squats', 'REPS', 20, 25], ['curtsy-lunges', 'REPS', 16, 25], ['single-leg-bridge-left', 'REPS', 14, 15], ['single-leg-bridge-right', 'REPS', 14, 25], ['wall-sit', 'TIME', 50, 20], ['quad-stretch', 'TIME', 30, 0]
  ]},

  // --- HOME: SHOULDER & BACK (3 levels) ---
  { slug: 'shoulder-back-beginner', title: 'Beginner Back Builder', subtitle: 'Relax back muscles and prevent back injuries', focusSlug: 'back', categorySlug: 'home-focus', difficulty: 1, featured: 0, sortOrder: 13, exercises: [
    ['cat-cow-stretch', 'TIME', 35, 10], ['wall-angels', 'REPS', 12, 20], ['prone-y-raises', 'REPS', 12, 20], ['prone-w-raises', 'REPS', 12, 20], ['bird-dog', 'REPS', 14, 20], ['superman-hold', 'TIME', 25, 20], ['childs-pose', 'TIME', 30, 0]
  ]},
  { slug: 'shoulder-back-intermediate', title: 'Shoulder Tension Relief', subtitle: 'Relieve shoulder tension and ease shoulder pain. You can do it anywhere!', focusSlug: 'shoulder-back', categorySlug: 'home-focus', difficulty: 2, featured: 0, sortOrder: 14, exercises: [
    ['arm-circles-ccw', 'TIME', 30, 15], ['scapular-push-ups', 'REPS', 14, 20], ['superman-swimmers', 'REPS', 20, 25], ['snow-angels-prone', 'REPS', 12, 25], ['reverse-plank-hold-alias', 'TIME', 25, 20], ['bird-dog', 'REPS', 16, 20], ['childs-pose', 'TIME', 30, 0]
  ].map((e) => (e[0] === 'reverse-plank-hold-alias' ? ['reverse-snow-bridge', e[1], e[2], e[3]] : e))},
  { slug: 'shoulder-back-advanced', title: 'Intense V-Taper Challenge', subtitle: 'Sculpt sleek arms, a sexy back, and a flat belly. Start glowing!', focusSlug: 'shoulder-back', categorySlug: 'home-focus', difficulty: 3, featured: 0, sortOrder: 15, exercises: [
    ['scapular-push-ups', 'REPS', 16, 15], ['pike-push-ups', 'REPS', 12, 30], ['snow-angels-prone', 'REPS', 14, 25], ['superman-swimmers', 'REPS', 24, 25], ['hindu-push-ups', 'REPS', 10, 30], ['reverse-snow-bridge', 'TIME', 35, 20], ['childs-pose', 'TIME', 30, 0]
  ]},

  // --- DISCOVER: PICKS FOR YOU ---
  { slug: 'full-body-energizer', title: 'Full Body Shred', subtitle: 'Try these top exercises for a FULL-BODY SHRED!', focusSlug: 'full-body', categorySlug: 'picks-for-you', difficulty: 1, featured: 1, sortOrder: 20, exercises: [
    ['squat-to-reach', 'TIME', 30, 15], ['jumping-jacks', 'TIME', 30, 20], ['incline-push-ups', 'REPS', 12, 25], ['bodyweight-squats', 'REPS', 14, 25], ['bird-dog', 'REPS', 12, 20], ['plank-hold', 'TIME', 30, 15], ['full-body-cooldown', 'TIME', 40, 0]
  ]},
  { slug: 'desk-posture-reset', title: 'Neck & Shoulder Tension Relief', subtitle: 'Simple stretches for immediate back pain relief. Strengthen and mobilize your lower back.', focusSlug: 'back', categorySlug: 'picks-for-you', difficulty: 1, featured: 0, sortOrder: 21, exercises: [
    ['cat-cow-stretch', 'TIME', 40, 10], ['wall-angels', 'REPS', 12, 15], ['prone-w-raises', 'REPS', 12, 20], ['glute-bridge', 'REPS', 14, 20], ['dead-bug', 'REPS', 12, 15], ['childs-pose', 'TIME', 35, 0]
  ]},

  // --- DISCOVER: 7 MIN QUICK ---
  { slug: 'seven-min-classic', title: '7 Min Classic', subtitle: 'Designed based on ACSM research, proven to improve fitness and health.', focusSlug: 'full-body', categorySlug: 'quick-7min', difficulty: 2, featured: 1, sortOrder: 22, exercises: [
    ['jumping-jacks', 'TIME', 30, 10], ['wall-sit', 'TIME', 30, 10], ['standard-push-ups', 'TIME', 30, 10], ['abdominal-crunches', 'TIME', 30, 10], ['bodyweight-squats', 'TIME', 30, 10], ['triceps-dips', 'TIME', 30, 10], ['plank-hold', 'TIME', 30, 10], ['high-knees', 'TIME', 30, 10], ['lunges', 'TIME', 30, 10], ['side-plank-left', 'TIME', 20, 10], ['side-plank-right', 'TIME', 20, 0]
  ]},
  { slug: 'morning-quick-core', title: '7 Min Abs', subtitle: 'Just 7 min a day for visible abs! Get started with short and easy abs workouts. No excuses!', focusSlug: 'abs', categorySlug: 'quick-7min', difficulty: 1, featured: 0, sortOrder: 23, exercises: [
    ['cat-cow-stretch', 'TIME', 30, 10], ['dead-bug', 'REPS', 12, 15], ['heel-touches', 'REPS', 18, 15], ['glute-bridge', 'REPS', 14, 15], ['plank-hold', 'TIME', 30, 0]
  ]},

  // --- DISCOVER: FAT BURN & HIIT ---
  { slug: 'hiit-cardio-blast', title: '7 Min HIIT Fat Burning', subtitle: 'High intensity interval training will get your blood pumping in just 7 min! The best way to burn fat with after burn effects.', focusSlug: 'full-body', categorySlug: 'fat-burn', difficulty: 3, featured: 1, sortOrder: 24, exercises: [
    ['jumping-jacks', 'TIME', 30, 15], ['high-knees', 'TIME', 30, 20], ['burpees-full', 'REPS', 10, 30], ['mountain-climbers', 'TIME', 35, 20], ['jump-squats', 'REPS', 12, 30], ['skater-hops', 'TIME', 35, 20], ['fast-feet-shuffle', 'TIME', 25, 20], ['full-body-cooldown', 'TIME', 40, 0]
  ]},
  { slug: 'calorie-burner-lite', title: 'Body Calorie Burner', subtitle: 'Burn fat & boost energy', focusSlug: 'full-body', categorySlug: 'fat-burn', difficulty: 2, featured: 0, sortOrder: 25, exercises: [
    ['butt-kicks', 'TIME', 30, 15], ['jumping-jacks', 'TIME', 35, 20], ['shadow-punches', 'TIME', 40, 20], ['bodyweight-squats', 'REPS', 16, 20], ['walkout-plank-jacks', 'REPS', 8, 25], ['standing-cross-crunch', 'TIME', 35, 15], ['full-body-cooldown', 'TIME', 40, 0]
  ]},

  // --- DISCOVER: NO JUMPING ---
  { slug: 'quiet-apartment-sweat', title: 'Lose Fat (No Jumping!)', subtitle: 'Low impact workout that is suitable for everyone, even people with weak knees.', focusSlug: 'full-body', categorySlug: 'no-jumping', difficulty: 1, featured: 0, sortOrder: 26, exercises: [
    ['march-in-place', 'TIME', 30, 15], ['step-jacks', 'TIME', 35, 15], ['squat-to-reach', 'TIME', 35, 20], ['standing-cross-crunch', 'TIME', 30, 15], ['incline-push-ups', 'REPS', 12, 20], ['glute-bridge', 'REPS', 16, 20], ['bear-crawl-hold', 'TIME', 25, 20], ['full-body-cooldown', 'TIME', 40, 0]
  ]},
  { slug: 'knee-friendly-legs', title: 'Leg Workout (No Jumping!)', subtitle: 'Relieve pain and strengthen weak knees', focusSlug: 'leg', categorySlug: 'no-jumping', difficulty: 1, featured: 0, sortOrder: 27, exercises: [
    ['march-in-place', 'TIME', 30, 15], ['glute-bridge', 'REPS', 16, 20], ['reverse-lunges', 'REPS', 12, 25], ['side-lying-leg-lift-left', 'REPS', 14, 15], ['side-lying-leg-lift-right', 'REPS', 14, 20], ['calf-raises', 'REPS', 20, 15], ['quad-stretch', 'TIME', 30, 0]
  ]},

  // --- DISCOVER: WARM-UP & STRETCH ---
  { slug: 'pre-workout-warmup', title: 'Stretch & Warm Up', subtitle: 'It\'s essential to warm up BEFORE workout. Only 5 simple stretches in just 3 min will get your body limber and ready.', focusSlug: 'stretch', categorySlug: 'warmup-stretch', difficulty: 1, featured: 0, sortOrder: 28, exercises: [
    ['march-in-place', 'TIME', 30, 10], ['arm-circles-cw', 'TIME', 25, 10], ['arm-circles-ccw', 'TIME', 25, 10], ['squat-to-reach', 'TIME', 30, 10], ['cat-cow-stretch', 'TIME', 35, 10], ['step-jacks', 'TIME', 30, 0]
  ]},
  { slug: 'bedtime-unwind-stretch', title: 'Back Stretching', subtitle: 'Relax your body and improve range of motion. It\'s also a good stretching routine for running and exercise.', focusSlug: 'stretch', categorySlug: 'warmup-stretch', difficulty: 1, featured: 0, sortOrder: 29, exercises: [
    ['cat-cow-stretch', 'TIME', 40, 10], ['cobra-chest-stretch', 'TIME', 35, 10], ['triceps-overhead-stretch', 'TIME', 30, 10], ['quad-stretch', 'TIME', 30, 10], ['childs-pose', 'TIME', 45, 10], ['full-body-cooldown', 'TIME', 45, 0]
  ]},
  { slug: 'ten-min-abs-workout', title: '10 Min Abs Workout', subtitle: 'Your abs are ready for a challenge! Strengthen your core and show off those muscles.', focusSlug: 'abs', categorySlug: 'picks-for-you', difficulty: 2, featured: 0, sortOrder: 16, exercises: [
    ['jumping-jacks', 'TIME', 30, 10], ['abdominal-crunches', 'REPS', 18, 15], ['reverse-crunches', 'REPS', 16, 15],
    ['plank-hold', 'TIME', 35, 15], ['bicycle-crunches', 'REPS', 20, 15], ['side-plank-left', 'TIME', 25, 10],
    ['side-plank-right', 'TIME', 25, 10], ['hollow-body-hold', 'TIME', 25, 0]
  ] },
  { slug: 'ten-min-butt-workout', title: '10 Min Butt Workout', subtitle: '7 min quick booty workout. Tighten your buttocks in less time!', focusSlug: 'butt', categorySlug: 'home-focus', difficulty: 1, featured: 0, sortOrder: 17, exercises: [
    ['march-in-place', 'TIME', 30, 10], ['glute-bridge', 'REPS', 18, 15], ['sumo-squats', 'REPS', 15, 15],
    ['single-leg-bridge-left', 'REPS', 12, 10], ['single-leg-bridge-right', 'REPS', 12, 10],
    ['side-lying-leg-lift-left', 'REPS', 14, 10], ['side-lying-leg-lift-right', 'REPS', 14, 10], ['glute-bridge', 'REPS', 16, 0]
  ] },
  { slug: 'butt-blaster-challenge', title: 'Butt Blaster Challenge', subtitle: "Join us for a fun and effective butt workout class. It's time to tone up and feel fabulous!", focusSlug: 'butt', categorySlug: 'home-focus', difficulty: 3, featured: 0, sortOrder: 18, exercises: [
    ['jumping-jacks', 'TIME', 30, 10], ['bodyweight-squats', 'REPS', 20, 15], ['glute-bridge', 'REPS', 20, 10],
    ['lunges', 'REPS', 16, 10], ['skater-hops', 'TIME', 30, 15], ['curtsy-lunges', 'REPS', 14, 10],
    ['single-leg-bridge-left', 'REPS', 14, 10], ['single-leg-bridge-right', 'REPS', 14, 10],
    ['jump-squats', 'REPS', 12, 0]
  ] },
  { slug: 'strong-arms-basics', title: '7 Min Strong Arms', subtitle: 'Get stronger arms and wider shoulders with targeted workouts. Suitable for all fitness levels.', focusSlug: 'arm', categorySlug: 'quick-7min', difficulty: 1, featured: 0, sortOrder: 19, exercises: [
    ['arm-circles-cw', 'TIME', 25, 10], ['arm-circles-ccw', 'TIME', 25, 10], ['wall-push-ups', 'REPS', 14, 15],
    ['triceps-dips', 'REPS', 12, 15], ['side-arm-raises', 'REPS', 14, 15], ['shadow-punches', 'TIME', 30, 15],
    ['triceps-floor-extensions', 'REPS', 12, 15], ['triceps-overhead-stretch', 'TIME', 30, 0]
  ] },

];

const PLANS = [
  {
    slug: 'full-body-challenge-28',
    title: 'Full Body Challenge',
    description: 'Our well-rounded fitness plan targets different muscle groups, keeping your workouts exciting.',
    totalDays: 28,
    difficulty: 2,
    coverImageUrl: '/media/plans/full-body-challenge-28.svg',
    weeklyPattern: [
      ['full-body-energizer', 'abs-beginner', 'leg-beginner', null, 'chest-beginner', 'arm-beginner', 'bedtime-unwind-stretch'],
      ['full-body-energizer', 'abs-intermediate', 'leg-intermediate', null, 'chest-intermediate', 'quiet-apartment-sweat', 'desk-posture-reset'],
      ['seven-min-classic', 'abs-intermediate', 'shoulder-back-intermediate', null, 'chest-intermediate', 'calorie-burner-lite', 'bedtime-unwind-stretch'],
      ['hiit-cardio-blast', 'abs-advanced', 'leg-advanced', null, 'chest-advanced', 'arm-advanced', 'full-body-energizer'],
    ],
  },
  {
    slug: 'lower-body-challenge-28',
    title: 'Lower Body Challenge',
    description: 'Harness the power of your butt and legs! Sculpt your lower body, transform your whole self!',
    totalDays: 28,
    difficulty: 2,
    coverImageUrl: '/media/plans/lower-body-challenge-28.svg',
    weeklyPattern: [
      ['leg-beginner', 'knee-friendly-legs', 'abs-beginner', null, 'leg-beginner', 'quiet-apartment-sweat', 'bedtime-unwind-stretch'],
      ['leg-intermediate', 'knee-friendly-legs', 'abs-intermediate', null, 'leg-intermediate', 'calorie-burner-lite', 'desk-posture-reset'],
      ['leg-intermediate', 'full-body-energizer', 'abs-intermediate', null, 'leg-advanced', 'quiet-apartment-sweat', 'bedtime-unwind-stretch'],
      ['leg-advanced', 'hiit-cardio-blast', 'abs-advanced', null, 'leg-advanced', 'seven-min-classic', 'bedtime-unwind-stretch'],
    ],
  },
];

const ACHIEVEMENTS = [
  { slug: 'first-workout', title: 'First Step', description: 'Complete your very first workout session.', metricType: 'WORKOUTS', threshold: 1, sortOrder: 1 },
  { slug: 'workouts-5', title: 'Momentum Builder', description: 'Complete 5 total workouts.', metricType: 'WORKOUTS', threshold: 5, sortOrder: 2 },
  { slug: 'workouts-15', title: 'Consistent Athlete', description: 'Complete 15 total workouts.', metricType: 'WORKOUTS', threshold: 15, sortOrder: 3 },
  { slug: 'workouts-50', title: 'Home Gym Veteran', description: 'Complete 50 total workouts.', metricType: 'WORKOUTS', threshold: 50, sortOrder: 4 },
  { slug: 'streak-3', title: '3-Day Spark', description: 'Train 3 days in a row.', metricType: 'STREAK', threshold: 3, sortOrder: 5 },
  { slug: 'streak-7', title: 'One-Week Fire', description: 'Keep a 7-day active streak.', metricType: 'STREAK', threshold: 7, sortOrder: 6 },
  { slug: 'streak-30', title: 'Unstoppable Month', description: 'Keep a 30-day active streak.', metricType: 'STREAK', threshold: 30, sortOrder: 7 },
  { slug: 'calories-500', title: '500 kcal Burned', description: 'Burn 500 cumulative kilocalories.', metricType: 'CALORIES', threshold: 500, sortOrder: 8 },
  { slug: 'calories-2500', title: '2,500 kcal Club', description: 'Burn 2,500 cumulative kilocalories.', metricType: 'CALORIES', threshold: 2500, sortOrder: 9 },
  { slug: 'minutes-60', title: 'First Hour', description: 'Log 60 total minutes of active training.', metricType: 'MINUTES', threshold: 60, sortOrder: 10 },
  { slug: 'minutes-300', title: 'Five-Hour Club', description: 'Log 300 total minutes of active training.', metricType: 'MINUTES', threshold: 300, sortOrder: 11 },
  { slug: 'plan-finisher', title: 'Challenge Finisher', description: 'Complete a full 28-day workout challenge.', metricType: 'PLAN_COMPLETE', threshold: 1, sortOrder: 12 },
];

module.exports = { FOCUS_AREAS, WORKOUT_CATEGORIES, EXERCISES, WORKOUTS, PLANS, ACHIEVEMENTS };
