package com.homeworkout.clone.core;

import com.homeworkout.clone.core.metrics.FitnessMetricsCalculator;
import com.homeworkout.clone.core.sync.ConflictResolver;
import com.homeworkout.clone.core.timer.WorkoutExerciseItem;
import com.homeworkout.clone.core.timer.WorkoutPlayerEngine;
import com.homeworkout.clone.core.timer.WorkoutState;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoreEnginesTest {

    @Test
    void workoutEngineWalksFullStateMachine() {
        AtomicLong fakeClock = new AtomicLong(0L);
        List<WorkoutExerciseItem> items = List.of(
                new WorkoutExerciseItem(1, "jacks", "Jumping Jacks", WorkoutExerciseItem.Mode.TIME, 20, 15, 8.0, 1.0, "Cardio", "", false),
                new WorkoutExerciseItem(2, "pushups", "Push-Ups", WorkoutExerciseItem.Mode.REPS, 10, 0, 6.0, 3.0, "Chest", "", false)
        );
        WorkoutPlayerEngine engine = new WorkoutPlayerEngine(items, 70.0, 5, 25, fakeClock::get);

        engine.start();
        assertEquals(WorkoutState.READY_COUNTDOWN, engine.getSnapshot().getState());

        // Advance past 5s ready countdown
        fakeClock.addAndGet(5000);
        engine.tick();
        assertEquals(WorkoutState.ACTIVE_TIMED, engine.getSnapshot().getState());

        // Pause and verify clock doesn't advance timer
        engine.pause();
        assertEquals(WorkoutState.PAUSED, engine.getSnapshot().getState());
        fakeClock.addAndGet(5000);
        engine.tick();
        assertEquals(20, engine.getSnapshot().getRemainingSecondsCeil());

        // Resume and finish timed exercise -> enters REST
        engine.resume();
        fakeClock.addAndGet(20_000);
        engine.tick();
        assertEquals(WorkoutState.REST, engine.getSnapshot().getState());

        // +20s rest button
        engine.addRestSeconds(20);
        assertEquals(35, engine.getSnapshot().getRemainingSecondsCeil());

        // Skip rest -> ready countdown for exercise 2
        engine.skipRest();
        assertEquals(WorkoutState.READY_COUNTDOWN, engine.getSnapshot().getState());
        assertEquals(1, engine.getSnapshot().getCurrentIndex());

        // Enter rep exercise and complete
        fakeClock.addAndGet(5000);
        engine.tick();
        assertEquals(WorkoutState.ACTIVE_REPS, engine.getSnapshot().getState());
        engine.completeCurrent();

        assertEquals(WorkoutState.COMPLETED, engine.getSnapshot().getState());
        assertEquals(2, engine.getRecordedResults().size());
        assertTrue(engine.getSnapshot().getEstimatedCaloriesKcal() > 0.0);
    }

    @Test
    void metricsAndConflictResolverWorkAccurately() {
        double bmi = FitnessMetricsCalculator.calculateBmi(70, 175);
        assertEquals(22.86, bmi);
        assertEquals(FitnessMetricsCalculator.BmiCategory.NORMAL, FitnessMetricsCalculator.classifyBmi(bmi));

        int[] streaks = FitnessMetricsCalculator.computeStreaks(
                List.of(LocalDate.of(2026, 12, 21), LocalDate.of(2026, 12, 22), LocalDate.of(2026, 12, 24)),
                LocalDate.of(2026, 12, 24)
        );
        assertEquals(1, streaks[0]);
        assertEquals(2, streaks[1]);

        assertEquals(ConflictResolver.Winner.LOCAL, ConflictResolver.resolveLastWriteWins(200, 100));
        assertEquals(ConflictResolver.Winner.REMOTE, ConflictResolver.resolveLastWriteWins(100, 100));
    }
}
