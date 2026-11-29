package com.example.nudge;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.text.InputType;
import android.view.Gravity;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.TimePicker;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.Fragment;

import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.DateEntity;
import com.example.nudge.data.GoalEntity;
import com.example.nudge.data.ReminderEntity;
import com.example.nudge.data.TaskEntity;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

final class ReminderEditor {
    private static final String[] WEEKDAY_LABELS = {
            "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    };
    private static final SimpleDateFormat DATE_TIME_FORMAT =
            new SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault());

    private ReminderEditor() {
    }

    static void offerTaskReminder(@NonNull Fragment fragment, @NonNull TaskEntity task) {
        Context context = fragment.requireContext();
        new AlertDialog.Builder(context)
                .setTitle(R.string.set_task_reminder)
                .setMessage(R.string.set_task_reminder_message)
                .setPositiveButton(R.string.set_reminder, (dialog, which) ->
                        showTaskReminderDialog(fragment, task))
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    static void offerDateReminder(@NonNull Fragment fragment, @NonNull DateEntity date) {
        Context context = fragment.requireContext();
        new AlertDialog.Builder(context)
                .setTitle(R.string.date_reminder_settings)
                .setMessage(R.string.date_reminder_message)
                .setPositiveButton(R.string.set_reminder, (dialog, which) ->
                        showDateReminderDialog(fragment, date))
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    static void offerGoalReminder(@NonNull Fragment fragment, @NonNull GoalEntity goal) {
        Context context = fragment.requireContext();
        new AlertDialog.Builder(context)
                .setTitle(R.string.goal_reminder_settings)
                .setMessage(R.string.set_goal_reminder_message)
                .setPositiveButton(R.string.set_reminder, (dialog, which) ->
                        showGoalReminderDialog(fragment, goal))
                .setNegativeButton(R.string.not_now, null)
                .show();
    }

    static void showTaskReminderDialog(@NonNull Fragment fragment, @NonNull TaskEntity task) {
        loadReminderRows(fragment, ReminderEntity.TASK, task.id,
                reminders -> showTaskReminderDialog(fragment, task, reminders));
    }

    private static void showTaskReminderDialog(@NonNull Fragment fragment, @NonNull TaskEntity task,
                                               List<ReminderEntity> savedReminders) {
        Context context = fragment.requireContext();
        LinearLayout content = verticalLayout(context);
        ScrollView scrollView = new ScrollView(context);
        scrollView.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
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

        MaterialButton chooseDate = new MaterialButton(context);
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

        MaterialButton chooseTime = new MaterialButton(context);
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

        List<OffsetReminderRow> reminderRows = new ArrayList<>();
        addReminderRows(context, content, reminderRows, savedReminders, 0,
                due.get(Calendar.HOUR_OF_DAY), due.get(Calendar.MINUTE));

        TextView repeatLabel = new TextView(context);
        repeatLabel.setText(R.string.task_repeat_label);
        content.addView(repeatLabel);
        android.widget.Spinner repeat = spinner(context, new String[]{
                "No repeat", "Every day", "Every week"
        });
        if (!savedReminders.isEmpty()) {
            String savedRepeat = savedReminders.get(0).repeatType;
            repeat.setSelection(ReminderEntity.DAILY.equals(savedRepeat) ? 1
                    : ReminderEntity.WEEKLY.equals(savedRepeat) ? 2 : 0);
        }
        content.addView(repeat);

        new AlertDialog.Builder(context)
                .setTitle(R.string.task_reminder_settings)
                .setView(scrollView)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    if (dueAt[0] <= System.currentTimeMillis()) {
                        Toast.makeText(context, R.string.choose_future_time, Toast.LENGTH_LONG).show();
                        return;
                    }
                    if (reminderRows.isEmpty()) {
                        Toast.makeText(context, R.string.select_task_reminder, Toast.LENGTH_LONG).show();
                        return;
                    }
                    List<Integer> leadDays = new ArrayList<>();
                    for (OffsetReminderRow row : reminderRows) {
                        int days = readLeadDays(context, row);
                        if (days < 0) return;
                        leadDays.add(days);
                    }
                    int repeatPosition = repeat.getSelectedItemPosition();
                    String recurrence = repeatPosition == 1
                            ? ReminderEntity.DAILY
                            : repeatPosition == 2 ? ReminderEntity.WEEKLY : ReminderEntity.ONCE;
                    List<ReminderEntity> reminders = new ArrayList<>();
                    for (int i = 0; i < reminderRows.size(); i++) {
                        OffsetReminderRow row = reminderRows.get(i);
                        int days = leadDays.get(i);
                        Calendar trigger = Calendar.getInstance();
                        trigger.setTimeInMillis(dueAt[0]);
                        trigger.set(Calendar.HOUR_OF_DAY, row.hour);
                        trigger.set(Calendar.MINUTE, row.minute);
                        trigger.set(Calendar.SECOND, 0);
                        trigger.set(Calendar.MILLISECOND, 0);
                        trigger.add(Calendar.DAY_OF_YEAR, -days);
                        if (ReminderEntity.ONCE.equals(recurrence)
                                && trigger.getTimeInMillis() > dueAt[0]) {
                            Toast.makeText(
                                    context, R.string.reminder_after_due, Toast.LENGTH_LONG).show();
                            return;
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
                                days,
                                0,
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
                    AppExecutors.executeDatabaseTask(() -> {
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
                    AppExecutors.executeDatabaseTask(() -> {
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

    private static void addReminderRows(Context context, LinearLayout content,
                                        List<OffsetReminderRow> rows,
                                        List<ReminderEntity> savedReminders,
                                        int defaultDays, int defaultHour, int defaultMinute) {
        TextView help = new TextView(context);
        help.setText(R.string.custom_reminder_help);
        help.setTextColor(context.getColor(R.color.text_muted));
        help.setTextSize(14);
        content.addView(help);

        LinearLayout rowContainer = new LinearLayout(context);
        rowContainer.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams rowContainerParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        rowContainerParams.topMargin = EntryDialog.dp(context, 8);
        content.addView(rowContainer, rowContainerParams);

        if (savedReminders.isEmpty()) {
            addOffsetReminderRow(
                    context, rowContainer, rows, defaultDays, defaultHour, defaultMinute);
        } else {
            for (ReminderEntity reminder : savedReminders) {
                addOffsetReminderRow(context, rowContainer, rows, reminder.leadDays,
                        reminder.hourOfDay, reminder.minute);
            }
        }

        MaterialButton addButton = new MaterialButton(context);
        addButton.setText(R.string.add_another_reminder);
        addButton.setAllCaps(false);
        LinearLayout.LayoutParams addButtonParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        addButtonParams.topMargin = EntryDialog.dp(context, 8);
        content.addView(addButton, addButtonParams);
        addButton.setOnClickListener(v ->
                addOffsetReminderRow(context, rowContainer, rows, 1, 9, 0));
    }

    private static void addOffsetReminderRow(Context context, LinearLayout container,
                                             List<OffsetReminderRow> rows, int days,
                                             int hour, int minute) {
        LinearLayout card = new LinearLayout(context);
        card.setOrientation(LinearLayout.VERTICAL);
        int padding = EntryDialog.dp(context, 12);
        card.setPadding(padding, padding, padding, padding);
        EntryDialog.setMutedSurface(card, context);

        LinearLayout header = new LinearLayout(context);
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView label = new TextView(context);
        label.setText(context.getString(R.string.reminder_row_label, rows.size() + 1));
        label.setTextColor(context.getColor(R.color.text_primary));
        label.setTextSize(14);
        label.setTypeface(label.getTypeface(), android.graphics.Typeface.BOLD);
        header.addView(label, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));

        OffsetReminderRow reminderRow = new OffsetReminderRow();
        TextView remove = new TextView(context);
        remove.setText(R.string.remove_reminder);
        remove.setTextColor(context.getColor(R.color.risk));
        remove.setTextSize(12);
        remove.setGravity(Gravity.CENTER);
        remove.setPadding(EntryDialog.dp(context, 8), EntryDialog.dp(context, 6),
                EntryDialog.dp(context, 4), EntryDialog.dp(context, 6));
        remove.setContentDescription(context.getString(R.string.remove_reminder));
        header.addView(remove);
        card.addView(header);

        LinearLayout controls = new LinearLayout(context);
        controls.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout.LayoutParams controlsParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        controlsParams.topMargin = EntryDialog.dp(context, 8);
        card.addView(controls, controlsParams);

        TextInputLayout daysLayout = new TextInputLayout(context);
        daysLayout.setHint(R.string.reminder_days_before);
        daysLayout.setBoxBackgroundMode(TextInputLayout.BOX_BACKGROUND_OUTLINE);
        daysLayout.setBoxCornerRadii(
                EntryDialog.dp(context, 12), EntryDialog.dp(context, 12),
                EntryDialog.dp(context, 12), EntryDialog.dp(context, 12));
        EditText daysInput = new TextInputEditText(context);
        daysInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        daysInput.setSingleLine(true);
        daysInput.setText(Integer.toString(days));
        daysLayout.addView(daysInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams daysParams = new LinearLayout.LayoutParams(
                EntryDialog.dp(context, 112), ViewGroup.LayoutParams.WRAP_CONTENT);
        controls.addView(daysLayout, daysParams);

        MaterialButton timeButton = new MaterialButton(context);
        timeButton.setText(formatTime(context, hour, minute));
        timeButton.setAllCaps(false);
        LinearLayout.LayoutParams timeParams = new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1);
        timeParams.leftMargin = EntryDialog.dp(context, 8);
        controls.addView(timeButton, timeParams);

        reminderRow.daysInput = daysInput;
        reminderRow.hour = hour;
        reminderRow.minute = minute;
        timeButton.setOnClickListener(v -> new TimePickerDialog(
                context,
                (picker, selectedHour, selectedMinute) -> {
                    reminderRow.hour = selectedHour;
                    reminderRow.minute = selectedMinute;
                    timeButton.setText(formatTime(context, selectedHour, selectedMinute));
                },
                reminderRow.hour,
                reminderRow.minute,
                false).show());
        remove.setOnClickListener(v -> {
            container.removeView(card);
            rows.remove(reminderRow);
        });

        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.bottomMargin = EntryDialog.dp(context, 8);
        container.addView(card, cardParams);
        rows.add(reminderRow);
    }

    private static int readLeadDays(Context context, OffsetReminderRow row) {
        String value = row.daysInput.getText().toString().trim();
        try {
            int days = Integer.parseInt(value);
            if (days >= 0 && days <= ReminderEntity.MAX_LEAD_DAYS) return days;
        } catch (NumberFormatException ignored) {
        }
        Toast.makeText(context, R.string.invalid_reminder_days, Toast.LENGTH_LONG).show();
        return -1;
    }

    private static final class OffsetReminderRow {
        EditText daysInput;
        int hour;
        int minute;
    }

    static void showDateReminderDialog(@NonNull Fragment fragment, @NonNull DateEntity date) {
        loadReminderRows(fragment, ReminderEntity.DATE, date.id,
                reminders -> showDateReminderDialog(fragment, date, reminders));
    }

    private static void showDateReminderDialog(@NonNull Fragment fragment, @NonNull DateEntity date,
                                              List<ReminderEntity> savedReminders) {
        Context context = fragment.requireContext();
        LinearLayout content = verticalLayout(context);
        ScrollView scrollView = new ScrollView(context);
        scrollView.addView(content, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        List<OffsetReminderRow> reminderRows = new ArrayList<>();
        addReminderRows(context, content, reminderRows, savedReminders, 1, 9, 0);

        new AlertDialog.Builder(context)
                .setTitle(R.string.date_reminder_settings)
                .setMessage(R.string.date_reminder_message)
                .setView(scrollView)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    if (reminderRows.isEmpty()) {
                        Toast.makeText(context, R.string.select_future_date_reminder, Toast.LENGTH_LONG).show();
                        return;
                    }
                    List<Integer> leadDays = new ArrayList<>();
                    for (OffsetReminderRow row : reminderRows) {
                        int days = readLeadDays(context, row);
                        if (days < 0) return;
                        leadDays.add(days);
                    }
                    List<ReminderEntity> reminders = new ArrayList<>();
                    for (int i = 0; i < reminderRows.size(); i++) {
                        OffsetReminderRow row = reminderRows.get(i);
                        int days = leadDays.get(i);
                        long triggerAt = dateTrigger(
                                date, days, row.hour, row.minute);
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
                                days,
                                0,
                                row.hour,
                                row.minute));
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
        MaterialButton chooseDays = new MaterialButton(context);
        chooseDays.setText(R.string.choose_weekdays);
        chooseDays.setAllCaps(false);
        content.addView(chooseDays);
        chooseDays.setOnClickListener(v -> new AlertDialog.Builder(context)
                .setTitle(R.string.choose_weekdays)
                .setMultiChoiceItems(WEEKDAY_LABELS, selectedDays,
                        (dialog, which, checked) -> selectedDays[which] = checked)
                .setPositiveButton(R.string.save, (dialog, which) ->
                        everyDay.setChecked(false))
                .setNegativeButton(R.string.cancel, null)
                .show());
        everyDay.setOnCheckedChangeListener((button, checked) -> {
            if (checked) {
                for (int i = 0; i < selectedDays.length; i++) selectedDays[i] = false;
            }
        });

        new AlertDialog.Builder(context)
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

    private static void loadReminderRows(@NonNull Fragment fragment, String itemType, long itemId,
                                         ReminderRowsListener listener) {
        Context appContext = fragment.requireContext().getApplicationContext();
        FragmentActivity activity = fragment.getActivity();
        if (activity == null) return;
        AppExecutors.executeDatabaseTask(() -> {
            List<ReminderEntity> reminders = AppDatabase.getInstance(appContext)
                    .appDao().getRemindersForItem(itemType, itemId);
            activity.runOnUiThread(() -> {
                if (fragment.isAdded()) listener.onLoaded(reminders);
            });
        });
    }

    private interface ReminderRowsListener {
        void onLoaded(List<ReminderEntity> reminders);
    }

    private static void replaceReminders(Context context, String itemType, long itemId,
                                         List<ReminderEntity> reminders) {
        AppExecutors.executeDatabaseTask(() -> {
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
        AppExecutors.executeDatabaseTask(() -> {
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
