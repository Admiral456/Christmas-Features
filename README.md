# Christmas Features 1.6.7 — Paper/Purpur 1.21.10

Vánoční atmosféra, 50 českých ChatGames otázek, barevné kosmetické štítky a globální zimní režim pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **ChatGames:** 50 českých vánočních otázek je přímo v `config.yml` a lze je upravovat. Nastavuje se interval automatických kol, minimální počet hráčů, čas na odpověď, zprávy i konzolové odměny. Odpovědi se normalizují bez ohledu na velikost písmen, diakritiku a opakované mezery.
- **Odměny ChatGames:** výchozí odměna je 1× existující ExcellentCrates klíč `diamond_klíč`. V `integrations.chatgames.reward-commands` lze přidat nebo nahradit libovolné příkazy používající placeholder `{player}`.
- **TrailStudio:** vánoční nabídka otevírá nativní kolekci Trails a přiděluje oprávnění `trailstudio.category.trail`.
- **Kosmetické štítky:** krátké názvy s odpovídající barvou a jemnými přechody: Vánoce, Smaragd, Vločka, Zlato, Rubín, Jantar, Hvězda, Polární záře, Led a Půlnoc. Prémiové varianty zůstávají označené oprávněním VIP.
- **Kompletně zimní Overworld:** každý biome v každém světě Overworldu se převádí na `SNOWY_PLAINS`, včetně hor, oceánů, jeskyní a všech výškových úrovní. Výjimky pro žádný biome nezůstávají.
- **Sněžení pouze v Overworldu:** částice se vykreslují kolem online hráčů pouze v Overworldu. Skutečné počasí se udržuje bez bouřek; protože jsou biomy studené, srážky se zobrazují jako sníh. Nether a End se nijak neupravují a částice se tam neposílají.
- **Postupné zpracování chunků:** při zapnutí se zpracují všechny právě načtené chunky Overworldu a každý další chunk při prvním načtení. Plugin nenačítá vzdálené chunky násilím; tím se vyhne neřízenému zatížení serveru.
- **Bezpečné vypnutí:** původní počasí Overworldu se uloží do `snowfall-weather.yml` a při vypnutí obnoví. Záloha přežije i neočekávaný pád serveru. Již převedené biomy zůstávají zimní i po vypnutí režimu.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21**
- ChatGames pro vánoční znalostní hru
- ExcellentCrates je potřeba pouze pro výchozí odměnu `cratekey`; při použití vlastních reward příkazů lze použít i jiný plugin
- WorldGuard, Residence, TrailStudio, PlaceholderAPI a LuckPerms jsou volitelné integrace

## Sestavení a kontrola

    mvn clean verify
    python scripts/resourcepack_guard.py validate resourcepack
    python scripts/check_item_contract.py
    python scripts/check_itemsadder_overlay.py --source resourcepack/assets --output target/Christmas-Features-1.21.10/ItemsAdder/contents/christmasfeatures/resourcepack/assets

GitHub Actions ověřuje Java/Python testy, soubory resource packu, ItemsAdder overlay a start pluginu na čistém Paper 1.21.10. Čistý Paper smoke test neobsahuje skutečné JARy ChatGames ani ExcellentCrates; jejich živé propojení se proto musí potvrdit na tvé instalaci.

## Instalace

1. Vytvoř zálohu serveru a pluginů.
2. Vlož `plugins/ChristmasFeatures-1.21.10.jar` do složky serveru `plugins/`.
3. Ověř, že máš ChatGames a ExcellentCrates.
4. Restartuj server.
5. Zkontroluj `plugins/ChristmasFeatures/config.yml`.

### ItemsAdder

V instalačním balíčku je hotový overlay:

    ItemsAdder/contents/christmasfeatures/resourcepack/assets/

Zkopíruj složku `christmasfeatures` do:

    plugins/ItemsAdder/contents/christmasfeatures/

Potom spusť `/iazip`. **Nekopíruj samostatný ZIP resource packu do ItemsAdder** a nepřidávej do overlay vlastní `pack.mcmeta`; výsledná metadata vytváří ItemsAdder. Pokud jiný plugin nebo obsah ItemsAdder upravuje také `assets/minecraft/items/amethyst_shard.json`, je nutné zkontrolovat prioritu nebo definici bezpečně sloučit. Bez exportu tvého skutečného ItemsAdder packu nelze vyloučit kolizi s cizím obsahem.

## Příkazy

