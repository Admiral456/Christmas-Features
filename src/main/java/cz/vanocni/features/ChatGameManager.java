package cz.vanocni.features;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.scheduler.BukkitTask;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

public final class ChatGameManager implements Listener {
    private static final String VIP_PERMISSION = "christmas.cosmetics.vip";

    private final ChristmasFeaturesPlugin plugin;
    private final Random random = new Random();
    private final PlainTextComponentSerializer plainText = PlainTextComponentSerializer.plainText();
    private List<ChatTask> tasks = List.of();
    private volatile GameState active;
    private BukkitTask autoTask;
    private BukkitTask endTask;

    public ChatGameManager(ChristmasFeaturesPlugin plugin) {
        this.plugin = plugin;
        reloadTasks();
    }

    public void startScheduler() {
        scheduleAutoStart();
    }

    public void refresh() {
        reloadTasks();
        scheduleAutoStart();
    }

    public void reloadTasks() {
        List<ChatTask> loaded = new ArrayList<>();
        for (Map<?, ?> section : plugin.getConfig().getMapList("chatgames.tasks")) {
            Object questionValue = section.get("question");
            Object answerValue = section.get("answer");
            if (!isChristmasTask(section)) continue;
            if (questionValue == null || answerValue == null) continue;
            String question = String.valueOf(questionValue).trim();
            String answer = String.valueOf(answerValue).trim();
            if (question.isEmpty() || answer.isEmpty()) continue;
            List<String> aliases = new ArrayList<>();
            Object aliasesValue = section.get("aliases");
            if (aliasesValue instanceof List<?> list) {
                for (Object alias : list) {
                    String value = String.valueOf(alias).trim();
                    if (!value.isEmpty()) aliases.add(value);
                }
            }
            loaded.add(new ChatTask(question, answer, List.copyOf(aliases)));
        }

        tasks = List.copyOf(loaded);
        if (tasks.isEmpty()) {
            plugin.getLogger().warning("ChatGames nemají žádné platné vánoční otázky. Zkontroluj category: christmas v chatgames.tasks.");
        } else {
            plugin.getLogger().info("Vánoční ChatGames načteny: " + tasks.size() + " otázek.");
        }
    }

