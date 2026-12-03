package cz.vanocni.features;

import org.junit.jupiter.api.Test;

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
}
