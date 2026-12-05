package com.example.nudge;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.ReminderEntity;
import com.example.nudge.data.TaskEntity;
import com.google.android.material.snackbar.Snackbar;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class TodayFragment extends Fragment {
    private final TaskAdapter adapter = new TaskAdapter();
    @Nullable
    private TextView emptyState;
    private final SimpleDateFormat dueDateFormat =
            new SimpleDateFormat("EEE, MMM d · h:mm a", Locale.getDefault());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.screen_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        TextView title = view.findViewById(R.id.screen_title);
        emptyState = view.findViewById(R.id.empty_state);
        RecyclerView list = view.findViewById(R.id.item_list);
        title.setText(R.string.tab_today);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        AppDatabase.getInstance(requireContext()).appDao().getTasks().observe(
                getViewLifecycleOwner(), tasks -> {
                    adapter.submit(tasks);
                    updateEmptyState();
                });
        view.findViewById(R.id.add_button).setOnClickListener(v -> showTaskDialog(null));
    }

    @Override
    public void onDestroyView() {
        emptyState = null;
        super.onDestroyView();
    }

    private void showTaskDialog(@Nullable TaskEntity existing) {
        android.content.Context context = requireContext();
        LinearLayout content = EntryDialog.createContent(
                context, "TASK", "A small, clear step makes it easier to begin.");
        EditText input = EntryDialog.addInput(content, context, "What do you need to do?");
        input.setSingleLine(true);
        if (existing != null) input.setText(existing.title);

        new MaterialAlertDialogBuilder(context)
                .setTitle(existing == null ? "Add task" : "Edit task")
                .setView(content)
                .setPositiveButton(existing == null ? "Add" : "Save", (dialog, which) -> {
                    String title = input.getText().toString().trim();
                    if (title.isEmpty()) return;
                    android.content.Context appContext = requireContext().getApplicationContext();
                    androidx.fragment.app.FragmentActivity activity = getActivity();
                    AppExecutors.executeDatabaseTask(() -> {
                        if (existing == null) {
                            AppDatabase database = AppDatabase.getInstance(appContext);
                            long taskId = database.appDao().insertTask(new TaskEntity(title));
                            TaskEntity task = database.appDao().getTask(taskId);
                            if (activity != null) {
                                activity.runOnUiThread(() -> {
                                    if (isAdded()) ReminderEditor.offerTaskReminder(this, task);
                                });
                            }
                        } else {
                            existing.title = title;
                            AppDatabase.getInstance(appContext).appDao().updateTask(existing);
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showOptions(TaskEntity task) {
        new MaterialAlertDialogBuilder(requireContext())
                .setItems(new CharSequence[]{"Edit", getString(R.string.reminders_menu), "Delete"},
                        (dialog, which) -> {
                    if (which == 0) {
                        showTaskDialog(task);
                    } else if (which == 1) {
                        ReminderEditor.showTaskReminderDialog(this, task);
                    } else {
                        offerTaskDelete(task);
                    }
                })
                .show();
    }

    private void offerTaskDelete(TaskEntity task) {
        adapter.hide(task.id);
        android.content.Context appContext = requireContext().getApplicationContext();
        androidx.fragment.app.FragmentActivity activity = getActivity();
        Snackbar snackbar = Snackbar.make(
                        requireView(), R.string.task_deleted, Snackbar.LENGTH_LONG)
                .setDuration(5000)
                .setAction(R.string.undo, v -> {
                    adapter.restore(task.id);
                    updateEmptyState();
                });
        snackbar.addCallback(new Snackbar.Callback() {
            @Override
            public void onDismissed(Snackbar transientBottomBar, int event) {
                if (event != DISMISS_EVENT_ACTION) deleteTask(task, appContext, activity);
            }
        });
        snackbar.show();
    }

    private void deleteTask(TaskEntity task, android.content.Context appContext,
                            androidx.fragment.app.FragmentActivity activity) {
        AppExecutors.executeDatabaseTask(() -> {
            try {
                AppDatabase database = AppDatabase.getInstance(appContext);
                List<ReminderEntity> reminders = database.appDao()
                        .getRemindersForItem(ReminderEntity.TASK, task.id);
                for (ReminderEntity reminder : reminders) {
                    ReminderScheduler.cancel(appContext, reminder.id);
                }
                database.appDao().deleteRemindersForItem(ReminderEntity.TASK, task.id);
                database.appDao().deleteTask(task);
            } catch (RuntimeException exception) {
                android.util.Log.e("TodayFragment", "Could not delete task " + task.id, exception);
                if (activity != null) {
                    activity.runOnUiThread(() -> {
                        if (!isAdded()) return;
                        adapter.restore(task.id);
                        updateEmptyState();
                        View view = getView();
                        if (view != null) {
                            Snackbar.make(view, R.string.task_delete_failed,
                                    Snackbar.LENGTH_LONG).show();
                        }
                    });
                }
            }
        });
    }

    private void updateEmptyState() {
        if (emptyState == null) return;
        emptyState.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        emptyState.setText(R.string.empty_today);
    }

    private class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.Holder> {
        private List<TaskEntity> items = new ArrayList<>();
        private final Set<Long> hiddenTaskIds = new HashSet<>();

        void submit(List<TaskEntity> tasks) {
            Set<Long> existingIds = new HashSet<>();
            for (TaskEntity task : tasks) existingIds.add(task.id);
            hiddenTaskIds.retainAll(existingIds);
            items = tasks;
            renderVisibleTasks();
        }

        void hide(long taskId) {
            hiddenTaskIds.add(taskId);
            renderVisibleTasks();
            updateEmptyState();
        }

        void restore(long taskId) {
            hiddenTaskIds.remove(taskId);
            renderVisibleTasks();
            updateEmptyState();
        }

        private void renderVisibleTasks() {
            visibleItems = new ArrayList<>();
            for (TaskEntity task : items) {
                if (!hiddenTaskIds.contains(task.id)) visibleItems.add(task);
            }
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            TaskEntity task = visibleItems.get(position);
            holder.title.setText(task.title);
            String subtitle = task.completed ? "Completed" : "Not completed";
            if (task.dueAtMillis > 0) {
                subtitle += " · Due " + dueDateFormat.format(task.dueAtMillis);
            }
            holder.subtitle.setText(subtitle);
            holder.check.setVisibility(View.VISIBLE);
            holder.check.setOnCheckedChangeListener(null);
            holder.check.setChecked(task.completed);
            holder.check.setOnCheckedChangeListener((buttonView, isChecked) -> {
                task.completed = isChecked;
                AppExecutors.executeDatabaseTask(() ->
                        AppDatabase.getInstance(requireContext()).appDao().updateTask(task));
            });
            holder.itemView.setOnLongClickListener(v -> {
                showOptions(task);
                return true;
            });
        }

        @Override public int getItemCount() { return visibleItems.size(); }

        private List<TaskEntity> visibleItems = new ArrayList<>();

        class Holder extends RecyclerView.ViewHolder {
            final TextView title, subtitle;
            final CheckBox check;
            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.item_title);
                subtitle = itemView.findViewById(R.id.item_subtitle);
                check = itemView.findViewById(R.id.item_check);
            }
        }
    }
}
