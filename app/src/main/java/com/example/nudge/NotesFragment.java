package com.example.nudge;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nudge.data.AppDatabase;
import com.example.nudge.data.NoteEntity;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

public class NotesFragment extends Fragment {
    private final NoteAdapter adapter = new NoteAdapter();
    private final SimpleDateFormat dateFormat =
            new SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault());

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
        title.setText(R.string.tab_notes);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        list.setAdapter(adapter);

        AppDatabase.getInstance(requireContext()).appDao().getNotes().observe(
                getViewLifecycleOwner(), notes -> {
                    adapter.submit(notes);
                    empty.setVisibility(notes.isEmpty() ? View.VISIBLE : View.GONE);
                    empty.setText(R.string.empty_notes);
                });
        view.findViewById(R.id.add_button).setOnClickListener(v -> showNoteDialog(null));
    }

    private void showNoteDialog(@Nullable NoteEntity existing) {
        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding / 2, padding, 0);
        EditText title = new EditText(requireContext());
        title.setHint("Title");
        title.setSingleLine(true);
        EditText body = new EditText(requireContext());
        body.setHint("Write your note...");
        body.setMinLines(3);
        if (existing != null) {
            title.setText(existing.title);
            body.setText(existing.body);
        }
        container.addView(title);
        container.addView(body);

        new AlertDialog.Builder(requireContext())
                .setTitle(existing == null ? "Add note" : "Edit note")
                .setView(container)
                .setPositiveButton("Save", (dialog, which) -> {
                    String noteTitle = title.getText().toString().trim();
                    String noteBody = body.getText().toString().trim();
                    if (noteTitle.isEmpty() && noteBody.isEmpty()) return;
                    Executors.newSingleThreadExecutor().execute(() -> {
                        if (existing == null) {
                            AppDatabase.getInstance(requireContext()).appDao()
                                    .insertNote(new NoteEntity(
                                            noteTitle.isEmpty() ? "Untitled" : noteTitle,
                                            noteBody));
                        } else {
                            existing.title = noteTitle.isEmpty() ? "Untitled" : noteTitle;
                            existing.body = noteBody;
                            existing.updatedAt = System.currentTimeMillis();
                            AppDatabase.getInstance(requireContext()).appDao().updateNote(existing);
                        }
                    });
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showOptions(NoteEntity note) {
        new AlertDialog.Builder(requireContext())
                .setItems(new CharSequence[]{"Edit", "Delete"}, (dialog, which) -> {
                    if (which == 0) showNoteDialog(note);
                    else Executors.newSingleThreadExecutor().execute(() ->
                            AppDatabase.getInstance(requireContext()).appDao().deleteNote(note));
                })
                .show();
    }

    private class NoteAdapter extends RecyclerView.Adapter<NoteAdapter.Holder> {
        private List<NoteEntity> items = new ArrayList<>();
        void submit(List<NoteEntity> notes) { items = notes; notifyDataSetChanged(); }

        @NonNull @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_card, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            NoteEntity note = items.get(position);
            holder.title.setText(note.title);
            holder.subtitle.setText((note.body.isEmpty() ? "" : note.body + "\n") +
                    dateFormat.format(note.updatedAt));
            holder.itemView.setOnClickListener(v -> showNoteDialog(note));
            holder.itemView.setOnLongClickListener(v -> {
                showOptions(note);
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
