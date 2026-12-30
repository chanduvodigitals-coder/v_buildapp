package com.homeworkout.clone.core.timer;

public final class ExerciseExecutionRecord {
    private final int exerciseId;
    private final int orderIndex;
    private final WorkoutExerciseItem.Mode mode;
    private final int targetValue;
    private final int actualValue;
    private final int actualDurationSec;
    private final double caloriesKcal;
    private final boolean skipped;

    public ExerciseExecutionRecord(
            int exerciseId,
            int orderIndex,
            WorkoutExerciseItem.Mode mode,
            int targetValue,
            int actualValue,
            int actualDurationSec,
            double caloriesKcal,
            boolean skipped
    ) {
        this.exerciseId = exerciseId;
        this.orderIndex = orderIndex;
        this.mode = mode;
        this.targetValue = targetValue;
        this.actualValue = actualValue;
        this.actualDurationSec = actualDurationSec;
        this.caloriesKcal = caloriesKcal;
        this.skipped = skipped;
    }

    public int getExerciseId() { return exerciseId; }
    public int getOrderIndex() { return orderIndex; }
    public WorkoutExerciseItem.Mode getMode() { return mode; }
    public int getTargetValue() { return targetValue; }
    public int getActualValue() { return actualValue; }
    public int getActualDurationSec() { return actualDurationSec; }
    public double getCaloriesKcal() { return caloriesKcal; }
    public boolean isSkipped() { return skipped; }
}
