package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChatGameManagerTest {
    @Test
    void onlyExplicitChristmasCategoryQuestionsAreAccepted() {
        assertTrue(ChatGameManager.isChristmasTask(Map.of("category", "christmas")));
        assertTrue(ChatGameManager.isChristmasTask(Map.of("category", "CHRISTMAS")));
        assertFalse(ChatGameManager.isChristmasTask(Map.of("category", "minecraft")));
        assertFalse(ChatGameManager.isChristmasTask(Map.of("question", "Kolik je 9 × 9?")));
        assertFalse(ChatGameManager.isChristmasTask(null));
    }
}
