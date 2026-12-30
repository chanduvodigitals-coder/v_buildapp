package com.homeworkout.clone.core.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class ReminderReceiver extends BroadcastReceiver {
    public static final String PREFS = "smart_alert_state";

    @Override
    public void onReceive(Context context, Intent intent) {
        String id = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_ID);
        String label = intent.getStringExtra(ReminderScheduler.EXTRA_LABEL);
        String body = intent.getStringExtra(ReminderScheduler.EXTRA_BODY);
        String slot = intent.getStringExtra(ReminderScheduler.EXTRA_SLOT);
        String time = intent.getStringExtra(ReminderScheduler.EXTRA_TIME);
        int daysMask = intent.getIntExtra(ReminderScheduler.EXTRA_DAYS_MASK, 127);
        boolean oneShot = intent.getBooleanExtra(ReminderScheduler.EXTRA_ONE_SHOT, false);

        if (id == null) return;

        // Expiry warning / expiry one-shot notifications always show
        if (oneShot) {
            NotificationHelper.showCustomAlert(
                    context,
                    id,
                    label == null ? "V/BUILD Alert" : label,
                    body == null ? "Open the app to check your plan status." : body,
                    NotificationHelper.CHANNEL_ALERTS
            );
            return;
        }

        // Smart missed-slot check for MORNING / AFTERNOON / EVENING workout reminders
        SharedPreferences sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(new Date());
        boolean isPro = sp.getBoolean("is_pro", false);
        String accessState = sp.getString("access_state", "TRIAL");
        String userName = sp.getString("user_name", "Athlete");
        float morningKcal = sp.getFloat("morning_kcal_" + today, 0f);
        String doneSlots = sp.getString("done_slots_" + today, "");
        int sentToday = sp.getInt("alerts_sent_" + today, 0);

        if ("EXPIRED".equals(accessState)) {
            // Do not spam workout reminders after trial/PRO expired
            return;
        }

        if (slot != null && doneSlots.contains(slot)) {
            // User already completed a workout in this time slot today -> skip!
            if (time != null) ReminderScheduler.scheduleSlot(context, id, slot, label, time, daysMask);
            return;
        }

        if (!isPro && sentToday >= 1) {
            // Free Day 1 user gets max 1 alert/day
            if (time != null) ReminderScheduler.scheduleSlot(context, id, slot, label, time, daysMask);
            return;
        }

        sp.edit().putInt("alerts_sent_" + today, sentToday + 1).apply();

        String title = label != null ? label : "Workout Reminder";
        String msg;
        if ("EVENING".equals(slot) && morningKcal > 0f) {
            msg = "Good evening " + userName + "! You burned " + Math.round(morningKcal) +
                    " kcal this morning — ready for your evening workout?";
        } else if ("AFTERNOON".equals(slot)) {
            msg = "Hi " + userName + "! Time for a quick afternoon energy boost.";
        } else if ("MORNING".equals(slot)) {
            msg = "Good morning " + userName + "! Start strong with your scheduled workout.";
        } else {
            msg = "A quick session keeps your streak alive, " + userName + "!";
        }

        NotificationHelper.showCustomAlert(context, id, title, msg, NotificationHelper.CHANNEL_ALERTS);
        if (time != null) {
            ReminderScheduler.scheduleSlot(context, id, slot, label, time, daysMask);
        }
    }
}
