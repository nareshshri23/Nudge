package com.example.nudge;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.GoalEntity;
import com.example.nudge.data.ReminderEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

public class GoalsFragment extends Fragment {
    private final GoalAdapter adapter = new GoalAdapter();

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
        title.setText(R.string.tab_goals);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        AppDatabase.getInstance(requireContext()).appDao().getGoals().observe(
                getViewLifecycleOwner(), goals -> {
                    adapter.submit(goals);
                    empty.setVisibility(goals.isEmpty() ? View.VISIBLE : View.GONE);
                    empty.setText(R.string.empty_goals);
                });
        view.findViewById(R.id.add_button).setOnClickListener(v -> showGoalDialog(null));
    }

    private void showGoalDialog(@Nullable GoalEntity existing) {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding / 2, padding, 0);
        EditText title = new EditText(requireContext());
        title.setHint("Goal");
        SeekBar progress = new SeekBar(requireContext());
        progress.setMax(100);
        if (existing != null) {
            title.setText(existing.title);
            progress.setProgress(existing.progress);
        }
        container.addView(title);
        container.addView(progress);

        new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? "Add goal" : "Update goal")
                .setView(container)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = title.getText().toString().trim();
                    if (name.isEmpty()) return;
                    int goalProgress = progress.getProgress();
                    android.content.Context context = requireContext().getApplicationContext();
                    androidx.fragment.app.FragmentActivity activity = getActivity();
                    Executors.newSingleThreadExecutor().execute(() -> {
                        if (existing == null) {
                            AppDatabase database = AppDatabase.getInstance(context);
                            GoalEntity goal = new GoalEntity(name);
                            goal.progress = goalProgress;
                            long goalId = database.appDao().insertGoal(goal);
                            GoalEntity saved = database.appDao().getGoal(goalId);
                            if (activity != null) {
                                activity.runOnUiThread(() -> {
                                    if (isAdded()) ReminderEditor.offerGoalReminder(this, saved);
                                });
                            }
                        } else {
                            existing.title = name;
                            existing.progress = goalProgress;
                            AppDatabase.getInstance(context).appDao().updateGoal(existing);
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showOptions(GoalEntity goal) {
        new AlertDialog.Builder(requireContext())
                .setItems(new CharSequence[]{"Edit", getString(R.string.reminders_menu), "Delete"},
                        (dialog, which) -> {
                    if (which == 0) {
                        showGoalDialog(goal);
                    } else if (which == 1) {
                        ReminderEditor.showGoalReminderDialog(this, goal);
                    } else {
                        android.content.Context context = requireContext().getApplicationContext();
                        Executors.newSingleThreadExecutor().execute(() -> {
                            AppDatabase database = AppDatabase.getInstance(context);
                            List<ReminderEntity> reminders = database.appDao()
                                    .getRemindersForItem(ReminderEntity.GOAL, goal.id);
                            for (ReminderEntity reminder : reminders) {
                                ReminderScheduler.cancel(context, reminder.id);
                            }
                            database.appDao().deleteRemindersForItem(ReminderEntity.GOAL, goal.id);
                            database.appDao().deleteGoal(goal);
                        });
                    }
                })
                .show();
    }

    private class GoalAdapter extends RecyclerView.Adapter<GoalAdapter.Holder> {
        private List<GoalEntity> items = new ArrayList<>();
        void submit(List<GoalEntity> goals) { items = goals; notifyDataSetChanged(); }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            GoalEntity goal = items.get(position);
            holder.title.setText(goal.title);
            holder.subtitle.setText(goal.progress + "% complete");
            holder.itemView.setOnClickListener(v -> showGoalDialog(goal));
            holder.itemView.setOnLongClickListener(v -> {
                showOptions(goal);
                return true;
            });
        }

        @Override public int getItemCount() { return items.size(); }

        class Holder extends RecyclerView.ViewHolder {
            final TextView title, subtitle;
            Holder(@NonNull View itemView) {
                super(itemView);
                title = itemView.findViewById(R.id.item_title);
                subtitle = itemView.findViewById(R.id.item_subtitle);
            }
        }
    }
}
