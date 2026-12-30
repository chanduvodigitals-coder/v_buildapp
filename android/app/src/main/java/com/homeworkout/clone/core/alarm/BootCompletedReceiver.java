package com.homeworkout.clone.core.alarm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

import com.homeworkout.clone.sync.ReminderRescheduleHelper;

public class BootCompletedReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            ReminderRescheduleHelper.enqueueReschedule(context);
        }
    }
}
