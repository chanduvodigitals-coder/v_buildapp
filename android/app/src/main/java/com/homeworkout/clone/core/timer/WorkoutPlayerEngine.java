package com.homeworkout.clone.core.timer;

import com.homeworkout.clone.core.metrics.FitnessMetricsCalculator;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.LongSupplier;

/**
 * Pure Java deterministic state machine for the active workout player.
 * Uses an injectable monotonic clock (milliseconds) to prevent drift and enable instant unit tests.
 */
public final class WorkoutPlayerEngine {

    public interface CueListener {
        void onStateChanged(WorkoutSnapshot snapshot);
        void onCountdownTick(int secondsLeft);
        void onHalfwayCue(WorkoutExerciseItem item);
        void onExerciseStarted(WorkoutExerciseItem item);
        void onRestStarted(WorkoutExerciseItem nextItem, int restSec);
        void onWorkoutCompleted(List<ExerciseExecutionRecord> records, long totalDurationSec, double totalCalories);
    }

    private final List<WorkoutExerciseItem> items;
    private final double userWeightKg;
    private final int readyCountdownSec;
    private int defaultRestSec;
    private final LongSupplier clockMs;
    private CueListener listener;

    private WorkoutState state = WorkoutState.IDLE;
    private WorkoutState resumeState = WorkoutState.IDLE;
    private int currentIndex = 0;
    private long lastTickMs = 0L;
    private long phaseRemainingMs = 0L;
    private long phaseTotalMs = 1L;
    private long elapsedWorkoutMs = 0L;
    private long currentExerciseActiveMs = 0L;
    private int lastAnnouncedSecond = -1;
    private boolean halfwayCueFired = false;
    private double accumulatedCalories = 0.0;
    private int completedCount = 0;
    private int skippedCount = 0;
    private String quitReason = null;

    private final List<ExerciseExecutionRecord> records = new ArrayList<>();

