package cz.vanocni.features;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrailStudioIntegrationTest {
    @Test
    void grantsNativeTrailCollectionAndOpensTrailStudioMenu() throws Exception {
        String bridge = Files.readString(Path.of("src/main/java/cz/vanocni/features/TrailStudioBridge.java"));
        String cosmetics = Files.readString(Path.of("src/main/java/cz/vanocni/features/CosmeticsManager.java"));
        String plugin = Files.readString(Path.of("src/main/resources/plugin.yml"));

        assertTrue(bridge.contains("trailstudio.category.trail"));
        assertTrue(cosmetics.contains("player.performCommand(\"trails\")"));
        assertTrue(plugin.contains("TrailStudio"));
    }

    @Test
    void doesNotRunTheRetiredCustomParticleTrailLoop() throws Exception {
        String source = Files.readString(Path.of("src/main/java/cz/vanocni/features/CosmeticsManager.java"));
        String refresh = source.split("public void refresh\\(\\)", 2)[1]
                .split("public void openMain", 2)[0];

        assertTrue(refresh.contains("TrailStudio"));
        assertFalse(refresh.contains("runTaskTimer"));
    }
}
