package com.homeworkout.clone.core.timer;

public final class WorkoutSnapshot {
    private final WorkoutState state;
    private final WorkoutState resumeState;
    private final int currentIndex;
    private final int totalExercises;
    private final long remainingMillis;
    private final long phaseTotalMillis;
    private final long elapsedWorkoutMillis;
    private final double estimatedCaloriesKcal;
    private final WorkoutExerciseItem currentItem;
    private final WorkoutExerciseItem nextItem;
    private final int completedExercises;
    private final int skippedExercises;
    private final String quitReason;

    public WorkoutSnapshot(
            WorkoutState state,
            WorkoutState resumeState,
            int currentIndex,
            int totalExercises,
            long remainingMillis,
            long phaseTotalMillis,
            long elapsedWorkoutMillis,
            double estimatedCaloriesKcal,
            WorkoutExerciseItem currentItem,
            WorkoutExerciseItem nextItem,
            int completedExercises,
            int skippedExercises,
            String quitReason
    ) {
        this.state = state;
        this.resumeState = resumeState;
        this.currentIndex = currentIndex;
        this.totalExercises = totalExercises;
        this.remainingMillis = Math.max(0L, remainingMillis);
        this.phaseTotalMillis = Math.max(1L, phaseTotalMillis);
        this.elapsedWorkoutMillis = Math.max(0L, elapsedWorkoutMillis);
        this.estimatedCaloriesKcal = Math.max(0.0, estimatedCaloriesKcal);
        this.currentItem = currentItem;
        this.nextItem = nextItem;
        this.completedExercises = completedExercises;
        this.skippedExercises = skippedExercises;
        this.quitReason = quitReason;
    }

    public WorkoutState getState() { return state; }
    public WorkoutState getResumeState() { return resumeState; }
    public int getCurrentIndex() { return currentIndex; }
    public int getTotalExercises() { return totalExercises; }
    public long getRemainingMillis() { return remainingMillis; }
    public int getRemainingSecondsCeil() { return (int) Math.ceil(remainingMillis / 1000.0); }
    public long getPhaseTotalMillis() { return phaseTotalMillis; }
    public float getPhaseProgress() {
        return Math.max(0f, Math.min(1f, 1f - ((float) remainingMillis / (float) phaseTotalMillis)));
    }
    public long getElapsedWorkoutMillis() { return elapsedWorkoutMillis; }
    public double getEstimatedCaloriesKcal() { return estimatedCaloriesKcal; }
    public WorkoutExerciseItem getCurrentItem() { return currentItem; }
    public WorkoutExerciseItem getNextItem() { return nextItem; }
    public int getCompletedExercises() { return completedExercises; }
    public int getSkippedExercises() { return skippedExercises; }
    public String getQuitReason() { return quitReason; }
}
