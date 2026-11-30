package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GiftLocationSelectorTest {
    @Test
    void keepsConfiguredSpacingWhenEnoughCandidatesFit() {
        List<GiftLocationSelector.Candidate> candidates = List.of(
                new GiftLocationSelector.Candidate(0, 0),
                new GiftLocationSelector.Candidate(12, 0),
                new GiftLocationSelector.Candidate(0, 12),
                new GiftLocationSelector.Candidate(12, 12)
        );

        List<Integer> selected = GiftLocationSelector.selectIndices(candidates, 4, 9.0);

        assertEquals(4, selected.size());
        for (int i = 0; i < selected.size(); i++) {
            for (int j = i + 1; j < selected.size(); j++) {
                GiftLocationSelector.Candidate a = candidates.get(selected.get(i));
                GiftLocationSelector.Candidate b = candidates.get(selected.get(j));
                int dx = a.x() - b.x();
                int dz = a.z() - b.z();
                assertTrue(dx * dx + dz * dz >= 81);
            }
        }
    }

    @Test
    void relaxesSpacingInsteadOfFailingWhenAreaIsDense() {
        List<GiftLocationSelector.Candidate> candidates = List.of(
                new GiftLocationSelector.Candidate(0, 0),
                new GiftLocationSelector.Candidate(1, 0),
                new GiftLocationSelector.Candidate(2, 0),
                new GiftLocationSelector.Candidate(3, 0),
                new GiftLocationSelector.Candidate(4, 0),
                new GiftLocationSelector.Candidate(5, 0)
        );

        List<Integer> selected = GiftLocationSelector.selectIndices(candidates, 6, 9.0);

        assertEquals(6, selected.size());
        assertEquals(6L, selected.stream().distinct().count());
    }

    @Test
    void returnsAllAvailablePositionsWhenThereAreTooFew() {
        List<GiftLocationSelector.Candidate> candidates = List.of(
                new GiftLocationSelector.Candidate(1, 2),
                new GiftLocationSelector.Candidate(3, 4)
        );

        assertEquals(2, GiftLocationSelector.selectIndices(candidates, 10, 9.0).size());
    }

    @Test
    void neverSelectsMoreThanRequested() {
        List<GiftLocationSelector.Candidate> candidates = List.of(
                new GiftLocationSelector.Candidate(0, 0),
                new GiftLocationSelector.Candidate(10, 0),
                new GiftLocationSelector.Candidate(20, 0),
                new GiftLocationSelector.Candidate(30, 0)
        );

        List<Integer> selected = GiftLocationSelector.selectIndices(candidates, 2, 5.0);

        assertEquals(2, selected.size());
        assertNotEquals(selected.get(0), selected.get(1));
    }
}
