package com.example.nudge.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "goals")
public class GoalEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String title;
    public int progress;
    public long createdAt;

    public GoalEntity(String title) {
        this.title = title;
        this.progress = 0;
        this.createdAt = System.currentTimeMillis();
    }
}