| Příkaz | Co provede |
|---|---|
| /vanoce pomoc nebo /vanoce příkazy | Zobrazí úplný přehled příkazů Christmas Features |
| /vanoce stav | Stav globální zimy a integrací |
| /vanoce zima zapnout | Zapne zimu ve všech biomech a světech Overworldu |
| /vanoce zima vypnout | Vypne sněžení a obnoví původní počasí; biomy zůstanou zimní |
| /vanoce zima stav | Zobrazí stav globálního zimního režimu |
| /vanoce zima aplikovat | Znovu zařadí všechny právě načtené chunky Overworldu k převodu |
| /vanoce traily nebo /traily | Otevře kolekci Trails v TrailStudio |
| /vanoce stopa odemknout <hráč> <id-efektu> | Odemkne efekt TrailStudio hráči |
| /vanoce kosmetika | Otevře vlastní nabídku kosmetiky |
| /vanoce kosmetika <hráč> [štítek|stopa|čepice] | Otevře nabídku kosmetiky jinému hráči |
| /vanoce reload nebo /vanoce obnovit | Bezpečně znovu načte konfiguraci |

### Nastavení ChatGames

Všechny otázky a odpovědi jsou přímo v `plugins/ChristmasFeatures/config.yml` pod `integrations.chatgames.questions`. Důležité volby:

- `game-interval-seconds` – odstup mezi automatickými koly v sekundách (výchozí 300).
- `minimum-players` – minimální počet hráčů online.
- `automatic-games` – zapnutí automatického spouštění.
- `answer-timeout-seconds` – čas na odpověď.
- `reward-commands` – jeden či více příkazů konzole spuštěných při výhře; placeholder je `{player}`.
- `questions` – seznam dvojic `question` / `answer`; při startu se bezpečně zkopíruje do `plugins/ChatGames/games/trivia.yml`.

Christmas Features synchronizuje pouze `game-interval`, `minimum-players` a `automatic-games` v hlavním `ChatGames/config.yml`; ostatní nastavení ChatGames ponechá. Před první úpravou vytvoří zálohu `config.yml.pre-christmasfeatures.bak`.

## Globální zimní režim

Režim je po instalaci ve výchozím stavu zapnutý. Stav se ukládá do `config.yml`, takže zůstane zachovaný i po restartu serveru. V chatu nebo konzoli použij:

- `/vanoce zima zapnout` – aktivuje padající vločky a trvalé zimní počasí.
- `/vanoce zima vypnout` – zastaví efekt a obnoví počasí, které bylo před aktivací.
- `/vanoce zima stav` – ukáže, zda je režim aktivní.

Zimní režim se týká výhradně Overworldu. Nether a End jsou zcela vynechány: nemění se jejich biomy ani počasí a plugin v nich nevytváří sněhové částice.

Každý 3D biome cell v Overworldu se přepíše na `minecraft:snowy_plains`. To platí i pro hory, oceány, podzemní jeskyně a všechny výškové úrovně. Terén a bloky se nemažou ani nepřestavují, ale původní identita biomu se změní; tím se mohou změnit také biome-dependentní vlastnosti, například spawn pravidla.

V konfiguraci `winter.worlds: []` znamená všechny světy prostředí Overworld. `winter.preserve-biomes: []` znamená, že žádný biome není chráněný před převodem. Při migraci starší konfigurace plugin tyto volby automaticky upraví. Nová verze značky biomu vynutí opětovné zpracování starších načtených chunků.

Chunky se zpracovávají postupně podle `winter.chunks-per-tick` (výchozí 1, maximum 4). Po startu se zařadí všechny již načtené chunky a každý další chunk se převede při načtení. Plugin záměrně nenačítá celý svět násilím; dosud nenačtené oblasti se stanou zimními, až se poprvé načtou. `/vanoce zima aplikovat` znovu zařadí právě načtené chunky.

Částice se zobrazují kolem online hráčů pouze v Overworldu. Při `snowfall.outdoor-only: true` se nezobrazují pod střechou ani v jeskyních; při `false` se budou zobrazovat i uvnitř. Počasí Overworldu se ukládá do `plugins/ChristmasFeatures/snowfall-weather.yml` a příkaz vypnutí obnoví původní počasí. Již převedené biomy se po vypnutí nevracejí, zůstávají zasněžené.

**Pozor na externí ChristmasSeason:** pokud je tento plugin aktivní, ChristmasFeatures mu záměrně předává správu biomů a počasí, aby dva převodníky současně nepřepisovaly svět. V takovém případě se úplné převedení všech biomů musí nastavit v ChristmasSeason; vlastní převodník ChristmasFeatures běží až tehdy, když ChristmasSeason aktivní není.

## Prefix

Výchozí prefix zpráv je bílý s jemnými stříbrnými odlesky:

    <#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•

Vánoční paleta dalších prvků zůstává červená, zelená, zlatá a sněhově bílá. Plugin podporuje hex zápis MiniMessage i Birdflop/RGBirdflop.

## Oprávnění

- `christmas.admin` – správa reloadu a zimního systému; ve výchozím stavu OP.
- `christmas.cosmetics.vip` – prémiové štítky; ve výchozím stavu vypnuto.

Před každou aktualizací vytvoř zálohu světa a složky pluginu.
