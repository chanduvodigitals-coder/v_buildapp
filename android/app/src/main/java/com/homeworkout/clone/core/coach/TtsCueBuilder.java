package com.homeworkout.clone.core.coach;

import com.homeworkout.clone.core.timer.WorkoutExerciseItem;

public final class TtsCueBuilder {
    private TtsCueBuilder() {}

    public static String readyCue(WorkoutExerciseItem item) {
        if (item.getMode() == WorkoutExerciseItem.Mode.TIME) {
            return "Ready to go. Next: " + item.getName() + ", " + item.getTargetValue() + " seconds.";
        }
        return "Ready to go. Next: " + item.getName() + ", " + item.getTargetValue() + " reps.";
    }

    public static String startCue(WorkoutExerciseItem item) {
        if (item.getMode() == WorkoutExerciseItem.Mode.TIME) {
            return "Start " + item.getName() + " for " + item.getTargetValue() + " seconds.";
        }
        return "Start " + item.getTargetValue() + " " + item.getName() + ".";
    }

    public static String halfwayCue(WorkoutExerciseItem item) {
        return item.isUnilateral() ? "Halfway there. Switch sides." : "Halfway there. Keep going!";
    }

    public static String restCue(WorkoutExerciseItem nextItem, int restSec) {
        String target = nextItem.getMode() == WorkoutExerciseItem.Mode.TIME
                ? nextItem.getTargetValue() + " seconds"
                : nextItem.getTargetValue() + " reps";
        return "Take a rest for " + restSec + " seconds. Next: " + nextItem.getName() + ", " + target + ".";
    }

    public static String completionCue(double caloriesKcal) {
        return "Workout complete! Great job. You burned approximately " + Math.round(caloriesKcal) + " calories.";
    }
}
