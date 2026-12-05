package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.server.PluginEnableEvent;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.PluginManager;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Optional integration with TrailStudio. Unlocks are stored locally and exposed through
 * Bukkit PermissionAttachments, so LuckPerms is not required.
 */
public final class TrailStudioBridge implements Listener {
    private static final Pattern EFFECT_ID = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");
    private final ChristmasFeaturesPlugin plugin;
    private final File dataFile;
    private final YamlConfiguration data;
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();
    private boolean dataLoadFailed;

    public TrailStudioBridge(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "trail-unlocks.yml");
        if (!plugin.getDataFolder().exists() && !plugin.getDataFolder().mkdirs()) {
            plugin.getLogger().warning("Nelze vytvořit složku pro data o odemčených efektech TrailStudio.");
        }
        this.data = loadDataSafely();
    }

    private YamlConfiguration loadDataSafely() {
        YamlConfiguration loaded = new YamlConfiguration();
        if (!dataFile.isFile() || dataFile.length() == 0L) {
            loaded.set("format-version", 1);
            loaded.createSection("unlocks");
            try { AtomicYamlFile.save(loaded, dataFile); }
            catch (IOException | RuntimeException exception) {
                plugin.getLogger().severe("Nelze vytvořit výchozí trail-unlocks.yml: " + exception.getMessage());
            }
            return loaded;
        }
        try {
            loaded.load(dataFile);
        } catch (IOException | InvalidConfigurationException exception) {
            dataLoadFailed = true;
            File backup = plugin.backupInvalidYaml(dataFile);
            String backupInfo = backup == null
                    ? "Původní soubor zůstal nedotčen; zálohu se nepodařilo vytvořit."
                    : "Vytvořena záloha " + backup.getName() + ".";
            plugin.getLogger().severe("Soubor trail-unlocks.yml obsahuje neplatný YAML: "
                    + exception.getMessage() + ". Nová odemknutí se nebudou zapisovat. " + backupInfo);
        }
        if (!dataLoadFailed) {
            boolean changed = false;
            if (!loaded.isSet("format-version")) { loaded.set("format-version", 1); changed = true; }
            if (!loaded.isConfigurationSection("unlocks")) { loaded.createSection("unlocks"); changed = true; }
            if (changed) {
                try { AtomicYamlFile.save(loaded, dataFile); }
                catch (IOException | RuntimeException exception) {
                    plugin.getLogger().warning("Výchozí strukturu trail-unlocks.yml se nepodařilo uložit: " + exception.getMessage());
                }
            }
        }
        return loaded;
    }

    public boolean isAvailable() {
        PluginManager manager = Bukkit.getPluginManager();
        Plugin trailStudio = manager.getPlugin("TrailStudio");
        return trailStudio != null && trailStudio.isEnabled();
    }

    public boolean grant(Player player, String requestedEffectId) {
        if (player == null) return false;
        return grant(player.getUniqueId(), requestedEffectId);
    }

    public boolean grant(UUID playerId, String requestedEffectId) {
        if (playerId == null || requestedEffectId == null || requestedEffectId.isBlank()) return false;
        String effectId = requestedEffectId.trim().toLowerCase(Locale.ROOT);
        if (!EFFECT_ID.matcher(effectId).matches()) {
            plugin.getLogger().warning("Neplatné ID efektu TrailStudio v konfiguraci: " + requestedEffectId);
            return false;
        }

        Player onlinePlayer = Bukkit.getPlayer(playerId);
        if (dataLoadFailed) {
            if (onlinePlayer != null) {
                RewardCommands.send(plugin, onlinePlayer, "§cOdemčené efekty TrailStudio nelze bezpečně uložit. Soubor trail-unlocks.yml je poškozený; obnov ho ze zálohy.");
            }
            return false;
        }
        if (isAvailable() && !isEffectConfigured(effectId)) {
            plugin.getLogger().warning("TrailStudio neobsahuje efekt '" + effectId
                    + "'. Přidej jej do plugins/TrailStudio/effects.yml nebo oprav cosmetics konfiguraci.");
            if (onlinePlayer != null) {
                RewardCommands.send(plugin, onlinePlayer, "§cEfekt není v TrailStudio nastavený: §f" + effectId);
            }
            return false;
        }

        String path = "unlocks." + playerId;
        List<String> unlocked = new ArrayList<>(data.getStringList(path));
        if (unlocked.contains(effectId)) {
            if (onlinePlayer != null) {
                RewardCommands.send(plugin, onlinePlayer, "§7Tento efekt už máš odemčený: §b" + effectId);
            }
            return true;
        }

        unlocked.add(effectId);
        data.set(path, unlocked);
        if (!save()) {
            unlocked.remove(effectId);
            data.set(path, unlocked.isEmpty() ? null : unlocked);
            if (onlinePlayer != null) {
                RewardCommands.send(plugin, onlinePlayer, "§cEfekt se nepodařilo bezpečně uložit. Zkus to znovu nebo kontaktuj správce.");
            }
            return false;
        }

        if (onlinePlayer != null) {
            if (isAvailable()) {
                apply(onlinePlayer);
                RewardCommands.send(plugin, onlinePlayer, "§aZískal jsi vánoční efekt: §b" + effectId
                        + "§a. Nasadit si ho můžeš příkazem §f/trails§a.");
            } else {
                RewardCommands.send(plugin, onlinePlayer, "§aOdemčení efektu §b" + effectId
                        + " §abylo uloženo. Použít ho půjde po instalaci TrailStudio a restartu serveru.");
            }
        } else {
            plugin.getLogger().info("Odemčený efekt TrailStudio '" + effectId + "' byl uložen pro odpojeného hráče " + playerId + ".");
        }
        return true;
    }

    public void apply(Player player) {
        if (player == null || !isAvailable()) return;
        List<String> unlocked = data.getStringList("unlocks." + player.getUniqueId());
        if (unlocked.isEmpty()) return;

        PermissionAttachment attachment = attachments.computeIfAbsent(
                player.getUniqueId(), ignored -> player.addAttachment(plugin));
        for (String effectId : unlocked) {
            if (effectId == null || !EFFECT_ID.matcher(effectId).matches()) continue;
            if (!isEffectConfigured(effectId)) continue;
            attachment.setPermission("trailstudio.effect." + effectId, true);
        }
    }

    public List<String> unlocked(UUID playerId) {
        return List.copyOf(data.getStringList("unlocks." + playerId));
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        apply(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        PermissionAttachment attachment = attachments.remove(event.getPlayer().getUniqueId());
        if (attachment != null) attachment.remove();
    }

    @EventHandler
    public void onPluginEnable(PluginEnableEvent event) {
        if (!event.getPlugin().getName().equalsIgnoreCase("TrailStudio")) return;
        for (Player player : Bukkit.getOnlinePlayers()) apply(player);
        plugin.getLogger().info("TrailStudio bylo nalezeno; uložená vánoční kosmetická odemknutí jsou aktivní.");
    }

    public void shutdown() {
        for (PermissionAttachment attachment : attachments.values()) {
            try {
                attachment.remove();
            } catch (IllegalStateException ignored) {
                // Bukkit may already be removing attachments during plugin shutdown.
            }
        }
        attachments.clear();
        save();
    }

    private boolean isEffectConfigured(String effectId) {
        Plugin trailStudio = Bukkit.getPluginManager().getPlugin("TrailStudio");
        if (trailStudio == null || !trailStudio.isEnabled()) return false;
        File effectsFile = new File(trailStudio.getDataFolder(), "effects.yml");
        if (!effectsFile.isFile()) return false;
        YamlConfiguration effects = YamlConfiguration.loadConfiguration(effectsFile);
        return effects.isConfigurationSection("effects." + effectId)
                && effects.getBoolean("effects." + effectId + ".enabled", true);
    }

    private boolean save() {
        if (dataLoadFailed) return false;
        try {
            AtomicYamlFile.save(data, dataFile);
            return true;
        } catch (IOException | RuntimeException exception) {
            plugin.getLogger().severe("Nepodařilo se bezpečně uložit data o odemčených efektech TrailStudio: " + exception.getMessage());
            return false;
        }
    }
}
