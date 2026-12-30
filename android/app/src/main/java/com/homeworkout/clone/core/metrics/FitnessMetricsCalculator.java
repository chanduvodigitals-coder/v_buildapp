package com.homeworkout.clone.core.metrics;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.TreeSet;

public final class FitnessMetricsCalculator {

    private FitnessMetricsCalculator() {}

    public enum BmiCategory {
        UNDERWEIGHT, NORMAL, OVERWEIGHT, OBESE
    }

    public static double calculateCaloriesKcal(double metValue, double weightKg, int durationSec) {
        if (metValue <= 0 || weightKg <= 0 || durationSec <= 0) return 0.0;
        return round2(metValue * weightKg * (durationSec / 3600.0));
    }

    public static double calculateBmi(double weightKg, double heightCm) {
        double heightM = heightCm / 100.0;
        if (heightM <= 0 || weightKg <= 0) return 0.0;
        return round2(weightKg / (heightM * heightM));
    }

    public static BmiCategory classifyBmi(double bmi) {
        if (bmi < 18.5) return BmiCategory.UNDERWEIGHT;
        if (bmi < 25.0) return BmiCategory.NORMAL;
        if (bmi < 30.0) return BmiCategory.OVERWEIGHT;
        return BmiCategory.OBESE;
    }

    public static double kgToLb(double kg) { return round1(kg * 2.20462262); }
    public static double lbToKg(double lb) { return round2(lb / 2.20462262); }
    public static double cmToInches(double cm) { return round1(cm / 2.54); }
    public static double inchesToCm(double inches) { return round2(inches * 2.54); }

    public static int[] computeStreaks(List<LocalDate> activeDates, LocalDate today) {
        if (activeDates == null || activeDates.isEmpty()) return new int[]{0, 0};
        TreeSet<LocalDate> sorted = new TreeSet<>(activeDates);
        LocalDate[] arr = sorted.toArray(new LocalDate[0]);

        int best = 1;
        int run = 1;
        for (int i = 1; i < arr.length; i++) {
            long diff = ChronoUnit.DAYS.between(arr[i - 1], arr[i]);
            if (diff == 1) {
                run++;
                if (run > best) best = run;
            } else if (diff > 1) {
                run = 1;
            }
        }

        int current = 0;
        long gapToToday = ChronoUnit.DAYS.between(arr[arr.length - 1], today);
        if (gapToToday <= 1) {
            current = 1;
            for (int i = arr.length - 1; i > 0; i--) {
                if (ChronoUnit.DAYS.between(arr[i - 1], arr[i]) == 1) {
                    current++;
                } else {
                    break;
                }
            }
        }
        return new int[]{current, best};
    }

    public static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
