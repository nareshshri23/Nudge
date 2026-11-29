package com.example.nudge.data;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface AppDao {
    @Insert
    long insertTask(TaskEntity task);

    @Update
    void updateTask(TaskEntity task);

    @Delete
    void deleteTask(TaskEntity task);

    @Query("SELECT * FROM tasks ORDER BY completed ASC, createdAt DESC")
    LiveData<List<TaskEntity>> getTasks();

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    TaskEntity getTask(long id);

    @Insert
    long insertGoal(GoalEntity goal);

    @Update
    void updateGoal(GoalEntity goal);

    @Delete
    void deleteGoal(GoalEntity goal);

    @Query("SELECT * FROM goals ORDER BY createdAt DESC")
    LiveData<List<GoalEntity>> getGoals();

    @Query("SELECT * FROM goals WHERE id = :id LIMIT 1")
    GoalEntity getGoal(long id);

    @Insert
    long insertDate(DateEntity date);

    @Update
    void updateDate(DateEntity date);

    @Delete
    void deleteDate(DateEntity date);

    @Query("SELECT * FROM important_dates ORDER BY dateMillis ASC")
    LiveData<List<DateEntity>> getDates();

    @Query("SELECT * FROM important_dates WHERE id = :id LIMIT 1")
    DateEntity getDate(long id);

    @Insert
    long insertReminder(ReminderEntity reminder);

    @Update
    void updateReminder(ReminderEntity reminder);

    @Delete
    void deleteReminder(ReminderEntity reminder);

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    ReminderEntity getReminder(long id);

    @Query("SELECT * FROM reminders WHERE itemType = :itemType AND itemId = :itemId")
    List<ReminderEntity> getRemindersForItem(String itemType, long itemId);

    @Query("SELECT * FROM reminders")
    List<ReminderEntity> getAllReminders();

    @Query("DELETE FROM reminders WHERE itemType = :itemType AND itemId = :itemId")
    void deleteRemindersForItem(String itemType, long itemId);

    @Insert
    long insertNote(NoteEntity note);

    @Update
    void updateNote(NoteEntity note);

    @Delete
    void deleteNote(NoteEntity note);

    @Query("SELECT * FROM notes ORDER BY updatedAt DESC")
    LiveData<List<NoteEntity>> getNotes();
}
