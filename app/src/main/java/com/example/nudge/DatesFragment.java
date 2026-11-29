package com.example.nudge;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.DateEntity;
import com.example.nudge.data.ReminderEntity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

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
        LinearLayout content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        content.setPadding(padding, padding / 2, padding, 0);
        EditText name = new EditText(requireContext());
        name.setHint("Name");
        if (existing != null) name.setText(existing.title);
        content.addView(name);
        CheckBox annual = new CheckBox(context);
        annual.setText(R.string.repeat_annually);
        annual.setChecked(existing != null && existing.annual);
        content.addView(annual);

        Calendar calendar = Calendar.getInstance();
        if (existing != null) calendar.setTimeInMillis(existing.dateMillis);

        new AlertDialog.Builder(requireContext())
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
                                Executors.newSingleThreadExecutor().execute(() -> {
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
        new AlertDialog.Builder(requireContext())
                .setItems(new CharSequence[]{"Edit", getString(R.string.reminders_menu), "Delete"},
                        (dialog, which) -> {
                    if (which == 0) {
                        showDateDialog(date);
                    } else if (which == 1) {
                        ReminderEditor.showDateReminderDialog(this, date);
                    } else {
                        android.content.Context context = requireContext().getApplicationContext();
                        Executors.newSingleThreadExecutor().execute(() -> {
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
