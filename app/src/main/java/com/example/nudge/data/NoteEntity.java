package com.example.nudge.data;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "notes")
public class NoteEntity {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String title;
    public String body;
    public long updatedAt;

    public NoteEntity(String title, String body) {
        this.title = title;
        this.body = body;
        this.updatedAt = System.currentTimeMillis();
    }
}
