package com.example.nudge.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "important_dates")
public class DateEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String title;
    public long dateMillis;
    public long createdAt;

    public DateEntity(String title, long dateMillis) {
        this.title = title;
        this.dateMillis = dateMillis;
        this.createdAt = System.currentTimeMillis();
    }
}
