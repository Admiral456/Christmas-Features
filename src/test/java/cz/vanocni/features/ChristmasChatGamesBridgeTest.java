package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ChristmasChatGamesBridgeTest {
    @Test
    void matchesCzechAnswersWithoutDiacritics() {
        assertEquals(ChristmasChatGamesBridge.normalizeAnswer("svatá Barbora"),
                ChristmasChatGamesBridge.normalizeAnswer("svata barbora"));
    }

    @Test
    void normalizesRepeatedWhitespaceAndPunctuation() {
        assertEquals(ChristmasChatGamesBridge.normalizeAnswer("Jakub Jan Ryba"),
                ChristmasChatGamesBridge.normalizeAnswer("  JAKUB   JAN RYBA! "));
    }

    @Test
    void normalizesUnicodeComposedAndDecomposedText() {
        assertEquals(ChristmasChatGamesBridge.normalizeAnswer("Tříkrálová koleda"),
                ChristmasChatGamesBridge.normalizeAnswer("Tříkrálová koleda"));
    }

    @Test
    void acceptsExcellentCratesKeyIdsWithCzechDiacritics() {
        assertEquals(Optional.of("diamond_klíč"),
                ChristmasChatGamesBridge.findUniqueKeyId(
                        Map.of("diamond_klíč", "<bold><blue>Diamond key"), "Diamond Key"));
    }
}
