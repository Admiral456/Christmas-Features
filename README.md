# Christmas Features 1.6.4 — Paper/Purpur 1.21.10

Vánoční atmosféra, autentické dárky ChristmasGift, 50 českých ChatGames otázek, barevné kosmetické štítky a globální zimní režim pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **Náhodné dárky po světě:** při prvním načtení každého chunku proběhne jediný hod s výchozí šancí 5 %. Při úspěchu se umístí originální předmět vytvořený pluginem ChristmasGift, nikoliv přejmenovaná náhradní truhla.
- **Autentický předmět:** ChristmasFeatures si vyžádá skutečný ItemStack z interní továrny ChristmasGift 1.4.0 a zachová jeho skrytá data. Pokud očekávaná metoda není dostupná, dárek nevytvoří a zapíše varování.
- **Dárky v jeskyních:** část úspěšných hodů hledá bezpečné místo pod zemí. Kontroluje se pevný podklad, volný prostor, nebezpečné bloky a ochrana WorldGuard/Residence.
- **Čekající dárky:** úspěšný hod se uloží. Pokud zatím není bezpečné místo, je dosažen limit nebo není online hráč s volným inventářem pro vytvoření originálního předmětu, systém každou minutu zkusí umístění znovu — bez nového pravděpodobnostního hodu.
- **ChatGames:** 50 náročnějších otázek o českých Vánocích, tradicích, hudbě a betlémech. Odpovědi se normalizují bez ohledu na velikost písmen, diakritiku a opakované mezery. Opravená odpověď se předá standardní hře `trivia`.
- **Odměna ChatGames:** za správnou odpověď se vydá 1× existující ExcellentCrates klíč `diamond_klíč`. Žádný nový klíč se nevytváří.
- **TrailStudio:** vánoční nabídka otevírá nativní kolekci Trails a přiděluje oprávnění `trailstudio.category.trail`.
- **Kosmetické štítky:** krátké názvy s odpovídající barvou a jemnými přechody: Vánoce, Smaragd, Vločka, Zlato, Rubín, Jantar, Hvězda, Polární záře, Led a Půlnoc. Prémiové varianty zůstávají označené oprávněním VIP.
- **Globální zimní režim:** vločky se zobrazují kolem online hráčů ve všech světech a biomech. Ve všech běžných (Overworld) světech se vynucuje trvalé počasí bez bouřky; vločky vytvářejí zimní vzhled i v teplých biomech. Výchozí hustota je 16 částic na hráče každé 4 ticků. V interiérech a jeskyních se efekt při `outdoor-only: true` nezobrazuje.
- **Bezpečné vypnutí:** původní počasí každého světa spravovaného globálním režimem se uloží do `snowfall-weather.yml` a při vypnutí obnoví. Záloha přežije i neočekávaný pád serveru.
- **Zimní biomy:** převod biomů je samostatný a řídí se seznamem `winter.worlds`. Příkaz `/vanoce zima aplikovat` zpracuje pouze načtené chunky vybraných světů; nevynucuje načítání vzdálených oblastí.
- **Zimní svět:** volitelně upravuje biomy ve vybraných světech; pokud biomy spravuje ChristmasSeason, vlastní úpravy se automaticky nepoužijí.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21**
- **ChristmasGift 1.4.0 nebo novější** pro originální dárky
- ExcellentCrates pro odměnu Diamond key
- ChatGames pro vánoční znalostní hru
- WorldGuard, Residence, TrailStudio, PlaceholderAPI a LuckPerms jsou volitelné integrace

## Sestavení a kontrola

    mvn clean verify
    python scripts/resourcepack_guard.py validate resourcepack
    python scripts/check_item_contract.py
    python scripts/check_itemsadder_overlay.py --source resourcepack/assets --output target/Christmas-Features-1.21.10/ItemsAdder/contents/christmasfeatures/resourcepack/assets

GitHub Actions ověřuje Java/Python testy, soubory resource packu, ItemsAdder overlay a start pluginu na čistém Paper 1.21.10. Čistý Paper smoke test neobsahuje skutečné JARy ChristmasGift, ChatGames ani ExcellentCrates; jejich živé propojení se proto musí potvrdit na tvé instalaci.

## Instalace

1. Vytvoř zálohu serveru a pluginů.
2. Vlož `plugins/ChristmasFeatures-1.21.10.jar` do složky serveru `plugins/`.
3. Ověř, že máš ChristmasGift 1.4.0 nebo novější, ChatGames a ExcellentCrates.
4. Restartuj server.
5. Zkontroluj `plugins/ChristmasFeatures/config.yml`.

### ItemsAdder

V instalačním balíčku je hotový overlay:

    ItemsAdder/contents/christmasfeatures/resourcepack/assets/

Zkopíruj složku `christmasfeatures` do:

    plugins/ItemsAdder/contents/christmasfeatures/

