package cz.vanocni.features;

import org.bukkit.World;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Files;

import static org.junit.jupiter.api.Assertions.*;

class WinterManagerAllBiomesTest {
    @Test
    void everyBiomeCellIsOverwrittenWithoutPreservationExceptions() throws Exception {
        String source = Files.readString(
                new File("src/main/java/cz/vanocni/features/WinterManager.java").toPath());

        assertTrue(source.contains("world.setBiome(blockX, y, blockZ, winterBiome);"));
        assertFalse(source.contains("preservedBiomes.contains"));
        assertTrue(source.contains("if (!isOverworldEnvironment(world.getEnvironment())) return false;"));
    }

    @Test
    void defaultConfigurationSelectsAllOverworldWorldsAndNoBiomeExceptions() {
        YamlConfiguration config = YamlConfiguration.loadConfiguration(
                new File("src/main/resources/config.yml"));

        assertTrue(config.getStringList("winter.worlds").isEmpty());
        assertTrue(config.getStringList("winter.preserve-biomes").isEmpty());
        assertEquals("SNOWY_PLAINS", config.getString("winter.biome"));
        assertFalse(config.getBoolean("winter.force-snow-weather"));
    }

    @Test
    void onlyNormalEnvironmentIsSelectedForWinter() {
        assertTrue(WinterManager.isOverworldEnvironment(World.Environment.NORMAL));
        assertFalse(WinterManager.isOverworldEnvironment(World.Environment.NETHER));
        assertFalse(WinterManager.isOverworldEnvironment(World.Environment.THE_END));
    }

    @Test
    void allBiomeModeUsesAnUpdatedMarkerToReprocessLegacyChunks() {
        assertTrue(WinterBiomeSignature.create("SNOWY_PLAINS", "world")
                .startsWith("winter-biome-v5-all-biomes:"));
    }
}
