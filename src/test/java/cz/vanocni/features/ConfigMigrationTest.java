package cz.vanocni.features;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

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
    void migratesOnlyTheRetiredDefaultPrefixAndPreservesCustomPrefix() {
        YamlConfiguration config = new YamlConfiguration();
        String retiredProductName = new String(new char[]{86, 111, 105, 100});
        String retiredPrefix = "<#F2142B>" + retiredProductName + " &8•";
        config.set("messages.prefix", retiredPrefix);
        config.set("messages.brand-gradient",
                "&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be");

        assertTrue(ConfigMigration.replaceRetiredPrefixBrand(
                config, "messages.prefix", "<#FFFFFF>Vánoce &8•"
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
        assertFalse(ConfigMigration.replaceRetiredPrefixBrand(
                config, "messages.prefix", "<#FFFFFF>Vánoce &8•"
        ));
        assertEquals("<#00AAFF>My Custom Prefix", config.getString("messages.prefix"));
    }

    @Test
    void keepsExistingChatGameQuestionsWithoutAppendingDefaults() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("chatgames.tasks", List.of(
                java.util.Map.of("question", "Kolik je 17 × 6?", "answer", "102")
        ));
        YamlConfiguration defaults = new YamlConfiguration();
        defaults.set("chatgames.tasks", List.of(
                java.util.Map.of("question", "Další otázka", "answer", "ano")
        ));

        assertFalse(ConfigMigration.mergeMissingChatGameTasks(config, defaults));
        assertEquals(1, config.getMapList("chatgames.tasks").size());
        assertEquals("Kolik je 17 × 6?",
                config.getMapList("chatgames.tasks").get(0).get("question"));
    }

    @Test
    void replacesOnlyTheKnownWrongRewardAndPreservesCustomReward() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("cosmetics.chatgames.winner-commands",
                List.of("give %player% emerald 3", "experience add %player% 12 points"));
        config.set("cosmetics.chatgames.vip-winner-commands",
                List.of("give %player% emerald 2", "give %player% gold_ingot 2"));
        List<String> keyReward = List.of("crate key give %player% diamond_key 1");

        assertTrue(ConfigMigration.replaceIfEquals(config, "cosmetics.chatgames.winner-commands",
                List.of("give %player% emerald 3", "experience add %player% 12 points"), keyReward));
        assertTrue(ConfigMigration.removeIfEquals(config, "cosmetics.chatgames.vip-winner-commands",
                List.of("give %player% emerald 2", "give %player% gold_ingot 2")));
        assertEquals(keyReward, config.getStringList("cosmetics.chatgames.winner-commands"));
        assertFalse(config.isSet("cosmetics.chatgames.vip-winner-commands"));

        config.set("cosmetics.chatgames.winner-commands", List.of("say custom reward"));
        assertFalse(ConfigMigration.replaceIfEquals(config, "cosmetics.chatgames.winner-commands",
                List.of("give %player% emerald 3", "experience add %player% 12 points"), keyReward));
        assertEquals(List.of("say custom reward"),
                config.getStringList("cosmetics.chatgames.winner-commands"));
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
                config, "grinch.menu.tags-command", "christmas cosmetics %player% tag"
        ));

        assertEquals(18, config.getInt("events.gifts.spawn-count"));
        assertEquals(300, config.getInt("events.gifts.duration-seconds"));
        assertEquals(32, config.getInt("events.gifts.radius"));
        assertEquals(5, config.getInt("events.gifts.target-score"));
        assertEquals(List.of("give %player% diamond 3"),
                config.getStringList("cosmetics.events.gifts.first-place-commands"));
        assertEquals("", config.getString("grinch.menu.tags-command"));
    }

}
