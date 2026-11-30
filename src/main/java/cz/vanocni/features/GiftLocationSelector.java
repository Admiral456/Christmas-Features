package cz.vanocni.features;

import java.util.ArrayList;
import java.util.List;

/**
 * Pure coordinate selector for event collectibles. Candidate order can be
 * randomized by the caller; this class only guarantees uniqueness and spacing.
 */
final class GiftLocationSelector {
    private GiftLocationSelector() {
    }

    static List<Integer> selectIndices(List<Candidate> candidates, int desiredCount,
                                       double requestedSpacing) {
        if (candidates == null || candidates.isEmpty() || desiredCount <= 0) return List.of();

        double spacing = Math.max(0.0, requestedSpacing);
        double[] attempts = {
                spacing,
                Math.max(4.0, spacing * 0.75),
                Math.max(2.0, spacing * 0.5),
                0.0
        };

        for (double currentSpacing : attempts) {
            List<Integer> selected = selectAtSpacing(candidates, desiredCount, currentSpacing);
            if (selected.size() >= desiredCount || currentSpacing == 0.0) return selected;
        }
        return List.of();
    }

    private static List<Integer> selectAtSpacing(List<Candidate> candidates, int desiredCount,
                                                 double spacing) {
        List<Integer> selected = new ArrayList<>();
        double minimumSquared = spacing * spacing;
        for (int index = 0; index < candidates.size(); index++) {
            Candidate candidate = candidates.get(index);
            if (candidate == null) continue;

            boolean crowded = false;
            for (int selectedIndex : selected) {
                Candidate existing = candidates.get(selectedIndex);
                int dx = existing.x() - candidate.x();
                int dz = existing.z() - candidate.z();
                if ((double) dx * dx + (double) dz * dz < minimumSquared) {
                    crowded = true;
                    break;
                }
            }

            if (!crowded) selected.add(index);
            if (selected.size() >= desiredCount) break;
        }
        return selected;
    }

    record Candidate(int x, int z) {
    }
}
