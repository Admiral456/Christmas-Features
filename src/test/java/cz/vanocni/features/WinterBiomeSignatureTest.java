package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WinterBiomeSignatureTest {
    @Test
    void listOrderCaseAndWhitespaceDoNotChangeSignature() {
        String first = WinterBiomeSignature.create(
                "SNOWY_PLAINS",
                "world-uuid-1",
                List.of("MEADOW", "GROVE", "FROZEN_PEAKS"),
                List.of("world", "world_nether")
        );
        String reordered = WinterBiomeSignature.create(
                " snowy_plains ",
                " WORLD-UUID-1 ",
                List.of("frozen_peaks", " grove ", "meadow"),
                List.of(" WORLD_NETHER ", "WORLD")
        );

        assertEquals(first, reordered);
    }

    @Test
    void changingTargetBiomeChangesSignature() {
        String first = signature("SNOWY_PLAINS", "world-uuid-1", List.of("GROVE"));
        String second = signature("SNOWY_TAIGA", "world-uuid-1", List.of("GROVE"));
        assertNotEquals(first, second);
    }

    @Test
    void changingWorldIdentityChangesOnlyThatWorldSignature() {
        String first = signature("SNOWY_PLAINS", "overworld-uuid", List.of("GROVE"));
        String second = signature("SNOWY_PLAINS", "nether-uuid", List.of("GROVE"));
        assertNotEquals(first, second);
    }

    @Test
    void changingPreservedBiomeListChangesSignature() {
        String first = signature("SNOWY_PLAINS", "world-uuid-1", List.of("GROVE"));
        String second = signature("SNOWY_PLAINS", "world-uuid-1", List.of("GROVE", "MEADOW"));
        assertNotEquals(first, second);
    }

    @Test
    void changingSelectedWorldSetChangesSignature() {
        String first = signature("SNOWY_PLAINS", "world-uuid-1", List.of("GROVE"),
                List.of("world"));
        String second = signature("SNOWY_PLAINS", "world-uuid-1", List.of("GROVE"),
                List.of("world", "world_nether"));
        assertNotEquals(first, second);
    }

    @Test
    void externalManagerMarkerCannotMatchInternalConversionSignature() {
        String current = signature("SNOWY_PLAINS", "world-uuid-1", List.of("GROVE"));
        assertNotEquals(WinterBiomeSignature.EXTERNAL_MANAGED, current);
    }

    private String signature(String biome, String worldId, List<String> preserved) {
        return signature(biome, worldId, preserved, List.of("world"));
    }

    private String signature(String biome, String worldId, List<String> preserved, List<String> worlds) {
        return WinterBiomeSignature.create(biome, worldId, preserved, worlds);
    }
}
