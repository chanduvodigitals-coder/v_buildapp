package com.homeworkout.clone.core.alarm;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/**
 * Schedules daily smart workout slot reminders (MORNING/AFTERNOON/EVENING)
 * AND exact one-shot 20-minute trial/PRO expiry warning alerts.
 */
public final class ReminderScheduler {

    public static final String EXTRA_REMINDER_ID = "extra_reminder_id";
    public static final String EXTRA_LABEL = "extra_label";
    public static final String EXTRA_TIME = "extra_time_hhmm";
    public static final String EXTRA_DAYS_MASK = "extra_days_mask";
    public static final String EXTRA_BODY = "extra_body";
    public static final String EXTRA_SLOT = "extra_slot";
    public static final String EXTRA_ONE_SHOT = "extra_one_shot";

    private ReminderScheduler() {}

    public static void schedule(Context context, String reminderId, String label, String timeHhmm, int daysMask) {
        scheduleSlot(context, reminderId, null, label, timeHhmm, daysMask);
    }

    public static void scheduleSlot(
            Context context,
            String reminderId,
            String slotName,
            String label,
            String timeHhmm,
            int daysMask
    ) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null || timeHhmm == null || !timeHhmm.contains(":")) return;

        String[] parts = timeHhmm.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar cal = nextTriggerTime(hour, minute, daysMask);
        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_REMINDER_ID, reminderId);
        intent.putExtra(EXTRA_LABEL, label);
        intent.putExtra(EXTRA_TIME, timeHhmm);
        intent.putExtra(EXTRA_DAYS_MASK, daysMask);
        intent.putExtra(EXTRA_ONE_SHOT, false);
        if (slotName != null) intent.putExtra(EXTRA_SLOT, slotName);

        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                reminderId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        setExactSafe(am, cal.getTimeInMillis(), pi);
    }

    public static void scheduleOneShot(Context context, String id, String title, String body, long triggerAtMs) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null || triggerAtMs <= System.currentTimeMillis() + 1000L) return;

        Intent intent = new Intent(context, ReminderReceiver.class);
        intent.putExtra(EXTRA_REMINDER_ID, id);
        intent.putExtra(EXTRA_LABEL, title);
        intent.putExtra(EXTRA_BODY, body);
        intent.putExtra(EXTRA_ONE_SHOT, true);

        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        setExactSafe(am, triggerAtMs, pi);
    }

    private static void setExactSafe(AlarmManager am, long triggerMs, PendingIntent pi) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi);
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi);
            }
        } catch (SecurityException e) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerMs, pi);
        }
    }

    public static void cancel(Context context, String reminderId) {
        AlarmManager am = (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent intent = new Intent(context, ReminderReceiver.class);
        PendingIntent pi = PendingIntent.getBroadcast(
                context,
                reminderId.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        am.cancel(pi);
    }

    static Calendar nextTriggerTime(int hour, int minute, int daysMask) {
        Calendar now = Calendar.getInstance();
        Calendar target = Calendar.getInstance();
        target.set(Calendar.HOUR_OF_DAY, hour);
        target.set(Calendar.MINUTE, minute);
        target.set(Calendar.SECOND, 0);
        target.set(Calendar.MILLISECOND, 0);

        for (int offset = 0; offset < 8; offset++) {
            Calendar candidate = (Calendar) target.clone();
            candidate.add(Calendar.DAY_OF_YEAR, offset);
            int bitIndex = (candidate.get(Calendar.DAY_OF_WEEK) + 5) % 7;
            boolean dayActive = (daysMask & (1 << bitIndex)) != 0;
            if (dayActive && candidate.after(now)) {
                return candidate;
            }
        }
        target.add(Calendar.DAY_OF_YEAR, 1);
        return target;
    }
}
