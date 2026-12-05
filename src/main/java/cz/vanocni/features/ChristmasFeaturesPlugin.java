package cz.vanocni.features;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;

public final class ChristmasFeaturesPlugin extends JavaPlugin {
    private NamespacedKey eventItemToken;
    private NamespacedKey eventItemUniqueToken;
    private NamespacedKey eventItemTypeToken;
    private NamespacedKey winterAppliedToken;

    private WinterManager winterManager;
    private GlobalSnowfallManager snowfallManager;
    private HolidayEventManager eventManager;
    private WorldGiftCleanup worldGiftCleanup;
    private ActivityHud activityHud;
    private TrailStudioBridge trailStudioBridge;
    private BetterHudBridge betterHudBridge;
    private LegacyGrinchCleanup legacyGrinchCleanup;
    private ChristmasChatGamesBridge chatGamesBridge;
    private CosmeticsManager cosmeticsManager;
    private ChristmasPlaceholderExpansion placeholderExpansion;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        if (!validateMainConfig()) {
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Plugin managers such as PlugMan can re-enable the same JavaPlugin instance.
        // JavaPlugin caches getConfig(), so explicitly re-read the validated file on every enable.
        reloadConfig();
        migrateConfig();

        eventItemToken = new NamespacedKey(this, "christmas_event_item");
        eventItemUniqueToken = new NamespacedKey(this, "christmas_event_item_id");
        eventItemTypeToken = new NamespacedKey(this, "christmas_event_item_type");
        winterAppliedToken = new NamespacedKey(this, "winter_biome_applied");

        winterManager = new WinterManager(this);
        snowfallManager = new GlobalSnowfallManager(this);
        worldGiftCleanup = new WorldGiftCleanup(this);
        trailStudioBridge = new TrailStudioBridge(this);
        legacyGrinchCleanup = new LegacyGrinchCleanup(this);
        chatGamesBridge = new ChristmasChatGamesBridge(this);
        cosmeticsManager = new CosmeticsManager(this);

        getServer().getPluginManager().registerEvents(winterManager, this);
        getServer().getPluginManager().registerEvents(snowfallManager, this);
        getServer().getPluginManager().registerEvents(worldGiftCleanup, this);
        getServer().getPluginManager().registerEvents(trailStudioBridge, this);
        getServer().getPluginManager().registerEvents(legacyGrinchCleanup, this);
        getServer().getPluginManager().registerEvents(chatGamesBridge, this);
        getServer().getPluginManager().registerEvents(cosmeticsManager, this);
        legacyGrinchCleanup.start();
        chatGamesBridge.start();

        ChristmasCommand command = new ChristmasCommand(this);
        if (getCommand("christmas") != null) {
            getCommand("christmas").setExecutor(command);
            getCommand("christmas").setTabCompleter(command);
        }
        if (getCommand("traily") != null) {
            getCommand("traily").setExecutor(command);
            getCommand("traily").setTabCompleter(command);
        }

        winterManager.start();
        snowfallManager.start();
        worldGiftCleanup.start();
        cosmeticsManager.start();
        if (getServer().getPluginManager().isPluginEnabled("LuckPerms")) {
            getLogger().info("LuckPerms byl nalezen: VIP kosmetika vyžaduje oprávnění " + CosmeticsManager.VIP_PERMISSION + ".");
        } else {
            getLogger().info("LuckPerms nebyl nalezen; VIP kosmetiku lze spravovat přes běžná Bukkit oprávnění i jiným pluginem oprávnění.");
        }
        if (getServer().getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            placeholderExpansion = new ChristmasPlaceholderExpansion(this);
            if (!placeholderExpansion.register()) {
                getLogger().warning("Christmas PlaceholderAPI expansion se nepodařilo zaregistrovat.");
            }
        }
        getLogger().info("Plugin Christmas Features byl úspěšně spuštěn pro Paper/Purpur 1.21.10.");
    }

    /**
     * Validate the server-owned config before any migration can write to it.
     * A malformed YAML file is backed up and the plugin fails closed.
     */
    private boolean validateMainConfig() {
        return validateMainConfigFile("start");
    }

    /**
     * Reloads config only after the on-disk YAML has been parsed successfully.
     * When validation fails, the current in-memory configuration and running
     * managers remain untouched.
     */
    public boolean reloadConfigSafely() {
        if (!validateMainConfigFile("reload")) {
            getLogger().severe("Reload ChristmasFeatures byl zrušen; dosavadní konfigurace zůstává aktivní v paměti.");
            return false;
        }

        reloadConfig();
        migrateConfig();
        return true;
    }

