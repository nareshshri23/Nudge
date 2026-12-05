package com.example.nudge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public class ReminderBootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        PendingResult result = goAsync();
        ReminderScheduler.rescheduleAll(
                context.getApplicationContext(),
                result::finish);
    }
}
