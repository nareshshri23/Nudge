package com.example.nudge.data;

import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.PrimaryKey;
import androidx.annotation.NonNull;

@Entity(tableName = "goals")
public class GoalEntity {
    public static final String SHORT_TERM = "short_term";
    public static final String LONG_TERM = "long_term";

    @PrimaryKey(autoGenerate = true)
    public long id;
    public String title;
    public int progress;
    public long createdAt;
    @NonNull
    @ColumnInfo(defaultValue = "'short_term'")
    public String goalType;

    public GoalEntity(String title) {
        this.title = title;
        this.progress = 0;
        this.createdAt = System.currentTimeMillis();
        this.goalType = SHORT_TERM;
    }
}
