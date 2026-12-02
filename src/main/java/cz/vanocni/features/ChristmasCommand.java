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
        boolean publicGrinchOpen = args[0].equalsIgnoreCase("grinch")
                && args.length == 2 && args[1].equalsIgnoreCase("open");
        boolean publicCosmetics = args[0].equalsIgnoreCase("cosmetics") && args.length == 1;
        boolean publicStatus = args[0].equalsIgnoreCase("status");
        boolean publicTrailAction = args[0].equalsIgnoreCase("trail") && args.length >= 2
                && List.of("equip", "preview", "clear", "open").contains(args[1].toLowerCase(Locale.ROOT));
        if (!publicGrinchOpen && !publicCosmetics && !publicStatus && !publicTrailAction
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
            case "grinch" -> handleGrinch(sender, args);
            case "npc" -> handleNpc(sender, args);
            case "winter" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("apply")) {
                    if (plugin.winter().isManagedExternally()) {
                        RewardCommands.send(plugin, sender, "§eZimní biomy spravuje ChristmasSeason. Použij /xmas biome convert-all <radius> <world> confirm.");
                    } else if (!plugin.getConfig().getBoolean("winter.enabled", true)) {
                        RewardCommands.send(plugin, sender, "§eZimní systém je vypnutý v config.yml. Nejprve nastav winter.enabled: true a bezpečně načti konfiguraci.");
                    } else {
                        plugin.winter().applyNow();
                        RewardCommands.send(plugin, sender, "§aByly znovu zpracovány všechny právě načtené části světa. Nové oblasti se upraví automaticky.");
                    }
                } else RewardCommands.send(plugin, sender, "§ePoužití: /vanoce zima aplikovat");
            }
            default -> help(sender);
        }
        return true;
    }

    private void handleGifts(CommandSender sender, String[] args) {
        if (args.length < 2) {
            RewardCommands.send(plugin, sender,
                    "§ePoužití: /vanoce dárky spawn [počet] nebo /vanoce dárky schovat");
            return;
        }
        switch (args[1]) {
            case "spawn" -> {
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
                    RewardCommands.send(plugin, player, "§cNenašel jsem dost bezpečných míst. Zkus otevřenější oblast.");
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
                RewardCommands.send(plugin, sender, "§ePoužití: /vanoce stopa odemknout <hráč> <effect-id>");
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

        switch (action) {
            case "equip" -> {
                if (args.length < 3) {
                    RewardCommands.send(plugin, player, "§ePoužití: /vanoce stopa vybavit <effect-id>");
                    return;
                }
                plugin.cosmetics().equipTrail(player, args[2]);
            }
            case "preview" -> {
                if (args.length < 3) {
                    RewardCommands.send(plugin, player, "§ePoužití: /vanoce stopa náhled <effect-id>");
                    return;
                }
                plugin.cosmetics().previewTrail(player, args[2]);
            }
            case "clear" -> plugin.cosmetics().clearTrail(player);
            case "open" -> {
                player.closeInventory();
                if (Bukkit.getPluginManager().isPluginEnabled("DeluxeMenus")) {
                    boolean opened = Bukkit.dispatchCommand(Bukkit.getConsoleSender(),
                            "dm open christmas_trails " + player.getName());
                    if (!opened) plugin.cosmetics().openCategory(player, "trail");
                } else {
                    plugin.cosmetics().openCategory(player, "trail");
                }
            }
            default -> RewardCommands.send(plugin, sender, "§ePoužití: /vanoce stopa vybavit|náhled|vypnout|otevřít nebo /vanoce stopa odemknout <hráč> <effect-id>");
        }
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
        RewardCommands.send(plugin, sender, "§7Náhodné dárky: " + (enabled ? "§aAktivní" : "§cVypnuto")
                + " §8| §7Načtené: §f" + plugin.gifts().activeCount());
        RewardCommands.send(plugin, sender, "§7Sběr dárků: §fautomaticky při přiblížení");
        RewardCommands.send(plugin, sender, "§7Zimní svět: " + winterStatus);
        RewardCommands.send(plugin, sender, "§7Sněžení: "
                + (plugin.snowfall().isEnabled() ? "§aTrvalé ve všech světech a biomech" : "§cVypnuto"));
        RewardCommands.send(plugin, sender, "§7PlaceholderAPI: " + (papi ? "§aAno" : "§eNe")
                + " §8| §7TrailStudio: " + trailStatus);
    }

    private void handleGrinch(CommandSender sender, String[] args) {
        if (args.length < 2 || !args[1].equalsIgnoreCase("open")) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce grinch otevřít [hráč]");
            return;
        }
        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);
        } else {
            target = sender instanceof Player player ? player : null;
        }
        if (target == null) {
            RewardCommands.send(plugin, sender, "§cHráč není připojený. Použití: /vanoce grinch otevřít <hráč>");
            return;
        }
        plugin.grinchMenu().open(target);
    }

    private void handleNpc(CommandSender sender, String[] args) {
        if (args.length >= 2 && args[1].equalsIgnoreCase("remove")) {
            int removed = plugin.grinchNpc().removeAll();
            RewardCommands.send(plugin, sender, removed == 0
                    ? "§7V načtených světech nebyl nalezen žádný Grinch."
                    : "§aBylo odstraněno Grinch NPC: §f" + removed + "§a.");
            return;
        }
        if (args.length < 2 || !args[1].equalsIgnoreCase("spawn")) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce npc spawn nebo /vanoce npc odstranit");
            return;
        }
        if (!(sender instanceof Player player)) {
            RewardCommands.send(plugin, sender, "§cPříkaz /vanoce npc spawn musíš spustit přímo ve hře.");
            return;
        }
        plugin.grinchNpc().spawn(player);
    }

    private void help(CommandSender sender) {
        RewardCommands.send(plugin, sender, RewardCommands.brand(plugin) + " &8• &fPřehled příkazů");
        RewardCommands.send(plugin, sender, "&f/vanoce stav &7— zobrazí stav vánočních funkcí");
        RewardCommands.send(plugin, sender, "&f/vanoce dárky spawn [počet] &7— rozmístí dárky na bezpečná místa v okolí");
        RewardCommands.send(plugin, sender, "&f/vanoce dárky schovat &7— odstraní dárky z načtených chunků");
        RewardCommands.send(plugin, sender, "&f/traily &7— otevře nabídku vánočních trailů");
        RewardCommands.send(plugin, sender, "&f/vanoce traily &7— otevře stejnou nabídku");
        RewardCommands.send(plugin, sender, "&7Balíčky se náhodně objevují na povrchu i v jeskyních.");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa vybavit <effect-id> &7— nasadí vybraný trail");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa náhled <effect-id> &7— dočasně zobrazí vybraný trail");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa vypnout &7— vypne aktuální trail");
        RewardCommands.send(plugin, sender, "&f/vanoce kosmetika &7— otevře nabídku kosmetiky");
        RewardCommands.send(plugin, sender, "&f/vanoce grinch otevřít [hráč] &7— otevře Grinchovo menu");
        RewardCommands.send(plugin, sender, "&f/vanoce npc spawn|odstranit &7— vytvoří nebo odstraní Grinche");
        RewardCommands.send(plugin, sender, "&f/vanoce zima aplikovat &7— znovu zpracuje načtené části světa");
        RewardCommands.send(plugin, sender, "&f/vanoce reload &7— bezpečně znovu načte nastavení pluginu");
        RewardCommands.send(plugin, sender, "&f/vanoce obnovit &7— česká varianta příkazu reload");
        RewardCommands.send(plugin, sender, "&8Příkazy pro správu vyžadují oprávnění christmas.admin.");
    }

    private String[] normalizeArguments(String[] input) {
        if (input == null || input.length == 0) return input == null ? new String[0] : input;
        String[] args = input.clone();
        args[0] = switch (args[0].toLowerCase(Locale.ROOT)) {
            case "pomoc", "napoveda", "nápověda" -> "help";
            case "stav" -> "status";
            case "udalost", "událost" -> "event";
            case "darky", "dárky", "gift", "gifts" -> "gifts";
            case "kosmetika" -> "cosmetics";
            case "stopa", "stopy", "trail" -> "trail";
            case "obnovit", "reload" -> "reload";
            case "zima" -> "winter";
            default -> args[0].toLowerCase(Locale.ROOT);
        };
        if (args.length > 1) {
            switch (args[0]) {
                case "event" -> {
                    args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                        case "spustit", "start", "zahajit", "zahájit" -> "start";
                        case "ukoncit", "ukončit", "zastavit", "stop" -> "stop";
                        default -> args[1].toLowerCase(Locale.ROOT);
                    };
                    if (args.length > 2) {
                        args[2] = switch (args[2].toLowerCase(Locale.ROOT)) {
                            case "darky", "dárky", "gift" -> "gifts";
                            case "ozdoby", "ornamenty", "ornaments" -> "ornaments";
                            default -> args[2].toLowerCase(Locale.ROOT);
                        };
                    }
                }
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
                case "grinch" -> args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "otevrit", "otevřít", "open" -> "open";
                    default -> args[1].toLowerCase(Locale.ROOT);
                };
                case "npc" -> args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "vytvorit", "vytvořit", "spawn" -> "spawn";
                    case "odstranit", "remove" -> "remove";
                    default -> args[1].toLowerCase(Locale.ROOT);
                };
                case "winter" -> args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "aplikovat", "pouzit", "použít", "apply" -> "apply";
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
            return filter(List.of("pomoc", "stav", "událost", "dárky", "traily", "kosmetika", "stopa",
                    "grinch", "npc", "zima", "obnovit", "help", "status", "event",
                    "gifts", "trail", "cosmetics", "winter", "reload"), args[0]);
        }
        if (args.length == 2) {
            return switch (normalized[0]) {
                case "event" -> filter(List.of("spustit", "ukončit", "zahájit", "start", "stop"), args[1]);
                case "gifts" -> filter(List.of("spawn", "schovat"), args[1]);
                case "trail" -> filter(List.of("otevřít", "vybavit", "náhled", "vypnout",
                        "odemknout", "open", "equip", "preview", "clear", "give"), args[1]);
                case "cosmetics" -> Bukkit.getOnlinePlayers().stream().map(Player::getName)
                        .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[1].toLowerCase(Locale.ROOT))).toList();
                case "grinch" -> filter(List.of("otevrit", "open"), args[1]);
                case "npc" -> filter(List.of("spawn", "odstranit", "remove"), args[1]);
                case "winter" -> filter(List.of("aplikovat", "apply"), args[1]);
                default -> suggestions;
            };
        }
        if (args.length == 3 && normalized[0].equals("cosmetics")) {
            return filter(List.of("štítek", "stopa", "čepice", "tag", "trail", "hat"), args[2]);
        }
        if (args.length == 3 && normalized[0].equals("event") && normalized[1].equals("start")) {
            return filter(List.of("darky", "ozdoby", "gifts", "ornaments"), args[2]);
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
        if (args.length == 3 && normalized[0].equals("grinch") && normalized[1].equals("open")) {
            if (!sender.hasPermission("christmas.admin")) return suggestions;
            return Bukkit.getOnlinePlayers().stream().map(Player::getName)
                    .filter(name -> name.toLowerCase(Locale.ROOT).startsWith(args[2].toLowerCase(Locale.ROOT))).toList();
        }
        return suggestions;
    }

    private List<String> filter(List<String> options, String input) {
        String prefix = input.toLowerCase(Locale.ROOT);
        return options.stream().filter(option -> option.startsWith(prefix)).toList();
    }
}
