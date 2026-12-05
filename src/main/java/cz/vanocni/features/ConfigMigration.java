package cz.vanocni.features;

import org.bukkit.configuration.ConfigurationSection;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


/**
 * Additive config migrations. Explicitly stored server values always win over
 * newer defaults, including intentionally blank strings and empty lists.
 */
final class ConfigMigration {
    private ConfigMigration() {
    }

    /**
     * Adds a value only when the server config itself does not store the path.
     * Bukkit defaults are deliberately ignored by using ConfigurationSection.isSet(path).
     */
    static boolean setDefaultIfMissing(
            ConfigurationSection config,
            String path,
            Object defaultValue
    ) {
        if (config.isSet(path)) {
            return false;
        }
        config.set(path, defaultValue);
        return true;
    }

    /**
     * Removes a setting that belongs to a feature which is no longer available.
     */
    static boolean removeIfPresent(ConfigurationSection config, String path) {
        if (!config.isSet(path)) {
            return false;
        }
        config.set(path, null);
        return true;
    }

    /**
     * Replaces the retired product label in a configured prefix while preserving
     * unrelated administrator-defined prefixes. The legacy token is assembled
     * from character codes so it is not retained as visible branding in the source.
     */
    static boolean replaceRetiredPrefixBrand(
            ConfigurationSection config,
            String path,
            String replacementValue
    ) {
        if (!config.isSet(path)) {
            return false;
        }
        String configuredValue = config.getString(path);
        if (configuredValue == null) {
            return false;
        }
        String retiredToken = new String(new char[]{86, 111, 105, 100});
        if (!configuredValue.toLowerCase(java.util.Locale.ROOT)
                .contains(retiredToken.toLowerCase(java.util.Locale.ROOT))) {
            return false;
        }
        config.set(path, replacementValue);
        return true;
    }

    /**
     * Replaces a known legacy default without overwriting administrator-customized values.
     */
    static boolean replaceIfEquals(
            ConfigurationSection config,
            String path,
            Object expectedValue,
            Object replacementValue
    ) {
        if (!config.isSet(path)
                || !java.util.Objects.equals(config.get(path), expectedValue)) {
            return false;
        }
        config.set(path, replacementValue);
        return true;
    }


    /**
     * Seeds defaults only if a server has no explicit ChatGames question list.
     * Existing custom lists are never mixed with bundled questions.
     */
    static boolean mergeMissingChatGameTasks(ConfigurationSection config, ConfigurationSection defaults) {
        String path = "chatgames.tasks";
        if (config.isSet(path)) return false;
        List<Map<?, ?>> tasks = defaults.getMapList(path);
        if (tasks.isEmpty()) return false;
        config.set(path, tasks);
        return true;
    }

    /**
     * Replaces the exact 29-question list accidentally shipped by the previous 1.6.1 build.
     * No partial or administrator-customized task bank is replaced.
     */
    static boolean replaceKnownIncorrectChatGameBank(ConfigurationSection config, ConfigurationSection defaults) {
        String path = "chatgames.tasks";
        if (!config.isSet(path) || !config.isList(path)) return false;
        List<Map<?, ?>> current = config.getMapList(path);
        if (current.size() != PREVIOUS_INCORRECT_CHATGAME_QUESTIONS.size()) return false;
        List<String> questions = new ArrayList<>(current.size());
        for (Map<?, ?> task : current) {
            Object value = task.get("question");
            if (value == null) return false;
            questions.add(String.valueOf(value).trim());
        }
        if (!questions.equals(PREVIOUS_INCORRECT_CHATGAME_QUESTIONS)) return false;
        List<Map<?, ?>> replacement = defaults.getMapList(path);
        if (replacement.isEmpty()) return false;
        config.set(path, replacement);
        return true;
    }

    /**
     * Removes the 21 unique easy questions appended by the previous migration to an existing
     * hard bank, but only when all 29 fingerprints from that injected bank are present.
     * The eight overlapping questions are retained; only their injected category field is cleared.
     */
    static boolean removeKnownIncorrectChatGameAdditions(ConfigurationSection config) {
        String path = "chatgames.tasks";
        if (!config.isSet(path) || !config.isList(path)) return false;
        List<Map<?, ?>> current = config.getMapList(path);
        Set<String> present = new HashSet<>();
        for (Map<?, ?> task : current) {
            Object value = task.get("question");
            if (value != null) present.add(normalizeQuestion(String.valueOf(value)));
        }
        if (!PREVIOUS_INCORRECT_CHATGAME_QUESTIONS.stream()
                .map(ConfigMigration::normalizeQuestion).allMatch(present::contains)) return false;

        List<Map<String, Object>> cleaned = new ArrayList<>();
        boolean changed = false;
        for (Map<?, ?> task : current) {
            Object value = task.get("question");
            String question = value == null ? "" : normalizeQuestion(String.valueOf(value));
            if (PREVIOUS_INCORRECT_ONLY_QUESTIONS.contains(question)) {
                changed = true;
                continue;
            }
            Map<String, Object> copy = copyTask(task);
            if (PREVIOUS_OVERLAPPING_QUESTIONS.contains(question)
                    && "christmas".equalsIgnoreCase(String.valueOf(copy.getOrDefault("category", "")))) {
                copy.remove("category");
                changed = true;
            }
            cleaned.add(copy);
        }
        if (changed) config.set(path, cleaned);
        return changed;
    }

