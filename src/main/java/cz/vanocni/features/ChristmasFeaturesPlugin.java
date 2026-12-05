package cz.vanocni.features;

import org.bukkit.NamespacedKey;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class ChristmasFeaturesPlugin extends JavaPlugin {
    private static final List<String> DEFAULT_PRESERVED_WINTER_BIOMES = List.of(
            "MEADOW",
            "GROVE",
            "SNOWY_SLOPES",
            "FROZEN_PEAKS",
            "JAGGED_PEAKS",
            "STONY_PEAKS",
            "WINDSWEPT_HILLS",
            "WINDSWEPT_GRAVELLY_HILLS",
            "WINDSWEPT_FOREST",
            "WINDSWEPT_SAVANNA"
    );

    private NamespacedKey eventItemToken;
    private NamespacedKey eventItemUniqueToken;
    private NamespacedKey eventItemTypeToken;
    private NamespacedKey winterAppliedToken;
    private NamespacedKey grinchNpcToken;

    private WinterManager winterManager;
    private GlobalSnowfallManager snowfallManager;
    private HolidayEventManager eventManager;
    private ChristmasChatGamesBridge chatGamesBridge;
    private ActivityHud activityHud;
    private TrailStudioBridge trailStudioBridge;
    private BetterHudBridge betterHudBridge;
    private GrinchMenuManager grinchMenuManager;
    private GrinchNpcManager grinchNpcManager;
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
        grinchNpcToken = new NamespacedKey(this, "grinch_npc");

        winterManager = new WinterManager(this);
        snowfallManager = new GlobalSnowfallManager(this);
        trailStudioBridge = new TrailStudioBridge(this);
        chatGamesBridge = new ChristmasChatGamesBridge(this);
        grinchMenuManager = new GrinchMenuManager(this);
        grinchNpcManager = new GrinchNpcManager(this);
        cosmeticsManager = new CosmeticsManager(this);

        getServer().getPluginManager().registerEvents(winterManager, this);
        getServer().getPluginManager().registerEvents(trailStudioBridge, this);
        getServer().getPluginManager().registerEvents(chatGamesBridge, this);
        getServer().getPluginManager().registerEvents(grinchMenuManager, this);
        getServer().getPluginManager().registerEvents(grinchNpcManager, this);
        getServer().getPluginManager().registerEvents(cosmeticsManager, this);
        grinchNpcManager.start();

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
        cosmeticsManager.start();
        chatGamesBridge.startScheduler();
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

        changed |= ConfigMigration.replaceRetiredPrefixBrand(
                getConfig(), "messages.prefix", "<#FFFFFF>Vánoce &8•"
        );
        changed |= ConfigMigration.replaceIfEquals(
                getConfig(), "messages.brand-gradient",
                "&#F2142BV&#E7A63Dá&#B39F42n&#2B9650o&#D7A13Bc&#F2142Be",
                "&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe"
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "messages.prefix", "<#FFFFFF>Vánoce &8•"
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "messages.brand-gradient",
                "&#FFFFFFV&#FFFFFFá&#FFFFFFn&#FFFFFFo&#FFFFFFc&#FFFFFFe"
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "cosmetics.trails.interval-ticks", 4
        );
        if (!getConfig().isSet("chatgames.enabled")) {
            getConfig().set("chatgames.enabled", getConfig().getBoolean("chatgames.auto-start.enabled", true));
            changed = true;
        }
        if (!getConfig().isSet("chatgames.interval-minutes")) {
            getConfig().set("chatgames.interval-minutes",
                    getConfig().getInt("chatgames.auto-start.interval-minutes", 20));
            changed = true;
        }
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "chatgames.minimum-players", 1);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "chatgames.duration-seconds", 60);
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "chatgames.reward-commands",
                List.of("crate key give {player} diamond_key 1")
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.diamond-key-name", "Diamond Key"
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "integrations.chatgames.diamond-key-id", "diamond_key"
        );
        changed |= ConfigMigration.replaceIfEquals(
                getConfig(), "integrations.chatgames.diamond-key-id", "diamond_klíč", "diamond_key"
        );
        // Remove the assistant-added native question bank and old reward paths.
        changed |= ConfigMigration.removeIfPresent(getConfig(), "chatgames.tasks");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "chatgames.auto-start");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "cosmetics.chatgames");
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "winter.preserve-biomes", DEFAULT_PRESERVED_WINTER_BIOMES
        );
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.enabled", true);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.interval-ticks", 4);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.particles-per-player", 9);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.radius", 10.0);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.height", 7.0);
        changed |= ConfigMigration.setDefaultIfMissing(getConfig(), "snowfall.outdoor-only", true);

        // Remove legacy timed-event settings; current releases use persistent ambient gifts.
        changed |= ConfigMigration.removeIfPresent(getConfig(), "events");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "hud");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "cosmetics.events");
        changed |= ConfigMigration.removeIfPresent(getConfig(), "grinch.menu.gift-start-cooldown-seconds");

        // The separate ChristmasGift plugin owns world gift spawning.
        changed |= ConfigMigration.removeIfPresent(getConfig(), "gifts");
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "grinch.menu.trails-command", "dm open christmas_trails %player%"
        );
        changed |= ConfigMigration.setDefaultIfMissing(
                getConfig(), "grinch.menu.tags-command", "christmas cosmetics %player% tag"
        );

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

        InputStream defaultsStream = getResource("config.yml");
        if (defaultsStream != null) {
            try (Reader reader = new InputStreamReader(defaultsStream, StandardCharsets.UTF_8)) {
                YamlConfiguration defaults = YamlConfiguration.loadConfiguration(reader);
                changed |= ConfigMigration.setDefaultIfMissing(
                        getConfig(), "chatgames.questions", defaults.get("chatgames.questions")
                );
            } catch (Exception exception) {
                getLogger().warning("Výchozí otázky ChatGames se nepodařilo načíst: " + exception.getMessage());
            }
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
        shutdownSafely("TrailStudio integrace", () -> {
            if (trailStudioBridge != null) trailStudioBridge.shutdown();
        });
        shutdownSafely("kosmetika", () -> {
            if (cosmeticsManager != null) cosmeticsManager.shutdown();
        });
        shutdownSafely("vánoční ChatGames", () -> {
            if (chatGamesBridge != null) chatGamesBridge.shutdown();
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

    public NamespacedKey grinchNpcToken() {
        return grinchNpcToken;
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

    public ChristmasChatGamesBridge chatGames() {
        return chatGamesBridge;
    }

    public TrailStudioBridge trailStudio() {
        return trailStudioBridge;
    }

    public BetterHudBridge betterHud() {
        return betterHudBridge;
    }

    public GrinchMenuManager grinchMenu() {
        return grinchMenuManager;
    }

    public GrinchNpcManager grinchNpc() {
        return grinchNpcManager;
    }

    public CosmeticsManager cosmetics() {
        return cosmeticsManager;
    }
}
