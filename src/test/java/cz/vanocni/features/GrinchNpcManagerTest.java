package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GrinchNpcManagerTest {
    @Test
    void matchesTheConfiguredMythicInternalNameCaseInsensitively() {
        assertTrue(GrinchNpcManager.isGrinchMobId("ChristmasGrinch"));
        assertTrue(GrinchNpcManager.isGrinchMobId("christmasgrinch"));
        assertTrue(GrinchNpcManager.isGrinchMobId(" ChristmasGrinch "));
    }

    @Test
    void rejectsUnrelatedOrEmptyMythicMobIds() {
        assertFalse(GrinchNpcManager.isGrinchMobId(null));
        assertFalse(GrinchNpcManager.isGrinchMobId(""));
        assertFalse(GrinchNpcManager.isGrinchMobId("ChristmasYeti"));
        assertFalse(GrinchNpcManager.isGrinchMobId("Grinch"));
    }
}
