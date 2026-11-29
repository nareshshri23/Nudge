package com.example.nudge.data;

import androidx.annotation.NonNull;
import androidx.room.Entity;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "reminders",
        indices = {@Index(value = {"itemType", "itemId"})}
)
public class ReminderEntity {
    public static final String TASK = "task";
    public static final String GOAL = "goal";
    public static final String DATE = "date";

    public static final String ONCE = "once";
    public static final String DAILY = "daily";
    public static final String WEEKLY = "weekly";
    public static final String YEARLY = "yearly";
    public static final int MAX_LEAD_DAYS = 3650;

    @PrimaryKey(autoGenerate = true)
    public long id;

    @NonNull
    public String itemType;
    public long itemId;
    public long eventAtMillis;
    public long triggerAtMillis;

    @NonNull
    public String repeatType;
    public int daysMask;
    public int leadDays;
    public int leadMinutes;
    public int hourOfDay;
    public int minute;

    public ReminderEntity(@NonNull String itemType, long itemId, long eventAtMillis,
                          long triggerAtMillis, @NonNull String repeatType, int daysMask,
                          int leadDays, int leadMinutes, int hourOfDay, int minute) {
        this.itemType = itemType;
        this.itemId = itemId;
        this.eventAtMillis = eventAtMillis;
        this.triggerAtMillis = triggerAtMillis;
        this.repeatType = repeatType;
        this.daysMask = daysMask;
        this.leadDays = leadDays;
        this.leadMinutes = leadMinutes;
        this.hourOfDay = hourOfDay;
        this.minute = minute;
    }
}
