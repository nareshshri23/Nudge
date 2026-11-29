package com.example.nudge;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.DateEntity;
import com.example.nudge.data.GoalEntity;
import com.example.nudge.data.ReminderEntity;
import com.example.nudge.data.TaskEntity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

final class ReminderEditor {
    private static final int[] TASK_LEAD_DAYS = {10, 2, 1, 0, 0, 0};
    private static final int[] TASK_LEAD_MINUTES = {0, 0, 0, 0, 60, 10};
    private static final String[] TASK_LEAD_LABELS = {
            "10 days before", "2 days before", "1 day before",
            "At the due time", "1 hour before", "10 minutes before"
    };
    private static final int[] DATE_LEADS = {10, 2, 1, 0};
    private static final String[] DATE_LEAD_LABELS = {
            "10 days before", "2 days before", "1 day before", "On the date"
    };
    private static final String[] WEEKDAY_LABELS = {
            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    };
    private static final SimpleDateFormat DATE_TIME_FORMAT =
            new SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault());

    private ReminderEditor() {
    }

    static void offerTaskReminder(@NonNull Fragment fragment, @NonNull TaskEntity task) {
        new androidx.appcompat.app.AlertDialog.Builder(fragment.requireContext())
                .setTitle(R.string.set_task_reminder)
                .setMessage(R.string.set_task_reminder_message)
                .setPositiveButton(R.string.set_reminder, (dialog, which) ->
                        showTaskReminderDialog(fragment, task))
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    static void offerDateReminder(@NonNull Fragment fragment, @NonNull DateEntity date) {
        new androidx.appcompat.app.AlertDialog.Builder(fragment.requireContext())
                .setTitle(R.string.date_reminder_settings)
                .setMessage(R.string.date_reminder_message)
                .setPositiveButton(R.string.set_reminder, (dialog, which) ->
                        showDateReminderDialog(fragment, date))
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    static void offerGoalReminder(@NonNull Fragment fragment, @NonNull GoalEntity goal) {
        new androidx.appcompat.app.AlertDialog.Builder(fragment.requireContext())
                .setTitle(R.string.goal_reminder_settings)
                .setMessage(R.string.set_goal_reminder_message)
                .setPositiveButton(R.string.set_reminder, (dialog, which) ->
                        showGoalReminderDialog(fragment, goal))
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    static void showTaskReminderDialog(@NonNull Fragment fragment, @NonNull TaskEntity task) {
        Context context = fragment.requireContext();
        LinearLayout content = verticalLayout(context);
        Calendar due = Calendar.getInstance();
        if (task.dueAtMillis > System.currentTimeMillis()) {
            due.setTimeInMillis(task.dueAtMillis);
        } else {
            due.add(Calendar.DAY_OF_YEAR, 1);
            due.set(Calendar.HOUR_OF_DAY, 9);
            due.set(Calendar.MINUTE, 0);
        }
        long[] dueAt = {due.getTimeInMillis()};

        TextView dueLabel = new TextView(context);
        dueLabel.setText(context.getString(
                R.string.task_due_label, DATE_TIME_FORMAT.format(dueAt[0])));
        content.addView(dueLabel);

        Button chooseDate = new Button(context);
        chooseDate.setText(R.string.choose_date);
        content.addView(chooseDate);
        chooseDate.setOnClickListener(v -> {
            Calendar selected = Calendar.getInstance();
            selected.setTimeInMillis(dueAt[0]);
            new DatePickerDialog(context, (picker, year, month, day) -> {
                selected.set(year, month, day);
                dueAt[0] = selected.getTimeInMillis();
                updateTaskDueLabel(context, dueLabel, dueAt[0]);
            }, selected.get(Calendar.YEAR), selected.get(Calendar.MONTH),
                    selected.get(Calendar.DAY_OF_MONTH)).show();
        });

        Button chooseTime = new Button(context);
        chooseTime.setText(R.string.choose_time);
        content.addView(chooseTime);
        chooseTime.setOnClickListener(v -> {
            Calendar selected = Calendar.getInstance();
            selected.setTimeInMillis(dueAt[0]);
            new TimePickerDialog(context, (picker, hour, minute) -> {
                selected.set(Calendar.HOUR_OF_DAY, hour);
                selected.set(Calendar.MINUTE, minute);
                selected.set(Calendar.SECOND, 0);
                selected.set(Calendar.MILLISECOND, 0);
                dueAt[0] = selected.getTimeInMillis();
                updateTaskDueLabel(context, dueLabel, dueAt[0]);
            }, selected.get(Calendar.HOUR_OF_DAY), selected.get(Calendar.MINUTE), false).show();
        });

        CheckBox[] selected = new CheckBox[TASK_LEAD_LABELS.length];
        int[][] reminderTimes = new int[TASK_LEAD_LABELS.length][2];
        for (int i = 0; i < TASK_LEAD_LABELS.length; i++) {
            reminderTimes[i][0] = 9;
            reminderTimes[i][1] = 0;
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            selected[i] = new CheckBox(context);
            selected[i].setText(TASK_LEAD_LABELS[i]);
            selected[i].setChecked(i == 3);
            row.addView(selected[i], new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            if (TASK_LEAD_DAYS[i] > 0) {
                Button reminderTime = new Button(context);
                reminderTime.setText(formatTime(context, 9, 0));
                int index = i;
                reminderTime.setOnClickListener(v -> new TimePickerDialog(
                        context,
                        (picker, hour, minute) -> {
                            reminderTimes[index][0] = hour;
                            reminderTimes[index][1] = minute;
                            reminderTime.setText(formatTime(context, hour, minute));
                        },
                        reminderTimes[index][0],
                        reminderTimes[index][1],
                        false).show());
                row.addView(reminderTime);
            }
            content.addView(row);
        }

        TextView repeatLabel = new TextView(context);
        repeatLabel.setText(R.string.task_repeat_label);
        content.addView(repeatLabel);
        android.widget.Spinner repeat = spinner(context, new String[]{
                "No repeat", "Every day", "Every week"
        });
        content.addView(repeat);

        new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle(R.string.task_reminder_settings)
                .setView(content)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    if (dueAt[0] <= System.currentTimeMillis()) {
                        Toast.makeText(context, R.string.choose_future_time, Toast.LENGTH_LONG).show();
                        return;
                    }
                    int selectedCount = 0;
                    for (CheckBox checkBox : selected) {
                        if (checkBox.isChecked()) selectedCount++;
                    }
                    if (selectedCount == 0) {
                        Toast.makeText(context, R.string.select_task_reminder, Toast.LENGTH_LONG).show();
                        return;
                    }
                    int repeatPosition = repeat.getSelectedItemPosition();
                    String recurrence = repeatPosition == 1
                            ? ReminderEntity.DAILY
                            : repeatPosition == 2 ? ReminderEntity.WEEKLY : ReminderEntity.ONCE;
                    List<ReminderEntity> reminders = new ArrayList<>();
                    for (int i = 0; i < selected.length; i++) {
                        if (!selected[i].isChecked()) continue;
                        int leadDays = TASK_LEAD_DAYS[i];
                        int leadMinutes = TASK_LEAD_MINUTES[i];
                        Calendar trigger = Calendar.getInstance();
                        trigger.setTimeInMillis(dueAt[0]);
                        if (leadDays > 0) {
                            trigger.set(Calendar.HOUR_OF_DAY, reminderTimes[i][0]);
                            trigger.set(Calendar.MINUTE, reminderTimes[i][1]);
                            trigger.set(Calendar.SECOND, 0);
                            trigger.set(Calendar.MILLISECOND, 0);
                            trigger.add(Calendar.DAY_OF_YEAR, -leadDays);
                        } else if (leadMinutes > 0) {
                            trigger.add(Calendar.MINUTE, -leadMinutes);
                        }
                        if (ReminderEntity.ONCE.equals(recurrence)
                                && trigger.getTimeInMillis() <= System.currentTimeMillis()) {
                            continue;
                        }
                        Calendar alarmTime = (Calendar) trigger.clone();
                        int daysMask = repeatPosition == 2
                                ? 1 << (alarmTime.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY)
                                : 0;
                        ReminderEntity reminder = new ReminderEntity(
                                ReminderEntity.TASK,
                                task.id,
                                dueAt[0],
                                trigger.getTimeInMillis(),
                                recurrence,
                                daysMask,
                                leadDays,
                                leadMinutes,
                                alarmTime.get(Calendar.HOUR_OF_DAY),
                                alarmTime.get(Calendar.MINUTE));
                        if (!ReminderEntity.ONCE.equals(recurrence)) {
                            reminder.triggerAtMillis = ReminderScheduler.nextTrigger(
                                    reminder, System.currentTimeMillis());
                        }
                        reminders.add(reminder);
                    }
                    if (reminders.isEmpty()) {
                        Toast.makeText(context, R.string.select_task_reminder, Toast.LENGTH_LONG).show();
                        return;
                    }
                    ReminderScheduler.requestExactAlarmAccess(context);
                    Executors.newSingleThreadExecutor().execute(() -> {
                        AppDatabase database = AppDatabase.getInstance(context);
                        List<ReminderEntity> old = database.appDao()
                                .getRemindersForItem(ReminderEntity.TASK, task.id);
                        for (ReminderEntity item : old) ReminderScheduler.cancel(context, item.id);
                        database.appDao().deleteRemindersForItem(ReminderEntity.TASK, task.id);
                        task.dueAtMillis = dueAt[0];
                        database.appDao().updateTask(task);
                        for (ReminderEntity reminder : reminders) {
                            reminder.id = database.appDao().insertReminder(reminder);
                            ReminderScheduler.schedule(context, reminder);
                        }
                    });
                })
                .setNeutralButton(R.string.remove_reminder, (dialog, which) -> {
                    Context appContext = context.getApplicationContext();
                    Executors.newSingleThreadExecutor().execute(() -> {
                        AppDatabase database = AppDatabase.getInstance(appContext);
                        List<ReminderEntity> old = database.appDao()
                                .getRemindersForItem(ReminderEntity.TASK, task.id);
                        for (ReminderEntity item : old) {
                            ReminderScheduler.cancel(appContext, item.id);
                        }
                        database.appDao().deleteRemindersForItem(ReminderEntity.TASK, task.id);
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static void updateTaskDueLabel(Context context, TextView label, long dueAt) {
        label.setText(context.getString(
                R.string.task_due_label, DATE_TIME_FORMAT.format(dueAt)));
    }

    static void showDateReminderDialog(@NonNull Fragment fragment, @NonNull DateEntity date) {
        Context context = fragment.requireContext();
        LinearLayout content = verticalLayout(context);
        CheckBox[] selected = new CheckBox[DATE_LEADS.length];
        int[][] times = new int[DATE_LEADS.length][2];
        for (int i = 0; i < DATE_LEADS.length; i++) {
            times[i][0] = 9;
            times[i][1] = 0;
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            selected[i] = new CheckBox(context);
            selected[i].setText(DATE_LEAD_LABELS[i]);
            row.addView(selected[i], new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
            Button time = new Button(context);
            time.setText(R.string.choose_time);
            int index = i;
            time.setOnClickListener(v -> new TimePickerDialog(
                    context,
                    (picker, hour, minute) -> {
                        times[index][0] = hour;
                        times[index][1] = minute;
                        time.setText(formatTime(context, hour, minute));
                    },
                    times[index][0],
                    times[index][1],
                    false).show());
            row.addView(time);
            content.addView(row);
        }

        new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle(R.string.date_reminder_settings)
                .setMessage(R.string.date_reminder_message)
                .setView(content)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    List<ReminderEntity> reminders = new ArrayList<>();
                    for (int i = 0; i < selected.length; i++) {
                        if (!selected[i].isChecked()) continue;
                        long triggerAt = dateTrigger(
                                date, DATE_LEADS[i], times[i][0], times[i][1]);
                        if (triggerAt <= System.currentTimeMillis()) continue;
                        String recurrence = date.annual
                                ? ReminderEntity.YEARLY : ReminderEntity.ONCE;
                        reminders.add(new ReminderEntity(
                                ReminderEntity.DATE,
                                date.id,
                                date.dateMillis,
                                triggerAt,
                                recurrence,
                                0,
                                DATE_LEADS[i],
                                0,
                                times[i][0],
                                times[i][1]));
                    }
                    if (reminders.isEmpty()) {
                        Toast.makeText(context, R.string.select_future_date_reminder, Toast.LENGTH_LONG).show();
                        return;
                    }
                    ReminderScheduler.requestExactAlarmAccess(context);
                    replaceReminders(context, ReminderEntity.DATE, date.id, reminders);
                })
                .setNeutralButton(R.string.remove_reminder, (dialog, which) ->
                        replaceReminders(context, ReminderEntity.DATE, date.id,
                                java.util.Collections.emptyList()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static long dateTrigger(DateEntity date, int leadDays, int hour, int minute) {
        Calendar event = Calendar.getInstance();
        event.setTimeInMillis(date.dateMillis);
        event.set(Calendar.HOUR_OF_DAY, hour);
        event.set(Calendar.MINUTE, minute);
        event.set(Calendar.SECOND, 0);
        event.set(Calendar.MILLISECOND, 0);
        event.add(Calendar.DAY_OF_YEAR, -leadDays);
        if (date.annual) {
            ReminderEntity yearly = new ReminderEntity(
                    ReminderEntity.DATE, date.id, date.dateMillis, event.getTimeInMillis(),
                    ReminderEntity.YEARLY, 0, leadDays, 0, hour, minute);
            return ReminderScheduler.nextTrigger(yearly, System.currentTimeMillis());
        }
        return event.getTimeInMillis();
    }

    static void showGoalReminderDialog(@NonNull Fragment fragment, @NonNull GoalEntity goal) {
        Context context = fragment.requireContext();
        LinearLayout content = verticalLayout(context);
        TimePicker timePicker = new TimePicker(context);
        timePicker.setIs24HourView(android.text.format.DateFormat.is24HourFormat(context));
        timePicker.setHour(9);
        timePicker.setMinute(0);
        content.addView(timePicker);

        CheckBox everyDay = new CheckBox(context);
        everyDay.setText(R.string.remind_every_day);
        everyDay.setChecked(true);
        content.addView(everyDay);

        boolean[] selectedDays = new boolean[WEEKDAY_LABELS.length];
        Button chooseDays = new Button(context);
        chooseDays.setText(R.string.choose_weekdays);
        content.addView(chooseDays);
        chooseDays.setOnClickListener(v -> new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle(R.string.choose_weekdays)
                .setMultiChoiceItems(WEEKDAY_LABELS, selectedDays,
                        (dialog, which, checked) -> selectedDays[which] = checked)
                .setPositiveButton(R.string.save, (dialog, which) -> everyDay.setChecked(false))
                .setNegativeButton(R.string.cancel, null)
                .show());
        everyDay.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                for (int i = 0; i < selectedDays.length; i++) selectedDays[i] = false;
            }
        });

        new androidx.appcompat.app.AlertDialog.Builder(context)
                .setTitle(R.string.goal_reminder_settings)
                .setView(content)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    int hour = timePicker.getHour();
                    int minute = timePicker.getMinute();
                    int dayMask = 0;
                    for (int i = 0; i < selectedDays.length; i++) {
                        if (selectedDays[i]) dayMask |= 1 << i;
                    }
                    String recurrence = everyDay.isChecked()
                            ? ReminderEntity.DAILY : ReminderEntity.WEEKLY;
                    if (!everyDay.isChecked() && dayMask == 0) {
                        Toast.makeText(context, R.string.choose_at_least_one_day, Toast.LENGTH_LONG).show();
                        return;
                    }
                    Calendar first = Calendar.getInstance();
                    first.set(Calendar.HOUR_OF_DAY, hour);
                    first.set(Calendar.MINUTE, minute);
                    first.set(Calendar.SECOND, 0);
                    first.set(Calendar.MILLISECOND, 0);
                    ReminderEntity reminder = new ReminderEntity(
                            ReminderEntity.GOAL,
                            goal.id,
                            first.getTimeInMillis(),
                            first.getTimeInMillis(),
                            recurrence,
                            dayMask,
                            0,
                            0,
                            hour,
                            minute);
                    reminder.triggerAtMillis = ReminderScheduler.nextTrigger(
                            reminder, System.currentTimeMillis());
                    ReminderScheduler.requestExactAlarmAccess(context);
                    replaceReminders(context, ReminderEntity.GOAL, goal.id,
                            java.util.Collections.singletonList(reminder));
                })
                .setNeutralButton(R.string.remove_reminder, (dialog, which) ->
                        replaceReminders(context, ReminderEntity.GOAL, goal.id,
                                java.util.Collections.emptyList()))
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private static void replaceReminders(Context context, String itemType, long itemId,
                                         List<ReminderEntity> reminders) {
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase database = AppDatabase.getInstance(context);
            List<ReminderEntity> old = database.appDao().getRemindersForItem(itemType, itemId);
            for (ReminderEntity item : old) ReminderScheduler.cancel(context, item.id);
            database.appDao().deleteRemindersForItem(itemType, itemId);
            for (ReminderEntity reminder : reminders) {
                reminder.id = database.appDao().insertReminder(reminder);
                ReminderScheduler.schedule(context, reminder);
            }
        });
    }

    static void refreshDateReminders(Context context, DateEntity date) {
        Context appContext = context.getApplicationContext();
        Executors.newSingleThreadExecutor().execute(() -> {
            AppDatabase database = AppDatabase.getInstance(appContext);
            List<ReminderEntity> reminders = database.appDao()
                    .getRemindersForItem(ReminderEntity.DATE, date.id);
            for (ReminderEntity reminder : reminders) {
                ReminderScheduler.cancel(appContext, reminder.id);
                reminder.eventAtMillis = date.dateMillis;
                reminder.repeatType = date.annual
                        ? ReminderEntity.YEARLY : ReminderEntity.ONCE;
                reminder.triggerAtMillis = dateTrigger(
                        date, reminder.leadDays, reminder.hourOfDay, reminder.minute);
                if (reminder.triggerAtMillis <= System.currentTimeMillis()) {
                    database.appDao().deleteReminder(reminder);
                } else {
                    database.appDao().updateReminder(reminder);
                    ReminderScheduler.schedule(appContext, reminder);
                }
            }
        });
    }

    private static LinearLayout verticalLayout(Context context) {
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * context.getResources().getDisplayMetrics().density);
        layout.setPadding(padding, padding / 2, padding, 0);
        return layout;
    }

    private static android.widget.Spinner spinner(Context context, String[] values) {
        android.widget.Spinner spinner = new android.widget.Spinner(context);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                context, android.R.layout.simple_spinner_item, values);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        return spinner;
    }

    private static String formatTime(Context context, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        return android.text.format.DateFormat.getTimeFormat(context).format(calendar.getTime());
    }
}
