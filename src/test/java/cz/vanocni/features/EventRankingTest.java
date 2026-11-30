package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventRankingTest {
    private static final UUID FIRST = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID SECOND = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID THIRD = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @Test
    void pointsTakePriorityOverFirstScoreOrder() {
        Map<UUID, Integer> scores = Map.of(FIRST, 2, SECOND, 5, THIRD, 3);
        Map<UUID, Long> order = Map.of(FIRST, 0L, SECOND, 2L, THIRD, 1L);

        assertEquals(List.of(SECOND, THIRD, FIRST), EventRanking.rank(scores, order));
    }

    @Test
    void equalScoresRewardThePlayerWhoScoredFirst() {
        Map<UUID, Integer> scores = Map.of(FIRST, 4, SECOND, 4, THIRD, 4);
        Map<UUID, Long> order = Map.of(FIRST, 2L, SECOND, 0L, THIRD, 1L);

        assertEquals(List.of(SECOND, THIRD, FIRST), EventRanking.rank(scores, order));
    }

    @Test
    void missingOrderUsesStableUuidAsFinalTieBreaker() {
        Map<UUID, Integer> scores = new HashMap<>();
        scores.put(THIRD, 1);
        scores.put(SECOND, 1);
        scores.put(FIRST, 1);

        assertEquals(List.of(FIRST, SECOND, THIRD), EventRanking.rank(scores, Map.of()));
    }

    @Test
    void emptyScoresProduceNoWinner() {
        assertEquals(List.of(), EventRanking.rank(Map.of(), Map.of()));
    }
}
