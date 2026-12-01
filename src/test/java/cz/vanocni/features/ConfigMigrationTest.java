package cz.vanocni.features;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ConfigMigrationTest {
    @Test
    void addsMissingValuesEvenWhenBukkitDefaultExists() {
        YamlConfiguration config = new YamlConfiguration();
        config.addDefault("events.gifts.spawn-count", 10);

        assertTrue(config.contains("events.gifts.spawn-count"));
        assertFalse(config.isSet("events.gifts.spawn-count"));

        assertTrue(ConfigMigration.setDefaultIfMissing(
                config, "events.gifts.spawn-count", 10
        ));
        assertEquals(10, config.getInt("events.gifts.spawn-count"));
        assertTrue(config.isSet("events.gifts.spawn-count"));
    }

    @Test
    void migratesOnlyTheOldDefaultPrefixAndPreservesCustomPrefix() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("messages.prefix", "<#F2142B>Void &8•");
        config.set("messages.brand-gradient",
                "&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be");

        assertTrue(ConfigMigration.replaceIfEquals(
                config, "messages.prefix",
                "<#F2142B>Void &8•", "<#FFFFFF>Vánoce &8•"
        ));
        assertTrue(ConfigMigration.replaceIfEquals(
                config, "messages.brand-gradient",
                "&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be",
                "&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe"
        ));
        assertEquals("<#FFFFFF>Vánoce &8•", config.getString("messages.prefix"));
        assertEquals("&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe",
                config.getString("messages.brand-gradient"));

        config.set("messages.prefix", "<#00AAFF>My Custom Prefix");
        assertFalse(ConfigMigration.replaceIfEquals(
                config, "messages.prefix",
                "<#F2142B>Void &8•", "<#FFFFFF>Vánoce &8•"
        ));
        assertEquals("<#00AAFF>My Custom Prefix", config.getString("messages.prefix"));
    }

    @Test
    void preservesExplicitOldDefaultsAndCustomValues() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("events.gifts.spawn-count", 18);
        config.set("events.gifts.duration-seconds", 300);
        config.set("events.gifts.radius", 32);
        config.set("events.gifts.target-score", 5);
        config.set("cosmetics.events.gifts.first-place-commands", List.of(
                "give %player% diamond 3"
        ));
        config.set("cosmetics.chatgames.winner-commands", List.of(
                "give %player% emerald 3"
        ));
        config.set("grinch.menu.tags-command", "");

        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "events.gifts.spawn-count", 10
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "events.gifts.duration-seconds", 600
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "events.gifts.radius", 45
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "events.gifts.target-score", 10
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "cosmetics.events.gifts.first-place-commands",
                List.of("give %player% diamond 10")
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "cosmetics.chatgames.winner-commands",
                List.of("give %player% emerald 3", "experience add %player% 12 points")
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "grinch.menu.tags-command", "christmas cosmetics %player% tag"
        ));

        assertEquals(18, config.getInt("events.gifts.spawn-count"));
        assertEquals(300, config.getInt("events.gifts.duration-seconds"));
        assertEquals(32, config.getInt("events.gifts.radius"));
        assertEquals(5, config.getInt("events.gifts.target-score"));
        assertEquals(List.of("give %player% diamond 3"),
                config.getStringList("cosmetics.events.gifts.first-place-commands"));
        assertEquals(List.of("give %player% emerald 3"),
                config.getStringList("cosmetics.chatgames.winner-commands"));
        assertEquals("", config.getString("grinch.menu.tags-command"));
    }

    @Test
    void initializesOnlyMissingValuesAndPreservesExplicitEmptyValues() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("cosmetics.chatgames.vip-winner-commands", List.of());
        config.set("grinch.menu.tags-command", "");

        assertTrue(ConfigMigration.setDefaultIfMissing(
                config, "cosmetics.chatgames.vip-trailstudio-effect", "aura-astral-star"
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "cosmetics.chatgames.vip-winner-commands",
                List.of("give %player% emerald 2")
        ));
        assertFalse(ConfigMigration.setDefaultIfMissing(
                config, "grinch.menu.tags-command", "christmas cosmetics %player% tag"
        ));

        assertEquals("aura-astral-star",
                config.getString("cosmetics.chatgames.vip-trailstudio-effect"));
        assertEquals(List.of(), config.getStringList("cosmetics.chatgames.vip-winner-commands"));
        assertEquals("", config.getString("grinch.menu.tags-command"));
    }

    @Test
    void appendsOnlyMissingQuestionsAndKeepsCustomTasks() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("chatgames.tasks", List.of(
                Map.of("question", "My custom question?", "answer", "custom"),
                Map.of("question", "Kolik je 17 × 6? Napiš jen číslo.", "answer", "my override")
        ));
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("chatgames.tasks", List.of(
                Map.of("question", "Kolik je 17 × 6? Napiš jen číslo.", "answer", "102"),
                Map.of("question", "New default question?", "answer", "new")
        ));

        assertTrue(ConfigMigration.mergeMissingChatGameTasks(config, defaults));

        List<Map<?, ?>> tasks = config.getMapList("chatgames.tasks");
        assertEquals(3, tasks.size());
        assertEquals("custom", tasks.get(0).get("answer"));
        assertEquals("my override", tasks.get(1).get("answer"));
        assertEquals("New default question?", tasks.get(2).get("question"));
    }

    @Test
    void tagsExistingChristmasQuestionWithoutReplacingItsAnswer() {
        String question = "Jak se jmenuje sob s červeným nosem?";
        YamlConfiguration config = new YamlConfiguration();
        config.set("chatgames.tasks", List.of(
                Map.of("question", question, "answer", "Rudolf", "aliases", List.of("Rudolph"))
        ));
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("chatgames.tasks", List.of(
                Map.of("category", "christmas", "question", question,
                        "answer", "Rudolf", "aliases", List.of("Rudolph"))
        ));

        assertTrue(ConfigMigration.mergeMissingChatGameTasks(config, defaults));
        List<Map<?, ?>> migrated = config.getMapList("chatgames.tasks");
        assertEquals(1, migrated.size());
        assertEquals("Rudolf", migrated.get(0).get("answer"));
        assertEquals("christmas", migrated.get(0).get("category"));
    }

    @Test
    void preservesAnExplicitlyEmptyChatGameTaskList() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("chatgames.tasks", List.of());
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("chatgames.tasks", List.of(
                Map.of("question", "A default question?", "answer", "yes")
        ));

        assertFalse(ConfigMigration.mergeMissingChatGameTasks(config, defaults));
        assertEquals(List.of(), config.getMapList("chatgames.tasks"));
    }

    @Test
    void refusesToReplaceMalformedChatGameTaskList() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("chatgames.tasks", List.of("not-a-task"));
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("chatgames.tasks", List.of(
                Map.of("question", "A default question?", "answer", "yes")
        ));

        assertFalse(ConfigMigration.mergeMissingChatGameTasks(config, defaults));
        assertEquals(List.of("not-a-task"), config.getList("chatgames.tasks"));
    }
}
