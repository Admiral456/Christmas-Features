package cz.vanocni.features;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Objects;

/**
 * Writes plugin-owned YAML data through a temporary file so an interrupted
 * save cannot leave the live file half-written or truncated.
 */
final class AtomicYamlFile {
    private AtomicYamlFile() {
    }

    static void save(YamlConfiguration configuration, File file) throws IOException {
        Objects.requireNonNull(configuration, "configuration");
        Objects.requireNonNull(file, "file");

        byte[] content = configuration.saveToString().getBytes(StandardCharsets.UTF_8);
        Path target = file.toPath().toAbsolutePath().normalize();
        Path parent = target.getParent();
        if (parent == null) {
            throw new IOException("YAML target has no parent directory: " + target);
        }

        Files.createDirectories(parent);
        Path temporary = Files.createTempFile(parent, target.getFileName() + ".", ".tmp");
        boolean replaced = false;
        try {
            try (FileChannel channel = FileChannel.open(
                    temporary, StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.wrap(content);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            }

            try {
                Files.move(temporary, target,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                // Some host filesystems do not support atomic rename. The fully written
                // temporary file is still used as the replacement rather than writing
                // directly into the live YAML file.
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            replaced = true;
        } finally {
            if (!replaced) {
                Files.deleteIfExists(temporary);
            }
        }
    }
}