    private boolean validateMainConfigFile(String operation) {
        File configFile = new File(getDataFolder(), "config.yml");
        try {
            ConfigFileSafety.validateYaml(configFile);
            return true;
        } catch (IOException | InvalidConfigurationException exception) {
            File backup = backupInvalidYaml(configFile);
            String backupInfo;
            if (backup != null) {
                backupInfo = " Záloha: " + backup.getName() + ".";
            } else if (configFile.isFile()) {
                backupInfo = " Zálohu se nepodařilo vytvořit; původní soubor zůstal nedotčen.";
            } else {
                backupInfo = " Soubor config.yml nebyl nalezen; žádná záloha nebyla vytvořena.";
            }
            String action = operation.equals("reload")
                    ? " Reload byl zrušen a aktivní konfigurace zůstala zachována."
                    : " ChristmasFeatures se při startu vypíná, aby konfiguraci nepřepsal.";
            getLogger().severe("Soubor config.yml nelze bezpečně načíst: " + exception.getMessage()
                    + "." + backupInfo + action);
            return false;
        }
    }

    /**
     * Copies a malformed plugin-owned YAML file without replacing the original.
     * A null result means the file was missing or the backup could not be created.
     */
    public File backupInvalidYaml(File source) {
        if (source == null || !source.isFile()) return null;
        String suffix = System.currentTimeMillis() + "-" + Long.toHexString(System.nanoTime());
        File backup = new File(source.getParentFile(),
                source.getName() + ".corrupt-" + suffix + ".bak");
        try {
            Files.copy(source.toPath(), backup.toPath());
            return backup;
        } catch (IOException exception) {
            getLogger().severe("Nepodařilo se vytvořit zálohu poškozeného souboru "
                    + source.getName() + ": " + exception.getMessage());
            return null;
        }
    }