    public WorkoutPlayerEngine(
            List<WorkoutExerciseItem> items,
            double userWeightKg,
            int readyCountdownSec,
            int defaultRestSec,
            LongSupplier clockMs
    ) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("Workout must contain at least one exercise");
        }
        this.items = new ArrayList<>(items);
        this.userWeightKg = userWeightKg > 0 ? userWeightKg : 70.0;
        this.readyCountdownSec = Math.max(3, readyCountdownSec);
        this.defaultRestSec = Math.max(0, defaultRestSec);
        this.clockMs = clockMs;
    }

    public void setCueListener(CueListener listener) {
        this.listener = listener;
    }

    public void start() {
        if (state != WorkoutState.IDLE) return;
        currentIndex = 0;
        records.clear();
        completedCount = 0;
        skippedCount = 0;
        accumulatedCalories = 0.0;
        elapsedWorkoutMs = 0L;
        quitReason = null;
        lastTickMs = clockMs.getAsLong();
        enterReadyCountdown();
    }

    public void tick() {
        long now = clockMs.getAsLong();
        long delta = Math.max(0L, now - lastTickMs);
        lastTickMs = now;

        if (state == WorkoutState.IDLE || state == WorkoutState.PAUSED
                || state == WorkoutState.COMPLETED || state == WorkoutState.ABORTED) {
            return;
        }

        elapsedWorkoutMs += delta;

        if (state == WorkoutState.ACTIVE_REPS) {
            currentExerciseActiveMs += delta;
            notifySnapshot();
            return;
        }

        if (state == WorkoutState.ACTIVE_TIMED) {
            currentExerciseActiveMs += delta;
        }

        phaseRemainingMs = Math.max(0L, phaseRemainingMs - delta);
        int secsLeft = (int) Math.ceil(phaseRemainingMs / 1000.0);

        if (secsLeft <= 3 && secsLeft >= 1 && secsLeft != lastAnnouncedSecond) {
            lastAnnouncedSecond = secsLeft;
            if (listener != null) listener.onCountdownTick(secsLeft);
        }

        if (state == WorkoutState.ACTIVE_TIMED && !halfwayCueFired
                && phaseTotalMs >= 20_000L && phaseRemainingMs <= phaseTotalMs / 2L) {
            halfwayCueFired = true;
            if (listener != null) listener.onHalfwayCue(currentItem());
        }

        if (phaseRemainingMs == 0L) {
            switch (state) {
                case READY_COUNTDOWN:
                    enterCurrentExercise();
                    return;
                case ACTIVE_TIMED:
                    finishCurrentExercise(false);
                    return;
                case REST:
                    currentIndex += 1;
                    enterReadyCountdown();
                    return;
                default:
                    break;
            }
        }
        notifySnapshot();
    }

    public void pause() {
        if (state == WorkoutState.READY_COUNTDOWN || state == WorkoutState.ACTIVE_TIMED
                || state == WorkoutState.ACTIVE_REPS || state == WorkoutState.REST) {
            tick();
            resumeState = state;
            state = WorkoutState.PAUSED;
            notifySnapshot();
        }
    }

    public void resume() {
        if (state != WorkoutState.PAUSED) return;
        lastTickMs = clockMs.getAsLong();
        state = resumeState;
        notifySnapshot();
    }

    public void completeCurrent() {
        if (state == WorkoutState.ACTIVE_REPS || state == WorkoutState.ACTIVE_TIMED
                || state == WorkoutState.READY_COUNTDOWN) {
            finishCurrentExercise(false);
        } else if (state == WorkoutState.PAUSED && (resumeState == WorkoutState.ACTIVE_REPS
                || resumeState == WorkoutState.ACTIVE_TIMED)) {
            state = resumeState;
            finishCurrentExercise(false);
        }
    }

    public void skipCurrent() {
        if (state == WorkoutState.REST) {
            skipRest();
            return;
        }
        if (state == WorkoutState.READY_COUNTDOWN || state == WorkoutState.ACTIVE_TIMED
                || state == WorkoutState.ACTIVE_REPS || state == WorkoutState.PAUSED) {
            finishCurrentExercise(true);
        }
    }

    public void previousExercise() {
        if (state == WorkoutState.IDLE || state == WorkoutState.COMPLETED || state == WorkoutState.ABORTED) {
            return;
        }
        boolean wasRest = (state == WorkoutState.REST || (state == WorkoutState.PAUSED && resumeState == WorkoutState.REST));
        if (wasRest) {
            // Reopen the exercise just completed instead of jumping two exercises back
            rewindLastRecordIfMatching(currentIndex);
            enterCurrentExercise();
            return;
        }
        if (currentIndex > 0) {
            currentIndex -= 1;
            rewindLastRecordIfMatching(currentIndex);
            enterCurrentExercise();
        } else {
            enterCurrentExercise();
        }
    }

    private void rewindLastRecordIfMatching(int targetOrderIndex) {
        if (!records.isEmpty() && records.get(records.size() - 1).getOrderIndex() == targetOrderIndex) {
            ExerciseExecutionRecord removed = records.remove(records.size() - 1);
            accumulatedCalories = Math.max(0.0, accumulatedCalories - removed.getCaloriesKcal());
            if (removed.isSkipped()) skippedCount = Math.max(0, skippedCount - 1);
            else completedCount = Math.max(0, completedCount - 1);
        }
    }

    public void restartCurrent() {
        if (state == WorkoutState.IDLE || state == WorkoutState.COMPLETED || state == WorkoutState.ABORTED) {
            return;
        }
        enterReadyCountdown();
    }

    public void addRestSeconds(int extraSeconds) {
        if (extraSeconds <= 0) return;
        if (state == WorkoutState.REST || (state == WorkoutState.PAUSED && resumeState == WorkoutState.REST)) {
            long extraMs = extraSeconds * 1000L;
            phaseRemainingMs += extraMs;
            phaseTotalMs += extraMs;
            lastAnnouncedSecond = -1;
            notifySnapshot();
        }
    }

    public void setDefaultRestSec(int restSeconds) {
        this.defaultRestSec = Math.max(5, Math.min(180, restSeconds));
        if (state == WorkoutState.REST || (state == WorkoutState.PAUSED && resumeState == WorkoutState.REST)) {
            long newMs = this.defaultRestSec * 1000L;
            phaseTotalMs = newMs;
            phaseRemainingMs = newMs;
            lastAnnouncedSecond = -1;
            notifySnapshot();
        }
    }

    public void updateCurrentTarget(WorkoutExerciseItem.Mode newMode, int newTargetValue) {
        if (currentIndex < 0 || currentIndex >= items.size()) return;
        WorkoutExerciseItem old = items.get(currentIndex);
        int clamped = Math.max(5, Math.min(300, newTargetValue));
        WorkoutExerciseItem updated = new WorkoutExerciseItem(
                old.getExerciseId(),
                old.getSlug(),
                old.getName(),
                newMode,
                clamped,
                old.getRestAfterSec(),
                old.getMetValue(),
                old.getSecPerRep(),
                old.getPrimaryMuscle(),
                old.getAnimationUrl(),
                old.isUnilateral()
        );
        items.set(currentIndex, updated);
        if (newMode == WorkoutExerciseItem.Mode.TIME) {
            state = WorkoutState.ACTIVE_TIMED;
            phaseTotalMs = clamped * 1000L;
            phaseRemainingMs = phaseTotalMs;
        } else {
            state = WorkoutState.ACTIVE_REPS;
            phaseTotalMs = 1L;
            phaseRemainingMs = 0L;
        }
        lastTickMs = clockMs.getAsLong();
        notifySnapshot();
    }

    public void skipRest() {
        if (state == WorkoutState.REST || (state == WorkoutState.PAUSED && resumeState == WorkoutState.REST)) {
            currentIndex += 1;
            enterReadyCountdown();
        }
    }

    public void skipReadyCountdown() {
        if (state == WorkoutState.READY_COUNTDOWN
                || (state == WorkoutState.PAUSED && resumeState == WorkoutState.READY_COUNTDOWN)) {
            enterCurrentExercise();
        }
    }

    public void startAtIndex(int index) {
        if (index <= 0) {
            start();
            return;
        }
        if (state != WorkoutState.IDLE) return;
        currentIndex = Math.min(index, items.size() - 1);
        records.clear();
        completedCount = currentIndex;
        skippedCount = 0;
        accumulatedCalories = 0.0;
        elapsedWorkoutMs = 0L;
        quitReason = null;
        lastTickMs = clockMs.getAsLong();
        enterReadyCountdown();
    }

    public void replaceCurrentExercise(WorkoutExerciseItem replacement) {
        if (replacement == null || currentIndex >= items.size()) return;
        items.set(currentIndex, replacement);
        if (state == WorkoutState.ACTIVE_TIMED || state == WorkoutState.ACTIVE_REPS
                || state == WorkoutState.READY_COUNTDOWN) {
            enterReadyCountdown();
        } else {
            notifySnapshot();
        }
    }

    public void quit(String reason) {
        this.quitReason = reason;
        this.state = WorkoutState.ABORTED;
        notifySnapshot();
    }

    public WorkoutSnapshot getSnapshot() {
        WorkoutExerciseItem cur = currentItem();
        WorkoutExerciseItem next = (currentIndex + 1 < items.size()) ? items.get(currentIndex + 1) : null;
        return new WorkoutSnapshot(
                state,
                resumeState,
                currentIndex,
                items.size(),
                phaseRemainingMs,
                phaseTotalMs,
                elapsedWorkoutMs,
                FitnessMetricsCalculator.round2(accumulatedCalories),
                cur,
                next,
                completedCount,
                skippedCount,
                quitReason
        );
    }

    public List<ExerciseExecutionRecord> getRecordedResults() {
        return Collections.unmodifiableList(records);
    }

    private WorkoutExerciseItem currentItem() {
        return (currentIndex >= 0 && currentIndex < items.size()) ? items.get(currentIndex) : items.get(items.size() - 1);
    }

    private void enterReadyCountdown() {
        lastTickMs = clockMs.getAsLong();
        currentExerciseActiveMs = 0L;
        halfwayCueFired = false;
        lastAnnouncedSecond = -1;
        state = WorkoutState.READY_COUNTDOWN;
        phaseTotalMs = readyCountdownSec * 1000L;
        phaseRemainingMs = phaseTotalMs;
        notifySnapshot();
    }

    private void enterCurrentExercise() {
        WorkoutExerciseItem item = currentItem();
        lastTickMs = clockMs.getAsLong();
        currentExerciseActiveMs = 0L;
        halfwayCueFired = false;
        lastAnnouncedSecond = -1;
        if (item.getMode() == WorkoutExerciseItem.Mode.TIME) {
            state = WorkoutState.ACTIVE_TIMED;
            phaseTotalMs = item.getTargetValue() * 1000L;
            phaseRemainingMs = phaseTotalMs;
        } else {
            state = WorkoutState.ACTIVE_REPS;
            phaseTotalMs = 1L;
            phaseRemainingMs = 0L;
        }
        if (listener != null) listener.onExerciseStarted(item);
        notifySnapshot();
    }

    private void finishCurrentExercise(boolean skipped) {
        WorkoutExerciseItem item = currentItem();
        int activeSec = item.getMode() == WorkoutExerciseItem.Mode.TIME
                ? (skipped ? (int) (currentExerciseActiveMs / 1000L) : item.getTargetValue())
                : Math.max((int) (currentExerciseActiveMs / 1000L), (int) Math.round(item.getTargetValue() * item.getSecPerRep()));
        double kcal = skipped ? 0.0 : FitnessMetricsCalculator.calculateCaloriesKcal(item.getMetValue(), userWeightKg, activeSec);

        records.add(new ExerciseExecutionRecord(
                item.getExerciseId(),
                currentIndex,
                item.getMode(),
                item.getTargetValue(),
                skipped ? 0 : item.getTargetValue(),
                skipped ? 0 : activeSec,
                kcal,
                skipped
        ));
        accumulatedCalories += kcal;
        if (skipped) skippedCount += 1;
        else completedCount += 1;

        if (currentIndex + 1 >= items.size()) {
            state = WorkoutState.COMPLETED;
            phaseRemainingMs = 0L;
            if (listener != null) {
                listener.onWorkoutCompleted(
                        getRecordedResults(),
                        Math.max(1L, elapsedWorkoutMs / 1000L),
                        FitnessMetricsCalculator.round2(accumulatedCalories)
                );
            }
            notifySnapshot();
            return;
        }

        int restSec = item.getRestAfterSec() > 0 ? item.getRestAfterSec() : defaultRestSec;
        if (restSec <= 0) {
            currentIndex += 1;
            enterReadyCountdown();
            return;
        }

        state = WorkoutState.REST;
        lastTickMs = clockMs.getAsLong();
        lastAnnouncedSecond = -1;
        phaseTotalMs = restSec * 1000L;
        phaseRemainingMs = phaseTotalMs;
        if (listener != null) listener.onRestStarted(items.get(currentIndex + 1), restSec);
        notifySnapshot();
    }

    private void notifySnapshot() {
        if (listener != null) listener.onStateChanged(getSnapshot());
    }
}
