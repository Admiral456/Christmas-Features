package cz.vanocni.features;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Deterministic event ranking: points first, then the order in which a player
 * first scored, then UUID as a stable final tie-breaker.
 */
final class EventRanking {
    private EventRanking() {
    }

    static List<UUID> rank(Map<UUID, Integer> scores, Map<UUID, Long> firstScoreOrder) {
        if (scores == null || scores.isEmpty()) return List.of();

        Comparator<Map.Entry<UUID, Integer>> comparator = Comparator
                .comparingInt((Map.Entry<UUID, Integer> entry) -> entry.getValue()).reversed()
                .thenComparingLong(entry -> firstScoreOrder == null
                        ? Long.MAX_VALUE
                        : firstScoreOrder.getOrDefault(entry.getKey(), Long.MAX_VALUE))
                .thenComparing(entry -> entry.getKey().toString());

        return scores.entrySet().stream()
                .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                .sorted(comparator)
                .map(Map.Entry::getKey)
                .toList();
    }
}
