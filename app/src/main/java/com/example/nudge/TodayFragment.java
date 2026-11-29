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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TodayFragment extends Fragment {
    private final TaskAdapter adapter = new TaskAdapter();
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
        TextView empty = view.findViewById(R.id.empty_state);
        RecyclerView list = view.findViewById(R.id.item_list);
        title.setText(R.string.tab_today);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        AppDatabase.getInstance(requireContext()).appDao().getTasks().observe(
                getViewLifecycleOwner(), tasks -> {
                    adapter.submit(tasks);
                    empty.setVisibility(tasks.isEmpty() ? View.VISIBLE : View.GONE);
                    empty.setText(R.string.empty_today);
                });
        view.findViewById(R.id.add_button).setOnClickListener(v -> showTaskDialog(null));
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
                        android.content.Context context = requireContext().getApplicationContext();
                        AppExecutors.executeDatabaseTask(() -> {
                            AppDatabase database = AppDatabase.getInstance(context);
                            List<ReminderEntity> reminders = database.appDao()
                                    .getRemindersForItem(ReminderEntity.TASK, task.id);
                            for (ReminderEntity reminder : reminders) {
                                ReminderScheduler.cancel(context, reminder.id);
                            }
                            database.appDao().deleteRemindersForItem(ReminderEntity.TASK, task.id);
                            database.appDao().deleteTask(task);
                        });
                    }
                })
                .show();
    }

    private class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.Holder> {
        private List<TaskEntity> items = new ArrayList<>();

        void submit(List<TaskEntity> tasks) {
            items = tasks;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            TaskEntity task = items.get(position);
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

        @Override public int getItemCount() { return items.size(); }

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
