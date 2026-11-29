package com.example.nudge;

import static org.junit.Assert.assertEquals;

import com.example.nudge.data.ReminderEntity;

import org.junit.Test;

import java.util.Calendar;

public class ReminderSchedulerTest {
    @Test
    public void dailyReminderMovesToNextLocalDayWhenTodaysTimePassed() {
        Calendar after = calendar(2026, Calendar.MARCH, 3, 18, 0);
        ReminderEntity reminder = new ReminderEntity(
                ReminderEntity.GOAL,
                1,
                after.getTimeInMillis(),
                after.getTimeInMillis(),
                ReminderEntity.DAILY,
                0,
                0,
                0,
                17,
                30);

        Calendar expected = calendar(2026, Calendar.MARCH, 4, 17, 30);
        assertEquals(
                expected.getTimeInMillis(),
                ReminderScheduler.nextTrigger(reminder, after.getTimeInMillis()));
    }

    @Test
    public void weeklyReminderChoosesNextSelectedWeekday() {
        Calendar after = calendar(2026, Calendar.MARCH, 1, 18, 0);
        int mondayMask = 1 << (Calendar.MONDAY - Calendar.SUNDAY);
        ReminderEntity reminder = new ReminderEntity(
                ReminderEntity.GOAL,
                1,
                after.getTimeInMillis(),
                after.getTimeInMillis(),
                ReminderEntity.WEEKLY,
                mondayMask,
                0,
                0,
                9,
                0);

        Calendar expected = calendar(2026, Calendar.MARCH, 2, 9, 0);
        assertEquals(
                expected.getTimeInMillis(),
                ReminderScheduler.nextTrigger(reminder, after.getTimeInMillis()));
    }

    @Test
    public void yearlyDateReminderUsesSelectedLeadDaysAndTime() {
        Calendar event = calendar(2026, Calendar.APRIL, 5, 12, 0);
        Calendar after = calendar(2026, Calendar.APRIL, 4, 10, 0);
        ReminderEntity reminder = new ReminderEntity(
                ReminderEntity.DATE,
                1,
                event.getTimeInMillis(),
                event.getTimeInMillis(),
                ReminderEntity.YEARLY,
                0,
                1,
                0,
                17,
                0);

        Calendar expected = calendar(2026, Calendar.APRIL, 4, 17, 0);
        assertEquals(
                expected.getTimeInMillis(),
                ReminderScheduler.nextTrigger(reminder, after.getTimeInMillis()));
    }

    @Test
    public void yearlyDateReminderSupportsCustomLeadDaysBeyondOneYear() {
        Calendar event = calendar(2026, Calendar.APRIL, 5, 12, 0);
        Calendar after = calendar(2026, Calendar.APRIL, 4, 10, 0);
        ReminderEntity reminder = new ReminderEntity(
                ReminderEntity.DATE,
                1,
                event.getTimeInMillis(),
                event.getTimeInMillis(),
                ReminderEntity.YEARLY,
                0,
                400,
                0,
                17,
                0);

        Calendar expected = calendar(2028, Calendar.APRIL, 5, 17, 0);
        expected.add(Calendar.DAY_OF_YEAR, -400);
        assertEquals(
                expected.getTimeInMillis(),
                ReminderScheduler.nextTrigger(reminder, after.getTimeInMillis()));
    }

    private static Calendar calendar(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month, day, hour, minute, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar;
    }
}
