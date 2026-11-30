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
        args = normalizeArguments(args);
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
                    RewardCommands.send(plugin, sender, "§cChristmas Features: obnovení bylo zrušeno. Původní konfigurace zůstává aktivní; oprav config.yml a zkontroluj případnou zálohu .corrupt-....bak.");
                    return true;
                }
                plugin.events().scheduleAutoStart();
                plugin.chatGames().reloadTasks();
                plugin.chatGames().scheduleAutoStart();
                plugin.winter().refresh();
                plugin.snowfall().refresh();
                plugin.cosmetics().refresh();
                plugin.hud().refresh();
                plugin.getLogger().info("Konfigurace ChristmasFeatures byla bezpečně znovu načtena.");
                RewardCommands.send(plugin, sender, "§aChristmas Features: nastavení bylo bezpečně znovu načteno.");
                if (plugin.winter().isManagedExternally()) {
                    RewardCommands.send(plugin, sender, "§eZimní svět spravuje ChristmasSeason. Jeho nastavení načti příkazem /xmas reload.");
                }
            }
            case "event" -> handleEvent(sender, args);
            case "chatgame" -> handleChatGame(sender, args);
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
                        RewardCommands.send(plugin, sender, "§aBylo vynuceno nové zpracování všech právě načtených chunků. Nové chunky se upraví automaticky.");
                    }
                } else RewardCommands.send(plugin, sender, "§ePoužití: /vanoce zima aplikovat");
            }
            default -> help(sender);
        }
        return true;
    }

    private void handleEvent(CommandSender sender, String[] args) {
        if (args.length < 2) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce udalost spustit darky|ozdoby nebo /vanoce udalost ukoncit");
            return;
        }
        if (args[1].equalsIgnoreCase("stop")) {
            plugin.events().stop("Event byl ukončen správcem.", true);
            RewardCommands.send(plugin, sender, "§aPožadavek na ukončení eventu byl zpracován.");
            return;
        }
        if (!args[1].equalsIgnoreCase("start") || args.length < 3) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce udalost spustit darky|ozdoby");
            return;
        }
        boolean started = sender instanceof Player player
                ? plugin.events().start(args[2], player.getLocation())
                : plugin.events().start(args[2]);
        RewardCommands.send(plugin, sender, started ? "§aVánoční event byl spuštěn." : "§cEvent nešel spustit. Ověř typ, svět a zda už neběží jiný event.");
    }

    private void handleChatGame(CommandSender sender, String[] args) {
        if (args.length < 2) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce chat spustit|zastavit");
            return;
        }
        if (args[1].equalsIgnoreCase("start")) {
            boolean started = plugin.chatGames().start();
            RewardCommands.send(plugin, sender, started ? "§aVánoční ChatGame byl spuštěn." : "§cChatGame nelze spustit. Zkontroluj úkoly nebo zda už neběží.");
        } else if (args[1].equalsIgnoreCase("stop")) {
            plugin.chatGames().stop("ChatGame byl ukončen správcem.", true);
            RewardCommands.send(plugin, sender, "§aChatGame byl zastaven.");
        } else RewardCommands.send(plugin, sender, "§ePoužití: /vanoce chat spustit|zastavit");
    }

    private void handleTrail(CommandSender sender, String[] args) {
        if (args.length < 2) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce stopa vybavit|nahled|vypnout|otevrit nebo /vanoce stopa odemknout <hráč> <effect-id>");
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
                RewardCommands.send(plugin, sender, "§cHráč není online.");
                return;
            }
            boolean granted = plugin.trailStudio().grant(target, args[3]);
            if (granted) RewardCommands.send(plugin, sender, "§aTrailStudio kosmetika byla předána hráči " + target.getName() + ".");
            else RewardCommands.send(plugin, sender, "§cOdemknutí se nepodařilo. Ověř TrailStudio a effect ID.");
            return;
        }

        if (!(sender instanceof Player player)) {
            RewardCommands.send(plugin, sender, "§cTato akce musí být spuštěna ve hře.");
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
                    RewardCommands.send(plugin, player, "§ePoužití: /vanoce stopa nahled <effect-id>");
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
            default -> RewardCommands.send(plugin, sender, "§ePoužití: /vanoce stopa vybavit|nahled|vypnout|otevrit nebo /vanoce trail give <hráč> <effect-id>");
        }
    }

    private void handleCosmetics(CommandSender sender, String[] args) {
        if (args.length == 1) {
            if (!(sender instanceof Player player)) {
                RewardCommands.send(plugin, sender, "§ePoužití: /vanoce kosmetika <hráč> [stitek|stopa|cepice]");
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
                RewardCommands.send(plugin, sender, "§eKategorie: stitek, stopa, cepice");
                return;
            }
            plugin.cosmetics().openCategory(target, category);
        } else {
            plugin.cosmetics().openMain(target);
        }
    }

    private void handleStatus(CommandSender sender) {
        String eventStatus = plugin.events().isActive()
                ? "§aProbíhá: " + plugin.events().hudType()
                : "§7Neprobíhá";
        String chatStatus = plugin.chatGames().isActive() ? "§aProbíhá" : "§7Neprobíhá";
        String winterStatus = plugin.winter().isManagedExternally()
                ? "§aChristmasSeason"
                : plugin.getConfig().getBoolean("winter.enabled", true)
                    ? "§aVlastní zimní systém" : "§cVypnuto";
        String snowfallStatus = plugin.snowfall().isEnabled()
                ? "§aTrvalé ve všech světech a biomech" : "§cVypnuto";
        String hudStatus = switch (plugin.hud().displayMode()) {
            case "BETTERHUD" -> "§aBetterHud";
            case "SIDEBAR" -> "§eScoreboard";
            case "BOSSBAR" -> "§eBossBar";
            default -> "§eFallback";
        };
        String trailStatus = plugin.trailStudio().isAvailable() ? "§aTrailStudio" : "§7Není nainstalováno";
        boolean papi = Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI");

        RewardCommands.send(plugin, sender, RewardCommands.brand(plugin) + " &8• &fStav systému");
        RewardCommands.send(plugin, sender, "§7Event: " + eventStatus);
        RewardCommands.send(plugin, sender, "§7ChatGame: " + chatStatus + " §8| §7Úkolů: §f" + plugin.chatGames().taskCount());
        RewardCommands.send(plugin, sender, "§7Zimní svět: " + winterStatus);
        RewardCommands.send(plugin, sender, "§7Sněžení: " + snowfallStatus);
        RewardCommands.send(plugin, sender, "§7HUD: " + hudStatus + " §8| §7PlaceholderAPI: " + (papi ? "§aAno" : "§eNe"));
        RewardCommands.send(plugin, sender, "§7TrailStudio: " + trailStatus);
    }

    private void handleGrinch(CommandSender sender, String[] args) {
        if (args.length < 2 || !args[1].equalsIgnoreCase("open")) {
            RewardCommands.send(plugin, sender, "§ePoužití: /vanoce grinch otevrit [hráč]");
            return;
        }
        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);
        } else {
            target = sender instanceof Player player ? player : null;
        }
        if (target == null) {
            RewardCommands.send(plugin, sender, "§cHráč není online. Použití: /vanoce grinch otevrit <hráč>");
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
        RewardCommands.send(plugin, sender, RewardCommands.brand(plugin) + " &8• &fPříkazy");
        RewardCommands.send(plugin, sender, "&f/vanoce pomoc &7— zobrazí tuto nápovědu");
        RewardCommands.send(plugin, sender, "&f/vanoce udalost spustit darky|ozdoby &7— spustí vánoční event");
        RewardCommands.send(plugin, sender, "&f/vanoce udalost ukoncit &7— ukončí probíhající event");
        RewardCommands.send(plugin, sender, "&f/vanoce chat spustit|zastavit &7— ruční správa vánočních otázek");
        RewardCommands.send(plugin, sender, "&f/vanoce kosmetika &7— otevře nabídku kosmetiky");
        RewardCommands.send(plugin, sender, "&f/vanoce stav &7— zobrazí stav pluginu");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa otevrit &7— otevře výběr vánočních trailů");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa vybavit <effect-id> &7— vybaví vánoční trail");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa nahled <effect-id> &7— ukáže náhled trailu");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa vypnout &7— vypne aktuální trail");
        RewardCommands.send(plugin, sender, "&f/vanoce stopa odemknout <hráč> <effect-id> &7— odemkne TrailStudio efekt");
        RewardCommands.send(plugin, sender, "&f/vanoce grinch otevrit [hráč] &7— otevře Grinchovo menu");
        RewardCommands.send(plugin, sender, "&f/vanoce npc spawn|odstranit &7— vytvoří nebo odstraní Grinche");
        RewardCommands.send(plugin, sender, "&f/vanoce zima aplikovat &7— znovu zpracuje načtené chunky");
        RewardCommands.send(plugin, sender, "&f/vanoce obnovit &7— bezpečně načte konfiguraci");
    }

    private String[] normalizeArguments(String[] input) {
        if (input == null || input.length == 0) return input == null ? new String[0] : input;
        String[] args = input.clone();
        args[0] = switch (args[0].toLowerCase(Locale.ROOT)) {
            case "pomoc", "napoveda", "nápověda" -> "help";
            case "stav" -> "status";
            case "udalost", "událost" -> "event";
            case "chat", "otazky", "otázky" -> "chatgame";
            case "kosmetika" -> "cosmetics";
            case "stopa", "traily" -> "trail";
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
                case "chatgame" -> args[1] = switch (args[1].toLowerCase(Locale.ROOT)) {
                    case "spustit", "start", "zahajit" -> "start";
                    case "zastavit", "ukoncit", "stop" -> "stop";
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
            return filter(List.of("pomoc", "stav", "udalost", "chat", "kosmetika", "stopa",
                    "grinch", "npc", "zima", "obnovit", "help", "status", "event",
                    "chatgame", "trail", "cosmetics", "winter", "reload"), args[0]);
        }
        if (args.length == 2) {
            return switch (normalized[0]) {
                case "event" -> filter(List.of("spustit", "ukoncit", "start", "stop"), args[1]);
                case "chatgame" -> filter(List.of("spustit", "zastavit", "start", "stop"), args[1]);
                case "trail" -> filter(List.of("otevrit", "vybavit", "nahled", "vypnout",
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
            return filter(List.of("stitek", "stopa", "cepice", "tag", "trail", "hat"), args[2]);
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
