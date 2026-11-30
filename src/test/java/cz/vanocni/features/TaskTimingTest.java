package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TaskTimingTest {
    @Test
    void autoStartIntervalIsBoundedToOneMinuteThroughSevenDays() {
        assertEquals(1_200L, TaskTiming.autoStartIntervalTicks(Long.MIN_VALUE));
        assertEquals(1_200L, TaskTiming.autoStartIntervalTicks(0L));
        assertEquals(2_400L, TaskTiming.autoStartIntervalTicks(2L));
        assertEquals(10_080L * 1_200L,
                TaskTiming.autoStartIntervalTicks(Long.MAX_VALUE));
    }

    @Test
    void automaticChristmasChatGamesRunEveryTwentyMinutes() {
        assertEquals(24_000L, TaskTiming.chatGameAutoStartIntervalTicks());
        assertEquals(1_200_000L, TaskTiming.chatGameAutoStartIntervalMillis());
    }

    @Test
    void eventDurationIsBoundedToThirtySecondsThroughTwentyFourHours() {
        assertEquals(30, TaskTiming.eventDurationSeconds(Integer.MIN_VALUE));
        assertEquals(300, TaskTiming.eventDurationSeconds(300));
        assertEquals(86_400, TaskTiming.eventDurationSeconds(Integer.MAX_VALUE));
    }

    @Test
    void menuCooldownIsBoundedBeforeConvertingToMilliseconds() {
        assertEquals(0L, TaskTiming.menuCooldownMillis(Long.MIN_VALUE));
        assertEquals(123_000L, TaskTiming.menuCooldownMillis(123L));
        assertEquals(604_800_000L, TaskTiming.menuCooldownMillis(Long.MAX_VALUE));
    }

    @Test
    void chatGameDurationIsBoundedToFifteenSecondsThroughOneHour() {
        assertEquals(15, TaskTiming.chatGameDurationSeconds(Integer.MIN_VALUE));
        assertEquals(75, TaskTiming.chatGameDurationSeconds(75));
        assertEquals(3_600, TaskTiming.chatGameDurationSeconds(Integer.MAX_VALUE));
    }
}
