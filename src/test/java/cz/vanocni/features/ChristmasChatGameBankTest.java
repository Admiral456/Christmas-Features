package cz.vanocni.features;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChristmasChatGameBankTest {
    @Test
    void bundledChatGameBankContainsOnlyChristmasQuestions() throws Exception {
        try (InputStream stream = ChristmasChatGameBankTest.class.getResourceAsStream("/config.yml")) {
            assertTrue(stream != null, "Default config.yml must be on the test classpath.");
            YamlConfiguration config = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(stream, StandardCharsets.UTF_8));

            List<Map<?, ?>> tasks = config.getMapList("chatgames.tasks");
            assertEquals(29, tasks.size(), "The bundled question bank should contain 29 Christmas questions.");
            assertTrue(tasks.stream().allMatch(ChatGameManager::isChristmasTask),
                    "Every default question must be explicitly categorized as Christmas.");
            assertTrue(tasks.stream().allMatch(task -> task.get("question") != null
                            && task.get("answer") != null),
                    "Every Christmas question needs a prompt and an answer.");
        }
    }
}
