package com.example.nudge.data;

import androidx.room.Entity;
import androidx.room.ColumnInfo;
import androidx.room.PrimaryKey;

@Entity(tableName = "tasks")
public class TaskEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String title;
    public boolean completed;
    public long createdAt;
    @ColumnInfo(defaultValue = "0")
    public long dueAtMillis;

    public TaskEntity(String title) {
        this.title = title;
        this.completed = false;
        this.createdAt = System.currentTimeMillis();
        this.dueAtMillis = 0;
    }
}