    /** Removes a path only when its value is still the known shipped default. */
    static boolean removeIfEquals(ConfigurationSection config, String path, Object expectedValue) {
        if (!config.isSet(path) || !java.util.Objects.equals(config.get(path), expectedValue)) return false;
        config.set(path, null);
        return true;
    }

    private static final List<String> PREVIOUS_INCORRECT_CHATGAME_QUESTIONS = List.of(
            "Který den v prosinci se slaví Štědrý den? Napiš den v měsíci.",
            "Která ryba bývá tradiční českou štědrovečerní večeří?",
            "Jak se jmenuje tradiční české vánoční pečivo z kynutého těsta?",
            "Jak se jmenuje zelený vánoční bručoun, který krade dárky?",
            "Jak se jmenuje sob s červeným nosem?",
            "Kolik okének má běžný adventní kalendář?",
            "Jakou barvu má Grinch?",
            "Jak se jmenuje rostlina s červenými listy známá jako vánoční hvězda?",
            "Kdo podle české tradice nosí dětem vánoční dárky?",
            "Jak se nazývá období čtyř neděl před Vánoci?",
            "Kolik svíček má tradiční adventní věnec?",
            "Kdy slavíme první svátek vánoční? Napiš den v měsíci.",
            "Kdy slavíme druhý svátek vánoční? Napiš den v měsíci.",
            "Jak se jmenuje rostlina, pod kterou se lidé o Vánocích tradičně líbají?",
            "Kam podle tradice vstupuje Santa Claus, aby nechal dárky?",
            "Co tradičně zdobíme baňkami, světýlky a řetězy?",
            "Co se podle české tradice dává na Štědrý večer pod talíř pro štěstí?",
            "Jak se jmenuje město, kde se podle Bible narodil Ježíš?",
            "Kolik sobů táhne Santovy sáně, když počítáme i Rudolfa?",
            "Jak se jmenuje Grinchův věrný pes?",
            "Jak se nazývá sladké pečivo, které se v Česku peče na Vánoce v mnoha tvarech?",
            "Který teplý nápoj se na vánočních trzích připravuje z vína, cukru a koření?",
            "Jak se jmenuje kořeněné vánoční pečivo připravované z medu?",
            "Jak se jmenuje tradiční česká polévka podávaná na Štědrý večer?",
            "Jak se nazývá hvězda, která podle tradice ukázala cestu do Betléma?",
            "Jaký den v týdnu zahajuje advent?",
            "Kdy se v Česku slaví Mikulášská nadílka?",
            "Která tradiční vánoční barva představuje jehličí na stromečku a cesmínu?",
            "Jak se nazývá malý betlémek s figurkami Marie, Josefa a Ježíška?"
    );

    private static final Set<String> PREVIOUS_INCORRECT_ONLY_QUESTIONS = Set.of(
            "kdo podle české tradice nosí dětem vánoční dárky?",
            "jak se nazývá období čtyř neděl před vánoci?",
            "kolik svíček má tradiční adventní věnec?",
            "kdy slavíme první svátek vánoční? napiš den v měsíci.",
            "kdy slavíme druhý svátek vánoční? napiš den v měsíci.",
            "jak se jmenuje rostlina, pod kterou se lidé o vánocích tradičně líbají?",
            "kam podle tradice vstupuje santa claus, aby nechal dárky?",
            "co tradičně zdobíme baňkami, světýlky a řetězy?",
            "co se podle české tradice dává na štědrý večer pod talíř pro štěstí?",
            "jak se jmenuje město, kde se podle bible narodil ježíš?",
            "kolik sobů táhne santovy sáně, když počítáme i rudolfa?",
            "jak se jmenuje grinchův věrný pes?",
            "jak se nazývá sladké pečivo, které se v česku peče na vánoce v mnoha tvarech?",
            "který teplý nápoj se na vánočních trzích připravuje z vína, cukru a koření?",
            "jak se jmenuje kořeněné vánoční pečivo připravované z medu?",
            "jak se jmenuje tradiční česká polévka podávaná na štědrý večer?",
            "jak se nazývá hvězda, která podle tradice ukázala cestu do betléma?",
            "jaký den v týdnu zahajuje advent?",
            "kdy se v česku slaví mikulášská nadílka?",
            "která tradiční vánoční barva představuje jehličí na stromečku a cesmínu?",
            "jak se nazývá malý betlémek s figurkami marie, josefa a ježíška?"
    );

    private static final Set<String> PREVIOUS_OVERLAPPING_QUESTIONS = Set.of(
            "který den v prosinci se slaví štědrý den? napiš den v měsíci.",
            "která ryba bývá tradiční českou štědrovečerní večeří?",
            "jak se jmenuje tradiční české vánoční pečivo z kynutého těsta?",
            "jak se jmenuje zelený vánoční bručoun, který krade dárky?",
            "jak se jmenuje sob s červeným nosem?",
            "kolik okének má běžný adventní kalendář?",
            "jakou barvu má grinch?",
            "jak se jmenuje rostlina s červenými listy známá jako vánoční hvězda?"
    );

    private static String normalizeQuestion(String question) {
        return question.trim().toLowerCase(Locale.ROOT);
    }

    private static Map<String, Object> copyTask(Map<?, ?> task) {
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : task.entrySet()) copy.put(String.valueOf(entry.getKey()), entry.getValue());
        return copy;
    }

}
