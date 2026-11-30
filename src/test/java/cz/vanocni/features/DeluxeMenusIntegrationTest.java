package cz.vanocni.features;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DeluxeMenusIntegrationTest {
    @Test
    void externalMenuCoversEveryTrailAndUsesChristmasFeatureCommands() {
        File file = new File("integrations/DeluxeMenus/christmas_trails.yml");
        assertTrue(file.isFile(), "The DeluxeMenus external menu must be included in the repository.");

        YamlConfiguration menu = YamlConfiguration.loadConfiguration(file);
        assertEquals("christmastrails", menu.getString("open_command"));
        ConfigurationSection items = menu.getConfigurationSection("items");
        assertNotNull(items);

        Set<String> menuTrailIds = new HashSet<>();
        for (String id : CosmeticsManager.registeredTrailIds()) {
            menuTrailIds.add(id);
            ConfigurationSection item = items.getConfigurationSection(id);
            assertNotNull(item, "Missing DeluxeMenus entry for trail " + id);
            assertTrue(item.getString("material", "").length() > 0,
                    "Trail " + id + " must have an icon material.");

            List<String> left = item.getStringList("left_click_commands");
            List<String> right = item.getStringList("right_click_commands");
            assertTrue(left.contains("[player] christmas trail equip " + id),
                    "Left click must equip trail " + id);
            assertTrue(right.contains("[player] christmas trail preview " + id),
                    "Right click must preview trail " + id);

            if (CosmeticsManager.vipTrailIds().contains(id)) {
                assertEquals("christmas.cosmetics.vip",
                        item.getString("left_click_requirement.requirements.vip.permission"));
                assertEquals("christmas.cosmetics.vip",
                        item.getString("right_click_requirement.requirements.vip.permission"));
            }
        }

        assertEquals(17, menuTrailIds.size());
        assertTrue(items.isConfigurationSection("vypnout_trail"));
        assertTrue(items.isConfigurationSection("zavrit"));
    }
}
