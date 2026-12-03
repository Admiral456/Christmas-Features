# Christmas Features 1.6.3 — Paper/Purpur 1.21.10

Vánoční atmosféra, autentické dárky ChristmasGift, 50 českých ChatGames otázek, barevné kosmetické štítky a nepřetržité vizuální sněžení pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **Náhodné dárky po světě:** při prvním načtení každého chunku proběhne jediný hod s výchozí šancí 5 %. Při úspěchu se umístí originální předmět vytvořený pluginem ChristmasGift, nikoliv přejmenovaná náhradní truhla.
- **Autentický předmět:** ChristmasFeatures si vyžádá skutečný ItemStack z interní továrny ChristmasGift 1.4.0 a zachová jeho skrytá data. Pokud očekávaná metoda není dostupná, dárek nevytvoří a zapíše varování.
- **Dárky v jeskyních:** část úspěšných hodů hledá bezpečné místo pod zemí. Kontroluje se pevný podklad, volný prostor, nebezpečné bloky a ochrana WorldGuard/Residence.
- **Čekající dárky:** úspěšný hod se uloží. Pokud zatím není bezpečné místo, je dosažen limit nebo není online hráč s volným inventářem pro vytvoření originálního předmětu, systém každou minutu zkusí umístění znovu — bez nového pravděpodobnostního hodu.
- **ChatGames:** 50 náročnějších otázek o českých Vánocích, tradicích, hudbě a betlémech. Odpovědi se normalizují bez ohledu na velikost písmen, diakritiku a opakované mezery. Opravená odpověď se předá standardní hře `trivia`.
- **Odměna ChatGames:** za správnou odpověď se vydá 1× existující ExcellentCrates klíč `diamond_klíč`. Žádný nový klíč se nevytváří.
- **TrailStudio:** vánoční nabídka otevírá nativní kolekci Trails a přiděluje oprávnění `trailstudio.category.trail`.
- **Kosmetické štítky:** krátké názvy s odpovídající barvou a jemnými přechody: Vánoce, Smaragd, Vločka, Zlato, Rubín, Jantar, Hvězda, Polární záře, Led a Půlnoc. Prémiové varianty zůstávají označené oprávněním VIP.
- **Trvalé sněžení:** vločky se zobrazují kolem online hráčů ve všech světech a biomech. Výchozí hustota je 16 částic na hráče každé 4 ticků. V interiérech a jeskyních se efekt při zapnuté volbě `outdoor-only` nezobrazuje.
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
| /vanoce pomoc | Přehled příkazů |
| /vanoce stav | Stav dárků, sněžení, zimního světa a integrací |
| /vanoce darky spawn [počet] | Rozmístí dárky na bezpečná místa (1–40) |
| /vanoce darky schovat | Odstraní dárky z načtených chunků |
| /vanoce traily | Otevře kolekci Trails v TrailStudio |
| /trails | Nativní nabídka TrailStudio |
| /vanoce kosmetika | Nabídka kosmetiky |
| /vanoce zima aplikovat | Znovu zpracuje právě načtené chunky |
| /vanoce reload | Bezpečně znovu načte nastavení |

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
