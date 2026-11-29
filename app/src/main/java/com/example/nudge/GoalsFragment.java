package com.example.nudge;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.GoalEntity;
import com.example.nudge.data.ReminderEntity;

import java.util.ArrayList;
import java.util.List;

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
        android.content.Context context = requireContext();
        LinearLayout container = EntryDialog.createContent(
                context, "GOAL", "Keep your bigger intention visible and track your progress.");
        EditText title = EntryDialog.addInput(container, context, "What are you working toward?");
        title.setSingleLine(true);

        TextView typeLabel = new TextView(context);
        typeLabel.setText(R.string.goal_type);
        typeLabel.setTextColor(context.getColor(R.color.text_primary));
        typeLabel.setTextSize(14);
        LinearLayout.LayoutParams typeLabelParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        typeLabelParams.topMargin = EntryDialog.dp(context, 16);
        container.addView(typeLabel, typeLabelParams);

        RadioGroup goalType = new RadioGroup(context);
        goalType.setOrientation(RadioGroup.HORIZONTAL);
        RadioButton shortTerm = new RadioButton(context);
        shortTerm.setId(View.generateViewId());
        shortTerm.setText(R.string.goal_short_term);
        RadioButton longTerm = new RadioButton(context);
        longTerm.setId(View.generateViewId());
        longTerm.setText(R.string.goal_long_term);
        goalType.addView(shortTerm, new RadioGroup.LayoutParams(
                0, RadioGroup.LayoutParams.WRAP_CONTENT, 1));
        goalType.addView(longTerm, new RadioGroup.LayoutParams(
                0, RadioGroup.LayoutParams.WRAP_CONTENT, 1));
        EntryDialog.setMutedSurface(goalType, context);
        int typePadding = EntryDialog.dp(context, 8);
        goalType.setPadding(typePadding, typePadding / 2, typePadding, typePadding / 2);
        LinearLayout.LayoutParams goalTypeParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        goalTypeParams.topMargin = EntryDialog.dp(context, 8);
        container.addView(goalType, goalTypeParams);

        SeekBar progress = new SeekBar(requireContext());
        progress.setMax(100);
        TextView progressLabel = new TextView(context);
        progressLabel.setTextColor(context.getColor(R.color.text_primary));
        progressLabel.setTextSize(14);
        progressLabel.setText("Progress");
        TextView progressValue = new TextView(context);
        progressValue.setTextColor(context.getColor(R.color.primary));
        progressValue.setTextSize(14);
        progressValue.setTypeface(progressValue.getTypeface(), android.graphics.Typeface.BOLD);
        LinearLayout progressHeader = new LinearLayout(context);
        progressHeader.setGravity(android.view.Gravity.CENTER_VERTICAL);
        progressHeader.addView(progressLabel, new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        progressHeader.addView(progressValue);

        LinearLayout progressContent = new LinearLayout(context);
        progressContent.setOrientation(LinearLayout.VERTICAL);
        int progressPadding = EntryDialog.dp(context, 14);
        progressContent.setPadding(progressPadding, progressPadding, progressPadding, progressPadding);
        EntryDialog.setMutedSurface(progressContent, context);
        progressContent.addView(progressHeader);
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        progressParams.topMargin = EntryDialog.dp(context, 18);
        container.addView(progressContent, progressParams);
        LinearLayout.LayoutParams seekBarParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        seekBarParams.topMargin = EntryDialog.dp(context, 6);
        progressContent.addView(progress, seekBarParams);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(
                context.getColor(R.color.primary)));
        progress.setThumbTintList(android.content.res.ColorStateList.valueOf(
                context.getColor(R.color.primary)));

        progress.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int value, boolean fromUser) {
                progressValue.setText(value + "%");
            }

            @Override public void onStartTrackingTouch(SeekBar seekBar) { }
            @Override public void onStopTrackingTouch(SeekBar seekBar) { }
        });
        if (existing != null && GoalEntity.LONG_TERM.equals(existing.goalType)) {
            longTerm.setChecked(true);
        } else {
            shortTerm.setChecked(true);
        }
        if (existing != null) {
            title.setText(existing.title);
            progress.setProgress(existing.progress);
        }
        progressValue.setText(progress.getProgress() + "%");

        new MaterialAlertDialogBuilder(context)
                .setTitle(existing == null ? "Add goal" : "Update goal")
                .setView(container)
                .setPositiveButton("Save", (dialog, which) -> {
                    String name = title.getText().toString().trim();
                    if (name.isEmpty()) return;
                    int goalProgress = progress.getProgress();
                    String selectedGoalType = longTerm.isChecked()
                            ? GoalEntity.LONG_TERM : GoalEntity.SHORT_TERM;
                    android.content.Context appContext = requireContext().getApplicationContext();
                    androidx.fragment.app.FragmentActivity activity = getActivity();
                    AppExecutors.executeDatabaseTask(() -> {
                        if (existing == null) {
                            AppDatabase database = AppDatabase.getInstance(appContext);
                            GoalEntity goal = new GoalEntity(name);
                            goal.progress = goalProgress;
                            goal.goalType = selectedGoalType;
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
                            existing.goalType = selectedGoalType;
                            AppDatabase.getInstance(appContext).appDao().updateGoal(existing);
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showOptions(GoalEntity goal) {
        new MaterialAlertDialogBuilder(requireContext())
                .setItems(new CharSequence[]{"Edit", getString(R.string.reminders_menu), "Delete"},
                        (dialog, which) -> {
                    if (which == 0) {
                        showGoalDialog(goal);
                    } else if (which == 1) {
                        ReminderEditor.showGoalReminderDialog(this, goal);
                    } else {
                        android.content.Context context = requireContext().getApplicationContext();
                        AppExecutors.executeDatabaseTask(() -> {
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
            int typeString = GoalEntity.LONG_TERM.equals(goal.goalType)
                    ? R.string.goal_long_term : R.string.goal_short_term;
            holder.subtitle.setText(getString(typeString) + " · " + goal.progress + "% complete");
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