    public void scheduleAutoStart() {
        if (autoTask != null) autoTask.cancel();
        if (!plugin.getConfig().getBoolean("chatgames.auto-start.enabled", true)) return;
        long intervalTicks = TaskTiming.autoStartIntervalTicks(
                plugin.getConfig().getLong("chatgames.auto-start.interval-minutes", 20L)
        );
        autoTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (active == null && !Bukkit.getOnlinePlayers().isEmpty()) start();
        }, intervalTicks, intervalTicks);
    }

    public boolean start() {
        if (active != null || tasks.isEmpty()) return false;
        ChatTask selected = tasks.get(random.nextInt(tasks.size()));
        int duration = TaskTiming.chatGameDurationSeconds(
                plugin.getConfig().getInt("chatgames.duration-seconds", 75)
        );
        GameState state = new GameState(selected, System.currentTimeMillis() + duration * 1000L);
        active = state;
        RewardCommands.broadcast(plugin, "§c§l✦ §f§lVÁNOČNÍ §a§lCHATGAMES §c§l✦");
        RewardCommands.broadcast(plugin, "§aVánoční otázka: §f" + selected.question());
        RewardCommands.broadcast(plugin, "§7První správná vánoční odpověď vyhrává! Máte §6" + TimeFormat.mmss(duration) + "§7.");
        endTask = Bukkit.getScheduler().runTaskLater(plugin, () -> expire(state), duration * 20L);
        return true;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        GameState state = active;
        if (state == null || state.claimed().get()) return;
        String message = plainText.serialize(event.message()).trim();
        if (!isCorrect(state.task(), message)) return;
        if (!state.claimed().compareAndSet(false, true)) return;
        event.setCancelled(true);
        UUID winnerId = event.getPlayer().getUniqueId();
        String winnerName = event.getPlayer().getName();
        Bukkit.getScheduler().runTask(plugin, () -> finishWinner(state, winnerId, winnerName));
    }

    private boolean isCorrect(ChatTask task, String input) {
        String normalized = normalize(input);
        if (normalized.isEmpty()) return false;
        if (normalize(task.answer()).equals(normalized)) return true;
        return task.aliases().stream().anyMatch(alias -> normalize(alias).equals(normalized));
    }

    private String normalize(String value) {
        String decomposed = Normalizer.normalize(value, Normalizer.Form.NFD);
        String withoutAccents = decomposed.replaceAll("\\p{M}+", "");
        return withoutAccents.toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private void finishWinner(GameState state, UUID winnerId, String winnerName) {
        if (active != state) return;
        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
        active = null;

        Player winner = Bukkit.getPlayer(winnerId);
        boolean vip = winner != null && winner.hasPermission(VIP_PERMISSION);
        String effect = plugin.getConfig().getString("cosmetics.chatgames.trailstudio-effect", "");
        if (effect != null && !effect.isBlank()) plugin.trailStudio().grant(winnerId, effect);

        if (vip && winner != null) {
            String vipEffect = plugin.getConfig().getString("cosmetics.chatgames.vip-trailstudio-effect", "");
            if (vipEffect != null && !vipEffect.isBlank()) plugin.trailStudio().grant(winnerId, vipEffect);
        }

        Map<String, String> placeholders = Map.of("answer", state.task().answer(), "rank", "1");
        RewardCommands.dispatch(plugin, plugin.getConfig().getStringList("cosmetics.chatgames.winner-commands"),
                winnerName, winnerId.toString(), placeholders);
        if (vip) {
            RewardCommands.dispatch(plugin, plugin.getConfig().getStringList("cosmetics.chatgames.vip-winner-commands"),
                    winnerName, winnerId.toString(), placeholders);
        }

        if (winner != null) {
            RewardCommands.send(plugin, winner, "§aZískáváš odměnu za vítězství v ChatGames!");
            if (vip) RewardCommands.send(plugin, winner, "§6VIP bonus: získáváš také speciální odměnu a hvězdnou auru.");
        }
        RewardCommands.broadcast(plugin, "§a§l✔ " + winnerName
                + " vyhrál vánoční ChatGame! " + (vip ? "§6VIP odměna navíc!" : "§7Odměna byla předána."));
    }

    private void expire(GameState state) {
        if (active != state || !state.claimed().compareAndSet(false, true)) return;
        active = null;
        endTask = null;
        RewardCommands.broadcast(plugin, "§7Čas na vánoční úkol vypršel. Nikdo neodpověděl správně.");
    }

    public void stop(String reason, boolean announce) {
        GameState state = active;
        if (state == null) return;
        state.claimed().set(true);
        if (endTask != null) {
            endTask.cancel();
            endTask = null;
        }
        active = null;
        if (announce) RewardCommands.broadcast(plugin, "§d[ ChatGame ] §7" + reason);
    }

    public void shutdown() {
        if (autoTask != null) {
            autoTask.cancel();
            autoTask = null;
        }
        stop("Plugin vypnut.", false);
    }

    public boolean isActive() {
        return active != null;
    }

    public String hudQuestion() {
        return active == null ? "" : "Odpověz do chatu";
    }

    public String hudQuestionText() {
        return active == null ? "" : active.task().question();
    }

    public long remainingSeconds() {
        if (active == null) return 0L;
        return Math.max(0L, (active.endsAtMillis() - System.currentTimeMillis() + 999L) / 1000L);
    }

    public int taskCount() {
        return tasks.size();
    }

    static boolean isChristmasTask(Map<?, ?> section) {
        if (section == null) return false;
        Object category = section.get("category");
        return category != null && "christmas".equalsIgnoreCase(String.valueOf(category).trim());
    }

    private record ChatTask(String question, String answer, List<String> aliases) { }
    private record GameState(ChatTask task, long endsAtMillis, AtomicBoolean claimed) {
        private GameState(ChatTask task, long endsAtMillis) {
            this(task, endsAtMillis, new AtomicBoolean(false));
        }
    }
}
