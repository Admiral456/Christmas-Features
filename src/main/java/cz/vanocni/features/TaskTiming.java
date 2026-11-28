package cz.vanocni.features;

/**
 * Bounds scheduler values read from administrator-editable YAML.
 */
final class TaskTiming {
    static final long MAX_AUTO_START_INTERVAL_MINUTES = 10_080L; // Seven days.
    static final int MAX_EVENT_DURATION_SECONDS = 86_400; // 24 hours.
    static final int MAX_CHATGAME_DURATION_SECONDS = 3_600; // One hour.

    private TaskTiming() {
    }

    static long autoStartIntervalTicks(long configuredMinutes) {
        long minutes = Math.max(1L, Math.min(MAX_AUTO_START_INTERVAL_MINUTES, configuredMinutes));
        return minutes * 60L * 20L;
    }

    static int eventDurationSeconds(int configuredSeconds) {
        return Math.max(30, Math.min(MAX_EVENT_DURATION_SECONDS, configuredSeconds));
    }

    static int chatGameDurationSeconds(int configuredSeconds) {
        return Math.max(15, Math.min(MAX_CHATGAME_DURATION_SECONDS, configuredSeconds));
    }
}
