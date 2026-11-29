package com.example.nudge;

import android.Manifest;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.util.Log;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.DateEntity;
import com.example.nudge.data.GoalEntity;
import com.example.nudge.data.ReminderEntity;
import com.example.nudge.data.TaskEntity;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ReminderReceiver extends BroadcastReceiver {
    static final String EXTRA_REMINDER_ID = "reminderId";
    private static final String TAG = "ReminderReceiver";
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();

    @Override
    public void onReceive(Context context, Intent intent) {
        long reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1);
        if (reminderId < 0) {
            Log.e(TAG, "Received reminder alarm without a valid id.");
            return;
        }

        PendingResult result = goAsync();
        Context appContext = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                deliverReminder(appContext, reminderId);
            } catch (RuntimeException exception) {
                Log.e(TAG, "Could not process reminder " + reminderId, exception);
            } finally {
                result.finish();
            }
        });
    }

    private void deliverReminder(Context context, long reminderId) {
        AppDatabase database = AppDatabase.getInstance(context);
        ReminderEntity reminder = database.appDao().getReminder(reminderId);
        if (reminder == null) {
            ReminderScheduler.cancel(context, reminderId);
            return;
        }

        String itemTitle = getItemTitle(database, reminder);
        if (itemTitle == null) {
            deleteReminder(context, database, reminder);
            return;
        }

        String body = "A quick nudge to make progress.";
        if (ReminderEntity.GOAL.equals(reminder.itemType)
                && canPostNotifications(context)
                && shouldSendDailyQuote(context)) {
            body = MotivationQuoteProvider.getDailyQuote();
        }
        postNotification(context, reminder, itemTitle, body);

        if (ReminderEntity.ONCE.equals(reminder.repeatType)) {
            deleteReminder(context, database, reminder);
            return;
        }

        reminder.triggerAtMillis = ReminderScheduler.nextTrigger(
                reminder, System.currentTimeMillis());
        database.appDao().updateReminder(reminder);
        ReminderScheduler.schedule(context, reminder);
    }

    private String getItemTitle(AppDatabase database, ReminderEntity reminder) {
        switch (reminder.itemType) {
            case ReminderEntity.TASK:
                TaskEntity task = database.appDao().getTask(reminder.itemId);
                if (task == null || task.completed) return null;
                return task.title;
            case ReminderEntity.GOAL:
                GoalEntity goal = database.appDao().getGoal(reminder.itemId);
                if (goal == null || goal.progress >= 100) return null;
                return goal.title;
            case ReminderEntity.DATE:
                DateEntity date = database.appDao().getDate(reminder.itemId);
                return date == null ? null : date.title;
            default:
                Log.e(TAG, "Unknown reminder item type: " + reminder.itemType);
                return null;
        }
    }

    private boolean shouldSendDailyQuote(Context context) {
        String today = new SimpleDateFormat("yyyy-MM-dd", Locale.US)
                .format(new Date());
        android.content.SharedPreferences preferences =
                context.getSharedPreferences("reminder_preferences", Context.MODE_PRIVATE);
        if (today.equals(preferences.getString("last_goal_quote_date", ""))) return false;
        preferences.edit().putString("last_goal_quote_date", today).apply();
        return true;
    }

    private boolean canPostNotifications(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return false;
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled();
    }

    private void postNotification(Context context, ReminderEntity reminder,
                                  String itemTitle, String body) {
        if (!canPostNotifications(context)) {
            Log.w(TAG, "Notification permission is not granted; reminder was not displayed.");
            return;
        }

        Intent launchIntent = new Intent(context, MainActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(
                context,
                (int) (reminder.id % Integer.MAX_VALUE),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        String title = ReminderEntity.GOAL.equals(reminder.itemType)
                ? context.getString(R.string.goal_reminder_title, itemTitle)
                : context.getString(R.string.reminder_title, itemTitle);
        NotificationCompat.Builder notification = new NotificationCompat.Builder(
                context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setColor(context.getColor(R.color.primary))
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(new NotificationCompat.BigTextStyle().bigText(body))
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER);

        NotificationManagerCompat.from(context).notify(
                (int) (reminder.id % Integer.MAX_VALUE), notification.build());
    }

    private void deleteReminder(Context context, AppDatabase database,
                                ReminderEntity reminder) {
        ReminderScheduler.cancel(context, reminder.id);
        database.appDao().deleteReminder(reminder);
    }
}
