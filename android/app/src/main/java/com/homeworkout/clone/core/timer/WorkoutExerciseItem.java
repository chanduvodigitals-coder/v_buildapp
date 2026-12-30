package com.homeworkout.clone.core.timer;

import java.util.Objects;

public final class WorkoutExerciseItem {
    public enum Mode { TIME, REPS }

    private final int exerciseId;
    private final String slug;
    private final String name;
    private final Mode mode;
    private final int targetValue;
    private final int restAfterSec;
    private final double metValue;
    private final double secPerRep;
    private final String primaryMuscle;
    private final String animationUrl;
    private final boolean unilateral;

    public WorkoutExerciseItem(
            int exerciseId,
            String slug,
            String name,
            Mode mode,
            int targetValue,
            int restAfterSec,
            double metValue,
            double secPerRep,
            String primaryMuscle,
            String animationUrl,
            boolean unilateral
    ) {
        this.exerciseId = exerciseId;
        this.slug = Objects.requireNonNull(slug);
        this.name = Objects.requireNonNull(name);
        this.mode = Objects.requireNonNull(mode);
        this.targetValue = Math.max(1, targetValue);
        this.restAfterSec = Math.max(0, restAfterSec);
        this.metValue = Math.max(1.0, metValue);
        this.secPerRep = Math.max(0.5, secPerRep);
        this.primaryMuscle = primaryMuscle == null ? "" : primaryMuscle;
        this.animationUrl = animationUrl == null ? "" : animationUrl;
        this.unilateral = unilateral;
    }

    public int getExerciseId() { return exerciseId; }
    public String getSlug() { return slug; }
    public String getName() { return name; }
    public Mode getMode() { return mode; }
    public int getTargetValue() { return targetValue; }
    public int getRestAfterSec() { return restAfterSec; }
    public double getMetValue() { return metValue; }
    public double getSecPerRep() { return secPerRep; }
    public String getPrimaryMuscle() { return primaryMuscle; }
    public String getAnimationUrl() { return animationUrl; }
    public boolean isUnilateral() { return unilateral; }
}