    /**
     * Upgrade the server configuration without changing unrelated administrator settings.
     */
    private void migrateConfig() {
        boolean changed = false;

        final String festivePrefix = "<#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•";
        final String festiveGradient = "&#F2142BV&#D7263Dá&#D4AF37n&#0F7B3Ao&#2E8B57c&#F2142Be";

        changed |= ConfigMigration.replaceRetiredPrefixBrand(
                getConfig(), "messages.prefix", festivePrefix
        );
        changed |= ConfigMigration.replaceIfEquals(
                getConfig(), "messages.prefix", "<#FFFFFF>Vánoce &8•", festivePrefix
        );
        changed |= ConfigMigration.replaceIfEquals(
                getConfig(), "messages.brand-gradient",
                "&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be",
                festiveGradient
        );
        changed |= ConfigMigration.replaceIfEquals(
                getConfig(), "messages.brand-gradient",
                "&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe",
                festiveGradient
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "messages.prefix", festivePrefix
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "messages.brand-gradient", festiveGradient
        );
        changed |= ConfigMigration.removeIfPresent(getConfig(), "chatgames");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "cosmetics.chatgames");
        changed |= ConfigMigration.removeIfPresent(
                getConfig(), "grinch.menu.chatgame-start-cooldown-seconds"
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "cosmetics.trails.interval-ticks", 4
        );
        // Winter is intentionally global across every Overworld world and biome.
        // Empty world/preservation lists mean all Overworld worlds and no biome exceptions.
        if (!getConfig().getStringList("winter.worlds").isEmpty()) {
            getConfig().set("winter.worlds", List.of());
            changed = true;
        }
        if (!getConfig().getStringList("winter.preserve-biomes").isEmpty()) {
            getConfig().set("winter.preserve-biomes", List.of());
            changed = true;
        }
        if (getConfig().getBoolean("winter.force-snow-weather", true)) {
            // GlobalSnowfallManager owns persistent weather save/restore.
            changed |= ConfigMigration.replaceIfEquals(
                    getConfig(), "winter.force-snow-weather", true, false
            );
        }
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "winter.force-snow-weather", false);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "winter.worlds", List.of());
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "winter.preserve-biomes", List.of());
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.enabled", true);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.interval-ticks", 4);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.particles-per-player", 16);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.radius", 10.0);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.height", 7.0);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.outdoor-only", true);

        // Remove configuration belonging to retired timed events and world gift spawning.
        changed |= ConfigMigration.removeIfPresent(getConfig(), "events");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "hud");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "cosmetics.events");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "grinch.menu.gift-start-cooldown-seconds");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "grinch");

        // World gift spawning is owned by the separate ChristmasGift plugin.
        changed |= ConfigMigration.removeIfPresent(getConfig(), "gifts");
        String legacyDiamondKeyId = getConfig().getString(
                "integrations.chatgames.diamond-key-id", "diamond_klíč");
        if (legacyDiamondKeyId == null
                || !legacyDiamondKeyId.matches("[\\p{L}0-9][\\p{L}0-9_-]{0,63}")) {
            legacyDiamondKeyId = "diamond_klíč";
        }
        int legacyDiamondAmount = Math.max(1, Math.min(5,
                getConfig().getInt("integrations.chatgames.diamond-key-amount", 1)));
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.reward-commands",
                List.of("cratekey give {player} " + legacyDiamondKeyId + " " + legacyDiamondAmount));
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "integrations.chatgames.enabled", true);
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.game-interval-seconds", 300);
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.minimum-players", 1);
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.automatic-games", true);
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.answer-timeout-seconds", 60);
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.messages.display-name",
                "<gradient:#F2142B:#D4AF37:#0F7B3A><bold>České Vánoce</bold></gradient>");
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.messages.start",
                "<gradient:#F2142B:#D4AF37:#0F7B3A><bold>VÁNOČNÍ ZNALOSTNÍ VÝZVA</bold></gradient>\\n<gray>Jen opravdový znalec českých Vánoc zná odpověď.</gray>\\n\\n{question}");
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.messages.win",
                "<green><bold>✦ Správně!</bold></green> <white>{player}</white> zvládl/a vánoční otázku.\\n<gold>Vánoční odměna byla připsána.</gold>");
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.messages.timeout",
                "<red>Čas vypršel.</red> <gray>Správná odpověď: <white>{answer}</white></gray>");
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.questions",
                ChristmasChatGamesBridge.defaultQuestionConfig());
        changed |= ConfigMigration.removeIfPresent(
                getConfig(), "integrations.chatgames.diamond-key-name");
        changed |= ConfigMigration.removeIfPresent(
                getConfig(), "integrations.chatgames.diamond-key-id");
        changed |= ConfigMigration.removeIfPresent(
                getConfig(), "integrations.chatgames.diamond-key-amount");

        List<String> retainedLegacyPaths = List.of(
                "bosses.frost_emperor",
                "bosses.winter_boss",
                "bosses.illusioner",
                "chest"
        ).stream().filter(path -> getConfig().isSet(path)).toList();
        if (!retainedLegacyPaths.isEmpty()) {
            getLogger().warning("Nalezeny starší konfigurační sekce, které aktuální verze nepoužívá: "
                    + String.join(", ", retainedLegacyPaths)
                    + ". Hodnoty byly ponechány beze změny; odstraň je pouze po ruční kontrole a záloze.");
        }

        if (changed) {
            try {
                AtomicYamlFile.save(getConfig(), new File(getDataFolder(), "config.yml"));
                getLogger().info("Do konfigurace byly doplněny pouze chybějící výchozí hodnoty; existující nastavení zůstalo zachováno.");
            } catch (IOException | RuntimeException exception) {
                getLogger().severe("Migrovanou konfiguraci se nepodařilo bezpečně uložit. "
                        + "Původní config.yml zůstal zachován: " + exception.getMessage());
            }
        }
    }

    @Override
    public void onDisable() {
        // Keep cleanup independent: one failing optional integration must not
        // prevent the remaining managers from releasing tasks and player state.
        shutdownSafely("zimní systém", () -> {
            if (winterManager != null) winterManager.shutdown();
        });
        shutdownSafely("trvalé sněžení", () -> {
            if (snowfallManager != null) snowfallManager.shutdown();
        });
        shutdownSafely("ChatGames integrace", () -> {
            if (chatGamesBridge != null) chatGamesBridge.shutdown();
        });
        shutdownSafely("TrailStudio integrace", () -> {
            if (trailStudioBridge != null) trailStudioBridge.shutdown();
        });
        shutdownSafely("kosmetika", () -> {
            if (cosmeticsManager != null) cosmeticsManager.shutdown();
        });
        shutdownSafely("PlaceholderAPI integrace", () -> {
            if (placeholderExpansion != null && placeholderExpansion.isRegistered()) {
                placeholderExpansion.unregister();
            }
        });
        shutdownSafely("plánované úlohy", () -> getServer().getScheduler().cancelTasks(this));
    }

    private void shutdownSafely(String subsystem, Runnable cleanup) {
        try {
            cleanup.run();
        } catch (RuntimeException | LinkageError exception) {
            getLogger().log(java.util.logging.Level.WARNING,
                    "Při vypínání Christmas Features se nepodařilo bezpečně ukončit "
                            + subsystem + ": " + exception.getMessage(),
                    exception);
        }
    }

    public NamespacedKey eventItemToken() {
        return eventItemToken;
    }

    public NamespacedKey eventItemUniqueToken() {
        return eventItemUniqueToken;
    }

    public NamespacedKey eventItemTypeToken() {
        return eventItemTypeToken;
    }

    public NamespacedKey winterAppliedToken() {
        return winterAppliedToken;
    }

    public ActivityHud hud() {
        return activityHud;
    }

    public WinterManager winter() {
        return winterManager;
    }

    public GlobalSnowfallManager snowfall() {
        return snowfallManager;
    }

    public HolidayEventManager events() {
        return eventManager;
    }

    public TrailStudioBridge trailStudio() {
        return trailStudioBridge;
    }

    public BetterHudBridge betterHud() {
        return betterHudBridge;
    }

    public ChristmasChatGamesBridge chatGames() {
        return chatGamesBridge;
    }

    public CosmeticsManager cosmetics() {
        return cosmeticsManager;
    }
}
