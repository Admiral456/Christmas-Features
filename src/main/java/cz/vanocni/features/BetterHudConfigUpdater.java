package cz.vanocni.features;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Set;

/**
 * Applies the narrowly scoped BetterHud default-hud migration with a backup
 * and atomic replacement. Invalid YAML and failed backups are fail-closed.
 */
final class BetterHudConfigUpdater {
    private BetterHudConfigUpdater() {
    }

    /**
     * @return backup path when a change was made; null when the file was already current
     */
    static Path update(Path configPath) throws IOException {
        if (!Files.isRegularFile(configPath)) {
            throw new IOException("BetterHud config.yml was not found: " + configPath);
        }

        String original = Files.readString(configPath, StandardCharsets.UTF_8);
        validateYaml(original, "original");

        String updated = BetterHudConfigMigration.migrateDefaultHud(original);
        if (updated.equals(original)) {
            return null;
        }
        validateYaml(updated, "updated");

        String suffix = System.currentTimeMillis() + "-" + Long.toHexString(System.nanoTime());
        Path backup = configPath.resolveSibling(
                configPath.getFileName() + ".christmasfeatures-" + suffix + ".bak"
        );
        Files.copy(configPath, backup);

        Path temporary = Files.createTempFile(
                configPath.getParent(),
                configPath.getFileName() + ".",
                ".tmp"
        );
        try {
            Files.writeString(
                    temporary,
                    updated,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.TRUNCATE_EXISTING,
                    StandardOpenOption.WRITE
            );
            preservePermissions(configPath, temporary);
            try {
                Files.move(
                        temporary,
                        configPath,
                        StandardCopyOption.ATOMIC_MOVE,
                        StandardCopyOption.REPLACE_EXISTING
                );
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, configPath, StandardCopyOption.REPLACE_EXISTING);
            }
            return backup;
        } finally {
            Files.deleteIfExists(temporary);
        }
    }

    private static void validateYaml(String yaml, String source) throws IOException {
        try {
            new YamlConfiguration().loadFromString(yaml);
        } catch (InvalidConfigurationException exception) {
            throw new IOException(
                    "BetterHud " + source + " config.yml is invalid; the file was not changed.",
                    exception
            );
        }
    }

    private static void preservePermissions(Path original, Path temporary) {
        try {
            Set<java.nio.file.attribute.PosixFilePermission> permissions =
                    Files.getPosixFilePermissions(original);
            Files.setPosixFilePermissions(temporary, permissions);
        } catch (IOException | UnsupportedOperationException ignored) {
            // Non-POSIX filesystems do not expose portable permission attributes.
        }
    }
}
