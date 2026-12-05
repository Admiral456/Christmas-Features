package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WinterBiomeSignatureTest {
    @Test
    void changingTargetBiomeChangesSignature() {
        String first = WinterBiomeSignature.create("SNOWY_PLAINS", "world-uuid-1");
        String second = WinterBiomeSignature.create("SNOWY_TAIGA", "world-uuid-1");
        assertNotEquals(first, second);
    }

    @Test
    void changingWorldIdentityChangesSignature() {
        String first = WinterBiomeSignature.create("SNOWY_PLAINS", "overworld-uuid");
        String second = WinterBiomeSignature.create("SNOWY_PLAINS", "another-overworld-uuid");
        assertNotEquals(first, second);
    }

    @Test
    void allBiomesModeHasANewMarkerVersionToReprocessExistingChunks() {
        assertTrue(WinterBiomeSignature.create("SNOWY_PLAINS", "world")
                .startsWith("winter-biome-v5-all-biomes:"));
    }

    @Test
    void externalManagerMarkerCannotMatchInternalConversionSignature() {
        String current = WinterBiomeSignature.create("SNOWY_PLAINS", "world-uuid-1");
        assertNotEquals(WinterBiomeSignature.EXTERNAL_MANAGED, current);
    }
}
