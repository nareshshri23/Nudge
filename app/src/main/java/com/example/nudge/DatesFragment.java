package com.example.nudge;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.checkbox.MaterialCheckBox;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.DateEntity;
import com.example.nudge.data.ReminderEntity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class DatesFragment extends Fragment {
    private final DateAdapter adapter = new DateAdapter();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault());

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
        title.setText(R.string.tab_dates);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        AppDatabase.getInstance(requireContext()).appDao().getDates().observe(
                getViewLifecycleOwner(), dates -> {
                    adapter.submit(dates);
                    empty.setVisibility(dates.isEmpty() ? View.VISIBLE : View.GONE);
                    empty.setText(R.string.empty_dates);
                });
        view.findViewById(R.id.add_button).setOnClickListener(v -> showDateDialog(null));
    }

    private void showDateDialog(@Nullable DateEntity existing) {
        android.content.Context context = requireContext();
        LinearLayout content = EntryDialog.createContent(
                context, "IMPORTANT DATE", "Remember the moments and milestones that matter.");
        EditText name = EntryDialog.addInput(content, context, "What should we remember?");
        name.setSingleLine(true);
        if (existing != null) name.setText(existing.title);

        MaterialCheckBox annual = new MaterialCheckBox(context);
        annual.setText(R.string.repeat_annually);
        annual.setTextColor(context.getColor(R.color.text_primary));
        annual.setChecked(existing != null && existing.annual);
        LinearLayout annualRow = new LinearLayout(context);
        annualRow.setOrientation(LinearLayout.VERTICAL);
        int annualPadding = EntryDialog.dp(context, 12);
        annualRow.setPadding(annualPadding, annualPadding / 2, annualPadding, annualPadding / 2);
        EntryDialog.setMutedSurface(annualRow, context);
        annualRow.addView(annual);
        TextView annualHint = new TextView(context);
        annualHint.setText("Keep this date on your calendar each year.");
        annualHint.setTextColor(context.getColor(R.color.text_muted));
        annualHint.setTextSize(12);
        LinearLayout.LayoutParams annualHintParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        annualHintParams.leftMargin = EntryDialog.dp(context, 36);
        annualRow.addView(annualHint, annualHintParams);
        LinearLayout.LayoutParams annualParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        annualParams.topMargin = EntryDialog.dp(context, 14);
        content.addView(annualRow, annualParams);

        Calendar calendar = Calendar.getInstance();
        if (existing != null) calendar.setTimeInMillis(existing.dateMillis);

        new MaterialAlertDialogBuilder(context)
                .setTitle(existing == null ? "Add date" : "Edit date")
                .setView(content)
                .setPositiveButton("Choose date", (dialog, which) -> {
                    String title = name.getText().toString().trim();
                    if (title.isEmpty()) return;
                    boolean repeatsAnnually = annual.isChecked();
                    DatePickerDialog datePicker = new DatePickerDialog(
                            requireContext(),
                            (picker, year, month, day) -> {
                                Calendar chosen = Calendar.getInstance();
                                chosen.set(year, month, day, 12, 0, 0);
                                chosen.set(Calendar.MILLISECOND, 0);
                                AppExecutors.executeDatabaseTask(() -> {
                                    if (existing == null) {
                                        AppDatabase database = AppDatabase.getInstance(context);
                                        DateEntity newDate = new DateEntity(title, chosen.getTimeInMillis());
                                        newDate.annual = repeatsAnnually;
                                        long dateId = database.appDao().insertDate(newDate);
                                        DateEntity saved = database.appDao().getDate(dateId);
                                        androidx.fragment.app.FragmentActivity activity = getActivity();
                                        if (activity != null) {
                                            activity.runOnUiThread(() -> {
                                                if (isAdded()) ReminderEditor.offerDateReminder(this, saved);
                                            });
                                        }
                                    } else {
                                        existing.title = title;
                                        existing.dateMillis = chosen.getTimeInMillis();
                                        existing.annual = repeatsAnnually;
                                        AppDatabase.getInstance(context).appDao().updateDate(existing);
                                        ReminderEditor.refreshDateReminders(context, existing);
                                    }
                                });
                            },
                            calendar.get(Calendar.YEAR),
                            calendar.get(Calendar.MONTH),
                            calendar.get(Calendar.DAY_OF_MONTH));
                    datePicker.show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showOptions(DateEntity date) {
        new MaterialAlertDialogBuilder(requireContext())
                .setItems(new CharSequence[]{"Edit", getString(R.string.reminders_menu), "Delete"},
                        (dialog, which) -> {
                    if (which == 0) {
                        showDateDialog(date);
                    } else if (which == 1) {
                        ReminderEditor.showDateReminderDialog(this, date);
                    } else {
                        android.content.Context context = requireContext().getApplicationContext();
                        AppExecutors.executeDatabaseTask(() -> {
                            AppDatabase database = AppDatabase.getInstance(context);
                            List<ReminderEntity> reminders = database.appDao()
                                    .getRemindersForItem(ReminderEntity.DATE, date.id);
                            for (ReminderEntity reminder : reminders) {
                                ReminderScheduler.cancel(context, reminder.id);
                            }
                            database.appDao().deleteRemindersForItem(ReminderEntity.DATE, date.id);
                            database.appDao().deleteDate(date);
                        });
                    }
                })
                .show();
    }

    private class DateAdapter extends RecyclerView.Adapter<DateAdapter.Holder> {
        private List<DateEntity> items = new ArrayList<>();
        void submit(List<DateEntity> dates) { items = dates; notifyDataSetChanged(); }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            DateEntity date = items.get(position);
            holder.title.setText(date.title);
            holder.subtitle.setText(dateFormat.format(date.dateMillis));
            holder.itemView.setOnClickListener(v -> showDateDialog(date));
            holder.itemView.setOnLongClickListener(v -> {
                showOptions(date);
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
