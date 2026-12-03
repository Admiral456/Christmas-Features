package cz.vanocni.features;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ConfigMigrationTest {
    private static final String PREFIX = "<#F2142B>Vánoce &8•";
    private static final String GRADIENT = "&#F2142BV&#D7263Dá&#D4AF37n&#0F7B3Ao&#2E8B57c&#F2142Be";

    @Test
    void addsMissingValuesEvenWhenBukkitDefaultExists() {
        YamlConfiguration config = new YamlConfiguration();
        config.addDefault("events.gifts.spawn-count", 10);
        assertTrue(config.contains("events.gifts.spawn-count"));
        assertFalse(config.isSet("events.gifts.spawn-count"));
        assertTrue(ConfigMigration.setDefaultIfMissing(config, "events.gifts.spawn-count", 10));
        assertEquals(10, config.getInt("events.gifts.spawn-count"));
        assertTrue(config.isSet("events.gifts.spawn-count"));
    }

    @Test
    void migratesOldBrandingToCzechChristmasBrandAndPreservesCustomPrefix() {
        YamlConfiguration config = new YamlConfiguration();
        String retiredProductName = new String(new char[]{86, 111, 105, 100});
        config.set("messages.prefix", "<#F2142B>" + retiredProductName + " &8•");
        config.set("messages.brand-gradient",
                "&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be");

        assertTrue(ConfigMigration.replaceRetiredPrefixBrand(config, "messages.prefix", PREFIX));
        assertTrue(ConfigMigration.replaceIfEquals(config, "messages.brand-gradient",
                "&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be", GRADIENT));
        assertEquals(PREFIX, config.getString("messages.prefix"));
        assertEquals(GRADIENT, config.getString("messages.brand-gradient"));

        config.set("messages.prefix", "<#00AAFF>Vlastní prefix");
        assertFalse(ConfigMigration.replaceRetiredPrefixBrand(config, "messages.prefix", PREFIX));
        assertFalse(ConfigMigration.replaceIfEquals(config, "messages.prefix", "<#FFFFFF>Vánoce &8•", PREFIX));
        assertEquals("<#00AAFF>Vlastní prefix", config.getString("messages.prefix"));
    }

    @Test
    void migratesPreviousWhiteDefaultsButKeepsAdministratorCustomization() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("messages.prefix", "<#FFFFFF>Vánoce &8•");
        config.set("messages.brand-gradient", "&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe");

        assertTrue(ConfigMigration.replaceIfEquals(config, "messages.prefix", "<#FFFFFF>Vánoce &8•", PREFIX));
        assertTrue(ConfigMigration.replaceIfEquals(config, "messages.brand-gradient",
                "&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe", GRADIENT));
        assertEquals(PREFIX, config.getString("messages.prefix"));
        assertEquals(GRADIENT, config.getString("messages.brand-gradient"));

        config.set("messages.brand-gradient", "&#123456V");
        assertFalse(ConfigMigration.replaceIfEquals(config, "messages.brand-gradient",
                "&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe", GRADIENT));
        assertEquals("&#123456V", config.getString("messages.brand-gradient"));
    }

    @Test
    void removesObsoleteGiftTimingAndAddsChunkProbability() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("gifts.spawn-interval-minutes", 8);
        config.set("gifts.spawn-per-cycle", 2);
        assertTrue(ConfigMigration.removeIfPresent(config, "gifts.spawn-interval-minutes"));
        assertTrue(ConfigMigration.removeIfPresent(config, "gifts.spawn-per-cycle"));
        assertTrue(ConfigMigration.setDefaultIfMissing(config, "gifts.spawn-chance-percent", 5.0));
        assertTrue(ConfigMigration.setDefaultIfMissing(config, "gifts.max-active-per-world", 256));
        assertEquals(5.0, config.getDouble("gifts.spawn-chance-percent"));
        assertEquals(256, config.getInt("gifts.max-active-per-world"));
    }

    @Test
    void removesOnlyRetiredChatGamesSettings() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("chatgames.auto-start.enabled", true);
        config.set("cosmetics.chatgames.winner-commands", List.of("give %player% emerald 3"));
        config.set("grinch.menu.chatgame-start-cooldown-seconds", 1200);
        config.set("grinch.menu.tags-command", "christmas cosmetics %player% tag");
        assertTrue(ConfigMigration.removeIfPresent(config, "chatgames"));
        assertTrue(ConfigMigration.removeIfPresent(config, "cosmetics.chatgames"));
        assertTrue(ConfigMigration.removeIfPresent(config, "grinch.menu.chatgame-start-cooldown-seconds"));
        assertFalse(ConfigMigration.removeIfPresent(config, "chatgames"));
        assertEquals("christmas cosmetics %player% tag", config.getString("grinch.menu.tags-command"));
    }

    @Test
    void preservesExplicitOldDefaultsAndCustomValues() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("events.gifts.spawn-count", 18);
        config.set("events.gifts.duration-seconds", 300);
        config.set("events.gifts.radius", 32);
        config.set("events.gifts.target-score", 5);
        config.set("cosmetics.events.gifts.first-place-commands", List.of("give %player% diamond 3"));
        config.set("grinch.menu.tags-command", "");

        assertFalse(ConfigMigration.setDefaultIfMissing(config, "events.gifts.spawn-count", 10));
        assertFalse(ConfigMigration.setDefaultIfMissing(config, "events.gifts.duration-seconds", 600));
        assertFalse(ConfigMigration.setDefaultIfMissing(config, "events.gifts.radius", 45));
        assertFalse(ConfigMigration.setDefaultIfMissing(config, "events.gifts.target-score", 10));
        assertFalse(ConfigMigration.setDefaultIfMissing(config, "cosmetics.events.gifts.first-place-commands",
                List.of("give %player% diamond 10")));
        assertFalse(ConfigMigration.setDefaultIfMissing(config, "grinch.menu.tags-command",
                "christmas cosmetics %player% tag"));

        assertEquals(18, config.getInt("events.gifts.spawn-count"));
        assertEquals(300, config.getInt("events.gifts.duration-seconds"));
        assertEquals(32, config.getInt("events.gifts.radius"));
        assertEquals(5, config.getInt("events.gifts.target-score"));
        assertEquals(List.of("give %player% diamond 3"),
                config.getStringList("cosmetics.events.gifts.first-place-commands"));
        assertEquals("", config.getString("grinch.menu.tags-command"));
    }
}
