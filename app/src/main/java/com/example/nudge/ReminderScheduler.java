package com.example.nudge;

import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.util.Log;

import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.ReminderEntity;

import java.util.Calendar;
import java.util.List;

final class ReminderScheduler {
    static final String CHANNEL_ID = "scheduled_reminders";
    private static final String TAG = "ReminderScheduler";
    private static final int REQUEST_BASE = 4100;

    private ReminderScheduler() {
    }

    static void createNotificationChannel(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            android.app.NotificationChannel channel = new android.app.NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    android.app.NotificationManager.IMPORTANCE_HIGH);
            channel.setDescription(context.getString(R.string.reminder_channel_description));
            android.app.NotificationManager manager =
                    context.getSystemService(android.app.NotificationManager.class);
            manager.createNotificationChannel(channel);
        }
    }

    static void schedule(Context context, ReminderEntity reminder) {
        if (reminder.triggerAtMillis <= System.currentTimeMillis()
                && ReminderEntity.ONCE.equals(reminder.repeatType)) {
            Log.w(TAG, "Skipped reminder with a past trigger time: " + reminder.id);
            return;
        }

        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = reminderPendingIntent(context, reminder.id);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && !alarmManager.canScheduleExactAlarms()) {
            Log.w(TAG, "Exact alarm access is not enabled; scheduling an inexact reminder.");
            alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    reminder.triggerAtMillis,
                    pendingIntent);
        } else {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        reminder.triggerAtMillis,
                        pendingIntent);
            } catch (SecurityException exception) {
                Log.e(TAG, "Exact alarm access changed while scheduling; using inexact alarm.",
                        exception);
                alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        reminder.triggerAtMillis,
                        pendingIntent);
            }
        }
    }

    static void cancel(Context context, long reminderId) {
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pendingIntent = reminderPendingIntent(context, reminderId);
        alarmManager.cancel(pendingIntent);
        pendingIntent.cancel();
    }

    static void cancelForItem(Context context, String itemType, long itemId) {
        AppExecutors.executeDatabaseTask(() -> {
            List<ReminderEntity> reminders = AppDatabase.getInstance(context)
                    .appDao().getRemindersForItem(itemType, itemId);
            for (ReminderEntity reminder : reminders) cancel(context, reminder.id);
            AppDatabase.getInstance(context).appDao().deleteRemindersForItem(itemType, itemId);
        });
    }

    static void rescheduleAll(Context context) {
        rescheduleAll(context, null);
    }

    static void rescheduleAll(Context context, Runnable onComplete) {
        AppExecutors.executeDatabaseTask(() -> {
            try {
                AppDatabase database = AppDatabase.getInstance(context);
                List<ReminderEntity> reminders = database.appDao().getAllReminders();
                for (ReminderEntity reminder : reminders) {
                    if (!ReminderEntity.ONCE.equals(reminder.repeatType)) {
                        reminder.triggerAtMillis = nextTrigger(
                                reminder, System.currentTimeMillis());
                        database.appDao().updateReminder(reminder);
                    }
                    schedule(context, reminder);
                }
            } finally {
                if (onComplete != null) onComplete.run();
            }
        });
    }

    static long nextTrigger(ReminderEntity reminder, long afterMillis) {
        Calendar candidate = Calendar.getInstance();
        candidate.setTimeInMillis(reminder.eventAtMillis);

        if (ReminderEntity.YEARLY.equals(reminder.repeatType)) {
            int month = candidate.get(Calendar.MONTH);
            int day = candidate.get(Calendar.DAY_OF_MONTH);
            Calendar current = Calendar.getInstance();
            current.setTimeInMillis(afterMillis);
            for (int yearOffset = 0;
                 yearOffset <= ReminderEntity.MAX_LEAD_DAYS / 365 + 2;
                 yearOffset++) {
                candidate.set(
                        current.get(Calendar.YEAR) + yearOffset,
                        month,
                        day,
                        reminder.hourOfDay,
                        reminder.minute,
                        0);
                candidate.set(Calendar.MILLISECOND, 0);
                candidate.add(Calendar.DAY_OF_YEAR, -reminder.leadDays);
                if (candidate.getTimeInMillis() > afterMillis) {
                    return candidate.getTimeInMillis();
                }
            }
            throw new IllegalStateException("Could not find a future yearly reminder time.");
        }

        if (ReminderEntity.WEEKLY.equals(reminder.repeatType)) {
            int daysMask = reminder.daysMask;
            candidate.setTimeInMillis(afterMillis);
            candidate.set(Calendar.HOUR_OF_DAY, reminder.hourOfDay);
            candidate.set(Calendar.MINUTE, reminder.minute);
            candidate.set(Calendar.SECOND, 0);
            candidate.set(Calendar.MILLISECOND, 0);
            for (int dayOffset = 0; dayOffset <= 7; dayOffset++) {
                Calendar day = (Calendar) candidate.clone();
                day.add(Calendar.DAY_OF_YEAR, dayOffset);
                int dayBit = 1 << (day.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY);
                if ((daysMask & dayBit) != 0 && day.getTimeInMillis() > afterMillis) {
                    return day.getTimeInMillis();
                }
            }
            candidate.add(Calendar.DAY_OF_YEAR, 7);
            return candidate.getTimeInMillis();
        }

        if (ReminderEntity.DAILY.equals(reminder.repeatType)) {
            candidate.setTimeInMillis(afterMillis);
            candidate.set(Calendar.HOUR_OF_DAY, reminder.hourOfDay);
            candidate.set(Calendar.MINUTE, reminder.minute);
            candidate.set(Calendar.SECOND, 0);
            candidate.set(Calendar.MILLISECOND, 0);
            if (candidate.getTimeInMillis() <= afterMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1);
            }
            return candidate.getTimeInMillis();
        }

        return reminder.triggerAtMillis;
    }

    static void requestExactAlarmAccess(Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return;
        AlarmManager alarmManager =
                (AlarmManager) context.getSystemService(Context.ALARM_SERVICE);
        if (alarmManager.canScheduleExactAlarms()) return;

        new AlertDialog.Builder(context)
                .setTitle(R.string.exact_alarm_permission_title)
                .setMessage(R.string.exact_alarm_permission_message)
                .setPositiveButton(R.string.open_settings, (dialog, which) -> {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                            .setData(Uri.parse("package:" + context.getPackageName()));
                    context.startActivity(intent);
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static PendingIntent reminderPendingIntent(Context context, long reminderId) {
        Intent intent = new Intent(context, ReminderReceiver.class)
                .setAction(context.getPackageName() + ".REMINDER")
                .setData(Uri.parse("nudge://reminder/" + reminderId))
                .putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminderId);
        return PendingIntent.getBroadcast(
                context,
                REQUEST_BASE + (int) (reminderId % Integer.MAX_VALUE),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