Potom spusť `/iazip`. **Nekopíruj samostatný ZIP resource packu do ItemsAdder** a nepřidávej do overlay vlastní `pack.mcmeta`; výsledná metadata vytváří ItemsAdder. Pokud jiný plugin nebo obsah ItemsAdder upravuje také `assets/minecraft/items/amethyst_shard.json`, je nutné zkontrolovat prioritu nebo definici bezpečně sloučit. Bez exportu tvého skutečného ItemsAdder packu nelze vyloučit kolizi s cizím obsahem.

### Vánoční dárek ChristmasGift

ChristmasFeatures zachovává originální předmět ChristmasGift. Český název a popis dárku nastav v `plugins/ChristmasGift/config.yml` podle souboru `ChristmasGift-CZ-snippet.yml` v instalačním balíčku. Ostatní hlášení a GUI ChristmasGift spravuje samostatný jazykový systém tohoto externího pluginu.

## Příkazy

| Příkaz | Co provede |
|---|---|
| /vanoce pomoc nebo /vanoce příkazy | Zobrazí úplný přehled příkazů Christmas Features |
| /vanoce stav | Stav dárků, globální zimy a integrací |
| /vanoce zima zapnout | Zapne vločky ve všech světech a zimní počasí ve všech běžných světech |
| /vanoce zima vypnout | Vypne globální sněžení a obnoví původní počasí, které plugin spravoval |
| /vanoce zima stav | Zobrazí stav globálního zimního režimu |
| /vanoce zima aplikovat | Znovu zpracuje načtené chunky světů uvedených v `winter.worlds` |
| /vanoce darky spawn [počet] | Rozmístí 1 až 40 dárků na bezpečná místa v okolí hráče |
| /vanoce darky schovat | Odstraní dárky z načtených chunků |
| /vanoce traily nebo /traily | Otevře kolekci Trails v TrailStudio |
| /vanoce stopa odemknout <hráč> <id-efektu> | Odemkne efekt TrailStudio hráči |
| /vanoce kosmetika | Otevře vlastní nabídku kosmetiky |
| /vanoce kosmetika <hráč> [štítek|stopa|čepice] | Otevře nabídku kosmetiky jinému hráči |
| /vanoce reload nebo /vanoce obnovit | Bezpečně znovu načte konfiguraci |

## Globální zimní režim

Režim je po instalaci ve výchozím stavu zapnutý. Stav se ukládá do `config.yml`, takže zůstane zachovaný i po restartu serveru. V chatu nebo konzoli použij:

- `/vanoce zima zapnout` – aktivuje padající vločky a trvalé zimní počasí.
- `/vanoce zima vypnout` – zastaví efekt a obnoví počasí, které bylo před aktivací.
- `/vanoce zima stav` – ukáže, zda je režim aktivní.

Vločky se vykreslují u online hráčů ve všech dimenzích a biomech. Skutečné počasí se vynucuje v běžných světech (Overworld); Nether a End nemají standardní systém deště. V teplých biomech se může počasí projevit jako déšť, ale částice pluginu kolem hráčů vytvářejí sněžení. Volba `snowfall.outdoor-only` určuje, zda se vločky zobrazují také v interiérech a jeskyních.

Původní počasí světů, které přebírá globální režim, se ukládá do `plugins/ChristmasFeatures/snowfall-weather.yml`. Po vypnutí se obnoví. Pokud svět spravuje externí plugin ChristmasSeason, jeho počasí zůstává pod kontrolou ChristmasSeason.

Změna biomů je oddělená od globálního sněžení. V `winter.worlds` jsou vyjmenované světy, jejichž načtené a nově načítané chunky může plugin převádět na zimní biome. Tato změna biomu sama o sobě není automaticky vrácena příkazem `/vanoce zima vypnout`.

## Nastavení dárků

V `plugins/ChristmasFeatures/config.yml`:

- `gifts.enabled` – zapnutí systému.
- `gifts.spawn-chance-percent` – pravděpodobnost na první vyhodnocení chunku, výchozí 5.0.
- `gifts.max-active-per-world` – limit aktivních dárků na svět, výchozí 256.
- `gifts.min-distance-between-gifts` – minimální vzdálenost mezi dárky.
- `gifts.cave-chance`, `gifts.cave-min-depth`, `gifts.cave-max-depth` – jeskynní umístění.
- `gifts.pickup-radius` – vzdálenost automatického sebrání.
- `gifts.max-age-hours` – životnost nevyzvednutého dárku.

Každý chunk dostane pouze jeden pravděpodobnostní hod uložený v datech chunku. Neúspěšný hod se uzavře. Úspěšný hod se může později pokusit jen o umístění, nikoliv o nové losování. Plugin nevynucuje načítání ani generování vzdálených chunků.

## Prefix

Výchozí prefix zpráv je bílý s jemnými stříbrnými odlesky:

    <#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•

Vánoční paleta dalších prvků zůstává červená, zelená, zlatá a sněhově bílá. Plugin podporuje hex zápis MiniMessage i Birdflop/RGBirdflop.

## Oprávnění

- `christmas.admin` – správa dárků, reload a zimní systém; ve výchozím stavu OP.
- `christmas.cosmetics.vip` – prémiové štítky; ve výchozím stavu vypnuto.

Před každou aktualizací vytvoř zálohu světa a složky pluginu.
