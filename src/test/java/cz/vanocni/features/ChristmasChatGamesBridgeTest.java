package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
    void usesTheExcellentCratesCrateKeyCommandSyntax() {
        assertEquals("cratekey give admiral147 diamond_klíč 1",
                ChristmasChatGamesBridge.diamondKeyGiveCommand("admiral147", "diamond_klíč", 1));
    }

    @Test
    void readsTheActiveAnswerUsingTheChatGames114CoreContract() throws Exception {
        assertEquals("Franusův kancionál",
                ChristmasChatGamesBridge.readActiveCorrectAnswer(new FakeChatGamesPlugin()));
    }

    @Test
    void loadsACompleteCzechChristmasQuestionSetWithAnswers() {
        var questions = ChristmasChatGamesBridge.christmasQuestions();
        assertEquals(50, questions.size());
        assertTrue(questions.stream().noneMatch(pair -> pair.get(1).contains(",")));
        for (var pair : questions) {
            assertEquals(2, pair.size());
            assertFalse(ChristmasChatGamesBridge.normalizeAnswer(pair.get(0)).isBlank());
            assertFalse(ChristmasChatGamesBridge.normalizeAnswer(pair.get(1)).isBlank());
        }
    }

    @Test
    void acceptsCommonCzechChristmasAnswerVariantsAndPunctuation() {
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("KUBA!", "vánoční kuba"));
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("26 prosince", "26. prosince"));
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer(
                "Kašpar, Melichar a Baltazar", "kašpar melichar baltazar"));
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("4", "čtyři"));
        assertTrue(ChristmasChatGamesBridge.isAcceptedAnswer("Lucie", "svatá lucie"));
        assertFalse(ChristmasChatGamesBridge.isAcceptedAnswer("ryba", "kapr"));
    }

    @Test
    void acceptsExcellentCratesKeyIdsWithCzechDiacritics() {
        assertEquals(Optional.of("diamond_klíč"),
                ChristmasChatGamesBridge.findUniqueKeyId(
                        Map.of("diamond_klíč", "<bold><blue>Diamond key"), "Diamond Key"));
    }

    @Test
    void pluginConfigExposesEveryTriviaQuestionAndRuntimeSetting() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(
                new File("src/main/resources/config.yml"));
        List<Map<?, ?>> entries = config.getMapList("integrations.chatgames.questions");

        assertEquals(50, entries.size());
        assertEquals(ChristmasChatGamesBridge.defaultQuestionConfig(), entries);
        assertEquals(300, config.getInt("integrations.chatgames.game-interval-seconds"));
        assertEquals(1, config.getInt("integrations.chatgames.minimum-players"));
        assertTrue(config.getBoolean("integrations.chatgames.automatic-games"));
        assertEquals(60, config.getInt("integrations.chatgames.answer-timeout-seconds"));
        assertFalse(config.contains("gifts"));
        assertEquals(50, ChristmasChatGamesBridge.parseQuestions(entries).size());
    }

    @Test
    void configuredTriviaParserSkipsIncompleteEntries() {
        List<Map<?, ?>> entries = List.of(
                Map.of("question", "Valid question", "answer", "Valid answer"),
                Map.of("question", "Missing answer"),
                Map.of("answer", "Missing question")
        );
        assertEquals(List.of(List.of("Valid question", "Valid answer")),
                ChristmasChatGamesBridge.parseQuestions(entries));
    }

    static final class FakeChatGamesPlugin {
        private final FakeCore core = new FakeCore();
    }

    static final class FakeCore {
        public FakeGameManager gameManager() {
            return new FakeGameManager();
        }
    }

    static final class FakeGameManager {
        public FakeActiveGame getActiveGame() {
            return new FakeActiveGame();
        }
    }

    static final class FakeActiveGame {
        public Optional<String> getCorrectAnswer() {
            return Optional.of("Franusův kancionál");
        }
    }
}

