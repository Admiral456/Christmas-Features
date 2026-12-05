package cz.vanocni.features;

import org.bukkit.World;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GlobalSnowfallManagerTest {
    @Test
    void matchesConfiguredWinterWorldNamesCaseInsensitively() {
        assertTrue(GlobalSnowfallManager.isConfiguredWinterWorld("world", List.of("world"), true));
        assertTrue(GlobalSnowfallManager.isConfiguredWinterWorld("WORLD", List.of("world"), true));
        assertFalse(GlobalSnowfallManager.isConfiguredWinterWorld("world_nether", List.of("world"), true));
    }

    @Test
    void emptyWorldListSelectsOnlyNormalEnvironmentWorlds() {
        assertTrue(GlobalSnowfallManager.isConfiguredWinterWorld("world", List.of(), true));
        assertFalse(GlobalSnowfallManager.isConfiguredWinterWorld("world_the_end", List.of(), false));
    }

    @Test
    void snowfallEnvironmentIsRestrictedToOverworld() {
        assertTrue(WinterManager.isOverworldEnvironment(World.Environment.NORMAL));
        assertFalse(WinterManager.isOverworldEnvironment(World.Environment.NETHER));
        assertFalse(WinterManager.isOverworldEnvironment(World.Environment.THE_END));
    }

    @Test
    void nullWorldNameIsNeverSelected() {
        assertFalse(GlobalSnowfallManager.isConfiguredWinterWorld(null, List.of(), true));
    }
}
