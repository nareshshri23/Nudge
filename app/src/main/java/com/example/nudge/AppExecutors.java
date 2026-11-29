package com.example.nudge;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class AppExecutors {
    private static final ExecutorService DATABASE_EXECUTOR =
            Executors.newSingleThreadExecutor();

    private AppExecutors() {
    }

    static void executeDatabaseTask(Runnable task) {
        DATABASE_EXECUTOR.execute(task);
    }
}
