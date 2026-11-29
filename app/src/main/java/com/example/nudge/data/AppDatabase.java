package com.example.nudge.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.migration.Migration;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.sqlite.db.SupportSQLiteDatabase;

@Database(
        entities = {
                TaskEntity.class,
                GoalEntity.class,
                DateEntity.class,
                NoteEntity.class,
                ReminderEntity.class
        },
        version = 3,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    private static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL(
                    "ALTER TABLE tasks ADD COLUMN dueAtMillis INTEGER NOT NULL DEFAULT 0");
            database.execSQL(
                    "ALTER TABLE important_dates ADD COLUMN annual INTEGER NOT NULL DEFAULT 0");
            database.execSQL(
                    "CREATE TABLE IF NOT EXISTS reminders (" +
                            "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                            "itemType TEXT NOT NULL, " +
                            "itemId INTEGER NOT NULL, " +
                            "eventAtMillis INTEGER NOT NULL, " +
                            "triggerAtMillis INTEGER NOT NULL, " +
                            "repeatType TEXT NOT NULL, " +
                            "daysMask INTEGER NOT NULL, " +
                            "leadDays INTEGER NOT NULL, " +
                            "leadMinutes INTEGER NOT NULL, " +
                            "hourOfDay INTEGER NOT NULL, " +
                            "minute INTEGER NOT NULL)");
            database.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_reminders_itemType_itemId " +
                            "ON reminders (itemType, itemId)");
        }
    };

    private static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(SupportSQLiteDatabase database) {
            database.execSQL(
                    "ALTER TABLE goals ADD COLUMN goalType TEXT NOT NULL DEFAULT 'short_term'");
        }
    };

    private static volatile AppDatabase instance;

    public abstract AppDao appDao();

    public static AppDatabase getInstance(Context context) {
        if (instance == null) {
            synchronized (AppDatabase.class) {
                if (instance == null) {
                    instance = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "stay_on_target.db"
                            )
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return instance;
    }
}
