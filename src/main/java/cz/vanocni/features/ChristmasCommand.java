package cz.vanocni.features;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ChristmasCommand implements CommandExecutor, TabCompleter {
    private final ChristmasFeaturesPlugin plugin;

    public ChristmasCommand(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        boolean directTrailShortcut = command.getName().equalsIgnoreCase("traily")
                || (args != null && args.length == 1 && args[0].equalsIgnoreCase("traily"));
        args = directTrailShortcut ? new String[]{"trail", "open"} : normalizeArguments(args);
        if (args.length == 0 || args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }
        // Only opening your own menu is public. Opening another player's inventory
        // is an administrative action and must pass the global permission guard below.
        boolean publicCosmetics = args[0].equalsIgnoreCase("cosmetics") && args.length == 1;
        boolean publicStatus = args[0].equalsIgnoreCase("status");
        boolean publicTrailAction = args[0].equalsIgnoreCase("trail") && args.length >= 2
                && args[1].equalsIgnoreCase("open");
        boolean publicWinterStatus = args[0].equalsIgnoreCase("winter") && args.length >= 2
                && args[1].equalsIgnoreCase("status");
        if (!publicCosmetics && !publicStatus && !publicTrailAction && !publicWinterStatus
                && !sender.hasPermission("christmas.admin")) {
            RewardCommands.send(plugin, sender, "§cNa tento příkaz nemáš oprávnění.");
            return true;
        }

        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "status" -> handleStatus(sender);
            case "reload" -> {
                if (!plugin.reloadConfigSafely()) {
                    RewardCommands.send(plugin, sender, "§cVánoční plugin: obnovení bylo zrušeno. Původní konfigurace zůstává aktivní; oprav config.yml a zkontroluj případnou zálohu .corrupt-....bak.");
                    return true;
                }
                plugin.gifts().refresh();
                plugin.winter().refresh();
                plugin.snowfall().refresh();
                plugin.cosmetics().refresh();
                plugin.getLogger().info("Konfigurace ChristmasFeatures byla bezpečně znovu načtena.");
                RewardCommands.send(plugin, sender, "§aVánoční plugin: nastavení bylo úspěšně načteno.");
                if (plugin.winter().isManagedExternally()) {
                    RewardCommands.send(plugin, sender, "§eZimní svět spravuje ChristmasSeason. Jeho nastavení načti příkazem /xmas reload.");
                }
            }
            case "gifts" -> handleGifts(sender, args);
            case "trail" -> handleTrail(sender, args);
            case "cosmetics" -> handleCosmetics(sender, args);
            case "winter" -> handleWinter(sender, args);
            default -> help(sender);
        }
        return true;
    }

    private void handleWinter(CommandSender sender, String[] args) {
        if (args.length < 2) {
            RewardCommands.send(plugin, sender,
                    "§ePoužití: /vanoce zima zapnout|vypnout|stav|aplikovat");
            return;
        }

        switch (args[1]) {
            case "on", "off" -> {
                boolean enabled = args[1].equals("on");
                plugin.getConfig().set("snowfall.enabled", enabled);
                plugin.getConfig().set("winter.enabled", enabled);
                // GlobalSnowfallManager owns persistent weather save/restore.
                plugin.getConfig().set("winter.force-snow-weather", false);
                try {
                    plugin.saveConfig();
                } catch (RuntimeException exception) {
                    RewardCommands.send(plugin, sender,
                            "§cNastavení zimního režimu se nepodařilo uložit: " + exception.getMessage());
                    return;
                }

                plugin.winter().refresh();
                plugin.snowfall().refresh();
                RewardCommands.send(plugin, sender, enabled
                        ? "§aZimní režim Overworldu byl zapnut. Všechny biomy se převádějí na zasněžené pláně a sněží pouze v Overworldu."
                        : "§aGlobální zima byla vypnuta a původní počasí obnoveno. Již převedené zimní biomy zůstávají beze změny.");

                if (plugin.winter().isManagedExternally()) {
                    RewardCommands.send(plugin, sender,
                            "§ePoznámka: světy spravované pluginem ChristmasSeason zůstávají pod jeho správou. Jejich počasí vypni také v ChristmasSeason.");
                }
            }
            case "status" -> RewardCommands.send(plugin, sender,
                    plugin.snowfall().isEnabled() && plugin.getConfig().getBoolean("winter.enabled", true)
                            ? "§aGlobální zimní režim je zapnutý."
                            : "§cGlobální zimní režim je vypnutý.");
            case "apply" -> {
                if (plugin.winter().isManagedExternally()) {
                    RewardCommands.send(plugin, sender, "§eZimní biomy spravuje ChristmasSeason. Použij /xmas biome convert-all <radius> <world> confirm.");
                } else if (!plugin.getConfig().getBoolean("winter.enabled", true)) {
                    RewardCommands.send(plugin, sender, "§eZimní systém biomů je vypnutý v config.yml. Nejprve nastav winter.enabled: true a bezpečně načti konfiguraci.");
                } else {
                    plugin.winter().applyNow();
                    RewardCommands.send(plugin, sender, "§aByly znovu zpracovány všechny právě načtené části vybraných světů. Nové oblasti se upraví automaticky.");
                }
            }
            default -> RewardCommands.send(plugin, sender,
                    "§ePoužití: /vanoce zima zapnout|vypnout|stav|aplikovat");
        }
    }

    private void handleGifts(CommandSender sender, String[] args) {
        if (args.length < 2) {
            RewardCommands.send(plugin, sender,
                    "§ePoužití: /vanoce dárky spawn [počet] nebo /vanoce dárky schovat");
            return;
        }
        switch (args[1]) {
            case "spawn" -> {
                if (!plugin.gifts().isChristmasGiftAvailable()) {
                    RewardCommands.send(plugin, sender, "§cPlugin ChristmasGift není načtený. Dárky proto nelze rozmístit.");
                    return;
                }
                if (!(sender instanceof Player player)) {
                    RewardCommands.send(plugin, sender, "§cTento příkaz musíš spustit přímo ve hře.");
                    return;
                }
                int count = 3;
                if (args.length > 2) {
                    try {
                        count = Integer.parseInt(args[2]);
                    } catch (NumberFormatException exception) {
                        RewardCommands.send(plugin, sender, "§cPočet musí být celé číslo od 1 do 40.");
                        return;
                    }
                    if (count < 1 || count > 40) {
                        RewardCommands.send(plugin, sender, "§cPočet dárků může být od 1 do 40.");
                        return;
                    }
                }
                int spawned = plugin.gifts().spawnNear(player, count);
                if (spawned > 0) {
                    RewardCommands.send(plugin, player, "§aRozmístil jsem §f" + spawned
                            + " §adárků v okolí. Najdeš je na zemi i v jeskyních.");
                } else {
                    RewardCommands.send(plugin, player, "§cNenašel jsem dost bezpečných míst. Zkus otevřenější oblast nebo ověř ochranu pozemku.");
                }
            }
            case "hide" -> {
                int removed = plugin.gifts().removeLoadedGifts();
                RewardCommands.send(plugin, sender, removed == 0
                        ? "§7V načtených částech světa nejsou žádné vánoční dárky."
                        : "§aBylo odstraněno §f" + removed + " §adárků z načtených chunků.");
            }
            default -> RewardCommands.send(plugin, sender,
                    "§ePoužití: /vanoce dárky spawn [počet] nebo /vanoce dárky schovat");
        }
    }

    private void handleTrail(CommandSender sender, String[] args) {
        if (args.length < 2) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce stopa vybavit|náhled|vypnout|otevřít nebo /vanoce stopa odemknout <hráč> <id-efektu>");
            return;
        }

        String action = args[1].toLowerCase(Locale.ROOT);
        if (action.equals("give")) {
            if (args.length < 4) {
                RewardCommands.send(plugin, sender, "§ePoužití: /vanoce stopa odemknout <hráč> <id-efektu>");
                return;
            }
            Player target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                RewardCommands.send(plugin, sender, "§cHráč není připojený.");
                return;
            }
            boolean granted = plugin.trailStudio().grant(target, args[3]);
            if (granted) RewardCommands.send(plugin, sender, "§aEfekt TrailStudio byl odemčen hráči " + target.getName() + ".");
            else RewardCommands.send(plugin, sender, "§cOdemknutí se nepodařilo. Zkontroluj TrailStudio a ID efektu.");
            return;
        }

        if (!(sender instanceof Player player)) {
            RewardCommands.send(plugin, sender, "§cTento příkaz můžeš použít pouze přímo ve hře.");
            return;
        }

        if (!action.equals("open")) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce traily");
            return;
        }
        if (!plugin.trailStudio().isAvailable()) {
            RewardCommands.send(plugin, player, "§cTrailStudio není načtený.");
            return;
        }
        plugin.trailStudio().grantChristmasTrailCategory(player);
        player.performCommand("trails");
    }

    private void handleCosmetics(CommandSender sender, String[] args) {
        if (args.length == 1) {
            if (!(sender instanceof Player player)) {
                RewardCommands.send(plugin, sender, "§ePoužití: /vanoce kosmetika <hráč> [štítek|stopa|čepice]");
                return;
            }
            plugin.cosmetics().openMain(player);
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            RewardCommands.send(plugin, sender, "§cHráč není online.");
            return;
        }
        if (args.length >= 3) {
            String category = args[2].toLowerCase(Locale.ROOT);
            if (!List.of("tag", "trail", "hat").contains(category)) {
                RewardCommands.send(plugin, sender, "§eKategorie: štítek, stopa, čepice");
                return;
            }
            plugin.cosmetics().openCategory(target, category);
        } else {
            plugin.cosmetics().openMain(target);
        }
    }

    private void handleStatus(CommandSender sender) {
        boolean enabled = plugin.getConfig().getBoolean("gifts.enabled", true);
        String winterStatus = plugin.winter().isManagedExternally() ? "§aChristmasSeason"
                : plugin.getConfig().getBoolean("winter.enabled", true) ? "§aVlastní zimní režim" : "§cVypnuto";
        String trailStatus = plugin.trailStudio().isAvailable() ? "§aTrailStudio" : "§7Není nainstalováno";
        boolean papi = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");
        RewardCommands.send(plugin, sender, RewardCommands.brand(plugin) + " &8• &fStav systému");
        boolean giftPlugin = plugin.gifts().isChristmasGiftAvailable();
        RewardCommands.send(plugin, sender, "§7Dárky: "
                + (enabled && giftPlugin ? "§aAktivní" : "§cPozastavené")
                + " §8| §7Načtené: §f" + plugin.gifts().activeCount());
        RewardCommands.send(plugin, sender, "§7Šance při vygenerování chunku: §f"
                + (int) Math.round(plugin.gifts().spawnChancePercent()) + " %");
        RewardCommands.send(plugin, sender, "§7ChristmasGift: "
                + (giftPlugin ? "§aNačtený – původní loot a otevírání zapojené" : "§cNení načtený"));
        RewardCommands.send(plugin, sender, "§7Zimní svět: " + winterStatus);
        RewardCommands.send(plugin, sender, "§7Globální zima: "
                + (plugin.snowfall().isEnabled() ? "§aZapnutá – pouze Overworld, všechny biomy zimní"
                : "§cVypnutá"));
        RewardCommands.send(plugin, sender, "§7PlaceholderAPI: " + (papi ? "§aAno" : "§eNe")
                + " §8| §7TrailStudio: " + trailStatus);
    }

    private void help(CommandSender sender) {
        RewardCommands.send(plugin, sender, RewardCommands.brand(plugin) + " &8• &fPřehled příkazů Christmas Features");
        RewardCommands.send(plugin, sender, "&7Základní aliasy: &f/christmas, /vanocni, /xfeatures &7= &f/vanoce");
        RewardCommands.send(plugin, sender, "&f/vanoce pomoc &7— zobrazí tuto nápovědu");
        RewardCommands.send(plugin, sender, "&f/vanoce příkazy &7— stejný přehled všech příkazů pluginu");
        RewardCommands.send(plugin, sender, "&f/vanoce stav &7— stav dárků, zimy a volitelných integrací");
        RewardCommands.send(plugin, sender, "&f/vanoce zima zapnout &7— zapne zimu ve všech biomech Overworldu");
        RewardCommands.send(plugin, sender, "&f/vanoce zima vypnout &7— vypne globální zimu a obnoví původní počasí");
        RewardCommands.send(plugin, sender, "&f/vanoce zima stav &7— zobrazí stav globální zimy");
        RewardCommands.send(plugin, sender, "&f/vanoce zima aplikovat &7— znovu zpracuje právě načtené chunky vybraných světů");
        RewardCommands.send(plugin, sender, "&f/vanoce dárky spawn [počet] &7— rozmístí 1 až 40 dárků v okolí");
        RewardCommands.send(plugin, sender, "&f/vanoce dárky schovat &7— odstraní dárky z načtených chunků");
        RewardCommands.send(plugin, sender, "&f/vanoce traily &7nebo &f/traily &7— otevře kolekci Trails v TrailStudio");
        RewardCommands.send(plugin, sender, "&7Alias pro /traily: &f/vanocni-traily");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa odemknout <hráč> <id-efektu> &7— odemkne efekt TrailStudio hráči");
        RewardCommands.send(plugin, sender, "&f/vanoce kosmetika &7— otevře vlastní nabídku kosmetiky");
        RewardCommands.send(plugin, sender, "&f/vanoce kosmetika <hráč> [štítek|stopa|čepice] &7— otevře nabídku jinému hráči");
        RewardCommands.send(plugin, sender, "&f/vanoce reload &7nebo &f/vanoce obnovit &7— bezpečně znovu načte konfiguraci");
        RewardCommands.send(plugin, sender, "&8Správní příkazy vyžadují oprávnění christmas.admin.");
    }

    private String[] normalizeArguments(String[] input) {
        if (input == null || input.length == 0) return input == null ? new String[0] : input;
        String[] args = input.clone();
        args[0] = switch (args[0].toLowerCase(Locale.ROOT)) {
            case "pomoc", "napoveda", "nápověda", "prikazy", "příkazy", "commands" -> "help";
            case "stav" -> "status";
            case "darky", "dárky", "gift", "gifts" -> "gifts";
            case "kosmetika" -> "cosmetics";
            case "stopa", "stopy", "trail" -> "trail";
            case "obnovit", "reload" -> "reload";
            case "zima", "winter", "snih", "sníh", "snow" -> "winter";
            default -> args[0].toLowerCase(Locale.ROOT);
        };
        if (args.length > 1) {
            switch (args[0]) {
                case "gifts" -> args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "vytvorit", "vytvořit", "rozmistit", "rozmístit", "spawn" -> "spawn";
                    case "schovat", "odstranit", "hide", "remove" -> "hide";
                    default -> args[1].toLowerCase(Locale.ROOT);
                };
                case "trail" -> args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "otevrit", "otevřít", "otevri", "menu", "open" -> "open";
                    case "vybavit", "equip" -> "equip";
                    case "nahled", "náhled", "preview" -> "preview";
                    case "vypnout", "smazat", "clear" -> "clear";
                    case "odemknout", "predat", "předat", "give" -> "give";
                    default -> args[1].toLowerCase(Locale.ROOT);
                };
                case "winter" -> args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "aplikovat", "pouzit", "použít", "apply" -> "apply";
                    case "zapnout", "start", "on" -> "on";
                    case "vypnout", "stop", "off" -> "off";
                    case "stav", "status" -> "status";
                    default -> args[1].toLowerCase(Locale.ROOT);
                };
                case "cosmetics" -> {
                    if (args.length > 2) args[2] = switch (args[2].toLowerCase(Locale.ROOT)) {
                        case "stitek", "štítek", "stitky", "štítky" -> "tag";
                        case "stopa", "stopy" -> "trail";
                        case "cepice", "čepice" -> "hat";
                        default -> args[2].toLowerCase(Locale.ROOT);
                    };
                }
            }
        }
        return args;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        String[] normalized = normalizeArguments(args);
        List<String> suggestions = new ArrayList<>();
        if (args.length == 1) {
            return filter(List.of("pomoc", "příkazy", "prikazy", "commands", "stav", "dárky", "traily", "kosmetika", "stopa",
                    "zima", "sníh", "snih", "obnovit", "help", "status",
                    "gifts", "trail", "cosmetics", "winter", "snow", "reload"), args[0]);
        }
        if (args.length == 2) {
            return switch (normalized[0]) {
                case "gifts" -> filter(List.of("spawn", "schovat"), args[1]);
                case "trail" -> filter(List.of("otevřít", "open", "odemknout", "give"), args[1]);
                case "cosmetics" -> Bukkit.getOnlinePlayers().stream().map(Player::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
                case "winter" -> filter(List.of("zapnout", "vypnout", "stav", "aplikovat",
                        "on", "off", "status", "apply"), args[1]);
                default -> suggestions;
            };
        }
        if (args.length == 3 && normalized[0].equals("cosmetics")) {
            return filter(List.of("štítek", "stopa", "čepice", "tag", "trail", "hat"), args[2]);
        }
        if (args.length == 3 && normalized[0].equals("trail")) {
            if (normalized[1].equals("give")) {
                return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
            }
            if (normalized[1].equals("equip") || normalized[1].equals("preview")) {
                return CosmeticsManager.registeredTrailIds().stream()
                        .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
            }
        }
        if (args.length == 4 && normalized[0].equals("trail") && normalized[1].equals("give")) {
            return CosmeticsManager.registeredTrailIds().stream()
                    .filter(id -> id.toLowerCase(Locale.ROOT).startsWith(args[3].toLowerCase(Locale.ROOT))).toList();
        }
        return suggestions;
    }

    private List<String> filter(List<String> options, String input) {
        String prefix = input.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(prefix)).toList();
    }
}
