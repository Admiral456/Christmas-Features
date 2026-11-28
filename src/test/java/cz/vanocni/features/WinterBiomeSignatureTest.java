package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WinterBiomeSignatureTest {
    @Test
    void listOrderCaseAndWhitespaceDoNotChangeSignature() {
        String first = WinterBiomeSignature.create(
                "SNOWY_PLAINS",
                List.of("world", "world_nether"),
                List.of("MEADOW", "GROVE", "FROZEN_PEAKS")
        );
        String reordered = WinterBiomeSignature.create(
                " snowy_plains ",
                List.of(" WORLD_NETHER ", "WORLD", "world"),
                List.of("frozen_peaks", " grove ", "meadow")
        );

        assertEquals(first, reordered);
    }

    @Test
    void changingTargetBiomeChangesSignature() {
        String first = signature("SNOWY_PLAINS", List.of("world"), List.of("GROVE"));
        String second = signature("SNOWY_TAIGA", List.of("world"), List.of("GROVE"));
        assertNotEquals(first, second);
    }

    @Test
    void changingWorldScopeChangesSignature() {
        String first = signature("SNOWY_PLAINS", List.of("world"), List.of("GROVE"));
        String second = signature("SNOWY_PLAINS", List.of("world", "world_nether"), List.of("GROVE"));
        assertNotEquals(first, second);
    }

    @Test
    void changingPreservedBiomeListChangesSignature() {
        String first = signature("SNOWY_PLAINS", List.of("world"), List.of("GROVE"));
        String second = signature("SNOWY_PLAINS", List.of("world"), List.of("GROVE", "MEADOW"));
        assertNotEquals(first, second);
    }

    @Test
    void externalManagerMarkerCannotMatchInternalConversionSignature() {
        String current = signature("SNOWY_PLAINS", List.of("world"), List.of("GROVE"));
        assertNotEquals(WinterBiomeSignature.EXTERNAL_MANAGED, current);
    }

    private String signature(String biome, List<String> worlds, List<String> preserved) {
        return WinterBiomeSignature.create(biome, worlds, preserved);
    }
}
