package com.homeworkout.clone.core.alarm;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import androidx.core.app.NotificationCompat;

import com.homeworkout.clone.MainActivity;
import com.homeworkout.clone.R;

public final class NotificationHelper {
    public static final String CHANNEL_REMINDERS = "workout_reminders";
    public static final String CHANNEL_ALERTS = "vone_smart_alerts";

    private NotificationHelper() {}

    public static void ensureChannels(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm == null) return;
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_REMINDERS,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_HIGH
            );
            ch.setDescription(context.getString(R.string.reminder_channel_desc));
            nm.createNotificationChannel(ch);

            NotificationChannel chAlerts = new NotificationChannel(
                    CHANNEL_ALERTS,
                    "Smart Workout & Trial Alerts",
                    NotificationManager.IMPORTANCE_HIGH
            );
            chAlerts.setDescription("Missed-slot reminders, walking pace alerts, and 20-minute trial/PRO warnings");
            nm.createNotificationChannel(chAlerts);
        }
    }

    public static void showReminder(Context context, String reminderId, String label) {
        showCustomAlert(
                context,
                reminderId,
                label == null ? "Time to Train!" : label,
                "A quick bodyweight session keeps your streak alive.",
                CHANNEL_REMINDERS
        );
    }

    public static void showCustomAlert(Context context, String id, String title, String body, String channelId) {
        ensureChannels(context);
        NotificationManager nm = (NotificationManager) context.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent launchIntent = new Intent(context, MainActivity.class);
        launchIntent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                context,
                id.hashCode(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setContentIntent(pi)
                .setAutoCancel(true);

        nm.notify(id.hashCode(), builder.build());
    }
}
